package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PrivateChat
import com.example.data.PrivateContact
import com.example.data.UrtinRepository
import com.example.data.UrtinUser
import com.example.ui.components.EmptyStateView
import com.example.ui.components.UrtinAvatar
import com.example.ui.components.formatMessageTime
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite

private data class PrivateDiscussionRow(
    val peerUrtin: String,
    val displayName: String,
    val photoBase64: String,
    val online: Boolean,
    val lastMessage: String,
    val lastTime: String,
    val unreadCount: Long,
    val lastTimestampMs: Long,
    val chatId: String,
)

@Composable
fun PrivateChatsScreen(
    myUrtinNumber: String,
    contacts: List<PrivateContact>,
    chats: List<PrivateChat>,
    allUsers: List<UrtinUser>,
    onOpenChat: (chatId: String, peerUrtin: String) -> Unit,
    onAddContactClick: () -> Unit,
) {
    val rows = remember(myUrtinNumber, contacts, chats, allUsers) {
        val usersById = allUsers.associateBy { it.effectiveNumber }
        val chatsByPeer = mutableMapOf<String, PrivateChat>()
        chats.forEach { chat ->
            val peer = chat.participants.firstOrNull { it != myUrtinNumber }
            if (peer != null) chatsByPeer[peer] = chat
        }

        val allPeerIds = (contacts.map { it.effectiveNumber } + chatsByPeer.keys).distinct()
        allPeerIds.map { peerId ->
            val contact = contacts.firstOrNull { it.effectiveNumber == peerId }
            val user = usersById[peerId]
            val chat = chatsByPeer[peerId]
            val name = contact?.customName?.takeIf { it.isNotBlank() }
                ?: user?.fullName
                ?: contact?.displayName
                ?: peerId
            val photo = user?.photoBase64?.takeIf { it.isNotBlank() }
                ?: contact?.photoBase64.orEmpty()
            val ts = chat?.lastMessageAt?.toDate()
            PrivateDiscussionRow(
                peerUrtin = peerId,
                displayName = name,
                photoBase64 = photo,
                online = user?.online ?: false,
                lastMessage = chat?.lastMessage?.takeIf { it.isNotBlank() } ?: "Appuyez pour discuter",
                lastTime = formatMessageTime(ts),
                unreadCount = chat?.unreadCount?.get(myUrtinNumber) ?: 0L,
                lastTimestampMs = ts?.time ?: 0L,
                chatId = chat?.chatId ?: UrtinRepository.buildChatId(myUrtinNumber, peerId),
            )
        }.sortedWith(compareByDescending<PrivateDiscussionRow> { it.lastTimestampMs }.thenBy { it.displayName.lowercase() })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (rows.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = stringResource(R.string.private_empty_title),
                    subtitle = stringResource(R.string.private_empty_subtitle),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(rows, key = { it.peerUrtin }) { row ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = UrtinWhite,
                            border = BorderStroke(1.dp, UrtinSoftBlueContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenChat(row.chatId, row.peerUrtin) }
                                .testTag("private_chat_${row.peerUrtin}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UrtinAvatar(
                                    photoBase64 = row.photoBase64,
                                    fallbackText = row.displayName,
                                    size = 54.dp,
                                    showOnlineDot = true,
                                    online = row.online,
                                )

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = row.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = UrtinLightBlueText,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (row.lastTime.isNotEmpty()) {
                                            Text(
                                                text = row.lastTime,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = UrtinSoftBlueText,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = row.lastMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = UrtinSoftBlueText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (row.unreadCount > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(UrtinSkyBlue),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = if (row.unreadCount > 99) "99" else row.unreadCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = UrtinWhite,
                                                    fontWeight = FontWeight.Bold,
                                                )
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

        // Clearly visible "Ajouter contact" button at the bottom of Discussion privé
        Surface(
            color = UrtinWhite,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = onAddContactClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UrtinSkyBlue,
                    contentColor = UrtinWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp)
                    .testTag("add_contact_bottom_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    tint = UrtinWhite,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.add_contact_button),
                    style = MaterialTheme.typography.titleMedium,
                    color = UrtinWhite,
                )
            }
        }
    }
}
