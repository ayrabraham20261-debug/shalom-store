#!/usr/bin/env bash
# Instala la app y la prueba en el emulador, recorre las pantallas y baja las capturas.
set -uo pipefail

APP=app/build/outputs/apk/debug/app-debug.apk
PRUEBA=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
PAQUETE=com.shalomstore.app

adb wait-for-device
adb shell settings put system screen_off_timeout 1800000 || true
adb shell svc power stayon true || true
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true
# El emulador de GitHub es lento y a veces el lanzador del sistema "no responde": que no muestre esos avisos.
adb shell settings put global hide_error_dialogs 1 || true

adb install -r "$APP"
adb install -r "$PRUEBA"

# Como máximo 15 minutos: si algo se traba, igual se bajan las capturas que se hayan sacado.
timeout 900 adb shell am instrument -w -e class $PAQUETE.CapturasTest \
  $PAQUETE.test/androidx.test.runner.AndroidJUnitRunner | tee capturas-registro.txt

# Las capturas quedan en la carpeta privada de la app (versión de prueba): se copian con run-as.
mkdir -p capturas
timeout 120 adb exec-out run-as $PAQUETE sh -c 'cd files/capturas && tar -cf - .' > capturas.tar || true
tar -xf capturas.tar -C capturas || true
timeout 60 adb logcat -d -t 6000 > capturas/logcat.txt || true
cp capturas-registro.txt capturas/ || true
ls -la capturas

# La tarea falla si la prueba no terminó bien (las capturas igual quedan guardadas).
grep -q "^OK (" capturas-registro.txt
