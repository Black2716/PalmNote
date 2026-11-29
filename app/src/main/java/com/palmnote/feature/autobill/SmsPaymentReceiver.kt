package com.palmnote.feature.autobill

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsPaymentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        android.util.Log.i("PalmNotePayment", "SMS_RECEIVED broadcast delivered")
        val messages = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }.getOrNull().orEmpty()
        if (messages.isEmpty()) return
        val sender = messages.first().originatingAddress.orEmpty()
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val timestamp = messages.first().timestampMillis.takeIf { it > 0 } ?: System.currentTimeMillis()
        val incoming = SmsParser.parse(body, sender, timestamp) ?: run {
            android.util.Log.i("PalmNotePayment", "SMS payment parser did not match")
            return
        }
        android.util.Log.i("PalmNotePayment", "SMS payment parser matched")
        val pending = goAsync()
        Thread {
            try {
                PaymentConfirmAccessibilityService.offer(context.applicationContext,
                    incoming.copy(sourceKey = "sms:$sender:$timestamp:${body.hashCode()}"))
            } finally { pending.finish() }
        }.start()
    }
}
