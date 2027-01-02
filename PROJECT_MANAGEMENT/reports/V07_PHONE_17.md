# HANDWRITING auf dem Galaxy A51 · 02.01.2027

## Bestand und Updateweg

Auftrag für das angeschlossene Gerät, ausgehend von main bei 4ab3320. Der Arbeitsbaum war zu Beginn sauber. Für den Hauptnutzer waren zwei Pakete mit jeweils eigenem Startsymbol installiert. Beide APKs sind für eine Wiederherstellung lokal unter `android/app/build/phone17/previous` gesichert. Diese Kopien enthalten ausschließlich den Programmcode und die mitgelieferten Ressourcen. Es wurden keine privaten App-Dateien kopiert.

- `com.handscript.app.ui11` entsprach bytegenau der [Version 13](../../release/writing-13/INSTALLATION.md). Android schützt den privaten Speicher der Release-App. Das Update behält Paketkennung und Zertifikat bei.
- `com.handscript.app.debug` war Version 5 mit eigenen lokalen Daten. Entfernung durch die Paketverwaltung mit der Option zur Aufbewahrung der Daten. Kein Zurücksetzen des App-Speichers.
- Das Paket aus [Flow 17](../../release/flow-17/ANLEITUNG.md) trägt eine dritte Kennung und benötigt einen lokalen Testserver. Es bleibt im Labor.

Der gesonderte Gradle-Schalter für das Telefon behält die frühere Paketkennung und verwendet die für die Release-App vorgesehenen Rücksprungadressen. Die App verlangt ein bestätigtes Konto und die Serverfreigabe. Die neue Kontobibliothek darf vorhandene lokale Daten keinem Konto automatisch zuordnen. Eine bestätigte Übernahme der bisherigen Profile und Dokumente ist noch offen.

## Installation und Kontrolle

**Auf dem Galaxy A51 mit Android 12 ist genau eine HANDWRITING-App installiert.** Die Paketabfrage für den Hauptnutzer und die Abfrage der Startaktivitäten ergaben jeweils einen Treffer. Die aktuelle [Telefon-APK](../../release/phone-17/INSTALLATION.md) trägt Version 1.0.3 mit Versionscode 17. Die [Prüfsumme](../../release/phone-17/SHA256SUMS.txt) stimmt mit der installierten Datei überein.

1. Die Haupt-App wurde über `install -r` aktualisiert. Erstinstallationszeit, Android-Nutzerkennung der App und Inode des privaten Datenverzeichnisses blieben gleich. Für Bestätigung und Passwort-Rücksetzung findet Android jeweils genau die aktualisierte App als Ziel.
2. Der Start über die Hauptaktivität wurde mit `Status: ok` bestätigt. Prozess und Aktivitätsfenster waren auch nach der Bereinigung vorhanden. Im Absturzprotokoll des laufenden Prozesses gab es keinen Treffer. Das Telefon war gesperrt. Kein Entsperrversuch, keine persönliche Anmeldung, keine Prüfung der sichtbaren Kontoseite auf diesem Gerät.
3. Erst danach wurde ausschließlich die geprüfte Version 5 mit `pm uninstall -k --user 0 com.handscript.app.debug` entfernt. Der APK-Pfad ist weg. Android führt das frühere Paket mit seiner bisherigen Kennung und dem privaten Datenpfad noch in der Liste einschließlich entfernter Pakete. Die Inode-Nummer meldet Android für diesen Eintrag mit null. Die privaten Dateien selbst ließen sich nach der Entfernung nicht kontrollieren.

Die Datei `release/phone-17/previous/HANDWRITING-Debug-5.apk` ist die gesicherte signaturgleiche Programmdatei. Nur bei einer später ausdrücklich gewünschten Wiederherstellung der alten Bibliothek diese APK nach Prüfsummenabgleich auf demselben Gerät wieder installieren. Das würde bis zur nächsten Bereinigung eine zweite App erzeugen. Die Datei enthält keine Sicherung der persönlichen Daten.

## Lokale Nachweise

- 292 Release- und 301 Debug-Unit-Tests bestanden, keine Fehler oder übersprungenen Tests. Release-Lint im APK-Build erfolgreich. Die getrennten Standardvarianten behalten ihr jeweiliges Anmeldeschema.
- Die [APK-Prüfung](../verification/accounts/verify_phone17.py) vergleicht die Signatur mit Version 13, prüft Manifest, Rücksprungadressen, Datenschutzeinstellungen, Berechtigungen und die HTTPS-Konfiguration. Der Prüfer löst jetzt auch die durch die Release-Optimierung verkürzten Dateinamen über die Ressourcentabelle auf. Die zusätzliche Prüfung der früheren Cloud-Vorschau blieb erfolgreich.
- [Isolierter Updateversuch](../verification/accounts/Test-Phone17.ps1) auf Auth02, API 37, schreibgeschützte Kopie im Flugmodus. Der erste direkte UI-Abruf zeigte den Verbindungsbildschirm nicht zuverlässig. Die Wiederholung mit abgewarteter UI und XML-Ausgabe bestätigte den Wechsel 13 → 17, die Verbindungsanforderung, beide Rücksprünge und einen einzigen Starteintrag nach Entfernen der Debug-App. Nach erneuter Installation der Version 5 **nur auf dem Emulator** war die vorher angelegte private Testdatei weiter vorhanden.
- Kein Live-Test von `hw_flow`, privatem Dateispeicher oder Anmeldung. Die neuen Serverfunktionen sind bislang im isolierten Backend nachgewiesen. Auf dem Telefon kann der Zugang zur Bibliothek nach der Anmeldung an der ausstehenden Serverbereitstellung scheitern. Keine Produktivmigration, keine Kontoeinrichtung, keine echten KI-Aufrufe, keine Veröffentlichung.

Reproduktion aus dem Projektordner mit vorhandener lokaler Gradle-Konfiguration und den archivierten APKs

```powershell
Push-Location android
.\gradlew.bat --offline --max-workers=3 -PHW_PHONE_UPDATE=true -PHW_LUNA=true -PHW_AUTH=true -PHW_GOOGLE=false :app:assembleRelease :app:testReleaseUnitTest
Pop-Location
python -B PROJECT_MANAGEMENT/verification/accounts/verify_phone17.py
.\PROJECT_MANAGEMENT\verification\accounts\Test-Phone17.ps1
```
