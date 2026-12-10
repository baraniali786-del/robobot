package com.example.data.ai

import android.util.Log
import com.example.data.firestore.AiSettingsRecord
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class GeneratedFlowDraft(
    val title: String,
    val nodes: List<Map<String, Any>>,
    val edges: List<Map<String, Any>>
)

class GeminiAiRepository {
    private val primaryChatModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val flowSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Persian title for the bot workflow"),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = listOf(
                                "START",
                                "COMMAND",
                                "RECEIVE_MESSAGE",
                                "CONDITION",
                                "SEND_TEXT",
                                "SEND_BUTTONS",
                                "SEND_POLL",
                                "AI_REPLY",
                                "END"
                            )
                        ),
                        "title" to Schema.string(description = "Short Persian label"),
                        "payload" to Schema.string(description = "Command, condition keyword, or reply text")
                    )
                ),
                description = "Ordered steps of the Rubika bot flow"
            )
        )
    )

    private fun flowConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = flowSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryFlowModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = flowConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackFlowModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = flowConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        temperature: Float? = null,
        systemPrompt: String? = null
    ): GenerativeModel {
        val sysContent = systemPrompt?.takeIf { it.isNotBlank() }?.let { content { text(it) } }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                if (temperature != null) {
                    this.temperature = temperature
                }
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sysContent
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildSystemPrompt(settings: AiSettingsRecord): String {
        val toneDesc = when (settings.tone) {
            "PROFESSIONAL" -> "رسمی، دقیق و حرفه‌ای"
            "CONCISE" -> "کوتاه، مستقیم و کاربردی"
            "SUPPORT" -> "پشتیبان دلسوز، صبور و راه‌حل‌محور"
            else -> "صمیمی، محترمانه و روان"
        }
        val lengthDesc = when (settings.maxLengthLabel) {
            "SHORT" -> "پاسخ‌ها را خیلی کوتاه (۱ تا ۲ جمله) بنویس."
            "DETAILED" -> "پاسخ‌ها را کامل و با جزئیات مفید بنویس."
            else -> "پاسخ‌ها را در اندازه متعادل بنویس."
        }
        return buildString {
            appendLine("تو ربات هوشمند پیام‌رسان روبیکا با نام «${settings.personaName}» هستی.")
            appendLine("لحن پاسخگویی: $toneDesc")
            appendLine(lengthDesc)
            appendLine("از هیچ ایموجی استفاده نکن.")
            if (settings.systemInstruction.isNotBlank()) {
                appendLine("دستورالعمل اختصاصی مدیر: ${settings.systemInstruction}")
            }
            if (settings.knowledgeBase.isNotBlank()) {
                appendLine("پایگاه دانش اختصاصی ربات:")
                appendLine(settings.knowledgeBase)
            }
        }
    }

    fun streamBotReply(
        settings: AiSettingsRecord,
        history: List<Pair<String, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val systemPrompt = buildSystemPrompt(settings)
        val temp = settings.creativity.toFloat().coerceIn(0f, 1.5f)
        val preferredPrimary = if (settings.modelName == "gemini-3.5-flash-lite") {
            createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, temp, systemPrompt)
        } else {
            createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, temp, systemPrompt)
        }
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, temp, systemPrompt)
        val chatHistory: List<Content> = history.takeLast(12).map { (role, text) ->
            content(role) { text(text) }
        }

        val full = runWithFallback(preferredPrimary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (full.isBlank()) {
            throw IllegalStateException("مدل هوش مصنوعی پاسخی برنگرداند.")
        }
    }

    suspend fun generateSingleReply(
        settings: AiSettingsRecord,
        userMessage: String
    ): Result<String> {
        return try {
            val systemPrompt = buildSystemPrompt(settings)
            val temp = settings.creativity.toFloat().coerceIn(0f, 1.5f)
            val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, temp, systemPrompt)
            val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, temp, systemPrompt)
            val text = runWithFallback(primary, fallback) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(userMessage).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (text.isBlank()) Result.failure(IllegalStateException("پاسخ خالی از هوش مصنوعی"))
            else Result.success(text.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI single reply failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateFlowFromPrompt(description: String): Result<GeneratedFlowDraft> {
        return try {
            val prompt = "برای پیام‌رسان روبیکا یک فلوچارت منطقی ربات بر اساس این درخواست فارسی بساز (بدون ایموجی): $description"
            val jsonStr = runWithFallback(primaryFlowModel, fallbackFlowModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("خروجی ساختاریافته دریافت نشد."))
            }
            val root = JSONObject(jsonStr)
            val title = root.optString("title", "جریان پیشنهادی هوش مصنوعی")
            val steps = root.optJSONArray("steps") ?: return Result.failure(IllegalStateException("مراحل جریان خالی است."))
            val nodes = mutableListOf<Map<String, Any>>()
            val edges = mutableListOf<Map<String, Any>>()
            for (i in 0 until steps.length()) {
                val step = steps.optJSONObject(i) ?: continue
                val id = "n_${i + 1}"
                val type = step.optString("type", "SEND_TEXT")
                val stepTitle = step.optString("title", "مرحله ${i + 1}")
                val payload = step.optString("payload", "")
                val col = i % 2
                val row = i / 2
                nodes.add(
                    mapOf(
                        "id" to id,
                        "type" to type,
                        "title" to stepTitle,
                        "payload" to payload,
                        "x" to (40.0 + col * 240.0),
                        "y" to (40.0 + row * 165.0)
                    )
                )
                if (i > 0) {
                    edges.add(
                        mapOf(
                            "id" to "e_$i",
                            "fromId" to "n_$i",
                            "toId" to id
                        )
                    )
                }
            }
            Result.success(GeneratedFlowDraft(title = title, nodes = nodes, edges = edges))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI flow generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateScriptFromPrompt(description: String): Result<String> {
        return try {
            val prompt = """
                یک اسکریپت کامل RabotScript برای ربات روبیکا بنویس.
                توابع مجاز داخلی که به API واقعی روبیکا نگاشت می‌شوند:
                bot.setCommands("/start:شروع ربات", "/help:راهنما")
                bot.onCommand("start") { bot.sendMessage("متن خوشامد", buttons="دکمه۱,دکمه۲") }
                bot.onMessage("کلمه_کلیدی") { bot.sendMessage("پاسخ") }
                bot.onButton("btn_1") { bot.sendPoll("سوال", "گزینه۱,گزینه۲") }
                bot.onAnyMessage() { bot.askAi() }
                بدون ایموجی و بدون توضیحات اضافه فقط کد تمیز بنویس.
                درخواست کاربر: $description
            """.trimIndent()
            val code = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val cleaned = code.trim()
                .removePrefix("```rabotscript")
                .removePrefix("```kotlin")
                .removePrefix("```javascript")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            if (cleaned.isBlank()) Result.failure(IllegalStateException("کدی تولید نشد."))
            else Result.success(cleaned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI script generation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "GeminiAiRepository"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
