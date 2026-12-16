package com.tosssms.app

import android.app.Application
import com.tosssms.app.data.local.AppDatabase
import com.tosssms.app.data.preferences.AppPreferences
import com.tosssms.app.data.repository.SmsForwardRepository
import com.tosssms.app.domain.IncomingMessageProcessor
import com.tosssms.app.sms.NotificationHelper
import com.tosssms.app.sms.SmsForwarder

class AppContainer(application: Application) {
    private val database: AppDatabase = AppDatabase.getInstance(application)
    private val preferences: AppPreferences = AppPreferences(application)

    val notificationHelper: NotificationHelper = NotificationHelper(application).apply {
        ensureChannel()
    }

    val repository: SmsForwardRepository = SmsForwardRepository(
        ruleDao = database.ruleDao(),
        logDao = database.logDao(),
        preferences = preferences
    )

    val smsForwarder: SmsForwarder = SmsForwarder(
        context = application,
        repository = repository,
        notificationHelper = notificationHelper
    )

    val incomingProcessor: IncomingMessageProcessor = IncomingMessageProcessor(
        repository = repository,
        smsForwarder = smsForwarder
    )
}

class TossSmsApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
