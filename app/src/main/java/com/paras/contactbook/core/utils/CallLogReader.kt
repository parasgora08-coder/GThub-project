package com.paras.contactbook.core.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CallDirection {
    INCOMING, OUTGOING, MISSED, REJECTED
}

data class CallLogItem(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val direction: CallDirection,
    val timestamp: Long,
    val durationSec: Long
) {
    val isMissed: Boolean
        get() = direction == CallDirection.MISSED

    fun isToday(): Boolean {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestamp }
        return now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    }

    fun isYesterday(): Boolean {
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val target = Calendar.getInstance().apply { timeInMillis = timestamp }
        return yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    }

    fun isThisMonth(): Boolean {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestamp }
        return now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                now.get(Calendar.MONTH) == target.get(Calendar.MONTH)
    }

    fun dateHeaderLabel(): String = when {
        isToday() -> "Today"
        isYesterday() -> "Yesterday"
        else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }

    fun formattedTimeOnly(): String =
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))

    fun formattedDateAndTime(): String = when {
        isToday() -> "Today, ${formattedTimeOnly()}"
        isYesterday() -> "Yesterday, ${formattedTimeOnly()}"
        else -> SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))
    }

    fun formattedDuration(): String = when {
        direction == CallDirection.MISSED -> "Missed Call"
        direction == CallDirection.REJECTED -> "Declined"
        durationSec <= 0L -> "0s"
        durationSec < 60L -> "${durationSec}s"
        else -> "${durationSec / 60}m${durationSec % 60}s"
    }
}

object CallLogReader {

    fun hasCallLogPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun fetchRecentCalls(context: Context, limit: Int = 250): List<CallLogItem> =
        withContext(Dispatchers.IO) {
            if (!hasCallLogPermission(context)) return@withContext emptyList()

            val items = mutableListOf<CallLogItem>()
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            )

            runCatching {
                context.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${CallLog.Calls.DATE} DESC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
                    val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                    val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                    val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                    val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                    val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)

                    while (cursor.moveToNext() && items.size < limit) {
                        val id = cursor.getLong(idIdx)
                        val number = cursor.getString(numIdx)?.trim().orEmpty().ifBlank { "Unknown" }
                        val cachedName = cursor.getString(nameIdx)?.trim()?.takeIf { it.isNotBlank() }
                        val type = cursor.getInt(typeIdx)
                        val date = cursor.getLong(dateIdx)
                        val duration = cursor.getLong(durIdx)

                        val direction = when (type) {
                            CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                            CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                            CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                            CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                            else -> CallDirection.INCOMING
                        }

                        items.add(
                            CallLogItem(
                                id = id,
                                number = number,
                                cachedName = cachedName,
                                direction = direction,
                                timestamp = date,
                                durationSec = duration
                            )
                        )
                    }
                }
            }
            items
        }
}