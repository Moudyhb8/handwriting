# Risiken

| Risiko | Priorität | Kontrolle / Nachweis vor Freigabe |
|---|---|---|
| Ungeplante Modellkosten bei Wiederholungen und parallelen Anfragen | P0 | Budgetreservierung, Idempotenz und abgeschlossene Buchung mit isolierten Fehlerfällen prüfen. |
| Unberechtigte Abofreischaltung oder Verlust eines bezahlten Anspruchs | P0 | Kauf serverseitig verifizieren, Ablauf, Storno und Wiederherstellung mit Testkäufen belegen. |
| Dokumentinhalte in Logs oder ungefragte Übertragung | P0 | Datenweg und Freigabedialog je Cloud-Aktion abnehmen, Logausgabe mit synthetischen Markern prüfen. |
| Verlust lokaler Profile beim Update | P0 | Separate Vorinstallation mit Daten und signiertes Bundle verwenden. |
| Unklare Lizenz für Handschriftbeispiele | P1 | Bestätigte Herkunft und Nutzungsrechte pro Seite vor Weitergabe erfassen. |
| Synthetische Zeichen überschätzen die Qualität echter Schrift | P1 | Blinde Gegenüberstellung mit Einwilligung, Variationen und Baseline pro Wort bewerten. |
| Registrierung scheitert an fehlender E-Mail-Zustellung | P1 | Kontrollierter Versandtest auf freigegebener Domain. |
| Unpassende Reihenfolge zwischen neuer Android-Version, Handler und SQL | P0 | Zuerst RPC im isolierten Ziel, dann Handler und Client prüfen. Fehlender RPC stoppt Aufträge mit Kennung. Keine automatische Rückkehr zum alten Reservierungspfad. [Nachweis](reports/V07_BACKEND.md) |
| Verlust persönlicher Informationen beim Überarbeiten einzelner Aufgaben | P1 | Nur lokal neu rechnen und verifiziertes Ergebnis als eigene Kopie speichern. Nummer, Seite und benachbarte Aufgaben im Pilot vergleichen. [Nachweis](reports/V06_STUDIO.md) |
