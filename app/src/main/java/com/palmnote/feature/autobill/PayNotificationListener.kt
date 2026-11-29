package com.palmnote.feature.autobill

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class PayNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == NotificationSourceRouter.WECHAT_PACKAGE) {
            val delayMs = (System.currentTimeMillis() - sbn.postTime).coerceAtLeast(0)
            android.util.Log.i("PalmNotePayment", "wechat notification delivered ongoing=${sbn.isOngoing} delayMs=$delayMs hasExtras=${sbn.notification?.extras != null}")
        }
        if (sbn.isOngoing || sbn.packageName == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = buildString {
            append(extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()).append(' ')
            append(extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty())
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.let { append(' ').append(it.joinToString(" ")) }
        }
        val source = NotificationSourceRouter.accountTypeFor(sbn.packageName, packageName) ?: run {
            if (sbn.packageName == NotificationSourceRouter.WECHAT_PACKAGE) {
                android.util.Log.w("PalmNotePayment", "wechat notification ignored by source router")
            }
            return
        }
        android.util.Log.i("PalmNotePayment", "payment-app notification received source=${sbn.packageName}")
        when (val result = PayNotificationParser.parseDetailed(sbn.packageName, title, text)) {
            is PayNotificationParser.Outcome.Parsed -> {
                android.util.Log.i("PalmNotePayment", "payment notification parsed")
                val captured = result.captured
                PaymentConfirmAccessibilityService.offer(this, IncomingPayment(
                    channel = IngestChannel.NOTIFICATION,
                    amountCents = captured.amountCents,
                    kind = captured.kind,
                    accountType = source,
                    counterparty = captured.counterparty,
                    refNo = captured.refNo,
                    rawText = captured.text,
                    time = sbn.postTime.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    sourcePackage = sbn.packageName,
                    sourceKey = "${sbn.packageName}|${captured.amountCents}|${sbn.postTime / 1000L}"
                ))
            }
            PayNotificationParser.Outcome.NoAmount, PayNotificationParser.Outcome.NoDirection -> {
                android.util.Log.w("PalmNotePayment", "payment-app notification needs manual review")
                PaymentConfirmAccessibilityService.offer(this, IncomingPayment(
                    channel = IngestChannel.NOTIFICATION,
                    amountCents = 0,
                    kind = BillDirection.EXPENSE,
                    accountType = source,
                    rawText = listOf(title, text).filter(String::isNotBlank).joinToString(" ").take(120),
                    time = sbn.postTime.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    sourcePackage = sbn.packageName,
                    sourceKey = "${sbn.packageName}|unknown|${sbn.postTime / 1000L}"
                ))
            }
            PayNotificationParser.Outcome.NotPayment -> Unit
        }
    }
}
