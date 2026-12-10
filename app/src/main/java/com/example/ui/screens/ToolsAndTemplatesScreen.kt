package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firestore.BotRecord
import com.example.domain.BackendExportHelper
import com.example.domain.BotTemplate
import com.example.domain.TemplateCatalog
import com.example.security.ThemeMode
import com.example.ui.RabotViewModel
import com.example.ui.auth.signOutUser
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseError

@Composable
fun ToolsAndTemplatesScreen(
    viewModel: RabotViewModel,
    activeBot: BotRecord?,
    onTemplateInstalled: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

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
                selected = tab == 0,
                onClick = { tab = 0 },
                label = { Text("قالب‌های آماده") },
                leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_templates")
            )
            FilterChip(
                selected = tab == 1,
                onClick = { tab = 1 },
                label = { Text("گزارش‌ها") },
                leadingIcon = { Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_logs")
            )
            FilterChip(
                selected = tab == 2,
                onClick = { tab = 2 },
                label = { Text("تنظیمات و راهنما") },
                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_settings")
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when (tab) {
                0 -> TemplatesStoreTab(viewModel = viewModel, onTemplateInstalled = onTemplateInstalled)
                1 -> AnalyticsLogsTab(viewModel = viewModel)
                else -> SettingsAndGuideTab(viewModel = viewModel, activeBot = activeBot)
            }
        }
    }
}

@Composable
private fun TemplatesStoreTab(
    viewModel: RabotViewModel,
    onTemplateInstalled: () -> Unit
) {
    var previewTemplate by remember { mutableStateOf<BotTemplate?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(TemplateCatalog.allTemplates, key = { it.id }) { tpl ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tpl.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = tpl.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = tpl.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { previewTemplate = tpl },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("پیش‌نمایش منطق")
                        }
                        Button(
                            onClick = {
                                viewModel.applyTemplate(tpl)
                                onTemplateInstalled()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("install_${tpl.id}")
                        ) {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("نصب قالب")
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    previewTemplate?.let { tpl ->
        AlertDialog(
            onDismissRequest = { previewTemplate = null },
            title = { Text(tpl.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("بلوک‌های جریان بصری: ${tpl.nodes.size} بلوک", style = MaterialTheme.typography.labelLarge)
                    tpl.nodes.forEach { n ->
                        Text("- ${n.title}: ${n.payload.take(45)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("دستورات رسمی روبیکا:", style = MaterialTheme.typography.labelLarge)
                    tpl.commands.forEach { c ->
                        Text("/${c.command} — ${c.description}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.applyTemplate(tpl)
                    previewTemplate = null
                    onTemplateInstalled()
                }) {
                    Text("نصب روی ربات")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewTemplate = null }) { Text("بستن") }
            }
        )
    }
}

@Composable
private fun AnalyticsLogsTab(viewModel: RabotViewModel) {
    val logs by viewModel.logsState.collectAsStateWithLifecycle()
    val errorCount = logs.count { it.level == "ERROR" }
    val successCount = logs.count { it.level == "SUCCESS" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("$successCount", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("عملیات موفق API", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("$errorCount", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = RoseError)
                        Text("هشدار و خطا", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (logs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "گزارشی برای ربات انتخاب‌شده ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(logs, key = { it.id }) { log ->
                LogEntryCard(log)
            }
        }
    }
}

@Composable
private fun SettingsAndGuideTab(
    viewModel: RabotViewModel,
    activeBot: BotRecord?
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val nodes by viewModel.flowNodes.collectAsStateWithLifecycle()
    val scriptCode by viewModel.scriptCode.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var showBackendModal by remember { mutableStateOf(false) }

    val backendSnippet = remember(activeBot, nodes, scriptCode) {
        BackendExportHelper.generateNodeWebhookServer(
            botTitle = activeBot?.botTitle ?: "Rabot",
            flowNodes = nodes,
            scriptCode = scriptCode
        )
    }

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
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ظاهر برنامه (تم شب و روز)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = themeMode == ThemeMode.DARK,
                            onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                            label = { Text("تاریک") },
                            leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                            label = { Text("روشن") },
                            leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                            label = { Text("سیستم") }
                        )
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("راهنمای اتصال و اجرای دائمی ۲۴/۷ در سرور", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = "۱. ربات را در @BotFather روبیکا بسازید و توکن را در بخش ربات‌ها وارد کنید.\n۲. آدرس رسمی درخواست‌های روبیکا:\nhttps://botapi.rubika.ir/v3/{TOKEN}/{METHOD}\n۳. برای اجرای آزمایشی مستقیم روی گوشی از گزینه «اجرای زنده Polling» استفاده کنید و برای اجرای دائمی ۲۴ ساعته، کد آماده Webhook سرور Node.js را کپی و روی سرور HTTPS خود مستقر کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showBackendModal = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("کد سرور Webhook")
                        }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(backendSnippet)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("کپی سرور")
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { signOutUser(credentialManager, scope) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RoseError)
                Spacer(Modifier.width(8.dp))
                Text("خروج از حساب کاربری گوگل", color = RoseError)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showBackendModal) {
        AlertDialog(
            onDismissRequest = { showBackendModal = false },
            title = { Text("کد آماده Backend وب‌هوک روبیکا (Node.js)") },
            text = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = backendSnippet,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(backendSnippet))
                    showBackendModal = false
                }) {
                    Text("کپی و بستن")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackendModal = false }) { Text("بستن") }
            }
        )
    }
}
