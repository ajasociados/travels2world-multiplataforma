package rd.ajasociados.travelserd

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import kotlin.math.*

// ---------- Idioma ----------

object Lang {
    /** Idiomas de la app. */
    val supported = listOf("es", "en", "fr", "de", "it", "pt", "ru")
    val names = mapOf("es" to "Español", "en" to "English", "fr" to "Français", "de" to "Deutsch", "it" to "Italiano", "pt" to "Português", "ru" to "Русский")

    /** "auto" o un código de idioma. Es estado de Compose: al cambiarlo se redibuja todo. */
    var mode by mutableStateOf("auto")
    val code: String
        get() = if (mode in supported) mode else Locale.getDefault().language.let { if (it in supported) it else "en" }
    val isSpanish get() = code == "es"
    val locale: Locale get() = if (code == "es") Locale("es", "DO") else Locale(code)

    /** Traducciones de Shared/translations.json (clave: texto en inglés). */
    var table: Map<String, Map<String, String>> = emptyMap()

    fun load(ctx: android.content.Context) {
        if (table.isNotEmpty()) return
        table = runCatching {
            val j = org.json.JSONObject(ctx.assets.open("translations.json").bufferedReader().use { it.readText() })
            j.keys().asSequence().associateWith { k -> j.getJSONObject(k).let { o -> o.keys().asSequence().associateWith { o.getString(it) } } }
        }.getOrDefault(emptyMap())
    }
}

/** Texto traducido: se escribe en español e inglés; los demás idiomas salen de la tabla. */
fun T(es: String, en: String): String = when (Lang.code) {
    "es" -> es
    "en" -> en
    else -> Lang.table[en]?.get(Lang.code) ?: en
}

/** Igual que T, con valores en los huecos {0}, {1}… */
fun TF(es: String, en: String, vararg args: Any): String {
    var s = T(es, en)
    args.forEachIndexed { i, a -> s = s.replace("{$i}", a.toString()) }
    return s
}

// ---------- Modelos ----------

data class City(val name: String, val region: String, val country: String, val lat: Double, val lon: Double, val code: String? = null) {
    val id get() = "$name|$lat|$lon"
    val subtitle get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class Country(val code: String, val nameES: String, val nameEN: String, val currency: String, val city: City) {
    val name: String get() = when (Lang.code) {
        "es" -> nameES
        "en" -> nameEN
        else -> Locale("", code).getDisplayCountry(Locale(Lang.code)).ifBlank { nameEN }
    }
    val flag: String
        get() = code.uppercase().map { String(Character.toChars(127397 + it.code)) }.joinToString("")
}

private fun c(code: String, es: String, en: String, cur: String, city: String, lat: Double, lon: Double) =
    Country(code, es, en, cur, City(city, "", es, lat, lon))


object Catalog {
    val countries = listOf(
        c("US", "Estados Unidos", "United States", "USD", "New York", 40.7128, -74.0060),
        c("CA", "Canadá", "Canada", "CAD", "Toronto", 43.6532, -79.3832),
        c("PR", "Puerto Rico", "Puerto Rico", "USD", "San Juan", 18.4655, -66.1057),
        c("DO", "República Dominicana", "Dominican Republic", "DOP", "Santo Domingo", 18.4861, -69.9312),
        c("MX", "México", "Mexico", "MXN", "Ciudad de México", 19.4326, -99.1332),
        c("CO", "Colombia", "Colombia", "COP", "Bogotá", 4.7110, -74.0721),
        c("VE", "Venezuela", "Venezuela", "VES", "Caracas", 10.4806, -66.9036),
        c("AR", "Argentina", "Argentina", "ARS", "Buenos Aires", -34.6037, -58.3816),
        c("BR", "Brasil", "Brazil", "BRL", "São Paulo", -23.5505, -46.6333),
        c("CL", "Chile", "Chile", "CLP", "Santiago de Chile", -33.4489, -70.6693),
        c("PE", "Perú", "Peru", "PEN", "Lima", -12.0464, -77.0428),
        c("EC", "Ecuador", "Ecuador", "USD", "Quito", -0.1807, -78.4678),
        c("PA", "Panamá", "Panama", "USD", "Ciudad de Panamá", 8.9824, -79.5199),
        c("CR", "Costa Rica", "Costa Rica", "CRC", "San José", 9.9281, -84.0907),
        c("GT", "Guatemala", "Guatemala", "GTQ", "Ciudad de Guatemala", 14.6349, -90.5069),
        c("HT", "Haití", "Haiti", "HTG", "Puerto Príncipe", 18.5944, -72.3074),
        c("JM", "Jamaica", "Jamaica", "JMD", "Kingston", 17.9714, -76.7920),
        c("CU", "Cuba", "Cuba", "CUP", "La Habana", 23.1136, -82.3666),
        c("ES", "España", "Spain", "EUR", "Madrid", 40.4168, -3.7038),
        c("FR", "Francia", "France", "EUR", "París", 48.8566, 2.3522),
        c("DE", "Alemania", "Germany", "EUR", "Berlín", 52.5200, 13.4050),
        c("IT", "Italia", "Italy", "EUR", "Roma", 41.9028, 12.4964),
        c("GB", "Reino Unido", "United Kingdom", "GBP", "Londres", 51.5074, -0.1278),
        c("IE", "Irlanda", "Ireland", "EUR", "Dublín", 53.3498, -6.2603),
        c("NL", "Países Bajos", "Netherlands", "EUR", "Ámsterdam", 52.3676, 4.9041),
        c("BE", "Bélgica", "Belgium", "EUR", "Bruselas", 50.8503, 4.3517),
        c("PT", "Portugal", "Portugal", "EUR", "Lisboa", 38.7223, -9.1393),
        c("CH", "Suiza", "Switzerland", "CHF", "Zúrich", 47.3769, 8.5417),
        c("AT", "Austria", "Austria", "EUR", "Viena", 48.2082, 16.3738),
        c("SE", "Suecia", "Sweden", "SEK", "Estocolmo", 59.3293, 18.0686),
        c("NO", "Noruega", "Norway", "NOK", "Oslo", 59.9139, 10.7522),
        c("DK", "Dinamarca", "Denmark", "DKK", "Copenhague", 55.6761, 12.5683),
        c("PL", "Polonia", "Poland", "PLN", "Varsovia", 52.2297, 21.0122),
        c("CZ", "Chequia", "Czechia", "CZK", "Praga", 50.0755, 14.4378),
        c("RU", "Rusia", "Russia", "RUB", "Moscú", 55.7558, 37.6173),
        c("UA", "Ucrania", "Ukraine", "UAH", "Kiev", 50.4501, 30.5234),
        c("IL", "Israel", "Israel", "ILS", "Tel Aviv", 32.0853, 34.7818),
        c("CN", "China", "China", "CNY", "Pekín", 39.9042, 116.4074),
        c("JP", "Japón", "Japan", "JPY", "Tokio", 35.6762, 139.6503),
        c("KR", "Corea del Sur", "South Korea", "KRW", "Seúl", 37.5665, 126.9780),
        c("IN", "India", "India", "INR", "Nueva Delhi", 28.6139, 77.2090),
        c("AU", "Australia", "Australia", "AUD", "Sídney", -33.8688, 151.2093),
    )

    fun country(code: String) = countries.firstOrNull { it.code == code } ?: countries[0]
    val sortedCountries get() = countries.sortedBy { it.name }
    val currencies: List<String> get() = (listOf("USD", "EUR", "CAD", "GBP") + countries.map { it.currency }).distinct()

    fun currencyFlag(code: String) = when (code) {
        "EUR" -> "🇪🇺"; "USD" -> "🇺🇸"
        else -> countries.firstOrNull { it.currency == code }?.flag ?: ""
    }

    fun distanceKm(a1: Double, o1: Double, a2: Double, o2: Double): Double {
        val dLat = Math.toRadians(a2 - a1); val dLon = Math.toRadians(o2 - o1)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(a1)) * cos(Math.toRadians(a2)) * sin(dLon / 2).pow(2)
        return 2 * 6371 * asin(min(1.0, sqrt(h)))
    }
}

// ---------- Aeropuertos ----------

data class Airport(val code: String, val name: String, val city: String)

// ---------- Lugares para cambiar dinero ----------

enum class PlaceKind { BANK, EXCHANGE, OFFICIAL;
    val title get() = when (this) {
        BANK -> T("Bancos", "Banks")
        EXCHANGE -> T("Casas de cambio y remesadoras", "Exchange & remittance houses")
        OFFICIAL -> T("Información oficial", "Official information")
    }
}

data class Place(val nameES: String, val nameEN: String, val kind: PlaceKind, val es: String, val en: String, val web: String?, val search: String) {
    val name get() = T(nameES, nameEN)
    val detail get() = T(es, en)
}

object Places {
    fun tips(currency: String) = listOf(
        T("Lleva tu pasaporte: los bancos y casas de cambio lo piden para cambiar divisas.", "Bring your passport: banks and exchange houses ask for it to exchange currency."),
        T("No cambies dinero en la calle con personas que lo ofrecen: hay billetes falsos y estafas.", "Don't exchange money with people offering it on the street: fake bills and scams are common."),
        T("Compara la tasa de compra antes de cambiar; en aeropuertos y hoteles suele ser peor.", "Compare the buying rate before exchanging; airports and hotels usually offer worse rates."),
        TF("Al pagar con tarjeta, elige cobrar en la moneda local ({0}) para evitar la conversión del comercio.", "When paying by card, choose to be charged in the local currency ({0}) to avoid the merchant's conversion.", currency),
    )
}

// ---------- Clima (códigos WMO) ----------

object WeatherCode {
    fun emoji(code: Int, day: Boolean = true) = when (code) {
        0 -> if (day) "☀️" else "🌙"
        1 -> if (day) "🌤️" else "🌙"
        2 -> "⛅"; 3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57, 80, 81, 82 -> "🌦️"
        61, 63, 65, 66, 67 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    fun text(code: Int) = when (code) {
        0 -> T("Despejado", "Clear sky")
        1 -> T("Mayormente despejado", "Mostly clear")
        2 -> T("Parcialmente nublado", "Partly cloudy")
        3 -> T("Nublado", "Overcast")
        45, 48 -> T("Niebla", "Fog")
        51, 53, 55 -> T("Llovizna", "Drizzle")
        56, 57 -> T("Llovizna helada", "Freezing drizzle")
        61 -> T("Lluvia ligera", "Light rain")
        63 -> T("Lluvia", "Rain")
        65 -> T("Lluvia fuerte", "Heavy rain")
        66, 67 -> T("Lluvia helada", "Freezing rain")
        71, 73, 75, 77 -> T("Nieve", "Snow")
        80, 81 -> T("Chubascos", "Showers")
        82 -> T("Chubascos fuertes", "Heavy showers")
        85, 86 -> T("Chubascos de nieve", "Snow showers")
        95 -> T("Tormenta eléctrica", "Thunderstorm")
        96, 99 -> T("Tormenta con granizo", "Thunderstorm with hail")
        else -> "—"
    }
}
