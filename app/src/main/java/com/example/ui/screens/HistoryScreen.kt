package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KontinueCatalog
import com.example.data.StreakSessionDoc
import com.example.ui.components.levelIconForKey
import com.example.ui.theme.LocalKontinueColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistorySort { NEWEST, LONGEST }

@Composable
fun HistoryScreen(
    sessions: List<StreakSessionDoc>,
    onDeleteSession: (String) -> Unit
) {
    val kc = LocalKontinueColors.current
    var sortBy by remember { mutableStateOf(HistorySort.NEWEST) }
    var pendingDelete by remember { mutableStateOf<StreakSessionDoc?>(null) }

    val totalMillis = remember(sessions) { sessions.sumOf { maxOf(0L, it.endMillis - it.startMillis) } }
    val bestMillis = remember(sessions) { sessions.maxOfOrNull { maxOf(0L, it.endMillis - it.startMillis) } ?: 0L }
    val avgMillis = remember(sessions, totalMillis) {
        if (sessions.isNotEmpty()) totalMillis / sessions.size else 0L
    }
    val bestLevel = remember(bestMillis) {
        KontinueCatalog.levelForDays((bestMillis / KontinueCatalog.DAY_MILLIS).toInt())
    }

    val sortedSessions = remember(sessions, sortBy) {
        when (sortBy) {
            HistorySort.NEWEST -> sessions.sortedByDescending { it.endMillis }
            HistorySort.LONGEST -> sessions.sortedByDescending { maxOf(0L, it.endMillis - it.startMillis) }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            // 3 Stat Cards with icons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HistoryStatCard(
                        icon = Icons.Rounded.History,
                        value = sessions.size.toString(),
                        label = "SESSIONS",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryStatCard(
                        icon = Icons.Rounded.EmojiEvents,
                        value = if (sessions.isNotEmpty()) formatShortDuration(bestMillis) else "0m",
                        label = "LONGEST",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryStatCard(
                        icon = Icons.Rounded.AccessTime,
                        value = if (sessions.isNotEmpty()) formatShortDuration(totalMillis) else "0m",
                        label = "TOTAL",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (sessions.isNotEmpty()) {
                // Personal best highlight card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd)))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = levelIconForKey(bestLevel.iconKey),
                                    contentDescription = bestLevel.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PERSONAL BEST MILESTONE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${bestLevel.fullTitle} · ${formatShortDuration(bestMillis)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Average session: ${formatShortDuration(avgMillis)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Sort chips
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sort:",
                            style = MaterialTheme.typography.labelMedium,
                            color = kc.muted
                        )
                        FilterChip(
                            selected = sortBy == HistorySort.NEWEST,
                            onClick = { sortBy = HistorySort.NEWEST },
                            label = { Text("Newest first", style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("history_sort_newest"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = kc.accentStart,
                                selectedLabelColor = Color.White,
                                containerColor = kc.card,
                                labelColor = kc.text
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = sortBy == HistorySort.NEWEST,
                                borderColor = kc.line,
                                selectedBorderColor = kc.accentStart
                            )
                        )
                        FilterChip(
                            selected = sortBy == HistorySort.LONGEST,
                            onClick = { sortBy = HistorySort.LONGEST },
                            label = { Text("Longest first", style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("history_sort_longest"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = kc.accentStart,
                                selectedLabelColor = Color.White,
                                containerColor = kc.card,
                                labelColor = kc.text
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = sortBy == HistorySort.LONGEST,
                                borderColor = kc.line,
                                selectedBorderColor = kc.accentStart
                            )
                        )
                    }
                }
            }

            if (sortedSessions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.card,
                        border = BorderStroke(1.dp, kc.line)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(kc.soft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = kc.accentStart,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "No history yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = kc.text
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "When you finish a streak, your milestone, duration, and note will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = kc.muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(sortedSessions, key = { it.id.ifEmpty { "${it.startMillis}_${it.endMillis}" } }) { item ->
                    val startDate = Date(item.startMillis)
                    val endDate = Date(item.endMillis)
                    val duration = maxOf(0L, item.endMillis - item.startMillis)
                    val sessionDays = (duration / KontinueCatalog.DAY_MILLIS).toInt()
                    val sessionLevel = KontinueCatalog.levelForDays(sessionDays)
                    val isBest = duration > 0L && duration == bestMillis && sessions.size > 1

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.card,
                        border = BorderStroke(1.dp, if (isBest) kc.accentStart.copy(alpha = 0.5f) else kc.line),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = levelIconForKey(sessionLevel.iconKey),
                                        contentDescription = sessionLevel.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = sessionLevel.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = kc.text
                                        )
                                        if (isBest) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = kc.accentStart
                                            ) {
                                                Text(
                                                    text = "BEST",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${dateFormatter.format(startDate)} · ${timeFormatter.format(startDate)} – ${timeFormatter.format(endDate)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = kc.muted
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = kc.soft
                                ) {
                                    Text(
                                        text = formatShortDuration(duration),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = kc.accentStart,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }

                                if (item.id.isNotBlank()) {
                                    IconButton(
                                        onClick = { pendingDelete = item },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("delete_session_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete session",
                                            tint = kc.muted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if (item.reason.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = kc.bg
                                ) {
                                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .fillMaxHeight()
                                                .background(kc.accentStart)
                                        )
                                        Text(
                                            text = "“${item.reason}”",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = FontStyle.Italic,
                                            color = kc.text.copy(alpha = 0.88f),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    pendingDelete?.let { session ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = kc.card,
            titleContentColor = kc.text,
            textContentColor = kc.muted,
            title = { Text("Delete this session?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Remove the ${formatShortDuration(maxOf(0L, session.endMillis - session.startMillis))} session from your history?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(session.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = kc.danger, contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = kc.text)
                }
            }
        )
    }
}

@Composable
private fun HistoryStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val kc = LocalKontinueColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = kc.card,
        border = BorderStroke(1.dp, kc.line),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(kc.soft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = kc.accentStart,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = kc.accentStart,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = kc.muted
            )
        }
    }
}

private fun formatShortDuration(ms: Long): String {
    val totalMinutes = ms / 60_000L
    val d = totalMinutes / 1440L
    val h = (totalMinutes % 1440L) / 60L
    val m = totalMinutes % 60L
    return buildString {
        if (d > 0) append("${d}d ")
        if (h > 0 || d > 0) append("${h}h ")
        append("${m}m")
    }
}
