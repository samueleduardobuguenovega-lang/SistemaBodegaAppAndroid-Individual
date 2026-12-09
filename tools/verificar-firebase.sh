#!/usr/bin/env bash
# Comprueba la conexión real con Firebase Realtime Database usando solo el
# archivo de configuración del proyecto.
#
#   ./tools/verificar-firebase.sh
#
# Lee app/google-services.json, saca la URL de la base y hace un ciclo
# escritura -> lectura -> borrado en el nodo catalogo, exactamente el mismo que
# usa CatalogoFirebase. No necesita el teléfono ni Android Studio.
#
# Requiere: jq y curl.
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CONFIG="$RAIZ/app/google-services.json"

if [ ! -f "$CONFIG" ]; then
  echo "FALTA $CONFIG"
  echo "Descárgalo de la consola de Firebase (Configuración del proyecto -> app Android)"
  exit 1
fi

URL="$(jq -r '.project_info.firebase_url // empty' "$CONFIG")"
PROYECTO="$(jq -r '.project_info.project_id // empty' "$CONFIG")"
PAQUETE="$(jq -r '.client[0].client_info.android_client_info.package_name // empty' "$CONFIG")"

echo "proyecto : $PROYECTO"
echo "paquete  : $PAQUETE"

if [ -z "$URL" ]; then
  echo "SIN BASE DE DATOS: el archivo no trae firebase_url."
  echo "En la consola: Realtime Database -> Crear base de datos, y volver a descargar el JSON."
  exit 1
fi

echo "base     : $URL"
NODO="$URL/catalogo"
MARCA="verificacion-$(date +%s)"

echo "--> escribiendo en catalogo"
curl -sf -X PUT "$NODO/$MARCA.json" \
  -H 'Content-Type: application/json' \
  -d "{\"nombre\":\"Prueba de conexion\",\"categoria\":\"Abarrotes\",\"precio\":1990,\"stock\":1,\"enviadoEn\":$(date +%s)000,\"autor\":\"verificador\",\"origen\":\"bodega-mercadito\"}" \
  > /dev/null && echo "    escritura OK"

echo "--> leyendo catalogo"
LEIDO="$(curl -sf "$NODO.json")"
CANTIDAD="$(printf '%s' "$LEIDO" | jq 'if . == null then 0 else length end')"
NOMBRE="$(printf '%s' "$LEIDO" | jq -r --arg k "$MARCA" '.[$k].nombre // "no encontrado"')"
echo "    nodos: $CANTIDAD"
echo "    lo recién escrito: $NOMBRE"

if [ "$NOMBRE" != "Prueba de conexion" ]; then
  echo "FALLA: la base no devolvió lo que se escribió. Revisar las reglas del nodo catalogo."
  exit 1
fi

echo "--> limpiando la prueba"
curl -sf -X DELETE "$NODO/$MARCA.json" > /dev/null && echo "    borrado OK"

echo
echo "FIREBASE OK: escritura y lectura reales contra $PROYECTO"
