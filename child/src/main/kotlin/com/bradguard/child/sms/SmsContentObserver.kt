package com.bradguard.child.sms

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.provider.Telephony
import com.bradguard.child.AppGraph
import com.bradguard.child.util.ContactResolver
import com.bradguard.common.MessageDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The default SMS app is the only app Android lets *send* messages, so
 * BradGuard Child can't hook the send path directly. Instead this watches
 * the SMS content provider for newly written MESSAGE_TYPE_SENT rows, which
 * the platform's default messaging app writes after a text goes out.
 */
class SmsContentObserver(
    private val context: Context,
    private val graph: AppGraph,
    handler: Handler,
) : ContentObserver(handler) {

    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onChange(selfChange: Boolean) {
        scope.launch { pollNewSentMessages() }
    }

    private suspend fun pollNewSentMessages() {
        val lastSeenId = graph.settingsStore.lastSentSmsId()
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        val selection = "${Telephony.Sms.TYPE} = ? AND ${Telephony.Sms._ID} > ?"
        val selectionArgs = arrayOf(Telephony.Sms.MESSAGE_TYPE_SENT.toString(), lastSeenId.toString())

        var maxId = lastSeenId
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${Telephony.Sms._ID} ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
            val addressIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val address = cursor.getString(addressIdx) ?: "unknown"
                val body = cursor.getString(bodyIdx) ?: ""
                val date = cursor.getLong(dateIdx)

                val contact = ContactResolver.resolve(context, address)
                graph.messageRepository.recordSms(
                    contact = contact,
                    body = body,
                    direction = MessageDirection.OUTGOING,
                    timestampMillis = date,
                )
                if (id > maxId) maxId = id
            }
        }

        if (maxId > lastSeenId) {
            graph.settingsStore.setLastSentSmsId(maxId)
        }
    }
}
