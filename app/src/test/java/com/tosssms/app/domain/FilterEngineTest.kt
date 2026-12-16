package com.tosssms.app.domain

import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.data.model.KeywordMatchMode
import com.tosssms.app.data.model.SenderMatchType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterEngineTest {

    private fun baseRule(
        id: Long = 1L,
        name: String = "테스트 규칙",
        enabled: Boolean = true,
        targetNumbers: String = "010-9999-8888",
        senderMatchType: SenderMatchType = SenderMatchType.ALL,
        senderPattern: String = "",
        includeKeywords: String = "",
        keywordMatchMode: KeywordMatchMode = KeywordMatchMode.OR,
        excludeKeywords: String = "",
        regexPattern: String = "",
        ignoreCase: Boolean = true,
        preventLoop: Boolean = true,
        template: String = ForwardRuleEntity.DEFAULT_TEMPLATE
    ) = ForwardRuleEntity(
        id = id,
        name = name,
        enabled = enabled,
        targetNumbers = targetNumbers,
        senderMatchType = senderMatchType,
        senderPattern = senderPattern,
        includeKeywords = includeKeywords,
        keywordMatchMode = keywordMatchMode,
        excludeKeywords = excludeKeywords,
        regexPattern = regexPattern,
        ignoreCase = ignoreCase,
        preventLoop = preventLoop,
        messageTemplate = template
    )

    @Test
    fun `normalizePhoneNumber normalizes Korean international prefix and hyphens`() {
        assertEquals("01012345678", FilterEngine.normalizePhoneNumber("+82 10-1234-5678"))
        assertEquals("01012345678", FilterEngine.normalizePhoneNumber("+82010-1234-5678"))
        assertEquals("01012345678", FilterEngine.normalizePhoneNumber("821012345678"))
        assertEquals("01012345678", FilterEngine.normalizePhoneNumber("010 1234 5678"))
        assertEquals("toss", FilterEngine.normalizePhoneNumber("Toss"))
    }

    @Test
    fun `formatDialableNumber strips hyphens and spaces while keeping leading plus`() {
        assertEquals("01012345678", FilterEngine.formatDialableNumber("010-1234-5678"))
        assertEquals("+821012345678", FilterEngine.formatDialableNumber(" +82 10-1234-5678 "))
        assertEquals("15881688", FilterEngine.formatDialableNumber("1588-1688"))
    }

    @Test
    fun `parseTargetNumbers deduplicates equivalent normalized numbers`() {
        val parsed = FilterEngine.parseTargetNumbers("010-1111-2222, +82 10-1111-2222\n010-3333-4444")
        assertEquals(listOf("010-1111-2222", "010-3333-4444"), parsed)
    }

    @Test
    fun `sender matching works for exact, contains, and startsWith`() {
        val exact = baseRule(senderMatchType = SenderMatchType.EXACT, senderPattern = "010-1234-5678")
        assertTrue(FilterEngine.evaluateSingleRule(exact, "+82 10-1234-5678", "hello").matched)
        assertFalse(FilterEngine.evaluateSingleRule(exact, "010-1234-9999", "hello").matched)

        val starts = baseRule(senderMatchType = SenderMatchType.STARTS_WITH, senderPattern = "1588")
        assertTrue(FilterEngine.evaluateSingleRule(starts, "1588-1688", "승인").matched)
        assertFalse(FilterEngine.evaluateSingleRule(starts, "02-1588-1688", "승인").matched)

        val contains = baseRule(senderMatchType = SenderMatchType.CONTAINS, senderPattern = "1588")
        assertTrue(FilterEngine.evaluateSingleRule(contains, "02-1588-1688", "승인").matched)
    }

    @Test
    fun `keyword OR and AND modes and exclude keywords work properly`() {
        val orRule = baseRule(
            includeKeywords = "인증번호, 보안코드",
            keywordMatchMode = KeywordMatchMode.OR,
            excludeKeywords = "[광고], 스팸"
        )
        assertTrue(FilterEngine.evaluateSingleRule(orRule, "1588-0000", "인증번호 [123456]").matched)
        assertFalse(FilterEngine.evaluateSingleRule(orRule, "1588-0000", "[광고] 인증번호 안내").matched)

        val andRule = baseRule(
            includeKeywords = "카드, 승인",
            keywordMatchMode = KeywordMatchMode.AND
        )
        assertTrue(FilterEngine.evaluateSingleRule(andRule, "1588-1111", "신한카드 일시불 승인 10,000원").matched)
        assertFalse(FilterEngine.evaluateSingleRule(andRule, "1588-1111", "신한카드 결제 취소").matched)
    }

    @Test
    fun `regex matching handles valid and invalid patterns safely`() {
        val validRegexRule = baseRule(regexPattern = """\b\d{6}\b""")
        assertTrue(FilterEngine.evaluateSingleRule(validRegexRule, "1544-0000", "코드: 492011 입니다").matched)
        assertFalse(FilterEngine.evaluateSingleRule(validRegexRule, "1544-0000", "코드: 1234 입니다").matched)

        val invalidRegexRule = baseRule(regexPattern = "[unclosed(")
        val detail = FilterEngine.evaluateSingleRule(invalidRegexRule, "1544-0000", "아무 내용")
        assertFalse(detail.matched)
    }

    @Test
    fun `preventLoop skips target sender and already forwarded messages`() {
        val rule = baseRule(targetNumbers = "010-9999-8888", preventLoop = true)

        val fromTarget = FilterEngine.evaluateSingleRule(rule, "+821099998888", "테스트")
        assertFalse(fromTarget.matched)

        val alreadyForwarded = FilterEngine.evaluateSingleRule(
            rule,
            "010-1234-5678",
            "[SMS전달] 발신: 1588-0000\n인증번호"
        )
        assertFalse(alreadyForwarded.matched)
    }

    @Test
    fun `evaluateRules skips disabled rules and renders template`() {
        val disabled = baseRule(id = 1, enabled = false)
        val active = baseRule(
            id = 2,
            name = "인증전달",
            enabled = true,
            template = "[{rule}] {sender}: {body}"
        )

        val tasks = FilterEngine.evaluateRules(listOf(disabled, active), "1588-1234", "123456")
        assertEquals(1, tasks.size)
        assertEquals("[인증전달] 1588-1234: 123456", tasks.first().formattedMessage)
    }

    @Test
    fun `incomingSubscriptionId filters dual SIM messages accurately`() {
        val sim1ToSim2Rule = baseRule(id = 10, name = "SIM1->SIM2").copy(
            incomingSubscriptionId = 1,
            subscriptionId = 2
        )
        val anySimRule = baseRule(id = 11, name = "All SIM").copy(
            incomingSubscriptionId = ForwardRuleEntity.SUBSCRIPTION_AUTO
        )

        assertTrue(FilterEngine.evaluateSingleRule(sim1ToSim2Rule, "010-1111-2222", "hello", incomingSubscriptionId = 1).matched)
        assertFalse(FilterEngine.evaluateSingleRule(sim1ToSim2Rule, "010-1111-2222", "hello", incomingSubscriptionId = 2).matched)
        assertFalse(FilterEngine.evaluateSingleRule(sim1ToSim2Rule, "010-1111-2222", "hello", incomingSubscriptionId = -1).matched)
        assertTrue(FilterEngine.evaluateSingleRule(anySimRule, "010-1111-2222", "hello", incomingSubscriptionId = 2).matched)
    }
}
