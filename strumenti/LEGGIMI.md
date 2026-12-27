# Come preparare il tablet

Serve il tablet collegato al Mac con il cavo USB e il **debug USB** acceso
(Impostazioni → Opzioni sviluppatore → Debug USB). Quando il tablet chiede
se autorizzare il computer, tocca «Consenti».

1. **Non aggiungere account Google al tablet** prima del blocco: con un account presente il blocco non si può attivare.
2. Installa l'app: `./strumenti/installa.sh`
3. Copia i libri, una cartella per libro. Il nome della cartella è il titolo che verrà letto ad alta voce:
   `./strumenti/carica-libri.sh "/percorso/Pinocchio" "/percorso/I promessi sposi"`
4. **Collega il tablet al Wi-Fi**: la prima volta Android scarica la voce italiana. Dopo non serve più.
5. Sul tablet segui i due passaggi iniziali: scelta della cartella `Audiolibri` e prova della voce.
6. Spegni il Wi-Fi e controlla che la voce parli ancora.
7. Quando tutto funziona, blocca il tablet sulla sola app: `./strumenti/installa.sh blocca`

## Aprire le impostazioni

Nella schermata di scelta del libro (non durante la lettura) tieni premuto
per **5 secondi l'angolo in alto a destra**, a un paio di centimetri dal bordo.
Non c'è nessun disegno: è nascosto apposta.

## Togliere il blocco

Impostazioni → Blocco del tablet → «Togli il blocco dal tablet».
Per rimetterlo serve di nuovo il computer.

## Aggiungere libri in seguito

Ripeti solo il punto 3: funziona anche con il tablet bloccato.
Il segno dei libri già iniziati non si perde.
