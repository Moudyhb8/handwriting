# Konten im Hauptprojekt · Stand 30.12.2026

[Gerätelauf](../test-results/accounts/device.txt) · [Lokaler Prüfstand](../AUTH_NIGHT_SHIFT/TEST_RESULTS.md) · [Migrationen](../test-results/accounts/migrations.json) · [Aktive Funktionen](../test-results/accounts/functions.json) · [Betriebsplan](V07_DEPLOYMENT.md)

Der vorherige Kontostand war bereits in 38 Dateien integriert. Vor der Weiterarbeit stimmten die Dateihashes, die alte Test-APK und die 161 Paketnachweise der Vorschau 8. Das Inventar im Unterordner AUTH_NIGHT_SHIFT beschreibt den historischen Stand 9. Spätere Änderungen sind im Hauptprojekt dokumentiert.

## Aktuelles Paket

Die [Testversion 10](../../release/accounts-10/HANDWRITING-Konten-10.apk) trägt die SHA-256-Prüfsumme `a6dd17fc74226808b06378b953ee393ee563835f63c7e90ec60a8a7f204619c8`. Die älteren Prüfsummen im Geräteprotokoll gehören zu Zwischenständen. Maßgeblich ist der Abschnitt ab der Installation dieser Prüfsumme. Der letzte Stand umfasst 78 bestandene Android-Testausführungen einschließlich Sprachwiederholungen, Bereinigung des Testkontos und des gemeinsamen PDF-Serientests. Das unterbrochene Netz und die Meldung nutzten simulierte Antworten und echte lokale Identitäten. [Übersicht des Paketabgleichs](../test-results/accounts/verified.txt).

Auf Auth02 erfolgte ein Update mit einem synthetischen Schriftprofil und zwei gespeicherten Testdokumenten. Die deutsche und englische Navigation, die letzten Pixelzeilen der Stilaktionen sowie die Dokumentauswahl wurden [am Gerät geprüft](../test-results/accounts/editor-touch.csv). Die [Prüfung der Paketressourcen](../test-results/accounts/apk.txt) erfasste die eigenen Backup-Ausschlüsse, Freigabeordner und Berechtigungen. Die zwölf nativen Bibliotheken bestanden die statische Ausrichtungsprüfung. Ein Lauf mit 16-KiB-Speicherseiten bleibt offen.

## Erste Wiederholung

Auth02, Android API 37, Flugmodus, eigene Paketkennung com.handscript.app.authpreview. Die App verwendet TLS zu localhost. Echte Supabase-Auth-Anfragen, PostgreSQL, PostgREST und Zustellung an Mailpit innerhalb des Rechners. Kein externer Mailversand. Die Testbrücke übergibt die tatsächliche Weiterleitung an die App. Die Modellantwort ist lokal simuliert.

DE und EN bestanden Registrierung ohne Sitzung vor der Bestätigung, erneuten Aufruf eines benutzten Links, Profiländerung nach Prozessneustart, An- und Abmeldung, Reset und Passwortwechsel, beide Postfächer bei Adressänderung, Löschung sowie den Offlinefall. Die neue Bestätigungsanforderung und das Abmelden anderer Sitzungen wurden in beiden Sprachen bedient. Zwei getrennte Sitzungen desselben synthetischen Kontos wurden geprüft. Nur die aktuelle konnte danach ihr Token erneuern.

Beim Verbindungsabbruch nach dem Codeaustausch wird das vorläufige Ergebnis verschlüsselt an die ausstehende Anfrage gebunden. Die App gibt es erst nach der Bestätigung des Auth-Dienstes für das Konto frei. Einmalcodes werden nicht dauerhaft gespeichert. Die Wiederholung der Kontoprüfung nach dem Netzfehler wurde am lokalen Dienst und unabhängig mit Android Keystore und gelenkten Fehlerantworten geprüft.

Die Implementierung orientiert sich an [Supabase-Sitzungsbereichen](https://supabase.com/docs/guides/auth/signout) und [stabilen Auth-Fehlercodes](https://supabase.com/docs/guides/auth/debugging/error-codes). Bei Abmeldung anderer Geräte gelten für bereits ausgegebene Zugriffstoken Restlaufzeiten. Das lokale Postfach prüft keine externe Zustellbarkeit. Google-Anmeldung, externe Passwortmanager, produktive Plattform und Play-Signierung sind getrennte Abnahmen.

## Prüfung von Meldungen und Mehrfachbetätigung

Der Android-Test [reports.py](../verification/accounts/reports.py) öffnet eine Lösung mit einer lokal simulierten Modellantwort. Bei zweimaligem schnellem Auslösen des Auftrags und der Meldung in der Compose-Oberfläche zählte PostgreSQL jeweils genau einen Auftrag und eine Meldung. Die Kontoentfernung löschte beide. Der Durchlauf gelang auf Deutsch und Englisch mit echten lokalen Sitzungen. Zwei vorangehende Testfehler betrafen die Scroll-Aktion an einer festen Schaltfläche und den JUnit-Rückgabetyp. Beide stehen weiterhin im [Protokoll](../test-results/accounts/device.txt). Der Test macht keine Aussage zur Verarbeitung einer Produktionsmeldung durch einen Betreiber.

Die serverseitige [Offline-Reihe](../test-results/accounts/server.txt) prüfte die Funktionen, die Löschfälle, Rollenzugriffe, Sitzungen, Kontingente und die konkurrierenden Buchungen. Der Stand in Supabase blieb unverändert. Sieben der neun lokal geprüften Migrationen stehen aus. Die beiden aktiven Funktionen sind weiterhin Version 1.

## Übergabestand 10

[APK und Installation](../../release/accounts-10/INSTALLATION.md) · [44 Ansichten in DE und EN](../screenshots/ACCOUNTS/index.html) · [Signatur und Paket](../test-results/accounts/apk.txt) · [Build](../test-results/accounts/accounts-editor.txt) · [JVM und Lint](../test-results/accounts/results.json) · [Statische Prüfung](../test-results/accounts/privacy.txt) · [Protokollprüfung](../test-results/accounts/device-privacy.json)

Der SHA-256-Wert des vom Emulator geladenen Pakets stimmte mit der Datei im Übergabeordner überein. Das Paket ist mit dem Testzertifikat signiert und enthält die lokale TLS-Konfiguration. Der Testcode wird separat als Instrumentierung installiert. Im regulären Projekt sind die Kontoänderungen in AuthRepository, SessionVault und Account integriert. Der Launcher und die Oberfläche verwenden die gleiche Bildmarke. Die Startseite und die Kontoansichten wurden erneut aufgenommen.

### Funktionsumfang

- Ohne Konto bleiben lokale Profile, PDF-Umwandlung und lokale Lösungen verfügbar. Die Anmeldung über E-Mail und Passwort ist für Online-Funktionen vorgesehen. Eine bereits gewählte Aufgabe kehrt nach der Bestätigung zur Freigabe zurück. Kein Senden vor dem Bestätigen.
- Adressen und bestätigte Identität werden beim Linkaustausch abgeglichen. Der Link lässt sich auf dem Gerät verwerfen oder nach Verlust neu anfordern. Bei einer offenen Anfrage bleibt die Wartezeit sichtbar. Für eine Passwortwiederherstellung gilt die zeitlich begrenzte Sitzung. Ein abgelaufenes Wiederherstellungstoken darf nicht erneuert werden.
- Einmalig, mehrfach, abgelaufen und nach Neustart verwendete Links, abgelehnte Anmeldedaten, unterbrochene Bestätigung, Änderung von Passwort, Adresse und Profil, Rückkehr zum Gastzugang, Entfernen anderer Sitzungen und Löschen des Kontos wurden geprüft. Lokale Schriftprofile blieben bei Kontolöschung erhalten.
- Die Testbrücke löste die tatsächlichen Bestätigungslinks des lokalen Postfachs aus. Die Android-Anwendung verarbeitet sie per Intent. Das prüft weder die manuelle Mailauswahl im Browser noch einen externen Posteingang.

### Fehlerfälle und Wiederholung

Die Kernreihe vor der letzten Korrektur der Bedienflächen ab dem Installationsnachweis für SHA-256 `61fd883a852c6d5f777799f0e5cff55834e5dc4b0dbc0d2e1c2ab9f70688dcff` bis einschließlich der zweiten Meldelöschung umfasst 72 bestandene Instrumentierungstests einschließlich Sprachwiederholungen. Der Neustarttest verschiebt die App-Uhr für die Abklingzeit. Der lokale Maildienst behält seine eigene Uhr. Nach einem zu frühen Wiederholungsversuch wartet der Treiber zusätzlich drei Sekunden. Beide Kaltstarts und die Erneuerung liefen danach im finalen Paket erfolgreich.

Der ergänzende [Netztest](../verification/accounts/stall.py) hält innerhalb der lokalen Geräteverbindung den TLS-Aufbau an und liest keine Nutzdaten. Während der Wartezeit zeigt die App den laufenden Auftrag und die Abbruchaktion. Im letzten Lauf endete der Versuch nach 2,78 Sekunden einschließlich Bedienung ohne Datenbankauftrag. Nach Wiederherstellung wählte der Test dieselbe Datei erneut, bestätigte ausdrücklich und erzeugte genau einen lokal simulierten Vorgang. Die anschließende Kontolöschung stellte die vorherigen Zähler wieder her. Kein allgemeiner Mobilfunk- oder Lasttest.

Beim Aufbau des Netztests fehlte zunächst ein Cacheordner nach dem Zurücksetzen des Testpakets. Anschließend scheiterte ein Scrollversuch an der festen Senden-Schaltfläche und der Hilfstest las das lokale Profil vor Ende des Ladevorgangs. Die korrigierten Tests legen den eigenen Cache vorab an, bedienen die feste Schaltfläche direkt und warten auf das Profil. Die Korrekturen betreffen ausschließlich die Instrumentierung. Die App-APK blieb für diese Netztests bytegleich. Die nachfolgende Korrektur der Bedienflächen erforderte einen neuen Build.

Der reguläre Prüfstand enthält 282 bestandene Debug- und 273 Release-Tests. Beim Wechsel der Gradle-Ausgabeordner verwies der laufende Lint-Prozess auf eine veraltete generierte Hilt-Datei. Der [erneute Gesamtlauf](../test-results/accounts/accounts-jvm-editor.txt) in einem frischen Prozess bestand mit 53 Warnungen und null Fehlern. [Einstufung der Warnungen](V10_LINT.md). Ein veralteter Datenschutztest suchte nach einem inzwischen aufgeteilten Methodenaufruf. Die aktualisierte Prüfung prüft nun getrennt Wiederherstellung, Verfall und Identitätsabgleich. 36 von 36 statischen Prüfungen bestanden. Das Geräteprotokoll wurde nur auf definierte Muster geprüft, ohne Rohdaten zu speichern.

Die Produktivumgebung blieb unangetastet. Die Kontenvorschau hat weder einen externen SMTP-Absender noch eine produktive Google-Anmeldung oder einen freigegebenen Modellzugang. Konten für Dritte, Verträge, Betreiberangaben, produktive Mailzustellung, Serverumstellung und Veröffentlichung erfordern weiterhin die [dokumentierten Voraussetzungen](../MOUDY_TODO.md).

### Korrektur beim schmalen Bildschirm

Bei 900 × 1920 Pixeln und 420 dpi maß die vollständig gescrollte Anmeldung für den untersten Bestätigungslink [zunächst 40 dp](../test-results/accounts/account-touch-before.csv). Die Beispielschaltfläche maß 47,62 dp. Der Dialog hat jetzt eine untere Scrollreserve und die betroffenen Schaltflächen eine Mindesthöhe von 52 dp. Die [erneute Messung](../test-results/accounts/account-touch.csv) ergab nach dem Scrollen für beide 52,19 dp. Ein echter Tipp am unteren Rand öffnete die richtige Seite. Bei 320 dpi auf Deutsch und 420 dpi auf Englisch wurden 24 Kombinationen aus Dichte und Beschriftung gemessen. Bei vollständiger Sichtbarkeit betrug die kleinste gemessene Kante 48 dp. Die ursprüngliche Emulator-Dichte wurde danach wiederhergestellt. Die Messung gilt nur für die geprüften Kontoansichten und die Startseite.

Die [Hilfeseiten](../release/privacy/site/de/support.html) enthalten die Wiederanforderung, Wiederaufnahme und das Entfernen anderer Sitzungen. Beide [Löschanleitungen](../release/privacy/site/de/deletion.html) führen jetzt über die Kontoeinstellungen. Alle zehn lokalen Seiten wurden im [Browser](../test-results/accounts/browser.txt) bei 320 und 900 Pixeln geprüft. Die Anbieterfelder bleiben offen.

[Prüfschritte](../verification/accounts/README.md) · [Paketprüfung](../verification/accounts/verify_delivery.py)

### Mailprüfung im Labor

Nach dem manuellen Neustart war der flüchtige lokale Posteingang leer. Die erneute Registrierung, die Einstellungen und die Passwort- und Adressänderung lieferten über die App [sechs geprüfte Nachrichtenarten und Sprachfassungen](../test-results/accounts/mailpit-app.txt). Geprüft wurden Betreff, HTML, Klartext und genau ein Link zum lokalen Dienst.

Die beiden zusätzlichen Benachrichtigungen nach erfolgter Passwort- und Adressänderung sind im Standardlabor abgeschaltet. Der getrennte lokale Auth-Prüfdienst schaltete sie nur für seinen eigenen Prozess ein. Die [vollständige Prüfung](../test-results/accounts/mailpit.txt) umfasst zehn Varianten einschließlich vier Benachrichtigungen ohne Link. Die [Fehlerprüfung](../test-results/accounts/faults.txt) bestätigte unter anderem Ablehnung eines abgelaufenen Links, Sperre für zu schnellen Neuversand und Rücknahme einer Registrierung bei ausgefallenem SMTP. Die Benachrichtigungen müssen für einen produktiven Einsatz getrennt konfiguriert werden.

Der manuelle Laborstart mit Installation und erneutem Dienst-Check funktionierte. Chrome im Emulator zeigte die Ersteinrichtung mit Nutzungsbedingungen. Es wurden keine Verträge bestätigt. Der manuelle Browserweg bleibt offen. Die oben beschriebenen Android-Linktests haben die Rückleitung über den lokalen Testdienst erhalten.


### Letzte Geräteserie

[100 Einzelergebnisse](../test-results/accounts/corpus.csv) · [Laufzeiten](../test-results/accounts/corpus.json) · [Galerie im Browser](../test-results/accounts/gallery-check.txt)

Je 50 deutsche und englische einseitige PDFs wurden auf dem Emulator erzeugt, eingelesen, lokal gelöst und mit synthetischem Schriftprofil exportiert. Android öffnete jede Ausgabe und prüfte die Seitenanzahl. Die Prüfungen für Text, Nummer, Sprache, Rechenergebnis und fehlende Zeichen bestanden. Ein zweiter Prüfer in Python verglich die 100 Ergebniswerte und Eingabeprüfsummen. Die Zeit vom Beginn der Erfassung bis zum Abschluss der Dateierstellung lag im Median bei 675,5 ms und beim 95. Perzentil bei 750 ms. Der größte von zehn Stichprobenwerten für den anteiligen Prozessspeicher lag bei 203585 KiB. Emulatorwerte für kurze Arbeitsblätter erlauben keine Aussage über lange Scans oder echte KI-Latenz.

Die 44 Aufnahmen ließen sich in der Galerie bei 320 und 1220 Pixeln ohne horizontalen Überlauf vollständig laden. Die erste deutsche Aufnahme zeigte den Startindikator. Die neue Erfassung wartet auf sichtbare Bedienelemente und ausreichend Bildkontrast. Das leere Zwischenbild wurde ersetzt.
