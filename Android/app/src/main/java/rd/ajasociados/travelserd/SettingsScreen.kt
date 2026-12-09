@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package rd.ajasociados.travelserd

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(store: AppStore) {
    var countryMenu by remember { mutableStateOf(false) }
    var currencyMenu by remember { mutableStateOf(false) }
    var pickHome by remember { mutableStateOf(false) }
    var pickDest by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenTitle(T("Ajustes", "Settings"))
        SectionLabel(T("Apariencia", "Appearance"))
        Card {
            ThemePicker()
            HorizontalDivider()
            val ctx0 = androidx.compose.ui.platform.LocalContext.current
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🌦️  " + T("Fondo del inicio según el clima", "Home background follows the weather"), Modifier.weight(1f))
                Switch(Appearance.weatherBackground, { Appearance.setWeatherBackground(ctx0, it) })
            }
            Text(T("En Info, el fondo cambia con el clima de la ciudad del destino donde estás: sol, nubes, lluvia, tormenta, atardecer o noche. Si todavía no has llegado, usa la ciudad del destino que elegiste.",
                "In Info, the background changes with the weather in the destination city you're in: sun, clouds, rain, storm, sunset or night. If you haven't arrived yet, it uses the destination city you picked."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionLabel("Dock (Beta)")
        Card {
            val ctxDock = androidx.compose.ui.platform.LocalContext.current
            Text(T("Estilo", "Style"))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(!Appearance.dockFloating, { Appearance.setDockFloating(ctxDock, false) }, SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text(T("Clásico", "Classic"))
                }
                SegmentedButton(Appearance.dockFloating, { Appearance.setDockFloating(ctxDock, true) }, SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text(T("Flotante", "Floating"))
                }
            }
            if (Appearance.dockFloating) {
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(T("Títulos en el Dock", "Titles in Dock"), Modifier.weight(1f))
                    Switch(Appearance.dockTitles, { Appearance.setDockTitles(ctxDock, it) })
                }
            }
        }
        SectionLabel(T("Destino", "Destination"))
        Card {
            SettingRow(T("País que visitas", "Country you're visiting"), (if (store.destAuto) "📍 " else "") + "${store.dest.flag} ${store.dest.name}") { pickDest = true }
            Text(T("Sus reglas mandan: formulario de entrada, moneda, bancos, emergencias y sitios oficiales.",
                "Its rules apply: entry form, currency, banks, emergency numbers and official websites."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionLabel(T("Tu país", "Your country"))
        Card {
            SettingRow(T("País de origen", "Home country"), "${store.country.flag} ${store.country.name}") { countryMenu = true }
            Box { DropdownMenu(countryMenu, { countryMenu = false }) {
                Catalog.sortedCountries.forEach { c ->
                    DropdownMenuItem(text = { Text("${c.flag} ${c.name}") }, onClick = { store.setCountry(c); countryMenu = false })
                }
            } }
            HorizontalDivider()
            SettingRow(T("Ciudad de origen", "Home city"), store.homeCity.name) { pickHome = true }
            HorizontalDivider()
            SettingRow(T("Moneda", "Currency"), store.currency) { currencyMenu = true }
            Box { DropdownMenu(currencyMenu, { currencyMenu = false }) {
                Catalog.currencies.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { store.updateCurrency(c); currencyMenu = false }) }
            } }
        }
        SectionLabel(T("Preferencias", "Preferences"))
        Card {
            Text(T("Temperatura", "Temperature"))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(!store.fahrenheit, { store.updateFahrenheit(false) }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("°C") }
                SegmentedButton(store.fahrenheit, { store.updateFahrenheit(true) }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("°F") }
            }
            Text(T("Idioma", "Language"))
            var langMenu by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { langMenu = true }, Modifier.fillMaxWidth()) {
                    Text(if (Lang.mode == "auto") "🌐 " + T("Automático", "Automatic") else Lang.names[Lang.mode] ?: Lang.mode, Modifier.weight(1f))
                    Icon(Icons.Filled.ArrowDropDown, null)
                }
                DropdownMenu(langMenu, { langMenu = false }) {
                    DropdownMenuItem(text = { Text("🌐 " + T("Automático", "Automatic")) }, onClick = { store.updateLang("auto"); langMenu = false })
                    Lang.supported.forEach { c -> DropdownMenuItem(text = { Text(Lang.names[c] ?: c) }, onClick = { store.updateLang(c); langMenu = false }) }
                }
            }
        }
        val ctx = androidx.compose.ui.platform.LocalContext.current
        SectionLabel(T("Búsqueda de vuelos", "Flight search"))
        var flightKey by remember { mutableStateOf(FlightLookup.apiKey(ctx)) }
        Card {
            OutlinedTextField(flightKey, { flightKey = it; FlightLookup.setApiKey(ctx, it) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(T("Clave de AeroDataBox (RapidAPI)", "AeroDataBox key (RapidAPI)")) },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
            TextButton(onClick = { store.openWeb(FlightLookup.SIGNUP_URL) }) { Text("🔑 " + T("Obtener una clave gratis", "Get a free key")) }
            Text(T("Con esta clave, \"Buscar vuelo en línea\" completa tu vuelo con el número y la fecha. Crea una cuenta en RapidAPI, suscríbete al plan gratuito de AeroDataBox y pega aquí tu clave. Sin clave puedes seguir completando el vuelo a mano.",
                "With this key, \"Search flight online\" fills in your flight from its number and date. Create a RapidAPI account, subscribe to AeroDataBox's free plan and paste your key here. Without a key you can still fill in the flight by hand."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionLabel(T("Notificaciones", "Notifications"))
        var tripOn by remember { mutableStateOf(Notifier.tripAlerts(ctx)) }
        var rainOn by remember { mutableStateOf(Notifier.rainAlerts(ctx)) }
        var docsOn by remember { mutableStateOf(Notifier.docAlerts(ctx)) }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(T("Recordatorios del viaje", "Trip reminders"), Modifier.weight(1f))
                Switch(tripOn, { tripOn = it; Notifier.setTripAlerts(ctx, it); if (it) (ctx as? MainActivity)?.requestNotifications(); Notifier.tripChanged(ctx, store.trip, null) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(T("Aviso de lluvia", "Rain alerts"), Modifier.weight(1f))
                Switch(rainOn, { rainOn = it; Notifier.setRainAlerts(ctx, it); if (it) (ctx as? MainActivity)?.requestNotifications() })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(T("Vencimiento de documentos", "Document expiry"), Modifier.weight(1f))
                Switch(docsOn, { docsOn = it; Notifier.setDocAlerts(ctx, it); if (it) (ctx as? MainActivity)?.requestNotifications() })
            }
            Text(T("Te avisamos 48 horas antes de cada vuelo para revisar el formulario de entrada del destino, 24 horas antes para hacer el check-in con la aerolínea, 4 horas antes del vuelo de regreso, cuando cambias tu viaje, cuando se espera lluvia en las próximas horas donde estás y 6 meses antes de que venzan tus documentos.",
                "We remind you 48 hours before each flight to check the destination's entry form, 24 hours before to check in with the airline, 4 hours before your return flight, when you change your trip, when rain is expected in the next hours where you are, and 6 months before your documents expire."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionLabel(TF("Emergencias en {0}", "Emergencies in {0}", store.dest.name))
        Card {
            store.dest.emergency.forEach { e -> Text("📞 ${e.label}: ${e.number}") }
            if (store.dest.emergency.isEmpty()) Text(T("Para este destino todavía no tenemos los números oficiales. Búscalos antes de viajar en el sitio de su gobierno o de tu embajada.",
                "We don't have the official numbers for this destination yet. Look them up before traveling on its government's or your embassy's website."))
        }
        SectionLabel(TF("Aviso legal y fuentes oficiales · {0}", "Legal notice and official sources · {0}", store.dest.name))
        OfficialSourcesCard(store.dest)
        SectionLabel(T("Acerca de", "About"))
        Card {
            Text("Travels2World 3.4")
            Text(T("Clima: Open-Meteo.com · Tasas: ExchangeRate-API · Requisitos de entrada: sitios oficiales de cada gobierno.",
                "Weather: Open-Meteo.com · Rates: ExchangeRate-API · Entry requirements: each government's official websites."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (pickDest) DestinationPickerDialog(store) { pickDest = false }
    if (pickHome) CitySearchDialog(T("Tu ciudad", "Your city"), store.countryCode, { pickHome = false }, chooseCountry = true) { c, code -> store.pickHome(c, code) }
}

@Composable
private fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Text(value, color = MaterialTheme.colorScheme.onSurface)
        Icon(Icons.Filled.ArrowDropDown, null, tint = MaterialTheme.colorScheme.primary)
    }
}
