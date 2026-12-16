package com.tosssms.app.sms

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.tosssms.app.data.local.ForwardLogEntity
import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.data.model.ForwardStatus
import com.tosssms.app.data.repository.SmsForwardRepository
import com.tosssms.app.domain.FilterEngine

class SmsForwarder(
    private val context: Context,
    private val repository: SmsForwardRepository,
    private val notificationHelper: NotificationHelper
) {

    suspend fun forwardNewSms(
        rule: ForwardRuleEntity,
        senderNumber: String,
        targetNumber: String,
        originalMessage: String,
        formattedMessage: String,
        incomingSubscriptionId: Int
    ): Long {
        val chosenSubscriptionId = if (rule.subscriptionId != ForwardRuleEntity.SUBSCRIPTION_AUTO) {
            rule.subscriptionId
        } else {
            incomingSubscriptionId
        }

        val now = System.currentTimeMillis()
        val initialLog = ForwardLogEntity(
            ruleId = rule.id,
            ruleName = rule.name,
            senderNumber = senderNumber,
            targetNumber = targetNumber,
            originalMessage = originalMessage,
            forwardedMessage = formattedMessage,
            status = ForwardStatus.PENDING,
            subscriptionId = chosenSubscriptionId,
            receivedAt = now,
            updatedAt = now
        )
        val logId = repository.insertLog(initialLog)
        dispatchSms(initialLog.copy(id = logId))
        return logId
    }

    suspend fun retryLog(logId: Long): Boolean {
        val existing = repository.getLogById(logId) ?: return false
        val now = System.currentTimeMillis()
        val resetLog = existing.copy(
            status = ForwardStatus.PENDING,
            errorCode = null,
            errorMessage = null,
            sentPartsSuccess = 0,
            sentPartsFailed = 0,
            retryCount = existing.retryCount + 1,
            updatedAt = now,
            acknowledgedFailure = false
        )
        repository.updateLog(resetLog)
        dispatchSms(resetLog)
        return true
    }

    suspend fun retryAllFailedLogs(): Int {
        val failedLogs = repository.getAllFailedLogs()
        failedLogs.forEach { log ->
            retryLog(log.id)
        }
        return failedLogs.size
    }

    private suspend fun dispatchSms(log: ForwardLogEntity) {
        val hasSendPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasSendPermission) {
            markImmediateFailure(
                log = log,
                errorCode = SmsErrorMapper.ERROR_PERMISSION_DENIED,
                errorMessage = SmsErrorMapper.toKoreanMessage(SmsErrorMapper.ERROR_PERMISSION_DENIED)
            )
            return
        }

        val dialableTarget = FilterEngine.formatDialableNumber(log.targetNumber)
        if (dialableTarget.isEmpty()) {
            markImmediateFailure(
                log = log,
                errorCode = SmsErrorMapper.ERROR_INVALID_NUMBER,
                errorMessage = SmsErrorMapper.toKoreanMessage(SmsErrorMapper.ERROR_INVALID_NUMBER)
            )
            return
        }

        try {
            val smsManager = resolveSmsManager(log.subscriptionId)
            val parts = smsManager.divideMessage(log.forwardedMessage)
            val totalParts = parts.size.coerceAtLeast(1)

            if (totalParts != log.totalParts) {
                repository.updateLog(log.copy(totalParts = totalParts))
            }

            val sentIntents = ArrayList<PendingIntent>(totalParts)
            for (partIndex in 0 until totalParts) {
                val intent = Intent(context, SmsSentReceiver::class.java).apply {
                    action = SmsSentReceiver.ACTION_SMS_SENT
                    data = Uri.parse("tosssms://sent/${log.id}/$partIndex/${log.retryCount}")
                    putExtra(SmsSentReceiver.EXTRA_LOG_ID, log.id)
                    putExtra(SmsSentReceiver.EXTRA_PART_INDEX, partIndex)
                    putExtra(SmsSentReceiver.EXTRA_TOTAL_PARTS, totalParts)
                }
                val requestCode = ((log.id * 31L + partIndex + log.retryCount * 997L) and 0x7FFFFFFFL).toInt()
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                sentIntents.add(pendingIntent)
            }

            // 한국 통신사는 3파트 초과 장문 SMS 분할 발송을 거부하는 경우가 있어 3파트 단위로 묶어 전송한다.
            val maxPartsPerBatch = 3
            if (totalParts == 1) {
                smsManager.sendTextMessage(
                    dialableTarget,
                    null,
                    parts.firstOrNull() ?: log.forwardedMessage,
                    sentIntents.first(),
                    null
                )
            } else if (totalParts <= maxPartsPerBatch) {
                smsManager.sendMultipartTextMessage(
                    dialableTarget,
                    null,
                    parts,
                    sentIntents,
                    null
                )
            } else {
                var offset = 0
                while (offset < totalParts) {
                    val end = minOf(offset + maxPartsPerBatch, totalParts)
                    val batchParts = ArrayList(parts.subList(offset, end))
                    val batchIntents = ArrayList(sentIntents.subList(offset, end))
                    if (batchParts.size == 1) {
                        smsManager.sendTextMessage(
                            dialableTarget,
                            null,
                            batchParts.first(),
                            batchIntents.first(),
                            null
                        )
                    } else {
                        smsManager.sendMultipartTextMessage(
                            dialableTarget,
                            null,
                            batchParts,
                            batchIntents,
                            null
                        )
                    }
                    offset = end
                }
            }
        } catch (t: Throwable) {
            val detail = t.message?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            markImmediateFailure(
                log = log,
                errorCode = SmsErrorMapper.ERROR_SEND_EXCEPTION,
                errorMessage = SmsErrorMapper.toKoreanMessage(SmsErrorMapper.ERROR_SEND_EXCEPTION) + detail
            )
        }
    }

    private suspend fun markImmediateFailure(
        log: ForwardLogEntity,
        errorCode: Int,
        errorMessage: String
    ) {
        val failed = log.copy(
            status = ForwardStatus.FAILED,
            errorCode = errorCode,
            errorMessage = errorMessage,
            sentPartsFailed = log.totalParts,
            updatedAt = System.currentTimeMillis(),
            acknowledgedFailure = false
        )
        repository.updateLog(failed)
        if (repository.isNotifyOnFailure()) {
            notificationHelper.showFailureNotification(failed)
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveSmsManager(subscriptionId: Int): SmsManager {
        val validSubId = subscriptionId != ForwardRuleEntity.SUBSCRIPTION_AUTO &&
            subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID &&
            subscriptionId != Int.MAX_VALUE &&
            subscriptionId > 0 &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || SubscriptionManager.isValidSubscriptionId(subscriptionId))

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val base = context.getSystemService(SmsManager::class.java)
            if (validSubId) base.createForSubscriptionId(subscriptionId) else base
        } else {
            if (validSubId) {
                SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
            } else {
                SmsManager.getDefault()
            }
        }
    }
}
