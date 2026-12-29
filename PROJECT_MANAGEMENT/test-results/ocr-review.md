# Korrektur eines falschen Wortvorschlags

Handwriting01 unter Android API 37 · Deutsch · isoliertes Profil · Schriftprobe mit synthetischem Caveat-Text.

1. Bei „Meine Schrift“ las die lokale OCR zweimal „Meine Sehrift“. Im ersten Durchlauf war die Übernahme des Vorschlags gesperrt. Die Bestätigung schaltete die Aktion frei. [Prüfung](../screenshots/39-OCR-Pruefung-DE.png)
2. Der geänderte Ausschnitt entfernte den ursprünglichen Zeilenvorschlag. Die vorherige Bestätigung galt damit ebenfalls nicht mehr. [Ausschnitt](../screenshots/40-OCR-Zuschnitt-DE.png)
3. In der zweiten Zeile wurde der Vorschlag auf „Meine Schrift“ korrigiert. Die App bot zwei vollständige Wortbilder zur Speicherung an. Im isolierten Profil waren anschließend exakt „Meine“ und „Schrift“ gespeichert. Profil-ID und die neun früheren Einzelproben waren in Revision 4 identisch mit Revision 3. [Korrektur](../screenshots/41-OCR-Korrektur-DE.png)
4. Ein neues getipptes Blatt mit drei Wiederholungen wurde im Originalformat umgewandelt. Die App meldete 36 von 36 Zeichen aus Proben. Der Export wurde über den Android-Dateidialog gespeichert und anschließend in PyMuPDF gerendert. Alle drei Zeilen sind vollständig. [Vorschau](../screenshots/42-Wortformen-DE.png) · [Android-Ausgabe](Wortformen-Ausgabe.pdf)

Die manuelle Prüfung schützt vor der stillen Übernahme einer Fehlzuordnung. Eine falsche Bestätigung durch den Nutzer ist weiterhin möglich.
