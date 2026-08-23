package com.bradguard.child.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.bradguard.child.BradGuardChildApp
import com.bradguard.child.util.ContactResolver
import com.bradguard.common.MessageDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Captures incoming SMS in real time. Outgoing SMS is captured separately by [SmsContentObserver]. */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.first().originatingAddress ?: "unknown"
        val body = messages.joinToString(separator = "") { it.messageBody ?: "" }
        val timestamp = messages.first().timestampMillis

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val graph = (appContext as BradGuardChildApp).graph
                val contact = ContactResolver.resolve(appContext, sender)
                graph.messageRepository.recordSms(
                    contact = contact,
                    body = body,
                    direction = MessageDirection.INCOMING,
                    timestampMillis = timestamp,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
