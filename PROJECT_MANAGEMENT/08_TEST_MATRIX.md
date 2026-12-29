# Testmatrix

| Bereich | Konfiguration | Ergebnis / Beleg |
|---|---|---|
| Kotlin und Compose-Build | HW_LUNA=true, Debug und AndroidTest, Gradle offline | Erfolgreich, 203 JVM-Tests erfolgreich. [Build](test-results/gradle-cloud-debug.txt) |
| PDF-Vorlagen | Normale und gezielt reduzierte Seiten, PDF schreiben und erneut lesen | n / Q wurden wiedererkannt, andere Felder leer. Vollständige Vorlagen ebenfalls geprüft. [Android-Tests](test-results/android-focused.txt) |
| Mathematik | Android-Zeichensatz für Display-Math | Bestanden, gleicher Instrumentierungslauf. |
| Android-Navigation | Gast, DE/EN, Passwort vergessen, Anmeldung, Profil, Vorlage | Bildnachweise und Lücken im [Audit](reports/INITIAL_PRODUCT_AUDIT.md). |
| Altdaten, Update, Cloud-Kauf und Wiederherstellung | Künftiger signierter Cloud-RC | Offen. Der Offline-RC hat einen anderen Funktionsumfang. |
| Neue KI-Antwort im V3-Stil | Isolierter Endpunkt erforderlich | Offen. Die lokalen Handlerprüfungen stehen im [V3-Bericht](../Ergebnis_V3/Testbericht_V3.md). |
