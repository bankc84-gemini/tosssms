package com.tosssms.app.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tosssms.app.TossSmsApplication
import com.tosssms.app.data.model.ForwardStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsSentReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SMS_SENT) return

        val logId = intent.getLongExtra(EXTRA_LOG_ID, -1L)
        if (logId <= 0L) return

        val code = resultCode
        val succeeded = code == Activity.RESULT_OK
        val errorMessage = if (succeeded) null else SmsErrorMapper.toKoreanMessage(code)
        val errorCode = if (succeeded) null else code

        val app = context.applicationContext as? TossSmsApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val updated = app.container.repository.recordPartResult(
                    logId = logId,
                    succeeded = succeeded,
                    errorCode = errorCode,
                    errorMessage = errorMessage
                )
                if (updated != null) {
                    if (updated.status == ForwardStatus.FAILED && app.container.repository.isNotifyOnFailure()) {
                        app.container.notificationHelper.showFailureNotification(updated)
                    } else if (updated.status == ForwardStatus.SUCCESS && app.container.repository.isNotifyOnSuccess()) {
                        app.container.notificationHelper.showSuccessNotification(updated)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SMS_SENT = "com.tosssms.app.ACTION_SMS_SENT"
        const val EXTRA_LOG_ID = "extra_log_id"
        const val EXTRA_PART_INDEX = "extra_part_index"
        const val EXTRA_TOTAL_PARTS = "extra_total_parts"
    }
}
