# V8 · Google Play im Backend prüfen

**Nachtrag vom 30.12.2026** · [Produkte und neue Tarifprüfung](V08_PRODUKTE.md). Die bisher offene Auslieferung, die exklusive Bestätigungssperre, die serverseitigen Seitenrechte und die Verarbeitung der Echtzeitmeldungen sind inzwischen lokal umgesetzt. Beide Umgebungen starten deaktiviert. Die nachfolgenden Ausführungen dokumentieren den vorherigen Stand.

Stand 29.12.2026 · V08-027 lokal umgesetzt und geprüft, V08-025, V08-026, V08-028 bis V08-037 teilweise abgedeckt. Es gibt noch keine Play-Einrichtung. Die Funktion ist nicht bereitgestellt. Kein Angebot wurde aktiviert und kein Kauf, keine externe API-Anfrage, keine Servermigration und keine Schlüsselkonfiguration wurden ausgeführt.

## Ablauf

Die vorhandene [Publisher-Abfrage](../../supabase/functions/_shared/play_subscription.ts) enthielt bereits den festen HTTPS-Pfad für `com.handscript.app`. Bisher waren nur injizierte Aufrufer getestet. [play-verify](../../supabase/functions/play-verify/index.ts) verbindet jetzt echten HTTP-Transport, Nutzerprüfung, serverseitiges OAuth, Produktkatalog und [atomare Kaufzuordnung](../../supabase/functions/_shared/play_binding.ts). Die lokale Abnahme ersetzt alle HTTP-Gegenstellen im Speicher.

Der [Handler](../../supabase/functions/play-verify/handler.ts) akzeptiert POST mit JSON und dem Bearer der angemeldeten Sitzung. Die [serverseitige Nutzerprüfung](https://supabase.com/docs/reference/javascript/auth-getuser) gegen `/auth/v1/user` erfordert ein bestätigtes, nicht anonymes Konto. Nur dessen ID geht in die internen RPCs ein. Umgebung und Anbieterzugang stammen aus der Prozesskonfiguration. Der Kaufbeleg geht ausschließlich zum festgelegten Google-Pfad. Postgres erhält einen SHA-256-Fingerabdruck. Anwendungscode protokolliert weder Beleg noch Ziel-URL, Bestellnummer oder Anmeldedaten.

| Aktion | Verwendung | Erfolgsantwort |
| --- | --- | --- |
| `{"action":"account"}` | Vor einem Checkout die undurchsichtige ID beziehen und mit `setObfuscatedAccountId` setzen | `accountId` |
| `{"action":"verify","purchaseToken":"…"}` | Gekauften oder wiederhergestellten Beleg bei Google aktuell prüfen | `recorded: true` und `acknowledgementPending` nach bestätigter Speicherung |

Die Antworten enthalten keine Premiumzusage. Fremde Felder und zu große Eingaben führen zu 400, fehlende oder ungültige Sitzungen zu 401. Nicht zuordenbare Belege ergeben 409, zu viele Versuche 429. Fehlende Konfiguration, leerer Katalog, ungültige Anbieterantwort oder unbestätigte Speicherung ergeben 503. Ein abgebrochener Gesamtvorgang ergibt 504. Bei ungewissem Transportstatus muss eine erneute Prüfung den Zustand klären. Der Server leitet daraus keinen Widerruf ab.

[OAuth](../../supabase/functions/_shared/play_publisher.ts) nutzt den [Dienstkontoablauf von Google](https://developers.google.com/identity/protocols/oauth2/service-account) mit RS256, fünf Minuten gültiger Assertion, festem Ziel und nur dem Publisher-Scope. Der Zugriffstoken bleibt bis höchstens 60 Sekunden vor Ablauf im Arbeitsspeicher. Eine Ablehnung mit 401 verwirft den Cache. Die Funktion ruft [purchases.subscriptionsv2.get](https://developers.google.com/android-publisher/api-ref/rest/v3/purchases.subscriptionsv2/get) bei jeder Prüfung neu auf. Die [Aboantwort](https://developers.google.com/android-publisher/api-ref/rest/v3/purchases.subscriptionsv2) muss zur Konto-ID, Umgebung, einem freigegebenen Produkt mit Basisplan, Status und Laufzeit passen. Verknüpfte Vorgänger, Mehrfachpositionen und Prepaid bleiben bis zur eigenen Abnahme gesperrt.

Die [neue Migration](../../supabase/migrations/20261229030000_play_verify.sql) folgt auf [play_binding](../../supabase/migrations/20261229010000_play_binding.sql). Nur die Dienstrolle darf `play_prepare` aufrufen. Als lokale Schutzgrenzen sind 1 bis 32 aktive Pläne je Umgebung und 12 Prüfversuche je Konto im festen Minutenfenster gewählt. Auch ungültige Belege nach bestandener Eingabeprüfung verbrauchen einen Versuch. Eine Konto-ID abzufragen verbraucht keinen Versuch. Ein einzelner aktiver Prüfauftrag je Konto schützt vor verspäteten Antworten. Die App sollte mehrere Belege nacheinander senden. Bestehende KI-Kontingente bleiben unverändert.

## Kaufbestätigung

Der getrennte [interne Arbeiter](../../supabase/functions/_shared/play_acknowledge.ts) prüft den Beleg erneut. Er verlangt vor dem [Bestätigungsaufruf](https://developers.google.com/android-publisher/api-ref/rest/v3/purchases.subscriptions/acknowledge) für einen aktiven, unbestätigten Kauf einen vertrauenswürdigen Nachweis der dauerhaften Bereitstellung. Danach prüft er den Status erneut über Google. Bei unklarem Ausgang erfolgt kein blinder zweiter POST. Es gibt keinen HTTP-Zugang zur Bestätigung und kein Client-Feld für die Bereitstellung.

Die reale Auslieferung und die daran gekoppelte exklusive Reservierung `ReserveAfterDelivery` fehlen noch. Der Arbeiter ist deshalb nicht aktiviert. Die Reservierung muss Konto, Fingerabdruck, Plan, Laufzeit, Sperren und bereits bereitgestelltes Recht atomar erneut prüfen. Ein alleiniger Verweis auf `play_binding_current` wäre zirkulär, denn diese Funktion verlangt bereits erfolgte Bestätigung. Vor Freigabe müssen Wiederanlauf und Fristüberwachung implementiert sein. Google verlangt für neue Abos die Bestätigung nach Bereitstellung innerhalb von drei Tagen, im Lizenztest gelten kürzere Fristen. Siehe [Abolebenszyklus](https://developer.android.com/google/play/billing/lifecycle/subscriptions) und [Absicherung der Käufe](https://developer.android.com/google/play/billing/security).

## Lokal reproduzieren

```powershell
deno check --cached-only --no-lock supabase/functions/play-verify/index.ts
deno lint supabase/functions/play-verify supabase/functions/_shared/play_binding.ts supabase/functions/_shared/play_publisher.ts supabase/functions/_shared/play_acknowledge.ts supabase/tests/play_publisher.test.ts supabase/tests/play_acknowledge.test.ts
deno test --cached-only --no-lock supabase/tests/play_acknowledge.test.ts supabase/tests/play_publisher.test.ts supabase/tests/play_binding.test.ts supabase/tests/play_subscription.test.ts supabase/tests/play_rtdn.test.ts
node supabase/tests/play_publisher.cjs
node supabase/tests/play_binding.cjs
```

Deno prüfte sieben Dateien per Lint und bestand die Typprüfung sowie **72 von 72 Play-Tests** ohne Netzwerkberechtigung. Darunter sind fünf [neue Zugangstests](../../supabase/tests/play_publisher.test.ts) mit im Arbeitsspeicher erzeugter Testsignatur, unabhängig geprüften JWT-Feldern und Signatur, Anmeldung, Wiederherstellung, falscher Zuordnung, ungültigem Katalog und abgebrochener Speicherung. Drei [Bestätigungstests](../../supabase/tests/play_acknowledge.test.ts) prüfen die Reihenfolge, unterbliebene Auslieferung, bereits bestätigte und offene Käufe sowie unklare Antworten.

Beide Node-Prüfungen mit lokal auflösbarem `@electric-sql/pglite` 0.6.3 bestanden in frischen Speicherdatenbanken. Der [Katalogtest](../../supabase/tests/play_publisher.cjs) ließ 12 von 15 Versuchen zu und prüfte die Trennung von Konten, Zeitfenster, Zugriffsrechte, Abschaltung während der Prüfung und Löschung. Der [Bindungstest](../../supabase/tests/play_binding.cjs) deckt konkurrierend vorbereitete Zuordnungen, veraltete Antworten, Widerruf und unveränderte KI-Limits ab. Gleichzeitige Verbindungen unter Last und reale HTTP-/PostgREST-Integration sind offen.

## Vor einer Freigabe

1. Nach Freigabe des Betreibers das Paket und echte Basispläne in Play anlegen. Ein getrenntes Konto nach [Google-Einrichtung](https://developers.google.com/android-publisher/getting_started) mit den nötigen Play-Berechtigungen für diese App vorsehen.
2. Zunächst isolierte Testumgebung verwenden, Migrationen in Reihenfolge abnehmen, nur Testangebote konfigurieren. Die Funktion erwartet `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `PLAY_ENVIRONMENT=license-test` und `PLAY_SERVICE_ACCOUNT_JSON` ausschließlich serverseitig. Vor einer produktiven Bereitstellung Infrastrukturprotokolle auf ausgeschlossene Beleg-URLs und Anmeldedaten prüfen.
3. Die Debug-Integration für ein Play-Testpaket abnehmen. Serverseitige Bereitstellung, Bestätigung, abgesicherte RTDN-Annahme und Rückerstattungsabgleich verbinden. Erst danach Lizenzkäufe und Störfälle mit zwei getrennten Konten prüfen. Keine echten Käufe für diese lokale Abnahme.
4. Eine spätere Produktionsumgebung mit separatem Katalog und `PLAY_ENVIRONMENT=production` erfordert eigene Freigabe. Die lokale Prüfung ersetzt keinen Play-Lizenztest.

## Android im Debug-Build

Der [Prüfclient](../../android/app/src/debug/java/com/handscript/app/billing/PlayVerification.kt) verwendet die aktuelle Sitzung aus `AuthRepository`. Eine abgelaufene Sitzung oder eine Passwortwiederherstellung reicht nicht aus. Die Kontoabfrage akzeptiert ausschließlich die serverseitige, zufällige UUID. Der [SubscriptionManager](../../android/app/src/debug/java/com/handscript/app/billing/SubscriptionManager.kt) setzt sie in `setObfuscatedAccountId` für einen zuvor von Play abgefragten Basisplan. Die Methode erstellt nur Parameter. Es gibt keinen Kaufstart und keine lokale Kaufbestätigung.

Im vorhandenen Debug-Bildschirm löst erst „Käufe prüfen“ die Abfrage der Abos aus. Der Client berücksichtigt ausschließlich abgeschlossene Belege des Zielpakets mit einem bekannten Produkt und passender Konto-ID. Den Beleg überträgt er nur im JSON-Body an `play-verify`. Offene Zahlungen, unpassende Konten und fremde Pakete führen zu keiner Belegsendung. Identische Belege werden pro Durchlauf zusammengefasst und nacheinander geprüft. Bei Konto- oder Kaufwechsel verwirft das ViewModel die letzte Prüfung. Eine erneute Prüfung verlangt eine bewusste Aktion. Der Bildschirm zeigt deutsche oder englische Statusmeldungen und behält keine Belege. Ein positives Prüfergebnis verändert weder Kontingente noch Premiumrechte.

Die aktuelle Debug-App hat den Paketnamen `com.handscript.app.debug`. Die serverseitige Zulassung gilt nur für `com.handscript.app`. Diese Grenze ist auch im Prüfclient wirksam. Für echte Lizenztests bleibt eine getrennt freigegebene, passende Play-Testvariante nötig. Die beiden Produktnamen im Debug-Code sind Platzhalter bis zur Play-Einrichtung. Weder Release-Berechtigungen noch Navigation, Kaufoberfläche oder Freischaltung wurden aktiviert.

Im zentralen Gradle-Lauf bestanden **7 von 7 [lokalen Tests](../../android/app/src/testDebug/java/com/handscript/app/billing/PlayVerificationTest.kt)**. Das Ergebnis in `android/app/build/test-results/testDebugUnitTest/TEST-com.handscript.app.billing.PlayVerificationTest.xml` vom 29.12.2026 um 19:53 MEZ enthält keine Fehler und keine übersprungenen Tests. Die Tests verwenden erfundene Sitzungen und einen OkHttp-Interceptor, der alle Anfragen im Speicher beantwortet. Sie prüfen Vertrag, Konto-ID, Wiederherstellung, doppelte Belege, getrennte Konten, Sitzungstausch, offene Zahlungen, Größen- und Antwortgrenzen, Abbruch und Fehler. Die Übergabe an den Parameter-Builder wird bis zur bereitgestellten UUID geprüft. Ein Play-Dialog oder echter Kauf ist davon nicht umfasst.

```powershell
Set-Location C:\handwriting\android
.\gradlew.bat --offline :app:testDebugUnitTest --tests com.handscript.app.billing.PlayVerificationTest
```
