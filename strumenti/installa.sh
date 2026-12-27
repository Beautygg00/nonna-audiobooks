#!/bin/bash
# Installa Audiolibri sul tablet collegato via USB.
#   ./installa.sh           installa o aggiorna l'app
#   ./installa.sh blocca    blocca il tablet sulla sola app (dopo la prima configurazione)
set -euo pipefail
cd "$(dirname "$0")/.."
ADB="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
APP=it.audiolibri.nonna
APK=app/build/outputs/apk/openSource/release/app-openSource-release.apk
# Senza una build locale usa l'APK scaricato dalle release, messo nella cartella del progetto.
[ -f "$APK" ] || APK=audiolibri.apk

if [ "$("$ADB" devices | grep -c $'\tdevice$')" != 1 ]; then
  echo "Collega UN solo tablet via USB, con il debug USB attivo, e accetta la richiesta sul suo schermo."
  exit 1
fi

# Apre l'app e controlla che sia davvero sullo schermo (subito dopo l'installazione può servire più di un tentativo).
apri() {
  for _ in 1 2 3 4 5; do
    sleep 2
    "$ADB" shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER --ez resume_kiosk true \
      -n $APP/com.studio4plus.homerplayer2.app.MainActivity >/dev/null 2>&1 || true
    sleep 1
    "$ADB" shell dumpsys activity activities | grep "topResumedActivity" | grep -q $APP && return 0
  done
  echo "L'app non si è aperta: toccala tu sul tablet."
  return 1
}

case "${1:-installa}" in
  installa)
    "$ADB" install -r "$APK"
    "$ADB" shell pm grant $APP android.permission.WRITE_SECURE_SETTINGS
    "$ADB" shell mkdir -p /sdcard/Audiolibri
    apri
    echo "Fatto. Carica i libri con carica-libri.sh, poi scegli la cartella Audiolibri nell'app."
    ;;
  blocca)
    echo "Il tablet resterà sempre dentro Audiolibri. Funziona solo se non ci sono account sul tablet."
    "$ADB" shell dpm set-device-owner $APP/com.studio4plus.homerplayer2.fullkioskmode.KioskDeviceAdminReceiver
    apri
    sleep 2
    if "$ADB" shell dumpsys activity activities | grep -q "mLockTaskModeState=LOCKED"; then
      echo "Blocco attivo. Per le impostazioni: tieni premuto 5 secondi l'angolo in alto a destra."
    else
      echo "Il blocco non è ancora attivo: completa prima la configurazione iniziale sul tablet, poi riavvialo."
      exit 1
    fi
    ;;
  *) echo "Uso: $0 [installa|blocca]"; exit 1 ;;
esac
