package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserStateDoc
import com.example.ui.theme.LocalKontinueColors
import com.example.ui.theme.StatusGreen

@Composable
fun ContentProtectionScreen(
    userState: UserStateDoc,
    onToggleEnabled: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val kc = LocalKontinueColors.current
    val enabled = userState.protectEnabled

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleEnabled(!enabled) }
                    .testTag("protect_card_toggle"),
                shape = RoundedCornerShape(12.dp),
                color = kc.card,
                border = BorderStroke(1.dp, if (enabled) kc.accentStart.copy(alpha = 0.5f) else kc.line),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (enabled) StatusGreen.copy(alpha = 0.14f) else kc.soft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (enabled) StatusGreen else kc.accentStart,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Content Protection",
                            style = MaterialTheme.typography.titleMedium,
                            color = kc.text
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (enabled) {
                                "Protection is ON. Stay committed to your clean streak."
                            } else {
                                "Check this box to turn on Content Protection."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = kc.muted
                        )
                    }

                    Checkbox(
                        checked = enabled,
                        onCheckedChange = { checked -> onToggleEnabled(checked) },
                        modifier = Modifier.testTag("protect_checkbox"),
                        colors = CheckboxDefaults.colors(
                            checkedColor = kc.accentStart,
                            uncheckedColor = kc.muted,
                            checkmarkColor = Color.White
                        )
                    )
                }
            }
        }
    }
}
