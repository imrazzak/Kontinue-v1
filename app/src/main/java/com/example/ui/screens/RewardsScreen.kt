package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KontinueCatalog
import com.example.data.RewardClaimDoc
import com.example.data.UserStateDoc
import com.example.ui.theme.LocalKontinueColors
import com.example.ui.theme.StatusGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RewardsScreen(
    userState: UserStateDoc,
    claims: List<RewardClaimDoc>,
    nowMillis: Long,
    onSubmitClaim: (
        kind: String,
        method: String,
        fullName: String,
        mobileNumber: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    val kc = LocalKontinueColors.current
    val isRunning = userState.activeStartMillis > 0L
    val todayKey = KontinueCatalog.currentLocalDayKey(nowMillis)
    val streakDays = if (isRunning) {
        ((maxOf(0L, nowMillis - userState.activeStartMillis)) / KontinueCatalog.DAY_MILLIS).toInt()
    } else {
        0
    }
    val missedReset = isRunning &&
        userState.lastCheckInDayKey > 0L &&
        (todayKey - userState.lastCheckInDayKey) > 1L
    val isMissed = userState.checkInMissed || missedReset
    val rewardDays = if (!isRunning || missedReset) 0 else userState.rewardDays.toInt()
    val visitedToday = isRunning && userState.lastCheckInDayKey == todayKey

    var claimKind by remember { mutableStateOf<String?>(null) }
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            // Admin-style Hero Gradient Summary Card
            item {
                val pillText = when {
                    !isRunning -> "Not started"
                    isMissed -> "Missed · Reset to 0"
                    visitedToday -> "Tracked today ✓"
                    else -> "Active"
                }
                val cashGoalText = if (rewardDays >= 30) "Unlocked!" else "$rewardDays / 30"

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd)))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rewards Program",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Auto-tracked every day you open Kontinue",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isRunning && isMissed) {
                                    kc.danger
                                } else {
                                    Color.White.copy(alpha = 0.22f)
                                }
                            ) {
                                Text(
                                    text = pillText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RewardMiniStat(
                                value = "$rewardDays ${if (rewardDays == 1) "Day" else "Days"}",
                                label = "PROGRESS",
                                modifier = Modifier.weight(1f)
                            )
                            RewardMiniStat(
                                value = if (isRunning) "Day $streakDays" else "Idle",
                                label = "STREAK",
                                modifier = Modifier.weight(1f)
                            )
                            RewardMiniStat(
                                value = cashGoalText,
                                label = "৳250 GOAL",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Automatic Visit & 20-hour Reminder Status Strip
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.card,
                    border = BorderStroke(
                        1.dp,
                        if (isRunning && isMissed) kc.danger.copy(alpha = 0.45f) else kc.line
                    ),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isRunning && isMissed) kc.danger.copy(alpha = 0.12f) else kc.soft
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isRunning && isMissed -> Icons.Rounded.WarningAmber
                                    visitedToday -> Icons.Rounded.CheckCircle
                                    else -> Icons.Rounded.NotificationsActive
                                },
                                contentDescription = null,
                                tint = if (isRunning && isMissed) kc.danger else kc.accentStart,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    !isRunning -> "Automatic daily tracking"
                                    isMissed -> "Missed a day — progress reset to 0"
                                    else -> "Today’s visit counted automatically"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isRunning && isMissed) kc.danger else kc.text
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    !isRunning -> "Press Start below to begin. Just open the app once a day for 30 days to unlock ৳250."
                                    isMissed -> "You skipped a day without opening Kontinue. Keep opening daily from tomorrow to rebuild."
                                    else -> "Open the app at least once a day. We’ll notify you after 20 hours of inactivity so you never lose progress."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = kc.muted
                            )
                        }
                    }
                }
            }

            // Cash reward card (30 days)
            item {
                RewardGoalCard(
                    kind = "cash",
                    goalDays = 30,
                    rewardDays = rewardDays,
                    isRunning = isRunning,
                    isMissed = isMissed,
                    alreadyClaimed = claims.any { it.kind == "cash" && !it.testClaim },
                    bigTitle = "৳250",
                    subtitle = "Cash reward · bKash / Nagad / Recharge",
                    tags = listOf("30 days", "Open daily", "Auto-tracked"),
                    onClaimClick = { claimKind = "cash" }
                )
            }

            // Tour reward card (365 days)
            item {
                RewardGoalCard(
                    kind = "tour",
                    goalDays = 365,
                    rewardDays = rewardDays,
                    isRunning = isRunning,
                    isMissed = isMissed,
                    alreadyClaimed = claims.any { it.kind == "tour" && !it.testClaim },
                    bigTitle = "Cox’s Bazar",
                    subtitle = "All-expenses tour reward",
                    tags = listOf("365 days", "Open daily", "Grand milestone"),
                    onClaimClick = { claimKind = "tour" }
                )
            }

            // Your requests
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.card,
                    border = BorderStroke(1.dp, kc.line),
                    shadowElevation = 1.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Your payout requests",
                                style = MaterialTheme.typography.titleMedium,
                                color = kc.text
                            )
                            val visibleClaims = claims.filterNot { it.testClaim }
                            if (visibleClaims.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = kc.soft
                                ) {
                                    Text(
                                        text = "${visibleClaims.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = kc.accentStart,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = kc.line)

                        val visibleClaims = claims.filterNot { it.testClaim }
                        if (visibleClaims.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No requests yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = kc.text
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Unlocked rewards you claim will show up here with live payout status.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = kc.muted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                visibleClaims.forEachIndexed { idx, claim ->
                                    val masked = if (claim.mobileNumber.length >= 6) {
                                        "${claim.mobileNumber.take(3)}•••••${claim.mobileNumber.takeLast(3)}"
                                    } else {
                                        claim.mobileNumber
                                    }
                                    val title = if (claim.kind == "cash") {
                                        "৳${claim.amount} · ${claim.method}"
                                    } else {
                                        "Cox’s Bazar tour"
                                    }
                                    val dateStr = dateFormatter.format(Date(claim.claimedAtMillis))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp),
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
                                            if (claim.kind == "cash") {
                                                Text(
                                                    text = "৳",
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = kc.accentStart
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = kc.accentStart,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = kc.text
                                            )
                                            Text(
                                                text = "$masked · $dateStr",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = kc.muted
                                            )
                                        }

                                        val (statusBg, statusFg) = when (claim.status) {
                                            "Paid" -> StatusGreen.copy(alpha = 0.14f) to StatusGreen
                                            "Rejected" -> kc.danger.copy(alpha = 0.12f) to kc.danger
                                            else -> kc.soft to kc.accentStart
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = statusBg
                                        ) {
                                            Text(
                                                text = claim.status,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = statusFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    if (idx < visibleClaims.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = kc.line)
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

    claimKind?.let { kind ->
        ClaimRewardSheet(
            kind = kind,
            onDismiss = { claimKind = null },
            onSubmit = { method, fullName, mobile, onError ->
                onSubmitClaim(
                    kind,
                    method,
                    fullName,
                    mobile,
                    { claimKind = null },
                    onError
                )
            }
        )
    }
}

@Composable
private fun RewardMiniStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RewardGoalCard(
    kind: String,
    goalDays: Int,
    rewardDays: Int,
    isRunning: Boolean,
    isMissed: Boolean,
    alreadyClaimed: Boolean,
    bigTitle: String,
    subtitle: String,
    tags: List<String>,
    onClaimClick: () -> Unit
) {
    val kc = LocalKontinueColors.current
    val pct = ((rewardDays.toFloat() / goalDays.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val ready = isRunning && !isMissed && rewardDays >= goalDays && !alreadyClaimed

    val badgeText: String
    val badgeBg: Color
    val badgeFg: Color
    when {
        alreadyClaimed -> {
            badgeText = "Claimed"; badgeBg = StatusGreen.copy(alpha = 0.14f); badgeFg = StatusGreen
        }
        ready -> {
            badgeText = "Ready to claim"; badgeBg = kc.accentStart; badgeFg = Color.White
        }
        isRunning && isMissed -> {
            badgeText = "Reset to 0"; badgeBg = kc.danger.copy(alpha = 0.12f); badgeFg = kc.danger
        }
        isRunning -> {
            badgeText = "In progress"; badgeBg = kc.soft; badgeFg = kc.accentStart
        }
        else -> {
            badgeText = "Not started"; badgeBg = kc.bg; badgeFg = kc.muted
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = kc.card,
        border = BorderStroke(1.dp, kc.line),
        shadowElevation = 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Brush.horizontalGradient(listOf(kc.accentStart, kc.accentEnd)))
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (kind == "cash") {
                            Text(
                                text = "৳",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bigTitle,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = kc.accentStart
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = kc.muted
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = kc.bg
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = kc.muted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(kc.line)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pct / 100f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(kc.accentStart, kc.accentEnd)))
                    )
                    Row(modifier = Modifier.fillMaxSize()) {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.width(2.dp).fillMaxHeight().background(kc.card.copy(alpha = 0.7f)))
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.width(2.dp).fillMaxHeight().background(kc.card.copy(alpha = 0.7f)))
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.width(2.dp).fillMaxHeight().background(kc.card.copy(alpha = 0.7f)))
                        Spacer(Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Day ${minOf(rewardDays, goalDays)} of $goalDays",
                        style = MaterialTheme.typography.labelMedium,
                        color = kc.muted
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        color = kc.accentStart,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!alreadyClaimed && !ready) {
                    Spacer(Modifier.height(6.dp))
                    when {
                        isRunning && isMissed -> Text(
                            text = "Missed a day without opening. Open daily from tomorrow to start rebuilding.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kc.danger
                        )
                        isRunning -> {
                            val rem = goalDays - rewardDays
                            Text(
                                text = "$rem more ${if (rem == 1) "day" else "days"} of opening Kontinue to unlock",
                                style = MaterialTheme.typography.bodyMedium,
                                color = kc.muted
                            )
                        }
                        else -> Text(
                            text = "Press Start to begin your streak.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kc.muted
                        )
                    }
                }

                if (ready) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onClaimClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("claim_${kind}_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = kc.accentStart,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Claim reward", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ClaimRewardSheet(
    kind: String,
    onDismiss: () -> Unit,
    onSubmit: (method: String, fullName: String, mobile: String, onError: (String) -> Unit) -> Unit
) {
    val kc = LocalKontinueColors.current
    val isCash = kind == "cash"
    var method by remember { mutableStateOf("bKash") }
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = kc.card,
        contentColor = kc.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = if (isCash) "Withdraw ৳250" else "Claim your Cox’s Bazar tour",
                style = MaterialTheme.typography.titleLarge,
                color = kc.text
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isCash) {
                    "Choose where you want to receive your reward."
                } else {
                    "Share your name and mobile number so we can contact you about your trip."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = kc.muted
            )
            Spacer(Modifier.height(12.dp))

            if (isCash) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KontinueCatalog.PAYMENT_METHODS.forEach { m ->
                        val selected = method == m
                        FilterChip(
                            selected = selected,
                            onClick = { method = m },
                            label = { Text(m, style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(8.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = kc.accentStart,
                                selectedLabelColor = Color.White,
                                containerColor = Color.Transparent,
                                labelColor = kc.text
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = kc.line,
                                selectedBorderColor = kc.accentStart
                            )
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            } else {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (it.length <= 60) fullName = it; errorText = "" },
                    placeholder = { Text("Your full name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_name_input"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = kc.bg,
                        unfocusedContainerColor = kc.bg,
                        focusedBorderColor = kc.accentStart,
                        unfocusedBorderColor = kc.line
                    )
                )
                Spacer(Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = mobile,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(11)
                    mobile = digits
                    errorText = ""
                },
                placeholder = { Text("Mobile number (01XXXXXXXXX)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("claim_mobile_input"),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = kc.bg,
                    unfocusedContainerColor = kc.bg,
                    focusedBorderColor = kc.accentStart,
                    unfocusedBorderColor = kc.line
                )
            )

            if (errorText.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.labelMedium,
                    color = kc.danger
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kc.soft,
                        contentColor = kc.text
                    )
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        val trimmedName = fullName.trim()
                        if (!isCash && trimmedName.length < 2) {
                            errorText = "Please enter your name."
                            return@Button
                        }
                        if (!Regex("^01[3-9]\\d{8}$").matches(mobile)) {
                            errorText = "Enter a valid Bangladeshi mobile number (01XXXXXXXXX)."
                            return@Button
                        }
                        onSubmit(method, trimmedName, mobile) { err -> errorText = err }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("submit_claim_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kc.accentStart,
                        contentColor = Color.White
                    )
                ) {
                    Text("Submit request", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
