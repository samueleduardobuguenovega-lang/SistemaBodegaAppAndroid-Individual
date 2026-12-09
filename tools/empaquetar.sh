#!/usr/bin/env bash
# Genera el paquete de entrega: ZIP del proyecto y APK para el teléfono.
#
#   ./tools/empaquetar.sh [sufijo]
#
# Deja todo en dist/. El ZIP no lleva build/, .gradle/ ni .idea/ (peso y ruido),
# pero sí app/google-services.json: sin ese archivo Firebase no conecta.
#
# El ZIP se arma con python3 (zipfile) y no con tar: el aula virtual pide un ZIP
# de verdad, que se abra con doble clic en Windows.
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

export JAVA_HOME="${JAVA_HOME:-/opt/data/tools/android/jdk21}"
export PATH="$JAVA_HOME/bin:$PATH"

SUFIJO="${1:-}"
VERSION="$(grep -o 'versionName = "[^"]*"' app/build.gradle.kts | head -1 | cut -d'"' -f2)"
NOMBRE="SistemaBodegaAppAndroid-U3-v${VERSION}${SUFIJO}"
DIST="$RAIZ/dist"

echo "==> Compilando APK y corriendo pruebas"
# --no-configuration-cache: la caché de configuración decide si el plugin de
# Google Services se aplica, y una entrada vieja deja la APK sin Firebase.
./gradlew :app:assembleDebug :app:testDebugUnitTest --no-configuration-cache --console=plain | tail -3

if [ ! -f app/google-services.json ]; then
  echo "AVISO: falta app/google-services.json — el ZIP saldrá sin Firebase configurado."
fi

mkdir -p "$DIST"

echo "==> Armando ZIP"
python3 - "$DIST/${NOMBRE}.zip" <<'PY'
import os
import sys
import zipfile

destino = sys.argv[1]
# "odd" lleva el plan de trabajo interno y no forma parte de la entrega: si
# alguien abre el ZIP, lo que tiene que encontrar es el proyecto y su
# documentación, nada más.
omitir_dirs = {"build", ".gradle", ".idea", ".git", "dist", "odd"}
omitir_archivos = {"local.properties"}
extensiones_omitidas = (".iml",)

if os.path.exists(destino):
    os.remove(destino)

with zipfile.ZipFile(destino, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    for raiz, dirs, archivos in os.walk("."):
        dirs[:] = [d for d in dirs if d not in omitir_dirs]
        for archivo in archivos:
            if archivo in omitir_archivos or archivo.endswith(extensiones_omitidas):
                continue
            ruta = os.path.join(raiz, archivo)
            z.write(ruta, os.path.relpath(ruta, "."))

print("archivos:", len(zipfile.ZipFile(destino).namelist()))
PY

cp app/build/outputs/apk/debug/app-debug.apk "$DIST/${NOMBRE}.apk"

# Firmar con la clave del proyecto (local.properties, no versionada). Sin firma
# la APK se instala solo si no habia otra version: Android rechaza una actualizacion
# cuya firma no coincide con la instalada.
CLAVE="$(grep -E '^release\.storeFile=' local.properties 2>/dev/null | cut -d= -f2-)"
CLAVE_CLAVE="$(grep -E '^release\.storePassword=' local.properties 2>/dev/null | cut -d= -f2-)"
ALIAS="$(grep -E '^release\.keyAlias=' local.properties 2>/dev/null | cut -d= -f2-)"
CLAVE_ALIAS="$(grep -E '^release\.keyPassword=' local.properties 2>/dev/null | cut -d= -f2-)"
BUILD_TOOLS="$(ls -d "${ANDROID_HOME:-/opt/data/tools/android/sdk}"/build-tools/* 2>/dev/null | sort -V | tail -1)"

if [ -n "$CLAVE" ] && [ -f "$CLAVE" ] && [ -n "$BUILD_TOOLS" ]; then
  echo "==> Firmando APK con $CLAVE"
  "$BUILD_TOOLS/zipalign" -p -f 4 "$DIST/${NOMBRE}.apk" "$DIST/${NOMBRE}-alineada.apk"
  "$BUILD_TOOLS/apksigner" sign --ks "$CLAVE" --ks-key-alias "$ALIAS" \
    --ks-pass "pass:$CLAVE_CLAVE" --key-pass "pass:$CLAVE_ALIAS" \
    --out "$DIST/${NOMBRE}.apk" "$DIST/${NOMBRE}-alineada.apk"
  rm -f "$DIST/${NOMBRE}-alineada.apk" "$DIST/${NOMBRE}.apk.idsig"
  "$BUILD_TOOLS/apksigner" verify --print-certs "$DIST/${NOMBRE}.apk" | head -2
else
  echo "AVISO: sin clave en local.properties — la APK queda firmada solo con la clave de depuracion."
fi

echo "==> Listo"
ls -lh "$DIST"
