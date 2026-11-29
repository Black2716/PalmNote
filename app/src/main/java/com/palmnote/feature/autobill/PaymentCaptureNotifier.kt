package com.palmnote.feature.autobill

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import com.palmnote.MainActivity
import com.palmnote.app.R

object PaymentCaptureNotifier {
    private const val CHANNEL_ID = "auto_payment_capture"
    fun post(context: Context, payment: IncomingPayment) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID,
                context.getString(R.string.auto_bill_notification_channel), NotificationManager.IMPORTANCE_HIGH))
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(context, 4602, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val amount = if (payment.amountCents > 0) "¥" + java.math.BigDecimal.valueOf(payment.amountCents, 2).toPlainString()
            else context.getString(R.string.auto_bill_amount_missing)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle(context.getString(R.string.auto_bill_notification_title))
            .setContentText(context.getString(R.string.auto_bill_notification_text, amount))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.auto_bill_notification_text, amount)))
            .setContentIntent(pending).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build()
        runCatching { NotificationManagerCompat.from(context).notify(4602, notification) }
    }
}
