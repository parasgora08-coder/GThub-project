package com.paras.contactbook.core.telecom

import android.content.Intent
import android.os.IBinder
import android.telecom.Call
import android.telecom.InCallService
import com.paras.contactbook.MainActivity

class NexusInCallService : InCallService() {

    override fun onCreate() {
        super.onCreate()
        CallManager.inCallService = this
    }

    override fun onBind(intent: Intent?): IBinder? {
        CallManager.inCallService = this
        return super.onBind(intent)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.inCallService = this
        CallManager.onCallAdded(this, call)

        // Bring MainActivity to the front immediately for outgoing calls as well as incoming calls
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
        }
        runCatching { startActivity(launchIntent) }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.onCallRemoved(this, call)
    }

    override fun onDestroy() {
        CallManager.clearAllCallState()
        CallManager.inCallService = null
        super.onDestroy()
    }
}