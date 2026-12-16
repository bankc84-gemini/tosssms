package com.tosssms.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.tosssms.app.ui.theme.resolveIsDarkTheme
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
    onRetryAllFailed: () -> Unit,
    onClearDiagnostics: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFailures: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = resolveIsDarkTheme(uiState.themeMode)
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.KOREA) }
    val logTimeFormatter = remember { SimpleDateFormat("MM/dd HH:mm", Locale.KOREA) }

    var selectedChip by remember { mutableStateOf(DashboardLogChip.ALL) }
    var selectedRuleFilterId by remember { mutableStateOf<Long?>(null) }

    // 권한 및 감시 서비스가 모두 정상일 때는 기본 접힘 상태 유지
    val allRequiredReady = uiState.permissionStatus.allCoreGranted &&
        uiState.permissionStatus.readPhoneStateGranted &&
        uiState.monitorRunning
    var permsUserExpanded by remember { mutableStateOf<Boolean?>(null) }
    val permsExpanded = permsUserExpanded ?: !allRequiredReady

    var diagExpanded by remember { mutableStateOf(false) }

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

    val latestFailure = remember(uiState.logs) {
        uiState.logs.firstOrNull { it.status == ForwardStatus.FAILED }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. 슬림한 상단 ON/OFF 마스터 바
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = BentoColors.Charcoal,
            border = BorderStroke(1.dp, BentoColors.CharcoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (uiState.masterEnabled) BentoColors.ActivePillBg else BentoColors.PausedPillBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (uiState.masterEnabled) BentoColors.ActivePillText else BentoColors.PausedPillText
                                    )
                            )
                            Text(
                                text = if (uiState.masterEnabled) "전달 ON" else "일시중지",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.masterEnabled) BentoColors.ActivePillText else BentoColors.PausedPillText
                            )
                        }
                    }

                    val simText = if (uiState.activeSims.isEmpty()) {
                        "SIM 확인중"
                    } else {
                        uiState.activeSims.joinToString(" · ") { "SIM ${it.slotIndex + 1}" }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = BentoColors.CharcoalSecondary,
                        border = BorderStroke(1.dp, BentoColors.CharcoalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SimCard,
                                contentDescription = null,
                                tint = Color(0xFFD6D3D1),
                                modifier = Modifier.size(12.dp)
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
        }

        // 2. 슬림한 요약 지표 바 (평소엔 작게 1줄, 실패 발생 시 아래 경고 카드 자동 펼침)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactMetricPill(
                label = "성공",
                value = "${uiState.todaySuccessCount}",
                bgColor = if (isDark) Color(0xFF14281D) else BentoColors.SuccessTileBg,
                borderColor = if (isDark) Color(0xFF234D35) else BentoColors.SuccessTileBorder,
                accentColor = if (isDark) BentoColors.ActivePillText else BentoColors.SuccessAccent,
                modifier = Modifier.weight(1f),
                onClick = onOpenHistory
            )
            val hasFailures = uiState.totalFailureCount > 0
            CompactMetricPill(
                label = "실패",
                value = "${uiState.totalFailureCount}",
                bgColor = when {
                    hasFailures && isDark -> Color(0xFF311916)
                    hasFailures -> BentoColors.FailedTileBg
                    isDark -> MaterialTheme.colorScheme.surface
                    else -> Color(0xFFF3EFE6)
                },
                borderColor = when {
                    hasFailures && isDark -> Color(0xFF5D2A23)
                    hasFailures -> BentoColors.FailedTileBorder
                    else -> MaterialTheme.colorScheme.outline
                },
                accentColor = when {
                    hasFailures && isDark -> Color(0xFFF87171)
                    hasFailures -> BentoColors.FailedAccent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
                onClick = onOpenFailures
            )
            CompactMetricPill(
                label = "규칙",
                value = "${uiState.activeRuleCount}",
                bgColor = if (isDark) Color(0xFF2B2412) else BentoColors.RulesTileBg,
                borderColor = if (isDark) Color(0xFF52441E) else BentoColors.RulesTileBorder,
                accentColor = if (isDark) Color(0xFFFDE68A) else BentoColors.RulesAccent,
                modifier = Modifier.weight(1f),
                onClick = onOpenRules
            )
        }

        // 2-1. 실패 발생 시에만 자동으로 펼쳐져 강조되는 경고 카드
        AnimatedVisibility(visible = uiState.totalFailureCount > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0xFF351B18) else BentoColors.FailedTileBg,
                border = BorderStroke(1.5.dp, if (isDark) Color(0xFF7F3128) else BentoColors.FailedTileBorder),
                modifier = Modifier.fillMaxWidth()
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFFF87171) else StatusColors.Failed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "전달 실패 ${uiState.totalFailureCount}건 발생",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFFECACA) else StatusColors.Failed
                            )
                        }
                        if (uiState.unacknowledgedFailureCount > 0) {
                            Text(
                                text = "미확인 ${uiState.unacknowledgedFailureCount}건",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFF87171) else StatusColors.Failed
                            )
                        }
                    }

                    if (latestFailure != null) {
                        Text(
                            text = "${latestFailure.senderNumber} → ${latestFailure.targetNumber} · ${latestFailure.errorMessage ?: "전송 실패"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF5F1A1A),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRetryAllFailed,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusColors.Failed),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("모두 재전송", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onOpenFailures,
                            contentPadding = PaddingValues(vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("실패 내역 보기", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // 3. 접이식 권한 · 듀얼 SIM · 수신 채널 카드 (모두 정상 시 기본 접힘)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (!allRequiredReady && !isDark) Color(0xFFFFF9F7) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (!allRequiredReady) StatusColors.Failed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { permsUserExpanded = !permsExpanded }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "권한 · 듀얼 SIM · 감시 채널",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (allRequiredReady) {
                                if (isDark) Color(0xFF143524) else BentoColors.SuccessTileBg
                            } else {
                                if (isDark) Color(0xFF4C1D18) else BentoColors.FailedTileBg
                            }
                        ) {
                            Text(
                                text = if (allRequiredReady) "모두 정상" else "설정 필요",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (allRequiredReady) {
                                    if (isDark) BentoColors.ActivePillText else StatusColors.Success
                                } else {
                                    if (isDark) Color(0xFFF87171) else StatusColors.Failed
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (permsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = permsExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        PermissionRow("SMS 수신 (단문 브로드캐스트)", uiState.permissionStatus.receiveSmsGranted, required = true)
                        PermissionRow("SMS/LMS 읽기 (장문·MMS 보관함)", uiState.permissionStatus.readSmsGranted, required = true)
                        PermissionRow("SMS 발신 (전달 메시지 전송)", uiState.permissionStatus.sendSmsGranted, required = true)
                        PermissionRow("전화/SIM 상태 (SIM 1 · SIM 2)", uiState.permissionStatus.readPhoneStateGranted, required = true)
                        PermissionRow("상시 감시 서비스 (잠금화면 비표시)", uiState.monitorRunning, required = true)
                        PermissionRow("알림 접근 권한 (RCS / 채팅+용)", uiState.permissionStatus.notificationListenerEnabled, required = false)
                        PermissionRow("배터리 최적화 제외 (백그라운드 유지)", uiState.permissionStatus.ignoringBatteryOptimizations, required = false)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onRequestPermissions,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("필수 권한 요청", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onOpenBatterySettings,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("배터리 해제", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenNotificationListenerSettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("알림 접근 설정 (RCS · 채팅+ 전달용)", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onOpenAppSettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("앱 정보 열기 (제한된 설정 허용용)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // 4. 필터 칩 + 최근 전달 내역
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "최근 전달 내역",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = if (selectedChip == DashboardLogChip.FAILED) onOpenFailures else onOpenHistory,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("전체 보기 →", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (previewLogs.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "해당 조건의 전달 내역이 아직 없습니다. 규칙을 등록하고 문자를 수신하면 여기에 표시됩니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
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
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = if (isFailed) onOpenFailures else onOpenHistory)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. 접이식 알림 설정 · 수신 감지 진단 카드 (기본 접힘)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { diagExpanded = !diagExpanded }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "알림 설정 · 수신 감지 진단 (${uiState.diagnostics.size}건)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (diagExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = diagExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("전달 완료 시 상단바 알림", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            Switch(checked = uiState.notifyOnSuccess, onCheckedChange = onToggleNotifySuccess)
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
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = StatusColors.Failed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("실패 시 즉시 푸시 알림", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            Switch(checked = uiState.notifyOnFailure, onCheckedChange = onToggleNotifyFailure)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("최근 수신 감지 진단", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            if (uiState.diagnostics.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearDiagnostics,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("비우기", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        if (uiState.diagnostics.isEmpty()) {
                            Text(
                                text = "새로 수신된 문자가 감지되면 경로(SMS/LMS/RCS), 발신자, 판정 결과가 여기에 표시됩니다.",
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
    }
}

@Composable
private fun CompactMetricPill(
    label: String,
    value: String,
    bgColor: Color,
    borderColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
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
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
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
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(
            text = if (granted) "허용/실행" else if (required) "필수" else "선택",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}
