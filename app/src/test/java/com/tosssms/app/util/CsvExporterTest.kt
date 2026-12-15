package com.tosssms.app.util

import com.tosssms.app.data.local.ForwardLogEntity
import com.tosssms.app.data.model.ForwardStatus
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    @Test
    fun `buildCsvContent includes UTF-8 BOM, headers, and escaped values`() {
        val log = ForwardLogEntity(
            id = 7L,
            ruleId = 1L,
            ruleName = "카드 \"승인\" 알림",
            senderNumber = "1588-1688",
            targetNumber = "010-1234-5678",
            originalMessage = "승인\n10,000원",
            forwardedMessage = "[SMS전달] 승인\n10,000원",
            status = ForwardStatus.FAILED,
            errorCode = 1,
            errorMessage = "일반 전송 실패",
            retryCount = 2,
            receivedAt = 1700000000000L,
            updatedAt = 1700000005000L
        )

        val csv = CsvExporter.buildCsvContent(listOf(log))
        assertTrue(csv.startsWith("\uFEFFID,상태,규칙명"))
        assertTrue(csv.contains("\"전달 실패\""))
        assertTrue(csv.contains("\"카드 \"\"승인\"\" 알림\""))
        assertTrue(csv.contains("\"일반 전송 실패\""))
    }
}
