package com.tosssms.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tosssms.app.data.model.ForwardStatus
import com.tosssms.app.ui.theme.BentoColors
import com.tosssms.app.ui.theme.StatusColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DashboardLogChip {
    ALL, SUCCESS, FAILED
}

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onToggleMaster: (Boolean) -> Unit,
    onToggleNotifyFailure: (Boolean) -> Unit,
    onToggleNotifySuccess: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onClearDiagnostics: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFailures: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.KOREA) }
    val logTimeFormatter = remember { SimpleDateFormat("MM/dd HH:mm", Locale.KOREA) }
    var selectedChip by remember { mutableStateOf(DashboardLogChip.ALL) }
    var selectedRuleFilterId by remember { mutableStateOf<Long?>(null) }

    val previewLogs = remember(uiState.logs, selectedChip, selectedRuleFilterId) {
        uiState.logs
            .filter { log ->
                val statusOk = when (selectedChip) {
                    DashboardLogChip.ALL -> true
                    DashboardLogChip.SUCCESS -> log.status == ForwardStatus.SUCCESS
                    DashboardLogChip.FAILED -> log.status == ForwardStatus.FAILED
                }
                val ruleOk = selectedRuleFilterId == null || log.ruleId == selectedRuleFilterId
                statusOk && ruleOk
            }
            .take(5)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Bento Charcoal Hero Card (Master Switch + Active SIMs)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = BentoColors.Charcoal,
            border = BorderStroke(1.dp, BentoColors.CharcoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.masterEnabled) "자동 전달 마스터" else "자동 전달 일시중지",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (uiState.monitorRunning) {
                                "SMS · LMS · MMS 실시간 감시 중"
                            } else {
                                "감시 서비스 대기 중 (권한 확인 필요)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB8B2AA)
                        )
                    }
                    Switch(
                        checked = uiState.masterEnabled,
                        onCheckedChange = onToggleMaster,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = BentoColors.ActiveEmerald,
                            uncheckedThumbColor = Color(0xFFD6D3D1),
                            uncheckedTrackColor = BentoColors.CharcoalSecondary
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val simText = if (uiState.activeSims.isEmpty()) {
                        "SIM 정보 대기 중"
                    } else {
                        uiState.activeSims.joinToString(" · ") { it.displayName }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = BentoColors.CharcoalSecondary,
                        border = BorderStroke(1.dp, BentoColors.CharcoalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SimCard,
                                contentDescription = null,
                                tint = Color(0xFFD6D3D1),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = simText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE7E5E4),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (uiState.masterEnabled) BentoColors.ActivePillBg else BentoColors.PausedPillBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (uiState.masterEnabled) BentoColors.ActivePillText else BentoColors.PausedPillText
                                    )
                            )
                            Text(
                                text = if (uiState.masterEnabled) "ACTIVE" else "PAUSED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.masterEnabled) BentoColors.ActivePillText else BentoColors.PausedPillText
                            )
                        }
                    }
                }
            }
        }

        // 2. 3-Column Bento Metric Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoMetricTile(
                title = "오늘 성공",
                value = "${uiState.todaySuccessCount}",
                bgColor = if (isDark) Color(0xFF14281D) else BentoColors.SuccessTileBg,
                borderColor = if (isDark) Color(0xFF234D35) else BentoColors.SuccessTileBorder,
                accentColor = if (isDark) BentoColors.ActivePillText else BentoColors.SuccessAccent,
                topIcon = Icons.AutoMirrored.Filled.TrendingUp,
                modifier = Modifier.weight(1f),
                onClick = onOpenHistory
            )
            BentoMetricTile(
                title = "실패 내역",
                value = "${uiState.totalFailureCount}",
                bgColor = if (isDark) Color(0xFF311916) else BentoColors.FailedTileBg,
                borderColor = if (isDark) Color(0xFF5D2A23) else BentoColors.FailedTileBorder,
                accentColor = if (isDark) Color(0xFFF87171) else BentoColors.FailedAccent,
                topIcon = if (uiState.totalFailureCount > 0) Icons.Default.PriorityHigh else null,
                modifier = Modifier.weight(1f),
                onClick = onOpenFailures
            )
            BentoMetricTile(
                title = "활성 규칙",
                value = "${uiState.activeRuleCount}",
                bgColor = if (isDark) Color(0xFF2B2412) else BentoColors.RulesTileBg,
                borderColor = if (isDark) Color(0xFF52441E) else BentoColors.RulesTileBorder,
                accentColor = if (isDark) Color(0xFFFDE68A) else BentoColors.RulesAccent,
                topIcon = null,
                modifier = Modifier.weight(1f),
                onClick = onOpenRules
            )
        }

        // 3. Horizontal Pill Filter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BentoFilterPill(
                label = "전체",
                selected = selectedChip == DashboardLogChip.ALL && selectedRuleFilterId == null,
                onClick = {
                    selectedChip = DashboardLogChip.ALL
                    selectedRuleFilterId = null
                }
            )
            BentoFilterPill(
                label = "성공",
                selected = selectedChip == DashboardLogChip.SUCCESS && selectedRuleFilterId == null,
                onClick = {
                    selectedChip = DashboardLogChip.SUCCESS
                    selectedRuleFilterId = null
                }
            )
            BentoFilterPill(
                label = "실패 (${uiState.totalFailureCount})",
                selected = selectedChip == DashboardLogChip.FAILED && selectedRuleFilterId == null,
                onClick = {
                    selectedChip = DashboardLogChip.FAILED
                    selectedRuleFilterId = null
                }
            )
            uiState.rules.filter { it.enabled }.take(4).forEach { rule ->
                BentoFilterPill(
                    label = rule.name,
                    selected = selectedRuleFilterId == rule.id,
                    onClick = {
                        selectedChip = DashboardLogChip.ALL
                        selectedRuleFilterId = if (selectedRuleFilterId == rule.id) null else rule.id
                    }
                )
            }
        }

        // 4. Recent Forwarding Logs Feed (Bento Editorial Cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "최근 전달 내역",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = if (selectedChip == DashboardLogChip.FAILED) onOpenFailures else onOpenHistory,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("전체 보기")
            }
        }

        if (previewLogs.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "해당 조건의 전달 내역이 아직 없습니다. 규칙을 등록하고 문자를 수신하면 여기에 즉시 표시됩니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                previewLogs.forEach { log ->
                    val isSuccess = log.status == ForwardStatus.SUCCESS
                    val isFailed = log.status == ForwardStatus.FAILED
                    val pillBg = when {
                        isSuccess -> StatusColors.Success
                        isFailed -> StatusColors.Failed
                        else -> StatusColors.Pending
                    }
                    val pillLabel = when {
                        isSuccess -> "성공"
                        isFailed -> "실패"
                        else -> "전송중"
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = if (isFailed) onOpenFailures else onOpenHistory)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${log.ruleName} · ${log.senderNumber}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${log.originalMessage.replace('\n', ' ').take(28)} → ${log.targetNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = logTimeFormatter.format(Date(log.receivedAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = pillBg
                                ) {
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. 알림 설정 Bento Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "전달 완료 시 상단바 알림",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "문자를 전달할 때마다 상단바에 알림을 띄웁니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = uiState.notifyOnSuccess,
                        onCheckedChange = onToggleNotifySuccess
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outline
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = StatusColors.Failed
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "실패 시 즉시 푸시 알림",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "전송 실패 시 즉시 경고 알림을 띄웁니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = uiState.notifyOnFailure,
                        onCheckedChange = onToggleNotifyFailure
                    )
                }
            }
        }

        // 6. 권한 및 수신 채널 상태 Bento Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "권한 및 듀얼 SIM / 수신 채널 설정",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                PermissionRow(
                    label = "SMS 수신 (단문 브로드캐스트)",
                    granted = uiState.permissionStatus.receiveSmsGranted,
                    required = true
                )
                PermissionRow(
                    label = "SMS/LMS 읽기 (장문·MMS 보관함 감지)",
                    granted = uiState.permissionStatus.readSmsGranted,
                    required = true
                )
                PermissionRow(
                    label = "SMS 발신 (전달 메시지 전송)",
                    granted = uiState.permissionStatus.sendSmsGranted,
                    required = true
                )
                PermissionRow(
                    label = "전화/SIM 상태 (SIM 1 · SIM 2 구분)",
                    granted = uiState.permissionStatus.readPhoneStateGranted,
                    required = true
                )
                PermissionRow(
                    label = "상시 감시 서비스 (잠금화면 비표시)",
                    granted = uiState.monitorRunning,
                    required = true
                )
                PermissionRow(
                    label = "알림 접근 권한 (RCS / 채팅+ 감지용)",
                    granted = uiState.permissionStatus.notificationListenerEnabled,
                    required = false
                )
                PermissionRow(
                    label = "배터리 최적화 제외 (백그라운드 유지)",
                    granted = uiState.permissionStatus.ignoringBatteryOptimizations,
                    required = false
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRequestPermissions,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("필수 권한 요청")
                    }
                    OutlinedButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("배터리 제한 해제")
                    }
                }

                OutlinedButton(
                    onClick = onOpenNotificationListenerSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("알림 접근 설정 열기 (RCS · 채팅+ 전달용)")
                }

                OutlinedButton(
                    onClick = onOpenAppSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("앱 정보 열기 (제한된 설정 허용용)")
                }
            }
        }

        // 7. 최근 수신 감지 진단 Bento Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "최근 수신 감지 진단 (${uiState.diagnostics.size}건)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (uiState.diagnostics.isNotEmpty()) {
                        TextButton(onClick = onClearDiagnostics) {
                            Text("비우기")
                        }
                    }
                }

                if (uiState.diagnostics.isEmpty()) {
                    Text(
                        text = "새로 수신된 문자가 감지되면 경로(SMS/LMS/RCS), 발신자, 전달·제외 판정 결과가 여기에 표시됩니다.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    uiState.diagnostics.take(8).forEach { event ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${event.source.label} · ${event.sender}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (event.matched) StatusColors.Success else StatusColors.Pending
                                )
                                Text(
                                    text = timeFormatter.format(Date(event.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = event.bodyPreview,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "판정: ${event.outcome}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoMetricTile(
    title: String,
    value: String,
    bgColor: Color,
    borderColor: Color,
    accentColor: Color,
    topIcon: ImageVector?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (topIcon != null) {
                    Icon(
                        imageVector = topIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.TopEnd)
                    )
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            Text(
                text = value,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor.copy(alpha = 0.85f),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun BentoFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    required: Boolean
) {
    val icon: ImageVector = when {
        granted -> Icons.Default.CheckCircle
        required -> Icons.Default.Error
        else -> Icons.Default.Warning
    }
    val tint = when {
        granted -> StatusColors.Success
        required -> StatusColors.Failed
        else -> StatusColors.Pending
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(
            text = if (granted) "허용/실행" else if (required) "필수" else "선택",
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}
