package com.example

import com.example.data.firestore.AutomationRuleRecord
import com.example.domain.BackendExportHelper
import com.example.domain.BlockType
import com.example.domain.BotAction
import com.example.domain.BotExecutionEngine
import com.example.domain.FlowEdge
import com.example.domain.FlowNode
import com.example.domain.RabotScriptEngine
import com.example.domain.TemplateCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RabotEngineUnitTest {

    @Test
    fun `script engine validates syntax and catches unknown bot method`() {
        val validCode = """
            bot.onCommand("start") {
              bot.sendMessage("سلام", buttons="منو,پشتیبانی")
            }
        """.trimIndent()
        assertTrue(RabotScriptEngine.validate(validCode).isEmpty())

        val invalidCode = """
            bot.onCommand("start") {
              bot.hackSystem("x")
        """.trimIndent()
        val diagnostics = RabotScriptEngine.validate(invalidCode)
        assertTrue(diagnostics.any { it.message.contains("متد ناشناخته") })
        assertTrue(diagnostics.any { it.message.contains("آکولاد") })
    }

    @Test
    fun `script engine evaluates commands, keywords, buttons, and polls`() {
        val code = """
            bot.setCommands("/start:شروع", "/help:راهنما")
            bot.onCommand("start") {
              bot.sendMessage("خوش آمدید", buttons="فروشگاه,پشتیبانی")
            }
            bot.onMessage("نظرسنجی") {
              bot.sendPoll("کیفیت چطور بود؟", "عالی,خوب,ضعیف")
            }
            bot.onButton("btn_0_0") {
              bot.sendMessage("محصولات نمایش داده شد")
            }
        """.trimIndent()

        val commands = RabotScriptEngine.extractCommands(code)
        assertEquals(2, commands.size)
        assertEquals("start", commands.first().command)

        val startActions = RabotScriptEngine.evaluate(code, "/start")
        assertEquals(1, startActions.size)
        val msgAction = startActions.first() as BotAction.SendText
        assertEquals("خوش آمدید", msgAction.text)
        assertEquals(listOf("فروشگاه", "پشتیبانی"), msgAction.buttons)

        val pollActions = RabotScriptEngine.evaluate(code, "نظرسنجی")
        assertTrue(pollActions.first() is BotAction.SendPoll)

        val btnActions = RabotScriptEngine.evaluate(code, "کلیک", buttonId = "btn_0_0")
        assertEquals("محصولات نمایش داده شد", (btnActions.first() as BotAction.SendText).text)
    }

    @Test
    fun `flow engine traverses visual blocks and conditional edges`() {
        val nodes = listOf(
            FlowNode(id = "n1", type = BlockType.START, title = "شروع", payload = "/start", x = 0f, y = 0f),
            FlowNode(id = "n2", type = BlockType.SEND_TEXT, title = "پیام", payload = "سلام دوست عزیز", x = 0f, y = 120f),
            FlowNode(id = "n3", type = BlockType.SEND_BUTTONS, title = "منو", payload = "خرید|پشتیبانی", x = 0f, y = 240f),
            FlowNode(id = "n4", type = BlockType.AI_REPLY, title = "هوش مصنوعی", payload = "", x = 200f, y = 120f)
        )
        val edges = listOf(
            FlowEdge(id = "e1", fromId = "n1", toId = "n2"),
            FlowEdge(id = "e2", fromId = "n2", toId = "n3")
        )

        val actions = BotExecutionEngine.evaluateFlow(nodes, edges, "/start")
        assertEquals(2, actions.size)
        assertEquals("سلام دوست عزیز", (actions[0] as BotAction.SendText).text)
        assertEquals(listOf("خرید", "پشتیبانی"), (actions[1] as BotAction.SendText).buttons)
    }

    @Test
    fun `automation rules and templates produce valid output`() {
        val rules = listOf(
            AutomationRuleRecord(
                id = "r1",
                title = "پاسخ قیمت",
                triggerType = "KEYWORD",
                triggerValue = "قیمت",
                actionType = "SEND_TEXT",
                actionPayload = "لیست قیمت ارسال شد",
                enabled = true
            ),
            AutomationRuleRecord(
                id = "r2",
                title = "غیرفعال",
                triggerType = "KEYWORD",
                triggerValue = "قیمت",
                actionType = "AI_REPLY",
                actionPayload = "",
                enabled = false
            )
        )
        val actions = BotExecutionEngine.evaluateAutomations(rules, "قیمت چنده؟")
        assertEquals(1, actions.size)
        assertEquals("لیست قیمت ارسال شد", (actions.first() as BotAction.SendText).text)

        assertEquals(10, TemplateCatalog.allTemplates.size)
        val serverCode = BackendExportHelper.generateNodeWebhookServer(
            botTitle = "TestBot",
            flowNodes = TemplateCatalog.allTemplates.first().nodes,
            scriptCode = TemplateCatalog.allTemplates.first().scriptCode
        )
        assertTrue(serverCode.contains("https://botapi.rubika.ir/v3/"))
        assertTrue(serverCode.contains("sendMessage"))
    }
}
