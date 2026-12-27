package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.onesignal.OneSignal
import com.onesignal.debug.LogLevel

class UrtinApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initUrtinFirebase()
        initOneSignal()
        createNotificationChannel()
    }

    private fun initUrtinFirebase() {
        try {
            val existing = FirebaseApp.getApps(this).firstOrNull { it.name == URTIN_FIREBASE_APP_NAME }
            if (existing == null) {
                val options = FirebaseOptions.Builder()
                    .setApiKey(getString(R.string.urtin_firebase_api_key))
                    .setApplicationId(getString(R.string.urtin_firebase_app_id))
                    .setProjectId(getString(R.string.urtin_firebase_project_id))
                    .setStorageBucket(getString(R.string.urtin_firebase_storage_bucket))
                    .setGcmSenderId(getString(R.string.urtin_firebase_messaging_sender_id))
                    .build()
                FirebaseApp.initializeApp(this, options, URTIN_FIREBASE_APP_NAME)
                Log.i(TAG, "Firebase initialized for project ${options.projectId}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Firebase URTIN", e)
        }
    }

    private fun initOneSignal() {
        try {
            OneSignal.Debug.logLevel = LogLevel.WARN
            val appId = getString(R.string.urtin_onesignal_app_id)
            if (appId.isNotBlank()) {
                OneSignal.initWithContext(this, appId)
                Log.i(TAG, "OneSignal initialized with App ID $appId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing OneSignal", e)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Messages URTIN",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications en temps réel pour les nouveaux messages privés et de groupe"
                enableVibration(true)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "UrtinApp"
        const val URTIN_FIREBASE_APP_NAME = "urtin_app"
        const val NOTIFICATION_CHANNEL_ID = "urtin_messages_channel"
    }
}
