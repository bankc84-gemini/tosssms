package com.tosssms.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.telephony.SubscriptionManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class PermissionStatusSnapshot(
    val receiveSmsGranted: Boolean,
    val sendSmsGranted: Boolean,
    val readSmsGranted: Boolean,
    val readPhoneStateGranted: Boolean,
    val postNotificationsGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val notificationListenerEnabled: Boolean
) {
    val allCoreGranted: Boolean
        get() = receiveSmsGranted && sendSmsGranted && readSmsGranted
}

data class SimSlotInfo(
    val subscriptionId: Int,
    val displayName: String,
    val carrierName: String,
    val slotIndex: Int
)

object PermissionHelper {

    fun requiredRuntimePermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    fun inspectStatus(context: Context): PermissionStatusSnapshot {
        val powerManager = context.getSystemService(PowerManager::class.java)
        val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
        val listenerEnabled = NotificationManagerCompat
            .getEnabledListenerPackages(context)
            .contains(context.packageName)

        return PermissionStatusSnapshot(
            receiveSmsGranted = isGranted(context, Manifest.permission.RECEIVE_SMS),
            sendSmsGranted = isGranted(context, Manifest.permission.SEND_SMS),
            readSmsGranted = isGranted(context, Manifest.permission.READ_SMS),
            readPhoneStateGranted = isGranted(context, Manifest.permission.READ_PHONE_STATE),
            postNotificationsGranted = notifGranted,
            ignoringBatteryOptimizations = ignoringBattery,
            notificationListenerEnabled = listenerEnabled
        )
    }

    @SuppressLint("MissingPermission")
    fun getActiveSims(context: Context): List<SimSlotInfo> {
        if (!isGranted(context, Manifest.permission.READ_PHONE_STATE)) return emptyList()
        val subManager = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
        val activeList = runCatching { subManager.activeSubscriptionInfoList }.getOrNull() ?: return emptyList()
        return activeList
            .sortedBy { it.simSlotIndex }
            .map { info ->
                val rawName = info.displayName?.toString().orEmpty().trim()
                val slotPrefix = "SIM ${info.simSlotIndex + 1}"
                val label = if (rawName.isNotEmpty() && !rawName.equals(slotPrefix, ignoreCase = true)) {
                    "$slotPrefix · $rawName"
                } else {
                    slotPrefix
                }
                SimSlotInfo(
                    subscriptionId = info.subscriptionId,
                    displayName = label,
                    carrierName = info.carrierName?.toString().orEmpty(),
                    slotIndex = info.simSlotIndex
                )
            }
    }

    fun createAppSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createNotificationListenerSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    @SuppressLint("BatteryLife")
    fun createBatteryOptimizationIntent(context: Context): Intent {
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    private fun isGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}
