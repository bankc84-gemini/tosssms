package com.tosssms.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tosssms.app.data.local.ForwardLogEntity
import com.tosssms.app.data.model.ForwardStatus
import com.tosssms.app.ui.theme.StatusColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    uiState: MainUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRetryLog: (Long) -> Unit,
    onRetryAllFailed: () -> Unit,
    onAcknowledgeAllFailures: () -> Unit,
    onDeleteLog: (Long) -> Unit,
    onDeleteByStatus: (ForwardStatus) -> Unit,
    onDeleteAll: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLog by remember { mutableStateOf<ForwardLogEntity?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("MM/dd HH:mm:ss", Locale.KOREA) }
    val filteredLogs = uiState.filteredLogs

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 상단 타이틀 + 내보내기 / 정리 메뉴
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "전달 내역 (${uiState.logs.size}건)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row {
                IconButton(
                    onClick = onExportCsv,
                    enabled = uiState.logs.isNotEmpty()
                ) {
                    Icon(Icons.Default.Share, contentDescription = "CSV 내보내기")
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "더보기")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("성공 내역 비우기") },
                            onClick = {
                                showMenu = false
                                onDeleteByStatus(ForwardStatus.SUCCESS)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("실패 내역 비우기") },
                            onClick = {
                                showMenu = false
                                onDeleteByStatus(ForwardStatus.FAILED)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("전체 내역 삭제", color = StatusColors.Failed) },
                            onClick = {
                                showMenu = false
                                showClearConfirm = true
                            }
                        )
                    }
                }
            }
        }

        // Bento 상태 필터 알약 칩 (전체 / 성공 / 실패)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryFilter.entries.forEach { filter ->
                val count = when (filter) {
                    HistoryFilter.ALL -> uiState.logs.size
                    HistoryFilter.SUCCESS -> uiState.totalSuccessCount
                    HistoryFilter.FAILED -> uiState.totalFailureCount
                }
                val selected = uiState.historyFilter == filter
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable { onSelectFilter(filter) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "${filter.label} ($count)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        if (filter == HistoryFilter.FAILED && uiState.unacknowledgedFailureCount > 0) {
                            Badge(
                                containerColor = StatusColors.Failed,
                                contentColor = Color.White
                            ) {
                                Text("${uiState.unacknowledgedFailureCount}")
                            }
                        }
                    }
                }
            }
        }

        // 검색창
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("발신번호, 대상번호, 본문, 실패 사유 검색") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "검색어 지우기")
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        // 실패 탭 전용 일괄 관리 배너
        if (uiState.historyFilter == HistoryFilter.FAILED && uiState.totalFailureCount > 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StatusColors.FailedContainer,
                border = BorderStroke(1.dp, Color(0xFFF2C8BC)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "전달 실패 ${uiState.totalFailureCount}건 (미확인 ${uiState.unacknowledgedFailureCount}건)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = StatusColors.Failed
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRetryAllFailed,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusColors.Failed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("모두 재전송")
                        }
                        if (uiState.unacknowledgedFailureCount > 0) {
                            OutlinedButton(
                                onClick = onAcknowledgeAllFailures,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("확인 처리")
                            }
                        }
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = when (uiState.historyFilter) {
                        HistoryFilter.FAILED -> "실패한 전달 내역이 없습니다."
                        HistoryFilter.SUCCESS -> "성공한 전달 내역이 없습니다."
                        HistoryFilter.ALL -> "전달 내역이 아직 없습니다."
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredLogs, key = { it.id }) { log ->
                    LogCard(
                        log = log,
                        formattedTime = dateFormatter.format(Date(log.receivedAt)),
                        onClick = { selectedLog = log },
                        onRetry = { onRetryLog(log.id) }
                    )
                }
            }
        }
    }

    selectedLog?.let { log ->
        LogDetailDialog(
            log = log,
            onDismiss = { selectedLog = null },
            onRetry = {
                onRetryLog(log.id)
                selectedLog = null
            },
            onDelete = {
                onDeleteLog(log.id)
                selectedLog = null
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("전체 내역 삭제") },
            text = { Text("모든 전달 및 실패 내역을 삭제할까요? 이 작업은 되돌릴 수 없습니다.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAll()
                        showClearConfirm = false
                    }
                ) {
                    Text("모두 삭제", color = StatusColors.Failed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("취소")
                }
            }
        )
    }
}

@Composable
private fun LogCard(
    log: ForwardLogEntity,
    formattedTime: String,
    onClick: () -> Unit,
    onRetry: () -> Unit
) {
    val (pillBg, pillText) = when (log.status) {
        ForwardStatus.SUCCESS -> StatusColors.Success to "성공"
        ForwardStatus.FAILED -> StatusColors.Failed to "실패"
        ForwardStatus.PENDING -> StatusColors.Pending to "전송중"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = pillBg
                    ) {
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = log.ruleName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${log.senderNumber}  →  ${log.targetNumber}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = log.originalMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (log.status == ForwardStatus.FAILED) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StatusColors.FailedContainer)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "실패 사유: ${log.errorMessage ?: "알 수 없는 오류"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = StatusColors.Failed
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                if (log.errorCode != null) append("코드 ${log.errorCode}")
                                if (log.retryCount > 0) {
                                    if (isNotEmpty()) append(" · ")
                                    append("재시도 ${log.retryCount}회")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF5F1A1A)
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("재전송", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogDetailDialog(
    log: ForwardLogEntity,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.KOREA) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "전달 상세 내역 (${log.status.label})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailItem("규칙", log.ruleName)
                DetailItem("원본 발신자", log.senderNumber)
                DetailItem("전달 대상", log.targetNumber)
                DetailItem("수신 시각", formatter.format(Date(log.receivedAt)))
                DetailItem("마지막 갱신", formatter.format(Date(log.updatedAt)))
                DetailItem("분할 전송 상태", "성공 ${log.sentPartsSuccess} / 실패 ${log.sentPartsFailed} (총 ${log.totalParts}파트)")
                if (log.retryCount > 0) {
                    DetailItem("재시도 횟수", "${log.retryCount}회")
                }

                if (log.status == ForwardStatus.FAILED || !log.errorMessage.isNullOrBlank()) {
                    HorizontalDivider()
                    Text(
                        text = "실패 정보 (코드: ${log.errorCode ?: "-"})",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusColors.Failed,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = log.errorMessage ?: "원인 미상",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusColors.Failed
                    )
                }

                HorizontalDivider()
                Text("원본 메시지", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(log.originalMessage, style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(4.dp))
                Text("전달된 메시지", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(log.forwardedMessage, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = StatusColors.Failed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("삭제", color = StatusColors.Failed)
                }
                if (log.status == ForwardStatus.FAILED) {
                    Button(onClick = onRetry) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("재전송")
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("확인")
                    }
                }
            }
        },
        dismissButton = {
            if (log.status == ForwardStatus.FAILED) {
                TextButton(onClick = onDismiss) {
                    Text("닫기")
                }
            }
        }
    )
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
