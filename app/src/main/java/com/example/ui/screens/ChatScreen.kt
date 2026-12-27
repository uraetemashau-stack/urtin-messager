package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatMessage
import com.example.data.PrivateContact
import com.example.data.UrtinUser
import com.example.ui.components.MessageBubble
import com.example.ui.components.MessageComposerBar
import com.example.ui.components.UrtinAvatar
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinOnlineGreen
import com.example.ui.theme.UrtinPaleBlue
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite
import com.example.util.VoiceNotePlayer
import com.example.util.VoiceNoteRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@Composable
fun ChatScreen(
    chatId: String,
    peerUrtin: String,
    myUrtinNumber: String,
    peerUser: UrtinUser?,
    peerContact: PrivateContact?,
    messagesFlow: Flow<List<ChatMessage>>,
    onActiveChanged: (Boolean) -> Unit,
    onSendText: (String) -> Unit,
    onSendVoice: (base64: String, durationSec: Long) -> Unit,
    onMarkRead: (List<ChatMessage>) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val listState = rememberLazyListState()

    var messageText by remember { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    val recorder = remember { VoiceNoteRecorder(context) }

    val displayName = peerContact?.customName?.takeIf { it.isNotBlank() }
        ?: peerUser?.fullName
        ?: peerContact?.displayName
        ?: peerUrtin
    val photoBase64 = peerUser?.photoBase64?.takeIf { it.isNotBlank() }
        ?: peerContact?.photoBase64.orEmpty()
    val isOnline = peerUser?.online ?: false

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.startRecording()) {
                isRecording = true
                recordingSeconds = 0L
            }
        } else {
            Toast.makeText(
                context,
                "Autorisez le microphone pour envoyer des messages vocaux.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    DisposableEffect(chatId) {
        onActiveChanged(true)
        onDispose {
            onActiveChanged(false)
            recorder.cancel()
            VoiceNotePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000L)
            recordingSeconds += 1L
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
            onMarkRead(messages)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(UrtinWhite)
                .border(width = 1.dp, color = UrtinSoftBlueContainer)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("chat_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.chat_back_cd),
                    tint = UrtinSkyBlue,
                )
            }
            UrtinAvatar(
                photoBase64 = photoBase64,
                fallbackText = displayName,
                size = 42.dp,
                showOnlineDot = true,
                online = isOnline,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = UrtinLightBlueText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isOnline) stringResource(R.string.status_online) else "URTIN : $peerUrtin",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnline) UrtinOnlineGreen else UrtinPaleBlue,
                    maxLines = 1,
                )
            }
        }

        // Messages
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(UrtinWhite),
        ) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.chat_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = UrtinSoftBlueText,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(messages, key = { it.messageId.ifBlank { "${it.senderId}_${it.hashCode()}" } }) { msg ->
                        val isMine = msg.senderId == myUrtinNumber
                        val isRead = msg.readBy.any { it != myUrtinNumber }
                        val isPlaying = playingMessageId == msg.messageId
                        MessageBubble(
                            message = msg,
                            isMine = isMine,
                            isGroup = false,
                            isReadByOther = isRead,
                            isPlayingVoice = isPlaying,
                            onPlayVoiceClick = {
                                if (isPlaying) {
                                    VoiceNotePlayer.stop()
                                    playingMessageId = null
                                } else if (msg.voiceBase64.isNotBlank()) {
                                    val started = VoiceNotePlayer.play(
                                        context = context,
                                        messageId = msg.messageId,
                                        base64 = msg.voiceBase64,
                                        onComplete = { playingMessageId = null },
                                    )
                                    playingMessageId = if (started) msg.messageId else null
                                }
                            },
                        )
                    }
                }
            }
        }

        MessageComposerBar(
            messageText = messageText,
            onMessageTextChange = { messageText = it },
            onSendText = {
                if (messageText.isNotBlank()) {
                    onSendText(messageText)
                    messageText = ""
                    showEmojiPicker = false
                }
            },
            showEmojiPicker = showEmojiPicker,
            onToggleEmojiPicker = { showEmojiPicker = !showEmojiPicker },
            isRecordingVoice = isRecording,
            recordingSeconds = recordingSeconds,
            onStartVoiceRecord = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    if (recorder.startRecording()) {
                        isRecording = true
                        recordingSeconds = 0L
                    }
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onCancelVoiceRecord = {
                recorder.cancel()
                isRecording = false
                recordingSeconds = 0L
            },
            onStopAndSendVoice = {
                val encoded = recorder.stopAndEncode()
                isRecording = false
                recordingSeconds = 0L
                if (encoded != null) {
                    onSendVoice(encoded.first, encoded.second)
                } else {
                    Toast.makeText(
                        context,
                        "Message vocal trop court ou trop long.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
        )
    }
}
