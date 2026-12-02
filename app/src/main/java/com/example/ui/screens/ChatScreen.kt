package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KontinueCatalog
import com.example.data.UserStateDoc
import com.example.ui.ChatSessionState
import com.example.ui.DisplayChatMessage
import com.example.ui.theme.FemaleAvatarEnd
import com.example.ui.theme.FemaleAvatarStart
import com.example.ui.theme.LocalKontinueColors
import com.example.ui.theme.MaleAvatarEnd
import com.example.ui.theme.MaleAvatarStart

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    userState: UserStateDoc,
    chatState: ChatSessionState,
    messages: List<DisplayChatMessage>,
    chatError: String?,
    onFindStranger: (name: String, ageText: String, gender: String) -> Unit,
    onCancelSearch: () -> Unit,
    onStartPractice: () -> Unit,
    onSendMessage: (String) -> Unit,
    onNextStranger: (name: String, ageText: String, gender: String) -> Unit,
    onEndChat: () -> Unit,
    onBackHome: () -> Unit
) {
    val kc = LocalKontinueColors.current
    var name by remember(userState.userId) { mutableStateOf(userState.chatName) }
    var ageText by remember(userState.userId) {
        mutableStateOf(if (userState.chatAge > 0L) userState.chatAge.toString() else "")
    }
    var gender by remember(userState.userId) { mutableStateOf(userState.chatGender) }

    BackHandler {
        if (chatState is ChatSessionState.Room || chatState is ChatSessionState.Searching) {
            onEndChat()
        } else {
            onBackHome()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (chatState) {
            ChatSessionState.Idle -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.card,
                        border = BorderStroke(1.dp, kc.line)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(kc.accentStart, kc.accentEnd))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Talk to someone new",
                                style = MaterialTheme.typography.titleLarge,
                                color = kc.text
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "We’ll connect you with a random person who is online right now. You stay anonymous.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = kc.muted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))

                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 20) name = it },
                                placeholder = { Text("Your name (optional)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_name_input"),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = kc.bg,
                                    unfocusedContainerColor = kc.bg,
                                    focusedBorderColor = kc.accentStart,
                                    unfocusedBorderColor = kc.line
                                )
                            )

                            Spacer(Modifier.height(8.dp))

                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { input ->
                                    ageText = input.filter { it.isDigit() }.take(2)
                                },
                                placeholder = { Text("Your age (optional, 18+)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_age_input"),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = kc.bg,
                                    unfocusedContainerColor = kc.bg,
                                    focusedBorderColor = kc.accentStart,
                                    unfocusedBorderColor = kc.line
                                )
                            )

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "I am",
                                style = MaterialTheme.typography.labelMedium,
                                color = kc.muted,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GenderChip("Male", "m", gender == "m", MaleAvatarStart) { gender = "m" }
                                GenderChip("Female", "f", gender == "f", FemaleAvatarStart) { gender = "f" }
                                GenderChip("Prefer not to say", "", gender == "", kc.accentStart) { gender = "" }
                            }

                            Spacer(Modifier.height(16.dp))

                            Button(
                                onClick = { onFindStranger(name, ageText, gender) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("find_stranger_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = kc.accentStart,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Find a stranger", style = MaterialTheme.typography.labelLarge)
                            }

                            if (!chatError.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = chatError,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = kc.danger,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Chat is for ages 18+. Be respectful and don’t share personal information.",
                                style = MaterialTheme.typography.labelMedium,
                                color = kc.muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }

            is ChatSessionState.Searching -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.card,
                        border = BorderStroke(1.dp, kc.line)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(44.dp),
                                color = kc.accentStart,
                                strokeWidth = 4.dp
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Looking for someone online…",
                                style = MaterialTheme.typography.titleMedium,
                                color = kc.text
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "If nobody is online right now, we’ll keep waiting and connect you as soon as someone joins.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = kc.muted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            OutlinedButton(
                                onClick = onCancelSearch,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cancel_search_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.5.dp, kc.accentStart)
                            ) {
                                Text("Cancel", color = kc.accentStart, style = MaterialTheme.typography.labelLarge)
                            }

                            AnimatedVisibility(visible = chatState.showPracticeOption) {
                                Column(
                                    modifier = Modifier.padding(top = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No other users are online at this moment.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = kc.muted,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = onStartPractice,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("start_practice_chat_button"),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = kc.soft,
                                            contentColor = kc.accentStart
                                        )
                                    ) {
                                        Text(
                                            text = "Practice with simulated stranger",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is ChatSessionState.Room -> {
                ChatRoomView(
                    room = chatState,
                    messages = messages,
                    onSendMessage = onSendMessage,
                    onNext = { onNextStranger(name, ageText, gender) },
                    onEnd = onEndChat
                )
            }
        }
    }
}

@Composable
private fun GenderChip(
    label: String,
    value: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit
) {
    val kc = LocalKontinueColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.testTag("gender_chip_${value.ifEmpty { "none" }}"),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = selectedColor,
            selectedLabelColor = Color.White,
            containerColor = Color.Transparent,
            labelColor = kc.text
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = kc.line,
            selectedBorderColor = selectedColor
        )
    )
}

@Composable
private fun ChatRoomView(
    room: ChatSessionState.Room,
    messages: List<DisplayChatMessage>,
    onSendMessage: (String) -> Unit,
    onNext: () -> Unit,
    onEnd: () -> Unit
) {
    val kc = LocalKontinueColors.current
    var draft by remember { mutableStateOf("") }
    var showEmojiPanel by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val avatarBrush = when (room.partnerGender) {
        "m" -> Brush.linearGradient(listOf(MaleAvatarStart, MaleAvatarEnd))
        "f" -> Brush.linearGradient(listOf(FemaleAvatarStart, FemaleAvatarEnd))
        else -> Brush.linearGradient(listOf(kc.soft, kc.soft))
    }
    val avatarIconTint = if (room.partnerGender in listOf("m", "f")) Color.White else kc.accentStart

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .imePadding()
    ) {
        // Peer Header Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(12.dp),
            color = kc.card,
            border = BorderStroke(1.dp, kc.line)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(avatarBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = avatarIconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val peerTitle = buildString {
                        append(room.partnerName.ifBlank { "Stranger" })
                        if (room.partnerAge > 0) append(", ${room.partnerAge}")
                    }
                    Text(
                        text = peerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = kc.text
                    )
                    Text(
                        text = when {
                            !room.connected -> "Disconnected"
                            room.isDemo -> "Connected · Practice mode"
                            else -> "Connected"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = kc.muted
                    )
                }

                Button(
                    onClick = onNext,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = kc.accentStart,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("chat_next_button")
                ) {
                    Text("Next", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onEnd,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, kc.danger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.danger),
                    modifier = Modifier.testTag("chat_end_button")
                ) {
                    Text("End", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Messages list
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(12.dp),
            color = kc.card,
            border = BorderStroke(1.dp, kc.line)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    when (msg.senderType) {
                        DisplayChatMessage.SenderType.SYSTEM -> {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.labelMedium,
                                color = kc.muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        }
                        DisplayChatMessage.SenderType.ME -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = kc.accentStart,
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                        DisplayChatMessage.SenderType.THEM -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = kc.bg,
                                    border = BorderStroke(1.dp, kc.line),
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = kc.text,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Emoji Picker Panel
        AnimatedVisibility(visible = showEmojiPanel && room.connected) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = kc.card,
                border = BorderStroke(1.dp, kc.line)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 150.dp)
                        .padding(8.dp)
                ) {
                    items(KontinueCatalog.CHAT_EMOJIS) { emoji ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (draft.length + emoji.length <= 500) {
                                        draft += emoji
                                    }
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
        }

        // Input Bar
        Surface(
            color = kc.card,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column {
                HorizontalDivider(thickness = 1.dp, color = kc.line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = room.connected) {
                                showEmojiPanel = !showEmojiPanel
                            }
                            .testTag("chat_emoji_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (showEmojiPanel) kc.soft else kc.bg,
                        border = BorderStroke(1.dp, kc.line)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                                contentDescription = "Emoji",
                                tint = if (showEmojiPanel) kc.accentStart else kc.muted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 500) draft = it },
                        enabled = room.connected,
                        placeholder = { Text("Type a message…") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (draft.isNotBlank()) {
                                    onSendMessage(draft)
                                    draft = ""
                                    showEmojiPanel = false
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = kc.bg,
                            unfocusedContainerColor = kc.bg,
                            focusedBorderColor = kc.accentStart,
                            unfocusedBorderColor = kc.line
                        )
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (room.connected) kc.accentStart else kc.line)
                            .clickable(enabled = room.connected) {
                                if (draft.isNotBlank()) {
                                    onSendMessage(draft)
                                    draft = ""
                                    showEmojiPanel = false
                                }
                            }
                            .testTag("chat_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
