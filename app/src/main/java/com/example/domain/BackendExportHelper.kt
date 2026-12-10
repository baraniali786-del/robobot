package com.example.domain

object BackendExportHelper {
    fun generateNodeWebhookServer(botTitle: String, flowNodes: List<FlowNode>, scriptCode: String): String {
        val startReply = flowNodes.firstOrNull { it.type == BlockType.SEND_TEXT }?.payload
            ?: "سلام! ربات $botTitle آماده پاسخگویی است."
        return """
const express = require('express');
const app = express();
app.use(express.json());

const BOT_TOKEN = process.env.RUBIKA_BOT_TOKEN;
const RUBIKA_API = `https://botapi.rubika.ir/v3/${'$'}{BOT_TOKEN}`;

async function callRubika(method, payload) {
  const res = await fetch(`${'$'}{RUBIKA_API}/${'$'}{method}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  return res.json();
}

app.post('/wk/receiveUpdate', async (req, res) => {
  const update = req.body.update || {};
  const chatId = update.chat_id;
  const text = update.new_message?.text || '';
  if (chatId && text === '/start') {
    await callRubika('sendMessage', {
      chat_id: chatId,
      text: ${'"'}${startReply.replace("\"", "\\\"")}${'"'}
    });
  }
  res.json({ status: 'OK' });
});

app.post('/wk/receiveInlineMessage', async (req, res) => {
  const msg = req.body.inline_message || {};
  if (msg.chat_id) {
    await callRubika('sendMessage', {
      chat_id: msg.chat_id,
      text: 'درخواست دکمه شیشه‌ای ثبت شد.'
    });
  }
  res.json({ status: 'OK' });
});

app.listen(process.env.PORT || 8080);

/* Embedded RabotScript Reference:
${scriptCode.take(600)}
*/
        """.trimIndent()
    }
}
