package com.example.domain

import com.example.data.rubika.RubikaBotCommand

data class ScriptDiagnostic(
    val line: Int,
    val message: String,
    val isError: Boolean = true
)

sealed interface BotAction {
    data class SendText(val text: String, val buttons: List<String> = emptyList()) : BotAction
    data class SendPoll(val question: String, val options: List<String>) : BotAction
    data class SetCommands(val commands: List<RubikaBotCommand>) : BotAction
    data class AskAi(val prompt: String) : BotAction
    data class SaveUserData(val key: String, val value: String) : BotAction
}

object RabotScriptEngine {
    private val allowedFunctions = setOf(
        "bot.sendMessage",
        "bot.sendPhoto",
        "bot.sendFile",
        "bot.sendPoll",
        "bot.getUpdates",
        "bot.setCommands",
        "bot.onMessage",
        "bot.onCommand",
        "bot.onButton",
        "bot.onAnyMessage",
        "bot.getUser",
        "bot.saveData",
        "bot.askAi",
        "bot.banMember"
    )

    val snippets: List<Pair<String, String>> = listOf(
        "onCommand" to "bot.onCommand(\"start\") {\n  bot.sendMessage(\"سلام! به ربات خوش آمدید.\", buttons=\"منو,پشتیبانی\")\n}",
        "onMessage" to "bot.onMessage(\"قیمت\") {\n  bot.sendMessage(\"لیست قیمت به‌روز ارسال شد.\")\n}",
        "onButton" to "bot.onButton(\"btn_1\") {\n  bot.sendMessage(\"دکمه اول انتخاب شد.\")\n}",
        "sendPoll" to "bot.sendPoll(\"نظرسنجی کیفیت\", \"عالی,خوب,متوسط\")",
        "setCommands" to "bot.setCommands(\"/start:شروع ربات\", \"/help:راهنما\")",
        "askAi" to "bot.onAnyMessage() {\n  bot.askAi()\n}"
    )

    fun validate(code: String): List<ScriptDiagnostic> {
        val diagnostics = mutableListOf<ScriptDiagnostic>()
        val lines = code.lines()
        var braceBalance = 0
        lines.forEachIndexed { idx, raw ->
            val lineNum = idx + 1
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) return@forEachIndexed
            braceBalance += line.count { it == '{' }
            braceBalance -= line.count { it == '}' }
            if (braceBalance < 0) {
                diagnostics.add(ScriptDiagnostic(lineNum, "آکولاد بسته اضافه وجود دارد"))
                braceBalance = 0
            }
            val openParens = line.count { it == '(' }
            val closeParens = line.count { it == ')' }
            if (openParens != closeParens) {
                diagnostics.add(ScriptDiagnostic(lineNum, "تعداد پرانتزهای باز و بسته برابر نیست"))
            }
            if (line.contains("bot.")) {
                val match = Regex("(bot\\.[a-zA-Z0-9_]+)").find(line)
                if (match != null && match.value !in allowedFunctions) {
                    diagnostics.add(ScriptDiagnostic(lineNum, "متد ناشناخته در رابط داخلی: ${match.value}"))
                }
            }
            if (line.contains("System.") || line.contains("Runtime.") || line.contains("ProcessBuilder")) {
                diagnostics.add(ScriptDiagnostic(lineNum, "دسترسی مستقیم به سیستم‌عامل در محیط ایزوله مجاز نیست"))
            }
        }
        if (braceBalance > 0) {
            diagnostics.add(ScriptDiagnostic(lines.size.coerceAtLeast(1), "آکولاد باز بسته نشده است"))
        }
        return diagnostics
    }

    fun extractCommands(code: String): List<RubikaBotCommand> {
        val result = mutableListOf<RubikaBotCommand>()
        val cmdRegex = Regex("bot\\.setCommands\\(([^)]*)\\)")
        cmdRegex.findAll(code).forEach { m ->
            val args = m.groupValues[1]
            Regex("\"([^\"]+)\"").findAll(args).forEach { q ->
                val parts = q.groupValues[1].split(":", limit = 2)
                if (parts.size == 2) {
                    result.add(RubikaBotCommand(parts[0].removePrefix("/").trim(), parts[1].trim()))
                }
            }
        }
        val onCmdRegex = Regex("bot\\.onCommand\\(\"([^\"]+)\"\\)")
        onCmdRegex.findAll(code).forEach { m ->
            val cmd = m.groupValues[1].removePrefix("/").trim()
            if (cmd.isNotBlank() && result.none { it.command == cmd }) {
                result.add(RubikaBotCommand(cmd, "دستور $cmd"))
            }
        }
        return result
    }

    fun evaluate(code: String, incomingText: String, buttonId: String? = null): List<BotAction> {
        val actions = mutableListOf<BotAction>()
        val cleanInput = incomingText.trim()
        val blocks = parseBlocks(code)
        var steps = 0

        for (block in blocks) {
            if (++steps > 40) break
            val matched = when (block.handlerType) {
                "onCommand" -> {
                    val target = block.arg.removePrefix("/")
                    cleanInput == "/$target" || cleanInput.startsWith("/$target ")
                }
                "onMessage" -> {
                    block.arg.isNotBlank() && cleanInput.contains(block.arg, ignoreCase = true)
                }
                "onButton" -> {
                    !buttonId.isNullOrBlank() && (buttonId == block.arg || cleanInput == block.arg)
                }
                "onAnyMessage" -> true
                else -> false
            }
            if (matched) {
                actions.addAll(parseActionsInBody(block.body, cleanInput))
                if (block.handlerType != "onAnyMessage") break
            }
        }
        return actions
    }

    private data class HandlerBlock(
        val handlerType: String,
        val arg: String,
        val body: String
    )

    private fun parseBlocks(code: String): List<HandlerBlock> {
        val blocks = mutableListOf<HandlerBlock>()
        val regex = Regex("bot\\.(onCommand|onMessage|onButton|onAnyMessage)\\((?:\"([^\"]*)\")?\\)\\s*\\{([^}]*)\\}")
        regex.findAll(code).forEach { match ->
            blocks.add(
                HandlerBlock(
                    handlerType = match.groupValues[1],
                    arg = match.groupValues[2],
                    body = match.groupValues[3]
                )
            )
        }
        return blocks
    }

    private fun parseActionsInBody(body: String, incomingText: String): List<BotAction> {
        val actions = mutableListOf<BotAction>()
        val msgRegex = Regex("bot\\.sendMessage\\(\\s*\"([^\"]*)\"(?:\\s*,\\s*buttons\\s*=\\s*\"([^\"]*)\")?\\s*\\)")
        msgRegex.findAll(body).forEach { m ->
            val text = m.groupValues[1].replace("{input}", incomingText)
            val buttons = m.groupValues[2]
                .split(",", "|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            actions.add(BotAction.SendText(text, buttons))
        }
        val pollRegex = Regex("bot\\.sendPoll\\(\\s*\"([^\"]*)\"\\s*,\\s*\"([^\"]*)\"\\s*\\)")
        pollRegex.findAll(body).forEach { m ->
            val opts = m.groupValues[2].split(",", "|").map { it.trim() }.filter { it.isNotEmpty() }
            if (opts.size >= 2) {
                actions.add(BotAction.SendPoll(m.groupValues[1], opts))
            }
        }
        val saveRegex = Regex("bot\\.saveData\\(\\s*\"([^\"]*)\"\\s*,\\s*\"([^\"]*)\"\\s*\\)")
        saveRegex.findAll(body).forEach { m ->
            actions.add(BotAction.SaveUserData(m.groupValues[1], m.groupValues[2].replace("{input}", incomingText)))
        }
        if (body.contains("bot.askAi(")) {
            actions.add(BotAction.AskAi(incomingText))
        }
        return actions
    }
}
