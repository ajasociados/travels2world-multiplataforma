package rd.ajasociados.travelserd

import android.Manifest
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt

object Brand {
    val sea = Color(0xFF008CB3)
    val sky = Color(0xFF2973D9)
    val sun = Color(0xFFFF9E26)
    val blue = Color(0xFF002D78)
    val red = Color(0xFFCF142B)
}

class MainActivity : androidx.fragment.app.FragmentActivity() {
    private lateinit var store: AppStore
    private var permissionAsked by mutableStateOf(0)
    private var resumeTick by mutableStateOf(0)

    private val askLocation = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { r ->
        store.locationDenied = r.values.none { it }
        permissionAsked++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Lang.load(applicationContext)
        Appearance.load(applicationContext)
        store = AppStore(applicationContext)
        Notifier.createChannels(this)
        Notifier.scheduleRainChecks(this)
        Notifier.tripChanged(this, store.trip, null)
        setContent {
            TravelsTheme {
                key(Lang.mode) { App(store, permissionAsked, resumeTick) { requestLocation() } }
                // El permiso no se pide al abrir: solo cuando el usuario guarda un viaje o activa un aviso.
                LaunchedEffect(Unit) { androidx.compose.runtime.snapshotFlow { store.trip }.drop(1).collect { requestNotifications() } }
            }
        }
    }

    private val askNotifications = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {
        if (it) lifecycleScope.launch { Notifier.checkRain(applicationContext) }
    }

    fun requestNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        lifecycleScope.launch { Notifier.checkRain(applicationContext) }
    }

    fun requestLocation() {
        askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }
}

enum class Tab(val icon: ImageVector) { INFO(Icons.Filled.Info), NEWS(Icons.Filled.Newspaper), ETICKET(Icons.Filled.Flight), PERSONAL(Icons.Filled.AccountCircle), DOCS(Icons.Filled.Lock);
    val label get() = when (this) {
        INFO -> "Info"; NEWS -> T("Noticias", "News")
        ETICKET -> T("Mi viaje", "My trip"); PERSONAL -> T("Mis datos", "My info"); DOCS -> T("Documentos", "Documents")
    }
}

/** Info: clima y hora, tasa de cambio y dónde cambiar, en una sola pestaña. */
@Composable
fun InfoScreen(store: AppStore, permissionAsked: Int, requestLocation: () -> Unit, openSettings: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("travelserd", android.content.Context.MODE_PRIVATE) }
    var page by rememberSaveable { mutableIntStateOf(prefs.getInt("info.page", 0)) }
    Column(Modifier.statusBarsPadding()) {
        // Selector en forma de píldora de vidrio
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f)).border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50)).padding(4.dp)) {
            listOf(T("Clima y hora", "Weather & time"), T("Tasa de cambio", "Exchange rate"), T("Dónde cambiar", "Where to exchange")).forEachIndexed { i, t ->
                val on = page == i
                Box(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (on) Color.White.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable { page = i; prefs.edit().putInt("info.page", i).apply() }.padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center) {
                    Text(t, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = Color.White, maxLines = 2)
                }
            }
        }
        when (page) {
            1 -> CurrencyScreen(store)
            2 -> PlacesScreen(store)
            else -> WeatherScreen(store, permissionAsked, requestLocation, openSettings)
        }
    }
}

/** Noticias importantes: primero el país del visitante, luego el destino. */
@Composable
fun NewsScreen(store: AppStore, openSettings: () -> Unit) {
    var refresh by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ScreenTitle(T("Noticias", "News")) }
            IconButton(onClick = { refresh++ }) { Icon(Icons.Filled.Refresh, T("Actualizar", "Refresh")) }
            IconButton(onClick = openSettings) { Icon(Icons.Filled.Settings, T("Ajustes", "Settings")) }
        }
        NewsView(store, refresh)
    }
}

@Composable
fun App(store: AppStore, permissionAsked: Int, resumeTick: Int, requestLocation: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.INFO) }
    var settings by remember { mutableStateOf(false) }
    var pendingNotices by remember { mutableStateOf<List<Notifier.ActiveNotice>>(emptyList()) }
    var quakeAlert by remember { mutableStateOf<Notifier.QuakeAlert?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val docs = remember { DocStore(ctx.applicationContext) }
    // Cielo del inicio: la ciudad del destino donde estás; si estás fuera, la elegida. Se actualiza cada 20 minutos.
    // Con el destino elegido a mano, el cielo es siempre el de la ciudad elegida de ese país.
    val skyCity = if (store.destAuto) store.here?.takeIf { Destinations.contains(store.dest, it) } ?: store.destCity else store.destCity
    LaunchedEffect(skyCity.id) { while (true) { Sky.load(skyCity); kotlinx.coroutines.delay(20 * 60 * 1000L) } }
    LaunchedEffect(resumeTick, store.onboarded) {
        if (!store.onboarded) return@LaunchedEffect
        val active = Notifier.activeNotices(ctx)
        if (active.isNotEmpty()) pendingNotices = active
    }
    LaunchedEffect(resumeTick, skyCity.id, store.onboarded) {
        if (!store.onboarded) return@LaunchedEffect
        val q = Notifier.checkEarthquake(ctx, skyCity)
        if (q != null) quakeAlert = q
    }
    val home = tab == Tab.INFO
    // Iconos de la barra de estado claros sobre el cielo del inicio o en modo oscuro.
    val lightIcons = home || isSystemInDarkTheme()
    val activity = ctx as? androidx.activity.ComponentActivity
    LaunchedEffect(lightIcons) {
        val t = android.graphics.Color.TRANSPARENT
        activity?.enableEdgeToEdge(
            statusBarStyle = if (lightIcons) androidx.activity.SystemBarStyle.dark(t) else androidx.activity.SystemBarStyle.light(t, t),
            navigationBarStyle = if (lightIcons) androidx.activity.SystemBarStyle.dark(t) else androidx.activity.SystemBarStyle.light(t, t))
    }
    Box(Modifier.fillMaxSize()) {
        val imeVisible = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
        // El inicio va sobre el cielo, con texto claro como una app del tiempo.
        TravelsTheme(dark = if (home) true else isSystemInDarkTheme()) {
            Backdrop(home)
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    if (!imeVisible) {
                        if (Appearance.dockFloating) FloatingNav(tab, showTitles = Appearance.dockTitles) { tab = it }
                        else ClassicNav(tab) { tab = it }
                    }
                },
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    when (tab) {
                        Tab.INFO -> InfoScreen(store, permissionAsked, requestLocation) { settings = true }
                        Tab.NEWS -> NewsScreen(store) { settings = true }
                        Tab.PERSONAL -> Box(Modifier.statusBarsPadding()) { PersonalScreen(docs) { settings = true } }
                        Tab.DOCS -> Box(Modifier.statusBarsPadding()) { DocumentsScreen(docs) }
                        Tab.ETICKET -> Box(Modifier.statusBarsPadding()) { ETicketScreen(store) }
                    }
                }
            }
        }
    }
    if (settings) androidx.compose.ui.window.Dialog(onDismissRequest = { settings = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize()) {
            Backdrop(false)
            Column(Modifier.systemBarsPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { settings = false }) { Text(T("Listo", "Done")) }
                }
                SettingsScreen(store)
            }
        }
    }
    if (!store.onboarded) WelcomeDialog(store)
    if (store.onboarded && quakeAlert != null) {
        val q = quakeAlert!!
        val whenText = remember(q.timeMs) {
            java.time.Instant.ofEpochMilli(q.timeMs).atZone(java.time.ZoneId.systemDefault())
                .format(java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.SHORT).withLocale(Lang.locale))
        }
        AlertDialog(
            onDismissRequest = { Notifier.markQuakeSeen(ctx, q.id); quakeAlert = null },
            title = { Text(TF("⚠️ Terremoto M {0}", "⚠️ Earthquake M {0}", fmt(q.magnitude, 1))) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(q.place, fontWeight = FontWeight.SemiBold)
                    Text(TF("Magnitud: {0} · Profundidad: {1} km", "Magnitude: {0} · Depth: {1} km", fmt(q.magnitude, 1), fmt(q.depthKm, 0)))
                    Text(whenText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(T("Fuente oficial: earthquake.usgs.gov", "Official source: earthquake.usgs.gov"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { Notifier.markQuakeSeen(ctx, q.id); quakeAlert = null }) { Text(T("Entendido", "Got it")) }
            },
        )
    } else if (store.onboarded && pendingNotices.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { Notifier.clearAll(ctx); pendingNotices = emptyList() },
            title = { Text(T("Notificaciones", "Notifications")) },
            text = {
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pendingNotices.forEach { n ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (n.title.isNotEmpty()) Text(n.title, fontWeight = FontWeight.SemiBold)
                            if (n.body.isNotEmpty()) Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { Notifier.clearAll(ctx); pendingNotices = emptyList() }) { Text(T("Entendido", "Got it")) }
            },
        )
    }
}

@Composable
fun WelcomeDialog(store: AppStore) {
    var pickedDestination by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { store.finishOnboarding() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().padding(16.dp), shape = RoundedCornerShape(24.dp)) {
            LazyColumn(contentPadding = PaddingValues(20.dp)) {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌎", fontSize = 56.sp)
                        Text(if (pickedDestination) T("¿De dónde eres?", "Where are you from?") else T("¡Bienvenido! ¿A dónde viajas?", "Welcome! Where are you traveling?"),
                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text(if (pickedDestination)
                                T("Tu país nos sirve para mostrarte el clima de casa y cuánto vale tu moneda en el destino.",
                                    "Your country lets us show the weather back home and what your currency is worth at your destination.")
                            else T("La app se adapta al país que visitas: su formulario de entrada, su moneda, sus bancos, sus emergencias y sus sitios oficiales.",
                                    "The app adapts to the country you visit: its entry form, currency, banks, emergency numbers and official websites."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (pickedDestination) {
                    item { Text(T("Tu país", "Your country"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                    items(Catalog.sortedCountries, key = { it.code }) { c ->
                        Row(Modifier.fillMaxWidth().clickable { store.setCountry(c); store.finishOnboarding() }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(c.flag, fontSize = 22.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(c.name, Modifier.weight(1f))
                            Text(c.currency, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                } else {
                    destinationItems(store) { pickedDestination = true }
                }
            }
        }
    }
}

/** Rows to pick a destination: automatic (where you are), the 15 with official information, then the rest.
 *  Picking a country by hand turns the automatic mode off. */
fun androidx.compose.foundation.lazy.LazyListScope.destinationItems(store: AppStore, onDone: () -> Unit) {
    item { Text(T("Según tu ubicación", "By your location"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
    item {
        Row(Modifier.fillMaxWidth().clickable { store.useLocationForDestination(); onDone() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.MyLocation, null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(T("Automático: el país donde estoy", "Automatic: the country I'm in"), fontWeight = if (store.destAuto) FontWeight.Bold else FontWeight.Normal)
                Text(T("Cambia solo cuando llegas a otro país.", "Changes by itself when you arrive in another country."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (store.destAuto) Text("✓  ", fontWeight = FontWeight.Bold)
        }
        Text(T("Si eliges un país a mano, verás el clima y la hora de ese país aunque todavía no estés allí.",
            "If you pick a country by hand, you'll see that country's weather and time even if you're not there yet."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
    item { Text(T("Con información oficial", "With official information"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp)) }
    items(Destinations.featured, key = { "f" + it.code }) { d -> DestinationRow(store, d) { store.pickDestination(d.code); onDone() } }
    item { Text(T("Clima, hora y divisas", "Weather, time and currency"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp)) }
    items(Destinations.others, key = { "o" + it.code }) { d -> DestinationRow(store, d) { store.pickDestination(d.code); onDone() } }
}

@Composable
private fun DestinationRow(store: AppStore, d: Destination, onPick: () -> Unit) {
    val picked = !store.destAuto && d.code == store.destCode
    Row(Modifier.fillMaxWidth().clickable { onPick() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(d.flag, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Text(d.name, Modifier.weight(1f), fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal)
        if (picked) Text("✓  ", fontWeight = FontWeight.Bold)
        Text(d.currency, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider()
}

/** Full-screen dialog to change the destination from anywhere. */
@Composable
fun DestinationPickerDialog(store: AppStore, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().padding(16.dp), shape = RoundedCornerShape(24.dp)) {
            LazyColumn(contentPadding = PaddingValues(20.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(T("¿A dónde viajas?", "Where are you traveling?"), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClose) { Text(T("Cerrar", "Close")) }
                    }
                }
                destinationItems(store) { onClose() }
            }
        }
    }
}

// ---------- Piezas comunes ----------

/** Barra de pestañas clásica (Material 3) para el modo Clásico de Dock (Beta). */
@Composable
fun ClassicNav(tab: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar {
        Tab.entries.forEach { t ->
            NavigationBarItem(
                selected = tab == t,
                onClick = { if (tab != t) onSelect(t) },
                icon = { Icon(t.icon, contentDescription = t.label) },
                label = { Text(t.label, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
            )
        }
    }
}

/** Barra de pestañas flotante, en forma de píldora translúcida con física Instagram. */
@Composable
fun FloatingNav(tab: Tab, showTitles: Boolean = true, onSelect: (Tab) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.red < 0.3f
    val shape = RoundedCornerShape(32.dp)
    val entries = Tab.entries
    val selectedIndex = entries.indexOf(tab)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "pillPos"
    )
    var arrastrandoBarra by remember { mutableStateOf(false) }
    val currentTab by rememberUpdatedState(tab)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(18.dp, shape)
                .clip(shape)
                .background(if (dark) Color(0xFF151A26).copy(alpha = 0.86f) else Color.White.copy(alpha = 0.9f))
                .border(1.dp, Color.White.copy(alpha = if (dark) 0.14f else 0.7f), shape)
                .padding(6.dp)
                .pointerInput(entries) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            arrastrandoBarra = true
                            val paso = size.width.toFloat() / entries.size
                            val idx = (offset.x / paso).toInt().coerceIn(0, entries.size - 1)
                            val t = entries[idx]
                            if (currentTab != t) {
                                currentOnSelect(t)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = { arrastrandoBarra = false },
                        onDragCancel = { arrastrandoBarra = false },
                        onDrag = { change, _ ->
                            change.consume()
                            val paso = size.width.toFloat() / entries.size
                            val idx = (change.position.x / paso).toInt().coerceIn(0, entries.size - 1)
                            val t = entries[idx]
                            if (currentTab != t) {
                                currentOnSelect(t)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                }
        ) {
            val tabWidth = maxWidth / entries.size

            // Cápsula activa deslizante (Estilo Instagram)
            Box(
                modifier = Modifier
                    .width(tabWidth)
                    .fillMaxHeight()
                    .offset { IntOffset(x = (animatedIndex * tabWidth.toPx()).roundToInt(), y = 0) }
                    .scale(scaleX = if (arrastrandoBarra) 1.15f else 1.0f, scaleY = 1.0f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(primaryColor.copy(alpha = if (dark) 0.24f else 0.14f))
                    .border(
                        BorderStroke(0.5.dp, primaryColor.copy(alpha = if (dark) 0.35f else 0.22f)),
                        RoundedCornerShape(26.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                entries.forEach { t ->
                    val on = tab == t
                    val tint by animateColorAsState(
                        targetValue = if (on) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "tabTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (on) 1.15f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
                        label = "tabScale"
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable {
                                if (tab != t) {
                                    onSelect(t)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            .padding(vertical = if (showTitles) 6.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            t.icon,
                            contentDescription = t.label,
                            tint = tint,
                            modifier = Modifier
                                .size(if (showTitles) 24.dp else 26.dp)
                                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                        )
                        if (showTitles) {
                            Text(
                                t.label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
fun SectionLabel(text: String, icon: ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
        if (icon != null) { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

fun fmt(v: Double, decimals: Int): String {
    val nf = java.text.NumberFormat.getNumberInstance(Lang.locale)
    nf.minimumFractionDigits = decimals; nf.maximumFractionDigits = decimals
    return nf.format(v)
}

private typealias Locale = java.util.Locale
