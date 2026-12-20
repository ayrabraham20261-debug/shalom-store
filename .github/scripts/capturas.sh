#!/usr/bin/env bash
# Instala la app y la prueba en el emulador, recorre las pantallas y baja las capturas.
set -uo pipefail

APP=app/build/outputs/apk/debug/app-debug.apk
PRUEBA=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
CARPETA_EMULADOR=/sdcard/Android/data/com.shalomstore.app/files/capturas

adb wait-for-device
adb shell settings put system screen_off_timeout 1800000 || true
adb shell svc power stayon true || true
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true

adb install -r "$APP"
adb install -r "$PRUEBA"

adb shell am instrument -w -e class com.shalomstore.app.CapturasTest \
  com.shalomstore.app.test/androidx.test.runner.AndroidJUnitRunner | tee capturas-registro.txt

mkdir -p capturas
adb pull "$CARPETA_EMULADOR/." capturas/ || true
adb logcat -d -t 3000 > capturas/logcat.txt || true
cp capturas-registro.txt capturas/ || true
ls -la capturas

# La tarea falla si la prueba no terminó bien (las capturas igual quedan guardadas).
grep -q "^OK (" capturas-registro.txt
