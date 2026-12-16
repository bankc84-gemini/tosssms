package com.tosssms.app.sms

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.tosssms.app.MainActivity
import com.tosssms.app.TossSmsApplication
import com.tosssms.app.data.local.ForwardRuleEntity
import com.tosssms.app.domain.MessageSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.nio.charset.Charset

/**
 * 삼성 One UI 백그라운드 제한을 방지하고 SMS · LMS · MMS 텍스트를 실시간으로 감지하는 포그라운드 서비스.
 */
class SmsMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var smsObserver: ContentObserver? = null
    private var mmsObserver: ContentObserver? = null
    private var mmsCheckJob: Job? = null
    private var smsCheckJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        ensureMonitorChannel()
        startForegroundSafely()
        _isRunning.value = true

        serviceScope.launch {
            initializeBaselineIds()
            registerObservers()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundSafely()
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        smsObserver?.let { runCatching { contentResolver.unregisterContentObserver(it) } }
        mmsObserver?.let { runCatching { contentResolver.unregisterContentObserver(it) } }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafely() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle("TossSMS 감시 중")
            .setContentText("SMS · LMS · MMS 수신을 실시간으로 확인하고 있습니다.")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun ensureMonitorChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_MONITOR) }
        if (manager.getNotificationChannel(CHANNEL_MONITOR) != null) return
        val channel = NotificationChannel(
            CHANNEL_MONITOR,
            "SMS/LMS 수신 감시 서비스",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "백그라운드에서 SMS 및 LMS(장문) 문자를 놓치지 않고 감지하기 위한 상시 상태 표시입니다."
            lockscreenVisibility = Notification.VISIBILITY_SECRET
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun registerObservers() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        val handler = Handler(Looper.getMainLooper())

        val newSmsObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                scheduleSmsScan()
            }
        }
        val newMmsObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                scheduleMmsScan()
            }
        }

        runCatching {
            contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, newSmsObserver)
            smsObserver = newSmsObserver
        }
        runCatching {
            contentResolver.registerContentObserver(Telephony.Mms.CONTENT_URI, true, newMmsObserver)
            mmsObserver = newMmsObserver
        }
    }

    private fun initializeBaselineIds() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        val repo = (application as TossSmsApplication).container.repository
        if (repo.getLastProcessedSmsId() < 0L) {
            val maxSmsId = queryMaxId(Telephony.Sms.Inbox.CONTENT_URI)
            repo.setLastProcessedSmsId(maxSmsId)
        }
        if (repo.getLastProcessedMmsId() < 0L) {
            val maxMmsId = queryMaxId(Telephony.Mms.Inbox.CONTENT_URI)
            repo.setLastProcessedMmsId(maxMmsId)
        }
    }

    private fun queryMaxId(uri: Uri): Long {
        return runCatching {
            contentResolver.query(uri, arrayOf("_id"), null, null, "_id DESC LIMIT 1")?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun scheduleSmsScan() {
        smsCheckJob?.cancel()
        smsCheckJob = serviceScope.launch {
            // SMS_RECEIVED 브로드캐스트가 먼저 처리할 수 있도록 짧게 대기
            delay(450L)
            scanNewSms()
        }
    }

    private fun scheduleMmsScan() {
        mmsCheckJob?.cancel()
        mmsCheckJob = serviceScope.launch {
            // LMS/MMS는 PDU 행 생성 직후 addr/part가 커밋되는 경우가 있어 약간 대기
            delay(800L)
            scanNewMms(allowRetry = true)
        }
    }

    private suspend fun scanNewSms() {
        val app = application as TossSmsApplication
        val repo = app.container.repository
        val lastId = repo.getLastProcessedSmsId().coerceAtLeast(0L)

        runCatching {
            contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                null,
                "_id > ?",
                arrayOf(lastId.toString()),
                "_id ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex("_id")
                val addrIdx = cursor.getColumnIndex("address")
                val bodyIdx = cursor.getColumnIndex("body")
                val subIdx = cursor.getColumnIndex("sub_id")
                val simIdx = cursor.getColumnIndex("sim_id")

                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val sender = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val rawSub = if (subIdx >= 0) cursor.getInt(subIdx) else ForwardRuleEntity.SUBSCRIPTION_AUTO
                    val subId = if (normalizeSubId(rawSub) != ForwardRuleEntity.SUBSCRIPTION_AUTO) {
                        rawSub
                    } else if (simIdx >= 0) {
                        cursor.getInt(simIdx)
                    } else {
                        ForwardRuleEntity.SUBSCRIPTION_AUTO
                    }

                    repo.setLastProcessedSmsId(id)
                    if (body.isNotBlank()) {
                        app.container.incomingProcessor.processIncomingMessage(
                            source = MessageSource.SMS_OBSERVER,
                            sender = sender,
                            body = body,
                            subscriptionId = normalizeSubId(subId)
                        )
                    }
                }
            }
        }
    }

    private suspend fun scanNewMms(allowRetry: Boolean) {
        val app = application as TossSmsApplication
        val repo = app.container.repository
        val lastId = repo.getLastProcessedMmsId().coerceAtLeast(0L)
        var pendingPartsFound = false

        runCatching {
            contentResolver.query(
                Telephony.Mms.Inbox.CONTENT_URI,
                null,
                "_id > ?",
                arrayOf(lastId.toString()),
                "_id ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex("_id")
                val subIdx = cursor.getColumnIndex("sub_id")
                val simIdx = cursor.getColumnIndex("sim_id")

                while (cursor.moveToNext()) {
                    val mmsId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val rawSub = if (subIdx >= 0) cursor.getInt(subIdx) else ForwardRuleEntity.SUBSCRIPTION_AUTO
                    val subId = if (normalizeSubId(rawSub) != ForwardRuleEntity.SUBSCRIPTION_AUTO) {
                        rawSub
                    } else if (simIdx >= 0) {
                        cursor.getInt(simIdx)
                    } else {
                        ForwardRuleEntity.SUBSCRIPTION_AUTO
                    }

                    val sender = readMmsSender(mmsId)
                    val (body, hasAnyParts) = readMmsTextBody(mmsId)

                    if (!hasAnyParts && allowRetry) {
                        pendingPartsFound = true
                        break
                    }

                    repo.setLastProcessedMmsId(mmsId)
                    if (body.isNotBlank()) {
                        app.container.incomingProcessor.processIncomingMessage(
                            source = MessageSource.LMS_MMS_OBSERVER,
                            sender = sender,
                            body = body,
                            subscriptionId = normalizeSubId(subId)
                        )
                    }
                }
            }
        }

        if (pendingPartsFound && allowRetry) {
            delay(1500L)
            scanNewMms(allowRetry = false)
        }
    }

    private fun readMmsSender(mmsId: Long): String {
        val addrUri = Uri.parse("content://mms/$mmsId/addr")
        return runCatching {
            contentResolver.query(
                addrUri,
                arrayOf("address", "type"),
                "type = 137",
                null,
                null
            )?.use { cursor ->
                val addrIdx = cursor.getColumnIndex("address")
                while (cursor.moveToNext()) {
                    val addr = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                    if (addr.isNotBlank() && addr != "insert-address-token") {
                        return@runCatching addr
                    }
                }
                ""
            } ?: ""
        }.getOrDefault("")
    }

    private fun readMmsTextBody(mmsId: Long): Pair<String, Boolean> {
        val partUri = Uri.parse("content://mms/part")
        val sb = StringBuilder()
        var hasAnyParts = false

        runCatching {
            contentResolver.query(
                partUri,
                arrayOf("_id", "ct", "text", "_data", "chset"),
                "mid = ?",
                arrayOf(mmsId.toString()),
                "_id ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex("_id")
                val ctIdx = cursor.getColumnIndex("ct")
                val textIdx = cursor.getColumnIndex("text")
                val dataIdx = cursor.getColumnIndex("_data")
                val chsetIdx = cursor.getColumnIndex("chset")

                while (cursor.moveToNext()) {
                    hasAnyParts = true
                    val ct = if (ctIdx >= 0) cursor.getString(ctIdx).orEmpty() else ""
                    if (!ct.equals("text/plain", ignoreCase = true)) continue

                    val partId = if (idIdx >= 0) cursor.getLong(idIdx) else -1L
                    val dataPath = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                    val charsetCode = if (chsetIdx >= 0) cursor.getInt(chsetIdx) else 106

                    val chunk = if (!dataPath.isNullOrBlank() && partId > 0L) {
                        readPartData(partId, charsetCode)
                    } else {
                        if (textIdx >= 0) cursor.getString(textIdx).orEmpty() else ""
                    }
                    if (chunk.isNotBlank()) {
                        if (sb.isNotEmpty()) sb.append('\n')
                        sb.append(chunk)
                    }
                }
            }
        }
        return sb.toString() to hasAnyParts
    }

    private fun readPartData(partId: Long, mibCharset: Int): String {
        val charset = when (mibCharset) {
            38, 2026 -> runCatching { Charset.forName("EUC-KR") }.getOrDefault(Charsets.UTF_8)
            else -> Charsets.UTF_8
        }
        return runCatching {
            contentResolver.openInputStream(Uri.parse("content://mms/part/$partId"))?.use { input ->
                input.bufferedReader(charset).readText()
            }.orEmpty()
        }.getOrDefault("")
    }

    private fun normalizeSubId(subId: Int): Int {
        return if (subId > 0 && subId != Int.MAX_VALUE) subId else ForwardRuleEntity.SUBSCRIPTION_AUTO
    }

    companion object {
        private const val LEGACY_CHANNEL_MONITOR = "sms_monitor_service"
        private const val CHANNEL_MONITOR = "sms_monitor_service_secret"
        private const val NOTIFICATION_ID = 40001
        private const val ACTION_STOP = "com.tosssms.app.ACTION_STOP_MONITOR"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun startIfPermitted(context: Context) {
            val app = context.applicationContext as? TossSmsApplication ?: return
            if (!app.container.repository.isMasterEnabled()) return
            val hasReadSms = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED
            val hasReceiveSms = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECEIVE_SMS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasReadSms && !hasReceiveSms) return

            val intent = Intent(context, SmsMonitorService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SmsMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
