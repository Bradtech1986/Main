package com.bradguard.child

import android.app.Application
import com.bradguard.child.service.KeepAliveWorker

class BradGuardChildApp : Application() {

    val graph: AppGraph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        KeepAliveWorker.schedule(this)
    }
}
