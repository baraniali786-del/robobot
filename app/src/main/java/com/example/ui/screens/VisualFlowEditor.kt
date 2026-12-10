package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firestore.BotRecord
import com.example.domain.BlockType
import com.example.domain.FlowNode
import com.example.ui.RabotViewModel
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.VioletSecondary
import kotlin.math.roundToInt

@Composable
fun VisualFlowEditor(
    viewModel: RabotViewModel,
    activeBot: BotRecord?
) {
    val nodes by viewModel.flowNodes.collectAsStateWithLifecycle()
    val edges by viewModel.flowEdges.collectAsStateWithLifecycle()
    val diagnostics by viewModel.flowDiagnostics.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var connectingFromId by remember { mutableStateOf<String?>(null) }
    var editingNode by remember { mutableStateOf<FlowNode?>(null) }
    var showAiDialog by remember { mutableStateOf(false) }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val lineColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(BlockType.entries) { blockType ->
                AssistChip(
                    onClick = { viewModel.addFlowNode(blockType) },
                    label = { Text(blockType.titleFa, style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "افزودن ${blockType.titleFa}",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("add_block_${blockType.name}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = { viewModel.saveCurrentFlow() },
                enabled = activeBot != null && !isBusy,
                modifier = Modifier.testTag("save_flow_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ذخیره جریان")
            }
            OutlinedButton(
                onClick = {
                    connectingFromId = if (connectingFromId == null) nodes.firstOrNull()?.id else null
                },
                modifier = Modifier.testTag("connect_mode_button")
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (connectingFromId != null) "لغو اتصال" else "اتصال بلوک")
            }
            OutlinedButton(
                onClick = { showAiDialog = true },
                enabled = !isBusy,
                modifier = Modifier.testTag("ai_generate_flow_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ساخت با جمنای")
            }
        }

        if (connectingFromId != null) {
            val sourceTitle = nodes.firstOrNull { it.id == connectingFromId }?.title.orEmpty()
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "حالت اتصال فعال است: مبدأ «$sourceTitle» — روی بلوک مقصد ضربه بزنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (diagnostics.isNotEmpty()) {
            val firstIssue = diagnostics.first()
            Surface(
                color = if (firstIssue.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else EmeraldSuccess.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (firstIssue.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (firstIssue.isError) MaterialTheme.colorScheme.error else EmeraldSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = firstIssue.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (firstIssue.isError) MaterialTheme.colorScheme.error else EmeraldSuccess
                    )
                }
            }
        }

        val hScroll = rememberScrollState()
        val vScroll = rememberScrollState()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .horizontalScroll(hScroll)
                .verticalScroll(vScroll)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 1350.dp, height = 1550.dp)
                    .drawBehind {
                        val step = 32.dp.toPx()
                        var x = 0f
                        while (x <= size.width) {
                            var y = 0f
                            while (y <= size.height) {
                                drawCircle(color = gridColor, radius = 1.5.dp.toPx(), center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cardWidthPx = 210.dp.toPx()
                    val cardHeightPx = 112.dp.toPx()
                    edges.forEach { edge ->
                        val fromNode = nodes.firstOrNull { it.id == edge.fromId } ?: return@forEach
                        val toNode = nodes.firstOrNull { it.id == edge.toId } ?: return@forEach
                        val start = Offset(
                            fromNode.x.dp.toPx() + cardWidthPx / 2f,
                            fromNode.y.dp.toPx() + cardHeightPx
                        )
                        val end = Offset(
                            toNode.x.dp.toPx() + cardWidthPx / 2f,
                            toNode.y.dp.toPx()
                        )
                        val ctrlY = (start.y + end.y) / 2f
                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            cubicTo(start.x, ctrlY, end.x, ctrlY, end.x, end.y)
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(color = CyanAccent, radius = 5.dp.toPx(), center = end)
                    }
                }

                nodes.forEach { node ->
                    FlowNodeCard(
                        node = node,
                        isConnectingSource = connectingFromId == node.id,
                        onDrag = { dxDp, dyDp -> viewModel.moveFlowNode(node.id, dxDp, dyDp) },
                        onTap = {
                            val source = connectingFromId
                            if (source != null) {
                                if (source == node.id) {
                                    connectingFromId = null
                                } else {
                                    viewModel.connectFlowNodes(source, node.id)
                                    connectingFromId = null
                                }
                            } else {
                                editingNode = node
                            }
                        },
                        onStartConnect = { connectingFromId = node.id },
                        onDuplicate = { viewModel.duplicateFlowNode(node.id) },
                        onDelete = { viewModel.deleteFlowNode(node.id) }
                    )
                }
            }
        }
    }

    editingNode?.let { node ->
        NodeEditDialog(
            node = node,
            onDismiss = { editingNode = null },
            onSave = { newTitle, newPayload ->
                viewModel.updateFlowNode(node.id, newTitle, newPayload)
                editingNode = null
            }
        )
    }

    if (showAiDialog) {
        AiPromptGeneratorDialog(
            title = "طراحی فلوچارت هوشمند با جمنای",
            hint = "مثال: ربات رزرو نوبت کلینیک با منوی اصلی، دریافت شماره و پاسخگویی هوشمند",
            onDismiss = { showAiDialog = false },
            onGenerate = { prompt ->
                showAiDialog = false
                viewModel.generateAiFlow(prompt)
            }
        )
    }
}

@Composable
private fun FlowNodeCard(
    node: FlowNode,
    isConnectingSource: Boolean,
    onDrag: (Float, Float) -> Unit,
    onTap: () -> Unit,
    onStartConnect: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = when (node.type.categoryFa) {
        "محرک" -> IndigoPrimary
        "هوش" -> VioletSecondary
        "تعامل" -> CyanAccent
        else -> EmeraldSuccess
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .offset { IntOffset(node.x.dp.roundToPx(), node.y.dp.roundToPx()) }
            .width(210.dp)
            .height(112.dp)
            .border(
                width = if (isConnectingSource) 2.5.dp else 1.dp,
                color = if (isConnectingSource) CyanAccent else accent.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(node.id) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x / density, dragAmount.y / density)
                }
            }
            .clickable(onClick = onTap)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.22f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(accent, CircleShape)
                    )
                    Text(
                        text = node.type.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onStartConnect, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Link, contentDescription = "اتصال", modifier = Modifier.size(14.dp))
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی", modifier = Modifier.size(14.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", modifier = Modifier.size(14.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = node.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = node.payload.ifBlank { "برای ویرایش تنظیمات لمس کنید" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NodeEditDialog(
    node: FlowNode,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember(node) { mutableStateOf(node.title) }
    var payload by remember(node) { mutableStateOf(node.payload) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
        title = { Text("تنظیمات بلوک ${node.type.titleFa}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان بلوک") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = { Text("متن / دستور / گزینه‌ها (جداکننده |)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, payload) }) {
                Text("ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun AiPromptGeneratorDialog(
    title: String,
    hint: String,
    onDismiss: () -> Unit,
    onGenerate: (String) -> Unit
) {
    var prompt by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("توضیح ربات مورد نظر") },
                placeholder = { Text(hint) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(prompt) },
                enabled = prompt.isNotBlank()
            ) {
                Text("تولید هوشمند")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}
