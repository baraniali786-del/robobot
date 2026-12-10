package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firestore.BotRecord
import com.example.domain.RabotScriptEngine
import com.example.ui.RabotViewModel
import com.example.ui.theme.CodeBackground
import com.example.ui.theme.CodeFunction
import com.example.ui.theme.CodeKeyword
import com.example.ui.theme.CodeString
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CodeBuilderEditor(
    viewModel: RabotViewModel,
    activeBot: BotRecord?
) {
    val code by viewModel.scriptCode.collectAsStateWithLifecycle()
    val fileName by viewModel.scriptFileName.collectAsStateWithLifecycle()
    val diagnostics by viewModel.scriptDiagnostics.collectAsStateWithLifecycle()
    val scripts by viewModel.scriptsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    var showAiDialog by remember { mutableStateOf(false) }
    val version = scripts.firstOrNull()?.version ?: 1L

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "فایل: $fileName (نسخه $version)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(code)) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی کد", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("کپی", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { showAiDialog = true },
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("ai_generate_script_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تولید کد با جمنای", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(RabotScriptEngine.snippets) { (label, snippet) ->
                AssistChip(
                    onClick = { viewModel.insertScriptSnippet(snippet) },
                    label = { Text("bot.$label", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val scrollState = rememberScrollState()
            val lines = remember(code) { code.lines().ifEmpty { listOf("") } }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(CodeBackground, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .verticalScroll(scrollState)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(end = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    lines.forEachIndexed { idx, _ ->
                        Text(
                            text = "${idx + 1}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 20.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                BasicTextField(
                    value = code,
                    onValueChange = { viewModel.updateScriptCode(it) },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = Color(0xFFE2E8F0)
                    ),
                    cursorBrush = SolidColor(CodeFunction),
                    visualTransformation = RabotScriptHighlighter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("code_editor_input")
                )
            }
        }

        Surface(
            color = if (diagnostics.isEmpty()) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (diagnostics.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (diagnostics.isEmpty()) EmeraldSuccess else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                val statusMsg = if (diagnostics.isEmpty()) {
                    "بدون خطای نحوی — آماده اجرا در محیط ایزوله و اتصال به روبیکا"
                } else {
                    "خط ${diagnostics.first().line}: ${diagnostics.first().message}"
                }
                Text(
                    text = statusMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (diagnostics.isEmpty()) EmeraldSuccess else MaterialTheme.colorScheme.error
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { viewModel.saveCurrentScript() },
                enabled = activeBot != null && !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_script_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ذخیره نسخه")
            }
            OutlinedButton(
                onClick = { activeBot?.let { viewModel.syncCommandsToRubika(it.id) } },
                enabled = activeBot != null && !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sync_commands_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ثبت دستورات در روبیکا")
            }
        }
    }

    if (showAiDialog) {
        AiPromptGeneratorDialog(
            title = "تولید کد RabotScript با جمنای",
            hint = "مثال: ربات دریافت تیکت پشتیبانی با دستورات /start و /ticket و پاسخ هوشمند",
            onDismiss = { showAiDialog = false },
            onGenerate = { prompt ->
                showAiDialog = false
                viewModel.generateAiScript(prompt)
            }
        )
    }
}

private object RabotScriptHighlighter : VisualTransformation {
    private val functionRegex = Regex("bot\\.[a-zA-Z0-9_]+")
    private val stringRegex = Regex("\"[^\"]*\"")
    private val keywordRegex = Regex("\\b(buttons|if|else|return|val|var)\\b")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val highlighted = buildAnnotatedString {
            append(raw)
            keywordRegex.findAll(raw).forEach { m ->
                addStyle(SpanStyle(color = CodeKeyword, fontWeight = FontWeight.Bold), m.range.first, m.range.last + 1)
            }
            functionRegex.findAll(raw).forEach { m ->
                addStyle(SpanStyle(color = CodeFunction, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
            }
            stringRegex.findAll(raw).forEach { m ->
                addStyle(SpanStyle(color = CodeString), m.range.first, m.range.last + 1)
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
