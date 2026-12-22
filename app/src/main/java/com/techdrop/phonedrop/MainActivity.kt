package com.techdrop.phonedrop

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.widget.ImageView
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.widget.Button
import android.widget.EditText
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
    val weight: Int,
    val screen: String = "",
    val chipset: String = "",
    val memory: String = "",
    val camera: String = "",
    val battery: String = "",
    val operatingSystem: String = ""
)

private data class PhoneSpecs(
    val screen: String,
    val chipset: String,
    val memory: String,
    val camera: String,
    val battery: String,
    val operatingSystem: String,
    val formFactor: String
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
    private var activeAccountUid: String? = null
    private val prefs
        get() = getSharedPreferences(
            activeAccountUid?.let { "phone_drop_account_$it" } ?: "phone_drop",
            MODE_PRIVATE
        )
    private val accountRepository by lazy { AccountRepository(applicationContext) }
    private val uiHandler = Handler(Looper.getMainLooper())
    private val farmCooldownMs = 30 * 60 * 1000L
    private val dailyBonusCooldownMs = 24 * 60 * 60 * 1000L
    private val farmReward = 500
    private val dailyBonusReward = 500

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
            Phone("zfoldspecial", "Samsung Galaxy Z Fold Special Edition", "Легендарный", 2800, 0),
            Phone("galaxya04e", "Samsung Galaxy A04e", "Обычный", 30, 0),
            Phone("redmi12c", "Redmi 12C", "Обычный", 35, 0),
            Phone("pococ40", "POCO C40", "Обычный", 38, 0),
            Phone("motoe13", "Moto E13", "Обычный", 34, 0),
            Phone("nokiac32", "Nokia C32", "Обычный", 40, 0),
            Phone("tecnospark20c", "TECNO Spark 20C", "Обычный", 42, 0),
            Phone("infinixsmart8", "Infinix Smart 8", "Обычный", 38, 0),
            Phone("honorx5plus", "HONOR X5 Plus", "Обычный", 44, 0),
            Phone("realmec51", "realme C51", "Обычный", 39, 0),
            Phone("redmia2plus", "Redmi A2+", "Обычный", 35, 0),
            Phone("galaxya145g", "Samsung Galaxy A14 5G", "Обычный", 60, 0),
            Phone("redminote12", "Redmi Note 12", "Обычный", 72, 0),
            Phone("pocom5", "POCO M5", "Обычный", 64, 0),
            Phone("motog32", "Moto G32", "Обычный", 58, 0),
            Phone("vivoy17s", "vivo Y17s", "Обычный", 62, 0),
            Phone("infinixhot40pro", "Infinix HOT 40 Pro", "Обычный", 88, 0),
            Phone("tecnopova6neo", "TECNO POVA 6 Neo", "Обычный", 110, 0),
            Phone("realmec67", "realme C67", "Обычный", 115, 0),
            Phone("honorx8b", "HONOR X8b", "Редкий", 140, 0),
            Phone("galaxym34", "Samsung Galaxy M34", "Редкий", 160, 0),
            Phone("redminote135g", "Redmi Note 13 5G", "Редкий", 170, 0),
            Phone("pocox5pro", "POCO X5 Pro", "Редкий", 190, 0),
            Phone("galaxya34", "Samsung Galaxy A34", "Редкий", 175, 0),
            Phone("nordce3lite", "OnePlus Nord CE3 Lite", "Редкий", 155, 0),
            Phone("motorolaedge40neo", "Motorola Edge 40 Neo", "Редкий", 220, 0),
            Phone("galaxya54", "Samsung Galaxy A54", "Редкий", 250, 0),
            Phone("redminote12proplus", "Redmi Note 12 Pro+ 5G", "Эпический", 300, 0),
            Phone("pocof5", "POCO F5", "Эпический", 290, 0),
            Phone("realme11proplus", "realme 11 Pro+", "Эпический", 320, 0),
            Phone("honor90", "HONOR 90", "Эпический", 350, 0),
            Phone("pocof5pro", "POCO F5 Pro", "Эпический", 420, 0),
            Phone("oneplusnord3", "OnePlus Nord 3", "Редкий", 390, 0),
            Phone("motorolaedge40pro", "Motorola Edge 40 Pro", "Эпический", 480, 0),
            Phone("redmik60", "Redmi K60", "Эпический", 450, 0),
            Phone("sonyxperia10vi", "Sony Xperia 10 VI", "Редкий", 320, 0),
            Phone("pixel6", "Google Pixel 6", "Редкий", 220, 0),
            Phone("pixel6pro", "Google Pixel 6 Pro", "Редкий", 320, 0),
            Phone("pixel7pro", "Google Pixel 7 Pro", "Эпический", 450, 0),
            Phone("pixel8pro", "Google Pixel 8 Pro", "Эпический", 650, 0),
            Phone("pixel9proxl", "Google Pixel 9 Pro XL", "Легендарный", 900, 0),
            Phone("iphone12mini", "iPhone 12 mini", "Редкий", 250, 0),
            Phone("iphone13mini", "iPhone 13 mini", "Редкий", 350, 0),
            Phone("iphone14promax", "iPhone 14 Pro Max", "Эпический", 700, 0),
            Phone("iphone15promax", "iPhone 15 Pro Max", "Легендарный", 1300, 0),
            Phone("iphone16e", "iPhone 16e", "Эпический", 800, 0),
            Phone("galaxys20", "Samsung Galaxy S20", "Редкий", 450, 0),
            Phone("galaxys20fe", "Samsung Galaxy S20 FE", "Редкий", 400, 0),
            Phone("galaxys21", "Samsung Galaxy S21", "Редкий", 520, 0),
            Phone("galaxys23ultra", "Samsung Galaxy S23 Ultra", "Эпический", 1200, 0),
            Phone("galaxys24plus", "Samsung Galaxy S24+", "Эпический", 1400, 0),
            Phone("zflip3", "Samsung Galaxy Z Flip3", "Редкий", 500, 0),
            Phone("zfold3", "Samsung Galaxy Z Fold3", "Эпический", 950, 0),
            Phone("razr2022", "Motorola Razr 2022", "Редкий", 550, 0),
            Phone("huaweip50pocket", "Huawei P50 Pocket", "Эпический", 850, 0),
            Phone("oppofindn2flip", "OPPO Find N2 Flip", "Эпический", 780, 0),
            Phone("xiaomi12tpro", "Xiaomi 12T Pro", "Эпический", 650, 0),
            Phone("xiaomi13t", "Xiaomi 13T", "Эпический", 720, 0),
            Phone("xiaomi13tpro", "Xiaomi 13T Pro", "Эпический", 950, 0),
            Phone("xiaomi13pro", "Xiaomi 13 Pro", "Эпический", 1100, 0),
            Phone("xiaomi14ultra", "Xiaomi 14 Ultra", "Легендарный", 1800, 0),
            Phone("nothingphone1", "Nothing Phone (1)", "Редкий", 380, 0),
            Phone("nothingphone2", "Nothing Phone (2)", "Эпический", 600, 0),
            Phone("nothingphone2aplus", "Nothing Phone (2a) Plus", "Редкий", 430, 0),
            Phone("nothingphone3", "Nothing Phone (3)", "Легендарный", 1300, 0),
            Phone("sonyxperia1vi", "Sony Xperia 1 VI", "Легендарный", 1600, 0),
            Phone("zfold2", "Samsung Galaxy Z Fold2", "Эпический", 1000, 0),
            Phone("huaweimatex5", "Huawei Mate X5", "Легендарный", 2200, 0),
            Phone("vivoxfold2", "vivo X Fold2", "Эпический", 1500, 0),
            Phone("oppofindn3", "OPPO Find N3", "Легендарный", 2100, 0),
            Phone("honormagicv2", "HONOR Magic V2", "Легендарный", 2400, 0),
            Phone("oneplus13r", "OnePlus 13R", "Эпический", 1350, 0),
            Phone("vivox100pro", "vivo X100 Pro", "Легендарный", 1900, 0),
            Phone("oppofindx8pro", "OPPO Find X8 Pro", "Легендарный", 2300, 0),
            Phone("xiaomi15ultra", "Xiaomi 15 Ultra", "Легендарный", 3200, 0),
            Phone("honormagic6pro", "HONOR Magic6 Pro", "Легендарный", 2100, 0),
            Phone("iphone13pro", "iPhone 13 Pro", "Эпический", 900, 0),
            Phone("galaxys25plus", "Samsung Galaxy S25+", "Легендарный", 2500, 0),
            Phone("huaweimate60pro", "Huawei Mate 60 Pro", "Легендарный", 2200, 0),
            Phone("xiaomi14civi", "Xiaomi 14 Civi", "Эпический", 1500, 0),
            Phone("oneplus11", "OnePlus 11", "Эпический", 1800, 0),
            Phone("zflip7fe", "Samsung Galaxy Z Flip7 FE", "Эпический", 1800, 0),
            Phone("oppofindn3flip", "OPPO Find N3 Flip", "Эпический", 1600, 0),
            Phone("tecnophantomvflip", "TECNO Phantom V Flip", "Эпический", 1200, 0),
            Phone("infinixzeroflip", "Infinix Zero Flip", "Эпический", 1300, 0),
            Phone("razr40ultra", "Motorola Razr 40 Ultra", "Эпический", 1500, 0),
            Phone("iphone16plus", "iPhone 16 Plus", "Легендарный", 2600, 0),
            Phone("xiaomi15pro", "Xiaomi 15 Pro", "Легендарный", 2900, 0),
            Phone("huaweimate70pro", "Huawei Mate 70 Pro", "Легендарный", 3200, 0),
            Phone("vivox200pro", "vivo X200 Pro", "Легендарный", 3400, 0),
            Phone("oppofindx8ultra", "OPPO Find X8 Ultra", "Легендарный", 3800, 0),
            Phone("galaxyw25", "Samsung Galaxy W25", "Легендарный", 4000, 0),
            Phone("huaweipurax", "Huawei Pura X", "Легендарный", 4200, 0),
            Phone("honormagicv4", "HONOR Magic V4", "Легендарный", 4600, 0),
            Phone("xiaomimixfold3", "Xiaomi MIX Fold 3", "Легендарный", 5000, 0),
            Phone("vivoxfoldplus", "vivo X Fold+", "Легендарный", 3900, 0),
            Phone("galaxyw26", "Samsung Galaxy W26", "Легендарный", 5000, 0),
            Phone("xiaomi17promax", "Xiaomi 17 Pro Max", "Легендарный", 6500, 0),
            Phone("honormagicv6", "HONOR Magic V6", "Легендарный", 6000, 0),
            Phone("huaweimatex7", "Huawei Mate X7", "Легендарный", 7000, 0),
            Phone("pixel10a", "Google Pixel 10a", "Эпический", 4500, 0)
        )
        val catalogById = (legacyCases.flatMap { it.phones } + additionalPhones + archivePhones)
            .associateBy { it.id }
        val redmiNote17 = catalogById.getValue("redminote17").copy(
            rarity = "Обычный",
            price = 100
        )
        (catalogById + (redmiNote17.id to redmiNote17))
            .values
            .map { phone ->
                val balancedPrice = when (phone.rarity) {
                    "Обычный" -> phone.price.coerceIn(15, 360)
                    "Редкий" -> phone.price.coerceIn(100, 950)
                    "Эпический" -> phone.price.coerceIn(420, 2200)
                    "Легендарный" -> phone.price.coerceIn(1200, 8500)
                    else -> phone.price
                }
                phone.copy(price = balancedPrice)
            }
            .sortedBy { it.price }
    }

    private val cases by lazy {
        val phoneById = phoneCatalog.associateBy { it.id }
        val regularOdds = listOf(55, 20, 10, 5, 3, 2, 2, 1, 1, 1)
        val premiumOdds = listOf(59, 18, 8, 5, 3, 2, 2, 1, 1, 1)
        listOf(
            makeCase(phoneById, "starter-free", "Бесплатный старт", 0xFF9EE66D.toInt(), 0, "Один бесплатный розыгрыш между редкими находками.", listOf("redmia4", "galaxya04e", "nokiac32", "redmi12c", "motoe13", "pococ40", "redmi13base", "redmi15base", "pococ85", "honorx6c"), regularOdds),
            makeCase(phoneById, "pocket", "На сдачу", 0xFF53C8A4.toInt(), 80, "Доступные смартфоны для первой коллекции.", listOf("redmia4", "redmi13base", "redmi15base", "pococ85", "honorx6c", "galaxya04e", "redmi12c", "pococ40", "motoe13", "nokiac32"), regularOdds),
            makeCase(phoneById, "red-tag", "Красная цена", 0xFFFF795E.toInt(), 100, "Бюджетные находки по приятной цене.", listOf("pocom7", "infinixhot60i", "motog45", "tecnospark40", "galaxya25", "tecnospark20c", "infinixsmart8", "honorx5plus", "realmec51", "redmia2plus"), regularOdds),
            makeCase(phoneById, "student", "Первый дроп", 0xFF56A9F5.toInt(), 140, "Практичные телефоны на каждый день.", listOf("nokiag50", "galaxya24", "galaxya35", "realme12", "motog75", "galaxya145g", "redminote12", "pocom5", "motog32", "vivoy17s"), regularOdds),
            makeCase(phoneById, "battery", "Полный заряд", 0xFF75D36B.toInt(), 220, "Доступные модели и популярные смартфоны.", listOf("nordn30", "pocox6", "redminote13pro", "redminote14pro", "nothing3a", "infinixhot40pro", "tecnopova6neo", "realmec67", "honorx8b", "galaxym34"), regularOdds),
            makeCase(phoneById, "colors", "Яркий экран", 0xFFD77BE8.toInt(), 300, "Смартфоны среднего класса с яркими экранами.", listOf("pixel7a", "s23fe", "oneplus12r", "s24fe", "iphone14base", "redminote135g", "pocox5pro", "galaxya34", "nordce3lite", "motorolaedge40neo"), regularOdds),
            makeCase(phoneById, "first-photo", "Фотоохота", 0xFFFFA05E.toInt(), 400, "Камерофоны и модели для красивых кадров.", listOf("honor200pro", "xiaomi14tpro", "xiaomi15t", "iphone15plus", "pixel10", "galaxya54", "redminote12proplus", "pocof5", "realme11proplus", "honor90"), regularOdds),
            makeCase(phoneById, "turbo", "Турбо", 0xFFFFD34D.toInt(), 320, "Шустрые телефоны для игр и приложений.", listOf("pococ75", "nordce4lite", "nord4", "pocox7pro", "s21fe", "pocof5pro", "oneplusnord3", "motorolaedge40pro", "redmik60", "sonyxperia10vi"), regularOdds),
            makeCase(phoneById, "pixel", "Пиксельный дроп", 0xFF7FAAFF.toInt(), 390, "Линейка Pixel с фирменными камерами.", listOf("pixel6a", "pixel8", "pixel7", "pixel8a", "pixel9a", "pixel6", "pixel6pro", "pixel7pro", "pixel8pro", "pixel9proxl"), regularOdds),
            makeCase(phoneById, "apple", "Яблочный дроп", 0xFF8DD17E.toInt(), 480, "Поколения iPhone — от классики до новинок.", listOf("iphone12", "iphone11", "iphone13", "iphone15", "iphone16", "iphone12mini", "iphone13mini", "iphone14promax", "iphone15promax", "iphone16e"), regularOdds),
            makeCase(phoneById, "night", "Ночной рейд", 0xFF7B78EA.toInt(), 600, "Флагманы с яркими экранами и камерами.", listOf("s21fe", "galaxya36", "galaxya55", "s22", "s24", "galaxys20", "galaxys20fe", "galaxys21", "galaxys23ultra", "galaxys24plus"), regularOdds),
            makeCase(phoneById, "fold", "Складной риск", 0xFF5CCABD.toInt(), 750, "Раскладушки и складные смартфоны разных брендов.", listOf("zflip4", "razr40", "zflip5", "nubiaflip2", "xiaomimixflip", "zflip3", "zfold3", "razr2022", "huaweip50pocket", "oppofindn2flip"), regularOdds),
            makeCase(phoneById, "portrait", "Портрет", 0xFFFFB85E.toInt(), 900, "Камерофоны с эффектным дизайном.", listOf("honor200", "pixel8a", "iphone14plus", "xiaomi14", "xiaomi15", "xiaomi12tpro", "xiaomi13t", "xiaomi13tpro", "xiaomi13pro", "xiaomi14ultra"), regularOdds),
            makeCase(phoneById, "neon", "Неоновый дроп", 0xFFB36BF1.toInt(), 1100, "Необычные корпуса и мощные смартфоны.", listOf("redminote17", "motoedge50neo", "nothing2a", "pocox7pro", "vivoX200ultra", "nothingphone1", "nothingphone2", "nothingphone2aplus", "nothingphone3", "sonyxperia1vi"), regularOdds),
            makeCase(phoneById, "titanium", "Титан", 0xFF78C8D6.toInt(), 1400, "Складные флагманы с разными форм-факторами.", listOf("googlepixelfold", "razr50ultra", "razr60ultra", "fold4", "xiaomimixflip2", "zfold2", "huaweimatex5", "vivoxfold2", "oppofindn3", "honormagicv2"), premiumOdds),
            makeCase(phoneById, "gold", "Золотой запас", 0xFFFFD05B.toInt(), 1700, "Складные смартфоны и редкие модели.", listOf("huaweipocket2", "fold5", "pixel9profold", "zfoldspecial", "huaweimatex6", "oneplus13r", "vivox100pro", "oppofindx8pro", "xiaomi15ultra", "honormagic6pro"), premiumOdds),
            makeCase(phoneById, "shield", "Стальной кейс", 0xFF9BAAC1.toInt(), 2000, "Надёжные модели и редкие флагманы.", listOf("nordce5", "galaxya55", "pixel9", "fold6", "pixel10proxl", "iphone13pro", "galaxys25plus", "huaweimate60pro", "xiaomi14civi", "oneplus11"), premiumOdds),
            makeCase(phoneById, "orbit", "Орбита", 0xFF8173F3.toInt(), 2400, "Складные технологии с разными конструкциями.", listOf("oneplusopen", "honormagicv3", "vivoxfold3pro", "oppofindn5", "honormagicv5", "zflip7fe", "oppofindn3flip", "tecnophantomvflip", "infinixzeroflip", "razr40ultra"), premiumOdds),
            makeCase(phoneById, "lion", "Большой куш", 0xFFF4AE49.toInt(), 2800, "Самые статусные модели коллекции.", listOf("galaxya55", "pixel8a", "fold6", "s24ultra", "pixel10proxl", "iphone16plus", "xiaomi15pro", "huaweimate70pro", "vivox200pro", "oppofindx8ultra"), premiumOdds),
            makeCase(phoneById, "black-hole", "Чёрная дыра", 0xFF7773A8.toInt(), 3300, "Редкие смартфоны из глубины каталога.", listOf("nordce5", "iphone14plus", "s24ultra", "pixel10fold", "fold7", "galaxyw25", "huaweipurax", "honormagicv4", "xiaomimixfold3", "vivoxfoldplus"), premiumOdds),
            makeCase(phoneById, "techdrop-legend", "Джекпот", 0xFFFF775F.toInt(), 4000, "Главный кейс для охотников за легендами.", listOf("galaxya55", "pixel9a", "s25ultra", "pixel10proxl", "iphone17pro", "galaxyw26", "xiaomi17promax", "honormagicv6", "huaweimatex7", "pixel10a"), premiumOdds),
            makeCase(phoneById, "retro", "Раритет", 0xFFD69B68.toInt(), 260, "Старые и культовые модели с характером.", listOf("nokia7plusarchive", "nokia8archive", "motog7archive", "galaxys7archive", "huaweip20proarchive", "iphone11", "galaxyj7primearchive", "redminote7archive", "redminote8archive", "pocox3archive"), regularOdds),
            makeCase(phoneById, "gamer", "Игровой режим", 0xFF7FE0A4.toInt(), 520, "Производительные телефоны для игр и потоков.", listOf("pocof5pro", "redmik60", "oneplusnord3", "nord4", "pocox7pro", "motorolaedge40pro", "realme11proplus", "s21fe", "galaxys23ultra", "oneplus11"), premiumOdds),
            makeCase(phoneById, "camera-pro", "Профессиональная камера", 0xFFEF83A2.toInt(), 980, "Камерофоны для фото и видео высокого уровня.", listOf("honor200pro", "xiaomi14ultra", "xiaomi15ultra", "vivox100pro", "honor90", "pixel9profold", "iphone15promax", "s24ultra", "oppofindx8ultra", "vivox200pro"), premiumOdds),
            makeCase(phoneById, "compact", "Компакт", 0xFF86B7E8.toInt(), 680, "Небольшие и удобные модели для одной руки.", listOf("iphone12mini", "iphone13mini", "pixel7a", "pixel8", "s21fe", "nokiag50", "xiaomi12litearchive", "oneplusnord3", "iphone16e", "pixel9a"), regularOdds),
            makeCase(phoneById, "ultrafold", "Ultra Fold", 0xFF50CBD4.toInt(), 2800, "Премиум-категория складных флагманов.", listOf("fold4", "fold5", "fold6", "fold7", "googlepixelfold", "pixel10fold", "oppofindn3", "honormagicv3", "vivoxfold3pro", "huaweimatex6"), premiumOdds),
            makeCase(phoneById, "flip-night", "Ночная раскладушка", 0xFFAF8BFF.toInt(), 1900, "Стильные раскладные модели с яркими экранами.", listOf("zflip3", "zflip4", "zflip5", "razr40", "razr2022", "oppofindn2flip", "zflip7fe", "nubiaflip2", "xiaomimixflip", "razr40ultra"), premiumOdds),
            makeCase(phoneById, "samsung", "Samsung Vault", 0xFF5E82EC.toInt(), 1350, "Линейка Galaxy от средних до ультра-моделей.", listOf("galaxya55", "galaxya54", "galaxyw25", "s22", "s23fe", "s24", "s24ultra", "s25ultra", "fold6", "fold7"), premiumOdds),
            makeCase(phoneById, "nothing-lab", "Nothing Lab", 0xFFCACED8.toInt(), 760, "Минималистичные Nothing-телефоны всех поколений.", listOf("nothingphone1", "nothingphone2", "nothingphone2aplus", "nothingphone3", "nothing2a", "nothing3a", "motoedge50neo", "pocox7pro", "nordce4lite", "redminote17"), premiumOdds)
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
        require(phoneIds.none { it in upgradeOnlyPhoneIds }) {
            "Upgrade-only phones cannot be placed in case $id"
        }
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
    private var upgradeTargetRarityFilter = "Все"
    private var upgradeSpinRunning = false
    private var caseRevealRunning = false
    private val contractSelection = mutableMapOf<String, Int>()
    private var xp = 0
    private var lastFarmClaimAt = 0L
    private var lastDailyBonusClaimAt = 0L
    private var profileRefreshTask: Runnable? = null
    private var currentAccount: PlayerAccount? = null
    private var accountSyncError: String? = null
    private val accountFriends = mutableListOf<FriendSummary>()
    private val accountFriendRequests = mutableListOf<FriendRequestSummary>()
    private val accountIncomingTrades = mutableListOf<TradeOfferSummary>()
    private var socialDataLoadedForUid: String? = null
    private val galleryAvatarRequestCode = 7317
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
        activeAccountUid = accountRepository.currentUid
        loadGame()
        render()
        if (activeAccountUid != null) {
            accountRepository.fetchCurrentProfile { result ->
                result.onSuccess(::applyRemoteProfile)
                    .onFailure { accountSyncError = it.localizedMessage ?: "Не удалось загрузить облачное сохранение." }
            }
        }
        if (hasUnresolvedDrops()) {
            window.decorView.post { showRestoredBatchResults() }
        }
    }

    override fun onDestroy() {
        profileRefreshTask?.let(uiHandler::removeCallbacks)
        super.onDestroy()
    }

    private fun loadGame() {
        inventory.clear()
        batchDrops.clear()
        discoveredPhoneIds.clear()
        balance = prefs.getInt("balance", 1500)
        xp = prefs.getInt("xp", 0)
        lastFarmClaimAt = prefs.getLong("lastFarmClaimAt", 0L)
        lastDailyBonusClaimAt = prefs.getLong("lastDailyBonusClaimAt", 0L)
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
            .putLong("lastFarmClaimAt", lastFarmClaimAt)
            .putLong("lastDailyBonusClaimAt", lastDailyBonusClaimAt)
            .putString("inventory", json.toString())
            .putString("discoveredPhones", discoveries.toString())
            .putString("pendingCaseDrops", drops.toString())
            .putString("pendingPhone", unresolvedDrops.firstOrNull()?.phone?.id.orEmpty())
            .putString("queuedPhones", JSONArray().apply {
                unresolvedDrops.drop(1).forEach { put(it.phone.id) }
            }.toString())
            .putString("batchCaseId", batchCaseId.takeIf { unresolvedDrops.isNotEmpty() }.orEmpty())
            .apply()
        if (currentAccount != null) {
            accountRepository.syncGame(
                cloudGameSnapshot(),
                onFailure = { error ->
                    accountSyncError = error.localizedMessage ?: "Не удалось синхронизировать прогресс."
                },
                onSuccess = { accountSyncError = null }
            )
        }
    }

    private fun cloudGameSnapshot(): Map<String, Any> = mapOf(
        "balance" to balance,
        "xp" to xp,
        "lastFarmClaimAt" to lastFarmClaimAt,
        "lastDailyBonusClaimAt" to lastDailyBonusClaimAt,
        "inventory" to inventory.toMap(),
        "discoveredPhones" to discoveredPhoneIds.toList(),
        "pendingCaseDrops" to batchDrops.map { drop ->
            mapOf("phoneId" to drop.phone.id, "resolved" to drop.resolved)
        },
        "batchCaseId" to batchCaseId.orEmpty()
    )

    private fun applyRemoteProfile(profile: RemoteProfile) {
        if (profile.account.uid != accountRepository.currentUid) return
        if (currentAccount?.uid != profile.account.uid) {
            accountFriends.clear()
            accountFriendRequests.clear()
            accountIncomingTrades.clear()
            socialDataLoadedForUid = null
        }
        if (activeAccountUid != profile.account.uid) {
            activeAccountUid = profile.account.uid
            contractSelection.clear()
            selectedUpgradeSourceId = null
            selectedUpgradeTargetId = null
            selectedUpgradeMultiplier = null
            loadGame()
        }
        currentAccount = profile.account
        accountSyncError = null
        if (profile.game.isNotEmpty()) {
            storeRemoteGame(profile.game)
            loadGame()
        } else {
            saveGame()
        }
        if (selectedScreen == "account") render()
    }

    private fun storeRemoteGame(game: Map<String, Any>) {
        val savedInventory = JSONObject()
        val inventoryData = game["inventory"] as? Map<*, *> ?: emptyMap<Any, Any>()
        inventoryData.forEach { (id, count) ->
            if (id is String && count is Number && count.toInt() > 0) {
                savedInventory.put(id, count.toInt())
            }
        }
        val discoveries = JSONArray()
        (game["discoveredPhones"] as? List<*>)?.filterIsInstance<String>()?.forEach(discoveries::put)
        val drops = JSONArray()
        (game["pendingCaseDrops"] as? List<*>)?.forEach { value ->
            val item = value as? Map<*, *> ?: return@forEach
            val phoneId = item["phoneId"] as? String ?: return@forEach
            drops.put(JSONObject()
                .put("phoneId", phoneId)
                .put("resolved", item["resolved"] as? Boolean ?: false))
        }
        prefs.edit()
            .putInt("balance", (game["balance"] as? Number)?.toInt() ?: 1500)
            .putInt("xp", (game["xp"] as? Number)?.toInt() ?: 0)
            .putLong("lastFarmClaimAt", (game["lastFarmClaimAt"] as? Number)?.toLong() ?: 0L)
            .putLong("lastDailyBonusClaimAt", (game["lastDailyBonusClaimAt"] as? Number)?.toLong() ?: 0L)
            .putString("inventory", savedInventory.toString())
            .putString("discoveredPhones", discoveries.toString())
            .putString("pendingCaseDrops", drops.toString())
            .putString("batchCaseId", game["batchCaseId"] as? String ?: "")
            .apply()
    }

    private fun signOutAccount() {
        accountRepository.signOut()
        currentAccount = null
        activeAccountUid = null
        accountSyncError = null
        accountFriends.clear()
        accountFriendRequests.clear()
        accountIncomingTrades.clear()
        socialDataLoadedForUid = null
        selectedScreen = "account"
        loadGame()
        render(resetScroll = true)
        toast("Ты вышел из аккаунта. Локальный прогресс сохранён.")
    }

    private fun render(resetScroll: Boolean = false) {
        profileRefreshTask?.let(uiHandler::removeCallbacks)
        profileRefreshTask = null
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

        addAppHeader()
        addBalanceCard()
        addNavigation()
        if (hasUnresolvedDrops()) addPendingBatchBanner()
        when (selectedScreen) {
            "upgrade" -> addUpgradeScreen()
            "contract" -> addContractScreen()
            "collection" -> addCollectionScreen()
            "account" -> addAccountScreen()
            else -> addCasesScreen()
        }
    }

    private fun addAppHeader() {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = gradient(
                intArrayOf(Color.rgb(54, 42, 71), Color.rgb(32, 29, 38)),
                20
            )
        }
        val logo = TextView(this).apply {
            text = "TD"
            textSize = 17f
            setTextColor(Color.rgb(25, 28, 22))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = gradient(intArrayOf(greenColor, Color.rgb(126, 223, 58)), 15)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(50), dp(50)).apply {
            marginEnd = dp(12)
        })
        val brand = vertical()
        brand.addView(text("TECHDROP", 21, Color.WHITE, bold = true, bottom = 2))
        brand.addView(text("СОБИРАЙ. ОТКРЫВАЙ. ПОБЕЖДАЙ.", 9, mutedColor, bold = true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val badge = TextView(this).apply {
            text = "PHONE\nDROP"
            textSize = 9f
            setTextColor(Color.rgb(218, 198, 255))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(46, 39, 57), 11)
        }
        header.addView(badge, LinearLayout.LayoutParams(dp(60), dp(42)))
        content.addView(header, marginBottom(12))
    }

    private fun addNavigation() {
        val tabs = listOf(
            "cases" to "Кейсы",
            "upgrade" to "Апгрейд",
            "contract" to "Контракт",
            "account" to "Аккаунт",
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
        val levelBadge = text("LVL ${ranks.indexOfLast { xp >= it.second } + 1}", 13, greenColor, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(Color.rgb(39, 47, 33), 13)
        }
        card.addView(levelBadge, LinearLayout.LayoutParams(-2, dp(48)))
        content.addView(card, marginBottom(20))
    }

    private fun addSectionTitle(title: String) {
        content.addView(text(title, 12, mutedColor, bold = true), marginBottom(10))
    }

    private fun addWorkflowStrip(labels: List<String>, activeStep: Int) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEachIndexed { index, label ->
            val isActive = index == activeStep
            val isComplete = index < activeStep
            val step = vertical().apply {
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(7), dp(4), dp(7))
                background = when {
                    isActive -> gradient(intArrayOf(Color.rgb(73, 55, 96), Color.rgb(45, 37, 56)), 12)
                    isComplete -> rounded(Color.rgb(39, 49, 33), 12)
                    else -> rounded(Color.rgb(31, 30, 36), 12)
                }
            }
            val color = when {
                isActive -> Color.WHITE
                isComplete -> greenColor
                else -> mutedColor
            }
            step.addView(text("0${index + 1}", 10, color, bold = true, bottom = 2))
            step.addView(text(label, 9, color, bold = true))
            row.addView(step, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                if (index < labels.lastIndex) marginEnd = dp(6)
            })
        }
        content.addView(row, marginBottom(14))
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
        details.addView(text(if (case.cost == 0) "БЕСПЛАТНО" else "${format(case.cost)} 🪙", 11, if (case.cost == 0) greenColor else case.accentColor, bold = true, top = 5))

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11), dp(10), dp(9), dp(10))
            background = if (selected) {
                gradient(intArrayOf(Color.argb(255, 46, 39, 57), Color.argb(255, 31, 29, 36)), 16).apply {
                    setStroke(dp(2), case.accentColor)
                }
            } else {
                gradient(intArrayOf(Color.rgb(38, 36, 44), cardColor), 16).apply {
                    setStroke(dp(1), Color.rgb(48, 46, 54))
                }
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
            text = if (!hasUnresolvedDrops()) if (case.cost == 0) "ОТКРЫТЬ БЕСПЛАТНО" else "ВЫБРАТЬ КЕЙС · 🪙 ${format(case.cost)}"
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
        val maximumAffordable = if (case.cost <= 0) maxCaseBatch else (balance / case.cost).coerceAtMost(maxCaseBatch)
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
        titleBlock.addView(text(if (case.cost == 0) "БЕСПЛАТНО" else "${format(case.cost)} 🪙 за кейс", 13, if (case.cost == 0) greenColor else case.accentColor, bold = true, top = 4))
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
        hero.addView(text(if (case.cost == 0) "${case.name.uppercase()}  ·  БЕСПЛАТНО" else "${case.name.uppercase()}  ·  ${format(case.cost)} 🪙", 10, Color.argb(220, 255, 255, 255), bold = true).apply {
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
            upgradeTargetRarityFilter = "Все"
        }

        val intro = panel().apply {
            background = gradient(intArrayOf(Color.rgb(54, 43, 69), cardColor), 20)
        }
        intro.addView(text("ПРОКАЧАЙ СВОЮ КОЛЛЕКЦИЮ", 15, Color.WHITE, bold = true, bottom = 5))
        intro.addView(text(
            "Поставь телефон на кон и выбери модель дороже. Чем выше цель, тем ниже шанс; при неудаче ставка сгорит.",
            13, mutedColor
        ))
        content.addView(intro, marginBottom(12))
        addWorkflowStrip(
            listOf("ТЕЛЕФОН", "ЦЕЛЬ", "АПГРЕЙД"),
            when {
                selectedUpgradeTargetId != null -> 2
                selectedUpgradeSourceId != null -> 1
                else -> 0
            }
        )

        addSectionTitle("01 · ВЫБЕРИ СТАВКУ")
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
                    upgradeTargetRarityFilter = "Все"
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

        addSectionTitle("02 · ВЫБЕРИ ЦЕЛЬ")
        val allTargets = allPhones
            .filter { it.price > source.price }
            .sortedBy { it.price }
        if (allTargets.isEmpty()) {
            addEmptyCard("Нет доступной цели", "У этой модели нет телефона дороже для апгрейда.")
            return
        }
        val targetRarities = listOf("Обычный", "Редкий", "Эпический", "Легендарный")
            .filter { rarity -> allTargets.any { it.rarity == rarity } }
        if (upgradeTargetRarityFilter != "Все" && upgradeTargetRarityFilter !in targetRarities) {
            upgradeTargetRarityFilter = "Все"
        }
        val targets = allTargets.filter {
            upgradeTargetRarityFilter == "Все" || it.rarity == upgradeTargetRarityFilter
        }
        addSectionTitle("МНОЖИТЕЛЬ")
        addText("Быстрый выбор цели по минимальному множителю", 12, mutedColor, bottom = 7)
        val multiplierRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val multiplierScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(multiplierRow)
        }
        listOf(1.5, 2.0, 5.0, 10.0).forEach { multiplierOption ->
            val isAvailable = allTargets.any { it.price >= source.price * multiplierOption }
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
                stateListAnimator = null
                alpha = if (isAvailable) 1f else 0.45f
                setOnClickListener {
                    if (upgradeSpinRunning) {
                        toast("Дождись результата апгрейда")
                        return@setOnClickListener
                    }
                    val matchingTarget = allTargets.firstOrNull {
                        it.price >= source.price * multiplierOption
                    }
                    if (matchingTarget != null) {
                        selectedUpgradeMultiplier = multiplierOption
                        selectedUpgradeTargetId = matchingTarget.id
                        upgradeTargetRarityFilter = matchingTarget.rarity
                        render()
                    }
                }
            }
            multiplierRow.addView(button, LinearLayout.LayoutParams(dp(72), dp(44)).apply {
                marginEnd = dp(8)
            })
        }
        content.addView(multiplierScroll, marginBottom(8))
        addSectionTitle("ФИЛЬТР РЕДКОСТИ")
        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val filterScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(filterRow)
        }
        (listOf("Все") + targetRarities).forEach { rarity ->
            val selected = upgradeTargetRarityFilter == rarity
            val count = if (rarity == "Все") allTargets.size else allTargets.count { it.rarity == rarity }
            val button = Button(this).apply {
                text = if (rarity == "Все") "Все · $count" else "$rarity · $count"
                textSize = 11f
                isAllCaps = false
                setTextColor(if (selected) Color.WHITE else mutedColor)
                background = rounded(if (selected) accentColor else cardColor, 12)
                stateListAnimator = null
                setOnClickListener {
                    if (upgradeSpinRunning) {
                        toast("Дождись результата апгрейда")
                        return@setOnClickListener
                    }
                    upgradeTargetRarityFilter = rarity
                    val selectedTarget = allTargets.firstOrNull { it.id == selectedUpgradeTargetId }
                    if (rarity != "Все" && selectedTarget?.rarity != rarity) {
                        selectedUpgradeTargetId = null
                        selectedUpgradeMultiplier = null
                    }
                    render()
                }
            }
            filterRow.addView(button, LinearLayout.LayoutParams(
                dp(when (rarity) {
                    "Все" -> 92
                    "Легендарный" -> 126
                    else -> 112
                }),
                dp(42)
            ).apply {
                marginEnd = dp(7)
            })
        }
        content.addView(filterScroll, marginBottom(8))
        val targetLabel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        targetLabel.addView(
            text("ДОСТУПНЫЕ МОДЕЛИ", 11, mutedColor, bold = true),
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        targetLabel.addView(text("${targets.size} из ${allTargets.size}", 11, accentColor, bold = true))
        content.addView(targetLabel, marginBottom(6))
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
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = gradient(intArrayOf(Color.rgb(40, 42, 36), cardColor), 20)
            }
            selection.addView(phoneMiniCard(source, "МОЯ МОДЕЛЬ"), LinearLayout.LayoutParams(0, -2, 1f))
            selection.addView(text("➜", 20, mutedColor, bold = true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(32), -2))
            selection.addView(phoneMiniCard(target, "ЦЕЛЬ"), LinearLayout.LayoutParams(0, -2, 1f))
            content.addView(selection, marginBottom(4))

            addSectionTitle("03 · КРУТИ КОЛЕСО")
            val wheel = UpgradeChanceView(this, chance, multiplier)
            content.addView(wheel, LinearLayout.LayoutParams(dp(252), dp(252)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(4)
                bottomMargin = dp(8)
            })
            val spinButton = Button(this).apply {
                text = "ИСПЫТАТЬ УДАЧУ · ${String.format(java.util.Locale.getDefault(), "%.1f", chance)}%"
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
        addSectionTitle("КОНТРАКТ")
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
            background = gradient(intArrayOf(Color.rgb(53, 42, 69), Color.rgb(31, 29, 36)), 20)
        }
        info.addView(text("СОБЕРИ КОНТРАКТ", 16, Color.WHITE, bold = true, bottom = 4))
        info.addView(text("Обменивай 2–5 телефонов на одну новую модель.", 12, mutedColor, bottom = 12))

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val countStat = vertical().apply {
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = rounded(Color.rgb(39, 35, 48), 13)
            addView(text("ПРЕДМЕТОВ", 9, mutedColor, bold = true, bottom = 3))
            addView(text("$selectedCount / 5", 18, Color.WHITE, bold = true))
        }
        val valueStat = vertical().apply {
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = rounded(Color.rgb(39, 35, 48), 13)
            addView(text("СУММА", 9, mutedColor, bold = true, bottom = 3))
            addView(text("${format(selectedValue)} 🪙", 18, greenColor, bold = true))
        }
        stats.addView(countStat, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginEnd = dp(6)
        })
        stats.addView(valueStat, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginStart = dp(6)
        })
        info.addView(stats, marginBottom(10))

        val progress = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        repeat(5) { index ->
            val segment = View(this).apply {
                background = rounded(
                    if (index < selectedCount) greenColor else Color.rgb(54, 51, 61),
                    4
                )
            }
            progress.addView(segment, LinearLayout.LayoutParams(0, dp(7), 1f).apply {
                if (index < 4) marginEnd = dp(5)
            })
        }
        info.addView(progress, marginBottom(10))
        val possibleResults = allPhones.filter {
            it.id !in upgradeOnlyPhoneIds && it.price <= selectedValue
        }
        val resultSummary = when {
            selectedCount < 2 -> "Добавь ещё ${2 - selectedCount} телефон${if (selectedCount == 0) "а" else ""} — от двух начинается контракт."
            possibleResults.isEmpty() -> "Для этой суммы пока нет доступного результата."
            else -> "В пуле ${possibleResults.size} моделей · максимум ${format(possibleResults.maxOf { it.price })} 🪙."
        }
        info.addView(text(resultSummary, 11, Color.rgb(215, 195, 255), bold = true))
        content.addView(info, marginBottom(10))
        addWorkflowStrip(
            listOf("ВЫБРАТЬ", "2–5 ШТУК", "РЕЗУЛЬТАТ"),
            when {
                selectedCount >= 2 -> 2
                selectedCount > 0 -> 1
                else -> 0
            }
        )
        addSectionTitle("ТЕЛЕФОНЫ · СНАЧАЛА ВЫБРАННЫЕ")

        val sortedOwned = owned.sortedWith(
            compareByDescending<Pair<Phone, Int>> { contractSelection[it.first.id] ?: 0 }
                .thenByDescending { it.first.price }
        )
        sortedOwned.forEach { (phone, count) ->
            val selected = contractSelection[phone.id] ?: 0
            val row = panel().apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = if (selected > 0) {
                    gradient(intArrayOf(Color.rgb(52, 43, 66), Color.rgb(35, 33, 40)), 15)
                } else {
                    rounded(cardColor, 15)
                }
            }
            row.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(52), dp(78)).apply {
                marginEnd = dp(8)
            })
            val details = vertical()
            details.addView(text(phone.model, 12, Color.WHITE, bold = true).apply {
                maxLines = 2
            })
            details.addView(text("${rarityMark(phone.rarity)} ${format(phone.price)} 🪙 · в наличии $count", 10, mutedColor, top = 4))
            row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))

            val minus = Button(this).apply {
                text = "−"
                textSize = 20f
                isAllCaps = false
                isEnabled = selected > 0
                setTextColor(if (isEnabled) Color.WHITE else mutedColor)
                background = rounded(if (isEnabled) Color.rgb(57, 48, 69) else Color.rgb(37, 36, 42), 11)
                stateListAnimator = null
                alpha = if (isEnabled) 1f else 0.45f
                setOnClickListener {
                    if (selected <= 1) contractSelection.remove(phone.id)
                    else contractSelection[phone.id] = selected - 1
                    render()
                }
            }
            row.addView(minus, LinearLayout.LayoutParams(dp(38), dp(40)))
            row.addView(text("$selected", 13, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                background = rounded(if (selected > 0) accentColor else Color.rgb(39, 38, 45), 9)
            }, LinearLayout.LayoutParams(dp(30), dp(30)).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            })
            val plus = Button(this).apply {
                text = "+"
                textSize = 20f
                isAllCaps = false
                isEnabled = selected < count && selectedCount < 5
                setTextColor(if (isEnabled) Color.WHITE else mutedColor)
                background = rounded(if (isEnabled) accentColor else Color.rgb(37, 36, 42), 11)
                stateListAnimator = null
                alpha = if (isEnabled) 1f else 0.45f
                setOnClickListener {
                    contractSelection[phone.id] = selected + 1
                    render()
                }
            }
            row.addView(plus, LinearLayout.LayoutParams(dp(38), dp(40)))
            content.addView(row, marginBottom(8))
        }

        val create = Button(this).apply {
            text = if (selectedCount in 2..5) {
                "СОБРАТЬ КОНТРАКТ · $selectedCount / 5"
            } else {
                "ВЫБЕРИ ЕЩЁ ${2 - selectedCount}"
            }
            textSize = 15f
            isAllCaps = false
            isEnabled = selectedCount in 2..5
            setTextColor(Color.WHITE)
            background = if (isEnabled) {
                gradient(intArrayOf(Color.rgb(185, 143, 255), accentColor), 15)
            } else {
                rounded(Color.rgb(55, 53, 61), 15)
            }
            stateListAnimator = null
            alpha = if (isEnabled) 1f else 0.65f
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
        val possibleResults = allPhones.filter {
            it.id !in upgradeOnlyPhoneIds && it.price <= selectedValue
        }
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

        addFarmingCard()

    }

    private fun addSecretCollectionValue() {
        val totalValue = ownedPhones().sumOf { (phone, count) -> phone.price * count }
        val card = panel().apply {
            background = gradient(intArrayOf(Color.rgb(38, 42, 34), cardColor), 18)
        }
        card.addView(text("СТОИМОСТЬ КОЛЛЕКЦИИ", 11, mutedColor, bold = true, bottom = 6).apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { claimSecretCoins() }
        })
        card.addView(text("${format(totalValue)} 🪙", 22, Color.WHITE, bold = true))
        content.addView(card, marginBottom(12))
    }

    private fun claimSecretCoins() {
        balance += 10_000
        saveGame()
        render()
        toast("Секретный бонус: +10 000 монет")
    }

    private fun addAccountScreen() {
        addSectionTitle("АККАУНТ И ДРУЗЬЯ")
        addSecretCollectionValue()
        val setupError = accountRepository.configurationError
        if (setupError != null) {
            val setup = panel().apply {
                background = gradient(intArrayOf(Color.rgb(65, 47, 42), cardColor), 18)
            }
            setup.addView(text("ПОДКЛЮЧИ SUPABASE", 14, Color.WHITE, bold = true, bottom = 5))
            setup.addView(text(setupError, 12, mutedColor, bottom = 8))
            setup.addView(text(
                "В Supabase создай проект, включи Email Auth и выполни supabase/schema.sql в SQL Editor.",
                11, Color.rgb(237, 191, 157)
            ))
            content.addView(setup, marginBottom(12))
        }

        val account = currentAccount
        if (account == null) {
            addAccountAuthForm(setupError == null)
            return
        }
        addSignedInAccount(account)
        addProfileScreen()
        addSecretCollectionValue()
        loadAccountSocialData(account.uid)
    }

    private fun addAccountAuthForm(isConfigured: Boolean) {
        val form = panel().apply {
            background = gradient(intArrayOf(Color.rgb(48, 39, 61), cardColor), 20)
        }
        form.addView(text("ВХОД В TECHDROP", 16, Color.WHITE, bold = true, bottom = 5))
        form.addView(text("Прогресс привяжется к аккаунту и будет доступен после обновлений и входа на другом устройстве.", 12, mutedColor, bottom = 12))

        val nameInput = accountInput("Имя игрока")
        val emailInput = accountInput("Email", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val passwordInput = accountInput("Пароль", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        form.addView(nameInput, accountInputLayout())
        form.addView(emailInput, accountInputLayout())
        form.addView(passwordInput, accountInputLayout(bottom = 10))

        val signIn = accountButton("ВОЙТИ", accentColor) {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            if (email.isBlank() || password.isBlank()) {
                toast("Введи email и пароль")
            } else {
                accountRepository.signIn(email, password) { result ->
                    result.onSuccess {
                        socialDataLoadedForUid = null
                        applyRemoteProfile(it)
                        toast("Вход выполнен · ${it.account.displayName}")
                    }.onFailure(::showAccountError)
                }
            }
        }
        signIn.isEnabled = isConfigured
        form.addView(signIn, LinearLayout.LayoutParams(-1, dp(48)).apply {
            bottomMargin = dp(8)
        })

        val signUp = accountButton("СОЗДАТЬ АККАУНТ", greenColor) {
            val name = nameInput.text.toString().trim()
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            if (name.length !in 2..24) {
                toast("Имя должно содержать от 2 до 24 символов")
            } else if (email.isBlank() || !email.contains('@')) {
                toast("Введи корректный email")
            } else if (password.length < 6) {
                toast("Пароль должен содержать не менее 6 символов")
            } else {
                accountRepository.signUp(email, password, name, cloudGameSnapshot()) { result ->
                    result.onSuccess {
                        socialDataLoadedForUid = null
                        applyRemoteProfile(it)
                        toast("Аккаунт создан · прогресс сохранён в облаке")
                    }.onFailure(::showAccountError)
                }
            }
        }
        signUp.isEnabled = isConfigured
        form.addView(signUp, LinearLayout.LayoutParams(-1, dp(48)).apply {
            bottomMargin = dp(8)
        })

        val resetPassword = TextView(this).apply {
            text = "Забыл пароль? Отправить ссылку на email"
            textSize = 12f
            setTextColor(Color.rgb(207, 183, 255))
            setPadding(0, dp(10), 0, dp(4))
            setOnClickListener {
                val email = emailInput.text.toString().trim()
                if (email.isBlank() || !email.contains('@')) {
                    toast("Сначала введи email")
                } else {
                    accountRepository.sendPasswordReset(email) { result ->
                        result.onSuccess { toast("Ссылка для сброса пароля отправлена на email") }
                            .onFailure(::showAccountError)
                    }
                }
            }
        }
        form.addView(resetPassword)
        content.addView(form, marginBottom(12))
        addText("Локальная копия прогресса сохраняется на устройстве даже без сети.", 11, mutedColor)
    }

    private fun addSignedInAccount(account: PlayerAccount) {
        val card = panel().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = gradient(intArrayOf(Color.rgb(56, 44, 71), cardColor), 18)
        }
        val savedAvatarUri = prefs.getString("accountAvatarUri", null)
        if (!savedAvatarUri.isNullOrBlank()) {
            val avatarImage = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = rounded(Color.rgb(45, 43, 52), 34)
                clipToOutline = true
                try {
                    contentResolver.openInputStream(android.net.Uri.parse(savedAvatarUri))?.use { stream ->
                        setImageBitmap(BitmapFactory.decodeStream(stream))
                    }
                } catch (_: Exception) {
                    setImageDrawable(null)
                }
            }
            card.addView(avatarImage, LinearLayout.LayoutParams(dp(68), dp(68)).apply { marginEnd = dp(12) })
        } else {
            val avatar = allPhones.firstOrNull { it.id == account.avatarPhoneId }
                ?: allPhones.maxByOrNull { it.price }
            if (avatar != null) {
                card.addView(PhoneIllustrationView(this, avatar), LinearLayout.LayoutParams(dp(68), dp(102)).apply {
                    marginEnd = dp(12)
                })
            }
        }
        val details = vertical()
        details.addView(text(account.displayName, 19, Color.WHITE, bold = true, bottom = 3))
        details.addView(text(account.email, 11, mutedColor, bottom = 7))
        details.addView(text(
            if (accountSyncError == null) "● ОБЛАЧНОЕ СОХРАНЕНИЕ ВКЛЮЧЕНО" else "● ОШИБКА СИНХРОНИЗАЦИИ",
            9,
            if (accountSyncError == null) greenColor else Color.rgb(255, 142, 125),
            bold = true
        ))
        accountSyncError?.let { details.addView(text(it, 10, Color.rgb(255, 174, 158), top = 4)) }
        card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(card, marginBottom(8))

        val profileActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        profileActions.addView(
            accountButton("ИМЯ", Color.rgb(56, 49, 67)) { promptAccountName(account) },
            LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(5) }
        )
        profileActions.addView(
            accountButton("АВАТАР", Color.rgb(56, 49, 67)) { chooseAccountAvatar(account) },
            LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                marginStart = dp(5)
                marginEnd = dp(5)
            }
        )
        profileActions.addView(
            accountButton("ВЫЙТИ", Color.rgb(76, 48, 49)) { signOutAccount() },
            LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(5) }
        )
        content.addView(profileActions, marginBottom(14))

        if (accountFriends.isEmpty()) {
            val empty = panel()
            empty.addView(text("ДРУЗЬЯ", 12, Color.WHITE, bold = true, bottom = 4))
            empty.addView(text("Добавляй друзей по email и отправляй им телефоны, предложения обмена или продажи за игровые монеты.", 11, mutedColor, bottom = 8))
            empty.addView(accountButton("ДОБАВИТЬ ДРУГА ПО EMAIL", accentColor) { promptFriendEmail() })
            content.addView(empty, marginBottom(10))
        } else {
            val titleRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            titleRow.addView(text("ДРУЗЬЯ · ${accountFriends.size}", 12, mutedColor, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
            titleRow.addView(accountButton("＋ ДОБАВИТЬ", accentColor) { promptFriendEmail() }, LinearLayout.LayoutParams(-2, dp(38)))
            content.addView(titleRow, marginBottom(6))
            accountFriends.forEach { friend -> addFriendRow(friend) }
        }

        if (accountFriendRequests.isNotEmpty()) {
            addSectionTitle("ЗАПРОСЫ В ДРУЗЬЯ · ${accountFriendRequests.size}")
            accountFriendRequests.forEach { request ->
                val row = panel().apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                row.addView(text(request.displayName, 13, Color.WHITE, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(accountButton("ПРИНЯТЬ", greenColor) {
                    accountRepository.respondToFriendRequest(request.uid, true) { result ->
                        result.onSuccess { refreshSocialData() }.onFailure(::showAccountError)
                    }
                }, LinearLayout.LayoutParams(dp(92), dp(38)).apply { marginStart = dp(5) })
                row.addView(accountButton("ОТКЛОНИТЬ", Color.rgb(76, 48, 49)) {
                    accountRepository.respondToFriendRequest(request.uid, false) { result ->
                        result.onSuccess { refreshSocialData() }.onFailure(::showAccountError)
                    }
                }, LinearLayout.LayoutParams(dp(96), dp(38)).apply { marginStart = dp(5) })
                content.addView(row, marginBottom(6))
            }
        }

        if (accountIncomingTrades.isNotEmpty()) {
            addSectionTitle("ПРЕДЛОЖЕНИЯ · ${accountIncomingTrades.size}")
            accountIncomingTrades.forEach { offer -> addIncomingTradeRow(offer) }
        }
        content.addView(accountButton("ОБНОВИТЬ ДРУЗЕЙ И ПРЕДЛОЖЕНИЯ", Color.rgb(47, 44, 54)) {
            refreshSocialData()
        }, LinearLayout.LayoutParams(-1, dp(44)).apply {
            topMargin = dp(8)
        })
    }

    private fun loadAccountSocialData(uid: String) {
        if (socialDataLoadedForUid == uid) return
        socialDataLoadedForUid = uid
        accountRepository.loadFriends { result ->
            if (currentAccount?.uid != uid) return@loadFriends
            result.onSuccess {
                accountFriends.clear()
                accountFriends.addAll(it)
                if (selectedScreen == "account") render()
            }.onFailure { accountSyncError = it.localizedMessage ?: "Не удалось загрузить друзей." }
        }
        accountRepository.loadFriendRequests { result ->
            if (currentAccount?.uid != uid) return@loadFriendRequests
            result.onSuccess {
                accountFriendRequests.clear()
                accountFriendRequests.addAll(it)
                if (selectedScreen == "account") render()
            }.onFailure { accountSyncError = it.localizedMessage ?: "Не удалось загрузить запросы." }
        }
        accountRepository.loadIncomingTrades { result ->
            if (currentAccount?.uid != uid) return@loadIncomingTrades
            result.onSuccess {
                accountIncomingTrades.clear()
                accountIncomingTrades.addAll(it)
                if (selectedScreen == "account") render()
            }.onFailure { accountSyncError = it.localizedMessage ?: "Не удалось загрузить предложения." }
        }
    }

    private fun refreshSocialData() {
        socialDataLoadedForUid = null
        accountFriends.clear()
        accountFriendRequests.clear()
        accountIncomingTrades.clear()
        render()
    }

    private fun addFriendRow(friend: FriendSummary) {
        val row = panel().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val avatar = allPhones.firstOrNull { it.id == friend.avatarPhoneId }
        if (avatar != null) {
            row.addView(PhoneIllustrationView(this, avatar), LinearLayout.LayoutParams(dp(34), dp(50)).apply {
                marginEnd = dp(7)
            })
        }
        row.addView(text(friend.displayName, 13, Color.WHITE, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(accountButton("ДЕЙСТВИЯ", accentColor) { showFriendActions(friend) }, LinearLayout.LayoutParams(dp(104), dp(40)))
        content.addView(row, marginBottom(7))
    }

    private fun addIncomingTradeRow(offer: TradeOfferSummary) {
        val row = panel()
        row.addView(text("ОТ ${offer.fromName}", 11, Color.rgb(215, 195, 255), bold = true, bottom = 4))
        row.addView(text(
            "${describePhones(offer.offeredPhones)}\nЗа: ${describePhones(offer.requestedPhones)}${if (offer.requestedCoins > 0) " + ${format(offer.requestedCoins)} 🪙" else ""}",
            12, Color.WHITE, bottom = 8
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(accountButton("ПРИНЯТЬ", greenColor) {
            accountRepository.acceptTrade(offer.id) { result ->
                result.onSuccess {
                    accountIncomingTrades.removeAll { item -> item.id == offer.id }
                    applyRemoteProfile(it)
                    refreshSocialData()
                    toast("Обмен завершён")
                }.onFailure(::showAccountError)
            }
        }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(5) })
        actions.addView(accountButton("ОТКЛОНИТЬ", Color.rgb(76, 48, 49)) {
            accountRepository.closeTrade(offer.id) { result ->
                result.onSuccess { refreshSocialData() }.onFailure(::showAccountError)
            }
        }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(5) })
        row.addView(actions)
        content.addView(row, marginBottom(8))
    }

    private fun showFriendActions(friend: FriendSummary) {
        AlertDialog.Builder(this)
            .setTitle(friend.displayName)
            .setItems(arrayOf("Подарить телефон", "Продать за монеты", "Обменять телефоны")) { _, choice ->
                when (choice) {
                    0 -> choosePhoneForFriend(friend, TradeAction.GIFT)
                    1 -> choosePhoneForFriend(friend, TradeAction.SELL)
                    2 -> choosePhoneForFriend(friend, TradeAction.EXCHANGE)
                }
            }
            .show()
    }

    private enum class TradeAction { GIFT, SELL, EXCHANGE }

    private fun choosePhoneForFriend(friend: FriendSummary, action: TradeAction) {
        val owned = ownedPhones()
        if (owned.isEmpty()) {
            toast("В коллекции пока нет телефонов для передачи")
            return
        }
        val labels = owned.map { (phone, count) ->
            "${phone.model} ×$count · ${format(phone.price)} 🪙"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Выбери телефон")
            .setItems(labels) { _, index ->
                val phone = owned[index].first
                when (action) {
                    TradeAction.GIFT -> sendTradeOffer(friend, phone, emptyMap(), 0)
                    TradeAction.SELL -> promptSalePrice(friend, phone)
                    TradeAction.EXCHANGE -> chooseRequestedPhone(friend, phone)
                }
            }
            .show()
    }

    private fun promptSalePrice(friend: FriendSummary, phone: Phone) {
        val input = accountInput("Цена в игровых монетах", InputType.TYPE_CLASS_NUMBER)
        AlertDialog.Builder(this)
            .setTitle("Продать ${phone.model}")
            .setMessage("Это продажа другу за монеты внутри игры. Реальные платежи не используются.")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Отправить предложение") { _, _ ->
                val coins = input.text.toString().toIntOrNull()
                if (coins == null || coins <= 0) {
                    toast("Укажи цену больше нуля")
                } else {
                    sendTradeOffer(friend, phone, emptyMap(), coins)
                }
            }
            .show()
    }

    private fun chooseRequestedPhone(friend: FriendSummary, offeredPhone: Phone) {
        accountRepository.getFriendGame(friend.uid) { result ->
            result.onSuccess { game ->
                val inventory = (game["inventory"] as? Map<*, *>)
                    ?.mapNotNull { (id, count) ->
                        val phoneId = id as? String ?: return@mapNotNull null
                        val amount = (count as? Number)?.toInt() ?: return@mapNotNull null
                        val phone = allPhones.firstOrNull { it.id == phoneId } ?: return@mapNotNull null
                        if (amount > 0) phone to amount else null
                    }
                    .orEmpty()
                if (inventory.isEmpty()) {
                    toast("У друга нет телефонов для обмена")
                    return@onSuccess
                }
                val labels = inventory.map { (phone, count) ->
                    "${phone.model} ×$count · ${format(phone.price)} 🪙"
                }.toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle("Что попросить у друга?")
                    .setItems(labels) { _, index ->
                        val requested = inventory[index].first
                        sendTradeOffer(friend, offeredPhone, mapOf(requested.id to 1), 0)
                    }
                    .show()
            }.onFailure(::showAccountError)
        }
    }

    private fun sendTradeOffer(
        friend: FriendSummary,
        offeredPhone: Phone,
        requestedPhones: Map<String, Int>,
        requestedCoins: Int
    ) {
        accountRepository.createTradeOffer(
            friend.uid,
            mapOf(offeredPhone.id to 1),
            requestedPhones,
            requestedCoins
        ) { result ->
            result.onSuccess {
                toast("Предложение отправлено ${friend.displayName}")
                refreshSocialData()
            }.onFailure(::showAccountError)
        }
    }

    private fun promptFriendEmail() {
        val input = accountInput("Email друга", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        AlertDialog.Builder(this)
            .setTitle("Добавить друга")
            .setMessage("Запрос будет отправлен на email, привязанный к аккаунту TechDrop.")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Отправить запрос") { _, _ ->
                val email = input.text.toString().trim()
                if (!email.contains('@')) {
                    toast("Введи корректный email")
                } else {
                    accountRepository.sendFriendRequest(email) { result ->
                        result.onSuccess { toast("Запрос в друзья отправлен") }
                            .onFailure(::showAccountError)
                    }
                }
            }
            .show()
    }

    private fun promptAccountName(account: PlayerAccount) {
        val input = accountInput("Имя игрока").apply { setText(account.displayName) }
        AlertDialog.Builder(this)
            .setTitle("Имя игрока")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val name = input.text.toString().trim()
                if (name.length !in 2..24) {
                    toast("Имя должно содержать от 2 до 24 символов")
                } else {
                    updateAccountProfile(name, account.avatarPhoneId)
                }
            }
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != galleryAvatarRequestCode || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        prefs.edit().putString("accountAvatarUri", uri.toString()).apply()
        render()
        toast("Фото установлено как аватар")
    }

    private fun chooseAccountAvatar(account: PlayerAccount) {
        AlertDialog.Builder(this)
            .setTitle("Аватар аккаунта")
            .setItems(arrayOf("Фото из галереи", "Телефон из коллекции")) { _, index ->
                if (index == 0) {
                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "image/*"
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivityForResult(intent, galleryAvatarRequestCode)
                } else {
                    choosePhoneAccountAvatar(account)
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun choosePhoneAccountAvatar(account: PlayerAccount) {
        prefs.edit().remove("accountAvatarUri").apply()
        val phones = allPhones
            .filter { it.id in discoveredPhoneIds }
            .sortedByDescending { it.price }
        if (phones.isEmpty()) {
            toast("Сначала найди телефон — его можно будет поставить на аватар")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Выбери телефон-аватар")
            .setItems(phones.map { "${it.model} · ${it.rarity}" }.toTypedArray()) { _, index ->
                updateAccountProfile(account.displayName, phones[index].id)
            }
            .show()
    }

    private fun updateAccountProfile(name: String, avatarPhoneId: String) {
        accountRepository.updateProfile(name, avatarPhoneId) { result ->
            result.onSuccess {
                currentAccount = currentAccount?.copy(displayName = name, avatarPhoneId = avatarPhoneId)
                accountSyncError = null
                render()
            }.onFailure(::showAccountError)
        }
    }

    private fun accountInput(
        hintText: String,
        inputType: Int = InputType.TYPE_CLASS_TEXT
    ) = EditText(this).apply {
        hint = hintText
        setHintTextColor(mutedColor)
        setTextColor(Color.WHITE)
        textSize = 14f
        this.inputType = inputType
        setSingleLine(true)
        setPadding(dp(13), dp(11), dp(13), dp(11))
        background = rounded(Color.rgb(37, 35, 43), 12)
    }

    private fun accountInputLayout(bottom: Int = 7) = LinearLayout.LayoutParams(-1, dp(48)).apply {
        bottomMargin = dp(bottom)
    }

    private fun accountButton(
        label: String,
        color: Int,
        onClick: () -> Unit
    ) = Button(this).apply {
        text = label
        textSize = 11f
        isAllCaps = false
        setTextColor(if (color == greenColor) Color.rgb(26, 29, 22) else Color.WHITE)
        background = rounded(color, 12)
        stateListAnimator = null
        setOnClickListener { onClick() }
    }

    private fun describePhones(phones: Map<String, Int>): String =
        if (phones.isEmpty()) "ничего" else phones.entries.joinToString { (id, count) ->
            val model = allPhones.firstOrNull { it.id == id }?.model ?: "Неизвестная модель"
            "$model ×$count"
        }

    private fun showAccountError(error: Throwable) {
        accountSyncError = error.localizedMessage ?: "Операция с аккаунтом не удалась."
        toast(accountSyncError ?: "Операция с аккаунтом не удалась.")
        if (selectedScreen == "account") render()
    }

    private fun addFarmingCard() {
        val card = panel().apply {
            background = gradient(intArrayOf(Color.rgb(40, 48, 36), Color.rgb(31, 29, 34)), 20)
        }
        card.addView(text("МОНЕТЫ И НАГРАДЫ", 11, greenColor, bold = true, bottom = 4))
        card.addView(text("Пополняй баланс и возвращайся к открытиям.", 13, mutedColor, bottom = 12))

        val dailyStatus = text("", 12, mutedColor, bottom = 8)
        val dailyButton = Button(this).apply {
            isAllCaps = false
            textSize = 13f
            setTextColor(Color.rgb(24, 27, 21))
            background = rounded(greenColor, 13)
            stateListAnimator = null
            setOnClickListener { claimDailyBonus() }
        }
        val dailyCard = vertical().apply {
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(Color.rgb(35, 40, 32), 15)
            addView(text("ЕЖЕДНЕВНЫЙ БОНУС", 12, Color.WHITE, bold = true, bottom = 4))
            addView(text("+500 монет · раз в 24 часа", 12, mutedColor, bottom = 8))
            addView(dailyStatus)
            addView(dailyButton, LinearLayout.LayoutParams(-1, dp(44)))
        }
        card.addView(dailyCard, marginBottom(9))

        val farmStatus = text("", 12, mutedColor, bottom = 8)
        val farmButton = Button(this).apply {
            isAllCaps = false
            textSize = 13f
            setTextColor(Color.WHITE)
            background = rounded(accentColor, 13)
            stateListAnimator = null
            setOnClickListener { claimFarmReward() }
        }
        val farmCard = vertical().apply {
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(Color.rgb(36, 34, 43), 15)
            addView(text("АВАРИЙНЫЙ ФАРМ", 12, Color.WHITE, bold = true, bottom = 4))
            addView(text("+500 монет · раз в 30 минут", 12, mutedColor, bottom = 8))
            addView(farmStatus)
            addView(farmButton, LinearLayout.LayoutParams(-1, dp(44)))
        }
        card.addView(farmCard)
        content.addView(card, marginBottom(12))

        fun refreshClaimButtons() {
            val now = System.currentTimeMillis()
            val dailyRemaining = (lastDailyBonusClaimAt + dailyBonusCooldownMs - now).coerceAtLeast(0)
            dailyStatus.text = if (dailyRemaining == 0L) {
                "Бонус готов — забери его сейчас."
            } else {
                "Следующий бонус через ${formatDuration(dailyRemaining)}."
            }
            dailyButton.isEnabled = dailyRemaining == 0L
            dailyButton.alpha = if (dailyButton.isEnabled) 1f else 0.55f
            dailyButton.text = if (dailyButton.isEnabled) {
                "ЗАБРАТЬ БОНУС · +${format(dailyBonusReward)} 🪙"
            } else {
                "БОНУС ЧЕРЕЗ ${formatDuration(dailyRemaining)}"
            }

            val farmRemaining = (lastFarmClaimAt + farmCooldownMs - now).coerceAtLeast(0)
            val cheapestPaidCase = cases.filter { it.cost > 0 }.minOfOrNull { it.cost } ?: 1
        val needsCoins = balance < cheapestPaidCase
            farmStatus.text = when {
                !needsCoins -> "Фарм откроется, когда не хватит на самый дешёвый кейс."
                farmRemaining > 0 -> "Следующий сбор через ${formatDuration(farmRemaining)}."
                else -> "Не хватает на кейс? Забери монеты."
            }
            farmButton.isEnabled = needsCoins && farmRemaining == 0L
            farmButton.alpha = if (farmButton.isEnabled) 1f else 0.55f
            farmButton.text = when {
                !needsCoins -> "ДОСТУПНО ПРИ НЕХВАТКЕ МОНЕТ"
                farmRemaining > 0 -> "СОБРАТЬ ЧЕРЕЗ ${formatDuration(farmRemaining)}"
                else -> "СОБРАТЬ · +${format(farmReward)} 🪙"
            }
        }

        refreshClaimButtons()
        val refreshTask = object : Runnable {
            override fun run() {
                if (selectedScreen != "account" || isFinishing) return
                refreshClaimButtons()
                uiHandler.postDelayed(this, 1_000L)
            }
        }
        profileRefreshTask = refreshTask
        uiHandler.postDelayed(refreshTask, 1_000L)
    }

    private fun claimDailyBonus() {
        val now = System.currentTimeMillis()
        if (now - lastDailyBonusClaimAt < dailyBonusCooldownMs) {
            toast("Бонус ещё не готов")
            return
        }
        lastDailyBonusClaimAt = now
        balance += dailyBonusReward
        saveGame()
        render()
        toast("Ежедневный бонус: +${format(dailyBonusReward)} монет")
    }

    private fun claimFarmReward() {
        val now = System.currentTimeMillis()
        val cheapestPaidCase = cases.filter { it.cost > 0 }.minOfOrNull { it.cost } ?: 1
        if (balance >= cheapestPaidCase) {
            toast("Фарм доступен, когда не хватает на самый дешёвый кейс")
            return
        }
        if (now - lastFarmClaimAt < farmCooldownMs) {
            toast("Фарм ещё восстанавливается")
            return
        }
        lastFarmClaimAt = now
        balance += farmReward
        saveGame()
        render()
        toast("Фарм завершён: +${format(farmReward)} монет")
    }

    private fun addCollectionScreen() {
        addSectionTitle("КОЛЛЕКЦИЯ ТЕЛЕФОНОВ")
        val foundCount = allPhones.count { it.id in discoveredPhoneIds }
        val progress = if (allPhones.isEmpty()) 0f else foundCount.toFloat() / allPhones.size
        val filledSegments = (progress * 16).toInt().coerceIn(0, 16)
        val summary = panel().apply {
            background = gradient(
                intArrayOf(Color.rgb(54, 43, 69), Color.rgb(32, 30, 38)),
                16
            )
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        val summaryHeading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        summaryHeading.addView(text("ОТКРЫТО МОДЕЛЕЙ", 11, mutedColor, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        summaryHeading.addView(text("${(progress * 100).toInt()}%", 11, greenColor, bold = true))
        summary.addView(summaryHeading)
        summary.addView(text("$foundCount / ${allPhones.size}", 22, Color.WHITE, bold = true, top = 3, bottom = 7))
        summary.addView(text(
            "█".repeat(filledSegments) + "░".repeat(16 - filledSegments),
            10,
            greenColor,
            bold = true
        ).apply { letterSpacing = 0f })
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
            background = if (discovered) {
                gradient(intArrayOf(Color.rgb(38, 36, 46), cardColor), 15)
            } else {
                rounded(Color.rgb(25, 24, 30), 15)
            }
            contentDescription = if (discovered) phone.model else "Неизвестный телефон"
        }
        if (discovered) {
            val formFactor = phoneSpecifications(phone).formFactor
            card.addView(text(formFactor.uppercase(), 8, accentColor, bold = true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(-1, dp(16)))
            card.isClickable = true
            card.isFocusable = true
            card.setOnClickListener { showPhoneSpecsDialog(phone) }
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

    private fun showPhoneSpecsDialog(phone: Phone) {
        val specs = phoneSpecifications(phone)
        val dialog = Dialog(this)
        val root = vertical().apply {
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = rounded(cardColor, 22)
        }

        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val modelView = PhoneIllustrationView(this, phone)
        heading.addView(modelView, LinearLayout.LayoutParams(dp(112), dp(168)).apply {
            marginEnd = dp(12)
        })
        val titleBlock = vertical().apply { gravity = Gravity.CENTER_VERTICAL }
        titleBlock.addView(text(phone.model, 18, Color.WHITE, bold = true))
        titleBlock.addView(text("${phone.rarity} · ${format(phone.price)} 🪙", 12, rarityColor(phone.rarity), bold = true, top = 4))
        titleBlock.addView(text(specs.formFactor, 9, mutedColor, top = 7))
        heading.addView(titleBlock, LinearLayout.LayoutParams(0, -2, 1f))

        val close = TextView(this).apply {
            text = "×"
            textSize = 28f
            setTextColor(mutedColor)
            gravity = Gravity.CENTER
            setOnClickListener { dialog.dismiss() }
        }
        heading.addView(close, LinearLayout.LayoutParams(dp(36), dp(44)))
        root.addView(heading, marginBottom(10))

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
        }
        val details = vertical()
        val rows = listOf(
            "Производитель" to phoneBrand(phone),
            "Серия" to phoneSeries(phone),
            "Форм-фактор" to specs.formFactor,
            "Экран" to specs.screen,
            "Процессор" to specs.chipset,
            "Память" to specs.memory,
            "Камера" to specs.camera,
            "Аккумулятор" to specs.battery,
            "ОС" to specs.operatingSystem,
            "Редкость" to phone.rarity,
            "Цена в коллекции" to "${format(phone.price)} монет"
        )
        rows.forEachIndexed { index, (label, value) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(10), dp(9), dp(10), dp(9))
                background = if (index % 2 == 0) rounded(Color.rgb(34, 33, 40), 8)
                    else rounded(Color.rgb(30, 29, 35), 8)
            }
            row.addView(text(label, 11, mutedColor).apply { maxLines = 2 }, LinearLayout.LayoutParams(dp(104), -2))
            row.addView(text(value, 12, Color.WHITE, bold = true).apply { maxLines = 3 }, LinearLayout.LayoutParams(0, -2, 1f))
            details.addView(row, marginBottom(4))
        }
        scroll.addView(details)
        root.addView(scroll, LinearLayout.LayoutParams(-1, dp(360)))

        dialog.setContentView(root)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout((dp(420).coerceAtMost(resources.displayMetrics.widthPixels - dp(24))), -2)
        dialog.show()
    }

    private fun phoneSpecifications(phone: Phone): PhoneSpecs {
        if (phone.screen.isNotBlank() || phone.chipset.isNotBlank()) {
            return PhoneSpecs(
                screen = phone.screen.ifBlank { familyScreen(phone) },
                chipset = phone.chipset.ifBlank { familyChipset(phone) },
                memory = phone.memory.ifBlank { familyMemory(phone) },
                camera = phone.camera.ifBlank { familyCamera(phone) },
                battery = phone.battery.ifBlank { familyBattery(phone) },
                operatingSystem = phone.operatingSystem.ifBlank { familyOperatingSystem(phone) },
                formFactor = familyFormFactor(phone)
            )
        }

        val model = phone.model
        val exact = when (model) {
            "iPhone 12" -> PhoneSpecs("6.1\" OLED, 1170×2532", "Apple A14 Bionic", "4 ГБ RAM / 64–256 ГБ", "Dual 12 Мп + 12 Мп", "2815 мАч", "iOS 14 или новее", "Моноблок")
            "iPhone 13" -> PhoneSpecs("6.1\" OLED, 1170×2532", "Apple A15 Bionic", "4 ГБ RAM / 128–512 ГБ", "Dual 12 Мп", "3227 мАч", "iOS 15 или новее", "Моноблок")
            "iPhone 14" -> PhoneSpecs("6.1\" OLED, 1170×2532", "Apple A15 Bionic", "6 ГБ RAM / 128–512 ГБ", "Dual 12 Мп", "3279 мАч", "iOS 16 или новее", "Моноблок")
            "iPhone 15" -> PhoneSpecs("6.1\" OLED, 1179×2556, 60 Гц", "Apple A16 Bionic", "6 ГБ RAM / 128–512 ГБ", "48 Мп + 12 Мп", "3349 мАч", "iOS 17 или новее", "Моноблок")
            "iPhone 16" -> PhoneSpecs("6.1\" OLED, 1179×2556, 60 Гц", "Apple A18", "8 ГБ RAM / 128–512 ГБ", "48 Мп + 12 Мп", "3561 мАч", "iOS 18 или новее", "Моноблок")
            "iPhone 16 Pro" -> PhoneSpecs("6.3\" OLED, 120 Гц", "Apple A18 Pro", "8 ГБ RAM / 128 ГБ–1 ТБ", "48 Мп основная + 48 Мп сверхширокая + 12 Мп теле", "3582 мАч", "iOS 18 или новее", "Моноблок")
            "iPhone 16 Pro Max" -> PhoneSpecs("6.9\" OLED, 120 Гц", "Apple A18 Pro", "8 ГБ RAM / 256 ГБ–1 ТБ", "48 Мп основная + 48 Мп сверхширокая + 48 Мп теле", "4685 мАч", "iOS 18 или новее", "Моноблок")
            "Google Pixel 7" -> PhoneSpecs("6.3\" OLED, 1080×2400, 90 Гц", "Google Tensor G2", "8 ГБ RAM / 128–256 ГБ", "50 Мп + 12 Мп сверхширокая", "4355 мАч", "Android 13 или новее", "Моноблок")
            "Google Pixel 8" -> PhoneSpecs("6.2\" OLED, 1080×2400, 120 Гц", "Google Tensor G3", "8 ГБ RAM / 128–256 ГБ", "50 Мп + 12 Мп сверхширокая", "4575 мАч", "Android 14 или новее", "Моноблок")
            "Google Pixel 9" -> PhoneSpecs("6.3\" OLED, 1080×2424, 120 Гц", "Google Tensor G4", "12 ГБ RAM / 128–256 ГБ", "50 Мп + 48 Мп сверхширокая", "4700 мАч", "Android 14 или новее", "Моноблок")
            "Samsung Galaxy S24" -> PhoneSpecs("6.2\" AMOLED, 2340×1080, 120 Гц", "Snapdragon 8 Gen 3", "8 ГБ RAM / 128–256 ГБ", "50 Мп + 12 Мп + 10 Мп теле", "4000 мАч", "Android 14 с One UI", "Моноблок")
            "Samsung Galaxy S24 Ultra" -> PhoneSpecs("6.8\" AMOLED, 3120×1440, 120 Гц", "Snapdragon 8 Gen 3", "12 ГБ RAM / 256 ГБ–1 ТБ", "200 Мп + 12 Мп + 10 Мп + 50 Мп", "5000 мАч", "Android 14 с One UI", "Моноблок")
            "Samsung Galaxy Z Fold6" -> PhoneSpecs("7.6\" внутр., 2160×1856 + 6.3\" внеш.", "Snapdragon 8 Gen 3", "12 ГБ RAM / 256 ГБ–1 ТБ", "50 Мп + 12 Мп + 10 Мп", "4400 мАч", "Android 14 с One UI", "Складной")
            "Samsung Galaxy Z Flip6" -> PhoneSpecs("6.7\" внутр. + 3.4\" внеш., AMOLED", "Snapdragon 8 Gen 3", "12 ГБ RAM / 256–512 ГБ", "50 Мп + 12 Мп сверхширокая", "4000 мАч", "Android 14 с One UI", "Раскладной")
            else -> null
        }
        if (exact != null) return exact

        return PhoneSpecs(
            screen = familyScreen(phone),
            chipset = familyChipset(phone),
            memory = familyMemory(phone),
            camera = familyCamera(phone),
            battery = familyBattery(phone),
            operatingSystem = familyOperatingSystem(phone),
            formFactor = familyFormFactor(phone)
        )
    }

    private fun familyFormFactor(phone: Phone): String = when {
        phone.model.contains("Fold", ignoreCase = true) || phone.model.contains("Magic V", ignoreCase = true) ||
            phone.model.contains("X Fold", ignoreCase = true) || phone.model.contains("Find N", ignoreCase = true) ||
            phone.model.contains("Pocket", ignoreCase = true) || phone.model.contains("Flip", ignoreCase = true) ||
            phone.model.contains("Razr", ignoreCase = true) -> "Складной"
        else -> "Моноблок"
    }

    private fun familyScreen(phone: Phone): String = when {
        phone.rarity == "Легендарный" -> "6.5–6.9\" AMOLED/OLED, до 120 Гц"
        phone.rarity == "Эпический" -> "6.3–6.7\" AMOLED/OLED/LCD, 90–120 Гц"
        phone.rarity == "Редкий" -> "6.1–6.6\" AMOLED/OLED/LCD, до 90 Гц"
        else -> "6.0–6.5\" IPS/AMOLED, до 90 Гц"
    }

    private fun familyChipset(phone: Phone): String = when {
        phoneBrand(phone) == "Apple" -> "Apple Silicon для соответствующего поколения"
        phone.rarity == "Легендарный" -> "Современный флагманский процессор"
        phone.rarity == "Эпический" -> "Среднефлагманский процессор"
        phone.rarity == "Редкий" -> "Среднебюджетный процессор"
        else -> "Бюджетный процессор"
    }

    private fun familyMemory(phone: Phone): String = when (phone.rarity) {
        "Легендарный" -> "8–12 ГБ RAM / 256 ГБ–1 ТБ"
        "Эпический" -> "6–8 ГБ RAM / 128–256 ГБ"
        "Редкий" -> "4–8 ГБ RAM / 128–256 ГБ"
        else -> "2–4 ГБ RAM / 32–128 ГБ"
    }

    private fun familyCamera(phone: Phone): String = when (phone.rarity) {
        "Легендарный" -> "Основная камера флагманского уровня с несколько модулями"
        "Эпический" -> "Основная камера высокого разрешения с дополнительными модулями"
        "Редкий" -> "Основная камера с одним или двумя дополнительными модулями"
        else -> "Основная камера с базовым дополнительным модулем или без него"
    }

    private fun familyBattery(phone: Phone): String = when (phone.rarity) {
        "Легендарный" -> "4500–5000 мАч"
        "Эпический" -> "4000–5000 мАч"
        "Редкий" -> "4000–5000 мАч"
        else -> "3000–5000 мАч"
    }

    private fun familyOperatingSystem(phone: Phone): String = when (phoneBrand(phone)) {
        "Apple" -> "iOS текущего поколения модели"
        "Samsung" -> "Android с оболочкой One UI"
        "Google" -> "Android без дополнительных оболочек"
        else -> "Android с фирменной оболочкой производителя"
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
            model.startsWith("Sony Xperia") -> "Sony"
            model.startsWith("HONOR") -> "HONOR"
            model.startsWith("Huawei") -> "Huawei"
            model.startsWith("Infinix") -> "Infinix"
            model.startsWith("TECNO") -> "TECNO"
            model.startsWith("Nokia") -> "Nokia"
            model.startsWith("Nothing") -> "Nothing"
            model.startsWith("nubia") -> "nubia"
            model.startsWith("OPPO") -> "OPPO"
            model.startsWith("vivo") -> "vivo"
            model.startsWith("LG") -> "LG"
            model.startsWith("HTC") -> "HTC"
            model.startsWith("ASUS") -> "ASUS"
            model.startsWith("Meizu") -> "Meizu"
            model.startsWith("ZTE") -> "ZTE"
            model.startsWith("BlackBerry") -> "BlackBerry"
            model.startsWith("Fairphone") -> "Fairphone"
            model.startsWith("Alcatel") -> "Alcatel"
            model.startsWith("Micromax") -> "Micromax"
            model.startsWith("Lava") -> "Lava"
            model.startsWith("Sharp") -> "Sharp"
            model.startsWith("Panasonic") -> "Panasonic"
            model.startsWith("LeEco") -> "LeEco"
            model.startsWith("Lenovo") -> "Lenovo"
            else -> "Другие"
        }
    }

    private fun phoneSeries(phone: Phone): String {
        val model = phone.model
        return when {
            model.startsWith("Samsung Galaxy Z Flip") -> "Galaxy Z Flip"
            model.startsWith("Samsung Galaxy Z Fold") -> "Galaxy Z Fold"
            model.startsWith("Samsung Galaxy Z") -> "Galaxy Z"
            model.startsWith("Samsung Galaxy Note") -> "Galaxy Note"
            model.startsWith("Samsung Galaxy S") -> "Galaxy S"
            model.startsWith("Samsung Galaxy M") -> "Galaxy M"
            model.startsWith("Samsung Galaxy A") -> "Galaxy A"
            model.startsWith("Samsung Galaxy W") -> "Galaxy W"
            model.startsWith("Sony Xperia") -> "Xperia"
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
            model.startsWith("Redmi K") -> "Redmi K"
            model.startsWith("Xiaomi Mi") -> "Mi"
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
            model.startsWith("Nokia C") -> "Nokia C"
            model.startsWith("Nokia ") -> "Nokia number series"
            model.startsWith("Nokia") -> "Nokia"
            model.startsWith("Sony Xperia") -> "Xperia"
            model.startsWith("Nothing Phone") -> "Nothing Phone"
            model.startsWith("Huawei Mate X") -> "Mate X"
            model.startsWith("Huawei Mate") -> "Mate"
            model.startsWith("Huawei Pocket") -> "Pocket"
            model.startsWith("Huawei Pura") -> "Pura"
            model.startsWith("Huawei P") -> "Huawei P"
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
            background = if (selected) {
                gradient(intArrayOf(Color.rgb(65, 50, 84), Color.rgb(37, 34, 42)), 15)
            } else {
                rounded(Color.rgb(34, 33, 39), 15)
            }
            setOnClickListener { onClick() }
            contentDescription = "${phone.model}, ${phone.rarity}, $detail"
            addView(text("${rarityMark(phone.rarity)} ${phone.rarity.uppercase()}", 9, rarityColor(phone.rarity), bold = true).apply {
                maxLines = 1
            }, LinearLayout.LayoutParams(-1, dp(18)))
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
            background = if (label == "ЦЕЛЬ") {
                gradient(intArrayOf(Color.rgb(42, 48, 34), Color.rgb(35, 33, 40)), 15)
            } else {
                gradient(intArrayOf(Color.rgb(48, 39, 61), Color.rgb(35, 33, 40)), 15)
            }
        }
        card.addView(text(label, 9, if (label == "ЦЕЛЬ") greenColor else Color.rgb(208, 183, 255), bold = true, bottom = 3))
        card.addView(PhoneIllustrationView(this, phone), LinearLayout.LayoutParams(dp(58), dp(84)))
        card.addView(text(phone.model, 10, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            maxLines = 2
        }, LinearLayout.LayoutParams(-1, dp(30)))
        card.addView(text("${rarityMark(phone.rarity)} ${format(phone.price)} 🪙", 10, greenColor, bold = true).apply {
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

    private fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs + 999) / 1_000
        val hours = totalSeconds / 3_600
        val minutes = (totalSeconds % 3_600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "${hours}ч ${minutes}м"
        } else {
            "${minutes}м ${seconds}с"
        }
    }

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

    private fun rarityColor(rarity: String) = when (rarity) {
        "Легендарный" -> Color.rgb(255, 178, 86)
        "Эпический" -> Color.rgb(197, 149, 255)
        "Редкий" -> Color.rgb(113, 181, 255)
        else -> Color.rgb(197, 198, 205)
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}
