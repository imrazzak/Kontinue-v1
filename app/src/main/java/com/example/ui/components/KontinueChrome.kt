package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppPage
import com.example.data.KontinueCatalog
import com.example.data.ThemeMode
import com.example.ui.theme.LocalKontinueColors
import com.example.ui.theme.StatusGreen

@Composable
fun KontinueTopBar(
    currentPage: AppPage,
    isStreakRunning: Boolean,
    isChatRoomActive: Boolean,
    onBackClick: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val kc = LocalKontinueColors.current
    val showBackMode = isChatRoomActive ||
        currentPage == AppPage.LEVELS ||
        currentPage == AppPage.PROTECT ||
        currentPage == AppPage.ADMIN

    Surface(
        color = kc.card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (showBackMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(kc.accentStart)
                                .clickable(onClick = onBackClick)
                                .testTag("back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = currentPage.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = kc.text
                        )
                    }
                    Spacer(Modifier.size(44.dp))
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(34.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                KontinueInfinityMark(modifier = Modifier.size(22.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(if (isStreakRunning) StatusGreen else kc.muted)
                                    .border(2.dp, kc.card, CircleShape)
                            )
                        }
                        Text(
                            text = stringResource(R.string.app_name),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.2.sp,
                            color = kc.text
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(kc.accentStart)
                            .clickable(onClick = onOpenMenu)
                            .testTag("menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_open_menu),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = kc.line)
        }
    }
}

@Composable
private fun KontinueInfinityMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val path = Path().apply {
            moveTo(12f * sx, 12f * sy)
            cubicTo(10f * sx, 9.33f * sy, 8f * sx, 8f * sy, 6f * sx, 8f * sy)
            cubicTo(3.79f * sx, 8f * sy, 2f * sx, 9.79f * sy, 2f * sx, 12f * sy)
            cubicTo(2f * sx, 14.21f * sy, 3.79f * sx, 16f * sy, 6f * sx, 16f * sy)
            cubicTo(8f * sx, 16f * sy, 10f * sx, 14.67f * sy, 12f * sx, 12f * sy)
            cubicTo(14f * sx, 14.67f * sy, 16f * sx, 16f * sy, 18f * sx, 16f * sy)
            cubicTo(20.21f * sx, 16f * sy, 22f * sx, 14.21f * sy, 22f * sx, 12f * sy)
            cubicTo(22f * sx, 9.79f * sy, 20.21f * sx, 8f * sy, 18f * sx, 8f * sy)
            cubicTo(16f * sx, 8f * sy, 14f * sx, 9.33f * sy, 12f * sx, 12f * sy)
            close()
        }
        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(
                width = 2.6f * minOf(sx, sy),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun KontinueDrawerContent(
    themeMode: ThemeMode,
    isSignedIn: Boolean,
    isAdmin: Boolean,
    userEmail: String?,
    isSigningIn: Boolean,
    authError: String?,
    onClose: () -> Unit,
    onNavigate: (AppPage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onClearHistory: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit
) {
    val kc = LocalKontinueColors.current
    ModalDrawerSheet(
        drawerContainerColor = kc.card,
        drawerContentColor = kc.text,
        modifier = Modifier.width(300.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    KontinueInfinityMark(modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = kc.text
                    )
                    Text(
                        text = if (isSignedIn && !userEmail.isNullOrBlank()) userEmail else "Guest mode · Saved on device",
                        style = MaterialTheme.typography.labelMedium,
                        color = kc.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close_menu),
                        tint = kc.muted
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                thickness = 1.dp,
                color = kc.line
            )

            DrawerNavRow(Icons.Rounded.EmojiEvents, stringResource(R.string.menu_levels), "drawer_levels") {
                onNavigate(AppPage.LEVELS)
            }
            DrawerNavRow(Icons.Rounded.Redeem, stringResource(R.string.menu_rewards), "drawer_rewards") {
                onNavigate(AppPage.REWARDS)
            }
            DrawerNavRow(Icons.Rounded.ChatBubble, stringResource(R.string.menu_chat), "drawer_chat") {
                onNavigate(AppPage.CHAT)
            }
            DrawerNavRow(Icons.Rounded.Shield, stringResource(R.string.menu_protect), "drawer_protect") {
                onNavigate(AppPage.PROTECT)
            }
            if (isAdmin) {
                DrawerNavRow(Icons.Rounded.AdminPanelSettings, stringResource(R.string.menu_admin), "drawer_admin") {
                    onNavigate(AppPage.ADMIN)
                }
            }

            Text(
                text = stringResource(R.string.menu_appearance).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = kc.muted,
                modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 6.dp)
            )

            DrawerThemeRow(
                icon = Icons.Rounded.LightMode,
                label = stringResource(R.string.menu_theme_light),
                selected = themeMode == ThemeMode.LIGHT,
                tag = "theme_light"
            ) { onSelectTheme(ThemeMode.LIGHT) }

            DrawerThemeRow(
                icon = Icons.Rounded.DarkMode,
                label = stringResource(R.string.menu_theme_dark),
                selected = themeMode == ThemeMode.DARK,
                tag = "theme_dark"
            ) { onSelectTheme(ThemeMode.DARK) }

            DrawerThemeRow(
                icon = Icons.Rounded.BrightnessAuto,
                label = stringResource(R.string.menu_theme_system),
                selected = themeMode == ThemeMode.SYSTEM,
                tag = "theme_system"
            ) { onSelectTheme(ThemeMode.SYSTEM) }

            Text(
                text = "ACCOUNT SYNC",
                style = MaterialTheme.typography.labelSmall,
                color = kc.muted,
                modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 6.dp)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = kc.bg,
                border = BorderStroke(1.dp, kc.line)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (isSignedIn) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = kc.accentStart,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userEmail ?: "Signed in with Google",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = kc.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Cloud backup active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = kc.accentStart
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("drawer_sign_out"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, kc.line),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.muted)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.menu_sign_out), style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Text(
                            text = "Optional Gmail sign-in",
                            style = MaterialTheme.typography.labelLarge,
                            color = kc.text
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Back up your streaks and unlock live stranger chat.",
                            style = MaterialTheme.typography.labelMedium,
                            color = kc.muted
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("drawer_google_sign_in"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kc.accentStart,
                                contentColor = Color.White
                            )
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSigningIn) "Signing in..." else stringResource(R.string.sign_in_google),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (!authError.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.labelMedium,
                                color = kc.danger
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f, fill = true))
            Spacer(Modifier.height(14.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClearHistory)
                    .testTag("drawer_clear_history"),
                color = kc.bg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, kc.line)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = kc.danger,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.menu_clear_history),
                        style = MaterialTheme.typography.labelLarge,
                        color = kc.danger
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    val kc = LocalKontinueColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = kc.accentStart,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = kc.text,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = kc.muted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DrawerThemeRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val kc = LocalKontinueColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) kc.soft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = kc.accentStart,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = kc.text,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = kc.accentStart,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun KontinueNotchedBottomBar(
    currentPage: AppPage,
    isStreakRunning: Boolean,
    onSelectPage: (AppPage) -> Unit,
    onStartOrStopClick: () -> Unit
) {
    val kc = LocalKontinueColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
        ) {
            // Exact HTML SVG arch notch silhouette with crisp visible 1px (1dp) border
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val u = 1.dp.toPx()
                val barTop = 28f * u
                val strokeWidthPx = maxOf(1.25f * u, 2f)

                val filletRadius = 12f * u
                val archRadius = 39f * u
                val leftFilletCx = cx - 43.27f * u
                val leftFilletCy = barTop - 12f * u
                val rightFilletCx = cx + 43.27f * u
                val rightFilletCy = barTop - 12f * u
                val archCy = barTop + 15f * u

                val topEdgePath = Path().apply {
                    moveTo(0f, barTop)
                    lineTo(leftFilletCx, barTop)
                    arcTo(
                        rect = Rect(
                            left = leftFilletCx - filletRadius,
                            top = leftFilletCy - filletRadius,
                            right = leftFilletCx + filletRadius,
                            bottom = leftFilletCy + filletRadius
                        ),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = -58.05f,
                        forceMoveTo = false
                    )
                    arcTo(
                        rect = Rect(
                            left = cx - archRadius,
                            top = archCy - archRadius,
                            right = cx + archRadius,
                            bottom = archCy + archRadius
                        ),
                        startAngleDegrees = 211.97f,
                        sweepAngleDegrees = 116.06f,
                        forceMoveTo = false
                    )
                    arcTo(
                        rect = Rect(
                            left = rightFilletCx - filletRadius,
                            top = rightFilletCy - filletRadius,
                            right = rightFilletCx + filletRadius,
                            bottom = rightFilletCy + filletRadius
                        ),
                        startAngleDegrees = 148.05f,
                        sweepAngleDegrees = -58.05f,
                        forceMoveTo = false
                    )
                    lineTo(w, barTop)
                }

                val fillPath = Path().apply {
                    addPath(topEdgePath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    color = kc.card
                )
                drawPath(
                    path = topEdgePath,
                    color = kc.line,
                    style = Stroke(
                        width = strokeWidthPx,
                        cap = StrokeCap.Butt,
                        join = StrokeJoin.Round
                    )
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                NavTabItem(
                    label = stringResource(R.string.nav_home),
                    selected = currentPage == AppPage.HOME,
                    activeIcon = Icons.Rounded.Home,
                    inactiveIcon = Icons.Outlined.Home,
                    tag = "tab_home",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectPage(AppPage.HOME) }
                )
                NavTabItem(
                    label = stringResource(R.string.nav_chat),
                    selected = currentPage == AppPage.CHAT,
                    activeIcon = Icons.Rounded.ChatBubble,
                    inactiveIcon = Icons.Outlined.ChatBubbleOutline,
                    tag = "tab_chat",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectPage(AppPage.CHAT) }
                )
                Spacer(Modifier.width(78.dp))
                NavTabItem(
                    label = stringResource(R.string.nav_rewards),
                    selected = currentPage == AppPage.REWARDS,
                    activeIcon = Icons.Rounded.Redeem,
                    inactiveIcon = Icons.Outlined.Redeem,
                    tag = "tab_rewards",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectPage(AppPage.REWARDS) }
                )
                NavTabItem(
                    label = stringResource(R.string.nav_history),
                    selected = currentPage == AppPage.HISTORY,
                    activeIcon = Icons.Rounded.History,
                    inactiveIcon = Icons.Outlined.History,
                    tag = "tab_history",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectPage(AppPage.HISTORY) }
                )
            }

            // Center Floating Start / Stop Button matching HTML 78dp outer / 10dp card border
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 4.dp)
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(kc.card)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(
                        if (isStreakRunning) {
                            Brush.linearGradient(listOf(kc.danger, kc.danger))
                        } else {
                            Brush.linearGradient(listOf(kc.accentEnd, kc.accentStart))
                        }
                    )
                    .clickable(onClick = onStartOrStopClick)
                    .testTag("start_stop_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isStreakRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isStreakRunning) R.string.action_stop else R.string.action_start
                    ),
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(kc.card)
                .navigationBarsPadding()
        )
    }
}

@Composable
private fun NavTabItem(
    label: String,
    selected: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val kc = LocalKontinueColors.current
    val tint = if (selected) kc.accentStart else kc.muted

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) activeIcon else inactiveIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = tint,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuitStreakSheet(
    onDismiss: () -> Unit,
    onConfirmQuit: (String) -> Unit
) {
    val kc = LocalKontinueColors.current
    var reason by remember { mutableStateOf("") }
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
                text = "Why are you quitting?",
                style = MaterialTheme.typography.titleLarge,
                color = kc.text
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Please share a reason to end this session.",
                style = MaterialTheme.typography.bodyMedium,
                color = kc.muted
            )
            Spacer(Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KontinueCatalog.QUIT_REASONS.forEach { chipLabel ->
                    val selected = reason == chipLabel
                    FilterChip(
                        selected = selected,
                        onClick = { reason = chipLabel },
                        label = { Text(chipLabel, style = MaterialTheme.typography.labelMedium) },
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

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = reason,
                onValueChange = { if (it.length <= 200) reason = it },
                placeholder = { Text("Write your reason...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .testTag("quit_reason_input"),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = kc.bg,
                    unfocusedContainerColor = kc.bg,
                    focusedBorderColor = kc.accentStart,
                    unfocusedBorderColor = kc.line
                )
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("keep_going_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kc.soft,
                        contentColor = kc.text
                    )
                ) {
                    Text("Keep going", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = { onConfirmQuit(reason.trim()) },
                    enabled = reason.trim().length >= 3,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_quit_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kc.danger,
                        contentColor = Color.White,
                        disabledContainerColor = kc.danger.copy(alpha = 0.4f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                    )
                ) {
                    Text("Quit", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ClearHistoryDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val kc = LocalKontinueColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = kc.card,
        titleContentColor = kc.text,
        textContentColor = kc.muted,
        title = {
            Text("Clear all history?", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(
                "This will permanently delete every past session. This can’t be undone.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = kc.danger,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("confirm_clear_history")
            ) {
                Text("Clear history")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = kc.text)
            }
        }
    )
}
