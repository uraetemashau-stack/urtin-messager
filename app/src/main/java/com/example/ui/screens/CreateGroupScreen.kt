package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UrtinUser
import com.example.ui.components.UrtinAvatar
import com.example.ui.components.UrtinOutlinedField
import com.example.ui.theme.UrtinBorderBlue
import com.example.ui.theme.UrtinErrorRed
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite
import com.example.util.ImageUtils

@Composable
fun CreateGroupScreen(
    myUrtinNumber: String,
    allUsers: List<UrtinUser>,
    onBack: () -> Unit,
    onCreateGroup: (
        name: String,
        photoBase64: String,
        privateCode: String,
        selectedMembers: List<String>,
        onDone: (String?) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    var groupName by remember { mutableStateOf("") }
    var privateCode by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    val selectedMembers = remember { mutableStateListOf<String>() }
    val selectableUsers = remember(allUsers, myUrtinNumber) {
        allUsers.filter { it.effectiveNumber != myUrtinNumber }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            ImageUtils.uriToCompactBase64(context, uri, maxPx = 220, quality = 70)?.let {
                photoBase64 = it
            }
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("create_group_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.chat_back_cd),
                    tint = UrtinSkyBlue,
                )
            }
            Text(
                text = stringResource(R.string.create_group_title),
                style = MaterialTheme.typography.titleLarge,
                color = UrtinLightBlueText,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("create_group_photo_picker"),
                contentAlignment = Alignment.Center,
            ) {
                UrtinAvatar(
                    photoBase64 = photoBase64,
                    fallbackText = groupName.ifBlank { "G" },
                    size = 92.dp,
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(UrtinSkyBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.create_group_photo_hint),
                        tint = UrtinWhite,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.create_group_photo_hint),
                style = MaterialTheme.typography.bodySmall,
                color = UrtinSkyBlue,
            )

            Spacer(modifier = Modifier.height(18.dp))

            UrtinOutlinedField(
                value = groupName,
                onValueChange = {
                    groupName = it
                    errorMessage = null
                },
                label = stringResource(R.string.create_group_name),
                leadingIcon = Icons.Rounded.Groups,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.testTag("create_group_name_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            UrtinOutlinedField(
                value = privateCode,
                onValueChange = {
                    privateCode = it
                    errorMessage = null
                },
                label = stringResource(R.string.create_group_code),
                placeholder = stringResource(R.string.create_group_code_hint),
                leadingIcon = Icons.Rounded.Lock,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                modifier = Modifier.testTag("create_group_code_input"),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.create_group_contacts_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = UrtinLightBlueText,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${selectedMembers.size} sélectionné(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = UrtinSkyBlue,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (selectableUsers.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = UrtinWhite,
                    border = BorderStroke(1.dp, UrtinSoftBlueContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.create_group_no_contacts),
                        style = MaterialTheme.typography.bodySmall,
                        color = UrtinSoftBlueText,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectableUsers.forEach { user ->
                        val number = user.effectiveNumber
                        val checked = selectedMembers.contains(number)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = UrtinWhite,
                            border = BorderStroke(
                                1.dp,
                                if (checked) UrtinSkyBlue else UrtinSoftBlueContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (checked) selectedMembers.remove(number)
                                    else selectedMembers.add(number)
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UrtinAvatar(
                                    photoBase64 = user.photoBase64,
                                    fallbackText = user.fullName,
                                    size = 42.dp,
                                    showOnlineDot = true,
                                    online = user.online,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = UrtinLightBlueText,
                                    )
                                    Text(
                                        text = number,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = UrtinSoftBlueText,
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedMembers.contains(number)) selectedMembers.add(number)
                                        } else {
                                            selectedMembers.remove(number)
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = UrtinSkyBlue,
                                        uncheckedColor = UrtinBorderBlue,
                                        checkmarkColor = UrtinWhite,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = UrtinErrorRed,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        Surface(color = UrtinWhite, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (groupName.isBlank()) {
                        errorMessage = "Veuillez entrer le nom du groupe."
                        return@Button
                    }
                    if (privateCode.trim().length < 2) {
                        errorMessage = "Veuillez choisir un code privé (au moins 2 caractères)."
                        return@Button
                    }
                    isCreating = true
                    onCreateGroup(
                        groupName.trim(),
                        photoBase64,
                        privateCode.trim(),
                        selectedMembers.toList(),
                    ) { err ->
                        isCreating = false
                        if (err != null) errorMessage = err
                    }
                },
                enabled = !isCreating,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UrtinSkyBlue,
                    contentColor = UrtinWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(54.dp)
                    .testTag("create_group_submit_button"),
            ) {
                if (isCreating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = UrtinWhite,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.create_group_submit),
                        style = MaterialTheme.typography.titleMedium,
                        color = UrtinWhite,
                    )
                }
            }
        }
    }
}
