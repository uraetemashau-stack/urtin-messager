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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CreatorsFooter
import com.example.ui.components.UrtinAvatar
import com.example.ui.components.UrtinOutlinedField
import com.example.ui.theme.UrtinBorderBlue
import com.example.ui.theme.UrtinErrorRed
import com.example.ui.theme.UrtinIceSurface
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite
import com.example.util.ImageUtils

@Composable
fun RegistrationScreen(
    isRegistering: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onRegister: (nom: String, prenom: String, urtinNumber: String, photoBase64: String) -> Unit,
) {
    val context = LocalContext.current
    var nom by remember { mutableStateOf("") }
    var prenom by remember { mutableStateOf("") }
    var urtinNumber by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            ImageUtils.uriToCompactBase64(context, uri, maxPx = 220, quality = 70)?.let {
                photoBase64 = it
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                color = UrtinSoftBlueContainer,
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = UrtinSkyBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.register_title),
                style = MaterialTheme.typography.headlineSmall,
                color = UrtinLightBlueText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.register_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = UrtinSoftBlueText,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Profile Photo Picker
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("register_photo_picker"),
                contentAlignment = Alignment.Center,
            ) {
                UrtinAvatar(
                    photoBase64 = photoBase64,
                    fallbackText = listOf(prenom, nom).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "U" },
                    size = 104.dp,
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(UrtinSkyBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.register_photo_hint),
                        tint = UrtinWhite,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.register_photo_hint),
                style = MaterialTheme.typography.bodySmall,
                color = UrtinSkyBlue,
                modifier = Modifier.clickable {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            )

            Spacer(modifier = Modifier.height(22.dp))

            UrtinOutlinedField(
                value = nom,
                onValueChange = {
                    nom = it
                    if (errorMessage != null) onClearError()
                },
                label = stringResource(R.string.register_last_name),
                leadingIcon = Icons.Rounded.Person,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.testTag("register_nom_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            UrtinOutlinedField(
                value = prenom,
                onValueChange = {
                    prenom = it
                    if (errorMessage != null) onClearError()
                },
                label = stringResource(R.string.register_first_name),
                leadingIcon = Icons.Rounded.Badge,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.testTag("register_prenom_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            UrtinOutlinedField(
                value = urtinNumber,
                onValueChange = {
                    urtinNumber = it
                    if (errorMessage != null) onClearError()
                },
                label = stringResource(R.string.register_urtin_number),
                placeholder = stringResource(R.string.register_urtin_number_hint),
                leadingIcon = Icons.Rounded.Tag,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.testTag("register_urtin_number_input"),
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = UrtinWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, UrtinErrorRed),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        color = UrtinErrorRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = { onRegister(nom, prenom, urtinNumber, photoBase64) },
                enabled = !isRegistering,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UrtinSkyBlue,
                    contentColor = UrtinWhite,
                    disabledContainerColor = UrtinBorderBlue,
                    disabledContentColor = UrtinWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("register_submit_button"),
            ) {
                if (isRegistering) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = UrtinWhite,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(R.string.register_saving),
                            style = MaterialTheme.typography.titleMedium,
                            color = UrtinWhite,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.register_button),
                        style = MaterialTheme.typography.titleMedium,
                        color = UrtinWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = UrtinIceSurface,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.register_notice_once),
                    style = MaterialTheme.typography.bodySmall,
                    color = UrtinSoftBlueText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            CreatorsFooter()
            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}
