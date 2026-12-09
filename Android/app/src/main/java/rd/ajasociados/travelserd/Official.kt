package rd.ajasociados.travelserd

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/** Non-official disclaimer (Google Play: Misleading Claims policy). Sources come from the destination. */
object Official {
    fun disclaimer(d: Destination) = TF(
        "Travels2World es una app independiente y no oficial. No representa ni está afiliada a ningún gobierno, incluido el de {0}, ni a sus oficinas de migración o aduanas. La información del gobierno que muestra viene de estas fuentes oficiales:",
        "Travels2World is an independent, unofficial app. It does not represent and is not affiliated with any government, including that of {0}, or its immigration or customs offices. The government information it shows comes from these official sources:", d.name)

    const val PRIVACY_URL = "https://www.ayjasociados.com/travels2world/privacidad.html"

    val short get() = T(
        "Travels2World no es una app del gobierno. Los trámites se hacen en los sitios oficiales de cada país.",
        "Travels2World is not a government app. Official procedures are done on each country's official websites.")
}

/** Disclaimer plus the destination's official links (Settings). */
@Composable
fun OfficialSourcesCard(dest: Destination) {
    val uri = LocalUriHandler.current
    Card {
        Text(Official.disclaimer(dest), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            dest.sources.forEach { s ->
                Column(Modifier.fillMaxWidth().clickable { uri.openUri(s.url) }.padding(vertical = 6.dp)) {
                    Text(s.name, style = MaterialTheme.typography.bodyMedium)
                    Text(s.url.removePrefix("https://"), style = MaterialTheme.typography.bodySmall, textDecoration = TextDecoration.Underline)
                }
            }
        }
        Text(T("Política de privacidad", "Privacy policy"), style = MaterialTheme.typography.bodyMedium, textDecoration = TextDecoration.Underline,
            modifier = Modifier.fillMaxWidth().clickable { uri.openUri(Official.PRIVACY_URL) }.padding(vertical = 6.dp))
        if (dest.sources.isEmpty()) {
            Text(T("Para este destino todavía no tenemos fuentes oficiales. Consulta el sitio oficial de su gobierno o de su embajada.",
                "We don't have official sources for this destination yet. Check its government's or embassy's official website."), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Short notice that the app isn't from any government. */
@Composable
fun GovNotice() {
    Text(Official.short, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
}
