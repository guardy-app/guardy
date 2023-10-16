package com.guardy.guardyapp.ui.maps

import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.os.Handler
import android.provider.CallLog
import android.util.Log
import com.guardy.guardyapp.LocationService
import com.guardy.guardyapp.model.EVENT
import com.guardy.guardyapp.model.UserLiveDataEvent

class CallLogObserver(
    handler: Handler,
    private val context: Context,
    private val locationService: LocationService
) : ContentObserver(handler) {

    override fun onChange(selfChange: Boolean) {
        super.onChange(selfChange)
        // Define your projection
        val projection = arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.CACHED_NAME)
        // Query the call log database for new entries
        val cursor = context.contentResolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, CallLog.Calls.DATE + " DESC")
        // Assume you have a method to process the cursor and get the call details
        val callDetails = processCursor(cursor)
        if (callDetails != null) {
            val callEvent = UserLiveDataEvent(EVENT.CALL, callDetails.second)
            locationService.newCall(callDetails.first, callEvent)
        }

    }

    private fun processCursor(cursor: Cursor?): Pair<Long, String>? {
        // Check if cursor is not null and has at least one entry
        if (cursor != null && cursor.moveToFirst()) {
            // Get the column indices
            val numberIndex = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val typeIndex = cursor.getColumnIndex(CallLog.Calls.TYPE)
            val dateIndex = cursor.getColumnIndex(CallLog.Calls.DATE)
            val durationIndex = cursor.getColumnIndex(CallLog.Calls.DURATION)
            val cachedNameIndex = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)

            Log.d("CallLogObserver", "indexes: $numberIndex, $typeIndex, $dateIndex, $durationIndex, $cachedNameIndex")

            // Retrieve the values from the cursor
            val number = cursor.getString(numberIndex)

            val type = when(typeIndex) {
                CallLog.Calls.INCOMING_TYPE -> "Entrante"
                CallLog.Calls.OUTGOING_TYPE -> "Saliente"
                CallLog.Calls.MISSED_TYPE -> "Perdida"
                CallLog.Calls.BLOCKED_TYPE -> "Bloqueada"
                CallLog.Calls.VOICEMAIL_TYPE -> "Buzón de voz"
                CallLog.Calls.ANSWERED_EXTERNALLY_TYPE -> "Respondido Externamente"
                else -> {"Desconocido"}
            }

            val date = cursor.getLong(dateIndex)  // Call date in milliseconds since epoch
            val duration = cursor.getLong(durationIndex)  // Call duration in seconds
            val cachedName = cursor.getString(cachedNameIndex)  // Name of the contact, if exists

            // Close the cursor when done
            cursor.close()

            // Format the details into a string (or however you want to represent the call details)
            val details =  buildString {
                append("Número: $number, ")
                append("Tipo: $type, ")
                append("Duración: ${duration}s")
                if (cachedName != null) {
                    append(", Nombre: $cachedName")
                }
            }

            // Format the details into a string (or however you want to represent the call details)
            return Pair(date, details)

        } else {
            return null
        }
    }




}
