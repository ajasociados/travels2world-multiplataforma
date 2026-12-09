@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package rd.ajasociados.travelserd

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.DateFormat
import java.util.Date


@Composable
fun ETicketScreen(store: AppStore) {
    var portal by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<ETicket?>(null) }
    var showing by remember { mutableStateOf<ETicket?>(null) }
    var deletingTicket by remember { mutableStateOf<ETicket?>(null) }
    LaunchedEffect(Unit) { store.rememberFlights() }

    var page by rememberSaveable { mutableIntStateOf(0) }   // 0 = Mi viaje, 1 = Itinerario

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenTitle(T("Mi viaje", "My trip")) }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(selected = page == 0, onClick = { page = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text(T("Mi viaje", "My trip")) }
                SegmentedButton(selected = page == 1, onClick = { page = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text(T("Itinerario", "Itinerary")) }
            }
        }
        if (page == 1) {
            item { ItineraryPage(store) }
        } else {
        item { TripCard(store) }
        item { FlightHistoryCard(store) }
        item { SectionLabel(TF("Para entrar a {0}", "To enter {0}", store.dest.name), Icons.Filled.QrCode2) }
        item { EntryCard(store.dest) { portal = it } }
        item { SectionLabel(T("Ten a mano", "Have at hand")) }
        item {
            Card {
                listOf(
                    Icons.Filled.Badge to T("Pasaporte de cada viajero", "Passport of each traveler"),
                    Icons.Filled.Flight to T("Aerolínea, número de vuelo y fecha", "Airline, flight number and date"),
                    Icons.Filled.Hotel to T("Dirección del hotel o alojamiento", "Hotel or accommodation address"),
                    Icons.Filled.Email to T("Correo electrónico para recibir el comprobante", "Email to receive the confirmation"),
                    Icons.Filled.CreditCard to T("Tarjeta, si el trámite tiene costo (págalo solo en el sitio oficial)", "A card, if the form has a fee (pay only on the official website)"),
                ).forEach { (icon, text) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(12.dp)); Text(text)
                    }
                }
            }
        }
        item { SectionLabel(T("Mis comprobantes de entrada", "My entry passes")) }
        if (store.tickets.isEmpty()) {
            item { Text(T("Aún no tienes comprobantes guardados.", "You have no saved entry passes yet."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(store.tickets.sortedByDescending { it.date }, key = { it.id }) { t ->
            Row(Modifier.fillMaxWidth().glass()
                .clickable { showing = t }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (t.arrival) Icons.Filled.FlightLand else Icons.Filled.FlightTakeoff, null, tint = if (t.arrival) Brand.sea else Brand.sun)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.travelerName.ifBlank { T("Viajero", "Traveler") }, fontWeight = FontWeight.SemiBold)
                    Text(listOf(if (t.arrival) T("Llegada", "Arrival") else T("Salida", "Departure"), t.flight,
                        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(t.date))).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (t.qrFile != null) Icon(Icons.Filled.QrCode2, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = { deletingTicket = t }) { Icon(Icons.Filled.Delete, T("Borrar", "Delete")) }
            }
        }
        item {
            OutlinedButton(onClick = { editing = newTicket(store) }, Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text(T("Guardar un comprobante (QR)", "Save an entry pass (QR)"))
            }
        }
        }
    }

    portal?.let { url -> PortalDialog(url) { portal = null } }
    deletingTicket?.let { t ->
        AlertDialog(onDismissRequest = { deletingTicket = null },
            title = { Text(T("¿Borrar este comprobante?", "Delete this entry pass?")) },
            confirmButton = { TextButton(onClick = { store.delete(t); deletingTicket = null }) { Text(T("Borrar", "Delete")) } },
            dismissButton = { TextButton(onClick = { deletingTicket = null }) { Text(T("Cancelar", "Cancel")) } })
    }
    editing?.let { t -> TicketEditor(store, t) { editing = null } }
    showing?.let { t ->
        TicketDetail(store, t, onClose = { showing = null }, onEdit = { showing = null; editing = it }, onDelete = { store.delete(it); showing = null })
    }
}

@Composable
private fun TicketDetail(store: AppStore, t: ETicket, onClose: () -> Unit, onEdit: (ETicket) -> Unit, onDelete: (ETicket) -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().padding(12.dp), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, T("Volver", "Back")) }
                    Text(if (t.arrival) T("Llegada", "Arrival") else T("Salida", "Departure"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onEdit(t) }) { Text(T("Editar", "Edit")) }
                }
                val bmp = remember(t.qrFile) { t.qrFile?.let { BitmapFactory.decodeFile(store.imageFile(it).path) } }
                if (bmp != null) {
                    Image(bmp.asImageBitmap(), "QR", Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp))
                } else {
                    Text(T("Sin imagen del QR. Edita el comprobante para añadirla.", "No QR image. Edit the entry pass to add it."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Card {
                    Info(T("Viajero", "Traveler"), t.travelerName)
                    Info(T("Pasaporte", "Passport"), t.passport)
                    Info(T("Vuelo", "Flight"), t.flight)
                    Info(T("Fecha", "Date"), DateFormat.getDateInstance(DateFormat.LONG).format(Date(t.date)))
                    Info(T("Código", "Code"), t.code)
                }
                Text(T("Muestra el QR del sitio oficial a los oficiales de migración y aduanas.", "Show the QR from the official website to immigration and customs officers."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { confirm = true }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(6.dp)); Text(T("Borrar", "Delete"))
                }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text(T("¿Borrar este comprobante?", "Delete this entry pass?")) },
        confirmButton = { TextButton(onClick = { confirm = false; onDelete(t) }) { Text(T("Borrar", "Delete")) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(T("Cancelar", "Cancel")) } })
}

@Composable
private fun Info(k: String, v: String) {
    if (v.isBlank()) return
    Row { Text(k, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)); Text(v, fontWeight = FontWeight.Bold) }
}

@Composable
private fun TicketEditor(store: AppStore, original: ETicket, onClose: () -> Unit) {
    var t by remember { mutableStateOf(original) }
    var pickDate by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) store.importImage(uri)?.let { t = t.copy(qrFile = it) }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().padding(12.dp), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text(T("Cancelar", "Cancel")) }
                    Text(T("Comprobante de entrada", "Entry pass"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Button(onClick = { store.upsert(t); onClose() }) { Text(T("Guardar", "Save")) }
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(t.arrival, { t = t.copy(arrival = true) }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(T("Llegada", "Arrival")) }
                    SegmentedButton(!t.arrival, { t = t.copy(arrival = false) }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(T("Salida", "Departure")) }
                }
                OutlinedTextField(t.travelerName, { t = t.copy(travelerName = it) }, Modifier.fillMaxWidth(), label = { Text(T("Nombre del viajero", "Traveler name")) }, singleLine = true)
                OutlinedTextField(t.passport, { t = t.copy(passport = it) }, Modifier.fillMaxWidth(), label = { Text(T("Pasaporte", "Passport")) }, singleLine = true)
                OutlinedTextField(t.flight, { t = t.copy(flight = it) }, Modifier.fillMaxWidth(), label = { Text(T("Vuelo (ej. B6 509)", "Flight (e.g. B6 509)")) }, singleLine = true)
                OutlinedButton(onClick = { pickDate = true }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, null); Spacer(Modifier.width(8.dp))
                    Text(T("Fecha del vuelo: ", "Flight date: ") + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(t.date)))
                }
                OutlinedTextField(t.code, { t = t.copy(code = it) }, Modifier.fillMaxWidth(), label = { Text(T("Código o número de solicitud", "Code or application number")) }, singleLine = true)
                val bmp = remember(t.qrFile) { t.qrFile?.let { BitmapFactory.decodeFile(store.imageFile(it).path) } }
                bmp?.let { Image(it.asImageBitmap(), "QR", Modifier.fillMaxWidth().heightIn(max = 260.dp)) }
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Image, null); Spacer(Modifier.width(8.dp))
                    Text(if (t.qrFile == null) T("Elegir captura del QR", "Choose QR screenshot") else T("Cambiar imagen", "Change image"))
                }
            }
        }
    }
    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = java.time.Instant.ofEpochMilli(t.date).atZone(java.time.ZoneId.systemDefault()).toLocalDate().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(onDismissRequest = { pickDate = false },
            confirmButton = { TextButton(onClick = {
                // El selector devuelve medianoche UTC: se guarda ese día a mediodía, hora local.
                state.selectedDateMillis?.let { ms ->
                    val d = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    t = t.copy(date = d.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
                }
                pickDate = false
            }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text(T("Cancelar", "Cancel")) } }) { DatePicker(state) }
    }
}

/** Sitio oficial del destino dentro de la app. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PortalDialog(url: String, onClose: () -> Unit) {
    var web by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    BackHandler { if (web?.canGoBack() == true) web?.goBack() else onClose() }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.systemBarsPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    TextButton(onClick = onClose) { Text(T("Cerrar", "Close")) }
                    Text(android.net.Uri.parse(url).host ?: T("Sitio oficial", "Official website"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { web?.goBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, T("Atrás", "Back")) }
                    IconButton(onClick = { web?.reload() }) { Icon(Icons.Filled.Refresh, T("Recargar", "Reload")) }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                AndroidView(factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.setSupportMultipleWindows(false)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) { loading = false }
                        }
                        webChromeClient = WebChromeClient()
                        loadUrl(url)
                        web = this
                    }
                }, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/** Nuevo E-Ticket con los datos del próximo vuelo del viaje. */
private fun newTicket(store: AppStore): ETicket {
    val a = store.trip.arrival; val d = store.trip.departure
    val useReturn = d.isSet && (!a.isSet || a.date < System.currentTimeMillis())
    val leg = if (useReturn) d else a
    if (!leg.isSet) return ETicket()
    return ETicket(arrival = !useReturn, flight = listOf(leg.airline, leg.flight).filter { it.isNotBlank() }.joinToString(" "), date = leg.date)
}

/** What the destination asks for before arrival, with the button to its official website. */
@Composable
private fun EntryCard(dest: Destination, open: (String) -> Unit) {
    Card {
        val e = dest.entry
        val note = dest.entryNote
        if (e != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Flight, null); Spacer(Modifier.width(8.dp))
                Text(e.name, style = MaterialTheme.typography.titleMedium)
            }
            Text(e.text)
            Button(onClick = { open(e.url) }, Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.Filled.EditNote, null); Spacer(Modifier.width(8.dp)); Text(TF("Abrir {0} oficial", "Open official {0}", e.name))
            }
            Text(TF("Se abre el sitio oficial ({0}) dentro de la app. Si te da un código QR, guarda una captura abajo para tenerla sin conexión.",
                "The official website ({0}) opens inside the app. If it gives you a QR code, save a screenshot below to have it offline.", android.net.Uri.parse(e.url).host ?: ""),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (note != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Flight, null); Spacer(Modifier.width(8.dp))
                Text(T("Requisitos de entrada", "Entry requirements"), style = MaterialTheme.typography.titleMedium)
            }
            Text(note.text)
            note.url?.let { u ->
                Button(onClick = { open(u) }, Modifier.fillMaxWidth().height(50.dp)) { Text(T("Ver requisitos oficiales", "See official requirements")) }
            }
        }
        Text(T("Los requisitos cambian y dependen de tu nacionalidad: confírmalos siempre en el sitio oficial antes de viajar.",
            "Requirements change and depend on your nationality: always confirm them on the official website before traveling."),
            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        GovNotice()
    }
}
