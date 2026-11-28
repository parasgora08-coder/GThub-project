package com.paras.contactbook.core.telecom

import android.telecom.Call
import android.telecom.InCallService

class NexusInCallService : InCallService() {
    override fun onCreate() {
        super.onCreate()
        CallManager.inCallService = this
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(this, call)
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