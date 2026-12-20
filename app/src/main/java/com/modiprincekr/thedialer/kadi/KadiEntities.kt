package com.modiprincekr.thedialer.kadi

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "kadi_nodes",
    indices = [
        Index(value = ["contactId"]),
        Index(value = ["phoneNumber"])
    ]
)
data class KadiNodeEntity(
    @PrimaryKey val nodeId: String,
    val isCenter: Boolean = false,
    val displayLabel: String,
    val relationLabel: String = "",
    val contextTag: String = "",
    val note: String = "",
    val accentColorHex: String? = null,
    val contactId: String? = null,
    val lookupKey: String? = null,
    val phoneNumber: String? = null,
    val photoUri: String? = null,
    val dirX: Float = 0f,
    val dirY: Float = 0f,
    val dirZ: Float = 1f,
    val radialDistance: Float = 1.65f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "kadi_edges",
    foreignKeys = [
        ForeignKey(
            entity = KadiNodeEntity::class,
            parentColumns = ["nodeId"],
            childColumns = ["fromNodeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = KadiNodeEntity::class,
            parentColumns = ["nodeId"],
            childColumns = ["toNodeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["fromNodeId"]),
        Index(value = ["toNodeId"]),
        Index(value = ["fromNodeId", "toNodeId"], unique = true)
    ]
)
data class KadiEdgeEntity(
    @PrimaryKey val edgeId: String,
    val fromNodeId: String,
    val toNodeId: String,
    val edgeRelation: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface KadiDao {
    @Query("SELECT * FROM kadi_nodes ORDER BY isCenter DESC, createdAt ASC")
    fun observeNodes(): Flow<List<KadiNodeEntity>>

    @Query("SELECT * FROM kadi_edges ORDER BY createdAt ASC")
    fun observeEdges(): Flow<List<KadiEdgeEntity>>

    @Query("SELECT * FROM kadi_nodes ORDER BY isCenter DESC, createdAt ASC")
    suspend fun getAllNodes(): List<KadiNodeEntity>

    @Query("SELECT * FROM kadi_edges ORDER BY createdAt ASC")
    suspend fun getAllEdges(): List<KadiEdgeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNode(node: KadiNodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNodes(nodes: List<KadiNodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEdge(edge: KadiEdgeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEdges(edges: List<KadiEdgeEntity>)

    @Query("DELETE FROM kadi_nodes WHERE nodeId = :nodeId")
    suspend fun deleteNodeById(nodeId: String)

    @Query("DELETE FROM kadi_edges WHERE (fromNodeId = :a AND toNodeId = :b) OR (fromNodeId = :b AND toNodeId = :a)")
    suspend fun deleteEdgeBetween(a: String, b: String)

    @Query("DELETE FROM kadi_edges")
    suspend fun deleteAllEdges()

    @Query("DELETE FROM kadi_nodes WHERE isCenter = 0")
    suspend fun deleteAllNonCenterNodes()
}
