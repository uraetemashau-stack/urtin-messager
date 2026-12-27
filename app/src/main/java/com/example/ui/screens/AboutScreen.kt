package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.LocalUserSession
import com.example.ui.components.CreatorsFooter
import com.example.ui.components.UrtinAvatar
import com.example.ui.theme.UrtinBorderBlue
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinOnlineGreen
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinWhite
import com.onesignal.OneSignal
import kotlinx.coroutines.launch

@Composable
fun AboutScreen(session: LocalUserSession) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        if (granted) {
            Toast.makeText(context, "Notifications URTIN activées !", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UrtinWhite)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // My Profile Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = UrtinWhite,
            border = BorderStroke(1.dp, UrtinBorderBlue),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.about_profile_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = UrtinSkyBlue,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                UrtinAvatar(
                    photoBase64 = session.photoBase64,
                    fallbackText = session.fullName,
                    size = 76.dp,
                    showOnlineDot = true,
                    online = true,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = session.fullName,
                    style = MaterialTheme.typography.titleLarge,
                    color = UrtinLightBlueText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Numéro URTIN : ${session.urtinNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UrtinSoftBlueText,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("URTIN", session.urtinNumber))
                        Toast.makeText(
                            context,
                            context.getString(R.string.about_number_copied),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, UrtinSkyBlue),
                    modifier = Modifier.testTag("copy_urtin_number_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = UrtinSkyBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.about_copy_number),
                        color = UrtinSkyBlue,
                    )
                }
            }
        }

        // Connected Services Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = UrtinWhite,
            border = BorderStroke(1.dp, UrtinSoftBlueContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.about_services_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = UrtinLightBlueText,
                )
                ServiceStatusRow(
                    title = "Firebase Firestore temps réel",
                    subtitle = "Projet : ${stringResource(R.string.urtin_firebase_project_id)}",
                )
                ServiceStatusRow(
                    title = "Notifications OneSignal",
                    subtitle = "ID : ${stringResource(R.string.urtin_onesignal_app_id).take(13)}…",
                )

                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        scope.launch {
                            try {
                                OneSignal.Notifications.requestPermission(true)
                            } catch (_: Exception) {
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UrtinSkyBlue,
                        contentColor = UrtinWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("enable_notifications_button"),
                ) {
                    Icon(
                        imageVector = if (notifGranted) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = UrtinWhite,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (notifGranted) R.string.about_notifications_enabled
                            else R.string.about_enable_notifications
                        ),
                        color = UrtinWhite,
                    )
                }
            }
        }

        // Creators Footer
        CreatorsFooter()
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ServiceStatusRow(title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = UrtinOnlineGreen,
            modifier = Modifier.size(22.dp),
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = UrtinLightBlueText,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = UrtinSoftBlueText,
            )
        }
    }
}
