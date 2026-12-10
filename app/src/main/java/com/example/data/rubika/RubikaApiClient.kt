package com.example.data.rubika

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class RubikaApiClient {
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private suspend fun postRaw(token: String, method: String, body: JSONObject = JSONObject()): Result<JSONObject> =
        withContext(Dispatchers.IO) {
            val cleanToken = token.trim()
            if (cleanToken.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("توکن ربات خالی است."))
            }
            val url = "https://botapi.rubika.ir/v3/$cleanToken/$method"
            try {
                val request = Request.Builder()
                    .url(url)
                    .post(body.toString().toRequestBody(jsonMediaType))
                    .header("Content-Type", "application/json")
                    .build()
                okHttp.newCall(request).execute().use { response ->
                    val rawText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("خطای سرور روبیکا (${response.code}): ${rawText.take(180)}")
                        )
                    }
                    val root = if (rawText.isNotBlank()) JSONObject(rawText) else JSONObject()
                    val status = root.optString("status", "")
                    if (status.isNotEmpty() && !status.equals("OK", ignoreCase = true)) {
                        val statusDet = root.optString("status_det", status)
                        return@withContext Result.failure(IllegalStateException("خطای API روبیکا: $statusDet"))
                    }
                    val payload = root.optJSONObject("data") ?: root
                    Result.success(payload)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun getMe(token: String): Result<RubikaBotInfo> {
        return postRaw(token, "getMe").mapCatching { payload ->
            val botJson = payload.optJSONObject("bot") ?: payload
            val botId = botJson.optString("bot_id", "")
            val botTitle = botJson.optString("bot_title", "")
            if (botId.isBlank() && botTitle.isBlank()) {
                throw IllegalStateException("توکن نامعتبر است یا اطلاعات ربات یافت نشد.")
            }
            RubikaBotInfo(
                botId = botId.ifBlank { null },
                botTitle = botTitle.ifBlank { null },
                username = botJson.optString("username", "").ifBlank { null },
                description = botJson.optString("description", "").ifBlank { null },
                startMessage = botJson.optString("start_message", "").ifBlank { null },
                shareUrl = botJson.optString("share_url", "").ifBlank { null }
            )
        }
    }

    suspend fun getUpdates(token: String, offsetId: String? = null, limit: Int = 50): Result<RubikaGetUpdatesResult> {
        val body = JSONObject().apply {
            put("limit", limit)
            if (!offsetId.isNullOrBlank()) {
                put("offset_id", offsetId)
            }
        }
        return postRaw(token, "getUpdates", body).map { payload ->
            val updatesArray = payload.optJSONArray("updates") ?: JSONArray()
            val updateAdapter = moshi.adapter(RubikaUpdate::class.java)
            val parsed = buildList {
                for (i in 0 until updatesArray.length()) {
                    val itemObj = updatesArray.optJSONObject(i) ?: continue
                    val parsedItem = runCatching { updateAdapter.fromJson(itemObj.toString()) }.getOrNull()
                    if (parsedItem != null) add(parsedItem)
                }
            }
            val nextOffset = payload.optString("next_offset_id", "").ifBlank { null }
            RubikaGetUpdatesResult(updates = parsed, nextOffsetId = nextOffset)
        }
    }

    suspend fun sendMessage(
        token: String,
        chatId: String,
        text: String,
        inlineKeypad: RubikaKeypad? = null,
        chatKeypad: RubikaKeypad? = null,
        chatKeypadType: String? = null,
        replyToMessageId: String? = null,
        disableNotification: Boolean = false
    ): Result<String> {
        val body = JSONObject().apply {
            put("chat_id", chatId)
            put("text", text)
            put("disable_notification", disableNotification)
            if (!replyToMessageId.isNullOrBlank()) {
                put("reply_to_message_id", replyToMessageId)
            }
            if (inlineKeypad != null) {
                val keypadJson = moshi.adapter(RubikaKeypad::class.java).toJson(inlineKeypad)
                put("inline_keypad", JSONObject(keypadJson))
            }
            if (chatKeypad != null) {
                val keypadJson = moshi.adapter(RubikaKeypad::class.java).toJson(chatKeypad)
                put("chat_keypad", JSONObject(keypadJson))
                put("chat_keypad_type", chatKeypadType ?: "New")
            }
        }
        return postRaw(token, "sendMessage", body).map { payload ->
            payload.optString("message_id", "")
        }
    }

    suspend fun editMessageText(token: String, chatId: String, messageId: String, text: String): Result<Unit> {
        val body = JSONObject().apply {
            put("chat_id", chatId)
            put("message_id", messageId)
            put("text", text)
        }
        return postRaw(token, "editMessageText", body).map { Unit }
    }

    suspend fun deleteMessage(token: String, chatId: String, messageId: String): Result<Unit> {
        val body = JSONObject().apply {
            put("chat_id", chatId)
            put("message_id", messageId)
        }
        return postRaw(token, "deleteMessage", body).map { Unit }
    }

    suspend fun sendPoll(token: String, chatId: String, question: String, options: List<String>): Result<String> {
        val body = JSONObject().apply {
            put("chat_id", chatId)
            put("question", question)
            put("options", JSONArray(options))
        }
        return postRaw(token, "sendPoll", body).map { payload ->
            payload.optString("message_id", "")
        }
    }

    suspend fun setCommands(token: String, commands: List<RubikaBotCommand>): Result<Unit> {
        val array = JSONArray()
        commands.forEach { cmd ->
            array.put(JSONObject().apply {
                put("command", cmd.command.removePrefix("/"))
                put("description", cmd.description)
            })
        }
        val body = JSONObject().apply {
            put("bot_commands", array)
        }
        return postRaw(token, "setCommands", body).map { Unit }
    }

    suspend fun updateBotEndpoints(token: String, url: String, type: String): Result<Unit> {
        val body = JSONObject().apply {
            put("url", url)
            put("type", type)
        }
        return postRaw(token, "updateBotEndpoints", body).map { Unit }
    }

    suspend fun removeChatKeypad(token: String, chatId: String): Result<Unit> {
        val body = JSONObject().apply {
            put("chat_id", chatId)
            put("chat_keypad_type", "Remove")
        }
        return postRaw(token, "editChatKeypad", body).map { Unit }
    }

    suspend fun getChat(token: String, chatId: String): Result<RubikaChatInfo> {
        val body = JSONObject().apply { put("chat_id", chatId) }
        return postRaw(token, "getChat", body).map { payload ->
            val chatObj = payload.optJSONObject("chat") ?: payload
            RubikaChatInfo(
                chatId = chatObj.optString("chat_id", "").ifBlank { null },
                chatType = chatObj.optString("chat_type", "").ifBlank { null },
                firstName = chatObj.optString("first_name", "").ifBlank { null },
                lastName = chatObj.optString("last_name", "").ifBlank { null },
                title = chatObj.optString("title", "").ifBlank { null },
                username = chatObj.optString("username", "").ifBlank { null }
            )
        }
    }

    suspend fun banChatMember(token: String, chatId: String, userId: String): Result<Unit> {
        val body = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
        }
        return postRaw(token, "banChatMember", body).map { Unit }
    }

    suspend fun unbanChatMember(token: String, chatId: String, userId: String): Result<Unit> {
        val body = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
        }
        return postRaw(token, "unbanChatMember", body).map { Unit }
    }
}
