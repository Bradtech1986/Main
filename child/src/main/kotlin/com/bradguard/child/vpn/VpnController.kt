package com.bradguard.child.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService

/** Thin wrapper around [BlackHoleVpnService] used by both the setup UI and the local HTTP server's /kill and /restore handlers. */
object VpnController {

    /** Returns a consent [Intent] to launch if the user hasn't granted VPN permission yet, null if already granted. */
    fun prepareIntent(context: Context): Intent? = VpnService.prepare(context)

    fun kill(context: Context) {
        val intent = Intent(context, BlackHoleVpnService::class.java).setAction(BlackHoleVpnService.ACTION_START)
        context.startService(intent)
    }

    fun restore(context: Context) {
        val intent = Intent(context, BlackHoleVpnService::class.java).setAction(BlackHoleVpnService.ACTION_STOP)
        context.startService(intent)
    }
}
