package com.example.data.firestore

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RabotRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر باید ابتدا با حساب گوگل وارد شود.")
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun observeBots(uid: String): Flow<List<BotRecord>> = flow {
        val path = "users/$uid/bots"
        emitAll(
            userRoot(uid).collection("bots")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BotRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFlows(uid: String, botId: String): Flow<List<BotFlowRecord>> = flow {
        val path = "users/$uid/bots/$botId/flows"
        emitAll(
            userRoot(uid).collection("bots").document(botId).collection("flows")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BotFlowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeScripts(uid: String, botId: String): Flow<List<BotScriptRecord>> = flow {
        val path = "users/$uid/bots/$botId/scripts"
        emitAll(
            userRoot(uid).collection("bots").document(botId).collection("scripts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BotScriptRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAutomations(uid: String, botId: String): Flow<List<AutomationRuleRecord>> = flow {
        val path = "users/$uid/bots/$botId/automations"
        emitAll(
            userRoot(uid).collection("bots").document(botId).collection("automations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AutomationRuleRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMembers(uid: String, botId: String): Flow<List<BotMemberRecord>> = flow {
        val path = "users/$uid/bots/$botId/bot_users"
        emitAll(
            userRoot(uid).collection("bots").document(botId).collection("bot_users")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BotMemberRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLogs(uid: String, botId: String): Flow<List<BotLogRecord>> = flow {
        val path = "users/$uid/bots/$botId/logs"
        emitAll(
            userRoot(uid).collection("bots").document(botId).collection("logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BotLogRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAiSettings(uid: String, botId: String): Flow<AiSettingsRecord?> = flow {
        val path = "users/$uid/ai_settings/$botId"
        emitAll(
            userRoot(uid).collection("ai_settings").document(botId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(AiSettingsRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createBot(
        botId: String = "bot_${UUID.randomUUID().toString().replace("-", "").take(12)}",
        botTitle: String,
        username: String,
        rubikaBotId: String,
        description: String,
        tokenPreview: String,
        connectionStatus: String = "CONNECTED",
        activeMode: String = "VISUAL"
    ): Result<String> {
        var docPath = "users/unknown/bots/$botId"
        return try {
            val uid = requireUserId()
            val cleanTitle = botTitle.trim().take(80).ifEmpty { "ربات روبیکا" }
            val ref = userRoot(uid).collection("bots").document(botId)
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "botTitle" to cleanTitle,
                "username" to username.trim().take(64),
                "rubikaBotId" to rubikaBotId.trim().take(128),
                "description" to description.trim().take(500),
                "tokenPreview" to tokenPreview.trim().take(32),
                "connectionStatus" to connectionStatus,
                "activeMode" to activeMode,
                "active" to false,
                "usersCount" to 0L,
                "messagesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(botId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBot(
        botId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        var docPath = "users/unknown/bots/$botId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId)
            docPath = ref.path
            val safeUpdates = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBot(botId: String): Result<Unit> {
        var docPath = "users/unknown/bots/$botId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveFlow(
        botId: String,
        flowId: String = "flow_main",
        title: String,
        nodes: List<Map<String, Any>>,
        edges: List<Map<String, Any>>,
        published: Boolean,
        version: Long
    ): Result<Unit> {
        var docPath = "users/unknown/bots/$botId/flows/$flowId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId).collection("flows").document(flowId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(100).ifEmpty { "جریان اصلی" },
                        "nodes" to nodes.take(100),
                        "edges" to edges.take(200),
                        "published" to published,
                        "version" to version.coerceAtLeast(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "botId" to botId,
                        "title" to title.trim().take(100).ifEmpty { "جریان اصلی" },
                        "nodes" to nodes.take(100),
                        "edges" to edges.take(200),
                        "published" to published,
                        "version" to version.coerceAtLeast(1L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveScript(
        botId: String,
        scriptId: String = "script_main",
        fileName: String,
        code: String,
        version: Long,
        active: Boolean = true
    ): Result<Unit> {
        var docPath = "users/unknown/bots/$botId/scripts/$scriptId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId).collection("scripts").document(scriptId)
            docPath = ref.path
            val existing = ref.get().await()
            val cleanName = fileName.trim().take(64).ifEmpty { "main.rbs" }
            val cleanCode = code.take(100000)
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "fileName" to cleanName,
                        "code" to cleanCode,
                        "version" to version.coerceAtLeast(1L),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "botId" to botId,
                        "fileName" to cleanName,
                        "code" to cleanCode,
                        "version" to version.coerceAtLeast(1L),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAutomation(
        botId: String,
        ruleId: String = "rule_${UUID.randomUUID().toString().replace("-", "").take(10)}",
        title: String,
        triggerType: String,
        triggerValue: String,
        actionType: String,
        actionPayload: String,
        rateLimitPerMin: Long,
        enabled: Boolean
    ): Result<Unit> {
        var docPath = "users/unknown/bots/$botId/automations/$ruleId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId).collection("automations").document(ruleId)
            docPath = ref.path
            val existing = ref.get().await()
            val cleanTitle = title.trim().take(100).ifEmpty { "قانون جدید" }
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "triggerType" to triggerType,
                        "triggerValue" to triggerValue.trim().take(200),
                        "actionType" to actionType,
                        "actionPayload" to actionPayload.trim().take(2000),
                        "rateLimitPerMin" to rateLimitPerMin.coerceIn(1L, 60L),
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "botId" to botId,
                        "title" to cleanTitle,
                        "triggerType" to triggerType,
                        "triggerValue" to triggerValue.trim().take(200),
                        "actionType" to actionType,
                        "actionPayload" to actionPayload.trim().take(2000),
                        "rateLimitPerMin" to rateLimitPerMin.coerceIn(1L, 60L),
                        "enabled" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAutomation(botId: String, ruleId: String): Result<Unit> {
        var docPath = "users/unknown/bots/$botId/automations/$ruleId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId).collection("automations").document(ruleId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertMember(
        botId: String,
        memberId: String,
        chatId: String,
        senderId: String,
        displayName: String,
        username: String = "",
        roleLabel: String = "USER",
        tags: List<String> = emptyList(),
        note: String = "",
        banned: Boolean = false,
        incrementInteraction: Boolean = false
    ): Result<Unit> {
        val safeMemberId = memberId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifEmpty { "member_unknown" }
        var docPath = "users/unknown/bots/$botId/bot_users/$safeMemberId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId).collection("bot_users").document(safeMemberId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to displayName.trim().take(100).ifEmpty { "کاربر روبیکا" },
                    "username" to username.trim().take(64),
                    "roleLabel" to roleLabel,
                    "tags" to tags.take(10),
                    "note" to note.trim().take(500),
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (incrementInteraction) {
                    updates["interactionCount"] = FieldValue.increment(1L)
                }
                ref.update(updates).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "botId" to botId,
                        "chatId" to chatId.trim().take(128).ifEmpty { safeMemberId },
                        "senderId" to senderId.trim().take(128).ifEmpty { safeMemberId },
                        "displayName" to displayName.trim().take(100).ifEmpty { "کاربر روبیکا" },
                        "username" to username.trim().take(64),
                        "roleLabel" to roleLabel,
                        "tags" to tags.take(10),
                        "note" to note.trim().take(500),
                        "banned" to banned,
                        "interactionCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addLog(
        botId: String,
        level: String,
        method: String,
        summary: String,
        chatId: String = ""
    ): Result<Unit> {
        val logId = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        var docPath = "users/unknown/bots/$botId/logs/$logId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("bots").document(botId).collection("logs").document(logId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "botId" to botId,
                    "level" to level,
                    "method" to method.trim().take(64).ifEmpty { "system" },
                    "summary" to summary.trim().take(500).ifEmpty { "رویداد ثبت شد" },
                    "chatId" to chatId.trim().take(128),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAiSettings(settings: AiSettingsRecord): Result<Unit> {
        val botId = settings.botId
        var docPath = "users/unknown/ai_settings/$botId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("ai_settings").document(botId)
            docPath = ref.path
            val existing = ref.get().await()
            val cleanModel = if (settings.modelName in listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite")) {
                settings.modelName
            } else "gemini-4-hydrogen"
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "enabled" to settings.enabled,
                        "modelName" to cleanModel,
                        "creativity" to settings.creativity.coerceIn(0.0, 2.0),
                        "maxLengthLabel" to settings.maxLengthLabel,
                        "personaName" to settings.personaName.trim().take(80).ifEmpty { "دستیار هوشمند" },
                        "tone" to settings.tone,
                        "systemInstruction" to settings.systemInstruction.trim().take(4000),
                        "knowledgeBase" to settings.knowledgeBase.trim().take(8000),
                        "requestsUsed" to settings.requestsUsed.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "botId" to botId,
                        "enabled" to settings.enabled,
                        "modelName" to cleanModel,
                        "creativity" to settings.creativity.coerceIn(0.0, 2.0),
                        "maxLengthLabel" to settings.maxLengthLabel,
                        "personaName" to settings.personaName.trim().take(80).ifEmpty { "دستیار هوشمند" },
                        "tone" to settings.tone,
                        "systemInstruction" to settings.systemInstruction.trim().take(4000),
                        "knowledgeBase" to settings.knowledgeBase.trim().take(8000),
                        "requestsUsed" to settings.requestsUsed.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
