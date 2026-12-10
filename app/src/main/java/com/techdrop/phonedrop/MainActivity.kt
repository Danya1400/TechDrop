package com.techdrop.phonedrop

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.animation.DecelerateInterpolator
import org.json.JSONObject
import kotlin.random.Random

data class Phone(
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
    private val backgroundColor = Color.rgb(16, 15, 18)
    private val cardColor = Color.rgb(28, 27, 32)
    private val mutedColor = Color.rgb(153, 151, 162)
    private val accentColor = Color.rgb(160, 96, 254)
    private val greenColor = Color.rgb(171, 255, 67)
    private val prefs by lazy { getSharedPreferences("phone_drop", MODE_PRIVATE) }

    private val cases = listOf(
        Case(
            id = "daily",
            name = "Стартовый",
            cost = 100,
            description = "Начни коллекцию — внутри популярные модели.",
            phones = listOf(
                Phone("a15", "Samsung Galaxy A15", "Обычный", 40, 35),
                Phone("redmi13", "Redmi Note 13", "Обычный", 65, 27),
                Phone("pixel6a", "Google Pixel 6a", "Редкий", 90, 15),
                Phone("iphone12", "iPhone 12", "Редкий", 180, 9),
                Phone("s21fe", "Samsung Galaxy S21 FE", "Эпический", 230, 6),
                Phone("s22", "Samsung Galaxy S22", "Эпический", 320, 4),
                Phone("pixel7", "Google Pixel 7", "Эпический", 350, 3),
                Phone("iphone14pro", "iPhone 14 Pro", "Легендарный", 500, 1)
            )
        ),
        Case(
            id = "pro",
            name = "Премиум",
            cost = 400,
            description = "Больше шансов на флагманские телефоны.",
            phones = listOf(
                Phone("pixel8", "Google Pixel 8", "Обычный", 250, 30),
                Phone("s23", "Samsung Galaxy S23", "Обычный", 330, 25),
                Phone("iphone13", "iPhone 13", "Редкий", 400, 18),
                Phone("iphone15", "iPhone 15", "Эпический", 650, 10),
                Phone("s24", "Samsung Galaxy S24", "Эпический", 750, 7),
                Phone("pixel9", "Google Pixel 9", "Эпический", 850, 4),
                Phone("zflip6", "Samsung Galaxy Z Flip6", "Легендарный", 1250, 4),
                Phone("iphone16pro", "iPhone 16 Pro", "Легендарный", 1600, 2)
            )
        ),
        Case(
            id = "elite",
            name = "Ультра",
            cost = 1200,
            description = "Редкие флагманы и самые дорогие модели.",
            phones = listOf(
                Phone("iphone15pro", "iPhone 15 Pro", "Редкий", 1000, 22),
                Phone("pixel9pro", "Google Pixel 9 Pro", "Редкий", 1350, 20),
                Phone("fold6", "Samsung Galaxy Z Fold6", "Эпический", 2200, 12),
                Phone("s24ultra", "Samsung Galaxy S24 Ultra", "Эпический", 3000, 28),
                Phone("s25ultra", "Samsung Galaxy S25 Ultra", "Эпический", 4000, 5),
                Phone("pixel10proxl", "Google Pixel 10 Pro XL", "Легендарный", 4200, 3),
                Phone("iphone16promax", "iPhone 16 Pro Max", "Легендарный", 4500, 8),
                Phone("iphone17pro", "iPhone 17 Pro", "Легендарный", 5000, 2)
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
    private var selectedUpgradeMultiplier: Double? = null
    private var upgradeSpinRunning = false
    private var xp = 0
    private val allPhones by lazy { cases.flatMap { it.phones } }
    private val ranks = listOf(
        "Бронза" to 0,
        "Серебро" to 100,
        "Золото" to 300,
        "Платина" to 700,
        "Бриллиант" to 1500
    )
    private lateinit var content: LinearLayout
    private var scrollContainer: ScrollView? = null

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
            .putString("inventory", json.toString())
            .putString("pendingPhone", pendingPhone?.id.orEmpty())
            .apply()
    }

    private fun render(resetScroll: Boolean = false) {
        val previousScrollY = if (resetScroll) 0 else scrollContainer?.scrollY ?: 0
        val scroll = ScrollView(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(20, 18, 25), backgroundColor, Color.rgb(15, 16, 20))
            )
            isFillViewport = true
        }
        scrollContainer = scroll
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }
        scroll.addView(content)
        setContentView(scroll)
        scroll.post { scroll.scrollTo(0, previousScrollY) }

        addText("📱  PhoneDrop", 28, Color.WHITE, bold = true, bottom = 4)
        addText("Кейсы, апгрейды и коллекция телефонов", 14, mutedColor, bottom = 16)
        addBalanceCard()
        addNavigation()
        pendingPhone?.let { addRevealCard(it) }
        when (selectedScreen) {
            "upgrade" -> addUpgradeScreen()
            "profile" -> addProfileScreen()
            else -> addCasesScreen()
        }
    }

    private fun addNavigation() {
        val tabs = listOf(
            "cases" to "Кейсы",
            "upgrade" to "Апгрейд",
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
                    if (upgradeSpinRunning) {
                        toast("Дождись результата апгрейда")
                        return@setOnClickListener
                    }
                    selectedScreen = screen
                    render(resetScroll = true)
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
        card.background = gradient(
            intArrayOf(Color.rgb(43, 34, 55), Color.rgb(30, 27, 36)),
            18
        )
        val label = vertical()
        label.addView(text("ТВОИ МОНЕТЫ", 12, mutedColor, bold = true))
        label.addView(text("🪙  ${format(balance)}", 25, Color.WHITE, bold = true))
        card.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(text("LVL ${ranks.indexOfLast { xp >= it.second } + 1}", 13, greenColor, bold = true))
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

        card.addView(text("ТОП-ДРОПЫ", 11, mutedColor, bold = true, bottom = 6))
        val galleryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val gallery = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(galleryRow)
        }
        case.phones.sortedByDescending { it.price }.take(4).forEach { phone ->
            val item = vertical().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = rounded(Color.rgb(37, 35, 43), 14)
            }
            item.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(54), dp(82)))
            item.addView(text(phone.model, 10, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
            }, LinearLayout.LayoutParams(-1, dp(30)))
            item.addView(text("${format(phone.price)} 🪙", 10, greenColor, bold = true).apply {
                gravity = Gravity.CENTER
            })
            galleryRow.addView(item, LinearLayout.LayoutParams(dp(84), -2).apply {
                marginEnd = dp(8)
            })
        }
        card.addView(gallery, marginBottom(12))

        val oddsText = case.phones.joinToString("\n") { phone ->
            "${rarityMark(phone.rarity)} ${phone.weight}%  ·  ${phone.model}  ·  ${format(phone.price)} 🪙"
        }
        card.addView(text(oddsText, 12, Color.rgb(214, 214, 227), bottom = 16))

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
        render(resetScroll = true)
    }

    private fun addRevealCard(phone: Phone) {
        val card = panel().apply {
            background = gradient(intArrayOf(Color.rgb(57, 39, 78), Color.rgb(34, 30, 42)), 18)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        card.addView(text("ТЕБЕ ВЫПАЛО!", 12, Color.rgb(196, 181, 253), bold = true, bottom = 8))
        card.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(88), dp(132)).apply {
            bottomMargin = dp(6)
        })
        card.addView(text(phone.model, 21, Color.WHITE, bold = true, bottom = 4).apply {
            gravity = Gravity.CENTER
        })
        card.addView(text("${rarityMark(phone.rarity)} ${phone.rarity}  ·  цена ${format(phone.price)} монет", 14, Color.rgb(221, 214, 254), bottom = 14).apply {
            gravity = Gravity.CENTER
        })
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
        addSectionTitle("АПГРЕЙД ТЕЛЕФОНА")
        val owned = ownedPhones()
        if (owned.isEmpty()) {
            addEmptyCard("Для апгрейда нужен телефон", "Открой кейс и оставь выпавшую модель себе.")
            return
        }
        if (owned.none { it.first.id == selectedUpgradeSourceId }) {
            selectedUpgradeSourceId = null
            selectedUpgradeTargetId = null
            selectedUpgradeMultiplier = null
        }

        val intro = panel()
        intro.addView(text("Поставь телефон на кон", 18, Color.WHITE, bold = true, bottom = 4))
        intro.addView(text(
            "Выбери цель подороже. Шанс виден заранее; при неудаче исходный телефон сгорит.",
            13, mutedColor
        ))
        content.addView(intro, marginBottom(12))

        addSectionTitle("МОЙ ТЕЛЕФОН")
        val sourceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sourceScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(sourceRow)
        }
        owned.forEach { (phone, count) ->
            val selected = selectedUpgradeSourceId == phone.id
            val tile = phoneChoiceTile(
                phone = phone,
                detail = "×$count · ${format(phone.price)} 🪙",
                selected = selected
            ) {
                selectedUpgradeSourceId = phone.id
                selectedUpgradeTargetId = null
                selectedUpgradeMultiplier = null
                render()
            }
            sourceRow.addView(tile, LinearLayout.LayoutParams(dp(104), -2).apply {
                marginEnd = dp(8)
            })
        }
        content.addView(sourceScroll, marginBottom(12))

        val source = allPhones.firstOrNull { it.id == selectedUpgradeSourceId }
        if (source == null) {
            addEmptyCard("Выбери свой телефон", "Затем выбери цель и крути колесо.")
            return
        }

        addSectionTitle("ЦЕЛЬ АПГРЕЙДА")
        val targets = allPhones
            .filter { it.price > source.price }
            .sortedBy { it.price }
        if (targets.isEmpty()) {
            addEmptyCard("Нет доступной цели", "У этой модели нет телефона дороже для апгрейда.")
            return
        }
        addSectionTitle("МНОЖИТЕЛЬ")
        val multiplierRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val multiplierScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(multiplierRow)
        }
        listOf(1.5, 2.0, 5.0, 10.0).forEach { multiplierOption ->
            val isAvailable = targets.any { it.price >= source.price * multiplierOption }
            val button = Button(this).apply {
                text = "×${String.format(java.util.Locale.US, "%.1f", multiplierOption).removeSuffix(".0")}"
                textSize = 12f
                isAllCaps = false
                isEnabled = isAvailable
                setTextColor(if (selectedUpgradeMultiplier == multiplierOption) Color.WHITE else mutedColor)
                background = rounded(
                    if (selectedUpgradeMultiplier == multiplierOption) accentColor else cardColor,
                    12
                )
                setOnClickListener {
                    val matchingTarget = targets.firstOrNull {
                        it.price >= source.price * multiplierOption
                    }
                    if (matchingTarget != null) {
                        selectedUpgradeMultiplier = multiplierOption
                        selectedUpgradeTargetId = matchingTarget.id
                        render()
                    }
                }
            }
            multiplierRow.addView(button, LinearLayout.LayoutParams(dp(72), dp(44)).apply {
                marginEnd = dp(8)
            })
        }
        content.addView(multiplierScroll, marginBottom(8))
        val targetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val targetScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(targetRow)
        }
        targets.forEach { target ->
            val selected = selectedUpgradeTargetId == target.id
            val tile = phoneChoiceTile(
                phone = target,
                detail = "${format(target.price)} 🪙 · ${upgradeChance(source, target).toInt()}%",
                selected = selected
            ) {
                selectedUpgradeTargetId = target.id
                selectedUpgradeMultiplier = null
                render()
            }
            targetRow.addView(tile, LinearLayout.LayoutParams(dp(104), -2).apply {
                marginEnd = dp(8)
            })
            if (selected) {
                targetScroll.post { targetScroll.smoothScrollTo(tile.left, 0) }
            }
        }
        content.addView(targetScroll, marginBottom(12))

        val target = targets.firstOrNull { it.id == selectedUpgradeTargetId }
        if (target != null) {
            val chance = upgradeChance(source, target)
            val multiplier = target.price.toDouble() / source.price
            val selection = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            selection.addView(phoneMiniCard(source, "МОЯ МОДЕЛЬ"), LinearLayout.LayoutParams(0, -2, 1f))
            selection.addView(text("➜", 20, mutedColor, bold = true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(32), -2))
            selection.addView(phoneMiniCard(target, "ЦЕЛЬ"), LinearLayout.LayoutParams(0, -2, 1f))
            content.addView(selection, marginBottom(4))

            val wheel = UpgradeChanceView(this, chance, multiplier)
            content.addView(wheel, LinearLayout.LayoutParams(dp(252), dp(252)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(4)
                bottomMargin = dp(8)
            })
            val spinButton = Button(this).apply {
                text = "УЛУЧШИТЬ"
                textSize = 17f
                isAllCaps = false
                setTextColor(Color.rgb(28, 31, 23))
                typeface = Typeface.DEFAULT_BOLD
                background = gradient(
                    intArrayOf(Color.rgb(214, 255, 108), greenColor, Color.rgb(132, 215, 37)),
                    16
                )
                setOnClickListener {
                    isEnabled = false
                    upgradeSpinRunning = true
                    val success = Random.nextDouble(100.0) < chance
                    val spin = ValueAnimator.ofFloat(wheel.wheelRotation, wheel.destinationRotation(success)).apply {
                        duration = 2400
                        interpolator = DecelerateInterpolator(1.7f)
                        addUpdateListener { animator ->
                            wheel.wheelRotation = animator.animatedValue as Float
                        }
                        addListener(object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) {
                                resolveUpgrade(source, target, success)
                            }
                        })
                    }
                    spin.start()
                }
            }
            content.addView(spinButton, LinearLayout.LayoutParams(-1, dp(54)).apply {
                topMargin = dp(8)
            })
        }
    }

    private fun upgradeChance(source: Phone, target: Phone): Double =
        (source.price * 80.0 / target.price).coerceIn(1.0, 75.0)

    private fun resolveUpgrade(source: Phone, target: Phone, success: Boolean) {
        upgradeSpinRunning = false
        if ((inventory[source.id] ?: 0) <= 0 || target.price <= source.price) {
            toast("Не удалось запустить апгрейд: проверь выбранные телефоны")
            selectedUpgradeSourceId = null
            selectedUpgradeTargetId = null
            selectedUpgradeMultiplier = null
            render()
            return
        }
        removePhone(source.id)
        if (success) inventory[target.id] = (inventory[target.id] ?: 0) + 1
        xp += 15
        selectedUpgradeSourceId = null
        selectedUpgradeTargetId = null
        selectedUpgradeMultiplier = null
        saveGame()
        render()
        toast(if (success) "Успех! Выпал ${target.model} · +15 XP" else "Не повезло: телефон потерян · +15 XP")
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
            row.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(46), dp(70)).apply {
                marginEnd = dp(8)
            })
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

    private fun phoneChoiceTile(
        phone: Phone,
        detail: String,
        selected: Boolean,
        onClick: () -> Unit
    ): LinearLayout = vertical().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(8), dp(6), dp(8))
            background = rounded(if (selected) Color.rgb(56, 42, 75) else Color.rgb(34, 33, 39), 14)
            setOnClickListener { onClick() }
            addView(PhoneIllustrationView(this@MainActivity, phone), LinearLayout.LayoutParams(dp(66), dp(98)))
            addView(text(phone.model, 10, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
            }, LinearLayout.LayoutParams(-1, dp(30)))
            addView(text(detail, 9, if (selected) greenColor else mutedColor, bold = true).apply {
                gravity = Gravity.CENTER
                maxLines = 1
            })
        }

    private fun phoneMiniCard(phone: Phone, label: String): LinearLayout {
        val card = vertical().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(8), dp(6), dp(8))
            background = rounded(Color.rgb(35, 33, 40), 14)
        }
        card.addView(text(label, 9, mutedColor, bold = true, bottom = 3))
        card.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(54), dp(80)))
        card.addView(text(phone.model, 10, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            maxLines = 2
        }, LinearLayout.LayoutParams(-1, dp(30)))
        card.addView(text("${format(phone.price)} 🪙", 10, greenColor, bold = true).apply {
            gravity = Gravity.CENTER
        })
        return card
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
        setStroke(dp(1), Color.rgb(48, 46, 54))
    }

    private fun gradient(colors: IntArray, radius: Int) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        colors
    ).apply {
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.rgb(67, 57, 78))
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
