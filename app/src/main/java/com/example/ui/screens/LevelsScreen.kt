package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.KontinueCatalog
import com.example.data.StreakSessionDoc
import com.example.data.UserStateDoc
import com.example.ui.components.levelIconForKey
import com.example.ui.theme.LocalKontinueColors

@Composable
fun LevelsScreen(
    userState: UserStateDoc,
    sessions: List<StreakSessionDoc>,
    nowMillis: Long,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val kc = LocalKontinueColors.current
    val isRunning = userState.activeStartMillis > 0L
    val currentDays = if (isRunning) {
        ((maxOf(0L, nowMillis - userState.activeStartMillis)) / KontinueCatalog.DAY_MILLIS).toInt()
    } else {
        -1
    }

    val bestPastDays = remember(sessions) {
        sessions.maxOfOrNull {
            ((maxOf(0L, it.endMillis - it.startMillis)) / KontinueCatalog.DAY_MILLIS).toInt()
        } ?: 0
    }
    val topDays = if (isRunning || sessions.isNotEmpty()) maxOf(currentDays, bestPastDays) else -1

    val currentIndex = remember(currentDays, isRunning) {
        if (!isRunning) -1 else KontinueCatalog.LEVELS.indexOfLast { currentDays >= it.minDays }
    }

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

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.card,
                    border = BorderStroke(1.dp, kc.line)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                        KontinueCatalog.LEVELS.forEachIndexed { idx, level ->
                            val unlocked = topDays >= level.minDays
                            val isCurrent = idx == currentIndex
                            val statusText = when {
                                isCurrent -> "Current"
                                unlocked -> "Unlocked"
                                isRunning -> {
                                    val diff = level.minDays - currentDays
                                    "In $diff ${if (diff == 1) "day" else "days"}"
                                }
                                else -> "Locked"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (unlocked) {
                                                Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd))
                                            } else {
                                                Brush.linearGradient(listOf(kc.line, kc.line))
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = levelIconForKey(level.iconKey),
                                        contentDescription = level.name,
                                        tint = if (unlocked) Color.White else kc.muted,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = level.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = kc.text
                                    )
                                    Text(
                                        text = "Level ${level.levelNumber} · ${if (level.minDays == 0) "Start" else "${level.minDays} days"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = kc.muted
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isCurrent -> kc.accentStart
                                        unlocked -> kc.soft
                                        else -> kc.bg
                                    }
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            isCurrent -> Color.White
                                            unlocked -> kc.accentStart
                                            else -> kc.muted
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (idx < KontinueCatalog.LEVELS.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = kc.line)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
