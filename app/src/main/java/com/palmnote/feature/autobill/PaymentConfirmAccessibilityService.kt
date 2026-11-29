package com.palmnote.feature.autobill

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView
import android.widget.GridLayout
import android.widget.FrameLayout
import androidx.core.view.setPadding
import com.palmnote.data.db.dao.AccountBookDao
import com.palmnote.data.db.dao.WalletDao
import com.palmnote.data.db.entity.Bill
import com.palmnote.domain.model.BillType
import com.palmnote.domain.model.PaymentMethod
import com.palmnote.domain.repository.BillRepository
import com.palmnote.domain.util.DateUtils
import com.palmnote.ui.bills.expenseCategoryItems
import com.palmnote.ui.bills.incomeCategoryItems
import com.palmnote.ui.bills.getLocalizedCategoryName
import dagger.hilt.android.AndroidEntryPoint
import java.math.BigDecimal
import java.time.YearMonth
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** PaySnap-compatible immediate confirmation hosted by the accessibility window manager. */
@AndroidEntryPoint
class PaymentConfirmAccessibilityService : AccessibilityService() {
    @Inject lateinit var billRepository: BillRepository
    @Inject lateinit var walletDao: WalletDao
    @Inject lateinit var accountBookDao: AccountBookDao

    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wm: WindowManager? = null
    private var card: View? = null
    private var showing: IncomingPayment? = null
    private var attachWatchdog: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        android.util.Log.i("PalmNotePayment", "accessibility service connected")
        showNext()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        removeCard()
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun showNext() {
        main.post {
            if (card != null) return@post
            val payment = PendingPaymentStore.first(this) ?: return@post
            showing = payment
            card = createCard(payment)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                y = 0
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                title = "PalmNote payment confirmation"
            }
            val view = card!!
            view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    attachWatchdog?.let(main::removeCallbacks); attachWatchdog = null
                    android.util.Log.i("PalmNotePayment", "confirmation overlay attached")
                }
                override fun onViewDetachedFromWindow(v: View) = Unit
            })
            attachWatchdog = Runnable {
                if (card === view && !view.isAttachedToWindow) {
                    android.util.Log.w("PalmNotePayment", "confirmation overlay did not attach within watchdog")
                    removeCard()
                    PaymentCaptureNotifier.post(this, payment)
                }
            }.also { main.postDelayed(it, 8_000L) }
            runCatching { wm?.addView(view, params) }.onFailure {
                android.util.Log.e("PalmNotePayment", "Unable to attach accessibility confirmation", it)
                card = null
                PaymentCaptureNotifier.post(this, payment)
            }
        }
    }

    private fun createCard(payment: IncomingPayment): View {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val navy = Color.rgb(30, 43, 52)
        val muted = Color.rgb(113, 125, 132)
        val teal = Color.rgb(0, 132, 118)
        val tealSoft = Color.rgb(235, 248, 245)
        val line = Color.rgb(229, 235, 234)
        val cardContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(18))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = true
            clipChildren = true
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 255, 253))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), line)
            }
            clipToOutline = true
            elevation = dp(18).toFloat()
            addView(cardContent, android.view.ViewGroup.LayoutParams(-1, -2))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = TextView(this).apply {
            text = "✓"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                colors = intArrayOf(Color.rgb(0, 157, 138), teal)
                cornerRadius = dp(16).toFloat()
            }
        }
        header.addView(mark, LinearLayout.LayoutParams(dp(38), dp(38)))
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        heading.addView(TextView(this).apply {
            text = getString(com.palmnote.app.R.string.auto_bill_confirm_title)
            textSize = 19f; setTextColor(navy); typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }, matchWidth())
        heading.addView(TextView(this).apply {
            text = getString(com.palmnote.app.R.string.auto_bill_confirm_hint, sourceLabel(payment))
            textSize = 13f; setTextColor(muted); setPadding(0, dp(4), 0, 0)
            maxLines = 2
        }, matchWidth())
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        cardContent.addView(header, matchWidth())

        val amountLabel = sectionLabel(getString(com.palmnote.app.R.string.auto_bill_amount), muted, ::dp)
        amountLabel.setPadding(0, dp(22), 0, dp(7))
        cardContent.addView(amountLabel, matchWidth())
        val amountSurface = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(3), dp(16), dp(3))
            background = rounded(tealSoft, Color.rgb(205, 234, 228), dp(18))
        }
        amountSurface.addView(TextView(this).apply {
            text = "¥"; textSize = 27f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(teal); setPadding(0, 0, dp(7), 0)
        }, LinearLayout.LayoutParams(-2, -2))
        val amount = field("0.00", if (payment.amountCents > 0) BigDecimal.valueOf(payment.amountCents, 2).toPlainString() else "",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply {
            textSize = 30f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); setTextColor(teal)
            background = null
            setPadding(0, dp(8), 0, dp(8))
        }
        amountSurface.addView(amount, LinearLayout.LayoutParams(0, -2, 1f))
        cardContent.addView(amountSurface, matchWidth())

        val categoryKeys = if (payment.kind == BillDirection.INCOME) {
            incomeCategoryItems.map { it.name }
        } else {
            expenseCategoryItems.map { it.name }
        }
        val initialCategory = suggestCategory(payment, categoryKeys)
        val categoryLabels = categoryKeys.map { key -> getLocalizedCategoryName(key)?.let { getString(it) } ?: key }
        var selectedCategoryIndex = categoryKeys.indexOf(initialCategory).coerceAtLeast(0)
        val categorySectionLabel = sectionLabel(getString(com.palmnote.app.R.string.auto_bill_category), muted, ::dp)
        categorySectionLabel.setPadding(0, dp(18), 0, dp(7))
        cardContent.addView(categorySectionLabel, matchWidth())
        val categoryToggle = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(10), dp(13), dp(10)); isClickable = true; isFocusable = true
            background = rounded(Color.rgb(248, 250, 249), line, dp(15))
        }
        val categoryMark = TextView(this).apply {
            textSize = 13f; gravity = Gravity.CENTER; setTextColor(teal)
            background = rounded(tealSoft, Color.TRANSPARENT, dp(11))
        }
        categoryToggle.addView(categoryMark, LinearLayout.LayoutParams(dp(34), dp(34)))
        val categoryValue = TextView(this).apply {
            textSize = 15f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); setTextColor(navy)
            setPadding(dp(10), 0, 0, 0)
        }
        categoryToggle.addView(categoryValue, LinearLayout.LayoutParams(0, -2, 1f))
        val categoryArrow = TextView(this).apply { text = "⌄"; textSize = 20f; setTextColor(muted) }
        categoryToggle.addView(categoryArrow, LinearLayout.LayoutParams(-2, -2))
        val categoryOptionGrid = GridLayout(this).apply { columnCount = 2; useDefaultMargins = false }
        val categoryOptions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = rounded(Color.rgb(250, 252, 251), line, dp(14))
            addView(categoryOptionGrid, android.view.ViewGroup.LayoutParams(-1, -2))
        }
        lateinit var refreshCategory: () -> Unit
        val categoryOptionViews = categoryLabels.mapIndexed { index, label ->
            TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    selectedCategoryIndex = index
                    categoryOptions.visibility = View.GONE
                    categoryArrow.text = "⌄"
                    refreshCategory()
                }
            }.also { option ->
                val lp = GridLayout.LayoutParams(
                    GridLayout.spec(index / 2, 1f), GridLayout.spec(index % 2, 1f)
                ).apply {
                    width = 0; height = dp(42)
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }
                categoryOptionGrid.addView(option, lp)
            }
        }
        refreshCategory = {
            categoryValue.text = categoryLabels.getOrElse(selectedCategoryIndex) { "其他" }
            categoryMark.text = categoryValue.text.take(1)
            categoryOptionViews.forEachIndexed { index, option ->
                val selected = index == selectedCategoryIndex
                (option as TextView).text = (if (selected) "✓  " else "") + categoryLabels[index]
                option.setTextColor(if (selected) teal else navy)
                option.background = rounded(if (selected) tealSoft else Color.WHITE,
                    if (selected) Color.rgb(142, 207, 195) else line, dp(12))
            }
        }
        refreshCategory()
        categoryToggle.setOnClickListener {
            val expanded = categoryOptions.visibility != View.VISIBLE
            categoryOptions.visibility = if (expanded) View.VISIBLE else View.GONE
            categoryArrow.text = if (expanded) "⌃" else "⌄"
        }
        cardContent.addView(categoryToggle, matchWidth())
        cardContent.addView(categoryOptions, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })

        val merchant = labeledField(cardContent, getString(com.palmnote.app.R.string.auto_bill_merchant), payment.counterparty,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, muted, ::dp)
        val time = labeledField(cardContent, getString(com.palmnote.app.R.string.auto_bill_time), DateUtils.formatDateTime(payment.time),
            InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_NORMAL, muted, ::dp)
        val methodLabel = TextView(this).apply {
            text = getString(com.palmnote.app.R.string.auto_bill_channel)
            textSize = 12f; setTextColor(muted); setPadding(0, dp(14), 0, dp(6))
        }
        cardContent.addView(methodLabel, matchWidth())
        var selectedMethodIndex = when (payment.accountType) {
            AccountType.WECHAT -> 0
            AccountType.ALIPAY -> 1
            AccountType.UNIONPAY, AccountType.BANK -> 2
            else -> 3
        }
        val methodNames = listOf("微信", "支付宝", "云闪付 / 银行卡", "其他")
        val methodLabels = mutableListOf<TextView>()
        val methodChecks = mutableListOf<TextView>()
        val methodChips = mutableListOf<LinearLayout>()
        fun refreshMethodChips() {
            methodChips.forEachIndexed { index, chip ->
                val selected = index == selectedMethodIndex
                methodLabels[index].text = methodNames[index]
                methodLabels[index].setTextColor(if (selected) teal else navy)
                methodChecks[index].text = if (selected) "✓" else ""
                methodChecks[index].setTextColor(teal)
                chip.background = GradientDrawable().apply {
                    setColor(if (selected) Color.rgb(232, 247, 244) else Color.rgb(248, 249, 250))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(if (selected) 2 else 1), if (selected) teal else Color.rgb(225, 231, 235))
                }
            }
        }
        val methodGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listOf(0..1, 2..2, 3..3).forEachIndexed { rowIndex, range ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            range.forEach { index ->
                val chip = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    setMinimumHeight(dp(46))
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { selectedMethodIndex = index; refreshMethodChips() }
                }
                val label = TextView(this).apply {
                    textSize = 13f
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setSingleLine(true)
                }
                val check = TextView(this).apply {
                    textSize = 13f
                    gravity = Gravity.CENTER
                }
                chip.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
                chip.addView(check, LinearLayout.LayoutParams(dp(20), -2))
                methodLabels += label
                methodChecks += check
                methodChips += chip
                val fullWidth = rowIndex > 0
                row.addView(chip, LinearLayout.LayoutParams(
                    if (fullWidth) -1 else 0, LinearLayout.LayoutParams.WRAP_CONTENT,
                    if (fullWidth) 0f else 1f
                ).apply {
                    if (!fullWidth && index % 2 == 0) marginEnd = dp(8)
                    else if (!fullWidth) marginStart = dp(8)
                    bottomMargin = dp(8)
                })
            }
            methodGrid.addView(row, matchWidth())
        }
        refreshMethodChips()
        cardContent.addView(methodGrid, matchWidth())

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(20), 0, dp(2))
        }
        val ignore = TextView(this).apply {
            text = getString(com.palmnote.app.R.string.auto_bill_ignore)
            textSize = 15f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER; setTextColor(muted); minHeight = dp(50)
            background = rounded(Color.rgb(243, 246, 245), Color.TRANSPARENT, dp(16))
            isClickable = true; isFocusable = true
            setOnClickListener { finishCurrent(remove = true) }
        }
        val saveButton = TextView(this).apply {
            text = getString(com.palmnote.app.R.string.auto_bill_save)
            textSize = 15f; typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER; setTextColor(Color.WHITE); minHeight = dp(50)
            background = rounded(teal, Color.TRANSPARENT, dp(16))
            isClickable = true; isFocusable = true
            setOnClickListener {
                val cents = runCatching { BigDecimal(amount.text.toString().trim()).movePointRight(2).longValueExact() }.getOrNull()
                val millis = DateUtils.parseDateValueOrNull(time.text.toString().trim())
                if (cents == null || cents <= 0 || millis == null) {
                    amount.error = if (cents == null || cents <= 0) getString(com.palmnote.app.R.string.auto_bill_invalid_amount) else null
                    time.error = if (millis == null) getString(com.palmnote.app.R.string.auto_bill_invalid_time) else null
                    return@setOnClickListener
                }
                isEnabled = false
                alpha = 0.65f
                val event = payment.copy(amountCents = cents, counterparty = merchant.text.toString().trim(), time = millis)
                savePayment(event, selectedMethodIndex, categoryKeys.getOrElse(selectedCategoryIndex) { "其他" }) { success ->
                    isEnabled = true; alpha = 1f
                    if (success) finishCurrent(remove = true)
                }
            }
        }
        actions.addView(ignore, LinearLayout.LayoutParams(0, dp(50), 0.9f).apply { marginEnd = dp(10) })
        actions.addView(saveButton, LinearLayout.LayoutParams(0, dp(50), 1.6f))
        cardContent.addView(actions, matchWidth())
        // Modal scrim makes it visually clear this is a confirmation step, not part of the app underneath.
        val overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(154, 12, 22, 27))
            isClickable = true
            isFocusable = true
        }
        val maxCardWidth = (resources.displayMetrics.widthPixels * 0.92f).toInt()
        val maxCardHeight = (resources.displayMetrics.heightPixels * 0.86f).toInt()
        scroll.measure(
            View.MeasureSpec.makeMeasureSpec(maxCardWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(maxCardHeight, View.MeasureSpec.AT_MOST)
        )
        overlay.addView(scroll, FrameLayout.LayoutParams(
            maxCardWidth, minOf(scroll.measuredHeight, maxCardHeight), Gravity.CENTER
        ))
        return overlay
    }

    private fun labeledField(
        parent: LinearLayout, label: String, value: String, inputType: Int,
        muted: Int, dp: (Int) -> Int
    ): EditText {
        parent.addView(TextView(this).apply {
            text = label; textSize = 13f; setTextColor(muted); setPadding(0, dp(15), 0, dp(5))
        }, matchWidth())
        return field(label, value, inputType).also { edit ->
            edit.background = GradientDrawable().apply {
                setColor(Color.rgb(247, 249, 250)); cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.rgb(225, 231, 235))
            }
            edit.setPadding(dp(12), dp(8), dp(12), dp(8))
            parent.addView(edit, matchWidth())
        }
    }

    private fun field(label: String, value: String, inputType: Int) = EditText(this).apply {
        hint = label; setText(value); this.inputType = inputType; textSize = 15f
        setSingleLine(true); isFocusableInTouchMode = true
    }

    private fun matchWidth() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun rounded(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = radius.toFloat()
        if (stroke != Color.TRANSPARENT) setStroke((resources.displayMetrics.density).toInt().coerceAtLeast(1), stroke)
    }

    private fun sectionLabel(text: String, color: Int, dp: (Int) -> Int) = TextView(this).apply {
        this.text = text; textSize = 13f; setTextColor(color)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(0, dp(12), 0, dp(4))
    }

    private fun suggestCategory(payment: IncomingPayment, available: List<String>): String {
        val text = "${payment.counterparty} ${payment.rawText}".lowercase(Locale.ROOT)
        val rules = listOf(
            listOf("餐饮", "餐厅", "饭", "面", "咖啡", "奶茶", "汉堡", "外卖", "美团", "饿了么") to "餐饮",
            listOf("超市", "便利店", "商场", "淘宝", "京东", "拼多多", "购物") to "购物",
            listOf("地铁", "公交", "打车", "滴滴", "交通", "加油", "停车") to "交通",
            listOf("医院", "药店", "医疗", "诊所") to "医疗",
            listOf("电影", "游戏", "娱乐", "演出") to "娱乐",
            listOf("水电", "物业", "房租", "燃气") to "居住",
            listOf("话费", "移动", "联通", "电信", "宽带") to "通讯"
        )
        val candidate = rules.firstOrNull { (words, _) -> words.any(text::contains) }?.second
        return candidate?.takeIf { it in available } ?: "其他".takeIf { it in available } ?: available.firstOrNull().orEmpty()
    }

    private fun sourceLabel(payment: IncomingPayment): String = when (payment.channel) {
        IngestChannel.NOTIFICATION -> getString(com.palmnote.app.R.string.auto_bill_source_notification)
        IngestChannel.SMS -> getString(com.palmnote.app.R.string.auto_bill_source_sms)
    }

    private fun savePayment(payment: IncomingPayment, methodIndex: Int, category: String, done: (Boolean) -> Unit) {
        scope.launch {
            val book = findPaymentBook()
            if (book == null) {
                showSaveFailure(com.palmnote.app.R.string.auto_bill_no_book) { done(false) }
                return@launch
            }
            val wallet = findPaymentWallet(methodIndex)
            val bill = createPaymentBill(payment, methodIndex, category, book.id, wallet?.id)
            val result = runCatching { billRepository.createBillWithWalletAdjustment(bill) }.isSuccess
            main.post {
                if (!result) {
                    android.widget.Toast.makeText(
                        this@PaymentConfirmAccessibilityService,
                        com.palmnote.app.R.string.auto_bill_save_failed,
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
                done(result)
            }
        }
    }

    private suspend fun findPaymentBook() =
        accountBookDao.getDefaultBook() ?: accountBookDao.getAllBooksIncludingHidden().first().firstOrNull()

    private suspend fun findPaymentWallet(methodIndex: Int) = walletDao.getAllWallets().first().let { wallets ->
        val aliases = when (methodIndex) {
            0 -> listOf("WECHAT", "微信")
            1 -> listOf("ALIPAY", "支付宝")
            2 -> listOf("BANK_CARD", "银行卡", "云闪付")
            else -> emptyList()
        }
        wallets.firstOrNull { wallet ->
            aliases.any { alias ->
                wallet.type.contains(alias, true) || wallet.name.contains(alias, true)
            }
        } ?: wallets.firstOrNull { it.isDefault }
    }

    private fun createPaymentBill(
        payment: IncomingPayment,
        methodIndex: Int,
        category: String,
        bookId: Long,
        walletId: Long?
    ) = Bill(
        amount = payment.amountCents,
        type = if (payment.kind == BillDirection.INCOME) BillType.INCOME else BillType.EXPENSE,
        category = category,
        note = payment.rawText.take(300),
        date = payment.time,
        yearMonth = DateUtils.formatYearMonth(payment.time),
        accountBookId = bookId,
        walletId = walletId,
        paymentMethod = when (methodIndex) {
            0 -> PaymentMethod.WECHAT
            1 -> PaymentMethod.ALIPAY
            2 -> PaymentMethod.CARD
            else -> PaymentMethod.OTHER
        },
        merchant = payment.counterparty,
        transactionId = payment.refNo ?: payment.sourceKey.orEmpty()
    )

    private fun showSaveFailure(messageRes: Int, afterToast: () -> Unit) {
        main.post {
            android.widget.Toast.makeText(
                this@PaymentConfirmAccessibilityService,
                messageRes,
                android.widget.Toast.LENGTH_LONG
            ).show()
            afterToast()
        }
    }

    private fun finishCurrent(remove: Boolean) {
        val current = showing
        removeCard()
        if (remove && current != null) PendingPaymentStore.remove(this, current.sourceKey)
        showNext()
    }

    private fun removeCard() {
        val view = card ?: return
        attachWatchdog?.let(main::removeCallbacks); attachWatchdog = null
        runCatching { wm?.removeView(view) }
        card = null; showing = null
    }

    companion object {
        @Volatile private var instance: PaymentConfirmAccessibilityService? = null
        fun offer(context: Context, payment: IncomingPayment) {
            val inserted = PendingPaymentStore.enqueue(context, payment)
            val active = instance
            android.util.Log.i("PalmNotePayment", "payment queued inserted=$inserted accessibilityActive=${active != null}")
            if (active != null) active.showNext() else PaymentCaptureNotifier.post(context, payment)
        }
        fun isEnabled(context: Context): Boolean {
            val expected = ComponentName(context, PaymentConfirmAccessibilityService::class.java)
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            return enabled.split(':').any { raw ->
                ComponentName.unflattenFromString(raw)?.let { it == expected } == true
            }
        }
    }
}
