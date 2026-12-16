package com.tosssms.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.tosssms.app.data.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 전역 마스터 스위치 및 앱 설정 저장소.
 */
class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _masterEnabled = MutableStateFlow(prefs.getBoolean(KEY_MASTER_ENABLED, true))
    val masterEnabled: StateFlow<Boolean> = _masterEnabled.asStateFlow()

    private val _notifyOnFailure = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY_ON_FAILURE, true))
    val notifyOnFailure: StateFlow<Boolean> = _notifyOnFailure.asStateFlow()

    private val _notifyOnSuccess = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY_ON_SUCCESS, true))
    val notifyOnSuccess: StateFlow<Boolean> = _notifyOnSuccess.asStateFlow()

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun isMasterEnabled(): Boolean = prefs.getBoolean(KEY_MASTER_ENABLED, true)

    fun setMasterEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MASTER_ENABLED, enabled).apply()
        _masterEnabled.value = enabled
    }

    fun isNotifyOnFailure(): Boolean = prefs.getBoolean(KEY_NOTIFY_ON_FAILURE, true)

    fun setNotifyOnFailure(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_ON_FAILURE, enabled).apply()
        _notifyOnFailure.value = enabled
    }

    fun isNotifyOnSuccess(): Boolean = prefs.getBoolean(KEY_NOTIFY_ON_SUCCESS, true)

    fun setNotifyOnSuccess(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFY_ON_SUCCESS, enabled).apply()
        _notifyOnSuccess.value = enabled
    }

    fun getThemeMode(): ThemeMode = readThemeMode()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    private fun readThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.LIGHT.name) }
            .getOrDefault(ThemeMode.LIGHT)
    }

    fun getLastProcessedSmsId(): Long = prefs.getLong(KEY_LAST_SMS_ID, -1L)

    fun setLastProcessedSmsId(id: Long) {
        prefs.edit().putLong(KEY_LAST_SMS_ID, id).apply()
    }

    fun getLastProcessedMmsId(): Long = prefs.getLong(KEY_LAST_MMS_ID, -1L)

    fun setLastProcessedMmsId(id: Long) {
        prefs.edit().putLong(KEY_LAST_MMS_ID, id).apply()
    }

    companion object {
        private const val PREFS_NAME = "tosssms_prefs"
        private const val KEY_MASTER_ENABLED = "master_enabled"
        private const val KEY_NOTIFY_ON_FAILURE = "notify_on_failure"
        private const val KEY_NOTIFY_ON_SUCCESS = "notify_on_success"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_SMS_ID = "last_processed_sms_id"
        private const val KEY_LAST_MMS_ID = "last_processed_mms_id"
    }
}
