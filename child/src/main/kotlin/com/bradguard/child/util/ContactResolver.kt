package com.bradguard.child.util

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

object ContactResolver {
    /** Resolves a phone number to a saved contact display name, falling back to the raw number. */
    fun resolve(context: Context, phoneNumber: String): String {
        if (phoneNumber.isBlank()) return phoneNumber
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber),
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else null
            } ?: phoneNumber
        } catch (_: SecurityException) {
            phoneNumber
        } catch (_: Exception) {
            phoneNumber
        }
    }
}
