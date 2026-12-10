package com.example.data.firestore

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class BotRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botTitle: String = "",
    val username: String = "",
    val rubikaBotId: String = "",
    val description: String = "",
    val tokenPreview: String = "",
    val connectionStatus: String = "CONNECTED",
    val activeMode: String = "VISUAL",
    val active: Boolean = false,
    val usersCount: Long = 0L,
    val messagesCount: Long = 0L,
    val lastActivityAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotFlowRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botId: String = "",
    val title: String = "جریان اصلی ربات",
    val nodes: List<Map<String, Any>> = emptyList(),
    val edges: List<Map<String, Any>> = emptyList(),
    val published: Boolean = true,
    val version: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotScriptRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botId: String = "",
    val fileName: String = "main.rbs",
    val code: String = "",
    val version: Long = 1L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutomationRuleRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botId: String = "",
    val title: String = "",
    val triggerType: String = "KEYWORD",
    val triggerValue: String = "",
    val actionType: String = "SEND_TEXT",
    val actionPayload: String = "",
    val rateLimitPerMin: Long = 20L,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotMemberRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botId: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val displayName: String = "",
    val username: String = "",
    val roleLabel: String = "USER",
    val tags: List<String> = emptyList(),
    val note: String = "",
    val banned: Boolean = false,
    val interactionCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotLogRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botId: String = "",
    val level: String = "INFO",
    val method: String = "",
    val summary: String = "",
    val chatId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiSettingsRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botId: String = "",
    val enabled: Boolean = false,
    val modelName: String = "gemini-4-hydrogen",
    val creativity: Double = 0.7,
    val maxLengthLabel: String = "MEDIUM",
    val personaName: String = "دستیار هوشمند روبیکا",
    val tone: String = "FRIENDLY",
    val systemInstruction: String = "به زبان فارسی روان، دقیق و محترمانه پاسخ بده.",
    val knowledgeBase: String = "",
    val requestsUsed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
