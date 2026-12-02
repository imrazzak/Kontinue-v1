package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminClaimItem
import com.example.data.KontinueCatalog
import com.example.data.StreakSessionDoc
import com.example.data.UserStateDoc
import com.example.ui.UiState
import com.example.ui.theme.LocalKontinueColors
import com.example.ui.theme.StatusGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminSection { REQUESTS, USERS }
private enum class ClaimFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    PAID("Paid"),
    REJECTED("Rejected")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    adminEmail: String,
    claimsUi: UiState<List<AdminClaimItem>>,
    usersUi: UiState<List<UserStateDoc>>,
    sessionsByUser: Map<String, UiState<List<StreakSessionDoc>>>,
    nowMillis: Long,
    onUpdateClaimStatus: (ownerUserId: String, claimId: String, newStatus: String) -> Unit,
    onLoadUserSessions: (targetUserId: String) -> Unit
) {
    val kc = LocalKontinueColors.current
    val context = LocalContext.current

    var section by remember { mutableStateOf(AdminSection.REQUESTS) }
    var claimFilter by remember { mutableStateOf(ClaimFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedUserIds by remember { mutableStateOf(setOf<String>()) }

    val claims = (claimsUi as? UiState.Success)?.data ?: emptyList()
    val users = (usersUi as? UiState.Success)?.data ?: emptyList()
    val usersById = remember(users) { users.associateBy { it.userId } }

    val pendingCount = remember(claims) { claims.count { it.claim.status == "Pending" } }
    val pendingCashTotal = remember(claims) {
        claims.filter { it.claim.status == "Pending" && it.claim.kind == "cash" }
            .sumOf { it.claim.amount }
    }
    val paidCount = remember(claims) { claims.count { it.claim.status == "Paid" } }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    val filteredClaims = remember(claims, claimFilter, searchQuery, usersById) {
        val q = searchQuery.trim().lowercase()
        claims.filter { item ->
            val matchesStatus = when (claimFilter) {
                ClaimFilter.ALL -> true
                ClaimFilter.PENDING -> item.claim.status == "Pending"
                ClaimFilter.PAID -> item.claim.status == "Paid"
                ClaimFilter.REJECTED -> item.claim.status == "Rejected"
            }
            if (!matchesStatus) return@filter false
            if (q.isEmpty()) return@filter true
            val ownerEmail = usersById[item.ownerUserId]?.userEmail.orEmpty()
            item.claim.mobileNumber.lowercase().contains(q) ||
                item.claim.fullName.lowercase().contains(q) ||
                item.claim.method.lowercase().contains(q) ||
                ownerEmail.lowercase().contains(q) ||
                item.ownerUserId.lowercase().contains(q)
        }
    }

    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter { u ->
            u.userEmail.lowercase().contains(q) ||
                u.userId.lowercase().contains(q) ||
                u.chatName.lowercase().contains(q)
        }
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
            item {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd)))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Admin Console",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = adminEmail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminMiniStat(
                                value = "$pendingCount (৳$pendingCashTotal)",
                                label = "PENDING",
                                modifier = Modifier.weight(1f)
                            )
                            AdminMiniStat(
                                value = paidCount.toString(),
                                label = "PAID",
                                modifier = Modifier.weight(1f)
                            )
                            AdminMiniStat(
                                value = users.size.toString(),
                                label = "USERS",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Section switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminSectionChip(
                        icon = Icons.Rounded.Payments,
                        label = "Payment Requests (${claims.size})",
                        selected = section == AdminSection.REQUESTS,
                        tag = "admin_tab_requests",
                        modifier = Modifier.weight(1f)
                    ) { section = AdminSection.REQUESTS }

                    AdminSectionChip(
                        icon = Icons.Rounded.People,
                        label = "User History (${users.size})",
                        selected = section == AdminSection.USERS,
                        tag = "admin_tab_users",
                        modifier = Modifier.weight(1f)
                    ) { section = AdminSection.USERS }
                }
            }

            // Search box
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (section == AdminSection.REQUESTS) {
                                "Search mobile, method, or Gmail..."
                            } else {
                                "Search user Gmail or UID..."
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = kc.muted
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = kc.muted
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_search_input"),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = kc.card,
                        unfocusedContainerColor = kc.card,
                        focusedBorderColor = kc.accentStart,
                        unfocusedBorderColor = kc.line
                    )
                )
            }

            if (section == AdminSection.REQUESTS) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ClaimFilter.entries.forEach { f ->
                            val selected = claimFilter == f
                            FilterChip(
                                selected = selected,
                                onClick = { claimFilter = f },
                                label = { Text(f.label, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = kc.accentStart,
                                    selectedLabelColor = Color.White,
                                    containerColor = kc.card,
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
                }

                when (claimsUi) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = kc.accentStart)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            AdminErrorCard(claimsUi.message)
                        }
                    }

                    is UiState.Success -> {
                        if (filteredClaims.isEmpty()) {
                            item {
                                AdminEmptyCard(
                                    title = "No matching requests",
                                    subtitle = "Payment and tour requests submitted by signed-in users will appear here."
                                )
                            }
                        } else {
                            items(
                                items = filteredClaims,
                                key = { "${it.ownerUserId}_${it.claimId}" }
                            ) { item ->
                                val ownerEmail = usersById[item.ownerUserId]?.userEmail.orEmpty()
                                AdminClaimCard(
                                    item = item,
                                    ownerEmail = ownerEmail,
                                    dateText = dateFormatter.format(Date(item.claim.claimedAtMillis)),
                                    onCopyNumber = { number ->
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Mobile Number", number))
                                        Toast.makeText(context, "Copied $number", Toast.LENGTH_SHORT).show()
                                    },
                                    onMarkPaid = {
                                        onUpdateClaimStatus(item.ownerUserId, item.claimId, "Paid")
                                    },
                                    onMarkRejected = {
                                        onUpdateClaimStatus(item.ownerUserId, item.claimId, "Rejected")
                                    },
                                    onResetPending = {
                                        onUpdateClaimStatus(item.ownerUserId, item.claimId, "Pending")
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                when (usersUi) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = kc.accentStart)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            AdminErrorCard(usersUi.message)
                        }
                    }

                    is UiState.Success -> {
                        if (filteredUsers.isEmpty()) {
                            item {
                                AdminEmptyCard(
                                    title = "No users found",
                                    subtitle = "Users who sign in with Google will appear here with their streak history."
                                )
                            }
                        } else {
                            items(
                                items = filteredUsers,
                                key = { it.userId }
                            ) { user ->
                                val isExpanded = user.userId in expandedUserIds
                                val userClaims = claims.filter { it.ownerUserId == user.userId }
                                val userSessionsUi = sessionsByUser[user.userId]
                                AdminUserHistoryCard(
                                    user = user,
                                    userClaims = userClaims,
                                    sessionsUi = userSessionsUi,
                                    nowMillis = nowMillis,
                                    expanded = isExpanded,
                                    onToggleExpand = {
                                        if (isExpanded) {
                                            expandedUserIds = expandedUserIds - user.userId
                                        } else {
                                            expandedUserIds = expandedUserIds + user.userId
                                            onLoadUserSessions(user.userId)
                                        }
                                    },
                                    onRefreshSessions = { onLoadUserSessions(user.userId) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AdminMiniStat(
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
                fontSize = 14.sp,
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

@Composable
private fun AdminSectionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val kc = LocalKontinueColors.current
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) kc.accentStart else kc.card,
        border = BorderStroke(1.dp, if (selected) kc.accentStart else kc.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else kc.accentStart,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else kc.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminClaimCard(
    item: AdminClaimItem,
    ownerEmail: String,
    dateText: String,
    onCopyNumber: (String) -> Unit,
    onMarkPaid: () -> Unit,
    onMarkRejected: () -> Unit,
    onResetPending: () -> Unit
) {
    val kc = LocalKontinueColors.current
    val claim = item.claim
    val statusBg: Color
    val statusFg: Color
    when (claim.status) {
        "Paid" -> {
            statusBg = StatusGreen.copy(alpha = 0.14f)
            statusFg = StatusGreen
        }
        "Rejected" -> {
            statusBg = kc.danger.copy(alpha = 0.12f)
            statusFg = kc.danger
        }
        else -> {
            statusBg = kc.soft
            statusFg = kc.accentStart
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = kc.card,
        border = BorderStroke(1.dp, kc.line),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (claim.kind == "cash") {
                            "৳${claim.amount} · ${claim.method}"
                        } else {
                            "Cox’s Bazar Tour"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = kc.text
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelMedium,
                        color = kc.muted
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg
                ) {
                    Text(
                        text = claim.status,
                        style = MaterialTheme.typography.labelLarge,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.dp, color = kc.line)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mobile: ${claim.mobileNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = kc.text
                    )
                    if (claim.fullName.isNotBlank()) {
                        Text(
                            text = "Name: ${claim.fullName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = kc.text
                        )
                    }
                    Text(
                        text = if (ownerEmail.isNotBlank()) "User: $ownerEmail" else "UID: ${item.ownerUserId}",
                        style = MaterialTheme.typography.labelMedium,
                        color = kc.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onCopyNumber(claim.mobileNumber) },
                    modifier = Modifier.testTag("copy_claim_${item.claimId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy mobile number",
                        tint = kc.accentStart,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (claim.status == "Pending") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onMarkRejected,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_claim_${item.claimId}"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, kc.danger),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.danger)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reject", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onMarkPaid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pay_claim_${item.claimId}"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = kc.accentStart,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark Paid", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onResetPending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_claim_${item.claimId}"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, kc.line),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.muted)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Move back to Pending", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AdminUserHistoryCard(
    user: UserStateDoc,
    userClaims: List<AdminClaimItem>,
    sessionsUi: UiState<List<StreakSessionDoc>>?,
    nowMillis: Long,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRefreshSessions: () -> Unit
) {
    val kc = LocalKontinueColors.current
    val isRunning = user.activeStartMillis > 0L
    val activeDays = if (isRunning) {
        ((maxOf(0L, nowMillis - user.activeStartMillis)) / KontinueCatalog.DAY_MILLIS).toInt()
    } else {
        0
    }
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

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
                    .clickable(onClick = onToggleExpand)
                    .padding(14.dp)
                    .testTag("admin_user_${user.userId}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.userEmail.ifBlank { user.userId },
                        style = MaterialTheme.typography.titleMedium,
                        color = kc.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(if (isRunning) "Streak: Day $activeDays" else "Idle")
                            append(" · Check-ins: ${user.rewardDays}d")
                            if (userClaims.isNotEmpty()) append(" · Claims: ${userClaims.size}")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = kc.muted
                    )
                }

                if (user.protectEnabled) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = kc.soft
                    ) {
                        Text(
                            text = "Protected",
                            style = MaterialTheme.typography.labelSmall,
                            color = kc.accentStart,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse user history" else "Expand user history",
                    tint = kc.muted
                )
            }

            if (expanded) {
                HorizontalDivider(thickness = 1.dp, color = kc.line)
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = kc.accentStart,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Streak Sessions",
                                style = MaterialTheme.typography.labelLarge,
                                color = kc.text
                            )
                        }
                        IconButton(onClick = onRefreshSessions, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh sessions",
                                tint = kc.accentStart,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    when (sessionsUi) {
                        null, UiState.Loading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = kc.accentStart,
                                    strokeWidth = 2.dp
                                )
                            }
                        }

                        is UiState.Error -> {
                            Text(
                                text = sessionsUi.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = kc.danger
                            )
                        }

                        is UiState.Success -> {
                            if (sessionsUi.data.isEmpty()) {
                                Text(
                                    text = "No completed streak sessions yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = kc.muted
                                )
                            } else {
                                sessionsUi.data.forEachIndexed { idx, s ->
                                    val durMs = maxOf(0L, s.endMillis - s.startMillis)
                                    val mins = durMs / 60_000L
                                    val durLabel = "${mins / 1440}d ${(mins % 1440) / 60}h ${mins % 60}m"
                                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = dateFmt.format(Date(s.endMillis)),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = kc.muted
                                            )
                                            Text(
                                                text = durLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = kc.accentStart
                                            )
                                        }
                                        if (s.reason.isNotBlank()) {
                                            Text(
                                                text = "Reason: ${s.reason}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = kc.text
                                            )
                                        }
                                    }
                                    if (idx < sessionsUi.data.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = kc.line)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEmptyCard(title: String, subtitle: String) {
    val kc = LocalKontinueColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = kc.card,
        border = BorderStroke(1.dp, kc.line)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = kc.text)
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = kc.muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AdminErrorCard(message: String) {
    val kc = LocalKontinueColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = kc.danger.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, kc.danger.copy(alpha = 0.4f))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = kc.danger,
            modifier = Modifier.padding(16.dp)
        )
    }
}
