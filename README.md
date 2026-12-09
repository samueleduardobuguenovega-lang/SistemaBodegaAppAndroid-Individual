# Bodega Mercadito P&P

**Sistema de gestión de bodega para Android**, nativo en Java. Lleva el inventario en el propio
teléfono —productos, entradas, salidas, usuarios con roles e informes— y desde la Unidad III
publica el catálogo en **Firebase Realtime Database** y envía mensajes por **MQTT**.

![Android](https://img.shields.io/badge/Android-11%2B-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-11-007396?logo=openjdk&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.11.1-02303A?logo=gradle&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Realtime%20Database-FFCA28?logo=firebase&logoColor=black)
![MQTT](https://img.shields.io/badge/MQTT-Paho%201.2.5-660066)
![Pruebas](https://img.shields.io/badge/pruebas-276%20en%20verde-brightgreen)

<p align="center">
  <img src="docs/img/11-nube-vacia.png" width="215" alt="Formulario de envío a Firebase"/>
  <img src="docs/img/12-nube-datos-reales.png" width="215" alt="Productos leídos desde Firebase"/>
  <img src="docs/img/13-nube-mqtt.png" width="215" alt="Mensajes enviados y recibidos por MQTT"/>
</p>

Proyecto académico de **Programación Android (IEI-093)**. El caso que lo origina es el Mercadito
P&P, un almacén real: varios empleados con responsabilidades distintas, mercadería que entra y sale
a diario y la necesidad de saber qué hay, cuánto vale y quién movió cada cosa.

## ⬇️ Descargar la aplicación

**APK instalable:** [`dist/SistemaBodegaAppAndroid-U3-v1.9.apk`](dist/SistemaBodegaAppAndroid-U3-v1.9.apk)
· [última versión publicada](https://github.com/samueleduardobuguenovega-lang/SistemaBodegaAppAndroid-Individual/releases/latest)

Se descarga, se abre en el teléfono y se acepta la instalación de origen desconocido cuando Android
la pida. No hace falta compilar nada. Se instala sobre una versión anterior sin borrar el inventario.

## Qué hace

- **Inventario local**: productos con SKU, código de barras, categoría, proveedor, precio, stock y foto; búsqueda y semáforo de stock bajo.
- **Movimientos**: entradas y salidas con cantidad, documento y motivo; la salida se rechaza si supera el stock disponible.
- **Escáner**: lectura de código de barras con la cámara y registro del movimiento sin salir de la cámara.
- **Usuarios y roles**: permisos por módulo (usuarios, productos, categorías, proveedores, movimientos, informes).
- **Informes**: stock con filtros, historial general, exportación a PDF y centro de control con gráficos por periodo.
- **Nube (Unidad III)**: envío del catálogo a Firebase, listado de lo almacenado y mensajería por MQTT.

## La integración de la Unidad III

| Integración | Qué hace | Dónde está |
| --- | --- | --- |
| **Firebase Realtime Database** | El formulario envía un producto con `push()` (una clave nueva por producto, sin pisar los anteriores) y la app lista lo almacenado leyendo el nodo `/catalogo` | `nube/CatalogoFirebase.java` |
| **MQTT** | Conexión a `test.mosquitto.org:1883`, suscripción a `bodega/mercadito/pedidos`, envío de mensajes y registro de los que devuelve el bróker | `nube/MqttPaho.java` |
| **Configuración** | Servidor, tópico y nodo en tres constantes | `nube/ConfiguracionNube.java` |

La pantalla (`ui/NubeActivity`) no habla con Firebase ni con MQTT: le pide a una interfaz
(`CatalogoNube`, `MensajeriaMqtt`) y la implementación resuelve el cómo. Por eso la lógica se prueba
sin red.

<p align="center">
  <img src="docs/img/14-mqtt-vivo-poco-f5.jpg" width="270" alt="Mensaje enviado y recibido por el bróker"/>
</p>

## Capturas

| Formulario | Catálogo en la base | Mensajería MQTT |
| --- | --- | --- |
| ![Formulario](docs/img/11-nube-vacia.png) | ![Datos](docs/img/12-nube-datos-reales.png) | ![MQTT](docs/img/13-nube-mqtt.png) |

## Cómo funciona por dentro

```
┌──────────────────────────────┐
│  Actividades (Activities)    │  Login · Productos · Escáner · Informes · Más · Nube
└───────────────┬──────────────┘
                │
┌───────────────▼──────────────┐        ┌──────────────────────────────┐
│  Nube                        │───────▶│  Firebase Realtime Database  │
│  PanelNube (lógica)          │        │  /catalogo                   │
│  CatalogoFirebase            │        └──────────────────────────────┘
│  MqttPaho (Paho, hilo aparte)│───────▶┌──────────────────────────────┐
└──────────────────────────────┘        │  Bróker MQTT (Mosquitto)     │
                                        │  bodega/mercadito/pedidos    │
┌──────────────────────────────┐        └──────────────────────────────┘
│  SQLite local (v9)           │
│  productos · movimientos     │
│  usuarios · roles            │
└──────────────────────────────┘
```

## Compilar e instalar

| Componente | Versión |
| --- | --- |
| JDK | 17 para el daemon de Gradle |
| Gradle | 8.11.1 (va en el wrapper) |
| Android Gradle Plugin | 8.9.3 |
| compileSdk / targetSdk | 36 |
| minSdk | 30 (Android 11) |
| Java del código | 11 |

```bash
./gradlew :app:assembleDebug        # APK de depuración
./gradlew :app:testDebugUnitTest    # 276 pruebas en la JVM, sin dispositivo
./gradlew :app:assembleRelease      # APK de entrega firmado
```

El APK de depuración queda en `app/build/outputs/apk/debug/` y se instala con
`adb install -r <archivo>.apk`. La clave de firma no está en el repositorio: `app/build.gradle.kts`
la lee de `local.properties`, y sin ella el *release* compila igual, solo que sin firmar.

`local.properties` con la ruta del SDK no se versiona:

```bash
printf 'sdk.dir=/ruta/al/Android/Sdk\n' > local.properties
```

**Para entrar:** usuario `admin` / `admin`, creado en la primera apertura. Si la base está vacía,
`util/DemoSeeder` carga además datos de ejemplo: `supervisor`/`3333`, `bodega`/`2222`,
`cajero`/`1111` y `temporal`/`4444` (inactivo).

## Pruebas

**276 pruebas en 46 clases**, todas en verde, sin dispositivo:

```bash
./gradlew :app:testDebugUnitTest
```

Una parte verifica estructura y contratos leyendo el propio fuente; otra comprueba lógica pura
(hash de contraseñas, formato de moneda, reglas de permisos); y 16 clases corren con **Robolectric**
contra SQLite real: informe con filtros, historial, rechazo de una salida mayor al stock, la
migración v8 → v9 y la pantalla de la nube (`NubePantallaTest`, `PanelNubeTest`).

## Estructura del proyecto

Todo el código vive en un paquete, `com.android.sistemabodegaappandroid`:

| Carpeta | Contenido |
| --- | --- |
| raíz y `ui/` | Pantallas (`Activity`) y adaptadores; cada una con su layout en `res/layout` |
| `nube/` | Integración de la Unidad III: configuración, catálogo en Firebase, MQTT, lógica de la pantalla |
| `db/` | `DatabaseHelper` (esquema y migraciones), `ProductoDao`, `ProveedorDao` — SQLite directo, sin ORM |
| `model/` | POJOs leídos desde `Cursor` |
| `session/` | `SessionManager` con preferencias cifradas |
| `util/` | Permisos, reglas de administración, formato de moneda y fechas, datos de demostración |

## Documentación

- [`docs/U3-integrador.md`](docs/U3-integrador.md) — qué se integró, configuración de Firebase y MQTT, hitos y evidencia por criterio de la pauta.
- [`docs/evidencia-2026-12-08.md`](docs/evidencia-2026-12-08.md) — registro de las pruebas de integración: 276 pruebas, Firebase y MQTT con dos puntas.
- [`docs/modificaciones.md`](docs/modificaciones.md) — cinco cambios guiados, con archivo y línea, para hacer en vivo.

## Límites conocidos

- Un inventario por teléfono: el catálogo no se sincroniza entre dispositivos.
- El mapa y el módulo nube necesitan conexión; el resto de la app funciona sin internet.
- La base no está cifrada: la contraseña va hasheada con PBKDF2, pero los datos de inventario quedan legibles en el almacenamiento de la app.
- El bróker MQTT y las reglas de Firebase son de prueba: en producción irían con TLS, credenciales y autenticación.
