# Travels2World

App de viaje para **cualquier país**, copia universal de TravelsERD (que sigue igual, solo para RD). Funciona en **iPhone, iPad, Mac y Android**.

Al empezar se elige el **país de destino**. Sus reglas mandan: formulario de entrada, moneda, bancos, números de emergencia y enlaces oficiales de ese gobierno. 15 destinos tienen información oficial verificada (RD, EE. UU., Puerto Rico, México, Canadá, España, Francia, Italia, Alemania, Portugal, Reino Unido, Colombia, Brasil, Argentina y Cuba); los demás países tienen clima, hora y divisas.

## Qué hace

| Pestaña | Contenido |
|---|---|
| **Clima** | Clima y hora en vivo de la ciudad donde estás (GPS), de otra ciudad del destino que elijas y de tu ciudad de origen, con pronóstico de 6 días y diferencia horaria con el destino. |
| **Divisas** | *Tasa de cambio*: valor de tu moneda en la moneda del destino, convertidor y tabla rápida. Funciona sin conexión con la última tasa guardada. *Dónde cambiar*: bancos, casas de cambio y cajeros, con su sitio web y búsqueda "cerca de mí" en el mapa, más consejos. |
| **Mi viaje** | Vuelo de llegada y de regreso (fecha, hora, aerolínea, vuelo, aeropuerto del destino, hotel) con cuenta regresiva. Requisitos de entrada del destino (E-Ticket, ESTA, eTA, ETA, EES/ETIAS, FMM, Check-MIG, e-Visa, D'Viajeros…) con botón al sitio oficial dentro de la app, y comprobantes (QR) guardados para verlos sin conexión. |
| **Mis datos** | Abre sin identificación. Datos personales (pasaporte, salud, seguro) y contactos de emergencia, elegidos de la lista de contactos del teléfono (uno o varios) o escritos a mano, con botón para llamar. **Completar desde el teléfono**: en iPhone, fecha de nacimiento y tipo de sangre desde la app Salud, y nombre, cumpleaños, teléfono y correo desde tu tarjeta de contacto; en Mac, desde "Mi tarjeta"; en Android, desde tu perfil ("Yo") de Contactos. Las alergias y medicamentos de la ficha médica no se pueden leer desde otras apps. El botón ⚙️ abre los **Ajustes**. |
| **Documentos** | Privado: pide Face ID / Touch ID / huella o PIN. Copias de documentos (fotos o PDF): pasaporte, visa, seguro, vacunas, licencia, boletos. Todo se guarda solo en el dispositivo. |

**Ajustes** (botón ⚙️ en Clima y en Mis datos): país y ciudad de origen, moneda, °C/°F, idioma, notificaciones y teléfonos de emergencia.


**Cambiar de destino**: toca el nombre del país en Info (Clima y hora) o en Ajustes › Destino.

**Catálogo de destinos**: `Herramientas/destinos.py` → `Shared/destinations.json` (lo leen las dos apps). Ahí están ciudades, aeropuertos, emergencias, formulario de entrada y fuentes oficiales de cada país. Los requisitos cambian: revisa las fuentes antes de cada versión (última revisión: 2026-11-10).

### Notificaciones
- **48 h antes** del vuelo de llegada: revisar el formulario de entrada del destino (en RD también antes del regreso, por el E-Ticket de salida).
- **24 h antes** de cada vuelo: hacer el check-in con la aerolínea.
- **4 h antes** del vuelo de regreso: salir hacia el aeropuerto.
- Cuando cambias un vuelo del viaje: aviso del cambio y los recordatorios se ajustan solos.
- **Lluvia en camino**: si ahora está seco (soleado o nublado) y se espera lluvia en las próximas 12 horas donde estás o en tu otra ciudad del destino. Un solo aviso por ciudad y franja de lluvia.

En iPhone y Android la lluvia se revisa también en segundo plano (más o menos cada hora; el sistema decide el momento exacto). En Mac se revisa cada 30 minutos mientras la app está abierta.

### Apariencia
Tema claro u oscuro automático, según el ajuste del sistema (iPhone, Mac y Android).

### Idiomas
Español, inglés, francés, alemán, italiano, portugués y ruso. Por defecto usa el idioma del teléfono; se puede cambiar en Ajustes o en la pantalla de bienvenida.

## Datos que usa (gratis, sin clave)
- Clima y búsqueda de ciudades: [Open-Meteo](https://open-meteo.com)
- Tasas de cambio: [ExchangeRate-API](https://www.exchangerate-api.com) (`open.er-api.com`)
- Requisitos de entrada: sitios oficiales de cada gobierno (ver `Herramientas/destinos.py`)

## Compilar

```bash
./apple.sh mac        # app de Mac en dist/Travels2World.app
./apple.sh sim        # simulador de iPhone
./apple.sh device     # iPhone conectado (requiere Apple ID en Xcode)
./android.sh          # dist/Travels2World.apk (y la instala si hay un teléfono conectado)
./android.sh emulador # emulador de Android
```

## Carpetas
- `Apple/` — proyecto Xcode con un solo código SwiftUI para iOS y macOS (`Apple/App/`).
- `Android/` — app Kotlin + Jetpack Compose.
- `Shared/translations.json` — traducciones compartidas por las dos apps (se genera).
- `Herramientas/traducciones.py` — fuente de las traducciones. Al añadir un texto nuevo en el código (con `T("español", "English")`), agrega su traducción aquí; `python3 Herramientas/extraer-textos.py` dice si falta alguno.
- `Icon/` — icono (se regenera con `swift Icon/make-icon.swift Icon/icon-1024.png`; un globo con un avión).

## Pendiente / ideas
- Avisos de cambios hechos **por la aerolínea** (retrasos, cambio de puerta): necesita un servicio de estado de vuelos de pago (p. ej. AeroDataBox o FlightAware). Hoy la app avisa de los cambios que haces tú en tu viaje.
- El E-Ticket se llena en el portal oficial: Migración no ofrece una forma pública de crearlo desde otra app.
- Publicar en App Store / Google Play requiere cuentas de desarrollador y textos de privacidad.
