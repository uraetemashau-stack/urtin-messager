package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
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
import com.example.data.UrtinGroup
import com.example.data.UrtinUser
import com.example.ui.components.MessageBubble
import com.example.ui.components.MessageComposerBar
import com.example.ui.components.UrtinAvatar
import com.example.ui.theme.UrtinErrorRed
import com.example.ui.theme.UrtinIceSurface
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite
import com.example.util.VoiceNotePlayer
import com.example.util.VoiceNoteRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@Composable
fun GroupChatScreen(
    groupId: String,
    myUrtinNumber: String,
    allUsers: List<UrtinUser>,
    groupFlow: Flow<UrtinGroup?>,
    messagesFlow: Flow<List<ChatMessage>>,
    onActiveChanged: (Boolean) -> Unit,
    onSendText: (String) -> Unit,
    onSendVoice: (base64: String, durationSec: Long) -> Unit,
    onMarkRead: (List<ChatMessage>) -> Unit,
    onAddMember: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val group by groupFlow.collectAsStateWithLifecycle(initialValue = null)
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val listState = rememberLazyListState()

    var messageText by remember { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var showMembersDialog by remember { mutableStateOf(false) }

    val recorder = remember { VoiceNoteRecorder(context) }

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

    DisposableEffect(groupId) {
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

    val isAdmin = group?.adminId == myUrtinNumber

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(UrtinWhite)
                .border(width = 1.dp, color = UrtinSoftBlueContainer)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("group_chat_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.chat_back_cd),
                    tint = UrtinSkyBlue,
                )
            }
            UrtinAvatar(
                photoBase64 = group?.photoBase64.orEmpty(),
                fallbackText = group?.name.orEmpty().ifBlank { "G" },
                size = 42.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { showMembersDialog = true },
            ) {
                Text(
                    text = group?.name ?: "Groupe",
                    style = MaterialTheme.typography.titleMedium,
                    color = UrtinLightBlueText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${group?.memberIds?.size ?: 0} membre(s) • Appuyez pour gérer",
                    style = MaterialTheme.typography.labelSmall,
                    color = UrtinSoftBlueText,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = { showMembersDialog = true },
                modifier = Modifier.testTag("group_info_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = stringResource(R.string.group_members_title),
                    tint = UrtinSkyBlue,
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
                            isGroup = true,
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

    if (showMembersDialog && group != null) {
        val currentGroup = group!!
        val usersMap = allUsers.associateBy { it.effectiveNumber }
        val nonMembers = allUsers.filter { !currentGroup.memberIds.contains(it.effectiveNumber) }

        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            containerColor = UrtinWhite,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Group, contentDescription = null, tint = UrtinSkyBlue)
                    Text(
                        text = currentGroup.name,
                        color = UrtinLightBlueText,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isAdmin) {
                        Surface(
                            color = UrtinIceSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, UrtinSoftBlueContainer),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Code privé du groupe : ${currentGroup.privateCode}",
                                style = MaterialTheme.typography.labelMedium,
                                color = UrtinSkyBlue,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Text(
                        text = "${stringResource(R.string.group_members_title)} (${currentGroup.memberIds.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = UrtinLightBlueText,
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(currentGroup.memberIds, key = { it }) { memberNumber ->
                            val user = usersMap[memberNumber]
                            val memberIsAdmin = memberNumber == currentGroup.adminId
                            Surface(
                                color = UrtinWhite,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, UrtinSoftBlueContainer),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    UrtinAvatar(
                                        photoBase64 = user?.photoBase64.orEmpty(),
                                        fallbackText = user?.fullName ?: memberNumber,
                                        size = 36.dp,
                                        showOnlineDot = true,
                                        online = user?.online ?: false,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user?.fullName ?: memberNumber,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = UrtinLightBlueText,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = memberNumber,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = UrtinSoftBlueText,
                                        )
                                    }
                                    if (memberIsAdmin) {
                                        Surface(
                                            color = UrtinSoftBlueContainer,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.group_admin_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = UrtinSkyBlue,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    } else if (isAdmin) {
                                        IconButton(
                                            onClick = { onRemoveMember(memberNumber) },
                                            modifier = Modifier.testTag("remove_member_$memberNumber"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonRemove,
                                                contentDescription = stringResource(R.string.group_remove_member),
                                                tint = UrtinErrorRed,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (nonMembers.isNotEmpty() && isAdmin) {
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.group_add_member),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = UrtinSkyBlue,
                                )
                            }
                            items(nonMembers, key = { "add_${it.effectiveNumber}" }) { user ->
                                Surface(
                                    color = UrtinIceSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onAddMember(user.effectiveNumber) },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        UrtinAvatar(
                                            photoBase64 = user.photoBase64,
                                            fallbackText = user.fullName,
                                            size = 34.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = user.fullName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = UrtinLightBlueText,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = stringResource(R.string.group_add_member),
                                            tint = UrtinSkyBlue,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMembersDialog = false }) {
                    Text(stringResource(R.string.action_close), color = UrtinSkyBlue)
                }
            },
        )
    }
}
