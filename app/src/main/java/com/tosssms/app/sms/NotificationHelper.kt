package com.tosssms.app.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tosssms.app.MainActivity
import com.tosssms.app.R
import com.tosssms.app.data.local.ForwardLogEntity

class NotificationHelper(private val context: Context) {

    fun ensureChannel() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        if (manager.getNotificationChannel(CHANNEL_FAILURES) == null) {
            val failChannel = NotificationChannel(
                CHANNEL_FAILURES,
                context.getString(R.string.notification_channel_failures_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_failures_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(failChannel)
        }

        if (manager.getNotificationChannel(CHANNEL_SUCCESS) == null) {
            val successChannel = NotificationChannel(
                CHANNEL_SUCCESS,
                context.getString(R.string.notification_channel_success_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_success_desc)
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(successChannel)
        }
    }

    fun showSuccessNotification(log: ForwardLogEntity) {
        if (!hasNotificationPermission()) return
        ensureChannel()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_HISTORY)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_SUCCESS_BASE_ID + (log.id % 10000).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val preview = log.originalMessage.replace('\n', ' ').take(45)
        val notification = NotificationCompat.Builder(context, CHANNEL_SUCCESS)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("문자 전달 완료 (${log.senderNumber} → ${log.targetNumber})")
            .setContentText("[${log.ruleName}] $preview")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("규칙: ${log.ruleName}\n발신: ${log.senderNumber} → 대상: ${log.targetNumber}\n내용: ${log.originalMessage}")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(
            NOTIFICATION_SUCCESS_BASE_ID + (log.id % 10000).toInt(),
            notification
        )
    }

    fun showFailureNotification(log: ForwardLogEntity) {
        if (!hasNotificationPermission()) return
        ensureChannel()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_FAILURES)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            log.id.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reason = log.errorMessage ?: "전송에 실패했습니다."
        val summaryText = "대상: ${log.targetNumber} · 사유: $reason"

        val notification = NotificationCompat.Builder(context, CHANNEL_FAILURES)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("SMS 전달 실패 (${log.senderNumber})")
            .setContentText(summaryText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("규칙: ${log.ruleName}\n발신: ${log.senderNumber} → 대상: ${log.targetNumber}\n사유: $reason")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(
            NOTIFICATION_FAILURE_BASE_ID + (log.id % 10000).toInt(),
            notification
        )
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    companion object {
        const val CHANNEL_FAILURES = "sms_forward_failures"
        const val CHANNEL_SUCCESS = "sms_forward_success"
        private const val NOTIFICATION_FAILURE_BASE_ID = 41000
        private const val NOTIFICATION_SUCCESS_BASE_ID = 51000
    }
}
