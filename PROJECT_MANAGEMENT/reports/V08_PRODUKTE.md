# V8 · Play-Produkte und serverseitige Tarifprüfung

30.12.2026 · Lokal geprüft, beide Tarifumgebungen sind deaktiviert. Die Testdatenbank wurde nach der Prüfung verworfen. Keine Play-Einrichtung, keine Zahlung, kein Versand eines Kaufbelegs und keine Veröffentlichung. Die Angaben ersetzen die offenen Implementierungshinweise aus [Publisher](V08_PUBLISHER.md) und [RTDN](V08_RTDN.md). Die Entscheidung über Preise, Regionen und Tarifgrenzen bleibt beim Betreiber.

## Tarifvorschlag

| Merkmal | Free | Pro |
|---|---|---|
| Preisannahme | 0 € | 4,99 € monatlich, optional 39,99 € jährlich |
| Profile, lokale PDF-Umwandlungen im Monat | 1, 5 | 5, unbegrenzt |
| KI-Aufgabenseiten je UTC-Kalendermonat | 5 | 150 |
| Papier und Tinte | je 2 | alle |
| Erweiterte Stile | aus | an |
| PDF-Export, Werbung | möglich, keine Werbung | möglich, keine Werbung |

Die [Tarifdatei](../research/monetization/plan.json) steuert die Wirtschaftlichkeitsrechnung. Die [lokale SQL-Migration](../../supabase/migrations/20261230010000_play_access.sql) enthält konfigurierbare Tarifgrenzen und zwei ausgeschaltete Umgebungen. Der [Vertragstest](../../supabase/tests/play_access.cjs) gleicht beide Antworten mit der Tarifdatei ab. Preise kommen später aus regionalen Play-Produktdaten. Es werden keine Preise durch die App garantiert. Der [Kostenvergleich](V08_MONETARISIERUNG.md) spricht für eine erste Abnahme nur des Monatstarifs. Im dortigen Volllastszenario kann das Jahresangebot bei 5 % zahlenden Personen bereits vor Supportkosten Verlust bringen. Die 150 Seiten sind ein Höchstwert je Konto. Das bestehende globale Tages- und Monatsbudget kann deutlich früher sperren und muss vor einer verbindlichen Zusage überprüft werden.

Die Android-Testvariante kann diese Rechte abfragen. Die eigentliche App darf weiter ohne Konto lokal arbeiten. Die Vorschau schränkt vorhandene lokale Profile, Dokumente, Export und Stilauswahl nicht nach Tarif ein. Die spätere Durchsetzung der lokalen Grenzen, insbesondere bei Offline-Nutzung und Gerätewechsel, ist nicht Teil einer erteilten Produktfreigabe. Ein Downgrade darf bestehende Dateien nicht löschen. Der Debug-Build ist `com.handscript.app.debug`. Er enthält [Billing 9.2.1](https://developer.android.com/google/play/billing/release-notes) vom 08.12.2026. Google unterstützt Version 9 laut [Fristen](https://developer.android.com/google/play/billing/deprecation-faq) für neue Apps und Updates regulär bis 31.08.2028. Der Release-Build enthält weiterhin kein Billing. Die Android-Prüfung einer Serverantwort ersetzt keine serverseitige Leistungsprüfung.

## Produkte in der Play Console vorbereiten

Die folgenden Schritte sind für die spätere Freigabe vorgesehen. Das Paket `com.handscript.app` muss unter dem vorgesehenen Entwicklerkonto mit Zahlungsprofil, App-Signatur und Testzugriff vorbereitet sein. Kein Produkt für Free, kein Einmalkauf, keine kostenlose Probephase und keine externen Zahlungslinks vorgesehen.

| Angebot | Produkt-ID aus Android | Vorgesehene Basisplan-ID | Laufzeit | Entscheidung |
|---|---|---|---|---|
| HANDWRITING Pro Monat | `handscript_premium_monthly` | `monthly` | automatisch, ein Monat, `P1M` | erster Testkandidat |
| HANDWRITING Pro Jahr | `handscript_premium_yearly` | `yearly` | automatisch, ein Jahr, `P1Y` | optional, vorerst deaktiviert |

1. [Play Console](https://play.google.com/console/) öffnen, die App wählen und unter „Mit Google Play monetarisieren“ → „Produkte“ → „Abos“ ein Abo erstellen. Vor dem Speichern die Produktkennung exakt mit [SubscriptionManager](../../android/app/src/debug/java/com/handscript/app/billing/SubscriptionManager.kt) vergleichen. DE/EN-Anzeigenamen und tatsächliche Leistungen eintragen. Der Jahresplan braucht eine eigene Betreiberentscheidung. Produkt- und aktivierte Basisplan-Kennungen sind dauerhafte Entscheidungen. Siehe [Google-Anleitung](https://support.google.com/googleplay/android-developer/answer/140504).
2. Im Abo „Basisplan hinzufügen“ auswählen. Die jeweilige ID und die automatische Verlängerung gemäß Tabelle wählen. Zunächst kein zusätzliches Angebot. Für die spätere Lizenzprüfung eine explizite Testregion und die vom Betreiber freigegebenen regionalen Preise eintragen. Steuerbehandlung, Kulanzzeit, Zahlungssperre, Wiederanmeldung und Verfügbarkeit je Region prüfen. Keine Sonderangebote, Prepaid-Pläne, Add-ons, parallelen Doppelabos oder Planwechsel starten. Die vorhandene Prüfung blockiert unter anderem verknüpfte Vorgänger und mehrere Positionen. Vor Freigabe eines zweiten Produkts Doppelabschluss und Wechsel mit Abrechnungskorrektur absichern.
3. In einem getrennten [Cloud-Projekt](https://console.cloud.google.com/apis/library/androidpublisher.googleapis.com) die Google Play Android Developer API und ein ausschließlich dafür verwendetes Dienstkonto vorbereiten. In Play „Nutzer und Berechtigungen“ dieses Dienstkonto auf die benötigte App begrenzen und die in der [Publisher-Dokumentation](https://developers.google.com/android-publisher/getting_started) genannten Rechte für Finanzdaten und Verwaltung von Bestellungen und Abos prüfen. Einer normalen App-Sitzung nie Dienstrechte geben.
4. Eine signierte Testvariante mit dem richtigen Paket und Billing-Library vorbereiten. Die App muss vor Kaufbeginn über `play-verify` die Aktion `account` aufrufen, die gelieferte UUID als `setObfuscatedAccountId` setzen und ein aktuelles Play-Angebot verwenden. Der vorhandene Debug-Code bereitet Parameter vor. Er startet keine Zahlung. Für den Testtrack erst nach eigener Freigabe die Kaufoberfläche und die tatsächliche Auslieferung für Nutzer freigeben. [Lizenztester und Testtrack](https://developer.android.com/google/play/billing/test) getrennt einrichten. Ein Testtrack allein macht einen Kauf nicht kostenlos. Nur bestätigte Lizenztester mit Testzahlmittel verwenden.
5. Die beiden Play-Listen im abgeschotteten Testziel anhand der Tabelle abgleichen. Je Produkt und Basisplan genau eine Zeile in `play_offers` mit `environment=license-test`, `product`, `base_plan` und zunächst `enabled=false`. Keine Testangebote in `production` kopieren. Erst nach Freigabe des Testfalls das jeweilige Angebot und `play_plans.enabled` für diese eine Umgebung aktivieren. Vor Freigabe den getrennten [Migrationsplan](V07_DEPLOYMENT.md) prüfen.

## Serverkonfiguration

| Name | Bedeutung |
|---|---|
| `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY` | Supabase-Laufzeitparameter im getrennten Testprojekt. Android erhält nur öffentliche URL und Publishable Key. |
| `PLAY_SERVICE_ACCOUNT_JSON` | Nur im geschützten Serverzugang. Google-Dienstkonto mit OAuth-Ziel `https://oauth2.googleapis.com/token`. Der Code verlangt den Scope `https://www.googleapis.com/auth/androidpublisher`. Rotation und Löschweg festlegen. |
| `PLAY_ENVIRONMENT` | `license-test` für isolierte Testkäufe. `production` ausschließlich nach eigener Produktionsfreigabe. Die Anbieterantwort muss zum Testmerkmal passen. |
| `PLAY_PLAN_ENVIRONMENT` | Standard leer. Tarifabfrage und automatische Auslieferung sind aus. Bei Freigabe exakt dieselbe Umgebung wie `PLAY_ENVIRONMENT` in `ai-solve` und `play-verify` verwenden. Bei abweichender Einstellung ist der Dienst nicht freizugeben. |
| `PLAY_PUSH_SUBSCRIPTION` | Vollständiger Name des getrennten Push-Abos im Format `projects/<GCP-Projekt>/subscriptions/<Push-Abo>`. |
| `PLAY_PUSH_SERVICE_ACCOUNT` | Adresse des eigenen Dienstkontos für signierte Pub/Sub-Zustellung, getrennt vom Publisher-Zugang. |
| Publisher-App | `com.handscript.app`, feste URL für [subscriptionsv2.get](https://developers.google.com/android-publisher/api-ref/rest/v3/purchases.subscriptionsv2/get). |
| Push-Ziel und Zielgruppe | Jeweils `https://<Supabase-Projektreferenz>.supabase.co/functions/v1/play-rtdn` im isolierten Ziel. |

Nur falls später autorisiert, Google Cloud → Pub/Sub → Themen → eigenes Testthema erstellen. Der Google-Play-Systemidentität `google-play-developer-notifications@system.gserviceaccount.com` auf diesem Thema ausschließlich die Herausgeberrolle erteilen. In Play den vollständigen Themennamen `projects/<GCP-Projekt>/topics/<Thema>` hinterlegen. [Einrichtung](https://developer.android.com/google/play/billing/getting-ready). Ein verpacktes Push-Abo, eigene Push-Identität, begrenzte Wiederholungen und überwachte Warteschlange für dauerhaft fehlgeschlagene Nachrichten einrichten. Für Pub/Sub die notwendigen Rechte zur Tokenausstellung und zum Verknüpfen der Dienstidentität nach [Google-Anleitung](https://docs.cloud.google.com/pubsub/docs/authenticate-push-subscriptions) vergeben. Wegen der Drittidentität benötigt ausschließlich der spätere Webhook eine eigenständige Google-Authentisierung vor dem Datenzugriff. Für alle Android-Funktionen bleibt die Supabase-JWT-Prüfung aktiv. Vor jeder Freigabe zuerst die Ablehnung ungültiger Signaturen und fremder Absender belegen. Testnachricht im Play-Dashboard kontrollieren.

## Technische Abnahme

- [Kauf und Wiederherstellung](../../supabase/functions/play-verify/handler.ts) erfordern dieselbe Prüfung. Der Server erhält den Beleg nach bestätigter Anmeldung, ermittelt den Eigentümer über Auth und prüft das Abo aktuell beim Publisher. Er speichert eine eindeutige Bindung über den Fingerabdruck. Der Client kann keine Rolle oder Zahlungsdaten behaupten. Jede Abfrage `{"action":"entitlement"}` leitet die aktuell gültigen Rechte neu ab.
- Die neue Auslieferung erfordert einen freigegebenen Tarif, eine passende aktive Bindung, eine höchstens 30 Sekunden alte Prüfung und eine gültige Laufzeit. Zuerst wird die Leistung in `play_delivery` dauerhaft bereitgestellt. Danach reserviert der Server den Bestätigungsversuch für 45 Sekunden, führt die [Bestätigung](https://developer.android.com/google/play/billing/integrate) nur bei ausstehendem Status aus und fragt Google erneut ab. Eine bereits bestätigte Verlängerung braucht keine zweite Bestätigung. Bei unklarem Ausgang keine optimistische Erfolgsmeldung. Vorläufige Rechte laufen spätestens 24 Stunden nach erster Bereitstellung aus. Eine Wiederherstellung verlängert diese Frist nicht. Eine frische Prüfung bleibt mindestens alle 24 Stunden erforderlich. Für einen zuverlässigen automatischen Wiederanlauf fehlt noch eine gesicherte Quelle des Rohbelegs. Die Datenbank speichert bewusst nur den Fingerabdruck.
- [Abozustände](https://developer.android.com/google/play/billing/lifecycle/subscriptions) werden nach bestätigtem Stand behandelt. Während Kulanz bleibt der Zugang bis zum aktualisierten Ablauf erhalten. Kündigung wahrt die bezahlte Zeit. Abgelaufene, ausgesetzte, pausierte oder noch nicht bezahlte Käufe ergeben keinen aktiven Zugang. Eine aktuelle Bestätigung kann nach Zahlung wiederherstellen. Ein bindender Widerruf bleibt gesperrt. Eine fehlende Android-Kaufliste oder ein Netzfehler beweist keinen Widerruf.
- [Echtzeitmeldungen](../../supabase/functions/play-rtdn/handler.ts) sind Hinweise. Der [Signaturprüfer](../../supabase/functions/play-rtdn/identity.ts) verwendet den festen [Google-Schlüsseldienst](https://developers.google.com/identity/openid-connect/openid-connect) und verifiziert RS256. Aussteller, Zeit, bestätigte Dienstadresse, Zielgruppe, Paket und Abo müssen passen. Bestätigte Stornomeldungen für Abos lösen ebenfalls einen neuen Abruf aus. Eine Erstattung für eine ältere Verlängerung darf nicht allein aufgrund der Meldung eine aktuelle Laufzeit beenden. [Nachrichtentypen](https://developer.android.com/google/play/billing/rtdn-reference). Unbekannte oder nicht unterstützte Fälle erfordern kontrollierte Nachbearbeitung. Die [Datenbank](../../supabase/migrations/20261230020000_play_notifications.sql) reserviert bereits gebundene Käufe über eine Prüffrist, bestätigt nur aktuelle Ergebnisse und verwirft Wiederholungen. Ein Erstkauf kann nie allein durch eine Meldung entstehen. Hash, Belegfingerabdruck und technische Zeitangaben werden bei Kontolöschung entfernt. Eine Bereinigung älter als sieben Tage erfolgt beim nächsten Eingang oder über `play_notice_prune`. Ein unabhängiger täglicher Zeitplan fehlt noch.
- Die serverseitige Seitengrenze zählt die tatsächlich validierten Aufgabenblätter. Besitzer, laufende Reservierungen, verbleibende Seiten, Einmalkennung und sämtliche bisherigen Kostengrenzen werden unter derselben Transaktionssperre geprüft. Abgeschlossene Seiten zählen im UTC-Kalendermonat, neue Reservierungen sperren die Seiten vorläufig für bis zu 15 Minuten. Unvollständige Lösungen verbrauchen nach bestätigtem Fehlschlag keine Tarifseiten. Unklare Anbieterkosten bleiben konservativ gebunden. Bei Wechsel zwischen Free und Pro bleiben bereits verwendete Seiten erhalten. Alte Clients ohne Auftragsschlüssel durchlaufen im aktivierten Plan ebenfalls die Seitenprüfung.

## Prüfnachweise

Im zentralen Debug-Lauf vom 30.12.2026 um 00:57 MEZ bestanden alle **neun [Android-JVM-Fälle](../../android/app/src/testDebug/java/com/handscript/app/billing/PlayVerificationTest.kt)**. Der Gradle-Bericht `android/app/build/test-results/testDebugUnitTest/TEST-com.handscript.app.billing.PlayVerificationTest.xml` meldete neun Tests ohne Fehler, Auslassungen oder Abbrüche. Die beiden neuen Fälle prüfen die Grenzwerte für Profile und lokale Umwandlungen, Papier, Tinte und erweiterte Stile sowie die Ablehnung widersprüchlicher Antworten, Verbindungsfehler und Kontowechsel. Der Transport beantwortet alle Anfragen im Speicher. Die Tarifabfrage und die daraus abgeleiteten Entscheidungen sind ein Baustein im [Debug-Code](../../android/app/src/debug/java/com/handscript/app/billing/PlayVerification.kt). Der alltägliche Editor und die Release-App wenden diese Einschränkungen noch nicht an.

Am 30.12. bestanden **192 Deno-Tests** im gemeinsamen Backend-Lauf, sieben zusätzliche Löschszenarien, zwölf Mailvorlagen, fünf Node-Prüfungen mit PGlite und 14 Python-Tests der Tarifrechnung. Vier Funktions-Einstiege bestanden die Typprüfung. Der [PostgreSQL-Test](../../supabase/tests/concurrent_v7.py) lud alle sieben Migrationen und blockierte in vier getrennten Runden jeweils 16 echte Verbindungen. Bei 16 unterschiedlichen Kennungen desselben Kontos gab es eine einzige Reservierung über fünf Seiten. Danach blieben null Seiten und 400.132 Mikro-USD gebunden.

[Publisher-Tests](../../supabase/tests/play_publisher.test.ts) erzeugten nur temporäre Testschlüssel im Speicher. Selbst signierte Testanfragen, falsche Signatur, falsche Zielgruppe, fremdes Dienstkonto, Wiederholung und Storno wurden ohne Netz geprüft. Der [Tariftest](../../supabase/tests/play_access.cjs) prüfte die geschützten Tabellen, fehlende Bereitstellung, Sperrfristen, Kontentrennung, Freigabe vor Bestätigung, Monatswechsel, 5/150 Seiten, Deaktivierung und Löschkaskaden. [Handler-Tests](../../supabase/tests/access_v78.test.ts) bestätigten den Seitenzähler und die fehlende Ausgabe sensibler Fehlerdetails.

```powershell
Set-Location C:\handwriting
deno test --cached-only --no-lock supabase/tests
node supabase/tests/play_binding.cjs
node supabase/tests/play_publisher.cjs
node supabase/tests/play_access.cjs
python -B supabase/tests/concurrent_v7.py
Push-Location PROJECT_MANAGEMENT/research/monetization
python -B -m unittest -v
Pop-Location
```

Offen bleiben insbesondere echte Lizenztests beider Laufzeiten, die Android-Verbindung des aktiven Tarifs an die Leistung, Wiederherstellung nach Prozessende, bestätigte Rückerstattungen und Planwechsel, Prüfung externer Log- und Aufbewahrungsregeln, der automatische Wiederanlauf sowie echte Pub/Sub-Zustellung. Es wurden weder Produkte angelegt noch Preise verbindlich festgelegt.
