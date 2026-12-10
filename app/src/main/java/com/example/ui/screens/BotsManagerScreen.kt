package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firestore.BotRecord
import com.example.ui.RabotViewModel
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseError

@Composable
fun BotsManagerScreen(
    viewModel: RabotViewModel,
    bots: List<BotRecord>,
    selectedBotId: String?,
    pollingBotId: String?,
    isBusy: Boolean,
    showAddDialogInitially: Boolean = false,
    onAddDialogDismissed: () -> Unit = {}
) {
    var showAddDialog by remember(showAddDialogInitially) { mutableStateOf(showAddDialogInitially) }
    var tokenDialogBotId by remember { mutableStateOf<String?>(null) }
    var sendDialogBotId by remember { mutableStateOf<String?>(null) }
    var webhookDialogBotId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_bot_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "افزودن ربات جدید")
            }
        }
    ) { padding ->
        if (bots.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_empty_bots),
                        contentDescription = "بدون ربات",
                        modifier = Modifier.size(140.dp)
                    )
                    Text(
                        text = "هنوز رباتی اضافه نشده است",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "توکن دریافتی از @BotFather روبیکا را وارد کنید یا یک پروژه پیش‌نویس برای طراحی بسازید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("empty_add_bot_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("افزودن اولین ربات")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                items(bots, key = { it.id }) { bot ->
                    val isSelected = bot.id == selectedBotId
                    val isPolling = bot.id == pollingBotId
                    BotManageCard(
                        bot = bot,
                        isSelected = isSelected,
                        isPolling = isPolling,
                        onSelect = { viewModel.selectBot(bot.id) },
                        onTogglePolling = { viewModel.toggleLivePolling(bot) },
                        onModeChange = { mode -> viewModel.setBotMode(bot.id, mode) },
                        onAttachToken = { tokenDialogBotId = bot.id },
                        onSendMessage = { sendDialogBotId = bot.id },
                        onSetupWebhook = { webhookDialogBotId = bot.id },
                        onDelete = { viewModel.deleteBot(bot.id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddBotDialog(
            isBusy = isBusy,
            onDismiss = {
                showAddDialog = false
                onAddDialogDismissed()
            },
            onConnectToken = { token, title ->
                viewModel.verifyAndCreateBot(token, title)
                showAddDialog = false
                onAddDialogDismissed()
            },
            onCreateDraft = { title, username, desc ->
                viewModel.createDraftBot(title, username, desc)
                showAddDialog = false
                onAddDialogDismissed()
            }
        )
    }

    tokenDialogBotId?.let { botId ->
        AttachTokenDialog(
            onDismiss = { tokenDialogBotId = null },
            onConfirm = { token ->
                viewModel.attachTokenToExistingBot(botId, token)
                tokenDialogBotId = null
            }
        )
    }

    sendDialogBotId?.let { botId ->
        ManualSendDialog(
            onDismiss = { sendDialogBotId = null },
            onSend = { chatId, text ->
                viewModel.sendManualRubikaMessage(botId, chatId, text)
                sendDialogBotId = null
            }
        )
    }

    webhookDialogBotId?.let { botId ->
        WebhookSetupDialog(
            onDismiss = { webhookDialogBotId = null },
            onConfirm = { url, type ->
                viewModel.registerWebhookEndpoint(botId, url, type)
                webhookDialogBotId = null
            }
        )
    }
}

@Composable
private fun BotManageCard(
    bot: BotRecord,
    isSelected: Boolean,
    isPolling: Boolean,
    onSelect: () -> Unit,
    onTogglePolling: () -> Unit,
    onModeChange: (String) -> Unit,
    onAttachToken: () -> Unit,
    onSendMessage: () -> Unit,
    onSetupWebhook: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val connected = bot.connectionStatus == "CONNECTED"

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (connected) EmeraldSuccess else RoseError)
                    )
                    Column {
                        Text(
                            text = bot.botTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (bot.username.isNotBlank()) "@${bot.username} • ${bot.tokenPreview}" else bot.tokenPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف ربات", tint = RoseError)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("VISUAL" to "جریان بصری", "CODE" to "کدنویسی", "AI" to "هوش جمنای").forEach { (mode, label) ->
                    FilterChip(
                        selected = bot.activeMode == mode,
                        onClick = { onModeChange(mode) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTogglePolling,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isPolling) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPolling) "توقف دریافت" else "اجرای زنده Polling")
                }
                OutlinedButton(onClick = onAttachToken) {
                    Icon(Icons.Rounded.Key, contentDescription = "تنظیم توکن", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(onClick = onSendMessage) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ارسال پیام", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(onClick = onSetupWebhook) {
                    Icon(Icons.Rounded.Http, contentDescription = "تنظیم وب‌هوک", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun AddBotDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConnectToken: (String, String) -> Unit,
    onCreateDraft: (String, String, String) -> Unit
) {
    var useTokenMode by remember { mutableStateOf(true) }
    var token by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن ربات روبیکا") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = useTokenMode,
                        onClick = { useTokenMode = true },
                        label = { Text("اتصال واقعی با توکن") }
                    )
                    FilterChip(
                        selected = !useTokenMode,
                        onClick = { useTokenMode = false },
                        label = { Text("پروژه پیش‌نویس") }
                    )
                }
                if (useTokenMode) {
                    Text(
                        text = "توکن دریافتی از @BotFather روبیکا را وارد کنید تا با متد getMe اعتبارسنجی شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = token,
                            onValueChange = { token = it },
                            label = { Text("Bot Token") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_bot_token_input")
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("نام نمایشی (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("نام ربات") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draft_bot_title_input")
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("نام کاربری ربات (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("توضیحات") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && (if (useTokenMode) token.isNotBlank() else title.isNotBlank()),
                onClick = {
                    if (useTokenMode) onConnectToken(token, title)
                    else onCreateDraft(title, username, description)
                },
                modifier = Modifier.testTag("confirm_add_bot_button")
            ) {
                Text(if (useTokenMode) "بررسی و اتصال" else "ایجاد پروژه")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun AttachTokenDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var token by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اتصال یا به‌روزرسانی توکن روبیکا") },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("Rubika Bot Token") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(token) }, enabled = token.isNotBlank()) {
                Text("اعتبارسنجی getMe")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun ManualSendDialog(
    onDismiss: () -> Unit,
    onSend: (String, String) -> Unit
) {
    var chatId by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ارسال پیام مستقیم از API روبیکا") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = chatId,
                        onValueChange = { chatId = it },
                        label = { Text("chat_id") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("متن پیام") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(chatId, text) },
                enabled = chatId.isNotBlank() && text.isNotBlank()
            ) {
                Text("ارسال با sendMessage")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun WebhookSetupDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var url by remember { mutableStateOf("https://") }
    var selectedType by remember { mutableStateOf("ReceiveUpdate") }
    val types = listOf("ReceiveUpdate", "ReceiveInlineMessage", "ReceiveQuery", "GetSelectionItem")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت Webhook در روبیکا (updateBotEndpoints)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("HTTPS Endpoint URL") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    types.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t, fontFamily = JetBrainsMonoFontFamily) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(url, selectedType) }, enabled = url.startsWith("https://")) {
                Text("ثبت Endpoint")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}
