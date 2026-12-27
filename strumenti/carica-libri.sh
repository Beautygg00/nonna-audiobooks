#!/bin/bash
# Copia i libri sul tablet: ./carica-libri.sh "/percorso/I promessi sposi" [altri libri...]
# Ogni cartella (o singolo file audio) diventa un libro, con quel nome come titolo.
set -euo pipefail
ADB="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
[ $# -gt 0 ] || { echo "Uso: $0 cartella-del-libro [altre cartelle...]"; exit 1; }
"$ADB" shell mkdir -p /sdcard/Audiolibri
for libro in "$@"; do
  [ -e "$libro" ] || { echo "Non trovo: $libro"; exit 1; }
  echo "Copio: $(basename "$libro")"
  "$ADB" push "${libro%/}" /sdcard/Audiolibri/
done
echo "Fatto. I libri compaiono spegnendo e riaccendendo lo schermo del tablet."
