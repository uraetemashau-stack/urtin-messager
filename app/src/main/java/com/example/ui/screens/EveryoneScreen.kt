package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UrtinUser
import com.example.ui.components.EmptyStateView
import com.example.ui.components.UrtinAvatar
import com.example.ui.theme.UrtinBorderBlue
import com.example.ui.theme.UrtinErrorRed
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinOnlineGreen
import com.example.ui.theme.UrtinPaleBlue
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite

@Composable
fun EveryoneScreen(
    myUrtinNumber: String,
    users: List<UrtinUser>,
    errorMessage: String?,
    onUserClick: (UrtinUser) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.fullName.lowercase().contains(q) ||
                it.nom.lowercase().contains(q) ||
                it.prenom.lowercase().contains(q) ||
                it.effectiveNumber.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite),
    ) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.everyone_search_hint),
                    color = UrtinPaleBlue,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = UrtinSkyBlue,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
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
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("everyone_search_input"),
        )

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = UrtinWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, UrtinErrorRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = errorMessage,
                    color = UrtinErrorRed,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (filteredUsers.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Public,
                title = stringResource(R.string.everyone_empty_title),
                subtitle = stringResource(R.string.everyone_empty_subtitle),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredUsers, key = { it.effectiveNumber }) { user ->
                    val isMe = user.effectiveNumber == myUrtinNumber
                    EveryoneUserCard(
                        user = user,
                        isMe = isMe,
                        onClick = { if (!isMe) onUserClick(user) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EveryoneUserCard(
    user: UrtinUser,
    isMe: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = UrtinWhite,
        border = BorderStroke(1.dp, UrtinSoftBlueContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isMe, onClick = onClick)
            .testTag("everyone_user_${user.effectiveNumber}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UrtinAvatar(
                photoBase64 = user.photoBase64,
                fallbackText = user.fullName,
                size = 54.dp,
                showOnlineDot = true,
                online = user.online,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = UrtinLightBlueText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isMe) {
                        Surface(
                            color = UrtinSoftBlueContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.badge_you),
                                style = MaterialTheme.typography.labelSmall,
                                color = UrtinSkyBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "URTIN : ${user.effectiveNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = UrtinSoftBlueText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (user.online) UrtinOnlineGreen else UrtinPaleBlue,
                        modifier = Modifier.size(8.dp),
                    ) {}
                    Text(
                        text = stringResource(
                            if (user.online) R.string.status_online else R.string.status_offline
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (user.online) UrtinOnlineGreen else UrtinPaleBlue,
                    )
                }
            }

            if (!isMe) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = "Discuter avec ${user.fullName}",
                    tint = UrtinSkyBlue,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
