package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.UrtinRepository
import com.example.ui.theme.UrtinBorderBlue
import com.example.ui.theme.UrtinErrorRed
import com.example.ui.theme.UrtinIceSurface
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinOnlineGreen
import com.example.ui.theme.UrtinPaleBlue
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite
import com.example.util.ImageUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UrtinAvatar(
    photoBase64: String,
    fallbackText: String,
    size: Dp = 50.dp,
    showOnlineDot: Boolean = false,
    online: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val bitmap: Bitmap? = remember(photoBase64) {
        if (photoBase64.isNotBlank()) ImageUtils.decodeBase64Bitmap(photoBase64) else null
    }
    val initials = remember(fallbackText) {
        fallbackText.trim()
            .split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "U" }
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(UrtinSoftBlueContainer)
                .border(1.5.dp, UrtinBorderBlue, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Photo de $fallbackText",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = initials,
                    color = UrtinSkyBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp,
                )
            }
        }
        if (showOnlineDot && online) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.28f).coerceAtLeast(11f).dp)
                    .clip(CircleShape)
                    .background(UrtinWhite)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(UrtinOnlineGreen)
            )
        }
    }
}

@Composable
fun UrtinOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = if (isError) UrtinErrorRed else UrtinSoftBlueText) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = UrtinPaleBlue) }
        } else null,
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = if (isError) UrtinErrorRed else UrtinSkyBlue) }
        },
        trailingIcon = trailingContent,
        singleLine = singleLine,
        isError = isError,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = UrtinLightBlueText,
            unfocusedTextColor = UrtinLightBlueText,
            focusedContainerColor = UrtinWhite,
            unfocusedContainerColor = UrtinWhite,
            focusedBorderColor = UrtinSkyBlue,
            unfocusedBorderColor = UrtinBorderBlue,
            errorBorderColor = UrtinErrorRed,
            cursorColor = UrtinSkyBlue,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun CreatorsFooter(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = UrtinWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, UrtinSoftBlueContainer),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.creators_heading),
                style = MaterialTheme.typography.labelMedium,
                color = UrtinSkyBlue,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.creator_1),
                style = MaterialTheme.typography.bodySmall,
                color = UrtinLightBlueText,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.creator_2),
                style = MaterialTheme.typography.bodySmall,
                color = UrtinLightBlueText,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.creator_3),
                style = MaterialTheme.typography.bodySmall,
                color = UrtinLightBlueText,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(UrtinSoftBlueContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = UrtinSkyBlue,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = UrtinLightBlueText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = UrtinSoftBlueText,
            textAlign = TextAlign.Center,
        )
    }
}

fun formatMessageTime(date: Date?): String {
    if (date == null) return ""
    return SimpleDateFormat("HH:mm", Locale.FRANCE).format(date)
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    isGroup: Boolean,
    isReadByOther: Boolean,
    isPlayingVoice: Boolean,
    onPlayVoiceClick: () -> Unit,
) {
    val timeText = remember(message.createdAt) { formatMessageTime(message.createdAt?.toDate()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    ) {
        if (isGroup && !isMine && message.senderName.isNotBlank()) {
            Text(
                text = message.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = UrtinSkyBlue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 10.dp, bottom = 2.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp,
            ),
            color = if (isMine) UrtinSoftBlueContainer else UrtinWhite,
            border = BorderStroke(
                width = 1.dp,
                color = if (isMine) UrtinSkyBlue.copy(alpha = 0.45f) else UrtinBorderBlue,
            ),
            modifier = Modifier.widthIn(max = 285.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (message.type == ChatMessage.TYPE_VOICE) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onPlayVoiceClick)
                            .padding(end = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(UrtinSkyBlue),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlayingVoice) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlayingVoice) "Pause" else "Écouter",
                                tint = UrtinWhite,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = UrtinSkyBlue,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = UrtinRepository.formatDuration(message.voiceDurationSec.coerceAtLeast(1L)),
                            style = MaterialTheme.typography.labelLarge,
                            color = UrtinLightBlueText,
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = UrtinLightBlueText,
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = UrtinSoftBlueText,
                    )
                    if (isMine) {
                        Icon(
                            imageVector = if (isReadByOther) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                            contentDescription = if (isReadByOther) "Lu" else "Envoyé",
                            tint = if (isReadByOther) UrtinSkyBlue else UrtinPaleBlue,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

private val QuickEmojis = listOf(
    "😊", "😂", "❤️", "👍", "🙏", "🔥", "🎉", "😍",
    "😎", "🤝", "👋", "✨", "💯", "🥳", "😢", "😮",
    "🤔", "👏", "🥰", "🌟", "💬", "🎤", "📸", "👌",
)

@Composable
fun MessageComposerBar(
    messageText: String,
    onMessageTextChange: (String) -> Unit,
    onSendText: () -> Unit,
    showEmojiPicker: Boolean,
    onToggleEmojiPicker: () -> Unit,
    isRecordingVoice: Boolean,
    recordingSeconds: Long,
    onStartVoiceRecord: () -> Unit,
    onCancelVoiceRecord: () -> Unit,
    onStopAndSendVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(UrtinWhite)
            .border(width = 1.dp, color = UrtinSoftBlueContainer),
    ) {
        AnimatedVisibility(visible = showEmojiPicker && !isRecordingVoice) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UrtinWhite)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                QuickEmojis.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onMessageTextChange(messageText + emoji) }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = emoji, fontSize = 24.sp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isRecordingVoice) {
                IconButton(
                    onClick = onCancelVoiceRecord,
                    modifier = Modifier.testTag("cancel_voice_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.chat_cancel_voice_cd),
                        tint = UrtinErrorRed,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = UrtinIceSurface,
                    border = BorderStroke(1.dp, UrtinBorderBlue),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(UrtinErrorRed)
                        )
                        Text(
                            text = stringResource(
                                R.string.chat_voice_recording,
                                UrtinRepository.formatDuration(recordingSeconds)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = UrtinLightBlueText,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = UrtinSkyBlue,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onStopAndSendVoice)
                        .testTag("send_voice_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.chat_stop_send_voice_cd),
                            tint = UrtinWhite,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = onToggleEmojiPicker,
                    modifier = Modifier.testTag("emoji_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                        contentDescription = stringResource(R.string.chat_emoji_cd),
                        tint = UrtinSkyBlue,
                    )
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = onMessageTextChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chat_input_placeholder),
                            color = UrtinPaleBlue,
                        )
                    },
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UrtinLightBlueText,
                        unfocusedTextColor = UrtinLightBlueText,
                        focusedContainerColor = UrtinWhite,
                        unfocusedContainerColor = UrtinWhite,
                        focusedBorderColor = UrtinSkyBlue,
                        unfocusedBorderColor = UrtinBorderBlue,
                        cursorColor = UrtinSkyBlue,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("message_input_field"),
                )

                IconButton(
                    onClick = onStartVoiceRecord,
                    modifier = Modifier.testTag("voice_record_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.chat_mic_cd),
                        tint = UrtinSkyBlue,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = UrtinSkyBlue,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onSendText)
                        .testTag("send_message_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.chat_send_cd),
                            tint = UrtinWhite,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
