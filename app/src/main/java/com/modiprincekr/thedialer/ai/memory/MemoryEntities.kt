package com.modiprincekr.thedialer.ai.memory

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class MemoryCategory(val label: String) {
    LONG_TERM_CONVERSATION("Conversation"),
    PERSONAL("Personal"),
    BIRTHDAY("Birthday"),
    RELATIONSHIP("Relationship"),
    PREFERENCE("Preference"),
    PROJECT_DECISION("Decision"),
    OPERATIONAL("Operational")
}

enum class MemoryCertainty(val label: String) {
    CONFIRMED_FACT("Confirmed Fact"),
    TEMPORARY_STATEMENT("Temporary"),
    ASSUMPTION("Assumption"),
    UNCERTAIN_INFERENCE("Inferred — Review")
}

enum class MemorySourceType(val label: String) {
    USER_EXPLICIT("User Explicit"),
    CHAT_EXTRACTED("Chat Learned"),
    CONVERSATION_SUMMARY("Session Summary"),
    CONTACTS_SYNC("Contacts Sync"),
    USER_CORRECTED("User Corrected")
}

class AiTypeConverters {
    @TypeConverter
    fun fromMemoryCategory(value: MemoryCategory): String = value.name

    @TypeConverter
    fun toMemoryCategory(raw: String): MemoryCategory =
        runCatching { MemoryCategory.valueOf(raw) }.getOrDefault(MemoryCategory.PERSONAL)

    @TypeConverter
    fun fromMemoryCertainty(value: MemoryCertainty): String = value.name

    @TypeConverter
    fun toMemoryCertainty(raw: String): MemoryCertainty =
        runCatching { MemoryCertainty.valueOf(raw) }.getOrDefault(MemoryCertainty.UNCERTAIN_INFERENCE)

    @TypeConverter
    fun fromMemorySourceType(value: MemorySourceType): String = value.name

    @TypeConverter
    fun toMemorySourceType(raw: String): MemorySourceType =
        runCatching { MemorySourceType.valueOf(raw) }.getOrDefault(MemorySourceType.CHAT_EXTRACTED)
}

@Entity(
    tableName = "conversation_sessions",
    indices = [
        Index(value = ["isActive", "updatedAt"]),
        Index(value = ["updatedAt"])
    ]
)
data class ConversationSessionEntity(
    @PrimaryKey val sessionId: String,
    val title: String,
    val summary: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "conversation_messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId", "timestamp"]),
        Index(value = ["timestamp"]),
        Index(value = ["isSummarized"])
    ]
)
data class ConversationMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val role: String, // "user", "assistant", "system_note"
    val content: String,
    val language: String = "en",
    val modelUsed: String? = null,
    val linkedActionId: String? = null,
    val isSummarized: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memory_records",
    indices = [
        Index(value = ["normalizedKey"]),
        Index(value = ["category"]),
        Index(value = ["certainty"]),
        Index(value = ["lastAccessedAt"]),
        Index(value = ["category", "normalizedKey"])
    ]
)
data class MemoryRecordEntity(
    @PrimaryKey val id: String,
    val category: MemoryCategory,
    val subject: String,
    val normalizedKey: String,
    val content: String,
    val sourceType: MemorySourceType,
    val sourceSessionId: String? = null,
    val certainty: MemoryCertainty = MemoryCertainty.CONFIRMED_FACT,
    val importanceScore: Int = 50,
    val isPinned: Boolean = false,
    val isUserEdited: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastAccessedAt: Long = System.currentTimeMillis()
)

@Fts4(contentEntity = MemoryRecordEntity::class)
@Entity(tableName = "memory_records_fts")
data class MemoryRecordFts4(
    val category: MemoryCategory,
    val subject: String,
    val normalizedKey: String,
    val content: String
)

@Fts4(contentEntity = ConversationMessageEntity::class)
@Entity(tableName = "conversation_messages_fts")
data class ConversationMessageFts4(
    val content: String
)

@Entity(
    tableName = "operational_tasks",
    indices = [
        Index(value = ["status", "dueAtMillis"]),
        Index(value = ["updatedAt"])
    ]
)
data class OperationalTaskEntity(
    @PrimaryKey val taskId: String,
    val taskType: String,
    val title: String,
    val originalRequest: String,
    val normalizedPayload: String,
    val status: String,
    val linkedActionId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val dueAtMillis: Long? = null
)

@Entity(
    tableName = "action_logs",
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["timestamp"]),
        Index(value = ["status"])
    ]
)
data class ActionLogEntity(
    @PrimaryKey val actionId: String,
    val idempotencyKey: String,
    val toolName: String,
    val category: String,
    val title: String,
    val redactedSummary: String,
    val status: String,
    val verificationNote: String = "",
    val undoPayload: String? = null,
    val undoToken: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memory_embeddings",
    foreignKeys = [
        ForeignKey(
            entity = MemoryRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["memoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MemoryEmbeddingEntity(
    @PrimaryKey val memoryId: String,
    val modelId: String,
    val dimensions: Int,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB)
    val vectorBlob: ByteArray,
    val updatedAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MemoryEmbeddingEntity) return false
        return memoryId == other.memoryId &&
            modelId == other.modelId &&
            dimensions == other.dimensions &&
            vectorBlob.contentEquals(other.vectorBlob) &&
            updatedAt == other.updatedAt
    }

    override fun hashCode(): Int {
        var result = memoryId.hashCode()
        result = 31 * result + modelId.hashCode()
        result = 31 * result + dimensions
        result = 31 * result + vectorBlob.contentHashCode()
        result = 31 * result + updatedAt.hashCode()
        return result
    }
}
