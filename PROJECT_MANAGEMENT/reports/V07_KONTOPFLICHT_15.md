# Kontopflicht in HANDWRITING

**31.12.2026 · V07-048 · Lokaler Prüfstand 15**

Ein bestätigtes Supabase-Konto ist Voraussetzung für die gesamte App, einschließlich lokal erzeugter PDFs. Die frühere Wahl „Ohne Anmeldung starten“ entfällt. Alte Vorschauen und bereits exportierte Dateien bleiben unverändert. Es gab weder eine Veröffentlichung noch eine Änderung der Produktionsumgebung.

[Android-APK](../../release/accounts-15/HANDWRITING-Konten-15.apk) · [Android mit dem lokalen Kontodienst starten](../../release/accounts-15/INSTALLATION.md) · [Apple-Quellpaket](../../release/ios-15/HANDWRITING-iOS-Konten-15.zip) · [Xcode konfigurieren](../../ios/README.md) · [Website-ZIP](../../HANDWRITING-Website-15.zip)

Die beiden Android-Startbildschirme sind auf [Deutsch](../test-results/Accounts_15/android-de.png) und [Englisch](../test-results/Accounts_15/android-en.png) dokumentiert.

## Verhalten der App

| Situation | Ergebnis |
|---|---|
| Keine Anmeldung oder ausstehende Bestätigung | Nur Kontozugang, Registrierung, Wiederherstellung sowie Sprache, Datenschutz und rechtliche Hinweise. Keine Bibliothek, Beispiele, Vorlagen, Aufgaben oder Dokumente. |
| Kontodienst nicht eingerichtet | Die App zeigt den Grund und bleibt gesperrt. |
| Neuer App-Prozess mit gespeicherter Sitzung | Die App prüft die Identität online. Eine ausstehende Änderung der E-Mail-Adresse oder eine alte Einstellung zum Überspringen der Begrüßung öffnet das Studio nicht. |
| Bestätigtes Konto | Studio und Bibliothek öffnen sich. Anmelden ist einmal pro Sitzung erforderlich. Ein eigener Login vor jeder PDF entfällt. |
| Datei vor der Anmeldung geteilt | Keine automatische Übergabe an das nächste angemeldete Konto. Die Datei nach der Anmeldung erneut öffnen oder teilen. |
| Passwort vergessen | Nur die Rücksetzung ist möglich. Nach dem Setzen eines neuen Passworts erneut anmelden. |
| Abmeldung, bestätigte Kontolöschung oder abgelehnte Sitzung | Studio und laufende Freigaben werden gesperrt. Auch eine spätere Anmeldung mit demselben Konto reaktiviert alte Exportvorgänge nicht. |
| Netzausfall während einer geprüften Sitzung | Nutzung längstens bis zum Ablauf des zuletzt geprüften Zugriffstokens. Danach muss die App die Sitzung erfolgreich erneuern oder eine neue Anmeldung prüfen. |

Ein **Widerruf auf einem anderen Gerät** kann erst bei einer erneuten Prüfung oder beim Ablauf des Zugriffstokens wirksam werden. Das entspricht dem [Sitzungsmodell von Supabase](https://supabase.com/docs/guides/auth/sessions). Die lokale PDF-Erstellung benötigt eine gültige Sitzung. Die App sendet dafür keine Dokumente oder Schriftproben an den Kontodienst. Daten, die bereits an externe Apps oder Dateianbieter übergeben wurden, können außerhalb der App bestehen bleiben. Auch ein bereits begonnener externer Schreibvorgang kann eine Teilkopie hinterlassen.

**Geteilte Geräte** · Die lokale Bibliothek bleibt erhalten. Jedes bestätigte Konto im selben Geräteprofil kann sie nach der Anmeldung sehen. Es gibt keine automatische Cloud-Übernahme und keine getrennten lokalen Bibliotheken pro Konto. Kontolöschung entfernt die zugehörigen Serverdaten. Lokale Dokumente und Handschriften werden dabei nicht gelöscht.

## Technische Umsetzung

- **Android** öffnet [MainActivity](../../android/app/src/main/java/com/handscript/app/MainActivity.kt) erst nach Freigabe durch [AuthRepository](../../android/app/src/main/java/com/handscript/app/auth/AuthRepository.kt) für die Arbeit im Studio. Das [Studio](../../android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt) gehört zur konkreten Anmeldung. Die App prüft die Freigabe bei importierten Dateien, bei der PDF-Erstellung und während der Ausgabe. Alte Dateidialoge dürfen keine neue Sitzung verwenden.
- **iOS und iPadOS** erzeugen [Studio und Bibliothek](../../ios/Handwriting/HandwritingApp.swift) erst nach erfolgreicher Prüfung durch den [Kontodienst](../../ios/Handwriting/Core/AccountService.swift). Die nicht gespeicherte Freigabe wird auch bei Bibliothekszugriffen, Beispielen, Schriftvorlagen, Rendern, Speichern und Teilen geprüft. Die Sitzungsdaten bleiben im gerätegebundenen Schlüsselbund. Die Testanmeldung mit simulierten Antworten ist nur im Testziel enthalten.
- Supabase Auth übernimmt das Passwort-Hashing mit Salt. Der [frühere Kontotest 14](V07_SUPABASE_14.md) dokumentiert den separaten Nachweis der bcrypt-Speicherung, die Zugriffskontrollen, den Löschdienst und die externe Konfigurationsprüfung. Die Freiwilligkeit der Anmeldung im damaligen Bericht ist ab Stand 15 aufgehoben.

## Abnahme

| Bereich | Ergebnis |
|---|---|
| [Android](../test-results/Accounts_15/android.txt) | 295 Debug- und 286 Release-JVM-Tests bestanden. 58 Instrumentierungstests bestanden, darunter 29 Authentifizierungs- und fünf Oberflächentests sowie je vier Navigationstests mit eigenem bestätigtem Konto in DE und EN. 36 Datenschutzprüfungen bestanden. Auch die Auswahl über den Android-Dateidialog nach der E-Mail-Bestätigung gelang auf Deutsch und Englisch. Der unkonfigurierte Build blieb in DE und EN gesperrt. |
| [APK 15](../test-results/Accounts_15/android-apk.txt) | Im Android-Emulator Auth02 mit lokalem Supabase bestanden je drei Formularabläufe und zwei Zugriffsprüfungen in DE und EN. Prüfung des PDF-Dateikopfs nach erfolgreichem Export einer Beispielseite. Ein alter Speicherdialog konnte die Datei nach Abmeldung und erneuter Anmeldung nicht überschreiben. |
| [Swift-Kern](../test-results/Accounts_15/swift-core.txt) | 37 Tests unter Linux bestanden, darunter 16 für die Kontoabläufe. Geprüft sind u. a. Kaltstart ohne Netz, Zeitablauf ohne weiteren Aufruf, abgelehnte Identität, Wiederherstellung, Löschung und alte Bibliothekszugriffe nach erneuter Anmeldung. |
| [Swift mit lokalem Supabase](../test-results/Accounts_15/swift-lifecycle.txt) | Echte Registrierung und Bestätigung über Mailpit, Adresswechsel mit Bestätigung in beiden Postfächern, Passwortwechsel, Reset, Neuanmeldung und Löschung. Getrennte Freigaben für aufeinanderfolgende Anmeldungen. Linux-Testadapter für Transport, PKCE-Prüfwerte und Speicherung. Temporäres Konto entfernt. |
| [Apple-Quellpaket](../test-results/Accounts_15/ios-ci.txt) | Elf Prüfungen aus dem entpackten ZIP bestanden. Projekt und beide Datenschutzmanifeste geprüft. In Xcode sind 49 Tests je Simulator vorgesehen, einschließlich gesperrter PDF-Erzeugung und Start ohne Konfiguration. |
| [Website und Store-Texte](../test-results/Accounts_15/website-checks.txt) | DE und EN, je 24 Ansichten im Projekt und im ZIP, zehn Hilfeseiten und beide Play-Texte geprüft. Die separate Browserdemo gibt PNG aus. Verlinkte Beispiel-PDFs sind bereits erzeugte Referenzdateien. |
| [Lieferprüfung](../test-results/Accounts_15/delivery.txt) | Paketintegrität, Prüfsummen, Quellabgleich und Suche nach auffälligen Schlüssel- und Tokenmustern. |

Alle für diese Läufe erstellten Identitäten wurden entfernt. Die 19 bereits vorhandenen Laboridentitäten blieben bestehen. Der temporäre Emulator und die Labordienste sind beendet. Die Test-App wurde über die echte Mailweiterleitung automatisiert aufgerufen. Die Auswahl der App aus einem externen Mailprogramm ist noch auf Geräten zu prüfen.

## Vor einer Freigabe

1. **Apple-Gerätetest** · Xcode und das Apple-SDK sind auf diesem Windows-Rechner nicht verfügbar. Auf dem Mac den gesperrten Build im Simulator prüfen, dann mit genehmigter Testinstanz Registrierung, Mailrückkehr, Schlüsselbund, PDFKit, Teilen, Abmeldung und erneutes Öffnen auf iPhone und iPad abnehmen. Das ZIP enthält die Projektquellen. Für die Installation ist ein signierter Build nötig.
2. **Apple Review** · [Richtlinie 5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) sieht eine Nutzung ohne Anmeldung vor, wenn wesentliche kontobasierte Funktionen fehlen. Die Apple-Fassung verarbeitet Dokumente lokal. Die gewünschte Kontopflicht ist daher ein konkretes Prüfungsrisiko. Vor Einreichung die tatsächlich kontoabhängigen Funktionen bewerten und einen funktionsfähigen Prüfzugang bereitstellen.
3. **Google Play** · [App-Zugriff](https://support.google.com/googleplay/android-developer/answer/9859455?hl=de) für die Prüfung einrichten. Zusätzlich zur Löschung in der App ist der [externe Löschweg](https://support.google.com/googleplay/android-developer/answer/13327111?hl=de) erforderlich. Der [Entwurf](../release/privacy/de/Loeschung.md) ist noch nicht veröffentlicht. Angaben zu Datensicherheit und Datenschutz vor der Einreichung abschließen.
4. **Betrieb** · Die APK nutzt das isolierte Labor auf dem vorbereiteten PC. Eine Anmeldung gegen die Produktionsumgebung wurde nicht getestet. Externer Mailversand, Freigaben für Domain, Rückleitungen, Migrationen und Löschdienst bleiben gemäß [Serverstand](../../supabase/README.md) offen. Google-Login ist in dieser Test-APK deaktiviert. Kein API-Budget verbraucht, keine externen E-Mails und kein Git-Push.

[Prüfsummen Android](../../release/accounts-15/SHA256SUMS.txt) · [Prüfsumme iOS](../../release/ios-15/SHA256SUMS.txt) · [Nächste Schritte](../MOUDY_TODO.md)
