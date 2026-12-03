package com.cashflow.app

import android.app.Application
import com.cashflow.app.data.Repo
import com.cashflow.app.work.Notifier
import com.cashflow.app.work.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CashFlowApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
        Scheduler.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val repo = Repo.get(this@CashFlowApp)
            repo.seedIfEmpty()
            repo.processRecurring()
        }
    }
}
