package com.modiprincekr.thedialer.kadi

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class KadiVec3(val x: Float, val y: Float, val z: Float) {
    fun length(): Float = sqrt(x * x + y * y + z * z)

    fun normalized(): KadiVec3 {
        val len = length()
        return if (len < 1e-6f) KadiVec3(0f, 0f, 1f) else KadiVec3(x / len, y / len, z / len)
    }

    operator fun plus(o: KadiVec3): KadiVec3 = KadiVec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: KadiVec3): KadiVec3 = KadiVec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float): KadiVec3 = KadiVec3(x * s, y * s, z * s)
    infix fun dot(o: KadiVec3): Float = x * o.x + y * o.y + z * o.z
    infix fun cross(o: KadiVec3): KadiVec3 = KadiVec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
}

/**
 * Unit quaternion for gimbal-lock-free 360-degree 3D sphere rotation.
 */
data class KadiQuat(val w: Float, val x: Float, val y: Float, val z: Float) {
    fun normalized(): KadiQuat {
        val len = sqrt(w * w + x * x + y * y + z * z)
        return if (len < 1e-6f) IDENTITY else KadiQuat(w / len, x / len, y / len, z / len)
    }

    operator fun times(o: KadiQuat): KadiQuat = KadiQuat(
        w = w * o.w - x * o.x - y * o.y - z * o.z,
        x = w * o.x + x * o.w + y * o.z - z * o.y,
        y = w * o.y - x * o.z + y * o.w + z * o.x,
        z = w * o.z + x * o.y - y * o.x + z * o.w
    )

    fun rotate(v: KadiVec3): KadiVec3 {
        // q * (0, v) * q^-1 optimized form
        val u = KadiVec3(x, y, z)
        val t = (u cross v) * 2f
        return v + t * w + (u cross t)
    }

    /**
     * Zero-allocation rotation writing the normalized rotated vector directly into [out] at [offset].
     */
    fun rotateInto(vx: Float, vy: Float, vz: Float, out: FloatArray, offset: Int = 0) {
        val tx = (y * vz - z * vy) * 2f
        val ty = (z * vx - x * vz) * 2f
        val tz = (x * vy - y * vx) * 2f
        val rx = vx + w * tx + (y * tz - z * ty)
        val ry = vy + w * ty + (z * tx - x * tz)
        val rz = vz + w * tz + (x * ty - y * tx)
        val len = sqrt(rx * rx + ry * ry + rz * rz)
        if (len < 1e-6f) {
            out[offset] = 0f
            out[offset + 1] = 0f
            out[offset + 2] = 1f
        } else {
            val inv = 1f / len
            out[offset] = rx * inv
            out[offset + 1] = ry * inv
            out[offset + 2] = rz * inv
        }
    }

    fun slerp(target: KadiQuat, tRaw: Float): KadiQuat {
        val t = tRaw.coerceIn(0f, 1f)
        var bx = target.x
        var by = target.y
        var bz = target.z
        var bw = target.w
        var dot = w * bw + x * bx + y * by + z * bz
        if (dot < 0f) {
            dot = -dot
            bx = -bx
            by = -by
            bz = -bz
            bw = -bw
        }
        if (dot > 0.9995f) {
            return KadiQuat(
                w = w + (bw - w) * t,
                x = x + (bx - x) * t,
                y = y + (by - y) * t,
                z = z + (bz - z) * t
            ).normalized()
        }
        val theta0 = acos(dot.coerceIn(-1f, 1f))
        val sinTheta0 = sin(theta0)
        val theta = theta0 * t
        val sinTheta = sin(theta)
        val s0 = cos(theta) - dot * sinTheta / sinTheta0
        val s1 = sinTheta / sinTheta0
        return KadiQuat(
            w = s0 * w + s1 * bw,
            x = s0 * x + s1 * bx,
            y = s0 * y + s1 * by,
            z = s0 * z + s1 * bz
        ).normalized()
    }

    companion object {
        val IDENTITY = KadiQuat(1f, 0f, 0f, 0f)

        fun fromAxisAngle(axis: KadiVec3, radians: Float): KadiQuat {
            val n = axis.normalized()
            val half = radians * 0.5f
            val s = sin(half)
            return KadiQuat(cos(half), n.x * s, n.y * s, n.z * s).normalized()
        }

        /**
         * Returns the rotation quaternion that aligns [dir] onto +Z (facing the viewer).
         */
        fun lookAtFront(dir: KadiVec3): KadiQuat {
            val from = dir.normalized()
            val to = KadiVec3(0f, 0f, 1f)
            val d = (from dot to).coerceIn(-1f, 1f)
            if (d > 0.9999f) return IDENTITY
            if (d < -0.9999f) return fromAxisAngle(KadiVec3(0f, 1f, 0f), PI.toFloat())
            val axis = (from cross to).normalized()
            val angle = acos(d)
            return fromAxisAngle(axis, angle)
        }
    }
}

object KadiPlacement {
    private const val GOLDEN_ANGLE = 2.3999632f // pi * (3 - sqrt(5))

    /** Adequate orbital standoff so Level-1 anchors clear the central `Me` sphere. */
    const val L1_RADIAL = 1.68f
    const val SHELL_STEP_L2 = 0.72f
    const val SHELL_STEP_L3_PLUS = 0.66f
    const val MAX_RADIAL = 4.6f

    /**
     * Generates decorative evenly-distributed unit points on the central "Me" sphere.
     */
    fun fibonacciSpherePoints(count: Int): List<KadiVec3> {
        if (count <= 0) return emptyList()
        return (0 until count).map { i ->
            val y = 1f - (i.toFloat() / (count - 1).coerceAtLeast(1)) * 2f
            val radius = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = GOLDEN_ANGLE * i
            KadiVec3(cos(theta) * radius, y, sin(theta) * radius).normalized()
        }
    }

    private fun angularDistance(a: KadiVec3, b: KadiVec3): Float {
        val d = (a.normalized() dot b.normalized()).coerceIn(-1f, 1f)
        return acos(d)
    }

    /**
     * Computes a safe cone half-angle (radians) for a Level-1 branch based on its nearest
     * neighboring Level-1 anchor so subtrees cluster inside non-overlapping 3D sectors.
     */
    fun computeBranchConeHalfAngle(
        rootDir: KadiVec3,
        otherL1Dirs: List<KadiVec3>
    ): Float {
        if (otherL1Dirs.isEmpty()) return 0.56f
        val minNeighbor = otherL1Dirs.minOf { angularDistance(rootDir, it) }
        return (minNeighbor * 0.42f).coerceIn(0.22f, 0.56f)
    }

    /**
     * Picks a well-spaced unit direction for a direct Level-1 contact attached to `Me`,
     * maximizing minimum angular separation from existing Level-1 pins while avoiding
     * stacking directly over the +Z / -Z center poles for the first few contacts.
     */
    fun nextLevel1Direction(existingDirs: List<KadiVec3>): KadiVec3 {
        if (existingDirs.isEmpty()) {
            // Upper-right rim of the front hemisphere for immediate clarity
            return KadiVec3(0.84f, -0.44f, 0.31f).normalized()
        }
        val candidates = fibonacciSpherePoints(maxOf(96, existingDirs.size * 12))
        var best = candidates.first()
        var bestScore = -1f
        for (cand in candidates) {
            val minDist = existingDirs.minOf { existing -> angularDistance(cand, existing) }
            // Avoid placing early contacts right on top of the central Me sphere poles
            val polePenalty = if (abs(cand.z) > 0.72f) (abs(cand.z) - 0.72f) * 1.4f else 0f
            val frontRimBias = if (existingDirs.size < 6 && cand.z in 0.10f..0.52f) 0.08f else 0f
            val score = minDist + frontRimBias - polePenalty
            if (score > bestScore) {
                bestScore = score
                best = cand
            }
        }
        return best.normalized()
    }

    /**
     * Clamps [candidate] direction so it stays strictly inside the cone of half-angle
     * [maxAngleRad] around [coneAxis].
     */
    private fun clampInsideCone(candidate: KadiVec3, coneAxis: KadiVec3, maxAngleRad: Float): KadiVec3 {
        val axis = coneAxis.normalized()
        val c = candidate.normalized()
        val cosMax = cos(maxAngleRad)
        val dotVal = (c dot axis).coerceIn(-1f, 1f)
        if (dotVal >= cosMax) return c
        val tangent = c - axis * dotVal
        val tLen = tangent.length()
        val dirTangent = if (tLen < 1e-5f) {
            val ref = if (abs(axis.y) < 0.85f) KadiVec3(0f, 1f, 0f) else KadiVec3(1f, 0f, 0f)
            (axis cross ref).normalized()
        } else {
            tangent * (1f / tLen)
        }
        return (axis * cosMax + dirTangent * sin(maxAngleRad)).normalized()
    }

    /**
     * Fans a Level-2+ child outward from its parent's direction vector inside the owning
     * Level-1 branch's angular cone so sibling clusters never bleed across branches.
     */
    fun nextChildBranch(
        parentDir: KadiVec3,
        parentRadial: Float,
        siblingIndex: Int,
        depth: Int = 2,
        rootBranchDir: KadiVec3? = null,
        otherL1Dirs: List<KadiVec3> = emptyList()
    ): Pair<KadiVec3, Float> {
        val base = parentDir.normalized()
        val coneAxis = rootBranchDir?.normalized() ?: base
        val coneHalfAngle = computeBranchConeHalfAngle(coneAxis, otherL1Dirs)
        val refUp = if (abs(base.y) < 0.85f) KadiVec3(0f, 1f, 0f) else KadiVec3(1f, 0f, 0f)
        val u = (base cross refUp).normalized()
        val v = (base cross u).normalized()
        val azimuth = GOLDEN_ANGLE * (siblingIndex + 1)
        val localSpread = (0.24f + (siblingIndex / 4) * 0.10f).coerceAtMost(coneHalfAngle * 0.88f)
        val rawDir = (base + (u * cos(azimuth) + v * sin(azimuth)) * localSpread).normalized()
        val clampedDir = clampInsideCone(rawDir, coneAxis, coneHalfAngle)
        val shellStep = if (depth <= 2) SHELL_STEP_L2 else SHELL_STEP_L3_PLUS
        val stagger = (siblingIndex % 2) * 0.12f
        val nextRadial = (parentRadial.coerceAtLeast(L1_RADIAL) + shellStep + stagger).coerceAtMost(MAX_RADIAL)
        return clampedDir to nextRadial
    }

    /**
     * Deterministic relationship-aware 3D branch-wedge layout for safe optional "Re-layout".
     * Only computes new `(dir, radialDistance)` coordinates — never touches IDs, edges, or user data.
     */
    fun computeBranchWedgeLayout(
        centerId: String,
        nodes: List<KadiNodeEntity>,
        edges: List<KadiEdgeEntity>
    ): Map<String, Pair<KadiVec3, Float>> {
        val nonCenter = nodes.filterNot { it.isCenter || it.nodeId == centerId }
        if (nonCenter.isEmpty()) return emptyMap()
        val nodeById = nodes.associateBy { it.nodeId }

        // Build adjacency preferring directed outgoing order so parent->child structure is respected
        val adj = HashMap<String, MutableList<String>>(nodes.size)
        for (edge in edges) {
            if (edge.fromNodeId !in nodeById || edge.toNodeId !in nodeById) continue
            adj.getOrPut(edge.fromNodeId) { mutableListOf() }.add(edge.toNodeId)
        }
        for (edge in edges) {
            if (edge.fromNodeId !in nodeById || edge.toNodeId !in nodeById) continue
            val list = adj.getOrPut(edge.toNodeId) { mutableListOf() }
            if (edge.fromNodeId !in list) list.add(edge.fromNodeId)
        }

        // BFS spanning tree from center
        val childrenMap = HashMap<String, MutableList<String>>()
        val depthMap = HashMap<String, Int>()
        val queue = ArrayDeque<String>()
        depthMap[centerId] = 0
        queue.add(centerId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val curDepth = depthMap[cur] ?: 0
            val neighbors = adj[cur].orEmpty()
                .sortedWith(compareBy({ nodeById[it]?.createdAt ?: 0L }, { it }))
            for (next in neighbors) {
                if (next !in depthMap) {
                    depthMap[next] = curDepth + 1
                    childrenMap.getOrPut(cur) { mutableListOf() }.add(next)
                    queue.add(next)
                }
            }
        }

        val l1Ids = childrenMap[centerId].orEmpty()
        if (l1Ids.isEmpty()) return emptyMap()

        // Compute subtree sizes so larger branches get more breathing room on the sphere
        val subtreeSize = HashMap<String, Int>()
        fun calcSize(id: String): Int {
            var count = 1
            for (ch in childrenMap[id].orEmpty()) count += calcSize(ch)
            subtreeSize[id] = count
            return count
        }
        l1Ids.forEach(::calcSize)

        // Seed Level-1 anchors cleanly around the silhouette/equator + full sphere
        val n = l1Ids.size
        val l1Pos = Array(n) { i ->
            val y = if (n == 1) -0.25f else 1f - ((i + 0.5f) / n) * 2f
            val clampedY = if (n <= 8) y * 0.82f else y
            val r = sqrt((1f - clampedY * clampedY).coerceAtLeast(0f))
            val theta = GOLDEN_ANGLE * i + 0.45f
            KadiVec3(cos(theta) * r, clampedY, sin(theta) * r * if (n <= 6) 0.58f else 1f).normalized()
        }

        // Weighted spherical repulsion so large-subtree branches occupy wider angular wedges
        val forces = Array(n) { KadiVec3(0f, 0f, 0f) }
        val weights = FloatArray(n) { i ->
            1f + kotlin.math.ln(subtreeSize[l1Ids[i]]?.coerceAtLeast(1)?.toFloat() ?: 1f) * 0.45f
        }
        repeat(42) { step ->
            val stepSize = 0.22f * (1f - step / 46f)
            for (i in 0 until n) forces[i] = KadiVec3(0f, 0f, 0f)
            for (i in 0 until n) {
                for (j in i + 1 until n) {
                    val diff = l1Pos[i] - l1Pos[j]
                    val distSq = (diff dot diff).coerceAtLeast(0.015f)
                    val rep = (weights[i] * weights[j]) / distSq
                    val f = diff * (rep * 0.08f)
                    forces[i] = forces[i] + f
                    forces[j] = forces[j] - f
                }
            }
            for (i in 0 until n) {
                // Gentle anti-pole bias for small graphs so default view reads clearly
                val zPole = if (n <= 8 && abs(l1Pos[i].z) > 0.72f) -l1Pos[i].z * 0.14f else 0f
                val moved = l1Pos[i] + (forces[i] + KadiVec3(0f, 0f, zPole)) * stepSize
                l1Pos[i] = moved.normalized()
            }
        }

        val result = LinkedHashMap<String, Pair<KadiVec3, Float>>(nonCenter.size)
        val l1DirsList = l1Pos.toList()

        // Recursively assign each Level-1 node's entire subtree strictly within its own cone
        fun placeSubtree(
            nodeId: String,
            nodeDir: KadiVec3,
            nodeRadial: Float,
            depth: Int,
            rootAxis: KadiVec3,
            coneHalfAngle: Float
        ) {
            result[nodeId] = nodeDir to nodeRadial
            val children = childrenMap[nodeId].orEmpty()
            if (children.isEmpty()) return

            val refUp = if (abs(nodeDir.y) < 0.85f) KadiVec3(0f, 1f, 0f) else KadiVec3(1f, 0f, 0f)
            val u = (nodeDir cross refUp).normalized()
            val v = (nodeDir cross u).normalized()
            val shellStep = if (depth == 1) SHELL_STEP_L2 else SHELL_STEP_L3_PLUS
            val count = children.size

            for (idx in children.indices) {
                val childId = children[idx]
                val childDir = if (count == 1 && depth >= 2) {
                    clampInsideCone(nodeDir, rootAxis, coneHalfAngle)
                } else {
                    val angle = (2.0 * PI * idx / count).toFloat() + (depth * 0.55f)
                    val spread = if (count == 1) 0.12f else (coneHalfAngle * 0.72f).coerceIn(0.20f, 0.48f)
                    val raw = (nodeDir + (u * cos(angle) + v * sin(angle)) * spread).normalized()
                    clampInsideCone(raw, rootAxis, coneHalfAngle)
                }
                val stagger = if (count > 2) (idx % 2) * 0.13f else 0f
                val childRadial = (nodeRadial + shellStep + stagger).coerceAtMost(MAX_RADIAL)
                placeSubtree(
                    nodeId = childId,
                    nodeDir = childDir,
                    nodeRadial = childRadial,
                    depth = depth + 1,
                    rootAxis = rootAxis,
                    coneHalfAngle = coneHalfAngle
                )
            }
        }

        for (i in 0 until n) {
            val l1Id = l1Ids[i]
            val l1Dir = l1Pos[i]
            val others = l1DirsList.filterIndexed { idx, _ -> idx != i }
            val coneHalfAngle = computeBranchConeHalfAngle(l1Dir, others)
            placeSubtree(
                nodeId = l1Id,
                nodeDir = l1Dir,
                nodeRadial = L1_RADIAL,
                depth = 1,
                rootAxis = l1Dir,
                coneHalfAngle = coneHalfAngle
            )
        }

        return result
    }
}
