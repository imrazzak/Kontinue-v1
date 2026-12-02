package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KontinueCatalog
import com.example.data.UserStateDoc
import com.example.ui.components.levelIconForKey
import com.example.ui.theme.LocalKontinueColors
import java.util.Locale

@Composable
fun HomeScreen(
    userState: UserStateDoc,
    nowMillis: Long,
    quoteIndex: Int,
    onOpenProtection: () -> Unit,
    onOpenLevels: () -> Unit
) {
    val kc = LocalKontinueColors.current
    val isRunning = userState.activeStartMillis > 0L
    val elapsedMillis = if (isRunning) maxOf(0L, nowMillis - userState.activeStartMillis) else 0L
    val days = (elapsedMillis / KontinueCatalog.DAY_MILLIS).toInt()
    val currentLevel = KontinueCatalog.levelForDays(days)
    val nextLevel = KontinueCatalog.nextLevelAfter(days)

    val dayRemainderSeconds = ((elapsedMillis % KontinueCatalog.DAY_MILLIS) / 1000L).toInt()
    val hours = dayRemainderSeconds / 3600
    val minutes = (dayRemainderSeconds % 3600) / 60
    val seconds = dayRemainderSeconds % 60
    val dayProgress = ((elapsedMillis % KontinueCatalog.DAY_MILLIS).toFloat() / KontinueCatalog.DAY_MILLIS.toFloat()).coerceIn(0f, 1f)

    val protectionStatus = if (userState.protectEnabled) {
        "On · Protection enabled"
    } else {
        "Off · tap to enable"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Card matching HTML .card.hero exactly
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = kc.card,
                border = BorderStroke(1.dp, kc.line),
                shadowElevation = 2.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLevels)
                            .padding(horizontal = 18.dp, vertical = 18.dp)
                            .testTag("hero_level_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = levelIconForKey(if (isRunning) currentLevel.iconKey else "idle"),
                                contentDescription = if (isRunning) currentLevel.name else "Not started",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRunning) currentLevel.fullTitle else "Not started",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp,
                                color = kc.text
                            )
                            Spacer(Modifier.height(2.dp))
                            val subText = when {
                                !isRunning -> "Tap Start to begin"
                                nextLevel != null -> {
                                    val rem = nextLevel.minDays - days
                                    val unit = if (rem == 1) "day" else "days"
                                    "Next: ${nextLevel.name} in $rem $unit"
                                }
                                else -> "Highest level reached"
                            }
                            Text(
                                text = subText,
                                fontSize = 14.sp,
                                color = kc.muted
                            )
                        }
                    }

                    // Full-bleed card divider matching HTML .divided { margin: 16px -18px 0 }
                    HorizontalDivider(thickness = 1.dp, color = kc.line)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        if (isRunning) {
                            Text(
                                text = "DURATION",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                color = kc.muted
                            )
                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(end = 16.dp)
                                ) {
                                    Text(
                                        text = days.toString(),
                                        fontSize = 54.sp,
                                        lineHeight = 54.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = kc.accentStart,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.testTag("streak_days_text")
                                    )
                                    Text(
                                        text = "DAYS",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp,
                                        color = kc.text
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(62.dp)
                                        .background(kc.line)
                                )

                                Spacer(Modifier.width(12.dp))

                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    ClockSegment(value = hours, label = "HOURS")
                                    Text(
                                        text = ":",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = kc.muted,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    ClockSegment(value = minutes, label = "MIN")
                                    Text(
                                        text = ":",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = kc.muted,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    ClockSegment(value = seconds, label = "SEC")
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // Square-ended 16dp progress bar matching HTML .daybox .bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .background(kc.line)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(dayProgress)
                                        .height(16.dp)
                                        .background(Brush.horizontalGradient(listOf(kc.accentStart, kc.accentEnd)))
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "“",
                                    fontSize = 42.sp,
                                    lineHeight = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = kc.accentStart
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = KontinueCatalog.QUOTES[quoteIndex % KontinueCatalog.QUOTES.size],
                                    fontSize = 17.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontStyle = FontStyle.Italic,
                                    color = kc.text,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Press Start when you’re ready",
                                    fontSize = 13.sp,
                                    color = kc.muted
                                )
                            }
                        }
                    }
                }
            }

            // Content protection quick card matching HTML .card.pcard
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenProtection)
                    .testTag("home_protect_card"),
                shape = RoundedCornerShape(12.dp),
                color = kc.card,
                border = BorderStroke(1.dp, kc.line),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(kc.soft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = kc.accentStart,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Content protection",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.text
                        )
                        Text(
                            text = protectionStatus,
                            fontSize = 13.sp,
                            color = kc.muted
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = kc.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ClockSegment(value: Int, label: String) {
    val kc = LocalKontinueColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = String.format(Locale.US, "%02d", value),
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            color = kc.text,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = kc.muted
        )
    }
}
