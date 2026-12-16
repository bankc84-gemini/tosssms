package com.tosssms.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SubscriptionManager
import com.tosssms.app.TossSmsApplication
import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.domain.MessageSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // 멀티파트 SMS는 발신자별로 본문을 합쳐 하나의 메시지로 처리한다.
        val groupedBodies = linkedMapOf<String, StringBuilder>()
        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress.orEmpty()
            val bodyPart = sms.displayMessageBody ?: sms.messageBody.orEmpty()
            groupedBodies.getOrPut(sender) { StringBuilder() }.append(bodyPart)
        }

        val subscriptionId = extractSubscriptionId(context, intent)
        val app = context.applicationContext as? TossSmsApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                for ((sender, bodyBuilder) in groupedBodies) {
                    app.container.incomingProcessor.processIncomingMessage(
                        source = MessageSource.SMS_BROADCAST,
                        sender = sender,
                        body = bodyBuilder.toString(),
                        subscriptionId = subscriptionId
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun extractSubscriptionId(context: Context, intent: Intent): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val subFromExtra = intent.getIntExtra(
                SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX,
                SubscriptionManager.INVALID_SUBSCRIPTION_ID
            )
            if (isValidSubId(subFromExtra)) {
                return subFromExtra
            }
        }
        val legacySub = intent.getIntExtra("subscription", SubscriptionManager.INVALID_SUBSCRIPTION_ID)
        if (isValidSubId(legacySub)) {
            return legacySub
        }
        val subIdExtra = intent.getIntExtra("sub_id", SubscriptionManager.INVALID_SUBSCRIPTION_ID)
        if (isValidSubId(subIdExtra)) {
            return subIdExtra
        }
        val slotIndex = intent.getIntExtra("slot", -1)
            .takeIf { it >= 0 }
            ?: intent.getIntExtra("android.telephony.extra.SLOT_INDEX", -1)
        if (slotIndex >= 0) {
            val resolved = resolveSubIdFromSlot(context, slotIndex)
            if (isValidSubId(resolved)) return resolved
        }
        return ForwardRuleEntity.SUBSCRIPTION_AUTO
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun resolveSubIdFromSlot(context: Context, slotIndex: Int): Int {
        return runCatching {
            val manager = context.getSystemService(SubscriptionManager::class.java)
            manager?.getActiveSubscriptionInfoForSimSlotIndex(slotIndex)?.subscriptionId
                ?: SubscriptionManager.INVALID_SUBSCRIPTION_ID
        }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
    }

    private fun isValidSubId(subId: Int): Boolean {
        return subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID &&
            subId != Int.MAX_VALUE &&
            subId > 0
    }
}
