package com.paras.contactbook.core.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.paras.contactbook.MainActivity
import com.paras.contactbook.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActiveCallUiState(
    val number: String = "",
    val callerName: String? = null,
    val state: Int = Call.STATE_DISCONNECTED,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false,
    val isRecording: Boolean = false,
    val isVideoActive: Boolean = false,
    val connectTimeMillis: Long = 0L
)

object CallManager {
    private var currentCall: Call? = null
    internal var inCallService: NexusInCallService? = null
    private var appContext: Context? = null
    private var recorder: MediaRecorder? = null
    private var currentRecordingPath: String? = null
    private var resolvedNameCache: String? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _callState = MutableStateFlow<ActiveCallUiState?>(null)
    val callState: StateFlow<ActiveCallUiState?> = _callState.asStateFlow()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (state == Call.STATE_DISCONNECTED) {
                clearAllCallState()
            } else {
                if (state == Call.STATE_SELECT_PHONE_ACCOUNT) {
                    autoSelectSimIfNeeded(call)
                }
                syncState(call)
            }
        }
    }

    fun onCallAdded(context: Context, call: Call) {
        appContext = context.applicationContext
        currentCall?.unregisterCallback(callback)
        currentCall = call
        resolvedNameCache = null
        call.registerCallback(callback)

        if (call.state == Call.STATE_SELECT_PHONE_ACCOUNT) {
            autoSelectSimIfNeeded(call)
        }

        val rawNumber = call.details?.handle?.schemeSpecificPart.orEmpty().ifBlank { "Unknown" }
        val isIncoming = call.state == Call.STATE_RINGING
        val deviceLockedOrAsleep = isDeviceLockedOrScreenOff(context)

        syncState(call)

        scope.launch {
            val digits = rawNumber.filter { it.isDigit() }.takeLast(10)
            val matched = if (digits.isNotEmpty()) {
                AppDatabase.getInstance(context).contactDao().getAllContactsOnce().firstOrNull {
                    it.primaryPhone.filter { ch -> ch.isDigit() }.endsWith(digits)
                }
            } else null

            resolvedNameCache = matched?.fullName
            if (currentCall != null) {
                _callState.value = _callState.value?.copy(callerName = resolvedNameCache)
                refreshNotification(context)
            }
        }

        if (isIncoming) {
            CallNotificationHelper.showIncomingCallNotification(
                context = context,
                displayName = rawNumber,
                useFullScreenWake = deviceLockedOrAsleep
            )
            if (deviceLockedOrAsleep) {
                launchCallActivity(context)
            }
        } else {
            launchCallActivity(context)
        }
    }

    @SuppressLint("MissingPermission")
    private fun autoSelectSimIfNeeded(call: Call) {
        val ctx = inCallService ?: appContext ?: return
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        runCatching {
            val telecom = ctx.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val firstAccount = telecom.callCapablePhoneAccounts.firstOrNull()
            if (firstAccount != null) {
                call.phoneAccountSelected(firstAccount, false)
            }
        }
    }

    fun onCallRemoved(context: Context, call: Call) {
        appContext = context.applicationContext
        call.unregisterCallback(callback)
        if (currentCall == call || currentCall == null) {
            clearAllCallState()
        }
    }

    fun clearAllCallState() {
        val ctx = inCallService ?: appContext
        if (ctx != null) {
            stopRecordingInternal(ctx, silent = true)
            CallNotificationHelper.cancelNotification(ctx)
        }
        currentCall = null
        resolvedNameCache = null
        _callState.value = null
    }

    private fun isDeviceLockedOrScreenOff(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return !powerManager.isInteractive || keyguardManager.isKeyguardLocked
    }

    private fun launchCallActivity(context: Context) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        runCatching { context.startActivity(launchIntent) }
    }

    private fun syncState(call: Call) {
        val state = call.state
        if (state == Call.STATE_DISCONNECTED) {
            clearAllCallState()
            return
        }
        val handleNumber = call.details?.handle?.schemeSpecificPart.orEmpty()
        val prev = _callState.value
        _callState.value = ActiveCallUiState(
            number = handleNumber.ifBlank { "Unknown" },
            callerName = resolvedNameCache ?: prev?.callerName,
            state = state,
            isMuted = prev?.isMuted ?: false,
            isSpeakerOn = prev?.isSpeakerOn ?: false,
            isOnHold = state == Call.STATE_HOLDING,
            isRecording = prev?.isRecording ?: false,
            isVideoActive = VideoProfile.isVideo(call.details?.videoState ?: VideoProfile.STATE_AUDIO_ONLY),
            connectTimeMillis = if (state == Call.STATE_ACTIVE && (prev?.connectTimeMillis ?: 0L) == 0L) {
                System.currentTimeMillis()
            } else {
                prev?.connectTimeMillis ?: 0L
            }
        )
        (inCallService ?: appContext)?.let { refreshNotification(it) }
    }

    private fun refreshNotification(context: Context) {
        val current = _callState.value ?: run {
            CallNotificationHelper.cancelNotification(context)
            return
        }
        val displayName = current.callerName ?: current.number
        if (current.state == Call.STATE_RINGING) {
            CallNotificationHelper.showIncomingCallNotification(
                context = context,
                displayName = displayName,
                useFullScreenWake = isDeviceLockedOrScreenOff(context)
            )
        } else {
            CallNotificationHelper.showOngoingCallNotification(
                context = context,
                displayName = displayName,
                isMuted = current.isMuted,
                isSpeakerOn = current.isSpeakerOn,
                isOnHold = current.isOnHold
            )
        }
    }

    fun answer() {
        currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun hangUp() {
        val call = currentCall
        if (call == null) {
            clearAllCallState()
            return
        }
        if (call.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
        clearAllCallState()
    }

    fun toggleMute() {
        val next = !(_callState.value?.isMuted ?: false)
        inCallService?.setMuted(next)
        _callState.value = _callState.value?.copy(isMuted = next)
        (inCallService ?: appContext)?.let { refreshNotification(it) }
    }

    fun toggleSpeaker() {
        val next = !(_callState.value?.isSpeakerOn ?: false)
        val route = if (next) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE
        inCallService?.setAudioRoute(route)
        _callState.value = _callState.value?.copy(isSpeakerOn = next)
        (inCallService ?: appContext)?.let { refreshNotification(it) }
    }

    fun toggleHold() {
        val call = currentCall ?: return
        if (call.state == Call.STATE_HOLDING) {
            call.unhold()
        } else if (call.state == Call.STATE_ACTIVE) {
            call.hold()
        }
    }

    fun requestVideoUpgrade(context: Context) {
        val videoCall = currentCall?.videoCall
        if (videoCall != null) {
            videoCall.sendSessionModifyRequest(VideoProfile(VideoProfile.STATE_BIDIRECTIONAL))
            Toast.makeText(context, "Requesting carrier video call...", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Carrier video not supported on this line", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleRecording(context: Context) {
        val currentlyRecording = _callState.value?.isRecording ?: false
        if (currentlyRecording) {
            stopRecordingInternal(context, silent = false)
        } else {
            startRecordingInternal(context)
        }
    }

    private fun startRecordingInternal(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, "Grant Microphone permission to record", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val dir = File(context.filesDir, "recordings").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val outFile = File(dir, "call_$stamp.m4a")

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            currentRecordingPath = outFile.name
            _callState.value = _callState.value?.copy(isRecording = true)
            Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Unable to start recorder", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecordingInternal(context: Context, silent: Boolean) {
        runCatching {
            recorder?.apply {
                stop()
                release()
            }
        }
        recorder = null
        if (_callState.value?.isRecording == true && !silent) {
            Toast.makeText(context, "Saved: $currentRecordingPath", Toast.LENGTH_SHORT).show()
        }
        _callState.value = _callState.value?.copy(isRecording = false)
    }

    fun isDefaultDialer(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            }
        }
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        return telecom.defaultDialerPackage == context.packageName
    }

    fun createDefaultDialerIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            }
        }
        return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
    }
}