package com.paras.contactbook.core.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccount
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.paras.contactbook.core.telecom.CallManager

object IntentLauncher {

    fun hasCallPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

    fun hasPhoneStatePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun placeDirectCall(context: Context, phoneNumber: String) {
        val clean = phoneNumber.trim()
        if (clean.isEmpty()) return

        val telUri = Uri.fromParts("tel", clean, null)

        if (!CallManager.isDefaultDialer(context)) {
            Toast.makeText(
                context,
                "Set ContactBook as Default Phone App first",
                Toast.LENGTH_SHORT
            ).show()
        }

        if (hasCallPermission(context) && CallManager.isDefaultDialer(context)) {
            val placed = runCatching {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                val extras = Bundle()

                if (hasPhoneStatePermission(context)) {
                    val account = telecom.getDefaultOutgoingPhoneAccount(PhoneAccount.SCHEME_TEL)
                        ?: telecom.callCapablePhoneAccounts.firstOrNull()
                    account?.let { handle ->
                        extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
                    }
                }

                telecom.placeCall(telUri, extras)
            }.isSuccess

            if (placed) return
        }

        val action = if (hasCallPermission(context)) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, telUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "Unable to place call", Toast.LENGTH_SHORT).show() }
    }

    fun sendSms(context: Context, phoneNumber: String) {
        val clean = phoneNumber.trim()
        if (clean.isEmpty()) return
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(clean)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "No messaging app found", Toast.LENGTH_SHORT).show() }
    }

    fun openWhatsApp(context: Context, phoneNumber: String) {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digitsOnly")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "WhatsApp not installed", Toast.LENGTH_SHORT).show() }
    }

    fun sendEmail(context: Context, email: String) {
        if (email.isBlank()) return
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(email.trim())}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    fun shareContactCard(context: Context, shareText: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Contact Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}