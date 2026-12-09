package rd.ajasociados.travelserd

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.TimeZone

class Travels2WorldUnitTest {

    @Before
    fun setUp() {
        Lang.mode = "es"
    }

    @Test
    fun supportedLanguagesHasSevenLocales() {
        assertEquals(listOf("es", "en", "fr", "de", "it", "pt", "ru"), Lang.supported)
        assertEquals(7, Lang.names.size)
    }

    @Test
    fun translationAndFormattingWork() {
        Lang.mode = "es"
        assertEquals("Hola Mundo", TF("Hola {0}", "Hello {0}", "Mundo"))
        Lang.mode = "en"
        assertEquals("Hello World", TF("Hola {0}", "Hello {0}", "World"))
    }

    @Test
    fun catalogCountriesAndFlagsAreValid() {
        val us = Catalog.countries.firstOrNull { it.code == "US" }
        val dom = Catalog.countries.firstOrNull { it.code == "DO" }
        assertNotNull(us)
        assertNotNull(dom)
        assertEquals("🇺🇸", us!!.flag)
        assertEquals("🇩🇴", dom!!.flag)
        assertEquals("DOP", dom.currency)
    }

    @Test
    fun destinationHoursDifferenceAndAirportLookup() {
        val santoDomingo = City("Santo Domingo", "DN", "República Dominicana", 18.4861, -69.9312, "DO")
        val dest = Destination(
            code = "DO",
            nameES = "República Dominicana",
            nameEN = "Dominican Republic",
            currency = "DOP",
            timezone = "America/Santo_Domingo",
            bills = null,
            cities = listOf(santoDomingo),
            airports = listOf(Airport("SDQ", "Aeropuerto Internacional Las Américas", "Santo Domingo")),
            emergency = emptyList(),
            entry = null,
            entryNote = null,
            sources = emptyList(),
            ownPlaces = emptyList(),
            featured = true,
        )
        assertEquals("Aeropuerto Internacional Las Américas", dest.airportName("SDQ"))
        assertEquals("PUJ", dest.airportName("PUJ"))
        val diffUtc = dest.hoursDifference(TimeZone.getTimeZone("UTC"), at = 1_700_000_000_000L)
        assertEquals(4.0, diffUtc, 0.01)
    }

    @Test
    fun dockPreferencesHaveExpectedKeysAndDefaults() {
        assertEquals("barra.flotante", Appearance.KEY_DOCK_FLOATING)
        assertEquals("barra.titulos", Appearance.KEY_DOCK_TITLES)
        assertTrue(Appearance.dockFloating)
        assertTrue(Appearance.dockTitles)
    }

    @Test
    fun contactNormalizationRemovesFormattingAndAccents() {
        assertEquals("8095551234", ContactBook.digits("+1 (809) 555-1234"))
        assertEquals("mama", ContactBook.fold("Mamá"))
        assertEquals("conyuge", ContactBook.fold("Cónyuge"))
    }

    @Test
    fun sharedDestinationsAndTranslationsJsonAreValid() {
        val sharedDir = File("../../Shared")
        val destFile = File(sharedDir, "destinations.json")
        val transFile = File(sharedDir, "translations.json")
        assertTrue("destinations.json debe existir", destFile.exists())
        assertTrue("translations.json debe existir", transFile.exists())

        val arr = JSONArray(destFile.readText())
        assertTrue("Debe contener al menos 15 destinos verificados", arr.length() >= 15)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            assertTrue(o.getString("code").length == 2)
            assertTrue(o.getString("currency").length == 3)
            assertTrue(o.getJSONArray("cities").length() >= 1)
        }

        val trans = JSONObject(transFile.readText())
        assertTrue("translations.json no debe estar vacío", trans.length() > 50)
    }

    @Test
    fun manifestAndGradleContainZeroHealthConnectReferences() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val gradle = File("build.gradle.kts").readText()
        assertFalse("No debe declarar permisos Health Connect", manifest.contains("android.permission.health."))
        assertFalse("No debe declarar HealthPrivacyActivity", manifest.contains("HealthPrivacyActivity"))
        assertFalse("No debe consultar com.google.android.apps.healthdata", manifest.contains("com.google.android.apps.healthdata"))
        assertFalse("build.gradle.kts no debe incluir health.connect", gradle.contains("health.connect"))
        assertFalse("HealthPrivacyActivity.kt no debe existir", File("src/main/java/rd/ajasociados/travelserd/HealthPrivacyActivity.kt").exists())
    }
}
