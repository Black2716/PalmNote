package com.palmnote.feature.autobill

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Shared in-flight queue so a capture survives process death until the user confirms or dismisses it. */
object PendingPaymentStore {
    private const val PREFS = "auto_payment_capture"
    private const val KEY = "pending"
    private const val MAX_PENDING = 24

    @Synchronized
    fun enqueue(context: Context, item: IncomingPayment): Boolean {
        val rows = read(context)
        val ref = item.refNo?.trim()?.takeIf(String::isNotEmpty)
        val duplicate = rows.indexOfFirst { old ->
            val oldRef = old.refNo?.trim()?.takeIf(String::isNotEmpty)
            when {
                ref != null && oldRef != null -> ref == oldRef
                old.sourceKey != null && old.sourceKey == item.sourceKey -> true
                old.channel != item.channel && old.kind == item.kind && old.amountCents == item.amountCents &&
                    item.amountCents > 0 && kotlin.math.abs(old.time - item.time) <= 5 * 60 * 1000L -> true
                else -> false
            }
        }
        if (duplicate >= 0) {
            val old = rows[duplicate]
            rows[duplicate] = old.copy(
                counterparty = old.counterparty.ifBlank { item.counterparty },
                refNo = old.refNo ?: item.refNo,
                rawText = old.rawText.ifBlank { item.rawText }
            )
            write(context, rows)
            return false
        }
        rows.add(item)
        write(context, rows.takeLast(MAX_PENDING))
        return true
    }

    @Synchronized fun first(context: Context): IncomingPayment? = read(context).firstOrNull()

    @Synchronized
    fun remove(context: Context, sourceKey: String?) {
        val rows = read(context)
        val index = rows.indexOfFirst { it.sourceKey == sourceKey }
        if (index >= 0) rows.removeAt(index)
        write(context, rows)
    }

    private fun read(context: Context): MutableList<IncomingPayment> = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]"))
        MutableList(array.length()) { i ->
            val o = array.getJSONObject(i)
            IncomingPayment(
                channel = IngestChannel.valueOf(o.getString("channel")),
                amountCents = o.optLong("amount"),
                kind = BillDirection.valueOf(o.getString("kind")),
                accountType = AccountType.valueOf(o.getString("account")),
                counterparty = o.optString("merchant"), refNo = o.optString("ref").takeIf(String::isNotBlank),
                rawText = o.optString("raw"), time = o.optLong("time"),
                sourcePackage = o.optString("package").takeIf(String::isNotBlank),
                sender = o.optString("sender").takeIf(String::isNotBlank),
                sourceKey = o.optString("key").takeIf(String::isNotBlank)
            )
        }
    }.getOrDefault(mutableListOf())

    private fun write(context: Context, rows: List<IncomingPayment>) {
        val array = JSONArray()
        rows.forEach { item ->
            array.put(JSONObject().put("channel", item.channel.name).put("amount", item.amountCents)
                .put("kind", item.kind.name).put("account", item.accountType.name)
                .put("merchant", item.counterparty).put("ref", item.refNo).put("raw", item.rawText)
                .put("time", item.time).put("package", item.sourcePackage).put("sender", item.sender)
                .put("key", item.sourceKey))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
}
