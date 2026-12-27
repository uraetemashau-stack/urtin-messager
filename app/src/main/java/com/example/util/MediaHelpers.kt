package com.example.util

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.UrtinApplication
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ImageUtils {
    /**
     * Compresses a user-selected Photo Picker URI into a small JPEG Base64 string
     * so profile/group photos sync directly in Firestore between phones.
     */
    fun uriToCompactBase64(context: Context, uri: Uri, maxPx: Int = 256, quality: Int = 72): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            val ratio = minOf(maxPx.toFloat() / original.width, maxPx.toFloat() / original.height, 1f)
            val width = (original.width * ratio).toInt().coerceAtLeast(1)
            val height = (original.height * ratio).toInt().coerceAtLeast(1)
            val scaled = if (width != original.width || height != original.height) {
                Bitmap.createScaledBitmap(original, width, height, true)
            } else original

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            if (scaled !== original) scaled.recycle()
            original.recycle()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e("ImageUtils", "Failed to compress image", e)
            null
        }
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): Boolean {
        return try {
            val file = File(context.cacheDir, "urtin_voice_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(24_000)
                setAudioSamplingRate(16_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            startTimeMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to start recording", e)
            cancel()
            false
        }
    }

    fun stopAndEncode(): Pair<String, Long>? {
        val rec = recorder ?: return null
        val file = outputFile ?: return null
        return try {
            val durationSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
            rec.stop()
            rec.release()
            recorder = null
            val bytes = file.readBytes()
            file.delete()
            outputFile = null
            if (bytes.isEmpty() || bytes.size > 480_000) {
                Log.w("VoiceRecorder", "Voice file size out of range: ${bytes.size}")
                null
            } else {
                Base64.encodeToString(bytes, Base64.NO_WRAP) to durationSec
            }
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to stop/encode recording", e)
            cancel()
            null
        }
    }

    fun cancel() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}

object VoiceNotePlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var currentPlayingId: String? = null

    fun play(
        context: Context,
        messageId: String,
        base64: String,
        onComplete: () -> Unit,
    ): Boolean {
        stop()
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val temp = File(context.cacheDir, "play_${messageId.hashCode()}.m4a")
            FileOutputStream(temp).use { it.write(bytes) }
            val player = MediaPlayer().apply {
                setDataSource(temp.absolutePath)
                prepare()
                setOnCompletionListener {
                    stop()
                    temp.delete()
                    onComplete()
                }
                start()
            }
            mediaPlayer = player
            currentPlayingId = messageId
            true
        } catch (e: Exception) {
            Log.e("VoicePlayer", "Error playing voice note", e)
            stop()
            false
        }
    }

    fun isPlaying(messageId: String): Boolean =
        currentPlayingId == messageId && mediaPlayer?.isPlaying == true

    fun stop() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        currentPlayingId = null
    }
}

object UrtinNotificationHelper {
    fun showMessageNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, UrtinApplication.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.w("UrtinNotif", "Notification permission missing: ${e.message}")
        }
    }
}
