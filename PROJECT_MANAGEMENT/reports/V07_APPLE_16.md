# iPhone und iPad · Persönliche Schriftbibliothek

**31.12.2026 · V07-049 · Apple-Build 16 · Lokal geprüft**

Die Anmeldung bleibt für das Studio und jede PDF-Erstellung verpflichtend. Das Konto trennt lokale Daten und ermöglicht, die eigene Schrift vom iPad auf das iPhone oder auf ein neues Gerät zu übernehmen. Eine wiederhergestellte Handschrift wird direkt für die nächste PDF ausgewählt. Der Android-Stand 15 bleibt unverändert.

[Apple-Quellpaket](../../release/ios-16/HANDWRITING-iOS-16.zip) · [Prüfsumme](../../release/ios-16/SHA256SUMS.txt) · [Xcode und Einrichtung](../../ios/README.md) · [Anleitung für App Review](../../ios/APP_REVIEW.md) · [Testprofil](../../ios/HandwritingTests/Fixtures/Review-16.json)

## Bedeutung für die Apple-Prüfung

[App Review 5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) verlangt bei fehlenden wesentlichen Kontofunktionen eine Nutzung ohne Anmeldung. Bis Build 15 lagen die Schriftproben und PDFs in einer gemeinsamen lokalen Bibliothek. Der neue Build unterstützt die kontogebundene Ablage und Wiederherstellung der individuellen Zeichenformen, auf denen die PDF-Konvertierung aufbaut. Ohne Anmeldung lässt sich keiner bestimmten Person eine gespeicherte Schrift zuordnen. Das verwendete Konto ist vor jeder Sicherung sichtbar.

Die neue Funktion mindert das Risiko. Das Übertragen einer Schrift bleibt freiwillig und die PDF-Verarbeitung erfolgt weiterhin auf dem Gerät. Apple kann daher die allgemeine Anmeldepflicht trotz dieser Funktion hinterfragen. Die Entscheidung liegt bei App Review. Ein echter, von Apple erreichbarer Zugang mit einem vorbereiteten Schriftstand und die Abnahme auf iPhone und iPad stehen aus. Das [Prüfszenario](../../ios/APP_REVIEW.md) beschreibt den normalen Nutzerweg einschließlich Kontolöschung. Es gibt keinen Sonderzugang für Reviewer.

## Was Build 16 schützt

- **Getrennte Bibliotheken.** Auf demselben iPhone oder iPad öffnet jedes Konto ausschließlich seine eigenen lokalen Profile und Dokumente. Die Zuordnung verwendet die unveränderliche Benutzer-ID. Ein Wechsel der E-Mail-Adresse erhält den Zugang. Ein neu erstelltes Konto mit derselben Adresse erhält ihn nicht.
- **Übernahme älterer Daten.** Die App zeigt nur an, ob ein früherer gemeinsamer Bestand verfügbar ist. Erst nach ausdrücklicher Bestätigung und Geräteauthentifizierung wird er dauerhaft für das gewählte Konto reserviert. Ein abgebrochener Versuch lässt sich mit dem gleichen Konto fortsetzen. Die App ergänzt vorhandene Daten ohne Überschreiben, belässt den ursprünglichen Bestand auf dem Gerät und lädt dabei nichts hoch. Frühere App-Versionen unterliegen dieser Sperre nicht.
- **Gezielte Sicherung.** Unter „Schriften im Konto“ wird pro bestätigtem Vorgang eine einzelne Fassung mit Name, Einstellungen und Zeichenformen einschließlich etwaiger Wörter übertragen. Bis zu 20 Fassungen mit höchstens 1,5 MiB unkodierten Profildaten pro Konto. Keine automatische Übermittlung von Änderungen. PDFs, Notizen, Fotos und Aufgaben bleiben lokal. Beim Wiederherstellen entsteht ein eigenständiges Profil mit neuer ID.
- **Zugriff und Löschung.** Die [Datenbankmigration](../../supabase/migrations/20261231010000_ink_library.sql) prüft Konto, Bestätigung und aktive Sitzung serverseitig. Anonyme, gesperrte, widerrufene und reine Wiederherstellungssitzungen sind ausgeschlossen. Zeilenrichtlinien schützen den Bestand auch bei direkten Tabellenabfragen. Ein Löschvorgang in der Bibliothek betrifft nur die gewählte Sicherung. Die Kontolöschung entfernt die zugehörigen Serverstände. Lokale Daten bleiben gesperrt auf dem Gerät. Die App warnt vor dem dauerhaften Zugriffsverlust und empfiehlt, wichtige PDFs vorher zu exportieren. Bereits extern gespeicherte Dateien bleiben beim jeweiligen Anbieter.
- **Datenschutz.** Das Manifest für einen konfigurierten Build nennt die zusätzlichen verknüpften Nutzerinhalte für App-Funktionen. Die App verlangt für jede Sicherung eine eigene Bestätigung. Der Dienst verarbeitet die über HTTPS übertragenen Schriftstände in lesbarer Form. Es gibt keine Ende-zu-Ende-Verschlüsselung. Die konkrete Verarbeitung, Löschfristen, Sicherungskopien und Betreiberangaben sind vor Veröffentlichung mit den [Angaben für App Store Connect](https://developer.apple.com/app-store/app-privacy-details/) und der Datenschutzerklärung abzugleichen.

## Testergebnisse und Grenzen

| Prüfung | Ergebnis |
|---|---|
| [Lokaler Server und Swift-Clients](../test-results/Apple_16/server.txt) | Zehn Migrationen auf frischer Datenbank. Zwei synthetische Nutzer, zwei echte Anmeldesitzungen desselben Nutzers am Swift-Adapter. Sichern, Laden und Entfernen über PostgREST bestanden. Getrennte Daten, Adresswechsel, abgemeldete und erneuerte Reset-Sitzungen, Größenlimit, Konkurrenz und Kontolöschung mit Deno geprüft. 26 gleichzeitige Versuche belegten genau 19 freie Plätze. |
| [Swift-Kern aus dem ZIP](../test-results/Apple_16/swift-core.txt) | 47 Tests unter Linux bestanden. Darunter fünf zu Kontotrennung und Altbestand und fünf zu Sicherung, Wiederherstellung, Kontrolle des Datenumfangs, Abmeldung während der Übertragung und Testprofil. |
| [Paket und Konfiguration](../test-results/Apple_16/ios-ci.txt) | Zwölf Prüfungen am entpackten Archiv bestanden. Geräte-Releases ohne konfigurierte Kontoschnittstelle oder Datenschutz-URL werden abgewiesen. Das Simulatorpaket darf das Testprofil nicht enthalten. |
| [Lieferprüfung](../test-results/Apple_16/delivery.txt) | 71 Einträge mit Quellen abgeglichen, 147 Xcode-Objekte, Info.plist, beide Datenschutzmanifeste und Swift-Syntax von 40 Dateien geprüft. Die 59 für Xcode vorgesehenen Tests je Simulator wurden auf diesem Windows-Rechner nicht ausgeführt. |

Bei der ersten Adapterprüfung verglich der Test auch den beim lokalen Speichern neu gesetzten Änderungszeitpunkt. Die Prüfung kontrolliert jetzt Identität, Namen und Schriftformen. Eine Windows-Zeilenumbruchänderung im Testskript und die veraltete Anzahl der Datentypen im Manifesttest wurden korrigiert. Das geprüfte Archiv enthält diese Korrekturen.

## Offene Schritte

1. Im autorisierten Testprojekt den Migrationsstand, die Freigabe der öffentlichen Funktionen, die private Ablage in `hw_ink` und die aktuelle Kontolöschung abgleichen. [Serverhinweise](../../supabase/README.md) und [wiederholbarer lokaler Test](../../supabase/tests/ink_vault.py). Der Abruf der Schriftstände setzt die neue Migration voraus.
2. Die Übernahme mit Gerätecode, die Trennung nach Kontowechsel, den Schlüsselbund, Rückwege aus E-Mails, die tatsächliche Kommunikation über HTTPS und die PDF-Ausgabe mit wiederhergestellter Schrift auf physischen Geräten prüfen. Den zweiten Gerätewechsel und die Kontolöschung mit synthetischen Testdaten wiederholen.
3. Erreichbare Kontoumgebung, Versand und öffentliche Datenschutzseite bereitstellen, dann den vorbereiteten Prüfzugang ausschließlich im dafür vorgesehenen geschützten Bereich von App Store Connect hinterlegen. [Apple zur Kontolöschung](https://developer.apple.com/support/offering-account-deletion-in-your-app/)

Der eigenständige Prüfstand wurde entfernt. Keine Produktionsmigration, keine externe Mail, kein Store-Upload, kein Git-Push und kein bezahlter API-Aufruf.
