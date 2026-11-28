package com.paras.contactbook.feature.call

import android.Manifest
import android.telecom.Call
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paras.contactbook.core.components.SmartAvatar
import com.paras.contactbook.core.designsystem.LocalExtendedColors
import com.paras.contactbook.core.telecom.ActiveCallUiState
import com.paras.contactbook.core.telecom.CallManager
import com.paras.contactbook.data.local.ContactEntity
import kotlinx.coroutines.delay

@Composable
fun ActiveCallScreen(
    callState: ActiveCallUiState,
    matchedContact: ContactEntity?
) {
    val context = LocalContext.current
    var elapsedSec by remember { mutableLongStateOf(0L) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) CallManager.toggleRecording(context)
    }

    LaunchedEffect(callState.state, callState.connectTimeMillis) {
        while (callState.state == Call.STATE_ACTIVE && callState.connectTimeMillis > 0L) {
            elapsedSec = (System.currentTimeMillis() - callState.connectTimeMillis) / 1000L
            delay(1000L)
        }
    }

    val statusLabel = when (callState.state) {
        Call.STATE_RINGING -> "Incoming Call..."
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "Dialing..."
        Call.STATE_HOLDING -> "Call On Hold"
        Call.STATE_ACTIVE -> {
            val timer = String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60)
            if (callState.isRecording) "● REC  $timer" else timer
        }
        else -> "Connecting..."
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalExtendedColors.current.heroGradient)
                .padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Caller Identity
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (callState.state == Call.STATE_RINGING) "INCOMING NEXUS LINK" else "NEXUS VOICE LINK",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(24.dp))
                SmartAvatar(
                    name = matchedContact?.fullName ?: callState.number,
                    photoUri = matchedContact?.photoUri,
                    size = 112.dp,
                    accentHex = matchedContact?.accentHex,
                    isFavorite = matchedContact?.isFavorite ?: false
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = matchedContact?.fullName ?: callState.number,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                if (matchedContact != null) {
                    Text(
                        text = callState.number,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (callState.isRecording) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Center 5-Button Control Grid (Hidden while ringing until answered)
            if (callState.state != Call.STATE_RINGING) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CallCircleControl(
                            icon = if (callState.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            label = if (callState.isMuted) "Muted" else "Mute",
                            active = callState.isMuted,
                            onClick = { CallManager.toggleMute() }
                        )
                        CallCircleControl(
                            icon = Icons.Rounded.VolumeUp,
                            label = "Speaker",
                            active = callState.isSpeakerOn,
                            onClick = { CallManager.toggleSpeaker() }
                        )
                        CallCircleControl(
                            icon = if (callState.isOnHold) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            label = if (callState.isOnHold) "Resume" else "Hold",
                            active = callState.isOnHold,
                            onClick = { CallManager.toggleHold() }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CallCircleControl(
                            icon = Icons.Rounded.FiberManualRecord,
                            label = if (callState.isRecording) "Stop Rec" else "Record",
                            active = callState.isRecording,
                            activeColor = Color(0xFFEF4444),
                            onClick = {
                                if (callState.isRecording) {
                                    CallManager.toggleRecording(context)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        )
                        CallCircleControl(
                            icon = Icons.Rounded.Videocam,
                            label = "Video Call",
                            active = callState.isVideoActive,
                            onClick = { CallManager.requestVideoUpgrade(context) }
                        )
                    }
                }
            }

            // Bottom Answer / End Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (callState.state == Call.STATE_RINGING) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .clickable { CallManager.answer() },
                            shape = CircleShape,
                            color = Color(0xFF10B981)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Call,
                                    contentDescription = "Answer Call",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Answer", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .clickable { CallManager.hangUp() },
                        shape = CircleShape,
                        color = Color(0xFFEF4444)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.CallEnd,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (callState.state == Call.STATE_RINGING) "Decline" else "End Call",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CallCircleControl(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = if (active) activeColor
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
    }
}