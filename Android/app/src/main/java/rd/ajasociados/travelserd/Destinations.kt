package rd.ajasociados.travelserd

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.TimeZone

/**
 * The country the traveler is visiting. Its rules set the entry form, currency, banks,
 * emergency numbers and official links (Shared/destinations.json, made by Herramientas/destinos.py).
 * Countries outside that list get weather, time and currency only.
 */
data class Destination(
    val code: String,
    val nameES: String,
    val nameEN: String,
    val currency: String,
    val timezone: String?,
    val bills: Note?,
    val cities: List<City>,
    val airports: List<Airport>,
    val emergency: List<Emergency>,
    val entry: Entry?,
    val entryNote: Note?,
    val sources: List<Source>,
    val ownPlaces: List<Place>,
    val featured: Boolean,
) {
    data class Entry(val name: String, val url: String, val es: String, val en: String, val keepsQR: Boolean) { val text get() = T(es, en) }
    data class Note(val es: String, val en: String, val url: String?) { val text get() = T(es, en) }
    data class Emergency(val es: String, val en: String, val number: String) { val label get() = T(es, en) }
    data class Source(val name: String, val url: String)

    val name: String get() = Country(code, nameES, nameEN, currency, cities[0]).name
    val flag: String get() = code.uppercase().map { String(Character.toChars(127397 + it.code)) }.joinToString("")
    val capital: City get() = cities[0]

    fun airportName(code: String) = airports.firstOrNull { it.code == code }?.name ?: code

    /** Banks, exchange and official places. Countries without their own list get map searches plus the central bank. */
    val places: List<Place>
        get() {
            val banks = ownPlaces.filter { it.kind != PlaceKind.OFFICIAL }
            val generic = listOf(
                Place("Bancos cerca de mí", "Banks near me", PlaceKind.BANK, "Busca en el mapa los bancos más cercanos.", "Find the nearest banks on the map.", null, T("banco", "bank")),
                Place("Casas de cambio cerca de mí", "Exchange houses near me", PlaceKind.EXCHANGE,
                    "Busca en el mapa las casas de cambio más cercanas. Usa solo agentes de cambio autorizados.",
                    "Find the nearest exchange houses on the map. Only use authorized exchange agents.", null, T("casa de cambio", "currency exchange")),
                Place("Cajeros automáticos cerca de mí", "ATMs near me", PlaceKind.EXCHANGE,
                    "Tu banco puede cobrar comisión por retiro internacional.", "Your bank may charge an international withdrawal fee.", null, T("cajero automático ATM", "ATM")),
            )
            return (if (banks.isEmpty()) listOf(generic[0]) else banks) + generic.drop(1) + ownPlaces.filter { it.kind == PlaceKind.OFFICIAL }
        }

    /** Hours between this country's time and another time zone (positive: the other one is ahead). */
    fun hoursDifference(other: TimeZone, at: Long = System.currentTimeMillis()): Double {
        val here = timezone?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()
        return (other.getOffset(at) - here.getOffset(at)) / 3_600_000.0
    }
}

object Destinations {
    var featured: List<Destination> = emptyList()
        private set

    fun load(ctx: Context) {
        if (featured.isNotEmpty()) return
        featured = runCatching {
            val arr = JSONArray(ctx.assets.open("destinations.json").bufferedReader().use { it.readText() })
            (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    private fun <T> JSONObject.list(key: String, f: (JSONObject) -> T): List<T> =
        optJSONArray(key)?.let { a -> (0 until a.length()).map { f(a.getJSONObject(it)) } } ?: emptyList()

    private fun JSONObject.str(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null

    private fun parse(o: JSONObject): Destination {
        val code = o.getString("code"); val es = o.getString("es")
        val place = { p: JSONObject ->
            val kind = when (p.getString("kind")) { "exchange" -> PlaceKind.EXCHANGE; "official" -> PlaceKind.OFFICIAL; else -> PlaceKind.BANK }
            Place(p.getString("name"), p.getString("name"), kind, p.getString("es"), p.getString("en"), p.str("web"), p.getString("search"))
        }
        val note = { n: JSONObject -> Destination.Note(n.getString("es"), n.getString("en"), n.str("url")) }
        return Destination(
            code = code, nameES = es, nameEN = o.getString("en"), currency = o.getString("currency"), timezone = o.str("tz"),
            bills = o.optJSONObject("bills")?.let(note),
            cities = o.list("cities") { City(it.getString("name"), it.getString("region"), es, it.getDouble("lat"), it.getDouble("lon"), code) },
            airports = o.list("airports") { Airport(it.getString("code"), it.getString("name"), it.getString("city")) },
            emergency = o.list("emergency") { Destination.Emergency(it.getString("es"), it.getString("en"), it.getString("number")) },
            entry = o.optJSONObject("entry")?.let { Destination.Entry(it.getString("name"), it.getString("url"), it.getString("es"), it.getString("en"), it.optBoolean("eticket", false)) },
            entryNote = o.optJSONObject("entryNote")?.let(note),
            sources = o.list("sources") { Destination.Source(it.getString("name"), it.getString("url")) },
            ownPlaces = o.list("banks", place) + o.list("official", place),
            featured = true,
        )
    }

    /** Any other country: weather, time and currency, and a pointer to its government's website. */
    fun basic(c: Country) = Destination(
        c.code, c.nameES, c.nameEN, c.currency, null, null,
        listOf(City(c.city.name, "", c.nameES, c.city.lat, c.city.lon, c.code)), emptyList(), emptyList(), null,
        Destination.Note(
            "Para este país todavía no tenemos la información oficial de entrada. Antes de viajar, revisa los requisitos en el sitio oficial de su gobierno o de su embajada.",
            "We don't have the official entry information for this country yet. Before traveling, check the requirements on its government's or embassy's official website.", null),
        emptyList(), emptyList(), false,
    )

    /** The destination saved in the app's settings (for code without the app state, like reminders). */
    fun current(ctx: Context): Destination {
        load(ctx)
        return get(ctx.getSharedPreferences("travelserd", Context.MODE_PRIVATE).getString("dest", null) ?: "DO")
    }

    fun get(code: String): Destination =
        featured.firstOrNull { it.code == code } ?: Catalog.countries.firstOrNull { it.code == code }?.let(::basic) ?: featured[0]

    /** Countries without official information, alphabetically. */
    val others: List<Destination>
        get() {
            val codes = featured.map { it.code }.toSet()
            return Catalog.countries.filter { it.code !in codes }.map(::basic).sortedBy { it.name }
        }

    /** True when the app has this country (with official information or the basic one). */
    fun known(code: String) = featured.any { it.code == code } || Catalog.countries.any { it.code == code }

    /** True when a city is inside the destination country. */
    fun contains(d: Destination, c: City): Boolean =
        c.code?.let { it == d.code } ?: d.cities.any { Catalog.distanceKm(it.lat, it.lon, c.lat, c.lon) < 150 }
}
