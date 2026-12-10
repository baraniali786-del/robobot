package com.example.domain

import com.example.data.ai.GeminiAiRepository
import com.example.data.firestore.AiSettingsRecord
import com.example.data.firestore.AutomationRuleRecord
import com.example.data.rubika.RubikaApiClient
import com.example.data.rubika.RubikaButton
import com.example.data.rubika.RubikaKeypad
import com.example.data.rubika.RubikaKeypadRow

object BotExecutionEngine {
    fun evaluateFlow(
        nodes: List<FlowNode>,
        edges: List<FlowEdge>,
        incomingText: String,
        buttonId: String? = null
    ): List<BotAction> {
        if (nodes.isEmpty()) return emptyList()
        val clean = incomingText.trim()
        val nodeById = nodes.associateBy { it.id }
        val outgoing = edges.groupBy { it.fromId }

        val entryNodes = nodes.filter { node ->
            when (node.type) {
                BlockType.START -> clean == "/start" || clean.startsWith("/start ")
                BlockType.COMMAND -> {
                    val cmd = node.payload.trim().ifEmpty { "/help" }
                    clean == cmd || clean.startsWith("$cmd ")
                }
                BlockType.CONDITION -> {
                    val kw = node.payload.trim()
                    kw.isNotEmpty() && (clean.contains(kw, ignoreCase = true) || (!buttonId.isNullOrBlank() && buttonId == kw))
                }
                BlockType.RECEIVE_MESSAGE -> true
                else -> false
            }
        }

        val startTrigger = entryNodes.firstOrNull { it.type != BlockType.RECEIVE_MESSAGE }
            ?: entryNodes.firstOrNull { it.type == BlockType.RECEIVE_MESSAGE }
            ?: return emptyList()

        val actions = mutableListOf<BotAction>()
        val visited = mutableSetOf<String>()
        val queue = ArrayDeque<FlowNode>()
        queue.add(startTrigger)

        while (queue.isNotEmpty() && visited.size < 30) {
            val current = queue.removeFirst()
            if (!visited.add(current.id)) continue

            when (current.type) {
                BlockType.SEND_TEXT -> {
                    if (current.payload.isNotBlank()) {
                        actions.add(BotAction.SendText(current.payload))
                    }
                }
                BlockType.SEND_BUTTONS -> {
                    val parts = current.payload.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (parts.isNotEmpty()) {
                        actions.add(BotAction.SendText("لطفاً یکی از گزینه‌های زیر را انتخاب کنید:", parts))
                    }
                }
                BlockType.SEND_POLL -> {
                    val parts = current.payload.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (parts.size >= 3) {
                        actions.add(BotAction.SendPoll(parts.first(), parts.drop(1)))
                    }
                }
                BlockType.SEND_FILE, BlockType.SEND_IMAGE -> {
                    actions.add(BotAction.SendText("ارسال رسانه: ${current.payload}"))
                }
                BlockType.GET_USER_DATA -> {
                    if (current.payload.isNotBlank()) {
                        actions.add(BotAction.SendText(current.payload))
                    }
                }
                BlockType.SAVE_DATA -> {
                    val kv = current.payload.split("=", limit = 2)
                    actions.add(BotAction.SaveUserData(kv.getOrElse(0) { "data" }, kv.getOrElse(1) { clean }))
                }
                BlockType.AI_REPLY -> {
                    actions.add(BotAction.AskAi(clean))
                }
                BlockType.END -> break
                else -> Unit
            }

            val nextEdges = outgoing[current.id].orEmpty()
            for (edge in nextEdges) {
                val target = nodeById[edge.toId] ?: continue
                if (target.type == BlockType.CONDITION && target.payload.isNotBlank()) {
                    if (!clean.contains(target.payload, ignoreCase = true) && buttonId != target.payload) {
                        continue
                    }
                }
                queue.add(target)
            }
        }
        return actions
    }

    fun evaluateAutomations(
        rules: List<AutomationRuleRecord>,
        incomingText: String
    ): List<BotAction> {
        val actions = mutableListOf<BotAction>()
        val clean = incomingText.trim()
        rules.filter { it.enabled }.forEach { rule ->
            val matched = when (rule.triggerType) {
                "KEYWORD" -> rule.triggerValue.isNotBlank() && clean.contains(rule.triggerValue, ignoreCase = true)
                "COMMAND" -> {
                    val cmd = rule.triggerValue.trim()
                    cmd.isNotBlank() && (clean == cmd || clean.startsWith("$cmd "))
                }
                "NEW_USER" -> clean == "/start"
                else -> false
            }
            if (matched) {
                when (rule.actionType) {
                    "SEND_TEXT" -> actions.add(BotAction.SendText(rule.actionPayload))
                    "SEND_POLL" -> {
                        val parts = rule.actionPayload.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }
                        if (parts.size >= 3) {
                            actions.add(BotAction.SendPoll(parts.first(), parts.drop(1)))
                        }
                    }
                    "AI_REPLY" -> actions.add(BotAction.AskAi(clean))
                    "TAG_USER" -> actions.add(BotAction.SaveUserData("tag", rule.actionPayload))
                }
            }
        }
        return actions
    }

    suspend fun dispatchActionsToRubika(
        rubikaClient: RubikaApiClient,
        aiRepository: GeminiAiRepository,
        token: String,
        chatId: String,
        replyToMessageId: String?,
        actions: List<BotAction>,
        aiSettings: AiSettingsRecord,
        onLog: suspend (level: String, method: String, summary: String) -> Unit
    ) {
        for (action in actions) {
            when (action) {
                is BotAction.SendText -> {
                    val keypad = if (action.buttons.isNotEmpty()) {
                        val rows = action.buttons.chunked(2).mapIndexed { rIdx, rowButtons ->
                            RubikaKeypadRow(
                                buttons = rowButtons.mapIndexed { cIdx, label ->
                                    RubikaButton(
                                        id = "btn_${rIdx}_$cIdx",
                                        type = "Simple",
                                        buttonText = label
                                    )
                                }
                            )
                        }
                        RubikaKeypad(rows = rows)
                    } else null

                    val res = rubikaClient.sendMessage(
                        token = token,
                        chatId = chatId,
                        text = action.text,
                        inlineKeypad = keypad,
                        replyToMessageId = replyToMessageId
                    )
                    if (res.isSuccess) {
                        onLog("SUCCESS", "sendMessage", "پاسخ ارسال شد: ${action.text.take(40)}")
                    } else {
                        onLog("ERROR", "sendMessage", res.exceptionOrNull()?.message ?: "خطا در ارسال پیام")
                    }
                }
                is BotAction.SendPoll -> {
                    val res = rubikaClient.sendPoll(token, chatId, action.question, action.options)
                    if (res.isSuccess) {
                        onLog("SUCCESS", "sendPoll", "نظرسنجی ارسال شد: ${action.question}")
                    } else {
                        onLog("ERROR", "sendPoll", res.exceptionOrNull()?.message ?: "خطا در ارسال نظرسنجی")
                    }
                }
                is BotAction.AskAi -> {
                    val aiReply = aiRepository.generateSingleReply(aiSettings, action.prompt)
                    aiReply.onSuccess { text ->
                        val sendRes = rubikaClient.sendMessage(token, chatId, text, replyToMessageId = replyToMessageId)
                        if (sendRes.isSuccess) {
                            onLog("SUCCESS", "geminiAi", "پاسخ هوشمند جمنای ارسال شد")
                        } else {
                            onLog("ERROR", "sendMessage", sendRes.exceptionOrNull()?.message ?: "خطا در ارسال پاسخ هوش مصنوعی")
                        }
                    }.onFailure { err ->
                        onLog("ERROR", "geminiAi", err.message ?: "خطای جمنای")
                    }
                }
                is BotAction.SetCommands -> {
                    val res = rubikaClient.setCommands(token, action.commands)
                    if (res.isSuccess) {
                        onLog("SUCCESS", "setCommands", "فهرست دستورات در روبیکا ثبت شد")
                    } else {
                        onLog("ERROR", "setCommands", res.exceptionOrNull()?.message ?: "خطا در ثبت دستورات")
                    }
                }
                is BotAction.SaveUserData -> {
                    onLog("INFO", "saveData", "ذخیره داده کاربر: ${action.key}=${action.value}")
                }
            }
        }
    }
}
