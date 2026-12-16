package com.tosssms.app.sms

import android.app.Notification
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.tosssms.app.TossSmsApplication
import com.tosssms.app.domain.MessageSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * RCS(채팅+) 등 일반 SMS/LMS 브로드캐스트로 수신되지 않는 메시지 앱 알림을 보조 감지한다.
 */
class MessageNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notificationSbn = sbn ?: return
        val pkg = notificationSbn.packageName ?: return
        if (pkg == packageName) return
        if (!isSupportedMessagingPackage(pkg)) return

        val notification = notificationSbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val (sender, body) = extractSenderAndBody(notification)
        if (body.isBlank()) return

        val app = applicationContext as? TossSmsApplication ?: return
        scope.launch {
            app.container.incomingProcessor.processIncomingMessage(
                source = MessageSource.RCS_NOTIFICATION,
                sender = sender,
                body = body
            )
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun isSupportedMessagingPackage(pkg: String): Boolean {
        val defaultSmsPkg = runCatching { Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull()
        return pkg == defaultSmsPkg || pkg in KNOWN_MESSAGING_PACKAGES
    }

    private fun extractSenderAndBody(notification: Notification): Pair<String, String> {
        val messagingStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            val latest = messagingStyle.messages.last()
            val sender = latest.person?.name?.toString()
                ?: messagingStyle.conversationTitle?.toString()
                ?: notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val body = latest.text?.toString().orEmpty()
            if (body.isNotBlank()) {
                return sender to body
            }
        }

        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val body = (bigText ?: text).orEmpty()
        return title to body
    }

    companion object {
        private val KNOWN_MESSAGING_PACKAGES = setOf(
            "com.samsung.android.messaging",
            "com.google.android.apps.messaging",
            "com.skt.prod.dialer"
        )
    }
}
