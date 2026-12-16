package com.tosssms.app.domain

import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.data.model.KeywordMatchMode
import com.tosssms.app.data.model.SenderMatchType

data class MatchedForwardTask(
    val rule: ForwardRuleEntity,
    val targetNumbers: List<String>,
    val formattedMessage: String
)

data class RuleEvaluationDetail(
    val rule: ForwardRuleEntity,
    val matched: Boolean,
    val reason: String,
    val targetNumbers: List<String> = emptyList(),
    val formattedMessage: String? = null
)

object FilterEngine {

    fun parseTargetNumbers(raw: String): List<String> {
        return raw.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { normalizePhoneNumber(it) }
    }

    fun parseKeywords(raw: String): List<String> {
        return raw.split(',', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    /**
     * SmsManager 발송용 전화번호 정제 (하이픈/공백/괄호 제거, 선행 +만 허용).
     */
    fun formatDialableNumber(number: String): String {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) return ""
        return buildString {
            trimmed.forEachIndexed { index, ch ->
                if (ch.isDigit() || (ch == '+' && index == 0)) {
                    append(ch)
                }
            }
        }
    }

    /**
     * 한국 국가번호(+82 / 82) 및 하이픈/공백을 정규화하여 번호 비교 정확도를 높인다.
     */
    fun normalizePhoneNumber(number: String): String {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) return ""

        val hasLetters = trimmed.any { it.isLetter() }
        if (hasLetters) {
            return trimmed.lowercase()
        }

        val cleaned = formatDialableNumber(trimmed)

        return when {
            cleaned.startsWith("+820") -> "0" + cleaned.removePrefix("+820")
            cleaned.startsWith("+82") -> "0" + cleaned.removePrefix("+82")
            cleaned.length >= 11 && cleaned.startsWith("821") -> "0" + cleaned.removePrefix("82")
            else -> cleaned
        }
    }

    fun evaluateRules(
        rules: List<ForwardRuleEntity>,
        sender: String,
        body: String,
        incomingSubscriptionId: Int = ForwardRuleEntity.SUBSCRIPTION_AUTO
    ): List<MatchedForwardTask> {
        return rules
            .filter { it.enabled }
            .mapNotNull { rule ->
                val detail = evaluateSingleRule(rule, sender, body, incomingSubscriptionId)
                if (detail.matched && detail.formattedMessage != null) {
                    MatchedForwardTask(
                        rule = rule,
                        targetNumbers = detail.targetNumbers,
                        formattedMessage = detail.formattedMessage
                    )
                } else {
                    null
                }
            }
    }

    fun evaluateSingleRule(
        rule: ForwardRuleEntity,
        sender: String,
        body: String,
        incomingSubscriptionId: Int = ForwardRuleEntity.SUBSCRIPTION_AUTO
    ): RuleEvaluationDetail {
        if (rule.incomingSubscriptionId != ForwardRuleEntity.SUBSCRIPTION_AUTO &&
            incomingSubscriptionId != rule.incomingSubscriptionId
        ) {
            return RuleEvaluationDetail(rule, false, "수신 SIM 조건과 일치하지 않습니다.")
        }

        val targets = parseTargetNumbers(rule.targetNumbers)
        if (targets.isEmpty()) {
            return RuleEvaluationDetail(rule, false, "전달 대상 번호가 비어 있습니다.")
        }

        if (rule.preventLoop && isLoopRisk(rule, sender, body, targets)) {
            return RuleEvaluationDetail(rule, false, "무한 루프 방지 조건에 의해 제외되었습니다.")
        }

        if (!matchesSender(rule.senderMatchType, rule.senderPattern, sender)) {
            return RuleEvaluationDetail(rule, false, "발신자 번호 조건과 일치하지 않습니다.")
        }

        val excludeTokens = parseKeywords(rule.excludeKeywords)
        val matchedExclude = excludeTokens.firstOrNull { token ->
            body.contains(token, ignoreCase = rule.ignoreCase)
        }
        if (matchedExclude != null) {
            return RuleEvaluationDetail(rule, false, "제외 키워드('$matchedExclude')가 포함되어 있습니다.")
        }

        val includeTokens = parseKeywords(rule.includeKeywords)
        if (includeTokens.isNotEmpty()) {
            val keywordMatched = when (rule.keywordMatchMode) {
                KeywordMatchMode.OR -> includeTokens.any { body.contains(it, ignoreCase = rule.ignoreCase) }
                KeywordMatchMode.AND -> includeTokens.all { body.contains(it, ignoreCase = rule.ignoreCase) }
            }
            if (!keywordMatched) {
                return RuleEvaluationDetail(rule, false, "포함 키워드 조건을 충족하지 못했습니다.")
            }
        }

        if (rule.regexPattern.isNotBlank()) {
            val regexResult = matchesRegex(rule.regexPattern, body, rule.ignoreCase)
            if (regexResult == null) {
                return RuleEvaluationDetail(rule, false, "정규표현식 문법이 올바르지 않습니다.")
            }
            if (!regexResult) {
                return RuleEvaluationDetail(rule, false, "정규표현식 패턴과 일치하지 않습니다.")
            }
        }

        val formatted = renderTemplate(rule.messageTemplate, sender, body, rule.name)
        return RuleEvaluationDetail(
            rule = rule,
            matched = true,
            reason = "조건 일치 (${targets.size}개 번호로 전달)",
            targetNumbers = targets,
            formattedMessage = formatted
        )
    }

    fun isValidRegex(pattern: String): Boolean {
        if (pattern.isBlank()) return true
        return runCatching { Regex(pattern) }.isSuccess
    }

    fun renderTemplate(
        template: String,
        sender: String,
        body: String,
        ruleName: String
    ): String {
        val activeTemplate = template.ifBlank { ForwardRuleEntity.DEFAULT_TEMPLATE }
        return activeTemplate
            .replace("{sender}", sender)
            .replace("{body}", body)
            .replace("{rule}", ruleName)
    }

    private fun matchesSender(
        matchType: SenderMatchType,
        rawPattern: String,
        rawSender: String
    ): Boolean {
        if (matchType == SenderMatchType.ALL) return true
        val patternTrimmed = rawPattern.trim()
        if (patternTrimmed.isEmpty()) return false

        val normalizedSender = normalizePhoneNumber(rawSender)
        val normalizedPattern = normalizePhoneNumber(patternTrimmed)
        if (normalizedSender.isEmpty() || normalizedPattern.isEmpty()) return false

        return when (matchType) {
            SenderMatchType.ALL -> true
            SenderMatchType.EXACT -> normalizedSender == normalizedPattern
            SenderMatchType.CONTAINS -> normalizedSender.contains(normalizedPattern)
            SenderMatchType.STARTS_WITH -> normalizedSender.startsWith(normalizedPattern)
        }
    }

    private fun matchesRegex(pattern: String, body: String, ignoreCase: Boolean): Boolean? {
        return runCatching {
            val options = buildSet {
                if (ignoreCase) add(RegexOption.IGNORE_CASE)
                add(RegexOption.DOT_MATCHES_ALL)
            }
            Regex(pattern, options).containsMatchIn(body)
        }.getOrNull()
    }

    private fun isLoopRisk(
        rule: ForwardRuleEntity,
        sender: String,
        body: String,
        targets: List<String>
    ): Boolean {
        val normalizedSender = normalizePhoneNumber(sender)
        if (normalizedSender.isNotEmpty() && targets.any { normalizePhoneNumber(it) == normalizedSender }) {
            return true
        }

        val trimmedBody = body.trimStart()
        val templatePrefix = rule.messageTemplate
            .substringBefore("{sender}")
            .substringBefore("{body}")
            .substringBefore("{rule}")
            .trim()
        if (templatePrefix.isNotEmpty() && trimmedBody.startsWith(templatePrefix, ignoreCase = true)) {
            return true
        }
        return false
    }
}
