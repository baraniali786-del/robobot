package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firestore.BotLogRecord
import com.example.data.firestore.BotMemberRecord
import com.example.data.firestore.BotRecord
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletSecondary

@Composable
fun DashboardScreen(
    bots: List<BotRecord>,
    activeBot: BotRecord?,
    pollingBotId: String?,
    members: List<BotMemberRecord>,
    logs: List<BotLogRecord>,
    onOpenVisualBuilder: () -> Unit,
    onOpenCodeBuilder: () -> Unit,
    onOpenAddBot: () -> Unit
) {
    val activeBotsCount = bots.count { it.active || it.id == pollingBotId }
    val totalUsers = (bots.sumOf { it.usersCount } + members.size).coerceAtLeast(members.size.toLong())
    val totalMessages = (bots.sumOf { it.messagesCount } + logs.size).coerceAtLeast(logs.size.toLong())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    IndigoPrimary.copy(alpha = 0.18f),
                                    VioletSecondary.copy(alpha = 0.18f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_rabot_logo),
                            contentDescription = "لوگوی ربات‌ساز",
                            modifier = Modifier.size(62.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "استودیو ربات‌ساز روبیکا",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (activeBot != null) {
                                    "ربات فعال: ${activeBot.botTitle} (${if (pollingBotId == activeBot.id) "در حال دریافت زنده" else "آماده"})"
                                } else {
                                    "اولین ربات روبیکا خود را متصل کنید یا با ویرایشگر بصری بسازید."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "کل ربات‌ها",
                    value = "${bots.size}",
                    icon = Icons.Rounded.SmartToy,
                    accent = IndigoPrimary,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "ربات‌های فعال",
                    value = "$activeBotsCount",
                    icon = Icons.Rounded.PowerSettingsNew,
                    accent = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "کاربران ربات",
                    value = "$totalUsers",
                    icon = Icons.Rounded.Group,
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "رویدادها و پیام‌ها",
                    value = "$totalMessages",
                    icon = Icons.Rounded.Forum,
                    accent = VioletSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نمودار فعالیت API روبیکا",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "لحظه‌ای",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    val points = buildActivityPoints(logs)
                    val primaryLine = MaterialTheme.colorScheme.primary
                    val secondaryGlow = MaterialTheme.colorScheme.tertiary
                    val gridLine = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        for (i in 1..3) {
                            val y = h * (i / 4f)
                            drawLine(gridLine, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                        }
                        if (points.size >= 2) {
                            val maxVal = (points.maxOrNull() ?: 1f).coerceAtLeast(1f)
                            val stepX = w / (points.size - 1)
                            val path = Path()
                            points.forEachIndexed { idx, v ->
                                val x = idx * stepX
                                val y = h - ((v / maxVal) * (h * 0.78f)) - h * 0.1f
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                drawCircle(color = secondaryGlow, radius = 4.dp.toPx(), center = Offset(x, y))
                            }
                            drawPath(
                                path = path,
                                color = primaryLine,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "دسترسی سریع ساخت ربات",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenVisualBuilder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_visual_builder")
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("بوم بصری")
                }
                OutlinedButton(
                    onClick = onOpenCodeBuilder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_code_builder")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("کدنویسی")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenAddBot,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_add_bot")
            ) {
                Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("اتصال ربات جدید روبیکا با توکن")
            }
        }

        item {
            Text(
                text = "آخرین فعالیت‌های ثبت‌شده",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (logs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "هنوز رویدادی ثبت نشده است. ربات را متصل کرده و دریافت زنده را فعال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(logs.take(8), key = { it.id }) { log ->
                LogEntryCard(log)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LogEntryCard(log: BotLogRecord) {
    val dotColor = when (log.level) {
        "SUCCESS" -> EmeraldSuccess
        "ERROR" -> RoseError
        "WARN" -> androidx.compose.ui.graphics.Color(0xFFF59E0B)
        else -> IndigoPrimary
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.method,
                    style = MaterialTheme.typography.labelLarge,
                    color = dotColor
                )
                Text(
                    text = log.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun buildActivityPoints(logs: List<BotLogRecord>): List<Float> {
    if (logs.isEmpty()) return listOf(1f, 2f, 1.5f, 3f, 2.5f, 4f, 3.5f)
    val buckets = MutableList(7) { 1f }
    logs.forEachIndexed { idx, _ ->
        buckets[idx % 7] = buckets[idx % 7] + 1.5f
    }
    return buckets
}
