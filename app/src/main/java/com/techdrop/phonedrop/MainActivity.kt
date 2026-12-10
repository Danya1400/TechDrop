package com.techdrop.phonedrop

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import kotlin.random.Random

private data class Phone(
    val id: String,
    val model: String,
    val rarity: String,
    val price: Int,
    val weight: Int
)

private data class Case(
    val id: String,
    val name: String,
    val cost: Int,
    val description: String,
    val phones: List<Phone>
)

class MainActivity : Activity() {
    private val backgroundColor = Color.rgb(17, 17, 27)
    private val cardColor = Color.rgb(29, 29, 44)
    private val mutedColor = Color.rgb(163, 163, 184)
    private val accentColor = Color.rgb(139, 92, 246)
    private val greenColor = Color.rgb(52, 211, 153)
    private val prefs by lazy { getSharedPreferences("phone_drop", MODE_PRIVATE) }

    private val cases = listOf(
        Case(
            id = "daily",
            name = "Стартовый",
            cost = 100,
            description = "Начни коллекцию — внутри популярные модели.",
            phones = listOf(
                Phone("a15", "Samsung Galaxy A15", "Обычный", 40, 45),
                Phone("redmi13", "Redmi Note 13", "Обычный", 65, 30),
                Phone("pixel6a", "Google Pixel 6a", "Редкий", 90, 15),
                Phone("iphone12", "iPhone 12", "Эпический", 180, 8),
                Phone("iphone14pro", "iPhone 14 Pro", "Легендарный", 500, 2)
            )
        ),
        Case(
            id = "pro",
            name = "Премиум",
            cost = 400,
            description = "Больше шансов на флагманские телефоны.",
            phones = listOf(
                Phone("pixel8", "Google Pixel 8", "Обычный", 250, 42),
                Phone("s23", "Samsung Galaxy S23", "Редкий", 330, 30),
                Phone("iphone13", "iPhone 13", "Редкий", 400, 18),
                Phone("iphone15", "iPhone 15", "Эпический", 650, 8),
                Phone("iphone16pro", "iPhone 16 Pro", "Легендарный", 1600, 2)
            )
        ),
        Case(
            id = "elite",
            name = "Ультра",
            cost = 1200,
            description = "Редкие флагманы и самые дорогие модели.",
            phones = listOf(
                Phone("s24", "Samsung Galaxy S24", "Обычный", 750, 40),
                Phone("iphone15pro", "iPhone 15 Pro", "Редкий", 1000, 30),
                Phone("pixel9pro", "Google Pixel 9 Pro", "Эпический", 1350, 20),
                Phone("fold6", "Samsung Galaxy Z Fold6", "Эпический", 2200, 8),
                Phone("iphone16promax", "iPhone 16 Pro Max", "Легендарный", 4000, 2)
            )
        )
    )

    private var balance = 1500
    private var selectedCaseId = "daily"
    private var inventory = mutableMapOf<String, Int>()
    private var pendingPhone: Phone? = null
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        loadGame()
        render()
    }

    private fun loadGame() {
        balance = prefs.getInt("balance", 1500)
        val savedInventory = prefs.getString("inventory", "{}") ?: "{}"
        val json = JSONObject(savedInventory)
        val allPhones = cases.flatMap { it.phones }.associateBy { it.id }
        pendingPhone = allPhones[prefs.getString("pendingPhone", "")]
        for (key in json.keys()) {
            if (key in allPhones) {
                val count = json.optInt(key, 0)
                if (count > 0) inventory[key] = count
            }
        }
    }

    private fun saveGame() {
        val json = JSONObject()
        inventory.forEach { (id, count) -> json.put(id, count) }
        prefs.edit()
            .putInt("balance", balance)
            .putString("inventory", json.toString())
            .putString("pendingPhone", pendingPhone?.id.orEmpty())
            .apply()
    }

    private fun render() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(backgroundColor)
            isFillViewport = true
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }
        scroll.addView(content)
        setContentView(scroll)

        addText("📱  PhoneDrop", 28, Color.WHITE, bold = true, bottom = 4)
        addText("Открывай кейсы и собирай телефоны", 14, mutedColor, bottom = 20)
        addBalanceCard()
        addSectionTitle("ВЫБЕРИ КЕЙС")
        addCasePicker()
        addSelectedCase()
        pendingPhone?.let { addRevealCard(it) }
        addInventory()
    }

    private fun addBalanceCard() {
        val card = panel()
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        val label = vertical()
        label.addView(text("ТВОИ МОНЕТЫ", 12, mutedColor, bold = true))
        label.addView(text("🪙  ${format(balance)}", 25, Color.WHITE, bold = true))
        card.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(text("ИГРАЙ БЕСПЛАТНО", 10, greenColor, bold = true))
        content.addView(card, marginBottom(20))
    }

    private fun addSectionTitle(title: String) {
        content.addView(text(title, 12, mutedColor, bold = true), marginBottom(10))
    }

    private fun addCasePicker() {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val horizontal = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
        cases.forEach { case ->
            val selected = case.id == selectedCaseId
            val button = Button(this).apply {
                text = case.name
                textSize = 13f
                isAllCaps = false
                setTextColor(if (selected) Color.WHITE else mutedColor)
                background = rounded(if (selected) accentColor else cardColor, 14)
                setPadding(dp(14), 0, dp(14), 0)
                minHeight = dp(48)
                minWidth = 0
                stateListAnimator = null
                setOnClickListener {
                    if (pendingPhone == null) {
                        selectedCaseId = case.id
                        render()
                    }
                }
            }
            row.addView(button, LinearLayout.LayoutParams(-2, dp(48)).apply {
                marginEnd = dp(8)
            })
        }
        content.addView(horizontal, marginBottom(12))
    }

    private fun addSelectedCase() {
        val case = cases.first { it.id == selectedCaseId }
        val card = panel()
        card.addView(text("📦", 42, Color.WHITE, bottom = 4))
        card.addView(text(case.name, 22, Color.WHITE, bold = true, bottom = 4))
        card.addView(text(case.description, 14, mutedColor, bottom = 12))

        val oddsText = case.phones.joinToString("\n") { phone ->
            "${rarityMark(phone.rarity)} ${phone.rarity} · ${phone.weight}%  —  ${phone.model}"
        }
        card.addView(text(oddsText, 13, Color.rgb(214, 214, 227), bottom = 16))

        val openButton = Button(this).apply {
            text = if (pendingPhone == null) "ОТКРЫТЬ · 🪙 ${format(case.cost)}"
            else "СНАЧАЛА ЗАБЕРИ ВЫПАВШИЙ ТЕЛЕФОН"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(if (pendingPhone == null) accentColor else Color.DKGRAY, 14)
            isEnabled = pendingPhone == null
            setOnClickListener { openCase(case) }
        }
        card.addView(openButton, LinearLayout.LayoutParams(-1, dp(54)))
        if (balance < case.cost && pendingPhone == null) {
            card.addView(text("Не хватает монет — продавай телефоны из коллекции.", 12, mutedColor, top = 8))
        }
        content.addView(card, marginBottom(20))
    }

    private fun openCase(case: Case) {
        if (pendingPhone != null) return
        if (balance < case.cost) {
            toast("Не хватает монет для этого кейса")
            return
        }
        balance -= case.cost
        val roll = Random.nextInt(100)
        var total = 0
        pendingPhone = case.phones.first { phone ->
            total += phone.weight
            roll < total
        }
        saveGame()
        render()
    }

    private fun addRevealCard(phone: Phone) {
        val card = panel().apply {
            background = rounded(Color.rgb(47, 37, 73), 18)
        }
        card.addView(text("ТЕБЕ ВЫПАЛО!", 12, Color.rgb(196, 181, 253), bold = true, bottom = 8))
        card.addView(text("📱", 48, Color.WHITE, bottom = 4))
        card.addView(text(phone.model, 21, Color.WHITE, bold = true, bottom = 4))
        card.addView(text("${rarityMark(phone.rarity)} ${phone.rarity}  ·  цена ${format(phone.price)} монет", 14, Color.rgb(221, 214, 254), bottom = 14))
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sell = Button(this).apply {
            text = "Продать · ${format(phone.price)}"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.rgb(12, 40, 31))
            background = rounded(greenColor, 12)
            setOnClickListener {
                balance += phone.price
                pendingPhone = null
                saveGame()
                render()
                toast("Телефон продан")
            }
        }
        val keep = Button(this).apply {
            text = "В коллекцию"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(accentColor, 12)
            setOnClickListener {
                inventory[phone.id] = (inventory[phone.id] ?: 0) + 1
                pendingPhone = null
                saveGame()
                render()
                toast("Телефон добавлен в коллекцию")
            }
        }
        buttons.addView(sell, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
        buttons.addView(keep, LinearLayout.LayoutParams(0, dp(48), 1f))
        card.addView(buttons)
        content.addView(card, marginBottom(20))
    }

    private fun addInventory() {
        addSectionTitle("МОЯ КОЛЛЕКЦИЯ")
        val owned = inventory.mapNotNull { (id, count) ->
            cases.asSequence().flatMap { it.phones.asSequence() }
                .firstOrNull { it.id == id }?.let { it to count }
        }
        val totalCount = owned.sumOf { it.second }
        val totalValue = owned.sumOf { (phone, count) -> phone.price * count }

        if (owned.isEmpty()) {
            val empty = panel()
            empty.addView(text("Здесь пока пусто", 16, Color.WHITE, bold = true, bottom = 4))
            empty.addView(text("Оставь выпавший телефон себе — и он появится здесь.", 13, mutedColor))
            content.addView(empty)
            return
        }

        val summary = panel()
        summary.addView(text("$totalCount телефонов  ·  стоимость ${format(totalValue)} 🪙", 14, Color.WHITE, bold = true))
        content.addView(summary, marginBottom(8))

        owned.forEach { (phone, count) ->
            val row = panel().apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val details = vertical()
            details.addView(text("${phone.model} ×$count", 14, Color.WHITE, bold = true))
            details.addView(text("${phone.rarity} · ${format(phone.price)} за штуку", 12, mutedColor, top = 3))
            row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
            val sellAllValue = phone.price * count
            val sell = Button(this).apply {
                text = "Продать\n${format(sellAllValue)}"
                textSize = 11f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(Color.rgb(73, 54, 43), 10)
                setOnClickListener {
                    balance += sellAllValue
                    inventory.remove(phone.id)
                    saveGame()
                    render()
                    toast("Телефоны проданы")
                }
            }
            row.addView(sell, LinearLayout.LayoutParams(dp(104), dp(52)).apply { marginStart = dp(8) })
            content.addView(row, marginBottom(8))
        }
    }

    private fun panel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(cardColor, 18)
    }

    private fun vertical() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun addText(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean = false,
        bottom: Int = 0
    ) {
        content.addView(text(value, size, color, bold = bold), marginBottom(bottom))
    }

    private fun text(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean = false,
        top: Int = 0,
        bottom: Int = 0
    ) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        if (top > 0 || bottom > 0) setPadding(0, dp(top), 0, dp(bottom))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun marginBottom(value: Int) = LinearLayout.LayoutParams(-1, -2).apply {
        if (value > 0) bottomMargin = dp(value)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun format(value: Int) = "%,d".format(value).replace(',', ' ')

    private fun rarityMark(rarity: String) = when (rarity) {
        "Легендарный" -> "🟠"
        "Эпический" -> "🟣"
        "Редкий" -> "🔵"
        else -> "⚪"
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}
