# Modificaciones para la defensa (criterio 8)

La pauta califica «dominio técnico y modificación individual». Esta hoja es para
eso: cinco cambios que un docente puede pedir en el momento, cada uno con el
archivo, el paso exacto y la forma de saber que quedó bien.

Rutas base:

```
app/src/main/java/com/android/sistemabodegaappandroid/
```

Antes de tocar nada, dos comandos que van a acompañar todo:

```bash
./gradlew :app:assembleDebug        # compila
./gradlew :app:testDebugUnitTest    # pruebas
```

---

## 1. Agregar un campo nuevo al producto que viaja a Firebase

Lo más probable: «agrégale el proveedor» o «agrégale una observación».

1. `nube/ProductoNube.java`
   - Campo nuevo: `private final String proveedor;`
   - Constructor: agregar el parámetro y la asignación.
   - `aMapa()`: `mapa.put("proveedor", proveedor);`
   - `desdeMapa(...)`: agregar `texto(mapa.get("proveedor"))` en la posición que
     corresponda al constructor.
2. `nube/PanelNube.java`, `guardarProducto(...)`: recibir el texto, validarlo si
   corresponde y pasarlo al `new ProductoNube(...)`.
3. `ui/NubeActivity.java`: leer el campo nuevo del formulario y pasarlo a
   `panel.guardarProducto(...)`.
4. `res/layout/activity_nube.xml`: un `TextInputLayout` + `TextInputEditText`
   más, copiando el bloque de stock.
5. `res/values/strings.xml`: la etiqueta del campo.
6. `res/layout/item_producto_nube.xml` y `ProductoNube.detalle()` si querés que
   se vea en la lista.

Queda bien si: compila, el envío se ve en la consola de Firebase con la clave
nueva, y la lista lo muestra. Si el docente apura: con los pasos 1 y 2 ya se
escribe en la base, aunque no haya campo en pantalla.

---

## 2. Cambiar el bróker o el tópico MQTT

Todo apunta a un solo archivo: `nube/ConfiguracionNube.java`.

```java
public static final String SERVIDOR_MQTT = "tcp://test.mosquitto.org:1883";
public static final String TOPICO_MQTT = "bodega/mercadito/pedidos";
```

- Otro tópico: cambiar `TOPICO_MQTT` (por ejemplo `bodega/samuel/pedidos`) y
  recompilar. La pantalla lo muestra porque `resumenConexion()` lo lee de ahí.
- Otro bróker: `tcp://broker.hivemq.com:1883` o `tcp://io.adafruit.com:1883`
  (este último pide usuario y clave: se agregan en `MqttPaho.conectar` con
  `opciones.setUserName(...)` y `setPassword(...)`).
- TLS: `ssl://test.mosquitto.org:8883` en lugar de `tcp://` y `:1883`.

Queda bien si la línea de estado muestra el servidor nuevo y al enviar un
mensaje aparece `RECIBIDO DEL BRÓKER` con el mismo texto.

---

## 3. Cambiar el orden de la lista de Firebase

Hoy lo último enviado queda arriba, en `nube/ProductoNube.java`, método
`desdeNodos`:

```java
Collections.sort(productos, (a, b) -> Long.compare(b.getEnviadoEn(), a.getEnviadoEn()));
```

- Alfabético: `(a, b) -> a.getNombre().compareToIgnoreCase(b.getNombre())`
- Más stock primero: `(a, b) -> Integer.compare(b.getStock(), a.getStock())`

Queda bien si la lista cambia de orden y `PanelNubeTest` sigue verde (hay una
prueba que fija el orden por fecha: si el docente pide otro, hay que ajustarla
con el mismo criterio).

---

## 4. Cambiar el nodo de la base

`nube/ConfiguracionNube.java`:

```java
public static final String RUTA_CATALOGO = "catalogo";
```

Cambiarlo a `"catalogo_2026"` mueve toda la app a otro nodo, sin tocar nada más.
Ojo: en la consola de Firebase hay que ajustar las reglas para el nodo nuevo,
si no el envío responde «Permission denied» y la pantalla lo muestra tal cual.

Queda bien si la consola muestra el nodo nuevo con el producto y la lista lo
lee.

---

## 5. Agregar el borrado de un producto del catálogo

Lo más vistoso si piden «que también se pueda eliminar». En
`nube/CatalogoNube.java` hay dos operaciones (`guardar`, `listar`): se agrega una
tercera.

1. `CatalogoNube`: `void borrar(String clave, Respuesta respuesta);`
2. `CatalogoFirebase`: implementarlo con
   `referencia.child(clave).removeValue()` dentro del `ExecutorService` que ya
   existe.
3. `ProductoNube`: necesita la clave del nodo. `desdeMapa` recibe solo el mapa,
   así que `desdeNodos` debe guardarla — el camino corto es devolver
   `Map.Entry<String, ProductoNube>` o agregar un campo `clave` que se completa
   en `desdeNodos`.
4. `PanelNube`: `borrarProducto(int posicion)` que tome el producto ya listado,
   llame a `catalogo.borrar(...)` y, al confirmar, vuelva a pedir el catálogo.
5. `ProductoNubeAdapter`: un `setOnLongClickListener` por fila que avise al
   panel.
6. Prueba en `PanelNubeTest` con el catálogo falso: borrar llama una vez y
   refresca la lista.

---

## Lo que conviene decir mientras se modifica

- Dónde vive la lógica y por qué: «la pantalla no habla con Firebase ni con el
  bróker; `PanelNube` decide y las implementaciones (`CatalogoFirebase`,
  `MqttPaho`) son las únicas que salen a la red, por eso se pueden probar sin
  internet».
- Cómo se comprueba: compilar, correr las pruebas y mirar la consola de
  Firebase o la lista en pantalla. Nunca «quedó listo» sin ver el efecto.
- Si algo falla en vivo: leer el mensaje que muestra la app. Los errores de
  Firebase («Permission denied», «falta google-services.json») y los del bróker
  llegan a la línea de estado con su texto real.
