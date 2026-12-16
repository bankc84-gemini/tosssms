package com.tosssms.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tosssms.app.AppContainer
import com.tosssms.app.data.local.ForwardLogEntity
import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.data.model.ForwardStatus
import com.tosssms.app.data.model.ThemeMode
import com.tosssms.app.domain.DiagnosticEvent
import com.tosssms.app.sms.SmsMonitorService
import com.tosssms.app.util.PermissionHelper
import com.tosssms.app.util.PermissionStatusSnapshot
import com.tosssms.app.util.SimSlotInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MainTab(val title: String) {
    HOME("홈"),
    RULES("필터 규칙"),
    HISTORY("전달 내역")
}

enum class HistoryFilter(val label: String) {
    ALL("전체"),
    SUCCESS("성공"),
    FAILED("실패")
}

data class MainUiState(
    val masterEnabled: Boolean = true,
    val notifyOnFailure: Boolean = true,
    val notifyOnSuccess: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val monitorRunning: Boolean = false,
    val rules: List<ForwardRuleEntity> = emptyList(),
    val logs: List<ForwardLogEntity> = emptyList(),
    val diagnostics: List<DiagnosticEvent> = emptyList(),
    val todaySuccessCount: Int = 0,
    val todayFailureCount: Int = 0,
    val totalFailureCount: Int = 0,
    val unacknowledgedFailureCount: Int = 0,
    val selectedTab: MainTab = MainTab.HOME,
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val searchQuery: String = "",
    val permissionStatus: PermissionStatusSnapshot = PermissionStatusSnapshot(
        receiveSmsGranted = false,
        sendSmsGranted = false,
        readSmsGranted = false,
        readPhoneStateGranted = false,
        postNotificationsGranted = false,
        ignoringBatteryOptimizations = false,
        notificationListenerEnabled = false
    ),
    val activeSims: List<SimSlotInfo> = emptyList(),
    val snackbarMessage: String? = null
) {
    val activeRuleCount: Int
        get() = rules.count { it.enabled }

    val totalSuccessCount: Int
        get() = logs.count { it.status == ForwardStatus.SUCCESS }

    val filteredLogs: List<ForwardLogEntity>
        get() {
            val statusFiltered = when (historyFilter) {
                HistoryFilter.ALL -> logs
                HistoryFilter.SUCCESS -> logs.filter { it.status == ForwardStatus.SUCCESS }
                HistoryFilter.FAILED -> logs.filter { it.status == ForwardStatus.FAILED }
            }
            val query = searchQuery.trim()
            if (query.isEmpty()) return statusFiltered
            return statusFiltered.filter { log ->
                log.senderNumber.contains(query, ignoreCase = true) ||
                    log.targetNumber.contains(query, ignoreCase = true) ||
                    log.ruleName.contains(query, ignoreCase = true) ||
                    log.originalMessage.contains(query, ignoreCase = true) ||
                    (log.errorMessage?.contains(query, ignoreCase = true) == true)
            }
        }
}

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    private val forwarder = container.smsForwarder
    private val processor = container.incomingProcessor

    private val selectedTab = MutableStateFlow(MainTab.HOME)
    private val historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private val permissionStatus = MutableStateFlow(
        PermissionStatusSnapshot(false, false, false, false, false, false, false)
    )
    private val activeSims = MutableStateFlow<List<SimSlotInfo>>(emptyList())
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private val startOfTodayMillis: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val countsFlow = combine(
        repo.observeSuccessCountSince(startOfTodayMillis),
        repo.observeFailureCountSince(startOfTodayMillis),
        repo.observeTotalFailureCount(),
        repo.observeUnacknowledgedFailureCount()
    ) { todaySuccess, todayFail, totalFail, unackFail ->
        CountsSnapshot(todaySuccess, todayFail, totalFail, unackFail)
    }

    private val serviceAndDiagFlow = combine(
        SmsMonitorService.isRunning,
        processor.diagnostics,
        repo.notifyOnSuccess,
        repo.themeMode
    ) { running, diagnostics, notifySuccess, theme ->
        ServiceDiagPrefs(running, diagnostics, notifySuccess, theme)
    }

    private val uiControlFlow = combine(
        selectedTab,
        historyFilter,
        searchQuery,
        permissionStatus,
        activeSims,
        snackbarMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        UiControlsSnapshot(
            tab = values[0] as MainTab,
            filter = values[1] as HistoryFilter,
            query = values[2] as String,
            perms = values[3] as PermissionStatusSnapshot,
            sims = values[4] as List<SimSlotInfo>,
            message = values[5] as String?
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        repo.masterEnabled,
        repo.notifyOnFailure,
        repo.observeAllRules(),
        repo.observeAllLogs(),
        countsFlow,
        serviceAndDiagFlow,
        uiControlFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val master = values[0] as Boolean
        val notifyFailure = values[1] as Boolean
        @Suppress("UNCHECKED_CAST")
        val rules = values[2] as List<ForwardRuleEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[3] as List<ForwardLogEntity>
        val counts = values[4] as CountsSnapshot
        @Suppress("UNCHECKED_CAST")
        val serviceAndDiag = values[5] as ServiceDiagPrefs
        val controls = values[6] as UiControlsSnapshot

        MainUiState(
            masterEnabled = master,
            notifyOnFailure = notifyFailure,
            notifyOnSuccess = serviceAndDiag.notifySuccess,
            themeMode = serviceAndDiag.themeMode,
            monitorRunning = serviceAndDiag.running,
            rules = rules,
            logs = logs,
            diagnostics = serviceAndDiag.diagnostics,
            todaySuccessCount = counts.todaySuccess,
            todayFailureCount = counts.todayFailure,
            totalFailureCount = counts.totalFailure,
            unacknowledgedFailureCount = counts.unacknowledgedFailure,
            selectedTab = controls.tab,
            historyFilter = controls.filter,
            searchQuery = controls.query,
            permissionStatus = controls.perms,
            activeSims = controls.sims,
            snackbarMessage = controls.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    fun refreshEnvironment(context: Context) {
        permissionStatus.value = PermissionHelper.inspectStatus(context)
        activeSims.value = PermissionHelper.getActiveSims(context)
        if (repo.isMasterEnabled()) {
            SmsMonitorService.startIfPermitted(context)
        }
    }

    fun selectTab(tab: MainTab) {
        selectedTab.value = tab
    }

    fun selectHistoryFilter(filter: HistoryFilter) {
        historyFilter.value = filter
    }

    fun openFailureHistory() {
        historyFilter.value = HistoryFilter.FAILED
        selectedTab.value = MainTab.HISTORY
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setMasterEnabled(context: Context, enabled: Boolean) {
        repo.setMasterEnabled(enabled)
        if (enabled) {
            SmsMonitorService.startIfPermitted(context)
            showMessage("SMS/LMS 자동 전달이 활성화되었습니다.")
        } else {
            SmsMonitorService.stop(context)
            showMessage("SMS/LMS 자동 전달이 일시중지되었습니다.")
        }
    }

    fun setNotifyOnFailure(enabled: Boolean) {
        repo.setNotifyOnFailure(enabled)
    }

    fun setNotifyOnSuccess(enabled: Boolean) {
        repo.setNotifyOnSuccess(enabled)
    }

    fun setThemeMode(mode: ThemeMode) {
        repo.setThemeMode(mode)
    }

    fun clearDiagnostics() {
        processor.clearDiagnostics()
    }

    fun saveRule(rule: ForwardRuleEntity) {
        viewModelScope.launch {
            repo.saveRule(rule)
            showMessage(if (rule.id == 0L) "새 필터 규칙이 추가되었습니다." else "필터 규칙이 수정되었습니다.")
        }
    }

    fun toggleRule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repo.setRuleEnabled(ruleId, enabled)
        }
    }

    fun duplicateRule(rule: ForwardRuleEntity) {
        viewModelScope.launch {
            repo.saveRule(
                rule.copy(
                    id = 0L,
                    name = "${rule.name} (복사본)",
                    enabled = false
                )
            )
            showMessage("규칙이 복사되었습니다.")
        }
    }

    fun deleteRule(rule: ForwardRuleEntity) {
        viewModelScope.launch {
            repo.deleteRule(rule)
            showMessage("규칙이 삭제되었습니다.")
        }
    }

    fun retryLog(logId: Long) {
        viewModelScope.launch {
            val ok = forwarder.retryLog(logId)
            showMessage(if (ok) "재전송을 요청했습니다." else "재전송할 내역을 찾지 못했습니다.")
        }
    }

    fun retryAllFailed() {
        viewModelScope.launch {
            val count = forwarder.retryAllFailedLogs()
            showMessage(
                if (count > 0) "실패 내역 ${count}건 일괄 재전송을 시작했습니다."
                else "재전송할 실패 내역이 없습니다."
            )
        }
    }

    fun acknowledgeAllFailures() {
        viewModelScope.launch {
            repo.acknowledgeAllFailures()
            showMessage("미확인 실패 알림 배지를 확인 처리했습니다.")
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch {
            repo.deleteLogById(logId)
            showMessage("내역이 삭제되었습니다.")
        }
    }

    fun deleteLogsByStatus(status: ForwardStatus) {
        viewModelScope.launch {
            repo.deleteLogsByStatus(status)
            showMessage("${status.label} 내역을 비웠습니다.")
        }
    }

    fun deleteAllLogs() {
        viewModelScope.launch {
            repo.deleteAllLogs()
            showMessage("전체 전달 내역을 삭제했습니다.")
        }
    }

    fun showMessage(message: String) {
        snackbarMessage.value = message
    }

    fun clearMessage() {
        snackbarMessage.value = null
    }

    private data class CountsSnapshot(
        val todaySuccess: Int,
        val todayFailure: Int,
        val totalFailure: Int,
        val unacknowledgedFailure: Int
    )

    private data class ServiceDiagPrefs(
        val running: Boolean,
        val diagnostics: List<DiagnosticEvent>,
        val notifySuccess: Boolean,
        val themeMode: ThemeMode
    )

    private data class UiControlsSnapshot(
        val tab: MainTab,
        val filter: HistoryFilter,
        val query: String,
        val perms: PermissionStatusSnapshot,
        val sims: List<SimSlotInfo>,
        val message: String?
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
