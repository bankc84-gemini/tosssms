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
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Rule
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tosssms.app.ui.theme.StatusColors

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onToggleMaster: (Boolean) -> Unit,
    onToggleNotifyFailure: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenFailures: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                            text = if (uiState.masterEnabled) "SMS 자동 전달 작동 중" else "SMS 자동 전달 일시중지",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (uiState.masterEnabled) {
                                "활성 규칙 ${uiState.activeRuleCount}개 기준으로 수신 문자를 전달합니다."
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

        // 5. 갤럭시 S26 권한 및 One UI 최적화 체크리스트
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "갤럭시 S26 권한 및 백그라운드 상태",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                PermissionRow(
                    label = "SMS 수신 권한 (RECEIVE_SMS)",
                    granted = uiState.permissionStatus.receiveSmsGranted,
                    required = true
                )
                PermissionRow(
                    label = "SMS 발신 권한 (SEND_SMS)",
                    granted = uiState.permissionStatus.sendSmsGranted,
                    required = true
                )
                PermissionRow(
                    label = "알림 권한 (실패 알림 표시)",
                    granted = uiState.permissionStatus.postNotificationsGranted,
                    required = false
                )
                PermissionRow(
                    label = "전화/SIM 상태 (듀얼 SIM 구분)",
                    granted = uiState.permissionStatus.readPhoneStateGranted,
                    required = false
                )
                PermissionRow(
                    label = "배터리 최적화 제외 (절전 방지)",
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
                        Text("권한 요청")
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
                    onClick = onOpenAppSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("앱 정보 열기 (APK 설치 시 '제한된 설정 허용'용)")
                }

                Text(
                    text = "참고: 직접 APK로 설치한 경우 Android 보안 정책상 '앱 정보 > 우측 상단 ⋮ > 제한된 설정 허용'을 먼저 켜야 SMS 권한이 활성화될 수 있습니다. 또한 RCS(채팅+) 메시지가 아닌 일반 SMS 문자만 수신·전달됩니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
            text = if (granted) "허용됨" else if (required) "필수" else "권장",
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}
