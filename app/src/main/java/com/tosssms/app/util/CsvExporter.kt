package com.tosssms.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.tosssms.app.data.local.ForwardLogEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    fun buildCsvContent(logs: List<ForwardLogEntity>): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.KOREA)
        val sb = StringBuilder()
        // Excel 한글 깨짐 방지를 위한 UTF-8 BOM 추가
        sb.append('\uFEFF')
        sb.appendLine("ID,상태,규칙명,발신번호,대상번호,원본내용,전달내용,오류코드,실패사유,재시도횟수,수신시각,처리시각")
        for (log in logs) {
            val cells = listOf(
                log.id.toString(),
                log.status.label,
                log.ruleName,
                log.senderNumber,
                log.targetNumber,
                log.originalMessage,
                log.forwardedMessage,
                log.errorCode?.toString().orEmpty(),
                log.errorMessage.orEmpty(),
                log.retryCount.toString(),
                formatter.format(Date(log.receivedAt)),
                formatter.format(Date(log.updatedAt))
            )
            sb.appendLine(cells.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    fun createShareIntent(context: Context, logs: List<ForwardLogEntity>): Intent {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.KOREA).format(Date())
        val file = File(exportDir, "tosssms_logs_$timestamp.csv")
        file.writeText(buildCsvContent(logs), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "TossSMS 전달 내역 ($timestamp)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun escapeCsv(raw: String): String {
        val sanitized = raw.replace("\r\n", "\n").replace("\r", "\n")
        val escaped = sanitized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
