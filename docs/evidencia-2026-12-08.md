# Registro de pruebas de integración (8 de diciembre de 2026)

Prueba de punta a punta de la versión 1.9 sobre un POCO F5 con Android 15, con un
cliente MQTT independiente como segunda punta. El objetivo es que cada criterio de
la pauta tenga una observación medida y reproducible, no una promesa.

## 1. Compilación y pruebas

```
$ ./gradlew :app:testDebugUnitTest --rerun-tasks
BUILD SUCCESSFUL in 1m
28 actionable tasks: 28 executed
```

Recuento desde los XML de `app/build/test-results/testDebugUnitTest`:

```
tests 276 | fallas 0 | saltados 0
```

46 clases de prueba, incluida la de la pantalla real (`NubePantallaTest`) y la de
las capturas del layout (`RenderNubeTest`).

## 2. Base externa, fuera de la app

`tools/verificar-firebase.sh` escribe, lee y borra un nodo con `curl`, sin pasar
por Android:

```
proyecto : sistemabodega-u3
base     : https://sistemabodega-u3-default-rtdb.firebaseio.com
--> escribiendo en catalogo
    escritura OK
--> leyendo catalogo
    nodos: 2
    lo recién escrito: Prueba de conexion
--> limpiando la prueba
    borrado OK

FIREBASE OK: escritura y lectura reales contra sistemabodega-u3
```

## 3. MQTT: dos puntas independientes

Un cliente suscrito con sockets al tópico `bodega/mercadito/pedidos`, sin Paho y
sin la app, mientras la app publicaba desde la pestaña **Mensajes MQTT**:

```
SUSCRITO bodega/mercadito/pedidos 20:56:36
RECIBIDO 20:56:47 [bodega/mercadito/pedidos] Prueba final MQTT
```

El mismo mensaje en la pantalla de la app:

| Registro | Hora | Texto |
| --- | --- | --- |
| ENVIADO | 20:56:47 | Prueba final MQTT |
| RECIBIDO DEL BRÓKER | 20:56:48 | Prueba final MQTT |

Es decir: publicó la app, lo recibió el cliente externo y volvió el eco al
teléfono. Las tres puntas del protocolo quedan cubiertas.
Captura: `img/14-mqtt-vivo-poco-f5.jpg`.

## 4. Escritura desde la app

Antes de la prueba, el nodo tenía **1** producto. Se completó el formulario en la
pestaña **Firebase** (Arroz grado 1, Abarrotes, 1990, 5) y se presionó **Enviar a
Firebase**; la app leyó la lista y quedó en pantalla «2 productos en Firebase» con
los dos productos.

Verificación por `curl` a la Realtime Database, fuera de la app:

```
{"-P8Gx8pqz-1zaZdQYCp4":{"nombre":"Aceite vegetal 900 ml","precio":2890,"stock":6,"autor":"admin"},
 "-P8N4B-9_os1njdjOhhq":{"nombre":"Arroz Grado 1","precio":1990,"stock":5,"autor":"admin"}}
```

La clave `-P8N4B-9_os1njdjOhhq` la generó `push()` desde la app: el nodo anterior no
se sobrescribió. Captura: `img/12-nube-datos-reales.png`.

## 5. Reproducirlo

```bash
./tools/empaquetar.sh                # compila, prueba, firma y arma el ZIP
./tools/verificar-firebase.sh        # escritura y lectura reales en la base
```

Para el lado MQTT alcanza con cualquier cliente suscrito a
`bodega/mercadito/pedidos` en `test.mosquitto.org:1883`: lo que publique la app
tiene que aparecer ahí con el mismo texto, y volver a la lista del teléfono como
`RECIBIDO DEL BRÓKER`.
