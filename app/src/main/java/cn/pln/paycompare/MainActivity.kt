package cn.pln.paycompare

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity() {
    private val ink = Color.rgb(27, 38, 48)
    private val muted = Color.rgb(116, 128, 136)
    private val green = Color.rgb(23, 126, 91)
    private val red = Color.rgb(205, 91, 73)
    private val cream = Color.rgb(247, 246, 241)
    private val line = Color.rgb(232, 233, 228)

    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var plnField: EditText
    private lateinit var voucherField: EditText
    private lateinit var masterField: EditText
    private lateinit var wechatField: EditText
    private lateinit var advice: TextView
    private lateinit var breakEven: TextView
    private lateinit var aliTotal: TextView
    private lateinit var wxTotal: TextView
    private lateinit var diff: TextView
    private lateinit var tableBody: LinearLayout
    private lateinit var spendCurrency: Spinner
    private lateinit var voucherCurrency: Spinner
    private lateinit var liveRateNote: TextView
    private lateinit var refreshRateButton: TextView
    private lateinit var couponHeader: TextView
    private lateinit var breakEvenHeader: TextView
    private lateinit var tableNote: TextView
    private lateinit var calculationNote: TextView
    private lateinit var brandLabel: TextView
    private val currencyCodes = listOf("PLN", "CNY", "USD", "EUR", "GBP", "JPY", "KRW", "HKD", "SGD", "AUD", "CAD", "CHF", "THB", "INR", "NZD", "SEK", "NOK", "DKK", "CZK", "HUF", "TRY", "MXN", "BRL", "ZAR", "IDR", "MYR", "PHP", "ILS", "ISK", "RON", "BGN")
    private val currencyNames = mapOf("PLN" to "波兰兹罗提", "CNY" to "人民币", "USD" to "美元", "EUR" to "欧元", "GBP" to "英镑", "JPY" to "日元", "KRW" to "韩元", "HKD" to "港币", "SGD" to "新加坡元", "AUD" to "澳元", "CAD" to "加元", "CHF" to "瑞士法郎", "THB" to "泰铢", "INR" to "印度卢比", "NZD" to "新西兰元", "SEK" to "瑞典克朗", "NOK" to "挪威克朗", "DKK" to "丹麦克朗", "CZK" to "捷克克朗", "HUF" to "匈牙利福林", "TRY" to "土耳其里拉", "MXN" to "墨西哥比索", "BRL" to "巴西雷亚尔", "ZAR" to "南非兰特", "IDR" to "印尼盾", "MYR" to "马来西亚林吉特", "PHP" to "菲律宾比索", "ILS" to "以色列新谢克尔", "ISK" to "冰岛克朗", "RON" to "罗马尼亚列伊", "BGN" to "保加利亚列弗")
    private var currentRate = 1.0
    private var rateRequestId = 0
    private var lastCurrencyPair: Pair<String, String>? = null
    private var lastAttemptTimeMs = 0L
    private var lastSuccessTimeMs = 0L
    private var lastFetchDay = ""
    private var isProgrammaticRateUpdate = false
    private var ratesEditedManually = false
    private var tab = 0
    private var rateMode = 0
    private var rateProvider = 0
    private lateinit var modeManual: TextView
    private lateinit var modeLookup: TextView
    private lateinit var providerVisa: TextView
    private lateinit var providerMastercard: TextView
    private lateinit var rateModeNote: TextView
    private lateinit var queryButton: TextView
    private lateinit var providerRow: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val saved = getSharedPreferences("settings", MODE_PRIVATE)
        rateMode = saved.getInt("rateMode", 0)
        rateProvider = saved.getInt("rateProvider", 0)
        window.statusBarColor = cream
        window.navigationBarColor = cream
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        buildScreen()
        updateResults()
    }

    private fun buildScreen() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(cream) }
        val scroll = ScrollView(this).apply { clipToPadding = false; setPadding(dp(18), dp(12), dp(18), dp(24)) }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        brandLabel = label("多币种 · 支付比价 · v1.1", 11, muted, true)
        body.addView(brandLabel)
        body.addView(label("哪种支付更划算？", 28, ink, true).apply { setPadding(0, dp(7), 0, dp(3)) })
        body.addView(label("输入金额，比较支付宝红包与微信支付的实际支出。", 13, muted, false).apply { setPadding(0, 0, 0, dp(18)) })

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; background = shape(Color.rgb(236, 237, 231), 16); setPadding(dp(4), dp(4), dp(4), dp(4)) }
        val calcTab = label("实时比价", 14, ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(11), 0, dp(11)); setOnClickListener { selectTab(0) } }
        val tableTab = label("打平对照", 14, muted, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(11), 0, dp(11)); setOnClickListener { selectTab(1) } }
        tabs.addView(calcTab, LinearLayout.LayoutParams(0, -2, 1f)); tabs.addView(tableTab, LinearLayout.LayoutParams(0, -2, 1f))
        body.addView(tabs)
        body.tag = arrayOf(calcTab, tableTab)

        val inputs = card()
        inputs.addView(sectionTitle("本次消费"))
        val saved = getSharedPreferences("settings", MODE_PRIVATE)
        val currencyRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        spendCurrency = currencySpinner(saved.getString("spendCurrency", "PLN") ?: "PLN")
        voucherCurrency = currencySpinner(saved.getString("voucherCurrency", "CNY") ?: "CNY")
        currencyRow.addView(fieldColumn("消费币种", spendCurrency), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        currencyRow.addView(fieldColumn("红包币种", voucherCurrency), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        inputs.addView(currencyRow)
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        plnField = input("60", "PLN")
        voucherField = input("1", "CNY")
        top.addView(fieldColumn("消费金额", plnField), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        top.addView(fieldColumn("支付宝红包", voucherField), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        inputs.addView(top)
        body.addView(inputs, marginTop(16))

        val result = card()
        result.addView(label("支付建议", 12, muted, true))
        advice = label("推荐微信支付", 22, green, true).apply { setPadding(0, dp(6), 0, dp(3)) }
        result.addView(advice)
        diff = label("比另一种方式省 ¥0.00", 13, muted, false)
        result.addView(diff)
        val totals = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(17), 0, 0) }
        val a = totalCard("支付宝实付", "¥0.00")
        val w = totalCard("微信实付", "¥0.00")
        aliTotal = a.second; wxTotal = w.second
        totals.addView(a.first, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        totals.addView(w.first, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
        result.addView(totals)
        body.addView(result, marginTop(12))

        val rates = card()
        rates.addView(sectionTitle("汇率参数", "点击数值可编辑"))
        val rateRows = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        masterField = input("1.6400679", "CNY / PLN")
        wechatField = input("1.621", "CNY / PLN")
        rateRows.addView(fieldColumn("支付宝 · 万事达", masterField), LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        rateRows.addView(fieldColumn("微信支付", wechatField), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        rates.addView(rateRows)
        val rateNoteRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        liveRateNote = label("实时汇率加载中…", 11, muted, false).apply { setLineSpacing(dp(2).toFloat(), 1f) }
        refreshRateButton = label("刷新汇率", 11, green, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = shape(Color.rgb(228, 239, 234), 9)
            setOnClickListener { fetchLiveRate(applyToFields = true) }
        }
        rateNoteRow.addView(liveRateNote, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        rateNoteRow.addView(refreshRateButton)
        rates.addView(rateNoteRow)
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; background = shape(Color.rgb(245, 246, 242), 13); setPadding(dp(4), dp(4), dp(4), dp(4)) }
        modeManual = label("手动设置", 12, muted, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(9), 0, dp(9)); setOnClickListener { setRateMode(0) } }
        modeLookup = label("官网查询后带入", 12, muted, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(9), 0, dp(9)); setOnClickListener { setRateMode(1) } }
        modeRow.addView(modeManual, LinearLayout.LayoutParams(0, -2, 1f)); modeRow.addView(modeLookup, LinearLayout.LayoutParams(0, -2, 1f))
        rates.addView(modeRow, marginTop(13))
        providerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(11), 0, dp(5)) }
        providerRow.addView(label("查询来源", 12, muted, false), LinearLayout.LayoutParams(0, -2, 1f))
        providerVisa = label("Visa", 12, muted, true).apply { gravity = Gravity.CENTER; setPadding(dp(13), dp(7), dp(13), dp(7)); setOnClickListener { setRateProvider(0) } }
        providerMastercard = label("Mastercard", 12, muted, true).apply { gravity = Gravity.CENTER; setPadding(dp(13), dp(7), dp(13), dp(7)); setOnClickListener { setRateProvider(1) } }
        providerRow.addView(providerVisa); providerRow.addView(providerMastercard)
        rates.addView(providerRow)
        queryButton = label("打开${if (rateProvider == 0) "Visa" else "Mastercard"}官方汇率计算器 ↗", 13, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(12)); background = shape(ink, 12)
            setOnClickListener { openRateCalculator() }
        }
        rates.addView(queryButton)
        rateModeNote = label("", 11, muted, false).apply { setPadding(0, dp(9), 0, 0); setLineSpacing(dp(2).toFloat(), 1f) }
        rates.addView(rateModeNote)
        refreshRateModeUi()
        breakEven = label("打平点：¥1.00 红包 ≈ 52.44 PLN", 13, green, true).apply { setPadding(0, dp(14), 0, 0) }
        rates.addView(breakEven)
        body.addView(rates, marginTop(12))

        val table = card()
        val tableTitle = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(13)) }
        tableTitle.addView(label("红包金额打平表", 15, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        tableNote = label("红包 × 0.1 ${spendCode()} → 打平消费额", 10, muted, false).apply { gravity = Gravity.RIGHT }
        tableTitle.addView(tableNote)
        table.addView(tableTitle)
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(8), dp(9), dp(8), dp(9)); setBackgroundColor(Color.rgb(245, 246, 242)) }
        couponHeader = label("红包", 11, muted, true)
        breakEvenHeader = label("打平金额", 11, muted, true).apply { gravity = Gravity.RIGHT }
        header.addView(couponHeader, weight(1f)); header.addView(breakEvenHeader, weight(1f))
        table.addView(header)
        tableBody = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        table.addView(tableBody)
        body.addView(table, marginTop(12))
        body.addView(label("计算说明", 12, muted, true).apply { setPadding(2, dp(17), 0, dp(4)) })
        calculationNote = label("", 12, muted, false).apply { setLineSpacing(dp(3).toFloat(), 1f); setPadding(2, 0, 2, dp(8)) }
        body.addView(calculationNote)
        body.addView(label("更新说明 (v1.1)", 12, muted, true).apply { setPadding(2, dp(10), 0, dp(4)) })
        body.addView(label("• 接入按小时更新的实时参考汇率及多数据源自动回退，解决周末仅显示工作日汇率的问题。\n• 新增「刷新汇率」按钮与切回前台自动检查更新，并保留手动编辑的汇率。", 12, muted, false).apply { setLineSpacing(dp(3).toFloat(), 1f); setPadding(2, 0, 2, dp(8)) })

        listOf(plnField, voucherField, masterField, wechatField).forEach { edit ->
            edit.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (!isProgrammaticRateUpdate && (edit === masterField || edit === wechatField)) {
                        ratesEditedManually = true
                    }
                    updateResults()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        lastCurrencyPair = Pair(spendCode(), voucherCode())
        val currencyListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val pair = Pair(spendCode(), voucherCode())
                if (pair == lastCurrencyPair) return
                lastCurrencyPair = pair
                updateCurrencyHints()
                refreshRateModeUi()
                fetchLiveRate(applyToFields = true)
                updateResults()
            }
        }
        spendCurrency.onItemSelectedListener = currencyListener
        voucherCurrency.onItemSelectedListener = currencyListener
        updateCurrencyHints()
        fetchLiveRate(applyToFields = true)
    }

    private fun currencySpinner(selected: String) = Spinner(this).apply {
        val labels = currencyCodes.map { "$it · ${currencyNames[it] ?: it}" }
        adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, labels)
        setSelection(currencyCodes.indexOf(selected).coerceAtLeast(0))
    }

    private fun spendCode() = currencyCodes.getOrElse(if (::spendCurrency.isInitialized) spendCurrency.selectedItemPosition else 0) { "PLN" }
    private fun voucherCode() = currencyCodes.getOrElse(if (::voucherCurrency.isInitialized) voucherCurrency.selectedItemPosition else 1) { "CNY" }

    private fun updateCurrencyHints() {
        if (!::plnField.isInitialized) return
        plnField.hint = spendCode()
        voucherField.hint = voucherCode()
        masterField.hint = "${voucherCode()} / ${spendCode()}"
        wechatField.hint = "${voucherCode()} / ${spendCode()}"
        if (::couponHeader.isInitialized) {
            couponHeader.text = "红包 (${voucherCode()})"
            breakEvenHeader.text = "打平金额 (${spendCode()})"
            tableNote.text = "红包 × 0.1 ${voucherCode()} → 打平消费额"
            calculationNote.text = "支付宝实付 = ${spendCode()} × 支付宝汇率 − 红包；微信实付 = ${spendCode()} × 微信汇率。打平金额 = 红包 ÷ 两种汇率之差。"
        }
    }

    private data class RateResult(val rate: Double, val label: String)

    override fun onResume() {
        super.onResume()
        if (!::liveRateNote.isInitialized) return
        val now = System.currentTimeMillis()
        val today = currentDayString()
        val shouldRefresh = now - lastAttemptTimeMs > 2000L &&
            (lastSuccessTimeMs == 0L || today != lastFetchDay || now - lastSuccessTimeMs > 10 * 60 * 1000L)
        if (shouldRefresh) {
            fetchLiveRate(applyToFields = !ratesEditedManually)
        }
    }

    private fun currentDayString(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun setRateFields(rateText: String) {
        isProgrammaticRateUpdate = true
        try {
            masterField.setText(rateText)
            wechatField.setText(rateText)
            ratesEditedManually = false
        } finally {
            isProgrammaticRateUpdate = false
        }
    }

    private fun fetchLiveRate(applyToFields: Boolean = true) {
        if (!::liveRateNote.isInitialized) return
        val base = spendCode()
        val quote = voucherCode()
        val request = ++rateRequestId
        lastAttemptTimeMs = System.currentTimeMillis()
        if (base == quote) {
            currentRate = 1.0
            lastSuccessTimeMs = lastAttemptTimeMs
            lastFetchDay = currentDayString()
            if (applyToFields) setRateFields("1.0")
            liveRateNote.text = "1 $base = 1 $quote"
            refreshRateButton.isEnabled = true
            refreshRateButton.alpha = 1f
            updateResults()
            return
        }
        refreshRateButton.isEnabled = false
        refreshRateButton.alpha = 0.5f
        liveRateNote.text = "正在获取 $base → $quote 实时参考汇率…"
        Thread {
            val result = fetchLatestRate(base, quote)
            Handler(Looper.getMainLooper()).post {
                if (request != rateRequestId) return@post
                refreshRateButton.isEnabled = true
                refreshRateButton.alpha = 1f
                if (result != null) {
                    currentRate = result.rate
                    lastSuccessTimeMs = System.currentTimeMillis()
                    lastFetchDay = currentDayString()
                    val formatted = String.format(Locale.US, "%.6f", currentRate)
                    if (applyToFields) setRateFields(formatted)
                    val suffix = if (applyToFields) "；支付渠道实际汇率可能不同。" else "；当前保留手动输入，点击“刷新汇率”可填入。"
                    liveRateNote.text = "实时参考汇率（${result.label}）：1 $base = $formatted $quote$suffix"
                    updateResults()
                } else {
                    liveRateNote.text = "汇率获取失败，保留当前输入值；请检查网络或点击“刷新汇率”。"
                }
            }
        }.start()
    }

    private fun fetchLatestRate(base: String, quote: String): RateResult? {
        requestJson("https://api.exchangerate.fun/latest?base=$base")?.let { json ->
            val rate = json.optJSONObject("rates")?.optDouble(quote)?.takeIf { !it.isNaN() && it > 0.0 }
            if (rate != null) {
                val ts = json.optLong("timestamp", 0L)
                val label = if (ts > 0L) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ts * 1000L))
                } else "实时"
                return RateResult(rate, label)
            }
        }
        requestJson("https://api.frankfurter.dev/v2/rate/$base/$quote")?.let { json ->
            val rate = json.optDouble("rate").takeIf { !it.isNaN() && it > 0.0 }
            if (rate != null) {
                val date = json.optString("date").ifBlank { "最新" }
                return RateResult(rate, "$date · 参考")
            }
        }
        val baseLower = base.lowercase(Locale.US)
        val quoteLower = quote.lowercase(Locale.US)
        requestJson("https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/$baseLower.json")?.let { json ->
            val rate = json.optJSONObject(baseLower)?.optDouble(quoteLower)?.takeIf { !it.isNaN() && it > 0.0 }
            if (rate != null) {
                val date = json.optString("date").ifBlank { "最新" }
                return RateResult(rate, "$date · 参考")
            }
        }
        requestJson("https://api.frankfurter.dev/v1/latest?base=$base&symbols=$quote")?.let { json ->
            val rate = json.optJSONObject("rates")?.optDouble(quote)?.takeIf { !it.isNaN() && it > 0.0 }
            if (rate != null) {
                val date = json.optString("date").ifBlank { "工作日" }
                return RateResult(rate, "$date · 工作日")
            }
        }
        return null
    }

    private fun requestJson(urlString: String): JSONObject? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (connection.responseCode !in 200..299) return null
            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(bodyText)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun selectTab(which: Int) {
        tab = which
        val tabs = body.tag as Array<*>
        (tabs[0] as TextView).apply { background = if (which == 0) shape(Color.WHITE, 12) else null; setTextColor(if (which == 0) ink else muted) }
        (tabs[1] as TextView).apply { background = if (which == 1) shape(Color.WHITE, 12) else null; setTextColor(if (which == 1) ink else muted) }
        val scroll = body.parent as ScrollView
        if (which == 1) scroll.post { scroll.smoothScrollTo(0, tableBody.top) } else scroll.post { scroll.smoothScrollTo(0, 0) }
    }

    private fun setRateMode(mode: Int) {
        rateMode = mode
        refreshRateModeUi()
        saveRateSettings()
    }

    private fun setRateProvider(provider: Int) {
        rateProvider = provider
        refreshRateModeUi()
        saveRateSettings()
    }

    private fun refreshRateModeUi() {
        if (!::modeManual.isInitialized) return
        modeManual.background = if (rateMode == 0) shape(Color.WHITE, 10) else null
        modeManual.setTextColor(if (rateMode == 0) ink else muted)
        modeLookup.background = if (rateMode == 1) shape(Color.WHITE, 10) else null
        modeLookup.setTextColor(if (rateMode == 1) ink else muted)
        providerVisa.background = if (rateProvider == 0) shape(Color.rgb(228, 239, 234), 10) else null
        providerVisa.setTextColor(if (rateProvider == 0) green else muted)
        providerMastercard.background = if (rateProvider == 1) shape(Color.rgb(228, 239, 234), 10) else null
        providerMastercard.setTextColor(if (rateProvider == 1) green else muted)
        val button = ratesQueryButton()
        button.text = "打开${if (rateProvider == 0) "Visa" else "Mastercard"}官方汇率计算器 ↗"
        providerRow.visibility = if (rateMode == 1) View.VISIBLE else View.GONE
        button.visibility = if (rateMode == 1) View.VISIBLE else View.GONE
        rateModeNote.text = if (rateMode == 1) {
            "在官网选择 ${spendCode()} → ${voucherCode()}，查询后将对应汇率填入上方相应栏位。官网结果为估算值，实际入账汇率及发卡行费用可能不同。"
        } else {
            "手动输入支付宝与微信采用的 ${spendCode()} → ${voucherCode()} 汇率。也可在官网查询后切换到此模式填入。"
        }
    }

    private fun ratesQueryButton(): TextView = queryButton

    private fun openRateCalculator() {
        val url = if (rateProvider == 0) {
            "https://www.visa.com/en-us/personal/travel/exchange-rate-calculator"
        } else {
            "https://www.mastercard.com/global/en/personal/get-support/currency-exchange-rate-converter.html"
        }
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun saveRateSettings() {
        getSharedPreferences("settings", MODE_PRIVATE).edit()
            .putInt("rateMode", rateMode).putInt("rateProvider", rateProvider).apply()
    }

    override fun onPause() {
        if (::plnField.isInitialized) {
            getSharedPreferences("settings", MODE_PRIVATE).edit()
                .putString("pln", plnField.text.toString())
                .putString("voucher", voucherField.text.toString())
                .putString("master", masterField.text.toString())
                .putString("wechat", wechatField.text.toString())
                .putString("spendCurrency", spendCode())
                .putString("voucherCurrency", voucherCode())
                .putInt("rateMode", rateMode).putInt("rateProvider", rateProvider).apply()
        }
        super.onPause()
    }

    private fun updateResults() {
        if (!::plnField.isInitialized) return
        val pln = value(plnField, 60.0).coerceAtLeast(0.0)
        val voucher = value(voucherField, 1.0).coerceAtLeast(0.0)
        val master = value(masterField, 1.6400679).coerceAtLeast(0.0)
        val wechat = value(wechatField, 1.621).coerceAtLeast(0.0)
        val ali = pln * master - voucher
        val wx = pln * wechat
        val delta = ali - wx
        val fmt = { n: Double -> String.format(Locale.US, "%.2f", n) }
        aliTotal.text = "${fmt(ali.coerceAtLeast(0.0))} ${voucherCode()}"
        wxTotal.text = "${fmt(wx)} ${voucherCode()}"
        when {
            abs(delta) < 0.005 -> { advice.text = "两种方式几乎相同"; advice.setTextColor(ink); diff.text = "本次实付差额小于 0.01 ${voucherCode()}" }
            delta < 0 -> { advice.text = "推荐支付宝"; advice.setTextColor(green); diff.text = "比微信支付省 ${fmt(abs(delta))} ${voucherCode()}" }
            else -> { advice.text = "推荐微信支付"; advice.setTextColor(green); diff.text = "比支付宝省 ${fmt(delta)} ${voucherCode()}" }
        }
        val rateDiff = master - wechat
        if (rateDiff > 0) breakEven.text = "打平点：${fmt(voucher)} ${voucherCode()} 红包 ≈ ${fmt(voucher / rateDiff)} ${spendCode()}"
        else breakEven.text = "当前汇率下无有限打平点"
        tableBody.removeAllViews()
        for (i in 1..20) {
            val coupon = i / 10.0
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(8), dp(9), dp(8), dp(9)); if (i % 2 == 0) setBackgroundColor(Color.rgb(250, 250, 247)) }
            row.addView(label("${fmt(coupon)} ${voucherCode()}", 13, ink, false), weight(1f))
            val result = if (rateDiff > 0) "${fmt(coupon / rateDiff)} ${spendCode()}" else "—"
            row.addView(label(result, 13, if (i == 10) green else ink, i == 10).apply { gravity = Gravity.RIGHT }, weight(1f))
            tableBody.addView(row)
            val divider = View(this).apply { setBackgroundColor(line) }
            tableBody.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
        }
    }

    private fun totalCard(title: String, amount: String): Pair<LinearLayout, TextView> {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = shape(Color.rgb(247, 248, 245), 14); setPadding(dp(12), dp(11), dp(12), dp(12)) }
        box.addView(label(title, 11, muted, false))
        val value = label(amount, 19, ink, true).apply { setPadding(0, dp(4), 0, 0) }
        box.addView(value)
        return Pair(box, value)
    }

    private fun fieldColumn(title: String, edit: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(label(title, 11, muted, false).apply { setPadding(0, 0, 0, dp(6)) })
        addView(edit)
    }

    private fun input(initial: String, suffix: String) = EditText(this).apply {
        val key = when (initial) { "60" -> "pln"; "1" -> "voucher"; "1.6400679" -> "master"; else -> "wechat" }
        val savedValue = getSharedPreferences("settings", MODE_PRIVATE).getString(key, initial) ?: initial
        setText(savedValue); textSize = 16f; setTextColor(ink); setSingleLine(true); gravity = Gravity.CENTER_VERTICAL
        inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        imeOptions = EditorInfo.IME_ACTION_DONE
        setPadding(dp(12), dp(11), dp(8), dp(11)); background = shape(Color.rgb(248, 249, 246), 12, line)
        setCompoundDrawablePadding(dp(3)); setHint(suffix)
    }

    private fun card() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = shape(Color.WHITE, 18); setPadding(dp(16), dp(16), dp(16), dp(16)); elevation = dp(1).toFloat() }
    private fun sectionTitle(title: String, note: String? = null) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(13))
        addView(label(title, 15, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
        if (note != null) addView(label(note, 10, muted, false).apply { gravity = Gravity.RIGHT })
    }
    private fun label(text: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun shape(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); if (stroke != null) setStroke(dp(1), stroke)
    }
    private fun marginTop(top: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun weight(value: Float) = LinearLayout.LayoutParams(0, -2, value)
    private fun value(field: EditText, fallback: Double): Double = field.text.toString().toDoubleOrNull() ?: fallback
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}
