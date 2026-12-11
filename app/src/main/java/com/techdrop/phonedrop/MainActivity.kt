package com.techdrop.phonedrop

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.animation.DecelerateInterpolator
import org.json.JSONArray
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
    val phones: List<Phone>,
    val accentColor: Int = Color.rgb(160, 96, 254)
)

private data class CaseRoulette(
    val frame: FrameLayout,
    val scroll: HorizontalScrollView,
    val winningIndex: Int
)

private data class CaseDrop(
    val phone: Phone,
    var resolved: Boolean = false
)

class MainActivity : Activity() {
    private val backgroundColor = Color.rgb(16, 15, 18)
    private val cardColor = Color.rgb(28, 27, 32)
    private val mutedColor = Color.rgb(153, 151, 162)
    private val accentColor = Color.rgb(160, 96, 254)
    private val greenColor = Color.rgb(171, 255, 67)
    private val prefs by lazy { getSharedPreferences("phone_drop", MODE_PRIVATE) }

    private val legacyCases = listOf(
        Case(
            id = "daily",
            name = "Стартовый",
            cost = 100,
            description = "Начни коллекцию — внутри популярные модели.",
            phones = listOf(
                Phone("redmi13", "Redmi Note 13", "Обычный", 65, 20),
                Phone("pixel6a", "Google Pixel 6a", "Редкий", 90, 12),
                Phone("iphone12", "iPhone 12", "Редкий", 180, 7),
                Phone("s21fe", "Samsung Galaxy S21 FE", "Эпический", 230, 4),
                Phone("s22", "Samsung Galaxy S22", "Эпический", 320, 4),
                Phone("pixel7", "Google Pixel 7", "Эпический", 350, 3),
                Phone("iphone14pro", "iPhone 14 Pro", "Легендарный", 500, 1),
                Phone("motoedge50neo", "Motorola Edge 50 Neo", "Редкий", 130, 7),
                Phone("nord4", "OnePlus Nord 4", "Редкий", 210, 4),
                Phone("nothing2a", "Nothing Phone (2a)", "Эпический", 190, 3),
                Phone("honor200", "HONOR 200", "Эпический", 280, 1),
                Phone("redminote17", "Redmi Note 17", "Эпический", 310, 3),
                Phone("galaxya56", "Samsung Galaxy A56", "Редкий", 190, 2),
                Phone("iphonese4", "iPhone SE (4-го поколения)", "Эпический", 280, 2),
                Phone("pocox7pro", "POCO X7 Pro", "Эпический", 220, 1),
                Phone("realme14proplus", "realme 14 Pro+", "Эпический", 260, 1)
            )
        ),
        Case(
            id = "pro",
            name = "Премиум",
            cost = 400,
            description = "Больше шансов на флагманские телефоны.",
            phones = listOf(
                Phone("pixel8", "Google Pixel 8", "Обычный", 250, 22),
                Phone("s23", "Samsung Galaxy S23", "Обычный", 330, 17),
                Phone("iphone13", "iPhone 13", "Редкий", 400, 13),
                Phone("iphone15", "iPhone 15", "Эпический", 650, 8),
                Phone("s24", "Samsung Galaxy S24", "Эпический", 750, 6),
                Phone("pixel9", "Google Pixel 9", "Эпический", 850, 3),
                Phone("zflip6", "Samsung Galaxy Z Flip6", "Легендарный", 1250, 3),
                Phone("iphone16pro", "iPhone 16 Pro", "Легендарный", 1600, 2),
                Phone("xiaomi14", "Xiaomi 14", "Эпический", 900, 5),
                Phone("oneplus12", "OnePlus 12", "Эпический", 1050, 4),
                Phone("iphone16", "iPhone 16", "Легендарный", 1400, 4),
                Phone("zflip7", "Samsung Galaxy Z Flip7", "Легендарный", 1700, 3),
                Phone("xiaomi15", "Xiaomi 15", "Легендарный", 1450, 3),
                Phone("oneplus13", "OnePlus 13", "Легендарный", 1650, 2),
                Phone("iphone17", "iPhone 17", "Легендарный", 1900, 3),
                Phone("honormagic7pro", "HONOR Magic7 Pro", "Легендарный", 1800, 2)
            )
        ),
        Case(
            id = "elite",
            name = "Ультра",
            cost = 1200,
            description = "Редкие флагманы и самые дорогие модели.",
            phones = listOf(
                Phone("iphone15pro", "iPhone 15 Pro", "Редкий", 1000, 18),
                Phone("pixel9pro", "Google Pixel 9 Pro", "Редкий", 1350, 16),
                Phone("fold6", "Samsung Galaxy Z Fold6", "Эпический", 2200, 11),
                Phone("s24ultra", "Samsung Galaxy S24 Ultra", "Эпический", 3000, 20),
                Phone("s25ultra", "Samsung Galaxy S25 Ultra", "Эпический", 4000, 5),
                Phone("pixel10proxl", "Google Pixel 10 Pro XL", "Легендарный", 4200, 2),
                Phone("iphone16promax", "iPhone 16 Pro Max", "Легендарный", 4500, 6),
                Phone("iphone17pro", "iPhone 17 Pro", "Легендарный", 5000, 2),
                Phone("iphone17promax", "iPhone 17 Pro Max", "Легендарный", 6500, 3),
                Phone("vivoX200ultra", "vivo X200 Ultra", "Легендарный", 5700, 5),
                Phone("pixel10fold", "Google Pixel 10 Pro Fold", "Легендарный", 7200, 2),
                Phone("iphoneair", "iPhone Air", "Легендарный", 6200, 2),
                Phone("fold7", "Samsung Galaxy Z Fold7", "Легендарный", 8500, 3),
                Phone("xiaomi17ultra", "Xiaomi 17 Ultra", "Легендарный", 8000, 2),
                Phone("vivox300ultra", "vivo X300 Ultra", "Легендарный", 7600, 2),
                Phone("honormagic8pro", "HONOR Magic8 Pro", "Легендарный", 6500, 1)
            )
        )
    )

    private val phoneCatalog by lazy {
        val additionalPhones = listOf(
            Phone("redmia3", "Redmi A3", "Обычный", 25, 0),
            Phone("galaxya06", "Samsung Galaxy A06", "Обычный", 30, 0),
            Phone("motog05", "Moto G05", "Обычный", 35, 0),
            Phone("realmenote60", "realme Note 60", "Обычный", 38, 0),
            Phone("redmi14c", "Redmi 14C", "Обычный", 45, 0),
            Phone("pococ75", "POCO C75", "Обычный", 50, 0),
            Phone("honorx6b", "HONOR X6b", "Обычный", 55, 0),
            Phone("galaxya16", "Samsung Galaxy A16", "Обычный", 60, 0),
            Phone("nokiag42", "Nokia G42", "Обычный", 65, 0),
            Phone("realme14c", "realme 14C", "Обычный", 70, 0),
            Phone("motog54", "Moto G54", "Обычный", 80, 0),
            Phone("realmec75", "realme C75", "Обычный", 85, 0),
            Phone("redminote14", "Redmi Note 14", "Обычный", 90, 0),
            Phone("galaxya26", "Samsung Galaxy A26", "Редкий", 120, 0),
            Phone("pocom7pro", "POCO M7 Pro", "Редкий", 125, 0),
            Phone("honorx9c", "HONOR X9c", "Редкий", 140, 0),
            Phone("galaxya05s", "Samsung Galaxy A05s", "Обычный", 40, 0),
            Phone("galaxya07", "Samsung Galaxy A07", "Обычный", 55, 0),
            Phone("galaxya17", "Samsung Galaxy A17", "Обычный", 95, 0),
            Phone("galaxya36", "Samsung Galaxy A36", "Редкий", 260, 0),
            Phone("galaxya55", "Samsung Galaxy A55", "Редкий", 320, 0),
            Phone("redmia5", "Redmi A5", "Обычный", 32, 0),
            Phone("redmi13c", "Redmi 13C", "Обычный", 42, 0),
            Phone("redmi15c", "Redmi 15C", "Обычный", 65, 0),
            Phone("pococ65", "POCO C65", "Обычный", 40, 0),
            Phone("pocom6", "POCO M6", "Обычный", 80, 0),
            Phone("motog24", "Moto G24", "Обычный", 55, 0),
            Phone("motog35", "Moto G35 5G", "Обычный", 95, 0),
            Phone("motog55", "Moto G55 5G", "Редкий", 130, 0),
            Phone("realmec61", "realme C61", "Обычный", 45, 0),
            Phone("realmec65", "realme C65", "Обычный", 68, 0),
            Phone("realmec71", "realme C71", "Обычный", 75, 0),
            Phone("honorx5b", "HONOR X5b", "Обычный", 35, 0),
            Phone("honorx7c", "HONOR X7c", "Обычный", 85, 0),
            Phone("honorx8c", "HONOR X8c", "Редкий", 130, 0),
            Phone("infinixsmart9", "Infinix Smart 9", "Обычный", 35, 0),
            Phone("infinixhot50i", "Infinix HOT 50i", "Обычный", 55, 0),
            Phone("tecnospark30c", "TECNO Spark 30C", "Обычный", 45, 0),
            Phone("nokiag22", "Nokia G22", "Обычный", 45, 0),
            Phone("nordce4lite", "OnePlus Nord CE4 Lite", "Редкий", 180, 0),
            Phone("nordce5", "OnePlus Nord CE5", "Редкий", 250, 0),
            Phone("pixel8a", "Google Pixel 8a", "Редкий", 380, 0),
            Phone("pixel9a", "Google Pixel 9a", "Эпический", 500, 0),
            Phone("iphone11", "iPhone 11", "Редкий", 300, 0),
            Phone("iphone14plus", "iPhone 14 Plus", "Эпический", 800, 0),
            Phone("motorolarazr50", "Motorola Razr 50", "Эпический", 550, 0),
            Phone("redmia4", "Redmi A4", "Обычный", 25, 0),
            Phone("redmi13base", "Redmi 13", "Обычный", 30, 0),
            Phone("redmi15base", "Redmi 15", "Обычный", 35, 0),
            Phone("pococ85", "POCO C85", "Обычный", 40, 0),
            Phone("pocom7", "POCO M7", "Обычный", 50, 0),
            Phone("galaxya25", "Samsung Galaxy A25", "Обычный", 75, 0),
            Phone("galaxya35", "Samsung Galaxy A35", "Обычный", 100, 0),
            Phone("motog45", "Moto G45 5G", "Обычный", 55, 0),
            Phone("motog75", "Moto G75 5G", "Обычный", 120, 0),
            Phone("realme12", "realme 12 5G", "Обычный", 110, 0),
            Phone("honorx6c", "HONOR X6c", "Обычный", 45, 0),
            Phone("infinixhot60i", "Infinix HOT 60i", "Обычный", 50, 0),
            Phone("tecnospark40", "TECNO Spark 40", "Обычный", 55, 0),
            Phone("nokiag50", "Nokia G50", "Обычный", 75, 0),
            Phone("nordn30", "OnePlus Nord N30", "Обычный", 110, 0),
            Phone("redminote13pro", "Redmi Note 13 Pro", "Редкий", 180, 0),
            Phone("pocox6", "POCO X6", "Редкий", 160, 0),
            Phone("galaxya24", "Samsung Galaxy A24", "Обычный", 85, 0),
            Phone("redminote14pro", "Redmi Note 14 Pro", "Редкий", 200, 0),
            Phone("nothing3a", "Nothing Phone (3a)", "Редкий", 250, 0),
            Phone("s23fe", "Samsung Galaxy S23 FE", "Редкий", 250, 0),
            Phone("pixel7a", "Google Pixel 7a", "Редкий", 200, 0),
            Phone("pixel10", "Google Pixel 10", "Эпический", 600, 0),
            Phone("iphone14base", "iPhone 14", "Редкий", 300, 0),
            Phone("iphone15plus", "iPhone 15 Plus", "Эпический", 400, 0),
            Phone("s24fe", "Samsung Galaxy S24 FE", "Редкий", 280, 0),
            Phone("oneplus12r", "OnePlus 12R", "Редкий", 260, 0),
            Phone("xiaomi14tpro", "Xiaomi 14T Pro", "Эпический", 350, 0),
            Phone("xiaomi15t", "Xiaomi 15T", "Эпический", 380, 0),
            Phone("honor200pro", "HONOR 200 Pro", "Эпический", 300, 0),
            Phone("zflip4", "Samsung Galaxy Z Flip4", "Редкий", 450, 0),
            Phone("zflip5", "Samsung Galaxy Z Flip5", "Редкий", 600, 0),
            Phone("fold4", "Samsung Galaxy Z Fold4", "Эпический", 1500, 0),
            Phone("fold5", "Samsung Galaxy Z Fold5", "Эпический", 1600, 0),
            Phone("razr40", "Motorola Razr 40", "Редкий", 500, 0),
            Phone("razr50ultra", "Motorola Razr 50 Ultra", "Эпический", 1200, 0),
            Phone("razr60ultra", "Motorola Razr 60 Ultra", "Эпический", 1300, 0),
            Phone("honormagicv3", "HONOR Magic V3", "Эпический", 2300, 0),
            Phone("honormagicv5", "HONOR Magic V5", "Легендарный", 3200, 0),
            Phone("xiaomimixflip", "Xiaomi MIX Flip", "Редкий", 720, 0),
            Phone("xiaomimixflip2", "Xiaomi MIX Flip 2", "Эпический", 1500, 0),
            Phone("huaweimatex6", "Huawei Mate X6", "Легендарный", 3000, 0),
            Phone("googlepixelfold", "Google Pixel Fold", "Эпический", 1200, 0),
            Phone("pixel9profold", "Google Pixel 9 Pro Fold", "Эпический", 1650, 0),
            Phone("oneplusopen", "OnePlus Open", "Эпический", 2200, 0),
            Phone("nubiaflip2", "nubia Flip 2", "Редкий", 700, 0),
            Phone("oppofindn5", "OPPO Find N5", "Легендарный", 3000, 0),
            Phone("vivoxfold3pro", "vivo X Fold3 Pro", "Легендарный", 2350, 0),
            Phone("huaweipocket2", "Huawei Pocket 2", "Редкий", 900, 0),
            Phone("zfoldspecial", "Samsung Galaxy Z Fold Special Edition", "Легендарный", 2800, 0)
        )
        val catalogById = (legacyCases.flatMap { it.phones } + additionalPhones)
            .associateBy { it.id }
        val redmiNote17 = catalogById.getValue("redminote17").copy(
            rarity = "Обычный",
            price = 100
        )
        (catalogById + (redmiNote17.id to redmiNote17))
            .values
            .sortedBy { it.price }
    }

    private val cases by lazy {
        val phoneById = phoneCatalog.associateBy { it.id }
        val regularOdds = listOf(62, 22, 10, 4, 2)
        val premiumOdds = listOf(68, 18, 9, 3, 2)
        listOf(
            makeCase(phoneById, "pocket", "На сдачу", 0xFF53C8A4.toInt(), 80, "Доступные смартфоны для первой коллекции.", listOf("redmia4", "redmi13base", "redmi15base", "pococ85", "honorx6c"), regularOdds),
            makeCase(phoneById, "red-tag", "Красная цена", 0xFFFF795E.toInt(), 100, "Бюджетные находки по приятной цене.", listOf("pocom7", "infinixhot60i", "motog45", "tecnospark40", "galaxya25"), regularOdds),
            makeCase(phoneById, "student", "Первый дроп", 0xFF56A9F5.toInt(), 140, "Практичные телефоны на каждый день.", listOf("nokiag50", "galaxya24", "galaxya35", "realme12", "motog75"), regularOdds),
            makeCase(phoneById, "battery", "Полный заряд", 0xFF75D36B.toInt(), 220, "Доступные модели и популярные смартфоны.", listOf("nordn30", "pocox6", "redminote13pro", "redminote14pro", "nothing3a"), regularOdds),
            makeCase(phoneById, "colors", "Яркий экран", 0xFFD77BE8.toInt(), 300, "Смартфоны среднего класса с яркими экранами.", listOf("pixel7a", "s23fe", "oneplus12r", "s24fe", "iphone14base"), regularOdds),
            makeCase(phoneById, "first-photo", "Фотоохота", 0xFFFFA05E.toInt(), 400, "Камерофоны и модели для красивых кадров.", listOf("honor200pro", "xiaomi14tpro", "xiaomi15t", "iphone15plus", "pixel10"), regularOdds),
            makeCase(phoneById, "turbo", "Турбо", 0xFFFFD34D.toInt(), 320, "Шустрые телефоны для игр и приложений.", listOf("pococ75", "nordce4lite", "nord4", "pocox7pro", "s21fe"), regularOdds),
            makeCase(phoneById, "pixel", "Пиксельный дроп", 0xFF7FAAFF.toInt(), 390, "Линейка Pixel с фирменными камерами.", listOf("pixel6a", "pixel8", "pixel7", "pixel8a", "pixel9a"), regularOdds),
            makeCase(phoneById, "apple", "Яблочный дроп", 0xFF8DD17E.toInt(), 480, "Поколения iPhone — от классики до новинок.", listOf("iphone12", "iphone11", "iphone13", "iphone15", "iphone16"), regularOdds),
            makeCase(phoneById, "night", "Ночной рейд", 0xFF7B78EA.toInt(), 600, "Флагманы с яркими экранами и камерами.", listOf("s21fe", "galaxya36", "galaxya55", "s22", "s24"), regularOdds),
            makeCase(phoneById, "fold", "Складной риск", 0xFF5CCABD.toInt(), 750, "Раскладушки и складные смартфоны разных брендов.", listOf("zflip4", "razr40", "zflip5", "nubiaflip2", "xiaomimixflip"), regularOdds),
            makeCase(phoneById, "portrait", "Портрет", 0xFFFFB85E.toInt(), 900, "Камерофоны с эффектным дизайном.", listOf("honor200", "pixel8a", "iphone14plus", "xiaomi14", "xiaomi15"), regularOdds),
            makeCase(phoneById, "neon", "Неоновый дроп", 0xFFB36BF1.toInt(), 1100, "Необычные корпуса и мощные смартфоны.", listOf("redminote17", "motoedge50neo", "nothing2a", "pocox7pro", "vivoX200ultra"), regularOdds),
            makeCase(phoneById, "titanium", "Титан", 0xFF78C8D6.toInt(), 1400, "Складные флагманы с разными форм-факторами.", listOf("googlepixelfold", "razr50ultra", "razr60ultra", "fold4", "xiaomimixflip2"), premiumOdds),
            makeCase(phoneById, "gold", "Золотой запас", 0xFFFFD05B.toInt(), 1700, "Складные смартфоны и редкие модели.", listOf("huaweipocket2", "fold5", "pixel9profold", "zfoldspecial", "huaweimatex6"), premiumOdds),
            makeCase(phoneById, "shield", "Стальной кейс", 0xFF9BAAC1.toInt(), 2000, "Надёжные модели и редкие флагманы.", listOf("nordce5", "galaxya55", "pixel9", "fold6", "pixel10proxl"), premiumOdds),
            makeCase(phoneById, "orbit", "Орбита", 0xFF8173F3.toInt(), 2400, "Складные технологии с разными конструкциями.", listOf("oneplusopen", "honormagicv3", "vivoxfold3pro", "oppofindn5", "honormagicv5"), premiumOdds),
            makeCase(phoneById, "lion", "Большой куш", 0xFFF4AE49.toInt(), 2800, "Самые статусные модели коллекции.", listOf("galaxya55", "pixel8a", "fold6", "s24ultra", "pixel10proxl"), premiumOdds),
            makeCase(phoneById, "black-hole", "Чёрная дыра", 0xFF7773A8.toInt(), 3300, "Редкие смартфоны из глубины каталога.", listOf("nordce5", "iphone14plus", "s24ultra", "pixel10fold", "fold7"), premiumOdds),
            makeCase(phoneById, "techdrop-legend", "Джекпот", 0xFFFF775F.toInt(), 4000, "Главный кейс для охотников за легендами.", listOf("galaxya55", "pixel9a", "s25ultra", "pixel10proxl", "iphone17pro"), premiumOdds)
        )
    }

    private fun makeCase(
        phoneById: Map<String, Phone>,
        id: String,
        name: String,
        accentColor: Int,
        cost: Int,
        description: String,
        phoneIds: List<String>,
        odds: List<Int>
    ): Case {
        require(phoneIds.size == odds.size) { "Phone odds must match the phone list for case $id" }
        require(odds.sum() == 100) { "Phone odds must total 100 for case $id" }
        val phones = phoneIds.zip(odds).map { (phoneId, weight) ->
            requireNotNull(phoneById[phoneId]) { "Unknown phone $phoneId in case $id" }
                .copy(weight = weight)
        }
        return Case(id, name, cost, description, phones, accentColor)
    }

    private val maxCaseBatch = 10
    private var balance = 1500
    private var selectedCaseId = "pocket"
    private var selectedScreen = "cases"
    private var inventory = mutableMapOf<String, Int>()
    private val batchDrops = mutableListOf<CaseDrop>()
    private var batchCaseId: String? = null
    private val discoveredPhoneIds = mutableSetOf<String>()
    private var collectionRarityFilter = "Все"
    private var collectionBrandFilter = "Все"
    private var collectionSeriesFilter = "Все"
    private var activeCaseDialog: Dialog? = null
    private var selectedUpgradeSourceId: String? = null
    private var selectedUpgradeTargetId: String? = null
    private var selectedUpgradeMultiplier: Double? = null
    private var upgradeSpinRunning = false
    private var caseRevealRunning = false
    private val contractSelection = mutableMapOf<String, Int>()
    private var xp = 0
    private val allPhones by lazy { phoneCatalog }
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
        if (hasUnresolvedDrops()) {
            window.decorView.post { showRestoredBatchResults() }
        }
    }

    private fun loadGame() {
        balance = prefs.getInt("balance", 1500)
        xp = prefs.getInt("xp", 0)
        val savedInventory = prefs.getString("inventory", "{}") ?: "{}"
        val json = JSONObject(savedInventory)
        val phoneById = allPhones.associateBy { it.id }
        for (key in json.keys()) {
            if (key in phoneById) {
                val count = json.optInt(key, 0)
                if (count > 0) {
                    inventory[key] = count
                    discoveredPhoneIds.add(key)
                }
            }
        }
        val savedDiscoveries = JSONArray(prefs.getString("discoveredPhones", "[]"))
        for (index in 0 until savedDiscoveries.length()) {
            savedDiscoveries.optString(index).takeIf(phoneById::containsKey)?.let(discoveredPhoneIds::add)
        }
        batchCaseId = prefs.getString("batchCaseId", null)
            ?.takeIf { id -> cases.any { it.id == id } }
        val savedDrops = prefs.getString("pendingCaseDrops", null)
        if (!savedDrops.isNullOrEmpty()) {
            val dropArray = JSONArray(savedDrops)
            for (index in 0 until dropArray.length()) {
                val item = dropArray.optJSONObject(index) ?: continue
                val phone = phoneById[item.optString("phoneId")] ?: continue
                batchDrops.add(CaseDrop(phone, item.optBoolean("resolved")))
            }
        } else {
            val legacyPending = phoneById[prefs.getString("pendingPhone", "")]
            if (legacyPending != null) batchDrops.add(CaseDrop(legacyPending))
            val savedQueue = JSONArray(prefs.getString("queuedPhones", "[]"))
            for (index in 0 until savedQueue.length()) {
                phoneById[savedQueue.optString(index)]?.let { batchDrops.add(CaseDrop(it)) }
            }
        }
    }

    private fun saveGame() {
        val json = JSONObject()
        val discoveries = JSONArray()
        val drops = JSONArray()
        inventory.forEach { (id, count) -> json.put(id, count) }
        discoveredPhoneIds.forEach(discoveries::put)
        batchDrops.forEach { drop ->
            drops.put(JSONObject()
                .put("phoneId", drop.phone.id)
                .put("resolved", drop.resolved))
        }
        val unresolvedDrops = batchDrops.filterNot { it.resolved }
        prefs.edit()
            .putInt("balance", balance)
            .putInt("xp", xp)
            .putString("inventory", json.toString())
            .putString("discoveredPhones", discoveries.toString())
            .putString("pendingCaseDrops", drops.toString())
            .putString("pendingPhone", unresolvedDrops.firstOrNull()?.phone?.id.orEmpty())
            .putString("queuedPhones", JSONArray().apply {
                unresolvedDrops.drop(1).forEach { put(it.phone.id) }
            }.toString())
            .putString("batchCaseId", batchCaseId.takeIf { unresolvedDrops.isNotEmpty() }.orEmpty())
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

        addText("TechDrop", 28, Color.WHITE, bold = true, bottom = 4)
        addText("Открывай кейсы. Собирай свою коллекцию.", 14, mutedColor, bottom = 16)
        addBalanceCard()
        addNavigation()
        if (hasUnresolvedDrops()) addPendingBatchBanner()
        when (selectedScreen) {
            "upgrade" -> addUpgradeScreen()
            "contract" -> addContractScreen()
            "profile" -> addProfileScreen()
            "collection" -> addCollectionScreen()
            else -> addCasesScreen()
        }
    }

    private fun addNavigation() {
        val tabs = listOf(
            "cases" to "Кейсы",
            "upgrade" to "Апгрейд",
            "contract" to "Контракт",
            "profile" to "Профиль",
            "collection" to "Каталог"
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
                    if (upgradeSpinRunning || caseRevealRunning) {
                        toast("Дождись завершения анимации")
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

    private fun hasUnresolvedDrops() = batchDrops.any { !it.resolved }

    private fun addPendingBatchBanner() {
        val banner = panel().apply {
            background = gradient(intArrayOf(Color.rgb(65, 43, 82), cardColor), 16)
        }
        val remaining = batchDrops.count { !it.resolved }
        banner.addView(text("ЕСТЬ РЕЗУЛЬТАТЫ КЕЙСОВ", 11, Color.rgb(220, 202, 255), bold = true, bottom = 4))
        banner.addView(text("Осталось телефонов: $remaining", 13, Color.WHITE, bottom = 8))
        val continueButton = Button(this).apply {
            text = "ПРОДОЛЖИТЬ"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(accentColor, 12)
            setOnClickListener { resumePendingBatch() }
        }
        banner.addView(continueButton, LinearLayout.LayoutParams(-1, dp(44)))
        content.addView(banner, marginBottom(14))
    }

    private fun resumePendingBatch() {
        if (caseRevealRunning) return
        val activeCase = cases.firstOrNull { it.id == batchCaseId } ?: cases.first()
        val dialog = Dialog(this)
        activeCaseDialog = dialog
        dialog.setOnDismissListener {
            if (activeCaseDialog === dialog) activeCaseDialog = null
        }
        showBatchResults(dialog, activeCase)
    }

    private fun showRestoredBatchResults() {
        if (!hasUnresolvedDrops() || isFinishing) return
        caseRevealRunning = false
        resumePendingBatch()
    }

    private fun addCasesScreen() {
        addSectionTitle("КЕЙСЫ · ${cases.size}")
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
        cases.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            pair.forEachIndexed { index, case ->
                row.addView(
                    caseTile(case),
                    LinearLayout.LayoutParams(0, dp(110), 1f).apply {
                        if (index == 0) marginEnd = dp(7) else marginStart = dp(7)
                        bottomMargin = dp(12)
                    }
                )
            }
            if (pair.size == 1) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(110), 1f).apply {
                    marginStart = dp(7)
                })
            }
            content.addView(row)
        }
    }

    private fun caseTile(case: Case): LinearLayout {
        val selected = case.id == selectedCaseId
        val details = vertical().apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        details.addView(text(case.name, 12, Color.WHITE, bold = true).apply {
            maxLines = 2
        })
        details.addView(text("${format(case.cost)} 🪙", 11, case.accentColor, bold = true, top = 5))

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11), dp(10), dp(9), dp(10))
            background = rounded(cardColor, 16).apply {
                setStroke(dp(if (selected) 2 else 1), if (selected) case.accentColor else Color.rgb(48, 46, 54))
            }
            addView(CaseIconView(this@MainActivity, case.id, case.accentColor), LinearLayout.LayoutParams(dp(68), dp(68)).apply {
                marginEnd = dp(7)
            })
            addView(details, LinearLayout.LayoutParams(0, -1, 1f))
            setOnClickListener {
                if (caseRevealRunning || upgradeSpinRunning) {
                    toast("Дождись завершения анимации")
                    return@setOnClickListener
                }
                if (hasUnresolvedDrops()) {
                    toast("Сначала разбери выпавшие телефоны")
                    return@setOnClickListener
                }
                selectedCaseId = case.id
                render()
                showCaseDialog(case)
            }
        }
    }

    private fun addSelectedCase() {
        val case = cases.first { it.id == selectedCaseId }
        val card = panel()
        card.addView(caseHero(case), LinearLayout.LayoutParams(-1, dp(138)).apply {
            bottomMargin = dp(12)
        })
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
            text = if (!hasUnresolvedDrops()) "ВЫБРАТЬ КЕЙС · 🪙 ${format(case.cost)}"
            else "СНАЧАЛА РАЗБЕРИ ВЫПАВШИЕ ТЕЛЕФОНЫ"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(if (!hasUnresolvedDrops()) accentColor else Color.DKGRAY, 14)
            isEnabled = !hasUnresolvedDrops()
            setOnClickListener {
                if (!hasUnresolvedDrops()) showCaseDialog(case)
            }
        }
        card.addView(openButton, LinearLayout.LayoutParams(-1, dp(54)))
        if (balance < case.cost && !hasUnresolvedDrops()) {
            card.addView(text("Не хватает монет — продавай телефоны из коллекции.", 12, mutedColor, top = 8))
        }
        content.addView(card, marginBottom(20))
    }

    private fun showCaseDialog(case: Case) {
        if (hasUnresolvedDrops() || caseRevealRunning || upgradeSpinRunning) return

        val dialog = Dialog(this)
        activeCaseDialog = dialog
        dialog.setOnDismissListener {
            if (activeCaseDialog === dialog) activeCaseDialog = null
        }
        val maximumAffordable = (balance / case.cost).coerceAtMost(maxCaseBatch)
        var quantity = 1
        val root = vertical().apply {
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = rounded(cardColor, 22)
        }
        val scrollContent = vertical()

        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(CaseIconView(this, case.id, case.accentColor), LinearLayout.LayoutParams(dp(76), dp(76)).apply {
            marginEnd = dp(12)
        })
        val titleBlock = vertical().apply { gravity = Gravity.CENTER_VERTICAL }
        titleBlock.addView(text(case.name, 20, Color.WHITE, bold = true))
        titleBlock.addView(text("${format(case.cost)} 🪙 за кейс", 13, case.accentColor, bold = true, top = 4))
        heading.addView(titleBlock, LinearLayout.LayoutParams(0, -2, 1f))
        val close = TextView(this).apply {
            text = "×"
            textSize = 28f
            setTextColor(mutedColor)
            gravity = Gravity.CENTER
            setOnClickListener { dialog.dismiss() }
        }
        heading.addView(close, LinearLayout.LayoutParams(dp(36), dp(44)))
        scrollContent.addView(heading, marginBottom(8))
        scrollContent.addView(text(case.description, 13, mutedColor, bottom = 12))
        scrollContent.addView(caseHero(case), LinearLayout.LayoutParams(-1, dp(128)).apply {
            bottomMargin = dp(14)
        })
        scrollContent.addView(text("СОДЕРЖИМОЕ И ШАНСЫ", 11, mutedColor, bold = true, bottom = 6))
        case.phones.sortedByDescending { it.price }.forEach { phone ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(4), dp(10), dp(4))
                background = rounded(Color.rgb(36, 34, 41), 12)
            }
            row.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(38), dp(56)))
            val phoneName = text(phone.model, 12, Color.WHITE, bold = true).apply {
                maxLines = 2
            }
            row.addView(phoneName, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginStart = dp(8)
            })
            val values = vertical().apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
            values.addView(text("${phone.weight}%", 13, case.accentColor, bold = true))
            values.addView(text("${format(phone.price)} 🪙", 10, mutedColor, top = 2))
            row.addView(values)
            scrollContent.addView(row, marginBottom(6))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
            addView(scrollContent)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val quantityRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(8))
        }
        val minus = Button(this).apply {
            text = "−"
            textSize = 22f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(46, 43, 53), 12)
        }
        val quantityLabel = text("1 кейс", 15, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
        }
        val plus = Button(this).apply {
            text = "+"
            textSize = 22f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(46, 43, 53), 12)
        }
        quantityRow.addView(minus, LinearLayout.LayoutParams(dp(52), dp(46)))
        quantityRow.addView(quantityLabel, LinearLayout.LayoutParams(0, -2, 1f))
        quantityRow.addView(plus, LinearLayout.LayoutParams(dp(52), dp(46)))
        root.addView(quantityRow)

        val totalLabel = text("", 12, mutedColor, bottom = 8).apply {
            gravity = Gravity.CENTER
        }
        root.addView(totalLabel)
        val purchase = Button(this).apply {
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(accentColor, 14)
        }
        root.addView(purchase, LinearLayout.LayoutParams(-1, dp(52)))

        fun updateQuantityControls() {
            val affordable = maximumAffordable > 0
            val total = case.cost.toLong() * quantity
            quantityLabel.text = "$quantity ${caseWord(quantity)}"
            totalLabel.text = if (affordable) {
                "Итого: ${format(total.toInt())} 🪙  ·  можно купить до $maximumAffordable"
            } else {
                "Не хватает монет даже на один кейс"
            }
            plus.isEnabled = affordable && quantity < maximumAffordable
            minus.isEnabled = quantity > 1
            purchase.isEnabled = affordable
            purchase.text = if (affordable) {
                "ОТКРЫТЬ $quantity ${caseWord(quantity).uppercase()} · ${format(total.toInt())} 🪙"
            } else {
                "НЕ ХВАТАЕТ МОНЕТ"
            }
            plus.alpha = if (plus.isEnabled) 1f else 0.45f
            minus.alpha = if (minus.isEnabled) 1f else 0.45f
            purchase.alpha = if (purchase.isEnabled) 1f else 0.55f
        }
        minus.setOnClickListener {
            quantity = (quantity - 1).coerceAtLeast(1)
            updateQuantityControls()
        }
        plus.setOnClickListener {
            quantity = (quantity + 1).coerceAtMost(maximumAffordable)
            updateQuantityControls()
        }
        purchase.setOnClickListener {
            startCaseBatch(case, quantity, dialog)
        }
        updateQuantityControls()

        dialog.setContentView(root)
        dialog.setCanceledOnTouchOutside(true)
        dialog.show()
        sizeCaseDialog(dialog)
    }

    private fun sizeCaseDialog(dialog: Dialog) {
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.84f }
            setLayout(
                (resources.displayMetrics.widthPixels * 0.95f).toInt(),
                (resources.displayMetrics.heightPixels * 0.86f).toInt()
            )
        }
    }

    private fun caseHero(case: Case): FrameLayout {
        val palette = intArrayOf(case.accentColor, Color.rgb(29, 26, 35))
        val hero = FrameLayout(this).apply {
            background = gradient(palette, 16)
            clipChildren = true
        }
        val glow = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(55, Color.red(case.accentColor), Color.green(case.accentColor), Color.blue(case.accentColor)))
            }
        }
        hero.addView(glow, FrameLayout.LayoutParams(dp(150), dp(150), Gravity.CENTER))

        val showcasePhones = case.phones.sortedByDescending { it.price }.take(3)
        showcasePhones.getOrNull(0)?.let { phone ->
            hero.addView(PhoneIllustrationView(this, phone), FrameLayout.LayoutParams(
                dp(70), dp(108), Gravity.START or Gravity.CENTER_VERTICAL
            ).apply {
                marginStart = dp(24)
                topMargin = dp(10)
            })
            hero.getChildAt(hero.childCount - 1).rotation = -14f
        }
        showcasePhones.getOrNull(2)?.let { phone ->
            hero.addView(PhoneIllustrationView(this, phone), FrameLayout.LayoutParams(
                dp(70), dp(108), Gravity.END or Gravity.CENTER_VERTICAL
            ).apply {
                marginEnd = dp(24)
                topMargin = dp(10)
            })
            hero.getChildAt(hero.childCount - 1).rotation = 14f
        }
        showcasePhones.getOrNull(1)?.let { phone ->
            hero.addView(PhoneIllustrationView(this, phone), FrameLayout.LayoutParams(dp(82), dp(122), Gravity.CENTER).apply {
                topMargin = dp(4)
            })
        }
        hero.addView(text("${case.name.uppercase()}  ·  ${format(case.cost)} 🪙", 10, Color.argb(220, 255, 255, 255), bold = true).apply {
            gravity = Gravity.TOP or Gravity.START
        }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(12)
            topMargin = dp(10)
        })
        return hero
    }

    private fun startCaseBatch(case: Case, requestedQuantity: Int, dialog: Dialog) {
        if (hasUnresolvedDrops()) return
        val quantity = requestedQuantity.coerceIn(1, maxCaseBatch)
        val totalCost = case.cost.toLong() * quantity
        if (balance.toLong() < totalCost) {
            toast("Не хватает монет для этого кейса")
            return
        }

        balance -= totalCost.toInt()
        selectedCaseId = case.id
        batchCaseId = case.id
        batchDrops.clear()
        repeat(quantity) { batchDrops.add(CaseDrop(rollPhone(case))) }
        caseRevealRunning = true
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        saveGame()
        render(resetScroll = true)
        showBatchReels(dialog, case)
    }

    private fun rollPhone(case: Case): Phone {
        val roll = Random.nextInt(100)
        var total = 0
        return case.phones.first { phone ->
            total += phone.weight
            roll < total
        }
    }

    private fun showBatchReels(dialog: Dialog, case: Case) {
        val root = vertical().apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(cardColor, 22)
        }
        root.addView(text("${case.name.uppercase()} · ОТКРЫВАЕМ ${batchDrops.size}", 16, Color.WHITE, bold = true, bottom = 4))
        root.addView(text("Все ленты прокручиваются одновременно", 12, mutedColor, bottom = 10))
        val lanes = vertical()
        val reels = mutableListOf<Pair<CaseRoulette, TextView>>()

        batchDrops.forEachIndexed { index, drop ->
            val lane = vertical().apply {
                setPadding(dp(8), dp(7), dp(8), dp(8))
                background = rounded(Color.rgb(36, 34, 41), 14)
            }
            lane.addView(text("КЕЙС ${index + 1} ИЗ ${batchDrops.size}", 10, case.accentColor, bold = true, bottom = 5))
            val roulette = createCaseRoulette(case, drop.phone)
            lane.addView(roulette.frame, LinearLayout.LayoutParams(-1, dp(138)))
            val resultLabel = text("ЛЕНТА КРУТИТСЯ...", 12, Color.WHITE, bold = true, top = 5).apply {
                gravity = Gravity.CENTER
            }
            lane.addView(resultLabel)
            lanes.addView(lane, marginBottom(8))
            reels.add(roulette to resultLabel)
        }

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(lanes)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        dialog.setContentView(root)
        if (!dialog.isShowing) dialog.show()
        sizeCaseDialog(dialog)

        var finishedCount = 0
        reels.forEachIndexed { index, (roulette, label) ->
            animateCaseRoulette(roulette, 3600L + index * 100L) {
                val prize = batchDrops[index].phone
                label.text = "${prize.model} · ${format(prize.price)} 🪙"
                finishedCount++
                if (finishedCount == reels.size) {
                    caseRevealRunning = false
                    saveGame()
                    showBatchResults(dialog, case)
                }
            }
        }
    }

    private fun showBatchResults(dialog: Dialog, case: Case) {
        caseRevealRunning = false
        val unresolvedDrops = batchDrops.withIndex().filterNot { it.value.resolved }
        if (unresolvedDrops.isEmpty()) {
            batchDrops.clear()
            batchCaseId = null
            saveGame()
            dialog.dismiss()
            render(resetScroll = true)
            return
        }

        val root = vertical().apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(cardColor, 22)
        }
        root.addView(text("ТВОИ ВЫПАДЕНИЯ", 17, Color.WHITE, bold = true, bottom = 4))
        root.addView(text(
            "Реши для каждого телефона: продать или добавить в коллекцию.",
            12,
            mutedColor,
            bottom = 10
        ))

        val rows = vertical()
        unresolvedDrops.forEach { (index, drop) ->
            val phone = drop.phone
            val card = vertical().apply {
                setPadding(dp(10), dp(8), dp(10), dp(9))
                background = rounded(Color.rgb(36, 34, 41), 14)
            }
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            details.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(58), dp(86)))
            val summary = vertical().apply { gravity = Gravity.CENTER_VERTICAL }
            summary.addView(text(phone.model, 14, Color.WHITE, bold = true, bottom = 3))
            summary.addView(text("${rarityMark(phone.rarity)} ${phone.rarity}", 11, mutedColor, bottom = 3))
            summary.addView(text("${format(phone.price)} 🪙", 13, greenColor, bold = true))
            details.addView(summary, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginStart = dp(10)
            })
            card.addView(details)

            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val sell = Button(this).apply {
                text = "Продать · ${format(phone.price)}"
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.rgb(12, 40, 31))
                background = rounded(greenColor, 11)
                setOnClickListener { settleBatchDrop(index, false, dialog, case) }
            }
            val keep = Button(this).apply {
                text = "В коллекцию"
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(accentColor, 11)
                setOnClickListener { settleBatchDrop(index, true, dialog, case) }
            }
            actions.addView(sell, LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginEnd = dp(7)
            })
            actions.addView(keep, LinearLayout.LayoutParams(0, dp(44), 1f))
            card.addView(actions, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(6)
            })
            rows.addView(card, marginBottom(8))
        }
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(rows)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        dialog.setContentView(root)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)
        if (!dialog.isShowing) dialog.show()
        sizeCaseDialog(dialog)
    }

    private fun settleBatchDrop(index: Int, keep: Boolean, dialog: Dialog, case: Case) {
        val drop = batchDrops.getOrNull(index) ?: return
        if (drop.resolved) return
        if (keep) {
            inventory[drop.phone.id] = (inventory[drop.phone.id] ?: 0) + 1
            discoveredPhoneIds.add(drop.phone.id)
        } else {
            balance += drop.phone.price
        }
        drop.resolved = true
        xp += 10
        saveGame()
        toast(if (keep) "Телефон добавлен в коллекцию · +10 XP" else "Телефон продан · +10 XP")
        if (hasUnresolvedDrops()) {
            render(resetScroll = true)
            showBatchResults(dialog, case)
        } else {
            batchDrops.clear()
            batchCaseId = null
            saveGame()
            dialog.dismiss()
            render(resetScroll = true)
        }
    }

    private fun createCaseRoulette(case: Case, prize: Phone): CaseRoulette {
        val winningIndex = 34
        val reelPhones = MutableList(40) { case.phones.random() }.apply {
            this[winningIndex] = prize
        }
        val track = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        reelPhones.forEach { phone ->
            val tile = vertical().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(5), dp(6), dp(5), dp(6))
                background = rounded(Color.rgb(36, 34, 41), 12)
            }
            tile.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(58), dp(82)))
            tile.addView(text(phone.model, 9, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
            }, LinearLayout.LayoutParams(-1, dp(28)))
            tile.addView(text("${format(phone.price)} 🪙", 9, greenColor, bold = true).apply {
                gravity = Gravity.CENTER
            })
            track.addView(tile, LinearLayout.LayoutParams(dp(84), -1).apply {
                marginEnd = dp(8)
            })
        }
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFillViewport = false
            clipToPadding = false
            addView(track)
        }
        val frame = FrameLayout(this).apply {
            background = rounded(Color.rgb(24, 23, 28), 14)
            clipChildren = true
            clipToPadding = true
            addView(scroll, FrameLayout.LayoutParams(-1, -1))
            addView(View(this@MainActivity).apply {
                setBackgroundColor(greenColor)
                alpha = 0.65f
            }, FrameLayout.LayoutParams(dp(2), -1, Gravity.CENTER))
            addView(text("▼", 20, greenColor, bold = true).apply {
                gravity = Gravity.CENTER
            }, FrameLayout.LayoutParams(-2, dp(25), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
            addView(View(this@MainActivity).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(Color.rgb(24, 23, 28), Color.TRANSPARENT)
                )
            }, FrameLayout.LayoutParams(dp(20), -1, Gravity.START))
            addView(View(this@MainActivity).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.RIGHT_LEFT,
                    intArrayOf(Color.rgb(24, 23, 28), Color.TRANSPARENT)
                )
            }, FrameLayout.LayoutParams(dp(20), -1, Gravity.END))
        }
        return CaseRoulette(frame, scroll, winningIndex)
    }

    private fun animateCaseRoulette(roulette: CaseRoulette, duration: Long, onFinished: () -> Unit) {
        roulette.scroll.post {
            if (!caseRevealRunning) return@post
            val track = roulette.scroll.getChildAt(0) ?: return@post
            val tileStep = dp(84 + 8)
            val winningCenter = dp(12) + roulette.winningIndex * tileStep + dp(42)
            val destination = (winningCenter - roulette.scroll.width / 2)
                .coerceIn(0, (track.width - roulette.scroll.width).coerceAtLeast(0))
            ValueAnimator.ofInt(0, destination).apply {
                this.duration = duration
                interpolator = DecelerateInterpolator(1.7f)
                addUpdateListener { animator ->
                    roulette.scroll.scrollTo(animator.animatedValue as Int, 0)
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        onFinished()
                    }
                })
            }.start()
        }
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
                if (upgradeSpinRunning) {
                    toast("Дождись результата апгрейда")
                } else {
                    selectedUpgradeSourceId = phone.id
                    selectedUpgradeTargetId = null
                    selectedUpgradeMultiplier = null
                    render()
                }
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
                    if (upgradeSpinRunning) {
                        toast("Дождись результата апгрейда")
                        return@setOnClickListener
                    }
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
                if (upgradeSpinRunning) {
                    toast("Дождись результата апгрейда")
                } else {
                    selectedUpgradeTargetId = target.id
                    selectedUpgradeMultiplier = null
                    render()
                }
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
        if (success) {
            inventory[target.id] = (inventory[target.id] ?: 0) + 1
            discoveredPhoneIds.add(target.id)
        }
        xp += 15
        selectedUpgradeSourceId = null
        selectedUpgradeTargetId = null
        selectedUpgradeMultiplier = null
        saveGame()
        render()
        toast(if (success) "Успех! Выпал ${target.model} · +15 XP" else "Не повезло: телефон потерян · +15 XP")
    }

    private fun addContractScreen() {
        addSectionTitle("ТЕЛЕФОННЫЙ КОНТРАКТ")
        val owned = ownedPhones()
        contractSelection.toMap().forEach { (id, selected) ->
            val available = inventory[id] ?: 0
            when {
                available <= 0 -> contractSelection.remove(id)
                selected > available -> contractSelection[id] = available
            }
        }
        if (owned.isEmpty()) {
            addEmptyCard("Пока нечего объединять", "Собери телефоны из кейсов, чтобы создать контракт.")
            return
        }

        val selectedCount = contractSelection.values.sum()
        val selectedValue = owned.sumOf { (phone, _) ->
            phone.price * (contractSelection[phone.id] ?: 0)
        }
        val info = panel().apply {
            background = gradient(intArrayOf(Color.rgb(47, 37, 57), cardColor), 18)
        }
        info.addView(text("Обменивай телефоны на новую модель", 17, Color.WHITE, bold = true, bottom = 5))
        info.addView(text("Выбери от 2 до 5 телефонов. Результат может стоить дешевле вложенных.", 12, mutedColor))
        info.addView(text(
            "Выбрано $selectedCount / 5   ·   стоимость ${format(selectedValue)} 🪙",
            13, Color.rgb(215, 195, 255), bold = true, top = 10
        ))
        content.addView(info, marginBottom(12))
        addSectionTitle("ТЕЛЕФОНЫ В КОЛЛЕКЦИИ")

        owned.forEach { (phone, count) ->
            val selected = contractSelection[phone.id] ?: 0
            val row = panel().apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(
                    if (selected > 0) Color.rgb(45, 37, 55) else cardColor,
                    14
                )
            }
            row.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(48), dp(72)).apply {
                marginEnd = dp(8)
            })
            val details = vertical()
            details.addView(text(phone.model, 12, Color.WHITE, bold = true))
            details.addView(text("${format(phone.price)} 🪙 · есть $count", 10, mutedColor, top = 4))
            row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))

            val minus = Button(this).apply {
                text = "−"
                textSize = 17f
                isAllCaps = false
                isEnabled = selected > 0
                setOnClickListener {
                    if (selected <= 1) contractSelection.remove(phone.id)
                    else contractSelection[phone.id] = selected - 1
                    render()
                }
            }
            row.addView(minus, LinearLayout.LayoutParams(dp(40), dp(42)))
            row.addView(text("$selected", 13, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(26), -2))
            val plus = Button(this).apply {
                text = "+"
                textSize = 17f
                isAllCaps = false
                isEnabled = selected < count && selectedCount < 5
                setOnClickListener {
                    contractSelection[phone.id] = selected + 1
                    render()
                }
            }
            row.addView(plus, LinearLayout.LayoutParams(dp(40), dp(42)))
            content.addView(row, marginBottom(8))
        }

        val create = Button(this).apply {
            text = "СОБРАТЬ КОНТРАКТ"
            textSize = 15f
            isAllCaps = false
            isEnabled = selectedCount in 2..5
            setTextColor(Color.WHITE)
            background = rounded(if (isEnabled) accentColor else Color.rgb(65, 63, 70), 14)
            setOnClickListener { resolveContract() }
        }
        content.addView(create, LinearLayout.LayoutParams(-1, dp(54)).apply {
            topMargin = dp(6)
        })
    }

    private fun resolveContract() {
        val selectedCount = contractSelection.values.sum()
        if (selectedCount !in 2..5) {
            toast("Выбери от двух до пяти телефонов")
            return
        }
        val validSelection = contractSelection.all { (id, count) ->
            count > 0 && (inventory[id] ?: 0) >= count && allPhones.any { it.id == id }
        }
        if (!validSelection) {
            contractSelection.clear()
            render()
            toast("Коллекция изменилась — выбери телефоны заново")
            return
        }
        val selectedValue = contractSelection.entries.sumOf { (id, count) ->
            val phone = allPhones.first { it.id == id }
            phone.price * count
        }
        val possibleResults = allPhones.filter { it.price <= selectedValue }
        val totalWeight = possibleResults.sumOf { it.price.toLong() }
        if (totalWeight <= 0L) {
            toast("Для этой суммы нет результата")
            return
        }

        var roll = Random.nextLong(totalWeight)
        val result = possibleResults.first { phone ->
            roll -= phone.price
            roll < 0
        }
        contractSelection.toMap().forEach { (id, count) ->
            repeat(count) { removePhone(id) }
        }
        inventory[result.id] = (inventory[result.id] ?: 0) + 1
        discoveredPhoneIds.add(result.id)
        contractSelection.clear()
        xp += 20
        saveGame()
        render()
        toast("Контракт готов: ${result.model} · ${format(result.price)} 🪙 · +20 XP")
    }

    private fun addProfileScreen() {
        addSectionTitle("ПРОФИЛЬ И ПРОГРЕСС")
        val rankIndex = ranks.indexOfLast { xp >= it.second }.coerceAtLeast(0)
        val (rankName, rankStartXp) = ranks[rankIndex]
        val rankCard = panel().apply {
            background = gradient(intArrayOf(Color.rgb(51, 40, 64), cardColor), 18)
        }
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
        if (nextRank != null) {
            val progress = ((xp - rankStartXp).coerceAtLeast(0) * 100 /
                (nextRank.second - rankStartXp)).coerceIn(0, 100)
            val progressTrack = FrameLayout(this).apply {
                background = rounded(Color.rgb(50, 47, 57), 6)
            }
            val progressFill = View(this).apply {
                background = gradient(intArrayOf(Color.rgb(213, 255, 135), greenColor), 6)
            }
            progressTrack.addView(progressFill, FrameLayout.LayoutParams(0, -1, Gravity.START))
            progressTrack.post {
                val params = progressFill.layoutParams as FrameLayout.LayoutParams
                params.width = progressTrack.width * progress / 100
                progressFill.layoutParams = params
            }
            rankCard.addView(progressTrack, LinearLayout.LayoutParams(-1, dp(9)).apply {
                topMargin = dp(12)
            })
        }
        content.addView(rankCard, marginBottom(12))

        val totalValue = ownedPhones().sumOf { (phone, count) -> phone.price * count }
        val stats = panel()
        stats.addView(text("Стоимость коллекции", 13, mutedColor, bottom = 4))
        stats.addView(text("${format(totalValue)} 🪙", 20, Color.WHITE, bold = true))
        content.addView(stats)
    }

    private fun addCollectionScreen() {
        addSectionTitle("КОЛЛЕКЦИЯ ТЕЛЕФОНОВ")
        val summary = panel()
        val foundCount = allPhones.count { it.id in discoveredPhoneIds }
        summary.addView(text("ОТКРЫТО МОДЕЛЕЙ", 11, mutedColor, bold = true, bottom = 4))
        summary.addView(text("$foundCount / ${allPhones.size}", 22, Color.WHITE, bold = true))
        content.addView(summary, marginBottom(12))

        addCollectionFilter(
            "РЕДКОСТЬ",
            listOf("Все", "Обычный", "Редкий", "Эпический", "Легендарный"),
            collectionRarityFilter
        ) { collectionRarityFilter = it }
        addCollectionFilter(
            "ФИРМА",
            listOf("Все") + allPhones.map(::phoneBrand).distinct().sorted(),
            collectionBrandFilter
        ) { collectionBrandFilter = it }
        addCollectionFilter(
            "СЕРИЯ",
            listOf("Все") + allPhones.map(::phoneSeries).distinct().sorted(),
            collectionSeriesFilter
        ) { collectionSeriesFilter = it }

        val filteredPhones = allPhones
            .filter { collectionRarityFilter == "Все" || it.rarity == collectionRarityFilter }
            .filter { collectionBrandFilter == "Все" || phoneBrand(it) == collectionBrandFilter }
            .filter { collectionSeriesFilter == "Все" || phoneSeries(it) == collectionSeriesFilter }
            .sortedBy { it.model.lowercase() }
        addSectionTitle("МОДЕЛИ · ${filteredPhones.size}")
        if (filteredPhones.isEmpty()) {
            addEmptyCard("Нет моделей по фильтрам", "Попробуй выбрать другие значения.")
            return
        }

        filteredPhones.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEachIndexed { index, phone ->
                row.addView(
                    collectionPhoneTile(phone),
                    LinearLayout.LayoutParams(0, dp(194), 1f).apply {
                        if (index == 0) marginEnd = dp(6) else marginStart = dp(6)
                        bottomMargin = dp(12)
                    }
                )
            }
            if (pair.size == 1) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(194), 1f).apply {
                    marginStart = dp(6)
                })
            }
            content.addView(row)
        }
    }

    private fun addCollectionFilter(
        title: String,
        options: List<String>,
        selected: String,
        onSelected: (String) -> Unit
    ) {
        content.addView(text(title, 10, mutedColor, bold = true, bottom = 5))
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        options.forEach { option ->
            val chip = Button(this).apply {
                text = option
                textSize = 11f
                isAllCaps = false
                setTextColor(if (option == selected) Color.WHITE else mutedColor)
                background = rounded(
                    if (option == selected) accentColor else cardColor,
                    11
                )
                stateListAnimator = null
                setPadding(dp(10), 0, dp(10), 0)
                setOnClickListener {
                    if (option != selected) {
                        onSelected(option)
                        render(resetScroll = true)
                    }
                }
            }
            chips.addView(chip, LinearLayout.LayoutParams(-2, dp(38)).apply {
                marginEnd = dp(6)
            })
        }
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        }
        content.addView(scroll, marginBottom(9))
    }

    private fun collectionPhoneTile(phone: Phone): LinearLayout {
        val discovered = phone.id in discoveredPhoneIds
        val card = vertical().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(7))
            background = rounded(if (discovered) cardColor else Color.rgb(25, 24, 30), 15)
            contentDescription = if (discovered) phone.model else "Неизвестный телефон"
        }
        if (discovered) {
            card.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(62), dp(90)))
            card.addView(text(phone.model, 11, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                maxLines = 2
            }, LinearLayout.LayoutParams(-1, dp(31)))
            val count = inventory[phone.id] ?: 0
            card.addView(
                text(
                    "${phone.rarity} · ${format(phone.price)} 🪙${if (count > 0) " · ×$count" else " · найден"}",
                    9,
                    mutedColor
                ).apply { gravity = Gravity.CENTER },
                LinearLayout.LayoutParams(-1, dp(22))
            )
        } else {
            card.addView(PhoneMysteryView(this), LinearLayout.LayoutParams(dp(62), dp(90)))
            card.addView(text("???", 16, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(-1, dp(31)))
            card.addView(text("ЕЩЁ НЕ НАЙДЕН", 9, mutedColor, bold = true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(-1, dp(22)))
        }
        return card
    }

    private fun phoneBrand(phone: Phone): String {
        val model = phone.model
        return when {
            model.startsWith("Samsung") -> "Samsung"
            model.startsWith("Google Pixel") -> "Google"
            model.startsWith("iPhone") -> "Apple"
            model.startsWith("Redmi") || model.startsWith("Xiaomi") -> "Xiaomi"
            model.startsWith("POCO") -> "POCO"
            model.startsWith("Motorola") || model.startsWith("Moto") -> "Motorola"
            model.startsWith("OnePlus") -> "OnePlus"
            model.startsWith("realme") -> "realme"
            model.startsWith("HONOR") -> "HONOR"
            model.startsWith("Huawei") -> "Huawei"
            model.startsWith("Infinix") -> "Infinix"
            model.startsWith("TECNO") -> "TECNO"
            model.startsWith("Nokia") -> "Nokia"
            model.startsWith("Nothing") -> "Nothing"
            model.startsWith("nubia") -> "nubia"
            model.startsWith("OPPO") -> "OPPO"
            model.startsWith("vivo") -> "vivo"
            else -> "Другие"
        }
    }

    private fun phoneSeries(phone: Phone): String {
        val model = phone.model
        return when {
            model.startsWith("Samsung Galaxy Z Flip") -> "Galaxy Z Flip"
            model.startsWith("Samsung Galaxy Z Fold") -> "Galaxy Z Fold"
            model.startsWith("Samsung Galaxy Z") -> "Galaxy Z"
            model.startsWith("Samsung Galaxy S") -> "Galaxy S"
            model.startsWith("Samsung Galaxy A") -> "Galaxy A"
            model.startsWith("Google Pixel") -> "Pixel"
            model.startsWith("iPhone SE") -> "iPhone SE"
            model.startsWith("iPhone") -> "iPhone"
            model.startsWith("Redmi Note") -> "Redmi Note"
            model.startsWith("Redmi A") -> "Redmi A"
            model.startsWith("Redmi") -> "Redmi"
            model.startsWith("POCO X") -> "POCO X"
            model.startsWith("POCO C") -> "POCO C"
            model.startsWith("POCO M") -> "POCO M"
            model.startsWith("Xiaomi MIX Flip") -> "MIX Flip"
            model.startsWith("Xiaomi") -> "Xiaomi"
            model.startsWith("Motorola Razr") -> "Razr"
            model.startsWith("Motorola Edge") -> "Edge"
            model.startsWith("Moto G") -> "Moto G"
            model.startsWith("OnePlus Nord") -> "Nord"
            model.startsWith("OnePlus") -> "OnePlus"
            model.startsWith("realme C") -> "realme C"
            model.startsWith("realme Note") -> "realme Note"
            model.startsWith("realme") -> "realme"
            model.startsWith("HONOR Magic V") -> "Magic V"
            model.startsWith("HONOR Magic") -> "Magic"
            model.startsWith("HONOR X") -> "HONOR X"
            model.startsWith("HONOR") -> "HONOR"
            model.startsWith("Infinix Smart") -> "Smart"
            model.startsWith("Infinix HOT") -> "HOT"
            model.startsWith("Infinix") -> "Infinix"
            model.startsWith("TECNO Spark") -> "Spark"
            model.startsWith("Nokia G") -> "Nokia G"
            model.startsWith("Nokia") -> "Nokia"
            model.startsWith("Nothing Phone") -> "Nothing Phone"
            model.startsWith("Huawei Mate X") -> "Mate X"
            model.startsWith("Huawei Pocket") -> "Pocket"
            model.startsWith("Huawei") -> "Huawei"
            model.startsWith("nubia Flip") -> "Flip"
            model.startsWith("OPPO Find N") -> "Find N"
            model.startsWith("OPPO") -> "Find X"
            model.startsWith("vivo X Fold") -> "X Fold"
            model.startsWith("vivo") -> "X"
            else -> model.substringBefore(' ')
        }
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

    private fun darken(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] *= 0.62f
        return Color.HSVToColor(hsv)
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

    private fun caseWord(count: Int) = when {
        count % 100 in 11..14 -> "кейсов"
        count % 10 == 1 -> "кейс"
        count % 10 in 2..4 -> "кейса"
        else -> "кейсов"
    }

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
