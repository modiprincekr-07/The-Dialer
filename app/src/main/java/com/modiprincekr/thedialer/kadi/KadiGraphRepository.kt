package com.modiprincekr.thedialer.kadi

import android.content.Context
import androidx.room.withTransaction
import com.modiprincekr.thedialer.ai.inference.InferenceSession
import com.modiprincekr.thedialer.ai.inference.ModelSelector
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.controller.util.CallInsightsRepository
import com.modiprincekr.thedialer.controller.util.ContactCallInsight
import com.modiprincekr.thedialer.controller.util.ContactUsageDateRange
import com.modiprincekr.thedialer.controller.util.ContactUsageSort
import com.modiprincekr.thedialer.controller.util.ContactsHiderManager
import com.modiprincekr.thedialer.controller.util.InsightsSourceCapsule
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.normalizeNumberDigits
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class KadiCallSummary(
    val lastCallTimestamp: Long,
    val lastCallSourceLabel: String,
    val monthDurationSec: Long,
    val monthCallCount: Int,
    val hasReliableDuration: Boolean,
    val isWhatsAppOnly: Boolean = false,
    val hasSimHistory: Boolean = false,
    val hasWaHistory: Boolean = false
)

data class KadiNodeInfo(
    val node: KadiNodeEntity,
    val hopDepth: Int,
    val pathNodes: List<KadiNodeEntity>,
    val parentNodeId: String?,
    val directChildrenCount: Int,
    val callSummary: KadiCallSummary?,
    val rootBranchId: String? = null,
    val isHiddenBridge: Boolean = false,
    val isUnlinked: Boolean = false,
    val parentEdgeRelation: String = ""
) {
    val pathBreadcrumb: String
        get() = pathNodes.joinToString(" → ") { it.displayLabel }
}

data class KadiGraphSnapshot(
    val centerNode: KadiNodeEntity,
    val nodes: List<KadiNodeEntity>,
    val edges: List<KadiEdgeEntity>,
    val nodeInfoById: Map<String, KadiNodeInfo>
)

data class KadiQaAnswer(
    val query: String,
    val answerText: String,
    val matchedNodes: List<KadiNodeInfo>,
    val usedLlm: Boolean,
    val llmLabel: String? = null
)

object KadiGraphRepository {

    const val CENTER_NODE_ID = "me"

    private fun db(context: Context): AiDatabase =
        AiDatabase.getInstance(context.applicationContext)

    private fun dao(context: Context): KadiDao =
        db(context).kadiDao()

    fun observeRawGraph(context: Context): Pair<Flow<List<KadiNodeEntity>>, Flow<List<KadiEdgeEntity>>> {
        val kadiDao = dao(context)
        return kadiDao.observeNodes() to kadiDao.observeEdges()
    }

    fun observeNodes(context: Context): Flow<List<KadiNodeEntity>> = dao(context).observeNodes()
    fun observeEdges(context: Context): Flow<List<KadiEdgeEntity>> = dao(context).observeEdges()

    suspend fun ensureCenterNode(context: Context): KadiNodeEntity = withContext(Dispatchers.IO) {
        val kadiDao = dao(context)
        val existing = kadiDao.getAllNodes().firstOrNull { it.isCenter || it.nodeId == CENTER_NODE_ID }
        if (existing != null) return@withContext existing
        val me = KadiNodeEntity(
            nodeId = CENTER_NODE_ID,
            isCenter = true,
            displayLabel = "Me",
            relationLabel = "Center",
            dirX = 0f,
            dirY = 0f,
            dirZ = 1f,
            radialDistance = 0f
        )
        kadiDao.upsertNode(me)
        me
    }

    suspend fun buildSnapshot(
        context: Context,
        prefs: PreferenceManager,
        rawNodes: List<KadiNodeEntity>? = null,
        rawEdges: List<KadiEdgeEntity>? = null
    ): KadiGraphSnapshot = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val kadiDao = dao(appCtx)
        val allNodes = rawNodes ?: kadiDao.getAllNodes()
        val allEdges = rawEdges ?: kadiDao.getAllEdges()
        val center = allNodes.firstOrNull { it.isCenter || it.nodeId == CENTER_NODE_ID }
            ?: ensureCenterNode(appCtx)
        val nodesWithCenter = if (allNodes.any { it.nodeId == center.nodeId }) allNodes else listOf(center) + allNodes

        // Filter hidden contacts if preference enabled
        val hideHidden = prefs.getBoolean(PreferenceManager.KEY_KADI_HIDE_HIDDEN, true)
        val visibleNodes = if (!hideHidden || HiddenContactGuard.isHiddenAccessUnlocked()) {
            nodesWithCenter
        } else {
            val hiddenIds = HiddenContactGuard.hiddenContactIds(appCtx)
            val hiddenPhones = HiddenContactGuard.hiddenPhoneNumbers(appCtx)
            val hiddenNames = runCatching { ContactsHiderManager.getBackedUpContacts(prefs).values }
                .getOrDefault(emptyList())
                .mapNotNull { it.name.trim().lowercase(Locale.ROOT).takeIf { n -> n.isNotEmpty() } }
                .toSet()
            nodesWithCenter.filter { n ->
                if (n.isCenter || n.nodeId == CENTER_NODE_ID) return@filter true
                val hitId = !n.contactId.isNullOrBlank() && n.contactId in hiddenIds
                val hitPhone = !n.phoneNumber.isNullOrBlank() && hiddenPhones.any { numbersLikelyMatch(n.phoneNumber, it) }
                val hitName = n.displayLabel.trim().lowercase(Locale.ROOT) in hiddenNames
                !(hitId || hitPhone || hitName)
            }
        }
        val visibleIds = visibleNodes.mapTo(HashSet()) { it.nodeId }
        val visibleEdges = allEdges.filter { it.fromNodeId in visibleIds && it.toNodeId in visibleIds }
        val nodeById = visibleNodes.associateBy { it.nodeId }

        // Build undirected adjacency for BFS path computation (preferring directed parent-first order)
        val adj = HashMap<String, MutableList<String>>()
        val outChildren = HashMap<String, MutableList<String>>()
        val edgeRelationLookup = HashMap<Pair<String, String>, String>()
        for (edge in visibleEdges) {
            adj.getOrPut(edge.fromNodeId) { mutableListOf() }.add(edge.toNodeId)
            outChildren.getOrPut(edge.fromNodeId) { mutableListOf() }.add(edge.toNodeId)
            if (edge.edgeRelation.isNotBlank()) {
                edgeRelationLookup[edge.fromNodeId to edge.toNodeId] = edge.edgeRelation
                edgeRelationLookup[edge.toNodeId to edge.fromNodeId] = edge.edgeRelation
            }
        }
        for (edge in visibleEdges) {
            val rev = adj.getOrPut(edge.toNodeId) { mutableListOf() }
            if (edge.fromNodeId !in rev) rev.add(edge.fromNodeId)
        }

        // BFS from center over visible graph
        val parentMap = HashMap<String, String?>()
        val depthMap = HashMap<String, Int>()
        val queue = ArrayDeque<String>()
        queue.add(center.nodeId)
        parentMap[center.nodeId] = null
        depthMap[center.nodeId] = 0
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val curDepth = depthMap[cur] ?: 0
            for (next in adj[cur].orEmpty()) {
                if (next !in depthMap) {
                    depthMap[next] = curDepth + 1
                    parentMap[next] = cur
                    queue.add(next)
                }
            }
        }

        // Check full-graph reachability in memory ONLY to detect nodes disconnected via a hidden bridge
        // (never exposes hidden names or details).
        val fullReachable = HashSet<String>()
        if (visibleNodes.size < nodesWithCenter.size) {
            val fullAdj = HashMap<String, MutableList<String>>()
            for (edge in allEdges) {
                fullAdj.getOrPut(edge.fromNodeId) { mutableListOf() }.add(edge.toNodeId)
                fullAdj.getOrPut(edge.toNodeId) { mutableListOf() }.add(edge.fromNodeId)
            }
            val fq = ArrayDeque<String>()
            fq.add(center.nodeId)
            fullReachable.add(center.nodeId)
            while (fq.isNotEmpty()) {
                val cur = fq.removeFirst()
                for (next in fullAdj[cur].orEmpty()) {
                    if (fullReachable.add(next)) fq.add(next)
                }
            }
        }

        // Load real call stats from CallInsightsRepository (month + 90-day recency)
        val monthInsights = runCatching {
            CallInsightsRepository.loadContactUsage(
                context = appCtx,
                prefs = prefs,
                dateRange = ContactUsageDateRange.THIS_MONTH,
                activeSources = InsightsSourceCapsule.entries.toSet(),
                sort = ContactUsageSort.RECENT
            ).first
        }.getOrDefault(emptyList())
        val recentInsights = runCatching {
            CallInsightsRepository.loadContactUsage(
                context = appCtx,
                prefs = prefs,
                dateRange = ContactUsageDateRange.ALL_90_DAYS,
                activeSources = InsightsSourceCapsule.entries.toSet(),
                sort = ContactUsageSort.RECENT
            ).first
        }.getOrDefault(emptyList())

        val infoMap = LinkedHashMap<String, KadiNodeInfo>(visibleNodes.size)
        for (node in visibleNodes) {
            val depth = depthMap[node.nodeId] ?: -1
            val path = ArrayList<KadiNodeEntity>()
            var rootBranchId: String? = null
            if (depth >= 0) {
                var walk: String? = node.nodeId
                while (walk != null) {
                    nodeById[walk]?.let { path.add(it) }
                    val parent = parentMap[walk]
                    if (parent == center.nodeId) {
                        rootBranchId = walk
                    }
                    walk = parent
                }
                path.reverse()
            } else {
                path.add(node)
            }

            val parentId = parentMap[node.nodeId]
            val isHiddenBridge = !node.isCenter && depth < 0 && node.nodeId in fullReachable
            val isUnlinked = !node.isCenter && depth < 0 && !isHiddenBridge
            val parentEdgeRel = if (parentId != null) {
                edgeRelationLookup[parentId to node.nodeId].orEmpty()
            } else {
                ""
            }

            val callSummary = if (node.isCenter) {
                null
            } else {
                matchCallSummary(node, monthInsights, recentInsights)
            }
            infoMap[node.nodeId] = KadiNodeInfo(
                node = node,
                hopDepth = depth,
                pathNodes = path,
                parentNodeId = parentId,
                directChildrenCount = outChildren[node.nodeId]?.size ?: 0,
                callSummary = callSummary,
                rootBranchId = rootBranchId,
                isHiddenBridge = isHiddenBridge,
                isUnlinked = isUnlinked,
                parentEdgeRelation = parentEdgeRel
            )
        }

        KadiGraphSnapshot(
            centerNode = center,
            nodes = visibleNodes,
            edges = visibleEdges,
            nodeInfoById = infoMap
        )
    }

    private fun matchCallSummary(
        node: KadiNodeEntity,
        monthInsights: List<ContactCallInsight>,
        recentInsights: List<ContactCallInsight>
    ): KadiCallSummary? {
        fun matches(c: ContactCallInsight): Boolean {
            if (!node.lookupKey.isNullOrBlank() && c.contactKey == "lk:${node.lookupKey}") return true
            if (!node.contactId.isNullOrBlank() && c.contactKey == "cid:${node.contactId}") return true
            if (!node.phoneNumber.isNullOrBlank() && !c.phoneNumber.isNullOrBlank() && numbersLikelyMatch(node.phoneNumber, c.phoneNumber)) return true
            if (!node.phoneNumber.isNullOrBlank()) {
                val digits = normalizeNumberDigits(node.phoneNumber).filter { it.isDigit() }
                if (digits.length >= 10 && c.contactKey == "num:${digits.takeLast(10)}") return true
            }
            return false
        }
        val monthMatch = monthInsights.firstOrNull(::matches)
        val recentMatch = recentInsights.firstOrNull(::matches) ?: monthMatch
        if (recentMatch == null && monthMatch == null) return null

        val hasSim = recentMatch != null && (recentMatch.sim1Count > 0 || recentMatch.sim2Count > 0)
        val hasWa = recentMatch != null && (recentMatch.waVoiceCount > 0 || recentMatch.waVideoCount > 0)
        val isWaOnly = hasWa && !hasSim

        val lastSource = when {
            recentMatch == null -> ""
            recentMatch.waVideoCount > 0 && recentMatch.waVideoCount >= recentMatch.waVoiceCount && !hasSim -> "WA Video"
            recentMatch.waVoiceCount > 0 && !hasSim -> "WA Voice"
            recentMatch.sim2Count > recentMatch.sim1Count -> "SIM 2"
            recentMatch.sim1Count > 0 -> "SIM 1"
            hasWa -> "WA"
            else -> ""
        }
        return KadiCallSummary(
            lastCallTimestamp = recentMatch?.lastCallTimestamp ?: 0L,
            lastCallSourceLabel = lastSource,
            monthDurationSec = monthMatch?.totalDurationSec ?: 0L,
            monthCallCount = monthMatch?.totalCallCount ?: 0,
            hasReliableDuration = monthMatch?.hasReliableDuration ?: true,
            isWhatsAppOnly = isWaOnly,
            hasSimHistory = hasSim,
            hasWaHistory = hasWa
        )
    }

    suspend fun addPerson(
        context: Context,
        parentNodeId: String,
        displayLabel: String,
        relationLabel: String,
        contextTag: String,
        note: String,
        accentColorHex: String?,
        contactId: String?,
        lookupKey: String?,
        phoneNumber: String?,
        photoUri: String?
    ): KadiNodeEntity = withContext(Dispatchers.IO) {
        val database = db(context)
        val kadiDao = database.kadiDao()
        ensureCenterNode(context)

        database.withTransaction {
            val allNodes = kadiDao.getAllNodes()
            val allEdges = kadiDao.getAllEdges()
            val nodeById = allNodes.associateBy { it.nodeId }
            val center = allNodes.firstOrNull { it.isCenter || it.nodeId == CENTER_NODE_ID }
                ?: allNodes.first()
            val parent = nodeById[parentNodeId] ?: center

            val l1Ids = allEdges.filter { it.fromNodeId == center.nodeId }.map { it.toNodeId }.toSet()
            val l1Nodes = allNodes.filter { it.nodeId in l1Ids }

            val (dir, radial) = if (parent.isCenter || parent.nodeId == center.nodeId) {
                val existingDirs = l1Nodes.map { KadiVec3(it.dirX, it.dirY, it.dirZ) }
                KadiPlacement.nextLevel1Direction(existingDirs) to KadiPlacement.L1_RADIAL
            } else {
                // Find parent's depth and root L1 branch anchor so child nests inside its branch cone
                val parentLookup = allEdges.associate { it.toNodeId to it.fromNodeId }
                var walkId: String? = parent.nodeId
                var depth = 1
                var rootL1Id = parent.nodeId
                val visited = HashSet<String>()
                while (walkId != null && visited.add(walkId)) {
                    val pId = parentLookup[walkId] ?: break
                    if (pId == center.nodeId) {
                        rootL1Id = walkId
                        break
                    }
                    depth++
                    walkId = pId
                }
                val rootNode = nodeById[rootL1Id] ?: parent
                val rootDir = KadiVec3(rootNode.dirX, rootNode.dirY, rootNode.dirZ)
                val otherL1Dirs = l1Nodes
                    .filter { it.nodeId != rootL1Id }
                    .map { KadiVec3(it.dirX, it.dirY, it.dirZ) }
                val siblingCount = allEdges.count { it.fromNodeId == parent.nodeId }

                KadiPlacement.nextChildBranch(
                    parentDir = KadiVec3(parent.dirX, parent.dirY, parent.dirZ),
                    parentRadial = parent.radialDistance.coerceAtLeast(KadiPlacement.L1_RADIAL),
                    siblingIndex = siblingCount,
                    depth = depth + 1,
                    rootBranchDir = rootDir,
                    otherL1Dirs = otherL1Dirs
                )
            }

            val node = KadiNodeEntity(
                nodeId = UUID.randomUUID().toString(),
                isCenter = false,
                displayLabel = displayLabel.trim().ifBlank { relationLabel.trim().ifBlank { "Person" } },
                relationLabel = relationLabel.trim(),
                contextTag = contextTag.trim(),
                note = note.trim(),
                accentColorHex = accentColorHex,
                contactId = contactId?.takeIf { it.isNotBlank() },
                lookupKey = lookupKey?.takeIf { it.isNotBlank() },
                phoneNumber = phoneNumber?.takeIf { it.isNotBlank() },
                photoUri = photoUri?.takeIf { it.isNotBlank() },
                dirX = dir.x,
                dirY = dir.y,
                dirZ = dir.z,
                radialDistance = radial
            )
            val edge = KadiEdgeEntity(
                edgeId = UUID.randomUUID().toString(),
                fromNodeId = parent.nodeId,
                toNodeId = node.nodeId,
                edgeRelation = relationLabel.trim()
            )
            kadiDao.upsertNode(node)
            kadiDao.upsertEdge(edge)
            node
        }
    }

    /**
     * Safely recomputes Layer 1 branch-wedge 3D coordinates for all connected nodes without
     * altering any Room IDs, labels, contacts, accents, or relationship edges.
     */
    suspend fun relayoutGraph(context: Context): Int = withContext(Dispatchers.IO) {
        val database = db(context)
        val kadiDao = database.kadiDao()
        database.withTransaction {
            val allNodes = kadiDao.getAllNodes()
            val allEdges = kadiDao.getAllEdges()
            val center = allNodes.firstOrNull { it.isCenter || it.nodeId == CENTER_NODE_ID }
                ?: return@withTransaction 0
            val placements = KadiPlacement.computeBranchWedgeLayout(center.nodeId, allNodes, allEdges)
            if (placements.isEmpty()) return@withTransaction 0
            val updated = allNodes.mapNotNull { node ->
                val target = placements[node.nodeId] ?: return@mapNotNull null
                val (dir, radial) = target
                node.copy(
                    dirX = dir.x,
                    dirY = dir.y,
                    dirZ = dir.z,
                    radialDistance = radial
                )
            }
            if (updated.isNotEmpty()) {
                kadiDao.upsertNodes(updated)
            }
            updated.size
        }
    }

    suspend fun updatePerson(
        context: Context,
        nodeId: String,
        displayLabel: String,
        relationLabel: String,
        contextTag: String,
        note: String,
        accentColorHex: String?,
        phoneNumber: String?
    ) = withContext(Dispatchers.IO) {
        val kadiDao = dao(context)
        val existing = kadiDao.getAllNodes().firstOrNull { it.nodeId == nodeId } ?: return@withContext
        kadiDao.upsertNode(
            existing.copy(
                displayLabel = displayLabel.trim().ifBlank { existing.displayLabel },
                relationLabel = relationLabel.trim(),
                contextTag = contextTag.trim(),
                note = note.trim(),
                accentColorHex = accentColorHex,
                phoneNumber = phoneNumber?.trim()?.takeIf { it.isNotBlank() }
            )
        )
    }

    suspend fun addSecondaryLink(
        context: Context,
        fromNodeId: String,
        toNodeId: String,
        edgeRelation: String
    ) = withContext(Dispatchers.IO) {
        if (fromNodeId == toNodeId) return@withContext
        val kadiDao = dao(context)
        val existing = kadiDao.getAllEdges().any {
            (it.fromNodeId == fromNodeId && it.toNodeId == toNodeId) ||
                (it.fromNodeId == toNodeId && it.toNodeId == fromNodeId)
        }
        if (existing) return@withContext
        kadiDao.upsertEdge(
            KadiEdgeEntity(
                edgeId = UUID.randomUUID().toString(),
                fromNodeId = fromNodeId,
                toNodeId = toNodeId,
                edgeRelation = edgeRelation.trim()
            )
        )
    }

    suspend fun deletePerson(
        context: Context,
        nodeId: String,
        reparentChildrenToParent: Boolean
    ) = withContext(Dispatchers.IO) {
        if (nodeId == CENTER_NODE_ID) return@withContext
        val database = db(context)
        val kadiDao = database.kadiDao()
        database.withTransaction {
            val allNodes = kadiDao.getAllNodes()
            val allEdges = kadiDao.getAllEdges()
            val target = allNodes.firstOrNull { it.nodeId == nodeId } ?: return@withTransaction
            if (target.isCenter) return@withTransaction

            if (reparentChildrenToParent) {
                val parentId = allEdges.firstOrNull { it.toNodeId == nodeId }?.fromNodeId ?: CENTER_NODE_ID
                val directChildren = allEdges.filter { it.fromNodeId == nodeId }.map { it.toNodeId }
                for (childId in directChildren) {
                    if (childId != parentId) {
                        val alreadyLinked = allEdges.any {
                            (it.fromNodeId == parentId && it.toNodeId == childId) ||
                                (it.fromNodeId == childId && it.toNodeId == parentId)
                        }
                        if (!alreadyLinked) {
                            kadiDao.upsertEdge(
                                KadiEdgeEntity(
                                    edgeId = UUID.randomUUID().toString(),
                                    fromNodeId = parentId,
                                    toNodeId = childId
                                )
                            )
                        }
                    }
                }
                kadiDao.deleteNodeById(nodeId)
            } else {
                val toDelete = LinkedHashSet<String>()
                val queue = ArrayDeque<String>()
                queue.add(nodeId)
                toDelete.add(nodeId)
                while (queue.isNotEmpty()) {
                    val cur = queue.removeFirst()
                    allEdges.filter { it.fromNodeId == cur }.forEach { edge ->
                        if (edge.toNodeId != CENTER_NODE_ID && toDelete.add(edge.toNodeId)) {
                            queue.add(edge.toNodeId)
                        }
                    }
                }
                toDelete.forEach { kadiDao.deleteNodeById(it) }
            }
        }
    }

    suspend fun resetGraph(context: Context) = withContext(Dispatchers.IO) {
        val kadiDao = dao(context)
        kadiDao.deleteAllEdges()
        kadiDao.deleteAllNonCenterNodes()
        ensureCenterNode(context)
    }

    suspend fun exportGraphJson(context: Context): String = withContext(Dispatchers.IO) {
        val kadiDao = dao(context)
        val nodes = kadiDao.getAllNodes()
        val edges = kadiDao.getAllEdges()
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("nodes", JSONArray().apply {
                nodes.forEach { n ->
                    put(JSONObject().apply {
                        put("nodeId", n.nodeId)
                        put("isCenter", n.isCenter)
                        put("displayLabel", n.displayLabel)
                        put("relationLabel", n.relationLabel)
                        put("contextTag", n.contextTag)
                        put("note", n.note)
                        put("accentColorHex", n.accentColorHex ?: "")
                        put("contactId", n.contactId ?: "")
                        put("lookupKey", n.lookupKey ?: "")
                        put("phoneNumber", n.phoneNumber ?: "")
                        put("dirX", n.dirX.toDouble())
                        put("dirY", n.dirY.toDouble())
                        put("dirZ", n.dirZ.toDouble())
                        put("radialDistance", n.radialDistance.toDouble())
                    })
                }
            })
            put("edges", JSONArray().apply {
                edges.forEach { e ->
                    put(JSONObject().apply {
                        put("edgeId", e.edgeId)
                        put("fromNodeId", e.fromNodeId)
                        put("toNodeId", e.toNodeId)
                        put("edgeRelation", e.edgeRelation)
                    })
                }
            })
        }
        root.toString(2)
    }

    /**
     * Hybrid AI Q&A:
     * 1. Runs deterministic Kotlin Graph BFS + CallInsightsRepository matching FIRST.
     * 2. Optionally passes ONLY a compact grounded summary snippet (<= ~150 tokens) to
     *    a loaded compatible LLM (e.g. Gemma E4B / Qwen2.5) for natural Hinglish/English phrasing.
     * 3. Always falls back instantly to a deterministic factual card when no LLM is available.
     */
    suspend fun answerQuery(
        context: Context,
        snapshot: KadiGraphSnapshot,
        rawQuery: String
    ): KadiQaAnswer = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        val qLower = query.lowercase(Locale.ROOT)
        val nonCenter = snapshot.nodes.filterNot { it.isCenter }
            .mapNotNull { snapshot.nodeInfoById[it.nodeId] }

        if (nonCenter.isEmpty()) {
            return@withContext KadiQaAnswer(
                query = query,
                answerText = "Your Kadi orb has no people yet. Tap the center Me sphere to add your first connection.",
                matchedNodes = emptyList(),
                usedLlm = false
            )
        }

        val isMostTalked = qLower.contains("sabse zyada") || qLower.contains("sabse jyada") ||
            qLower.contains("most talk") || qLower.contains("top") ||
            qLower.contains("longest") || qLower.contains("zyada baat") || qLower.contains("jyada baat")
        val isBranchExpand = qLower.contains("through") || qLower.contains("side") ||
            qLower.contains("branch") || qLower.contains("kaun connected") || qLower.contains("kon connected") ||
            qLower.contains("under ")
        val isConnected = isBranchExpand ||
            qLower.contains("connected") || qLower.contains("connection") ||
            qLower.contains("kaise jude") || qLower.contains("jude") || qLower.contains("jud ") ||
            qLower.contains("rishta") || qLower.contains("relation") || qLower.contains("relationship") ||
            qLower.contains("kaun") || qLower.contains("who is") || qLower.contains("who ") ||
            qLower.contains("kis se") || qLower.contains("kisse") || qLower.contains("link")
        val isLastCall = qLower.contains("last") || qLower.contains("kab") ||
            qLower.contains("recent") || qLower.contains("aakhri")

        val tokens = qLower.split(Regex("[^a-z0-9']+"))
            .filter { it.length >= 2 && it !in STOP_WORDS }

        val wordSplitRegex = Regex("[^a-z0-9']+")
        val scoredMatches = nonCenter.mapNotNull { info ->
            val labelLower = info.node.displayLabel.trim().lowercase(Locale.ROOT)
            val relLower = info.node.relationLabel.trim().lowercase(Locale.ROOT)
            val tagLower = info.node.contextTag.trim().lowercase(Locale.ROOT)
            val noteLower = info.node.note.trim().lowercase(Locale.ROOT)
            val pathLower = info.pathBreadcrumb.lowercase(Locale.ROOT)
            val labelWords = labelLower.split(wordSplitRegex).filter { it.isNotBlank() }.toSet()
            val relWords = relLower.split(wordSplitRegex).filter { it.isNotBlank() }.toSet()

            var score = 0
            if (labelLower.length >= 2 && qLower.contains(labelLower)) {
                score += 12
            }
            for (t in tokens) {
                val isModifier = t in MODIFIER_WORDS
                val wExact = if (isModifier) 2 else 6
                val wSub = if (isModifier) 1 else 3
                when {
                    t in labelWords -> score += wExact
                    labelLower.contains(t) -> score += wSub
                    t.length >= 3 && labelWords.any { it.startsWith(t) || t.startsWith(it) } -> score += wSub
                }
                when {
                    t in relWords -> score += if (isModifier) 2 else 4
                    relLower.contains(t) -> score += if (isModifier) 1 else 2
                }
                if (tagLower.contains(t)) score += 2
                if (noteLower.contains(t)) score += 1
                // Give small boost only for non-modifier ancestor tokens in path
                if (!isModifier && pathLower.contains(t) && !labelLower.contains(t)) score += 1
            }
            if (score > 0) info to score else null
        }.sortedWith(
            compareByDescending<Pair<KadiNodeInfo, Int>> { it.second }
                .thenBy { it.first.hopDepth.let { d -> if (d < 0) 99 else d } }
                .thenByDescending { it.first.callSummary?.lastCallTimestamp ?: 0L }
        )

        val maxScore = scoredMatches.firstOrNull()?.second ?: 0
        val directMatches = if (maxScore >= 5) {
            scoredMatches.filter { it.second >= (maxScore * 0.55f).toInt().coerceAtLeast(3) }.map { it.first }
        } else {
            scoredMatches.map { it.first }
        }

        // Branch expansion if query explicitly asks who is connected through/side/under a node
        val relevant = if (isBranchExpand && directMatches.isNotEmpty()) {
            val roots = directMatches.map { it.node.nodeId }.toSet()
            nonCenter.filter { info ->
                info.node.nodeId in roots || info.pathNodes.any { it.nodeId in roots }
            }.distinctBy { it.node.nodeId }
        } else if (isMostTalked) {
            val pool = if (directMatches.isNotEmpty()) {
                val roots = directMatches.map { it.node.nodeId }.toSet()
                nonCenter.filter { info ->
                    info.node.nodeId in roots || info.pathNodes.any { it.nodeId in roots }
                }.ifEmpty { nonCenter }
            } else nonCenter
            pool.sortedWith(
                compareByDescending<KadiNodeInfo> { it.callSummary?.monthDurationSec ?: 0L }
                    .thenByDescending { it.callSummary?.monthCallCount ?: 0 }
            ).take(4)
        } else if (directMatches.isNotEmpty()) {
            directMatches.take(5)
        } else if (isLastCall) {
            nonCenter.filter { (it.callSummary?.lastCallTimestamp ?: 0L) > 0L }
                .sortedByDescending { it.callSummary?.lastCallTimestamp ?: 0L }
                .take(4)
        } else {
            emptyList()
        }

        val deterministicAnswer = buildDeterministicAnswer(
            isMostTalked = isMostTalked,
            isConnected = isConnected,
            isBranchExpand = isBranchExpand,
            isLastCall = isLastCall,
            relevant = relevant
        )

        // Optional LLM phrasing using ONLY grounded facts (never invent dates/numbers!)
        val candidate = runCatching { ModelSelector.selectConversationalModel(context) }.getOrNull()
        val canUseLlm = candidate != null &&
            relevant.isNotEmpty() &&
            runCatching { ModelSelector.canRunNativeInference(context, candidate) }.getOrDefault(false)

        if (canUseLlm && candidate != null) {
            val snippet = relevant.take(5).joinToString(" | ") { info ->
                val cs = info.callSummary
                val rel = listOf(info.node.relationLabel, info.node.contextTag)
                    .filter { it.isNotBlank() }.joinToString(", ")
                val relSuffix = if (rel.isNotBlank()) " ($rel)" else ""
                val callStr = if (cs != null && cs.lastCallTimestamp > 0L) {
                    "last=${formatShortDateTime(cs.lastCallTimestamp)} ${cs.lastCallSourceLabel}, month=${formatDur(cs.monthDurationSec)} (${cs.monthCallCount} calls)"
                } else "no linked call stats"
                "${info.node.displayLabel}$relSuffix [${info.pathBreadcrumb}]: $callStr"
            }.take(450)

            val systemPrompt = "You are Kadi assistant inside The Dialer. Answer the user's question in 1-2 short natural sentences matching the user's language (Hinglish or English). Use ONLY the provided FACTS. NEVER invent names, dates, or numbers."
            val userPrompt = "FACTS: $snippet\nQUESTION: $query"
            val llmResult = runCatching {
                val (res, _) = InferenceSession.completeFinalStep(
                    context = context,
                    candidate = candidate,
                    systemPrompt = systemPrompt,
                    userInput = userPrompt,
                    maxTokens = 96,
                    timeoutMs = 12_000L
                )
                res.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
            }.getOrNull()

            if (!llmResult.isNullOrBlank()) {
                return@withContext KadiQaAnswer(
                    query = query,
                    answerText = llmResult,
                    matchedNodes = relevant,
                    usedLlm = true,
                    llmLabel = candidate.label
                )
            }
        }

        KadiQaAnswer(
            query = query,
            answerText = deterministicAnswer,
            matchedNodes = relevant,
            usedLlm = false
        )
    }

    private fun buildDeterministicAnswer(
        isMostTalked: Boolean,
        isConnected: Boolean,
        isBranchExpand: Boolean,
        isLastCall: Boolean,
        relevant: List<KadiNodeInfo>
    ): String {
        if (relevant.isEmpty()) {
            return "No matching person or relation found in your Kadi graph yet."
        }
        return when {
            isMostTalked -> {
                val top = relevant.first()
                val cs = top.callSummary
                if (cs == null || (cs.monthCallCount == 0 && cs.monthDurationSec == 0L)) {
                    "Matched ${top.node.displayLabel} (${top.pathBreadcrumb}), but no call records exist for this month."
                } else {
                    "Most talked this month: ${top.node.displayLabel} (${top.pathBreadcrumb}) — ${formatDur(cs.monthDurationSec)} across ${cs.monthCallCount} calls."
                }
            }
            isBranchExpand -> {
                val summary = relevant.joinToString("\n") { info ->
                    val rel = info.node.relationLabel.takeIf { it.isNotBlank() && !it.equals(info.node.displayLabel, ignoreCase = true) }
                    val relTxt = if (rel != null) " [$rel]" else ""
                    "• ${info.pathBreadcrumb}$relTxt"
                }
                "Found ${relevant.size} connected ${if (relevant.size == 1) "person" else "people"}:\n$summary"
            }
            isConnected -> {
                relevant.joinToString("\n") { info ->
                    val pathText = when {
                        info.hopDepth >= 1 -> info.pathBreadcrumb
                        info.isHiddenBridge -> "Me → … → ${info.node.displayLabel}"
                        else -> "${info.node.displayLabel} (unlinked)"
                    }
                    val meta = listOf(info.node.relationLabel, info.node.contextTag)
                        .filter { it.isNotBlank() && !it.equals(info.node.displayLabel, ignoreCase = true) }
                        .joinToString(" • ")
                    val metaStr = if (meta.isNotBlank()) "\n  Relation: $meta" else ""
                    val cs = info.callSummary
                    val callStr = if (cs != null && cs.lastCallTimestamp > 0L) {
                        val src = if (cs.lastCallSourceLabel.isNotBlank()) " via ${cs.lastCallSourceLabel}" else ""
                        "\n  Last call: ${formatShortDateTime(cs.lastCallTimestamp)}$src"
                    } else ""
                    "• ${info.node.displayLabel}: $pathText$metaStr$callStr"
                }
            }
            isLastCall -> {
                relevant.joinToString("\n") { info ->
                    val cs = info.callSummary
                    if (cs != null && cs.lastCallTimestamp > 0L) {
                        val src = if (cs.lastCallSourceLabel.isNotBlank()) " via ${cs.lastCallSourceLabel}" else ""
                        "• ${info.node.displayLabel} (${info.pathBreadcrumb}): Last call ${formatShortDateTime(cs.lastCallTimestamp)}$src"
                    } else {
                        "• ${info.node.displayLabel} (${info.pathBreadcrumb}): No call record linked yet"
                    }
                }
            }
            else -> {
                relevant.joinToString("\n") { info ->
                    val cs = info.callSummary
                    val meta = listOf(info.node.relationLabel, info.node.contextTag)
                        .filter { it.isNotBlank() && !it.equals(info.node.displayLabel, ignoreCase = true) }
                        .joinToString(" • ")
                    val metaStr = if (meta.isNotBlank()) " [$meta]" else ""
                    val tail = if (cs != null && cs.lastCallTimestamp > 0L) {
                        " • Last: ${formatShortDateTime(cs.lastCallTimestamp)}"
                    } else ""
                    "• ${info.node.displayLabel}$metaStr (${info.pathBreadcrumb})$tail"
                }
            }
        }
    }

    private fun formatShortDateTime(ts: Long): String = runCatching {
        SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ts))
    }.getOrDefault("—")

    private fun formatDur(sec: Long): String {
        val s = sec.coerceAtLeast(0L)
        val h = s / 3600L
        val m = (s % 3600L) / 60L
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            m > 0 -> "${m}m"
            s > 0 -> "${s}s"
            else -> "0m"
        }
    }

    private val STOP_WORDS = setOf(
        "se", "ke", "ki", "ka", "ko", "me", "in", "on", "to", "is", "are", "my", "the", "and",
        "or", "for", "of", "apne", "apna", "apni", "maine", "mera", "meri", "mere", "kab", "baat",
        "kiya", "thi", "tha", "hue", "hui", "who", "what", "when", "how", "last", "call", "most",
        "side", "with", "from", "through", "connected", "connection", "kaisa", "kaisi", "kaise",
        "hai", "hain", "ho", "jude", "jud", "rishta", "relation", "relationship", "kisse", "kon",
        "kaun", "sabse", "zyada", "jyada", "tell", "about", "show", "find", "please", "branch",
        "under", "link", "linked"
    )

    private val MODIFIER_WORDS = setOf(
        "bhaiya", "bhai", "didi", "behen", "buaa", "bua", "chacha", "chachi", "mama", "mami",
        "mausa", "mausi", "dada", "dadi", "nana", "nani", "papa", "maa", "mom", "dad",
        "cousin", "friend", "uncle", "aunty", "aunt", "sir", "ji"
    )
}
