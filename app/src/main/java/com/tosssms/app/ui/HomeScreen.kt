package com.tosssms.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tosssms.app.ui.theme.StatusColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onToggleMaster: (Boolean) -> Unit,
    onToggleNotifyFailure: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onClearDiagnostics: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenFailures: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.KOREA) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 마스터 스위치 카드
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (uiState.masterEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sms,
                        contentDescription = null,
                        tint = if (uiState.masterEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (uiState.masterEnabled) "SMS·LMS 자동 전달 작동 중" else "자동 전달 일시중지",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (uiState.masterEnabled) {
                                val monitorState = if (uiState.monitorRunning) "실시간 감시 서비스 켜짐" else "감시 서비스 대기 중(권한 확인)"
                                "활성 규칙 ${uiState.activeRuleCount}개 · $monitorState"
                            } else {
                                "스위치를 켜면 조건에 맞는 문자를 자동으로 전달합니다."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = uiState.masterEnabled,
                    onCheckedChange = onToggleMaster
                )
            }
        }

        // 2. 미확인 실패 경고 배너
        if (uiState.totalFailureCount > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = StatusColors.FailedContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFailures)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = StatusColors.Failed,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "전달 실패 내역 ${uiState.totalFailureCount}건",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusColors.Failed
                        )
                        Text(
                            text = if (uiState.unacknowledgedFailureCount > 0) {
                                "미확인 실패 ${uiState.unacknowledgedFailureCount}건이 있습니다. 눌러서 사유 확인 및 재전송하기"
                            } else {
                                "눌러서 실패 내역 확인 및 재전송하기"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF5F1A1A)
                        )
                    }
                }
            }
        }

        // 3. 요약 통계 Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                title = "오늘 성공",
                value = "${uiState.todaySuccessCount}",
                accent = StatusColors.Success,
                modifier = Modifier.weight(1f),
                onClick = null
            )
            SummaryStatCard(
                title = "오늘 실패",
                value = "${uiState.todayFailureCount}",
                accent = if (uiState.todayFailureCount > 0) StatusColors.Failed else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                onClick = onOpenFailures
            )
            SummaryStatCard(
                title = "활성 규칙",
                value = "${uiState.activeRuleCount}/${uiState.rules.size}",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onOpenRules
            )
        }

        // 4. 실패 알림 설정
        Card(modifier = Modifier.fillMaxWidth()) {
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
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "실패 시 즉시 푸시 알림",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "전송 실패가 발생하면 상단 알림으로 즉시 알려줍니다.",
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

        // 5. 갤럭시 S26 권한 및 수신 방식 상태 체크리스트
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "권한 및 수신 채널 상태 (SMS · LMS · MMS · RCS)",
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
                    label = "상시 감시 서비스 (One UI 절전 우회)",
                    granted = uiState.monitorRunning,
                    required = true
                )
                PermissionRow(
                    label = "알림 접근 권한 (RCS / 채팅+ 감지용)",
                    granted = uiState.permissionStatus.notificationListenerEnabled,
                    required = false
                )
                PermissionRow(
                    label = "푸시 알림 권한 (실패·감시 상태 표시)",
                    granted = uiState.permissionStatus.postNotificationsGranted,
                    required = false
                )
                PermissionRow(
                    label = "배터리 최적화 제외 (백그라운드 유지)",
                    granted = uiState.permissionStatus.ignoringBatteryOptimizations,
                    required = false
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRequestPermissions,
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
                    Text("알림 접근 설정 열기 (RCS · 채팅+ 메시지 전달용)")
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

                Text(
                    text = "안내: 일반 SMS뿐만 아니라 장문(LMS)·MMS 텍스트도 'SMS/LMS 읽기 + 감시 서비스'를 통해 자동 감지됩니다. 갤럭시 '채팅+(RCS)' 메시지까지 전달하려면 위 '알림 접근 설정'에서 TossSMS 전달기를 허용해 주세요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 6. 최근 수신 감지 진단 로그
        Card(modifier = Modifier.fillMaxWidth()) {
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
                        text = "아직 앱 실행 중 새로 감지된 수신 문자가 없습니다. 테스트 문자가 도착하면 어느 경로(SMS / LMS·MMS / RCS알림)로 들어왔고 왜 전달되거나 제외됐는지 여기에 표시됩니다.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    uiState.diagnostics.take(8).forEach { event ->
                        HorizontalDivider()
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
private fun SummaryStatCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?
) {
    Card(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
                style = MaterialTheme.typography.bodyMedium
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
