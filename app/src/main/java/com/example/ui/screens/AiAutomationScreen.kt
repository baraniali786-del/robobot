package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firestore.AiSettingsRecord
import com.example.data.firestore.AutomationRuleRecord
import com.example.data.firestore.BotMemberRecord
import com.example.data.firestore.BotRecord
import com.example.ui.RabotViewModel
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import kotlin.math.roundToInt

@Composable
fun AiAutomationScreen(
    viewModel: RabotViewModel,
    activeBot: BotRecord?
) {
    var section by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = section == 0,
                onClick = { section = 0 },
                label = { Text("هوش مصنوعی جمنای") },
                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_ai_studio")
            )
            FilterChip(
                selected = section == 1,
                onClick = { section = 1 },
                label = { Text("اتوماسیون") },
                leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_automation")
            )
            FilterChip(
                selected = section == 2,
                onClick = { section = 2 },
                label = { Text("کاربران") },
                leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_members")
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when (section) {
                0 -> GeminiAiSettingsTab(viewModel = viewModel, activeBot = activeBot)
                1 -> AutomationRulesTab(viewModel = viewModel, activeBot = activeBot)
                else -> BotMembersTab(viewModel = viewModel, activeBot = activeBot)
            }
        }
    }
}

@Composable
private fun GeminiAiSettingsTab(
    viewModel: RabotViewModel,
    activeBot: BotRecord?
) {
    val savedSettings by viewModel.aiSettingsState.collectAsStateWithLifecycle()
    val sandboxMessages by viewModel.aiSandboxMessages.collectAsStateWithLifecycle()
    val streamingText by viewModel.aiStreamingText.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()

    val base = savedSettings ?: AiSettingsRecord(botId = activeBot?.id ?: "preview")
    var enabled by remember(base) { mutableStateOf(base.enabled) }
    var modelName by remember(base) { mutableStateOf(base.modelName) }
    var creativity by remember(base) { mutableFloatStateOf(base.creativity.toFloat()) }
    var maxLength by remember(base) { mutableStateOf(base.maxLengthLabel) }
    var personaName by remember(base) { mutableStateOf(base.personaName) }
    var tone by remember(base) { mutableStateOf(base.tone) }
    var instruction by remember(base) { mutableStateOf(base.systemInstruction) }
    var knowledge by remember(base) { mutableStateOf(base.knowledgeBase) }
    var chatInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_ai_spark),
                        contentDescription = "هوش مصنوعی جمنای",
                        modifier = Modifier.size(48.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("موتور مکالمه جمنای (App Check ایمن)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "تعداد پاسخ‌های پردازش‌شده: ${base.requestsUsed} • بدون نیاز به کلید دستی",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("انتخاب مدل و خلاقیت", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = modelName == "gemini-4-hydrogen",
                            onClick = { modelName = "gemini-4-hydrogen" },
                            label = { Text("Gemini 4 Hydrogen") }
                        )
                        FilterChip(
                            selected = modelName == "gemini-3.5-flash-lite",
                            onClick = { modelName = "gemini-3.5-flash-lite" },
                            label = { Text("Flash Lite (سریع)") }
                        )
                    }

                    Text(
                        text = "خلاقیت پاسخ: ${String.format("%.1f", creativity)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = creativity,
                        onValueChange = { creativity = it },
                        valueRange = 0f..1.5f
                    )

                    Text("طول پاسخ", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SHORT" to "کوتاه", "MEDIUM" to "متعادل", "DETAILED" to "کامل").forEach { (k, lbl) ->
                            FilterChip(
                                selected = maxLength == k,
                                onClick = { maxLength = k },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    Text("لحن پاسخگویی", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "FRIENDLY" to "صمیمی",
                            "PROFESSIONAL" to "رسمی",
                            "SUPPORT" to "پشتیبان",
                            "CONCISE" to "خلاصه"
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = tone == k,
                                onClick = { tone = k },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = personaName,
                        onValueChange = { personaName = it },
                        label = { Text("نام شخصیت ربات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = instruction,
                        onValueChange = { instruction = it },
                        label = { Text("دستورالعمل اختصاصی مدیر") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = knowledge,
                        onValueChange = { knowledge = it },
                        label = { Text("پایگاه دانش اختصاصی (سوال و جواب / اطلاعات کسب‌وکار)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            if (activeBot != null) {
                                viewModel.saveAiSettings(
                                    base.copy(
                                        botId = activeBot.id,
                                        enabled = enabled,
                                        modelName = modelName,
                                        creativity = creativity.toDouble(),
                                        maxLengthLabel = maxLength,
                                        personaName = personaName,
                                        tone = tone,
                                        systemInstruction = instruction,
                                        knowledgeBase = knowledge
                                    )
                                )
                            }
                        },
                        enabled = activeBot != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ذخیره تنظیمات هوش مصنوعی")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("آزمایش زنده پاسخگویی فارسی جمنای", style = MaterialTheme.typography.titleSmall)

                    if (!aiError.isNullOrBlank()) {
                        Surface(
                            color = RoseError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiError.orEmpty(),
                                color = RoseError,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    sandboxMessages.forEach { msg ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                color = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    if (!streamingText.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Text(
                                text = streamingText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("سوال آزمایشی به فارسی بنویسید...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_sandbox_input")
                        )
                        IconButton(
                            onClick = {
                                val text = chatInput
                                chatInput = ""
                                viewModel.sendAiSandboxMessage(text)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                .testTag("ai_sandbox_send")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "ارسال به جمنای",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AutomationRulesTab(
    viewModel: RabotViewModel,
    activeBot: BotRecord?
) {
    val rules by viewModel.automationsState.collectAsStateWithLifecycle()
    var showAddRule by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "قوانین اتوماسیون و کنترل نرخ ضداسپم",
                style = MaterialTheme.typography.titleSmall
            )
            Button(
                onClick = { showAddRule = true },
                enabled = activeBot != null,
                modifier = Modifier.testTag("add_automation_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("قانون جدید")
            }
        }

        if (rules.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "هنوز قانون اتوماسیونی ثبت نشده است. می‌توانید پاسخ بر اساس کلمه کلیدی، ساعت یا خوشامدگویی خودکار تعریف کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rules, key = { it.id }) { rule ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "محرک: ${rule.triggerType} (${rule.triggerValue}) • محدودیت: ${rule.rateLimitPerMin} در دقیقه",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { next ->
                                    viewModel.saveAutomationRule(
                                        ruleId = rule.id,
                                        title = rule.title,
                                        triggerType = rule.triggerType,
                                        triggerValue = rule.triggerValue,
                                        actionType = rule.actionType,
                                        actionPayload = rule.actionPayload,
                                        rateLimit = rule.rateLimitPerMin,
                                        enabled = next
                                    )
                                }
                            )
                            IconButton(onClick = { viewModel.deleteAutomation(rule.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف قانون", tint = RoseError)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRule) {
        AddAutomationRuleDialog(
            onDismiss = { showAddRule = false },
            onSave = { title, triggerType, triggerVal, actionType, payload, rate ->
                viewModel.saveAutomationRule(null, title, triggerType, triggerVal, actionType, payload, rate, true)
                showAddRule = false
            }
        )
    }
}

@Composable
private fun BotMembersTab(
    viewModel: RabotViewModel,
    activeBot: BotRecord?
) {
    val members by viewModel.membersState.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }
    var showAddMember by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    val filtered = remember(members, search) {
        if (search.isBlank()) members
        else members.filter {
            it.displayName.contains(search, ignoreCase = true) ||
                it.chatId.contains(search, ignoreCase = true) ||
                it.tags.any { tag -> tag.contains(search, ignoreCase = true) }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("جستجوی کاربر یا برچسب...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    val exportText = filtered.joinToString("\n") { "${it.displayName} | ${it.chatId} | ${it.roleLabel}" }
                    clipboard.setText(AnnotatedString(exportText))
                },
                enabled = filtered.isNotEmpty()
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "خروجی لیست کاربران", modifier = Modifier.size(16.dp))
            }
            Button(
                onClick = { showAddMember = true },
                enabled = activeBot != null
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "افزودن مخاطب", modifier = Modifier.size(16.dp))
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "کاربری یافت نشد. با فعال شدن دریافت زنده روبیکا، کاربران به‌صورت خودکار اینجا ثبت می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { member ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${member.chatId} • تعامل: ${member.interactionCount} • ${if (member.banned) "مسدود" else member.roleLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (member.banned) RoseError else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (member.tags.isNotEmpty()) {
                                    Text(
                                        text = "برچسب‌ها: ${member.tags.joinToString("، ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.toggleBanMember(member) }) {
                                Icon(
                                    imageVector = if (member.banned) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                    contentDescription = if (member.banned) "رفع مسدودیت" else "مسدودسازی",
                                    tint = if (member.banned) EmeraldSuccess else RoseError
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMember) {
        AddManualMemberDialog(
            onDismiss = { showAddMember = false },
            onAdd = { chatId, name, tag, note ->
                viewModel.addManualMember(chatId, name, tag, note)
                showAddMember = false
            }
        )
    }
}

@Composable
private fun AddAutomationRuleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var triggerType by remember { mutableStateOf("KEYWORD") }
    var triggerValue by remember { mutableStateOf("") }
    var actionType by remember { mutableStateOf("SEND_TEXT") }
    var actionPayload by remember { mutableStateOf("") }
    var rateLimit by remember { mutableFloatStateOf(20f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن قانون اتوماسیون") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان قانون") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("KEYWORD" to "کلمه کلیدی", "COMMAND" to "دستور", "NEW_USER" to "کاربر جدید").forEach { (k, lbl) ->
                        FilterChip(
                            selected = triggerType == k,
                            onClick = { triggerType = k },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = triggerValue,
                    onValueChange = { triggerValue = it },
                    label = { Text("مقدار محرک (مثلاً قیمت یا /start)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SEND_TEXT" to "ارسال متن", "AI_REPLY" to "پاسخ جمنای").forEach { (k, lbl) ->
                        FilterChip(
                            selected = actionType == k,
                            onClick = { actionType = k },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = actionPayload,
                    onValueChange = { actionPayload = it },
                    label = { Text("متن یا دستور اقدام") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("محدودیت ضداسپم: ${rateLimit.roundToInt()} پیام در دقیقه", style = MaterialTheme.typography.labelSmall)
                Slider(value = rateLimit, onValueChange = { rateLimit = it }, valueRange = 1f..60f)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, triggerType, triggerValue, actionType, actionPayload, rateLimit.roundToInt().toLong()) },
                enabled = title.isNotBlank()
            ) {
                Text("ذخیره قانون")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun AddManualMemberDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String) -> Unit
) {
    var chatId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت کاربر مجاز ربات") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = chatId, onValueChange = { chatId = it }, label = { Text("شناسه چت روبیکا") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام نمایشی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("برچسب (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("یادداشت مدیریتی") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(chatId, name, tag, note) },
                enabled = chatId.isNotBlank() && name.isNotBlank()
            ) {
                Text("ثبت کاربر")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}
