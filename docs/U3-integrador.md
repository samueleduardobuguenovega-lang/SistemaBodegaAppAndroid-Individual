# Unidad III — Integración de Firebase y MQTT

Documento de la evaluación final de la unidad: qué se integró a la app del
semestre, dónde quedó cada requerimiento y cómo se comprobó que funciona.

App: **Bodega Mercadito P&P** (`com.android.sistemabodegaappandroid`).
Pantalla nueva: **Más → Nube: Firebase y MQTT**.

---

## 1. Qué pide la evaluación y dónde está resuelto

| Requerimiento | Dónde vive |
|---|---|
| Integrar los requerimientos a la misma app del curso | Repo completo, módulo `app` |
| Formulario que envía datos a Firebase con un botón | `NubeActivity` → botón **Enviar a Firebase** |
| Lista que recibe los datos almacenados al presionar otro botón | Botón **Ver lista almacenada** + `RecyclerView` |
| Conexión del proyecto a Firebase con sus librerías | `app/build.gradle.kts` + plugin `google-services` |
| Base de datos externa que almacena los datos del formulario | Nodo `catalogo` en Realtime Database |
| Librerías e implementación del protocolo MQTT | `org.eclipse.paho.client.mqttv3` + `MqttPaho` |
| Envío y recepción entre cliente y servidor | `MqttPaho.conectar/publicar` + callback `messageArrived` |
| Formulario que envía un mensaje al bróker y recibe el mensaje | `etNubeMensaje` + **Conectar** / **Enviar** |
| Integración con la app del semestre, no una app aparte | **Traer del inventario** completa el formulario con un producto real de SQLite (`DatosFormulario`) |
| Documentar los principales hitos de funcionamiento | Este documento, sección 5 |

Archivos nuevos:

```
app/src/main/java/.../nube/ConfiguracionNube.java   servidor, tópico y ruta de la base
app/src/main/java/.../nube/ProductoNube.java        modelo que viaja a Firebase + conversión
app/src/main/java/.../nube/CatalogoNube.java        contrato de la base externa
app/src/main/java/.../nube/CatalogoFirebase.java    implementación con Realtime Database
app/src/main/java/.../nube/MensajeMqtt.java         mensaje con dirección y hora
app/src/main/java/.../nube/MensajeriaMqtt.java      contrato del cliente MQTT
app/src/main/java/.../nube/MqttPaho.java            implementación con Eclipse Paho
app/src/main/java/.../nube/PanelNube.java           lógica de la pantalla (sin Android de UI)
app/src/main/java/.../ui/NubeActivity.java          pantalla, delgada: vistas y eventos
app/src/main/java/.../ui/adapter/ProductoNubeAdapter.java
app/src/main/java/.../ui/adapter/MensajeMqttAdapter.java
app/src/main/res/layout/activity_nube.xml
app/src/main/res/layout/item_producto_nube.xml
app/src/main/res/layout/item_mensaje_nube.xml
```

La pantalla, con datos reales de una sesión de trabajo (captura generada
desde el layout real por `RenderNubeTest`):

![Pantalla de la nube, pestaña Firebase, con el formulario y el catálogo leído](img/10-nube.png)

Los dos requerimientos van en **pestañas**: así ninguno queda al final de un
scroll largo. La pestaña del bróker tiene además su propia fila en «Más»
(«Mensajes al bróker MQTT»), y al abrirla la conexión arranca sola.

La separación es a propósito: **la pantalla no sabe de Firebase ni de MQTT**.
`NubeActivity` arma vistas y traduce toques; `PanelNube` decide y valida;
`CatalogoFirebase` y `MqttPaho` son los únicos que hablan con el exterior. Por
eso la lógica se puede probar sin emulador ni internet, reemplazando esas dos
implementaciones por dobles (ver `PanelNubeTest`).

---

## 2. Configuración de Firebase (una sola vez)

1. Entrar a <https://console.firebase.google.com> y **Agregar proyecto**
   (acá quedó como `sistemabodega-u3`, número 472054230655). Sin Google Analytics.
2. En el proyecto: **Realtime Database → Crear base de datos** → ubicación →
   *Comenzar en modo de prueba* (permite leer y escribir sin autenticar; sirve
   para la demo, no para producción).
3. **Descripción general → Agregar app → Android**:
   - Nombre del paquete: `com.android.sistemabodegaappandroid` (tiene que ser
     idéntico, si no el plugin falla).
   - Descargar `google-services.json` y dejarlo en **`app/google-services.json`**.
4. Recompilar. El plugin `com.google.gms.google-services` lee ese archivo y
   genera los recursos con los que Firebase se inicializa solo: no hay que
   escribir ninguna clave en el código.

Dependencias (ya declaradas en `gradle/libs.versions.toml` y
`app/build.gradle.kts`):

```kotlin
implementation(libs.firebase.database)   // com.google.firebase:firebase-database:21.0.0
implementation(libs.paho.mqtt)           // org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5
```

El plugin se aplica **solo si el archivo existe**:

```kotlin
val hayConfiguracionFirebase = providers.fileContents(
    layout.projectDirectory.file("google-services.json")).asText
    .map { it.isNotBlank() }.orElse(false)
if (hayConfiguracionFirebase.get()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}
```

Sin el archivo la app compila igual y la pantalla de nube muestra
«Firebase sin configurar: falta google-services.json en app/» en vez de
caerse. Con el archivo se habilita el plugin y todo queda conectado.

**Reglas de la base para la demo** (Realtime Database → Reglas):

```json
{
  "rules": {
    "catalogo": {
      ".read": true,
      ".write": true
    }
  }
}
```

### 2.1 Lo que quedó configurado en esta entrega

| Dato | Valor |
| --- | --- |
| Proyecto | `sistemabodega-u3` (número 472054230655) |
| App Android | `com.android.sistemabodegaappandroid` — app ID `1:472054230655:android:5634fbb47b1eb6f73a594a` |
| Realtime Database | `https://sistemabodega-u3-default-rtdb.firebaseio.com` (us-central1) |
| Reglas publicadas | lectura y escritura abiertas solo en `catalogo` |
| Archivo local | `app/google-services.json`, ignorado por Git e incluido en el ZIP de `dist/` |

La base se creó con la API de Firebase Database y el archivo con
`firebase apps:sdkconfig`, ambos con la misma sesión de la CLI. La comprobación
se hizo sin el teléfono, con el script del proyecto:

```
$ ./tools/verificar-firebase.sh
proyecto : sistemabodega-u3
paquete  : com.android.sistemabodegaappandroid
base     : https://sistemabodega-u3-default-rtdb.firebaseio.com
--> escribiendo en catalogo
    escritura OK
--> leyendo catalogo
    nodos: 1
    lo recién escrito: Prueba de conexion
--> limpiando la prueba
    borrado OK

FIREBASE OK: escritura y lectura reales contra sistemabodega-u3
```

Con ese archivo en `app/`, `./gradlew :app:assembleDebug` ejecuta
`processDebugGoogleServices` y la suite completa sigue en verde (276 pruebas,
0 fallas).

---

## 3. Formulario y listado en Firebase

- **Enviar a Firebase**: toma nombre, categoría, precio y stock del formulario,
  los valida (`PanelNube.validarProducto`) y escribe un nodo nuevo con
  `push()` dentro de `catalogo`. `push()` genera una clave única por envío, así
  dos productos con el mismo nombre no se sobrescriben. El nodo guarda además
  `enviadoEn` (marca de tiempo) y `autor` (usuario de la sesión).
- **Ver lista almacenada**: `addListenerForSingleValueEvent` lee el nodo
  `catalogo` una vez, convierte cada hijo con `ProductoNube.desdeMapa` y ordena
  lo último enviado primero. Es una foto del catálogo: la lista no se queda
  escuchando cambios.
- **Traer del inventario**: abre un selector con los productos que ya existen en
  la base local y completa nombre, categoría, precio y stock. Es el lazo con la
  app del semestre: no se escribe un catálogo paralelo a mano, se envía lo que
  la app ya tiene. La traducción de número a texto (`1990`, no `1990.0`) vive en
  `DatosFormulario` y tiene sus propias pruebas.
- Mientras el producto viaja, el botón queda apagado: no se puede empujar el
  mismo producto dos veces por doble toque.
- Validación antes de tocar la red: sin nombre no se envía; el precio se acepta
  como `1990`, `1.990` o `1990,50`; el stock vacío cuenta como 0.
- Si Firebase rechaza el envío (reglas, sin red), el motivo real se muestra en
  la línea de estado.

Formato en la nube:

```json
{
  "catalogo": {
    "-Oa1b2C3d4": {
      "nombre": "Arroz grado 1",
      "categoria": "Abarrotes",
      "precio": 1990.0,
      "stock": 8,
      "enviadoEn": 1730000000000,
      "autor": "samuel",
      "origen": "bodega-mercadito"
    }
  }
}
```

---

## 4. MQTT

- Bróker público de pruebas: `tcp://test.mosquitto.org:1883` (sin usuario ni
  clave) y tópico propio del proyecto: `bodega/mercadito/pedidos`. Todo se
  cambia en `ConfiguracionNube`, en un solo lugar.
- **Por qué el cliente Paho de Java y no `MqttAndroidClient`**: la variante
  `org.eclipse.paho.android.service` levanta un `Service` en segundo plano que
  desde Android 8 está restringido y desde Android 12 se cae; además usa
  `LocalBroadcastManager` retirado de AndroidX. El cliente Java puro hace lo
  mismo sin servicio, y la app ya tiene permiso `INTERNET`.
- Detalles que importan en un teléfono:
  - `MemoryPersistence`: el directorio de persistencia por defecto de Paho no
    es escribible en Android.
  - `connect()` y `publish()` bloquean: corren en un `ExecutorService` propio,
    nunca en el hilo de interfaz (si no, ANR).
  - Identificador de cliente aleatorio (`mercadito-xxxxxxxx`): dos teléfonos con
    la misma app no se expulsan entre sí.
  - `automaticReconnect(true)`: si se cae el WiFi, el cliente vuelve solo.
  - Los eventos del bróker llegan en su hilo; `PanelNube` los pasa al hilo
    principal antes de tocar la pantalla.
- **Flujo de la demo**: *Conectar* → se suscribe al tópico → escribir un mensaje
  → *Enviar* → la lista muestra `ENVIADO` y, un instante después,
  `RECIBIDO DEL BRÓKER` con el mismo texto. Ese ida y vuelta es la prueba de que
  el cliente publica y recibe.
- Debajo de la lista, el contador dice cuántos mensajes hay en la sesión y
  **Limpiar historial** vacía la vista sin tocar nada en el bróker.

---

## 5. Hitos de funcionamiento (con la evidencia)

| # | Hito | Cómo se comprobó |
|---|---|---|
| 1 | El proyecto compila con Firebase y Paho | `./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL`, APK en `app/build/outputs/apk/debug/` |
| 2 | El plugin de Google procesa la configuración | `processDebugGoogleServices` ejecutado al colocar `app/google-services.json` |
| 3 | Formulario valida antes de enviar | `NubeValidacionTest` (10 pruebas): nombre, precio, stock, miles, mapa del nodo |
| 4 | Envío y listado contra la base externa | `PanelNubeTest` (15 pruebas) con un catálogo de mentira: envío, confirmación, fallo, lectura, catálogo vacío, doble toque y limpieza del historial |
| 4b | El formulario se completa con un producto del inventario | `DatosFormularioTest` (5 pruebas): nombre, categoría, precio sin decimales y stock |
| 5 | Conexión y mensajes MQTT | `PanelNubeTest`: sin conexión no publica, conectado publica, el eco del bróker entra como recibido, tope de 50 mensajes, corte de conexión |
| 6 | Pantalla y filas como pide la pauta | `NubePantallaTest` (5 pruebas): campos, botones, listas, fila del catálogo, etiqueta enviado/recibido |
| 7 | MQTT real contra el bróker público | Sonda con la clase de producción `MqttPaho`: conectó a `tcp://test.mosquitto.org:1883`, publicó y **recibió el mensaje de vuelta** en `bodega/mercadito/pedidos`. El 8/dic se repitió con un suscriptor independiente en el notebook: recibió «Prueba final MQTT» 1 s después del envío (`docs/evidencia-2026-12-08.md`) |
| 8 | La pantalla se ve como se documenta | `RenderNubeTest` (2 capturas) y `NubePantallaTest` (5 pruebas) sobre el layout real |
| 9 | Nada de lo anterior rompió la app | Suite completa: **276 pruebas, 0 fallas** (46 clases) |

Comandos:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

---

## 6. Guion de la demostración (5 minutos)

1. **App abierta en el inventario** (30 s): «esta es la app del semestre; la
   integración de la unidad se suma como un módulo nuevo en Más».
2. **Más → Nube** (30 s): mostrar las dos pestañas, **Firebase** y **Mensajes
   MQTT**, y la fila directa al bróker que también está en Más.
3. **Firebase, escritura** (60 s): completar Arroz / Abarrotes / 1990 / 8 →
   *Enviar a Firebase* → el estado pasa por «Enviando…» y termina en «Guardado
   en Firebase: Arroz». Mostrar el nodo en la consola de Firebase.
4. **Firebase, lectura** (40 s): *Ver lista almacenada* → aparece la lista con
   «Abarrotes · $1.990 · stock 8» y el estado dice cuántos productos hay.
   Enviar un segundo producto y volver a leer: el nuevo queda arriba.
5. **MQTT** (90 s): *Conectar* → estado «Conectado a test.mosquitto.org…»;
   escribir «reponer arroz» → *Enviar* → en la lista aparecen `ENVIADO` y
   `RECIBIDO DEL BRÓKER` con el mismo texto.
6. **Código** (60 s): abrir `NubeActivity` (dos toques → `PanelNube`), luego
   `CatalogoFirebase.guardar` (push + mapa) y `MqttPaho.conectar` (connect +
   subscribe). Cerrar con la idea: *la pantalla no habla con nadie, la lógica
   está aparte y por eso se prueba sin internet*.

Preguntas probables:

- *¿Por qué push() y no setValue()?* `setValue` en la raíz de `catalogo`
  reemplaza todo el nodo; `push()` crea una clave única por producto.
- *¿Dónde se inicializa Firebase?* Solo: el plugin de Google genera los
  recursos desde `google-services.json` y el `ContentProvider` de Firebase
  arranca la app de Firebase antes que la primera actividad.
- *¿Qué pasa si no hay internet?* El envío falla con el motivo en pantalla y el
  mensaje MQTT ni se publica: el botón está bloqueado hasta conectar.
- *¿Por qué el tópico es propio?* Porque el bróker es público: con un tópico
  único no se mezclan los mensajes de otros alumnos.
- *¿Por qué no hay credenciales MQTT?* El bróker de pruebas es abierto; en
  producción se agregan usuario y clave a `MqttConnectOptions`.

---

## 7. Evidencia por criterio de la pauta

La escala de valoración califica ocho criterios, 10 puntos cada uno, corte 48.
Esta es la prueba concreta de cada uno:

| Criterio | Dónde verlo | Cómo se comprueba |
|---|---|---|
| 1. Integración de la aplicación | `ui/NubeActivity`, fila nueva en «Más» | La pantalla vive dentro de la app del semestre y **Traer del inventario** lee los productos de SQLite |
| 2. Formulario de envío de datos a Firebase | `activity_nube.xml`, pestaña **Firebase** | Campo de nombre, categoría, precio y stock + botón **Enviar a Firebase** (`NubePantallaTest`, `PanelNubeTest`) |
| 3. Conexión a Firebase | `app/build.gradle.kts`, `app/google-services.json` | Plugin de Google Services aplicado, dependencia `firebase-database`, y el estado de la tarjeta dice si Firebase respondió |
| 4. Base de datos externa | `nube/CatalogoFirebase.java`, nodo `catalogo` | `push()` por producto y `addListenerForSingleValueEvent` para leer; el nodo se ve en la consola de Firebase |
| 5. Integración del protocolo MQTT | `nube/MqttPaho.java` | Cliente Paho conectado a `test.mosquitto.org`, suscrito a `bodega/mercadito/pedidos`, con reconexión automática |
| 6. Formulario de mensajes al bróker | `activity_nube.xml`, pestaña **Mensajes MQTT** (+ fila propia en Más) | Campo de mensaje + **Conectar** / **Enviar** y el registro de enviados y recibidos; la conexión arranca al abrir la pestaña (`NubePantallaTest`) |
| 7. Documentación de hitos | Este documento, sección 5 | Ocho hitos con el comando o la prueba que los respalda |
| 8. Dominio técnico y modificación | Manos al código | Ver `docs/modificaciones.md`: cinco cambios guiados, con archivo y línea, para hacer en vivo |

Capturas (layout real, sin emulador):

![Formulario vacío al abrir la pantalla](img/11-nube-vacia.png)

![Pestaña del bróker: estado, campo de mensaje, botones y el registro](img/13-nube-mqtt.png)

## 8. Verificación en el teléfono (7 de diciembre de 2026)

Prueba de punta a punta sobre un POCO F5 (23049PCD8G, Android 15), con la APK
firmada del proyecto instalada encima de la versión anterior:

| Paso | Resultado observado |
| --- | --- |
| Más → Nube | La pantalla abre en la pestaña **Firebase**, sin el aviso «Firebase sin configurar» |
| Más → Mensajes al bróker MQTT | Abre directo en esa pestaña y **conecta sola**: «Conectado a tcp://test.mosquitto.org:1883» sin tocar *Conectar* |
| Traer del inventario | Lista los 12 productos de SQLite con su stock |
| Enviar a Firebase | «Guardado en Firebase: Aceite vegetal 900 ml» |
| Nodo en la base | `catalogo/-P8Gx8pqz-1zaZdQYCp4` → nombre, `precio: 2890`, `stock: 6`, `autor: admin` |
| Ver lista almacenada | «Aceite vegetal 900 ml · Abarrotes · $2.890 · stock 6» |
| Enviar «reponer arroz» | `ENVIADO 16:22:43` y `RECIBIDO DEL BRÓKER 16:22:44` |
| Cambiar de pestaña | Cada una arranca en su primer elemento y la conexión sigue viva al volver |

![Datos enviados desde el teléfono y mensaje devuelto por el bróker](img/12-nube-datos-reales.png)

La lectura del nodo se confirmó además por fuera de la app, con `curl` a la
Realtime Database, para no depender de lo que muestra la pantalla.

### Repetición del 8 de diciembre, con el notebook escuchando

Segunda pasada sobre el mismo teléfono, esta vez con un suscriptor independiente
corriendo en el notebook para comprobar el camino completo (app → bróker →
otra máquina → vuelta a la app):

| Paso | Resultado observado |
| --- | --- |
| Más → Mensajes al bróker MQTT | Abre conectada: «Conectado a tcp://test.mosquitto.org:1883 · bodega/mercadito/pedidos» |
| Enviar «Prueba final MQTT» | `ENVIADO 20:56:47` en el teléfono |
| Receptor del notebook | `RECIBIDO 20:56:47 [bodega/mercadito/pedidos] Prueba final MQTT` |
| Vuelta a la app | `RECIBIDO DEL BRÓKER 20:56:48` con el mismo texto |
| Firebase antes / después | 1 nodo → 2 nodos; el nuevo con clave `-P8N4B-9_os1njdjOhhq`, precio 1990, stock 5, autor `admin` |
| Ver lista almacenada | «2 productos en Firebase» con Arroz Grado 1 y Aceite vegetal 900 ml |

![Prueba en vivo: enviado desde el teléfono y recibido de vuelta por el bróker](img/14-mqtt-vivo-poco-f5.jpg)

Los comandos, las salidas y el log del receptor están en
`docs/evidencia-2026-12-08.md`.

## 9. Límites conocidos

- Las reglas de Realtime Database quedan abiertas (`true`): es una demo de
  curso, no un despliegue real.
- El bróker es público: cualquiera suscrito al tópico ve los mensajes. Para
  producción, bróker propio con TLS (8883) y credenciales.
- La app no usa Firebase Authentication; el autor del envío es el usuario de la
  sesión local de la app.
