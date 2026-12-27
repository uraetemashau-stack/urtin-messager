package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UrtinUser
import com.example.ui.components.UrtinAvatar
import com.example.ui.components.UrtinOutlinedField
import com.example.ui.theme.UrtinBorderBlue
import com.example.ui.theme.UrtinErrorRed
import com.example.ui.theme.UrtinIceSurface
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinVerifiedGreen
import com.example.ui.theme.UrtinWhite
import com.example.viewmodel.AddContactCheckState

@Composable
fun AddContactScreen(
    checkState: AddContactCheckState,
    onNumberTyping: (String) -> Unit,
    onResetCheck: () -> Unit,
    onBack: () -> Unit,
    onConfirmAdd: (targetUser: UrtinUser, customName: String) -> Unit,
) {
    var contactName by remember { mutableStateOf("") }
    var urtinNumber by remember { mutableStateOf("") }
    var submitError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onResetCheck() }
    }

    val isValid = checkState.status == AddContactCheckState.CheckStatus.VALID && checkState.foundUser != null
    val isInvalid = checkState.status == AddContactCheckState.CheckStatus.INVALID

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Header
        Surface(
            color = UrtinWhite,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("add_contact_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.chat_back_cd),
                        tint = UrtinSkyBlue,
                    )
                }
                Text(
                    text = stringResource(R.string.add_contact_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = UrtinLightBlueText,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            UrtinOutlinedField(
                value = contactName,
                onValueChange = { contactName = it },
                label = stringResource(R.string.add_contact_name),
                leadingIcon = Icons.Rounded.Person,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.testTag("add_contact_name_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            UrtinOutlinedField(
                value = urtinNumber,
                onValueChange = {
                    urtinNumber = it
                    submitError = null
                    onNumberTyping(it)
                },
                label = stringResource(R.string.add_contact_urtin_number),
                leadingIcon = Icons.Rounded.Tag,
                isError = isInvalid,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                trailingContent = {
                    when (checkState.status) {
                        AddContactCheckState.CheckStatus.CHECKING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = UrtinSkyBlue,
                                strokeWidth = 2.dp,
                            )
                        }
                        AddContactCheckState.CheckStatus.VALID -> {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = stringResource(R.string.add_contact_valid),
                                tint = UrtinVerifiedGreen,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        AddContactCheckState.CheckStatus.INVALID -> {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = stringResource(R.string.add_contact_invalid),
                                tint = UrtinErrorRed,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        else -> Unit
                    }
                },
                modifier = Modifier.testTag("add_contact_number_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Real-time Firestore verification message
            when (checkState.status) {
                AddContactCheckState.CheckStatus.IDLE -> {
                    Text(
                        text = stringResource(R.string.add_contact_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = UrtinSoftBlueText,
                    )
                }
                AddContactCheckState.CheckStatus.CHECKING -> {
                    Text(
                        text = stringResource(R.string.add_contact_checking),
                        style = MaterialTheme.typography.bodySmall,
                        color = UrtinSkyBlue,
                    )
                }
                AddContactCheckState.CheckStatus.VALID -> {
                    val user = checkState.foundUser
                    Surface(
                        color = UrtinIceSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, UrtinVerifiedGreen),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "✅ ${stringResource(R.string.add_contact_valid)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = UrtinLightBlueText,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (user != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UrtinAvatar(
                                        photoBase64 = user.photoBase64,
                                        fallbackText = user.fullName,
                                        size = 44.dp,
                                        showOnlineDot = true,
                                        online = user.online,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = user.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = UrtinLightBlueText,
                                        )
                                        Text(
                                            text = "URTIN : ${user.effectiveNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = UrtinSoftBlueText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                AddContactCheckState.CheckStatus.INVALID -> {
                    Surface(
                        color = UrtinWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, UrtinErrorRed),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.add_contact_invalid),
                            style = MaterialTheme.typography.bodyMedium,
                            color = UrtinErrorRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
                AddContactCheckState.CheckStatus.SELF -> {
                    Text(
                        text = stringResource(R.string.add_contact_self),
                        style = MaterialTheme.typography.bodyMedium,
                        color = UrtinSoftBlueText,
                    )
                }
                AddContactCheckState.CheckStatus.ERROR -> {
                    Text(
                        text = "Erreur lors de la vérification Firestore. Vérifiez votre connexion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = UrtinErrorRed,
                    )
                }
            }

            if (!submitError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = submitError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = UrtinErrorRed,
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Button(
                onClick = {
                    val found = checkState.foundUser
                    if (isValid && found != null) {
                        onConfirmAdd(found, contactName)
                    } else {
                        submitError = "Ce numéro n'est pas URTIN"
                    }
                },
                enabled = isValid,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UrtinSkyBlue,
                    contentColor = UrtinWhite,
                    disabledContainerColor = UrtinSoftBlueContainer,
                    disabledContentColor = UrtinBorderBlue,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("add_contact_submit_button"),
            ) {
                Text(
                    text = stringResource(R.string.add_contact_submit),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isValid) UrtinWhite else UrtinSoftBlueText,
                )
            }
        }
    }
}
