package com.bradguard.parent

import android.app.Application
import com.bradguard.parent.service.KeepAliveWorker

class BradGuardParentApp : Application() {

    val graph: AppGraph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        KeepAliveWorker.schedule(this)
    }
}
