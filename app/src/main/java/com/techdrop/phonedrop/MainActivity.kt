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
    private var selectedScreen = "cases"
    private var inventory = mutableMapOf<String, Int>()
    private var pendingPhone: Phone? = null
    private var selectedUpgradeSourceId: String? = null
    private var selectedUpgradeTargetId: String? = null
    private val contractSelection = mutableMapOf<String, Int>()
    private var xp = 0
    private var lastDailyClaimDay = -1L
    private val allPhones by lazy { cases.flatMap { it.phones } }
    private val ranks = listOf(
        "Бронза" to 0,
        "Серебро" to 100,
        "Золото" to 300,
        "Платина" to 700,
        "Бриллиант" to 1500
    )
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
        xp = prefs.getInt("xp", 0)
        lastDailyClaimDay = prefs.getLong("last_daily_claim_day", -1L)
        val savedInventory = prefs.getString("inventory", "{}") ?: "{}"
        val json = JSONObject(savedInventory)
        val phoneById = allPhones.associateBy { it.id }
        pendingPhone = phoneById[prefs.getString("pendingPhone", "")]
        for (key in json.keys()) {
            if (key in phoneById) {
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
            .putInt("xp", xp)
            .putLong("last_daily_claim_day", lastDailyClaimDay)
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
        addText("Кейсы, апгрейды и коллекция телефонов", 14, mutedColor, bottom = 16)
        addBalanceCard()
        addNavigation()
        pendingPhone?.let { addRevealCard(it) }
        when (selectedScreen) {
            "upgrade" -> addUpgradeScreen()
            "contract" -> addContractScreen()
            "profile" -> addProfileScreen()
            else -> addCasesScreen()
        }
    }

    private fun addNavigation() {
        val tabs = listOf(
            "cases" to "Кейсы",
            "upgrade" to "Апгрейд",
            "contract" to "Контракт",
            "profile" to "Профиль"
        )
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val horizontal = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
        tabs.forEach { (screen, title) ->
            val selected = selectedScreen == screen
            val button = Button(this).apply {
                text = title
                textSize = 12f
                isAllCaps = false
                setTextColor(if (selected) Color.WHITE else mutedColor)
                background = rounded(if (selected) accentColor else cardColor, 12)
                stateListAnimator = null
                setOnClickListener {
                    selectedScreen = screen
                    render()
                }
            }
            row.addView(button, LinearLayout.LayoutParams(dp(96), dp(44)).apply {
                marginEnd = dp(8)
            })
        }
        content.addView(horizontal, marginBottom(16))
    }

    private fun addCasesScreen() {
        addSectionTitle("ВЫБЕРИ КЕЙС")
        addCasePicker()
        addSelectedCase()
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
                    selectedCaseId = case.id
                    render()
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
                settleCaseDrop(keep = false)
            }
        }
        val keep = Button(this).apply {
            text = "В коллекцию"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(accentColor, 12)
            setOnClickListener {
                settleCaseDrop(keep = true)
            }
        }
        buttons.addView(sell, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
        buttons.addView(keep, LinearLayout.LayoutParams(0, dp(48), 1f))
        card.addView(buttons)
        content.addView(card, marginBottom(20))
    }

    private fun settleCaseDrop(keep: Boolean) {
        val phone = pendingPhone ?: return
        if (keep) {
            inventory[phone.id] = (inventory[phone.id] ?: 0) + 1
        } else {
            balance += phone.price
        }
        pendingPhone = null
        xp += 10
        saveGame()
        render()
        toast(if (keep) "Телефон добавлен в коллекцию · +10 XP" else "Телефон продан · +10 XP")
    }

    private fun addUpgradeScreen() {
        addSectionTitle("КОЛЕСО АПГРЕЙДА")
        val owned = ownedPhones()
        if (owned.isEmpty()) {
            addEmptyCard("Для апгрейда нужен телефон", "Открой кейс и оставь выпавшую модель себе.")
            return
        }
        if (owned.none { it.first.id == selectedUpgradeSourceId }) {
            selectedUpgradeSourceId = null
            selectedUpgradeTargetId = null
        }

        val intro = panel()
        intro.addView(text("🎡", 40, Color.WHITE, bottom = 4))
        intro.addView(text("Поставь телефон на кон", 18, Color.WHITE, bold = true, bottom = 4))
        intro.addView(text(
            "Выбери модель подороже. При неудаче исходный телефон будет потерян. Шанс показывается до запуска.",
            13, mutedColor
        ))
        content.addView(intro, marginBottom(12))

        addSectionTitle("1 · ВЫБЕРИ СВОЙ ТЕЛЕФОН")
        owned.forEach { (phone, count) ->
            val selected = selectedUpgradeSourceId == phone.id
            val button = Button(this).apply {
                text = "${if (selected) "✓ " else ""}${phone.model} ×$count  ·  ${format(phone.price)} 🪙"
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(if (selected) accentColor else cardColor, 12)
                setOnClickListener {
                    selectedUpgradeSourceId = phone.id
                    selectedUpgradeTargetId = null
                    render()
                }
            }
            content.addView(button, marginBottom(8))
        }

        val source = allPhones.firstOrNull { it.id == selectedUpgradeSourceId } ?: return
        addSectionTitle("2 · ВЫБЕРИ ЦЕЛЕВОЙ ТЕЛЕФОН")
        val targets = allPhones
            .filter { it.price > source.price }
            .sortedBy { it.price }
            .take(8)
        if (targets.isEmpty()) {
            addEmptyCard("Нет доступной цели", "У этой модели нет телефона дороже для апгрейда.")
            return
        }
        targets.forEach { target ->
            val selected = selectedUpgradeTargetId == target.id
            val chance = upgradeChance(source, target)
            val button = Button(this).apply {
                text = "${if (selected) "✓ " else ""}${target.model}  ·  ${format(target.price)} 🪙  ·  ${chance.toInt()}%"
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(if (selected) Color.rgb(91, 61, 143) else cardColor, 12)
                setOnClickListener {
                    selectedUpgradeTargetId = target.id
                    render()
                }
            }
            content.addView(button, marginBottom(8))
        }

        val target = targets.firstOrNull { it.id == selectedUpgradeTargetId }
        if (target != null) {
            val wheel = text("🎡", 64, Color.WHITE)
            wheel.gravity = Gravity.CENTER
            content.addView(wheel, LinearLayout.LayoutParams(-1, dp(88)))
            val spinButton = Button(this).apply {
                text = "КРУТИТЬ · ШАНС ${upgradeChance(source, target).toInt()}%"
                textSize = 14f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(accentColor, 14)
                setOnClickListener {
                    isEnabled = false
                    wheel.animate()
                        .rotationBy(1080f)
                        .setDuration(900)
                        .withEndAction { resolveUpgrade(source, target) }
                        .start()
                }
            }
            content.addView(spinButton, LinearLayout.LayoutParams(-1, dp(54)).apply {
                topMargin = dp(8)
            })
        }
    }

    private fun upgradeChance(source: Phone, target: Phone): Double =
        (source.price * 80.0 / target.price).coerceIn(1.0, 75.0)

    private fun resolveUpgrade(source: Phone, target: Phone) {
        if ((inventory[source.id] ?: 0) <= 0 || target.price <= source.price) {
            toast("Не удалось запустить апгрейд: проверь выбранные телефоны")
            selectedUpgradeSourceId = null
            selectedUpgradeTargetId = null
            render()
            return
        }
        removePhone(source.id)
        val success = Random.nextDouble(100.0) < upgradeChance(source, target)
        if (success) inventory[target.id] = (inventory[target.id] ?: 0) + 1
        xp += 15
        selectedUpgradeSourceId = null
        selectedUpgradeTargetId = null
        saveGame()
        render()
        toast(if (success) "Успех! Выпал ${target.model} · +15 XP" else "Не повезло: телефон потерян · +15 XP")
    }

    private fun addContractScreen() {
        addSectionTitle("ТЕЛЕФОННЫЙ КОНТРАКТ")
        contractSelection.toMap().forEach { (id, selected) ->
            val available = inventory[id] ?: 0
            if (available == 0) contractSelection.remove(id)
            else if (selected > available) contractSelection[id] = available
        }
        val owned = ownedPhones()
        if (owned.isEmpty()) {
            addEmptyCard("Пока нечего объединять", "Собери несколько телефонов из кейсов.")
            return
        }

        val selectedCount = contractSelection.values.sum()
        val selectedValue = owned.sumOf { (phone, _) ->
            phone.price * (contractSelection[phone.id] ?: 0)
        }
        val info = panel()
        info.addView(text("Объедини минимум 2 телефона", 17, Color.WHITE, bold = true, bottom = 4))
        info.addView(text(
            "Выбрано: $selectedCount  ·  стоимость: ${format(selectedValue)} 🪙\n" +
                "Контракт заберёт выбранные телефоны и выдаст одну случайную модель не дороже их общей стоимости.",
            13, mutedColor
        ))
        content.addView(info, marginBottom(12))
        addSectionTitle("ВЫБЕРИ ТЕЛЕФОНЫ")

        owned.forEach { (phone, count) ->
            val selected = contractSelection[phone.id] ?: 0
            val row = panel().apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val details = vertical()
            details.addView(text(phone.model, 13, Color.WHITE, bold = true))
            details.addView(text("${format(phone.price)} 🪙 · в наличии $count", 11, mutedColor, top = 3))
            row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))

            val minus = Button(this).apply {
                text = "−"
                isAllCaps = false
                isEnabled = selected > 0
                setOnClickListener {
                    if (selected <= 1) contractSelection.remove(phone.id)
                    else contractSelection[phone.id] = selected - 1
                    render()
                }
            }
            row.addView(minus, LinearLayout.LayoutParams(dp(48), dp(44)).apply {
                marginStart = dp(4)
            })
            row.addView(text("$selected", 14, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(28), -2))
            val plus = Button(this).apply {
                text = "+"
                isAllCaps = false
                isEnabled = selected < count
                setOnClickListener {
                    contractSelection[phone.id] = selected + 1
                    render()
                }
            }
            row.addView(plus, LinearLayout.LayoutParams(dp(48), dp(44)).apply {
                marginStart = dp(4)
            })
            content.addView(row, marginBottom(8))
        }

        val craft = Button(this).apply {
            text = "СОБРАТЬ КОНТРАКТ"
            textSize = 14f
            isAllCaps = false
            isEnabled = selectedCount >= 2
            setTextColor(Color.WHITE)
            background = rounded(if (isEnabled) accentColor else Color.DKGRAY, 14)
            setOnClickListener { resolveContract() }
        }
        content.addView(craft, LinearLayout.LayoutParams(-1, dp(54)).apply {
            topMargin = dp(8)
        })
    }

    private fun resolveContract() {
        val selectedCount = contractSelection.values.sum()
        if (selectedCount < 2) {
            toast("Выбери минимум два телефона")
            return
        }
        val selectedValue = contractSelection.entries.sumOf { (id, count) ->
            val phone = allPhones.firstOrNull { it.id == id } ?: return@sumOf 0
            if ((inventory[id] ?: 0) < count) return@sumOf 0
            phone.price * count
        }
        val validSelection = contractSelection.all { (id, count) ->
            count > 0 && (inventory[id] ?: 0) >= count && allPhones.any { it.id == id }
        }
        if (!validSelection || selectedValue <= 0) {
            toast("Выбранные телефоны больше недоступны")
            contractSelection.clear()
            render()
            return
        }
        val possibleResults = allPhones.filter { it.price <= selectedValue }
        val result = possibleResults.randomOrNull()
        if (result == null) {
            toast("Для этой суммы нет доступного результата")
            return
        }
        contractSelection.forEach { (id, count) ->
            repeat(count) { removePhone(id) }
        }
        inventory[result.id] = (inventory[result.id] ?: 0) + 1
        contractSelection.clear()
        xp += 20
        saveGame()
        render()
        toast("Контракт готов: ${result.model} · +20 XP")
    }

    private fun addProfileScreen() {
        addSectionTitle("ПРОФИЛЬ И ПРОГРЕСС")
        val rankIndex = ranks.indexOfLast { xp >= it.second }.coerceAtLeast(0)
        val (rankName, rankStartXp) = ranks[rankIndex]
        val rankCard = panel()
        rankCard.addView(text("🏆  Ранг $rankName", 21, Color.WHITE, bold = true, bottom = 6))
        rankCard.addView(text("$xp XP всего", 14, Color.rgb(221, 214, 254), bottom = 6))
        val nextRank = ranks.getOrNull(rankIndex + 1)
        rankCard.addView(
            text(
                if (nextRank == null) "Достигнут максимальный ранг"
                else "До ранга ${nextRank.first}: ${nextRank.second - xp} XP",
                13, mutedColor
            )
        )
        content.addView(rankCard, marginBottom(12))

        val today = System.currentTimeMillis() / 86_400_000L
        val claimedToday = lastDailyClaimDay == today
        val dailyCard = panel()
        dailyCard.addView(text("🎁  ЕЖЕДНЕВНЫЙ БОНУС", 13, Color.rgb(196, 181, 253), bold = true, bottom = 6))
        dailyCard.addView(text("Забирай 150 монет и 20 XP раз в день.", 14, Color.WHITE, bottom = 12))
        val claim = Button(this).apply {
            text = if (claimedToday) "УЖЕ ПОЛУЧЕНО СЕГОДНЯ" else "ЗАБРАТЬ БОНУС"
            textSize = 13f
            isAllCaps = false
            isEnabled = !claimedToday
            setTextColor(Color.WHITE)
            background = rounded(if (claimedToday) Color.DKGRAY else greenColor, 12)
            setOnClickListener { claimDailyBonus() }
        }
        dailyCard.addView(claim, LinearLayout.LayoutParams(-1, dp(48)))
        content.addView(dailyCard, marginBottom(12))

        val totalValue = ownedPhones().sumOf { (phone, count) -> phone.price * count }
        val stats = panel()
        stats.addView(text("Стоимость коллекции", 13, mutedColor, bottom = 4))
        stats.addView(text("${format(totalValue)} 🪙", 20, Color.WHITE, bold = true))
        if (nextRank != null) {
            val progress = ((xp - rankStartXp).coerceAtLeast(0) * 100 /
                (nextRank.second - rankStartXp)).coerceIn(0, 100)
            stats.addView(text("Прогресс до следующего ранга: $progress%", 12, mutedColor, top = 8))
        }
        content.addView(stats)
    }

    private fun claimDailyBonus() {
        val today = System.currentTimeMillis() / 86_400_000L
        if (lastDailyClaimDay == today) {
            toast("Ежедневный бонус уже получен")
            return
        }
        lastDailyClaimDay = today
        balance += 150
        xp += 20
        saveGame()
        render()
        toast("Получено 150 монет и 20 XP")
    }

    private fun ownedPhones(): List<Pair<Phone, Int>> = inventory.mapNotNull { (id, count) ->
        allPhones.firstOrNull { it.id == id }?.let { it to count }
    }

    private fun removePhone(id: String) {
        val count = inventory[id] ?: return
        if (count <= 1) inventory.remove(id) else inventory[id] = count - 1
    }

    private fun addEmptyCard(title: String, description: String) {
        val empty = panel()
        empty.addView(text(title, 16, Color.WHITE, bold = true, bottom = 4))
        empty.addView(text(description, 13, mutedColor))
        content.addView(empty)
    }

    private fun addInventory() {
        addSectionTitle("МОЯ КОЛЛЕКЦИЯ")
        val owned = ownedPhones()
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
