# Supabase-Konten für Android, iPhone und iPad

**31.12.2026 · V07-047 · Lokal getestet.** Android und der Swift-Kontocode verwenden Supabase Auth. Die Apps können dasselbe Konto verwenden, wenn sie mit derselben freigegebenen Instanz verbunden sind. Die Android-Testversion ist an das lokale Labor gebunden. Der Apple-Quellcode enthält keine voreingestellte Instanz. Im verknüpften Supabase-Projekt wurde ausschließlich die Konfiguration lesend verglichen.

[Android-APK](../../release/accounts-14/HANDWRITING-Konten-14.apk) · [Test starten](../../release/accounts-14/INSTALLATION.md) · [Apple-Projekt als ZIP](../../release/ios-14/HANDWRITING-iOS-Konten-14.zip) · [Xcode-Einstellungen](../../ios/README.md) · [Paketprüfung](../test-results/Accounts_14/delivery.txt)

## Konten erstellen und verwalten

- **Anmeldung ist freiwillig.** Auf dem Startbildschirm oder unter **Mein Profil → Online-Konto** registrieren. E-Mail-Adresse und Passwort eingeben und den Hinweis zur Verarbeitung lesen. Den neuesten Link auf dem Gerät öffnen, auf dem die Anfrage begonnen wurde. Ohne erfolgte Bestätigung gibt die App keinen normalen Zugang frei.
- **Mein Konto** zeigt die bestätigte Adresse und den optionalen Online-Namen. Du kannst dein Passwort ändern, bei Verlust eine Rücksetzmail anfordern, eine neue Adresse in beiden Postfächern bestätigen und andere Geräte abmelden. Die lokale Anrede und der Kontoname sind getrennt. Beim Abmelden anderer Sitzungen können bereits ausgegebene Zugriffstoken noch eine Restlaufzeit haben. [Sitzungsbereiche bei Supabase](https://supabase.com/docs/guides/auth/signout)
- **Konto löschen** verlangt eine erneute Anmeldung und eine ausdrückliche Bestätigung. Der Dienst liest die Benutzer-ID aus der bestätigten Sitzung. Für die neu geprüfte Löschfunktion verlangt die Datenbank zusätzlich eine aktive Sitzung und einen frischen Anmeldenachweis. Konto, Sitzungen, Identitäten, Profil und Einstellungen werden entfernt. Eine reine Wiederherstellungssitzung berechtigt nicht zur Löschung. Ein bestehender Store-Vertrag ist getrennt zu kündigen. [Daten und Löschumfang](../AUTH_NIGHT_SHIFT/DATABASE_SETUP.md)
- **Dokumente und Schriften** bleiben lokal. Sie werden bei Registrierung, Kontowechsel und Löschung weder einem anderen Serverkonto zugewiesen noch hochgeladen oder automatisch entfernt. Wer dieselbe lokale Bibliothek auf dem Gerät öffnet, kann sie weiterhin sehen. Für getrennte Sammlungen getrennte Gerätekontexte verwenden.
- **Betreiberverwaltung** erfolgt im autorisierten [Supabase-Dashboard unter Authentication → Users](https://supabase.com/dashboard/project/rxdujzuesgdrbpaaztwu/auth/users). Dort lassen sich Identitäten und Bestätigungsstatus prüfen. Das App-Profil und die Einstellungen sind über die Auth-ID verknüpft. Für Supportfälle die Identität des Anfragenden zuerst prüfen. Niemals nach dem Passwort fragen. Administratorrechte bleiben beim Betreiber, im Client gibt es keine Ansicht fremder Konten. [Supabase-Benutzerverwaltung](https://supabase.com/docs/guides/auth/managing-user-data)

## Passwort- und Sitzungsschutz

[Supabase Auth](https://supabase.com/docs/guides/auth/password-security) speichert mit bcrypt und zufälligem Salt. Der [Labortest](../../supabase/tests/account_lifecycle.py) verwendete für zwei synthetische Konten dasselbe Zufallspasswort. PostgreSQL bestätigte über Ja/Nein-Abfragen zwei bcrypt-Einträge mit verschiedenen Salts. Gastrolle und angemeldete App-Rolle durften das Passwortfeld nicht lesen. Es wurden weder Passwörter noch Hashwerte ausgegeben.

Die Clients senden das eingegebene Passwort unverändert über HTTPS an Auth. Eigene Profil- oder Kontotabellen enthalten keine Passwortkopien. Bei neuen Passwörtern erzwingen die Apps mindestens acht Unicode-Codepunkte und höchstens [72 UTF-8-Bytes für bcrypt](https://pkg.go.dev/golang.org/x/crypto/bcrypt). Lange Eingaben werden abgelehnt. Die Anmeldung mit bestehenden kürzeren Passwörtern bleibt möglich. Beim regulären Wechsel senden die Passwort-Clients nach erneuter Anmeldung das aktuelle Passwort zusätzlich im dafür vorgesehenen Feld. Beim Reset gilt der bestätigte Rückweg.

Android schützt Sitzungen über den Keystore und blockiert die Bildschirmaufnahme des Dialogs bei belegten Passwortfeldern. Für iOS ist der [gerätegebundene Keychain-Zugriff bei entsperrtem Gerät](https://developer.apple.com/documentation/security/ksecattraccessiblewhenunlockedthisdeviceonly) umgesetzt. Die Antworten der Kontoschnittstelle werden in der Apple-App ohne dauerhaften HTTP-Cache oder Cookies verarbeitet. Der Client folgt bei Anmeldeanfragen keinen HTTP-Weiterleitungen.

Die Rückkehr aus einer E-Mail ist an die ursprüngliche Anfrage, das erwartete Ziel und die Adresse gebunden. Bei einem Wechsel muss die Benutzer-ID gleich bleiben. Der erste der beiden Links darf ausschließlich eine Aufforderung zum Öffnen des zweiten Postfachs auslösen. Der zweite erlaubt den [PKCE-Austausch](https://supabase.com/docs/guides/auth/sessions/pkce-flow). Ein bereits ausgetauschter Code wird nach Verbindungsverlust nicht wiederverwendet. Der Client prüft das vorläufige Ergebnis erneut beim Dienst. Benutzerdefinierte URL-Schemata besitzen keine verifizierte Domainzuordnung. Vor öffentlicher Nutzung nach Domainfreigabe [Android App Links und Apple Universal Links](https://supabase.com/docs/guides/auth/redirect-urls) einrichten und auf echten Geräten prüfen.

## Tatsächlich geprüft

| Umfang | Ergebnis und Grenze |
|---|---|
| [Lokaler Server](../test-results/Accounts_14/server-lifecycle.txt) | Echte Registrierung, SMTP an Mailpit, PKCE, Profil und Sprache, unterschiedliche Salts, RLS in beide Richtungen, keine Tarifeskalation, Widerruf, Rotation, Passwortwechsel und Löschung. Eine zusätzliche strenge Instanz wies falsche und fehlende Altpasswörter ab. |
| [Backend-Regressionen](../test-results/Accounts_14/server-regressions.txt) | 192 Deno-Tests und zehn gesonderte Löschfälle mit simuliertem Transport bestanden. |
| [Android](../test-results/Accounts_14/android.txt) | 294 Debug- und 285 Release-JVM-Tests, 36 Datenschutzprüfungen, 24 Auth-Tests am Emulator und vier Dialogtests in DE und EN. Passwortanzeige, Aufnahmeschutz und 72-Byte-Grenze geprüft. |
| [Android-APK 14](../test-results/Accounts_14/android-apk.txt) | Sechs weitere Ausführungen in DE und EN gegen das lokale Supabase mit echter E-Mail aus Mailpit. Registrierung, Bestätigung, Profil, erneute Anmeldung, Passwort-Reset, Passwortwechsel, beide Adressen und Löschung bestanden. Gleiche APK-Prüfsumme nach Installation. [Start, Prüfung und Stopp](../test-results/Accounts_14/launcher.txt) separat bestanden. |
| [Swift-Kern](../test-results/Accounts_14/swift-core.txt) | 31 portable XCTest-Fälle bestanden, darunter zehn zu Konten. 38 Swift-Dateien syntaktisch geprüft. |
| [Swift mit lokalem Supabase](../test-results/Accounts_14/swift-lifecycle.txt) | Registrierung, Profil nach Neustart des Kontodienstes, Adresswechsel mit beiden Links, Kennwortwechsel, eingeschränkte Rücksetzung, erneute Prüfung und Löschung bestanden. Unter Linux stellten Testadapter Transport, S256-Testpaare und Arbeitsspeicher bereit. Die echte Auth-, Mail- und Datenbankverarbeitung lief im Labor. |
| [Apple-Quellpaket](../test-results/Accounts_14/ios-ci.txt) | Elf lokale Prüfungen aus dem entpackten Archiv bestanden. Die Apple-Abnahme umfasst jetzt 42 vorgesehene Tests je Simulator. Xcode, CryptoKit, echter Schlüsselbund, Benutzeroberfläche und signierte Geräte-App sind auf diesem Windows-Rechner nicht abgenommen. |

Beim separaten Test des ersten Adresslinks lieferte GoTrue den Hinweis in Abfrage **und** Fragment, zusätzlich mit einem leeren Eintrag. Der erste Swift-Entwurf erkannte diesen Zwischenstand nicht. Die Korrektur wertet ausschließlich den Hinweis aus und gewährt damit keinen Zugriff. Die Wiederholung mit beiden echten Links bestand. Eine anfängliche Testannahme zur Sprache der Rücksetzmail wurde ebenfalls korrigiert. Nach dem Wechsel auf Englisch wird die englische Mail erwartet.

Der erste Swift-Lauf wurde für eine Transportdiagnose unterbrochen. Der lokale TLS-Dienst benötigt den Zertifikatsnamen localhost. Der Prüfadapter verbindet seitdem direkt über die IPv4-Schleife und prüft das Zertifikat weiterhin gegen localhost. Die Laborzahl betrug vor und nach den Tests 19 bereits vorhandene Identitäten. Alle neu erzeugten Testkonten wurden entfernt, Auth02 und die fünf Laborcontainer beendet. Keine externe E-Mail, kein Play- oder App-Store-Upload und keine Änderung an produktiven Diensten.

## Was vor einem echten Rollout fehlt

1. **Auth-Schutz abgleichen.** Der [lesende Konfigurationsvergleich](../test-results/Accounts_14/server-config.json) zeigt aktive Registrierung, Bestätigung und doppelte Adressbestätigung. Anonyme Anmeldung ist aus. Das Serverminimum liegt bei sechs Zeichen, `secure_password_change` ist aus. In einer freigegebenen Testumgebung mindestens acht Zeichen serverseitig setzen und sowohl den Schutz bei älteren Sitzungen als auch die gesonderte Pflicht zum aktuellen Passwort prüfen. Die Eingaberegel der App allein schützt andere Clients nicht. [Passwortkonfiguration](https://supabase.com/docs/guides/auth/password-security)
2. **Versand und Rückwege.** [Authentication → URL Configuration](https://supabase.com/dashboard/project/rxdujzuesgdrbpaaztwu/auth/url-configuration) enthält für die Hauptkennung bereits `/confirm` und `/reset`. `com.handscript.app.auth://callback/email` fehlt. Nur die exakten benötigten Pfade freigeben. Bei abweichender Bundle-ID das Schema entsprechend anpassen. Freigegebenen Absender, Domain und [eigenen SMTP-Dienst](https://supabase.com/docs/guides/auth/auth-smtp) einrichten und Zustellung samt manuellem Browserweg prüfen.
3. **Serverstand.** Im [letzten dokumentierten Betriebsvergleich](V07_KONTEN.md) fehlten sieben von neun Migrationen und der neue Löschhandler. Vor Änderungen den Iststand erneut abgleichen. Die [Reihenfolge mit Sicherung und Rückfall](../AUTH_NIGHT_SHIFT/PRODUCTION_DEPLOYMENT.md) zunächst getrennt erproben. Aufsichts- und Administrationsfunktionen bleiben serverseitig. [Produktionscheck](https://supabase.com/docs/guides/deployment/going-into-prod)
4. **Clients aktivieren.** Android benötigt `HW_AUTH=true`, `SUPABASE_URL` und `SUPABASE_PUBLISHABLE_KEY` oder einen bestehenden öffentlichen `SUPABASE_ANON_KEY`. Bei Apple die [drei Build-Einstellungen](../../ios/README.md) verwenden. Der Apple-Release mit Konten verlangt eine HTTPS-Datenschutzseite. In die Clients gehören nur [öffentliche Projektschlüssel](https://supabase.com/docs/guides/getting-started/api-keys). Die Labor-APK bleibt auf diesen Rechner beschränkt.
5. **Google Play.** Für Konten verlangt Google die Löschung in der App und einen funktionierenden externen Weg, der auch nach Deinstallation nutzbar ist. Der [zweisprachige Entwurf und sein Generator](../AUTH_NIGHT_SHIFT/reports/deletion/README.md) benötigen Betreiber, Kontakt, Fristen, Veröffentlichung und einen Test ohne App. Den geprüften Link in der Play Console hinterlegen. Datensicherheit, SDKs und Datenschutzhinweise mit dem konkreten Paket abgleichen. [Kontolöschung bei Google Play](https://support.google.com/googleplay/android-developer/answer/13327111?hl=de) · [Nutzerdaten](https://support.google.com/googleplay/android-developer/answer/10144311?hl=de)
6. **Apple.** Die E-Mail-Fassung hat freiwilligen Zugang und bietet die [Löschung im Konto](https://developer.apple.com/support/offering-account-deletion-in-your-app/) an. Sie nutzt einen eigenen E-Mail-Zugang mit Supabase als Backend. Ein späterer sozialer Anmeldedienst erfordert eine neue Prüfung von [Abschnitt 4.8 und 5.1.1 der App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/). Die Build-Phase wählt ein lokales oder ein kontobezogenes Datenschutzmanifest. E-Mail, optionaler Name und Benutzer-ID sind bei aktivem Konto als verknüpfte Funktionsdaten deklariert. Alle weiteren tatsächlichen Verarbeitungen mit [App Store Connect](https://developer.apple.com/app-store/app-privacy-details/) und der veröffentlichten Datenschutzerklärung abgleichen. Das Manifest allein ist keine Store-Freigabe.

## Wiederholen

[Android-Anleitung](../../release/accounts-14/INSTALLATION.md) auf dem vorbereiteten Rechner befolgen. Für die Server- und Swift-Reihe werden nur die gestarteten Dienste benötigt. Der Swift-Test verwendet das lokale Docker-Image `swift:6.0.3-noble` mit deaktiviertem Containernetz. Der Testadapter spricht nur mit der Laborbrücke und Mailpit.

~~~powershell
Set-Location C:\handwriting
$env:AUTH02_HOME = 'C:\hw-auth02'
$env:HW_AUTH02_LAB = 'C:\hw-auth02\lab'
$preview = '.\release\accounts-14\preview.ps1'
& $preview start
python -B supabase/tests/account_lifecycle.py
python -B PROJECT_MANAGEMENT/verification/accounts/swift/verify.py
python -B ios/Scripts/test_ci.py
& $preview stop
~~~

[Stand der Betreiberentscheidungen](../AUTH_NIGHT_SHIFT/MOUDY_TODO.md) · [Serverdokumentation](../../supabase/README.md) · [Prüfsummen Android](../../release/accounts-14/SHA256SUMS.txt) · [Prüfsumme iOS](../../release/ios-14/SHA256SUMS.txt)
