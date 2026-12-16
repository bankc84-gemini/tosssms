package com.tosssms.app.domain

import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.data.repository.SmsForwardRepository
import com.tosssms.app.sms.SmsForwarder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class MessageSource(val label: String) {
    SMS_BROADCAST("SMS 브로드캐스트"),
    SMS_OBSERVER("SMS 보관함 감지"),
    LMS_MMS_OBSERVER("LMS/MMS 감지"),
    RCS_NOTIFICATION("알림(RCS/채팅+)")
}

data class DiagnosticEvent(
    val timestamp: Long,
    val source: MessageSource,
    val sender: String,
    val bodyPreview: String,
    val outcome: String,
    val matched: Boolean
)

/**
 * SMS 브로드캐스트, SMS/LMS ContentObserver, 알림(RCS)에서 들어오는 메시지를
 * 중복 없이 평가하고 전달 및 진단 이력을 기록하는 중앙 처리기.
 */
class IncomingMessageProcessor(
    private val repository: SmsForwardRepository,
    private val smsForwarder: SmsForwarder
) {
    private val recentLock = Any()
    private val recentMessages = LinkedHashMap<String, Long>()

    private val _diagnostics = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticEvent>> = _diagnostics.asStateFlow()

    suspend fun processIncomingMessage(
        source: MessageSource,
        sender: String,
        body: String,
        subscriptionId: Int = ForwardRuleEntity.SUBSCRIPTION_AUTO
    ) {
        val cleanSender = sender.trim()
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return

        if (isDuplicate(cleanSender, cleanBody)) {
            return
        }

        if (!repository.isMasterEnabled()) {
            recordDiagnostic(
                source = source,
                sender = cleanSender,
                body = cleanBody,
                outcome = "전달 건너뜀 (전체 자동 전달 스위치가 꺼져 있음)",
                matched = false
            )
            return
        }

        val activeRules = repository.getEnabledRules()
        if (activeRules.isEmpty()) {
            recordDiagnostic(
                source = source,
                sender = cleanSender,
                body = cleanBody,
                outcome = "전달 건너뜀 (활성화된 필터 규칙 없음)",
                matched = false
            )
            return
        }

        val details = activeRules.map { rule ->
            FilterEngine.evaluateSingleRule(rule, cleanSender, cleanBody, subscriptionId)
        }
        val matchedDetails = details.filter { it.matched && it.formattedMessage != null }

        if (matchedDetails.isEmpty()) {
            val firstReason = details.firstOrNull()?.reason ?: "조건 불일치"
            recordDiagnostic(
                source = source,
                sender = cleanSender,
                body = cleanBody,
                outcome = "조건 불일치 ($firstReason)",
                matched = false
            )
            return
        }

        var dispatchCount = 0
        for (detail in matchedDetails) {
            val formatted = detail.formattedMessage ?: continue
            for (target in detail.targetNumbers) {
                smsForwarder.forwardNewSms(
                    rule = detail.rule,
                    senderNumber = cleanSender,
                    targetNumber = target,
                    originalMessage = cleanBody,
                    formattedMessage = formatted,
                    incomingSubscriptionId = subscriptionId
                )
                dispatchCount++
            }
        }

        recordDiagnostic(
            source = source,
            sender = cleanSender,
            body = cleanBody,
            outcome = "전달 요청 ${dispatchCount}건 실행됨",
            matched = true
        )
    }

    fun clearDiagnostics() {
        _diagnostics.value = emptyList()
    }

    private fun isDuplicate(sender: String, body: String): Boolean {
        val now = System.currentTimeMillis()
        val normalizedSender = FilterEngine.normalizePhoneNumber(sender)
        val key = "$normalizedSender|${body.hashCode()}|${body.length}"

        synchronized(recentLock) {
            val iterator = recentMessages.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (now - entry.value > DEDUP_WINDOW_MS) {
                    iterator.remove()
                }
            }
            val previous = recentMessages[key]
            if (previous != null && now - previous <= DEDUP_WINDOW_MS) {
                return true
            }
            recentMessages[key] = now
            return false
        }
    }

    private fun recordDiagnostic(
        source: MessageSource,
        sender: String,
        body: String,
        outcome: String,
        matched: Boolean
    ) {
        val event = DiagnosticEvent(
            timestamp = System.currentTimeMillis(),
            source = source,
            sender = sender.ifBlank { "(발신자 미상)" },
            bodyPreview = body.replace('\n', ' ').take(50),
            outcome = outcome,
            matched = matched
        )
        _diagnostics.value = (listOf(event) + _diagnostics.value).take(MAX_DIAGNOSTICS)
    }

    companion object {
        private const val DEDUP_WINDOW_MS = 25_000L
        private const val MAX_DIAGNOSTICS = 15
    }
}
