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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UrtinGroup
import com.example.ui.components.EmptyStateView
import com.example.ui.components.UrtinAvatar
import com.example.ui.components.UrtinOutlinedField
import com.example.ui.theme.UrtinErrorRed
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinVerifiedGreen
import com.example.ui.theme.UrtinWhite

@Composable
fun GroupsScreen(
    myUrtinNumber: String,
    groups: List<UrtinGroup>,
    onCreateGroupClick: () -> Unit,
    onEnterGroup: (groupId: String) -> Unit,
    onVerifyCodeAndJoin: (groupId: String, code: String, onResult: (Boolean, String?) -> Unit) -> Unit,
) {
    var pendingGroup by remember { mutableStateOf<UrtinGroup?>(null) }
    var enteredCode by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (groups.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Groups,
                    title = stringResource(R.string.groups_empty_title),
                    subtitle = stringResource(R.string.groups_empty_subtitle),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(groups, key = { it.groupId }) { group ->
                        val isMember = group.memberIds.contains(myUrtinNumber) || group.adminId == myUrtinNumber
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = UrtinWhite,
                            border = BorderStroke(1.dp, UrtinSoftBlueContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    // Always require private code before entering if not already a member
                                    if (isMember) {
                                        onEnterGroup(group.groupId)
                                    } else {
                                        pendingGroup = group
                                        enteredCode = ""
                                        codeError = null
                                    }
                                }
                                .testTag("group_item_${group.groupId}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UrtinAvatar(
                                    photoBase64 = group.photoBase64,
                                    fallbackText = group.name,
                                    size = 54.dp,
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = UrtinLightBlueText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val subtitle = if (group.lastSenderName.isNotBlank()) {
                                        "${group.lastSenderName} : ${group.lastMessage}"
                                    } else {
                                        group.lastMessage.ifBlank { "${group.memberIds.size} membre(s)" }
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = UrtinSoftBlueText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            color = UrtinSoftBlueContainer,
                                            shape = RoundedCornerShape(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (isMember) Icons.Rounded.Verified else Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = if (isMember) UrtinVerifiedGreen else UrtinSkyBlue,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = stringResource(
                                                        if (isMember) R.string.group_member_badge else R.string.group_locked_badge
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = UrtinLightBlueText,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${group.memberIds.size} membre(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = UrtinSoftBlueText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = UrtinWhite,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = onCreateGroupClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UrtinSkyBlue,
                    contentColor = UrtinWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp)
                    .testTag("create_group_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GroupAdd,
                    contentDescription = null,
                    tint = UrtinWhite,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.groups_create_button),
                    style = MaterialTheme.typography.titleMedium,
                    color = UrtinWhite,
                )
            }
        }
    }

    pendingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { if (!isVerifying) pendingGroup = null },
            containerColor = UrtinWhite,
            title = {
                Text(
                    text = stringResource(R.string.group_code_dialog_title),
                    color = UrtinLightBlueText,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.group_code_dialog_message, group.name),
                        color = UrtinSoftBlueText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    UrtinOutlinedField(
                        value = enteredCode,
                        onValueChange = {
                            enteredCode = it
                            codeError = null
                        },
                        label = stringResource(R.string.group_code_dialog_hint),
                        leadingIcon = Icons.Rounded.Lock,
                        isError = codeError != null,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                        modifier = Modifier.testTag("group_code_input"),
                    )
                    if (codeError != null) {
                        Text(
                            text = codeError.orEmpty(),
                            color = UrtinErrorRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (enteredCode.isBlank()) {
                            codeError = "Veuillez entrer le code privé."
                            return@Button
                        }
                        isVerifying = true
                        onVerifyCodeAndJoin(group.groupId, enteredCode) { granted, err ->
                            isVerifying = false
                            if (granted) {
                                pendingGroup = null
                                onEnterGroup(group.groupId)
                            } else {
                                codeError = err ?: "Code privé incorrect. Accès refusé."
                            }
                        }
                    },
                    enabled = !isVerifying,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UrtinSkyBlue,
                        contentColor = UrtinWhite,
                    ),
                    modifier = Modifier.testTag("group_code_enter_button"),
                ) {
                    Text(stringResource(R.string.group_code_dialog_enter), color = UrtinWhite)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!isVerifying) pendingGroup = null },
                ) {
                    Text(stringResource(R.string.action_cancel), color = UrtinSkyBlue)
                }
            },
        )
    }
}
