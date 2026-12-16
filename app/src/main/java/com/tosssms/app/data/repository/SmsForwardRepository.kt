package com.tosssms.app.data.repository

import com.tosssms.app.data.local.ForwardLogDao
import com.tosssms.app.data.local.ForwardLogEntity
import com.tosssms.app.data.local.ForwardRuleDao
import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.data.model.ForwardStatus
import com.tosssms.app.data.model.ThemeMode
import com.tosssms.app.data.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class SmsForwardRepository(
    private val ruleDao: ForwardRuleDao,
    private val logDao: ForwardLogDao,
    private val preferences: AppPreferences
) {
    val masterEnabled: StateFlow<Boolean> = preferences.masterEnabled
    val notifyOnFailure: StateFlow<Boolean> = preferences.notifyOnFailure
    val notifyOnSuccess: StateFlow<Boolean> = preferences.notifyOnSuccess
    val themeMode: StateFlow<ThemeMode> = preferences.themeMode

    fun isMasterEnabled(): Boolean = preferences.isMasterEnabled()
    fun setMasterEnabled(enabled: Boolean) = preferences.setMasterEnabled(enabled)

    fun isNotifyOnFailure(): Boolean = preferences.isNotifyOnFailure()
    fun setNotifyOnFailure(enabled: Boolean) = preferences.setNotifyOnFailure(enabled)

    fun isNotifyOnSuccess(): Boolean = preferences.isNotifyOnSuccess()
    fun setNotifyOnSuccess(enabled: Boolean) = preferences.setNotifyOnSuccess(enabled)

    fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    fun getLastProcessedSmsId(): Long = preferences.getLastProcessedSmsId()
    fun setLastProcessedSmsId(id: Long) = preferences.setLastProcessedSmsId(id)

    fun getLastProcessedMmsId(): Long = preferences.getLastProcessedMmsId()
    fun setLastProcessedMmsId(id: Long) = preferences.setLastProcessedMmsId(id)

    fun observeAllRules(): Flow<List<ForwardRuleEntity>> = ruleDao.observeAllRules()
    fun observeEnabledRuleCount(): Flow<Int> = ruleDao.observeEnabledRuleCount()
    suspend fun getEnabledRules(): List<ForwardRuleEntity> = ruleDao.getEnabledRules()
    suspend fun saveRule(rule: ForwardRuleEntity): Long {
        val now = System.currentTimeMillis()
        return if (rule.id == 0L) {
            ruleDao.insertRule(rule.copy(createdAt = now, updatedAt = now))
        } else {
            val updated = rule.copy(updatedAt = now)
            ruleDao.updateRule(updated)
            updated.id
        }
    }

    suspend fun setRuleEnabled(id: Long, enabled: Boolean) = ruleDao.setRuleEnabled(id, enabled)
    suspend fun deleteRule(rule: ForwardRuleEntity) = ruleDao.deleteRule(rule)

    fun observeAllLogs(): Flow<List<ForwardLogEntity>> = logDao.observeAllLogs()
    fun observeTotalFailureCount(): Flow<Int> = logDao.observeTotalFailureCount()
    fun observeUnacknowledgedFailureCount(): Flow<Int> = logDao.observeUnacknowledgedFailureCount()
    fun observeSuccessCountSince(sinceMillis: Long): Flow<Int> = logDao.observeSuccessCountSince(sinceMillis)
    fun observeFailureCountSince(sinceMillis: Long): Flow<Int> = logDao.observeFailureCountSince(sinceMillis)

    suspend fun getLogById(id: Long): ForwardLogEntity? = logDao.getLogById(id)
    suspend fun getAllFailedLogs(): List<ForwardLogEntity> = logDao.getAllFailedLogs()
    suspend fun getAllLogsSnapshot(): List<ForwardLogEntity> = logDao.getAllLogsSnapshot()

    suspend fun insertLog(log: ForwardLogEntity): Long = logDao.insertLog(log)
    suspend fun updateLog(log: ForwardLogEntity) = logDao.updateLog(log)

    suspend fun recordPartResult(
        logId: Long,
        succeeded: Boolean,
        errorCode: Int?,
        errorMessage: String?
    ): ForwardLogEntity? = logDao.recordPartResult(logId, succeeded, errorCode, errorMessage)

    suspend fun acknowledgeAllFailures() = logDao.acknowledgeAllFailures()
    suspend fun deleteLogById(id: Long) = logDao.deleteLogById(id)
    suspend fun deleteLogsByStatus(status: ForwardStatus) = logDao.deleteLogsByStatus(status)
    suspend fun deleteAllLogs() = logDao.deleteAllLogs()
}
