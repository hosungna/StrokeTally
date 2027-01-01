package com.hosungna.golfscorecard

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import android.os.LocaleList
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.delay
import java.util.Locale

private const val PREFS_NAME = "stroketally_prefs"

// ─────────────────────────────────────────────────────────────────────────────
// AdMob — StrokeTally Android.
// Live banner unit "StrokeTally Banner" (AdMob publisher pub-2947983745736162).
// ─────────────────────────────────────────────────────────────────────────────
const val ADMOB_BANNER_UNIT_ID: String = "ca-app-pub-2947983745736162/2385943308"

/** Host (Activity) context, kept outside the in-app localized context override. */
val LocalHostContext = staticCompositionLocalOf<Context> { error("Host context not provided") }

/** Every visible label is read through this wrapper built from the chosen in-app language. */
class LocalizedStrings(private val res: Resources) {
    fun get(id: Int, vararg args: Any): String =
        if (args.isEmpty()) res.getString(id) else res.getString(id, *args)
}

val LocalStrings = staticCompositionLocalOf<LocalizedStrings> { error("Localized strings not provided") }

@Composable
@ReadOnlyComposable
fun str(id: Int, vararg args: Any): String = LocalStrings.current.get(id, *args)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        try {
            MobileAds.initialize(this) {}
        } catch (_: Throwable) {
            // Placeholder AdMob ID: the app keeps working without ads.
        }
        setContent { StrokeTallyApp() }
    }
}

@Composable
fun StrokeTallyApp() {
    val hostContext = LocalContext.current
    val db = remember { Store.loadDb(hostContext) }
    val prefs = remember { hostContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var settings by remember { mutableStateOf(loadSettings(prefs)) }
    var rounds by remember { mutableStateOf(Store.roundsFromJson(prefs.getString(Store.KEY_ROUNDS, null))) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun persistSettings(s: AppSettings) {
        settings = s
        prefs.edit().putString(Store.KEY_SETTINGS, Store.settingsToJson(s)).apply()
    }

    fun persistRounds(list: List<Round>) {
        rounds = list
        prefs.edit().putString(Store.KEY_ROUNDS, Store.roundsToJson(list)).apply()
    }

    val courses = remember(settings.customCourses, db.courses) { Core.mergeCourses(db.courses, settings.customCourses) }
    val roundFinishedMsg = str(R.string.round_finished)
    val active = Core.activeRound(rounds)
    val editing = rounds.firstOrNull { it.id == editingId }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(2600)
            notice = null
        }
    }

    CompositionLocalProvider(LocalHostContext provides hostContext) {
        LocalizedContent(settings.lang) {
            StrokeTallyTheme(sunlight = settings.sunlight) {
                val pal = LocalPalette.current
                if (editing != null) {
                    HoleEntryScreen(
                        round = editing,
                        settings = settings,
                        onRound = { updated -> persistRounds(Core.upsertRound(rounds, updated)) },
                        onBack = { editingId = null },
                        onSettings = { persistSettings(it) },
                        onFinished = {
                            editingId = null
                            tab = 1
                            notice = roundFinishedMsg
                        }
                    )
                } else {
                    Scaffold(
                        containerColor = pal.bg,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            Header(
                                settings = settings,
                                onLang = { persistSettings(settings.copy(lang = it)) },
                                onSunlight = { persistSettings(settings.copy(sunlight = !settings.sunlight)) }
                            )
                        },
                        bottomBar = {
                            Column(Modifier.fillMaxWidth()) {
                                // Banner ONLY on History & Stats — never on the Round tab or Hole Entry.
                                if (tab != 0) BannerAdView()
                                BottomNav(tab = tab, onTab = { tab = it })
                            }
                        }
                    ) { inner ->
                        Column(Modifier.fillMaxSize().padding(inner)) {
                            if (notice != null) {
                                Text(
                                    text = notice!! + "  ✕",
                                    color = pal.onPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(pal.primary)
                                        .clickable { notice = null }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            Box(Modifier.fillMaxSize()) {
                                when (tab) {
                                    0 -> RoundScreen(
                                        settings = settings,
                                        courses = courses,
                                        regions = db.regions,
                                        attribution = db.attribution,
                                        active = active,
                                        onResume = { active?.let { editingId = it.id } },
                                        onStart = { course, name, dateIso, tee, holes ->
                                            val id = "r" + System.currentTimeMillis().toString()
                                            val r = Core.newRound(id, course, name, dateIso, tee, holes)
                                            persistRounds(Core.upsertRound(rounds, r))
                                            if (course != null) {
                                                persistSettings(settings.copy(recents = Core.pushRecent(settings.recents, course.id, 8)))
                                            }
                                            editingId = id
                                        },
                                        onSettings = { persistSettings(it) }
                                    )
                                    1 -> HistoryScreen(
                                        rounds = rounds,
                                        lang = settings.lang,
                                        onResume = { editingId = it.id },
                                        onDelete = { id -> persistRounds(Core.deleteRound(rounds, id)) }
                                    )
                                    else -> StatsScreen(rounds = rounds, lang = settings.lang)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Wraps the UI in the chosen in-app language (KO or EN) so it switches live on every phone. */
@Composable
fun LocalizedContent(lang: Lang, content: @Composable () -> Unit) {
    val hostContext = LocalHostContext.current
    val config = remember(lang, hostContext) {
        val locale = if (lang == Lang.KO) Locale.KOREAN else Locale.ENGLISH
        Configuration(hostContext.resources.configuration).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
        }
    }
    val localized = remember(lang, hostContext, config) { hostContext.createConfigurationContext(config) }
    val strings = remember(localized) { LocalizedStrings(localized.resources) }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides config,
        LocalStrings provides strings
    ) {
        key(lang) { content() }
    }
}

private fun loadSettings(prefs: android.content.SharedPreferences): AppSettings {
    Store.settingsFromJson(prefs.getString(Store.KEY_SETTINGS, null))?.let { return it }
    val defaultLang = if (Locale.getDefault().language == "ko") Lang.KO else Lang.EN
    return AppSettings(lang = defaultLang)
}

@Composable
private fun Header(settings: AppSettings, onLang: (Lang) -> Unit, onSunlight: () -> Unit) {
    val pal = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(pal.bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(str(R.string.app_name), color = pal.ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text(str(R.string.app_tagline), color = pal.muted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            SegGroup {
                SegPill(str(R.string.lang_ko), settings.lang == Lang.KO) { onLang(Lang.KO) }
                SegPill(str(R.string.lang_en), settings.lang == Lang.EN) { onLang(Lang.EN) }
            }
            Spacer(Modifier.width(6.dp))
            SegGroup {
                SegPill("☀ " + str(R.string.sunlight), settings.sunlight) { onSunlight() }
            }
        }
    }
}

@Composable
private fun BottomNav(tab: Int, onTab: (Int) -> Unit) {
    val pal = LocalPalette.current
    val items = listOf(
        Triple("⛳", R.string.tab_round, 0),
        Triple("🗂", R.string.tab_history, 1),
        Triple("📊", R.string.tab_stats, 2)
    )
    Column(Modifier.fillMaxWidth().background(pal.card).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.border))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp)) {
            for ((glyph, labelRes, idx) in items) {
                val selected = tab == idx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTab(idx) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(glyph, color = if (selected) pal.primary else pal.muted, fontSize = 18.sp)
                    Spacer(Modifier.height(1.dp))
                    Text(
                        str(labelRes),
                        color = if (selected) pal.primary else pal.muted,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Bottom AdMob banner slot — shown ONLY on History & Stats tabs. */
@Composable
fun BannerAdView() {
    val host = LocalHostContext.current
    val pal = LocalPalette.current
    Box(
        modifier = Modifier.fillMaxWidth().background(pal.bg),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(50.dp),
            factory = {
                AdView(host).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = ADMOB_BANNER_UNIT_ID
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    try {
                        loadAd(AdRequest.Builder().build())
                    } catch (_: Throwable) {
                    }
                }
            }
        )
    }
}
