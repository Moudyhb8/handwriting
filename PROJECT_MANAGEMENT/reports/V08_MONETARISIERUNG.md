# V8 · Kosten und Aboentscheidung

Stand 29.12.2026 · Lokale Modellrechnung · Preise und Kontingente sind Vorschläge. Es wurde weder ein Produkt angelegt noch ein Kauf, Versand, API-Aufruf oder Deployment ausgelöst.

**Empfehlung für den Pilot** · Mit einem begrenzten Monatsangebot planen. Die 39,99 € pro Jahr zunächst zurückstellen. Wenn von 1.000 aktiven Personen 50 ausschließlich das Jahresabo nutzen und alle 1.000 ihre Kontingente mit langen Antworten aufbrauchen, fehlen unter den unten genannten Annahmen 9,10 € im Monat, bereits vor Support und Personal. In diesem Fall braucht es mindestens 5,8 % zahlende Nutzer im Raster von 0,1 Prozentpunkten. Die 150 Seiten sind erst nach Messung realer Last und gesicherter Budgetierung vertretbar.

## Reproduzieren

```powershell
Set-Location C:\handwriting\PROJECT_MANAGEMENT\research\monetization
python -B model.py
python -B -m unittest -v
```

[Konfiguration](../research/monetization/plan.json) · [Berechnung](../research/monetization/model.py) · [Einzelfälle](../research/monetization/cases.csv) · [24 Szenarien](../research/monetization/scenarios.csv) · [16 Rentabilitätsgrenzen](../research/monetization/thresholds.csv) · [Testlauf](../research/monetization/tests.txt)

Neun Rechentests und fünf isolierte Beispiele für Kaufzustände bestanden. Das Rechenmodell nutzt Python mit Dezimalarithmetik. Die beiden CSV-Dateien zu Nutzungsfällen und Betrieb zeigen acht Nachkommastellen, im Bericht sind Beträge gerundet. Veränderte Preise und Tarife erfordern eine erneute fachliche Prüfung der Testwerte.

## Tarifhypothesen

| Funktion | Free | Pro |
|---|---:|---:|
| Monat einschließlich angenommener Umsatzsteuer | 0 € | 4,99 € |
| Jahr optional | – | 39,99 € |
| Profile | 1 | 5 |
| Lokale PDF-Umwandlungen im Monat | 5 | unbegrenzt |
| KI-Aufgabenseiten im Monat | 5 | 150 |
| Papier und Farben | je 2 | alle |
| Erweiterte Stile | nein | ja |
| PDF-Export | ja | ja |
| Werbung | keine | keine |

In der lokalen Kalkulation kennzeichnet `null` für Papier, Farben und lokale Umwandlungen die unbegrenzte Auswahl. Reine Stiländerung, erneute Vorschau, Speicherung und Wiederverwendung des Profils kosten keine Modellanfrage. Die Konfiguration ändert keine Berechtigung in der App.

## Modellkosten

Der [Originalbericht zu Test 01](../../HANDWRITING_Test_01/Ergebnis/Testbericht.md) enthält sieben anonym ausgewertete Nutzungszeilen. Die Berechnung liest nur diese Zeilen. Die Gesamtwerte stimmen einschließlich der aufgerundeten Einzelbuchungen mit dem Bericht überein. Für die neueren Antwortmodi fehlen Live-Messungen und Anbieterrechnungen.

| Fall | Eingabe | Ausgabe | Standard in USD | Backend in USD |
|---|---:|---:|---:|---:|
| Erfolgreiche Testaufgabe | 2.779 | 943 | 0,0007494 | 0,001543 |
| Erfolgreiche Handschriftanalyse | 695 | 1.804 | 0,0009715 | 0,001680 |
| Fünf verworfene Antworten beider Arten | 8.150 | 7.191 | 0,0044105 | 0,008176 |
| Aufgabe mit vier Wiederholungen | 9.819 | 6.246 | 0,0041049 | 0,007856 |
| Schriftanalyse mit einer Wiederholung | 1.805 | 3.692 | 0,0020265 | 0,003543 |
| Alle sieben Aufrufe zusammen | 11.624 | 9.938 | 0,0061314 | 0,011399 |

Die Zwischensummen überschneiden sich. Eine lokale Eingabeablehnung vor dem Modellaufruf verursacht keine Modellgebühr. Bei fehlenden Verbrauchsdaten bleiben laut [Migration](../../supabase/migrations/20261226010000_luna.sql) 0,40 USD reserviert. Der tatsächlich abgerechnete Betrag ist dann unbekannt. Bei gültigen Daten verbucht SQL je Aufruf aufgerundete Mikro-USD aus (0,25 × Eingabe + 0,75 × Ausgabe) × 1,10.

Für die folgenden Fälle fehlen Einzelmessungen. Die Tokenmengen sind austauschbare Planannahmen einschließlich Anweisungen, Schema und ggf. Bildern. Die Gewichte verteilen **Seiten**. Das Vierseitenblatt benötigt daher je Seite ein Viertel seines Modellpreises.

| Fall | Seitenanteil | Eingabe | Ausgabe | USD pro Aufruf |
|---|---:|---:|---:|---:|
| Kurze Rechnung | 35 % | 1.800 | 300 | 0,00033 |
| Lange Rechnung | 15 % | 3.500 | 2.500 | 0,00160 |
| Textaufgabe | 20 % | 2.500 | 1.200 | 0,00085 |
| Vierseitenblatt | 10 % | 8.500 | 4.500 | 0,00310 |
| Bildaufgabe | 15 % | 4.800 | 1.600 | 0,00128 |
| Universitätsaufgabe | 5 % | 9.000 | 6.000 | 0,00390 |
| Profilergänzung | separat | 600 | 750 | 0,000435 |

Die [Luna-Preisseite](https://developers.openai.com/api/docs/models/gpt-6-luna) nennt für Standard je Million Tokens 0,10 USD Eingabe und 0,50 USD Ausgabe. Das Modell nimmt weder Cachetreffer noch Cache-Schreibaufschlag, regionale Verarbeitung oder lange Kontexte über 272.000 Eingabetokens an. Bei Änderungen diese Faktoren getrennt nachkalkulieren.

## Monatsrechnung

Geplant sind 5 % zahlende Nutzer, davon 40 % mit Jahresabo. Die Jahreszahlung wird gleichmäßig auf zwölf Monate verteilt. Für Deutschland nimmt das Modell 2 % Rückerstattungen, [19 % Umsatzsteuer nach § 12 UStG](https://www.gesetze-im-internet.de/ustg_1980/__12.html) sowie [15 % für automatisch verlängerte Google-Play-Abos](https://support.google.com/googleplay/android-developer/answer/112622?hl=en) auf den verbleibenden Nettoumsatz an. Bei neuer Gebührenstruktur mit Google Play Billing entspricht dies 10 % plus 5 %. Steuerliche Behandlung, Erstattungen und tatsächliche Auszahlungen am Play-Abrechnungsbericht prüfen. Der Szenariokurs von 1 € pro USD dient allein der Vergleichbarkeit.

- **Basis** rechnet je aktivem Gratisnutzer zwei und je Pro-Nutzer 30 KI-Seiten. Pro Person kommen im Monatsmittel 0,10 Analysen und 0,05 Ergänzungen hinzu. Weitere 5 % der Aufrufe entfallen auf Wiederholungen, 2 % auf Missbrauch.
- **Volllast** nutzt alle 5 bzw. 150 Seiten als einzelne Anfragen mit jeweils 12.000 Eingabe- und 12.000 Ausgabetokens sowie zwei Profilaufrufen mit je 12.000 Eingabe- und 3.500 Ausgabetokens pro Person. Dieselben Zuschläge gelten. Das ist volle Nutzung der Seitenkontingente mit hoher Tokenlast. Größere Eingaben und zusätzliche Fehlversuche können teurer ausfallen.
- **Umsatz netto** zieht Erstattungen und Umsatzsteuer vom zeitanteiligen Bruttopreis ab. **Deckungsbeitrag** zieht außerdem Play, Modell, variable Infrastruktur und E-Mail ab. **Teilergebnis** zieht zusätzlich die angesetzten Fixkosten ab. Für einen belastbaren Gewinn fehlen Personal, Support, Akquise, Domain, weitere Server, Monitoring, Beratung und Gewinnsteuern.

| Aktive Nutzer | Brutto € | Netto € | KI Basis USD | KI Volllast USD | Deckungsbeitrag Basis € | Teilergebnis Basis € | Teilergebnis Volllast € |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 100 | 21,64 | 17,82 | 0,37 | 10,07 | 14,77 | −10,23 | −19,93 |
| 1.000 | 216,35 | 178,17 | 3,73 | 100,69 | 147,67 | 122,67 | 25,71 |
| 10.000 | 2.163,50 | 1.781,71 | 37,29 | 1.006,87 | 1.476,66 | 1.451,66 | 482,08 |
| 100.000 | 21.635,00 | 17.817,06 | 372,88 | 10.068,70 | 14.766,62 | 14.741,62 | 5.033,85 |

Bei 100.000 aktiven Nutzern entfallen in der Basis 213,35 USD Modellkosten auf die Gratisgruppe und 159,53 USD auf die Zahlenden. Ohne Zahlende beträgt das monatliche Teilergebnis −254,58 €. Ein weiteres Szenario setzt Wiederholungen auf 20 %, Missbrauch auf 50 % und Erstattungen auf 10 %. Die Zusatzkostenrechnung mit 2.000 € weiteren Fixkosten und 1,10 € pro USD ergibt bei 10.000 Nutzern in der Basis −554,62 €. Diese Werte sind keine Nutzerprognose.

### Hosting und Versand

Als Vergleich dient ein [Supabase-Pro-Projekt](https://supabase.com/pricing) ab 25 USD monatlich mit 100.000 aktiven Auth-Nutzern, 8 GB Datenbank-Disk, 100 GB Dateien und 250 GB [ungepuffertem Datenverkehr](https://supabase.com/docs/guides/platform/manage-your-usage/egress). Die [Funktionsaufrufe](https://supabase.com/docs/guides/platform/manage-your-usage/edge-function-invocations) oberhalb von zwei Millionen kosten 2 USD je angefangener Million. Weitere Preise stehen in der Konfiguration. Die Rechnung unterstellt eine Funktion pro Modellversuch, 2 kB Datensätze für drei Monate, 250 kB Ausgangsverkehr pro Versuch und keine Dokumentablage im Cloud-Speicher. Datenbankbestand, Abrechnungsereignisse und Auth-Overhead sind im Pilot nachzumessen. Bei 100.000 Nutzern unter Volllast ergeben sich rund 9,15 GB Disk und 381,19 GB Datenverkehr. Die Rechnung belegt keine ausreichende Rechenleistung des kleinsten Servers.

Für SMTP dient [Amazon SES à la carte](https://aws.amazon.com/ses/pricing/) als Rechenbeispiel mit 0,10 USD pro 1.000 E-Mails ohne Anhang und durchschnittlich einer halben Mail pro Person. Tarif, Domain, Versandfreigabe und tatsächlicher Dienst bleiben offen.

## Schutz vor Kostenüberschreitungen

Die Migration initialisiert 1 USD täglich, 5 USD monatlich, zwei gleichzeitige Reservierungen und 20 Versuche je Konto binnen 24 Stunden. Eine Reservierung belegt 0,40 USD. Bei rein seriellen Buchungen von je 0,001543 USD passen rechnerisch höchstens 389 solche erfolgreichen Aufrufe in einen Tag und 2.982 in einen Monat, wenn keine anderen Kosten anfallen. Die produktive Konfiguration wurde nicht abgefragt. Schon die Basis mit 1.000 Nutzern umfasst rund 3.526 Modellversuche im Monat. Vor einem Rollout muss das Budget separat freigegeben werden.

1. Pro Konto und Abrechnungszeitraum serverseitig die ausgewählten Seiten vor dem Aufruf reservieren. Bestätigte Antworten genau einmal verbuchen. Gerätetausch, Abowechsel oder Wiederherstellung dürfen den Zähler nicht zurücksetzen.
2. Im Pilot höchstens zwei Profilaufrufe monatlich pro Konto und maximal einen bewusst ausgelösten Wiederholungsversuch je Auftrag erlauben. Abgewiesene Antworten und unbekannte Kosten im globalen Budget mitzählen. Keine automatischen kostenpflichtigen Wiederholungen.
3. Bei 80 % und 95 % der individuellen Seiten warnen. Bei 70 % und 85 % des globalen Tages- oder Monatsbudgets Betreiber informieren. Sobald die nächste Reservierung nicht mehr gedeckt wäre, Cloud stoppen und lokale Funktionen erhalten.
4. Bei mehr als 10 % Fehlversuchen ab 50 Aufrufen oder mehr als verdoppelten Kosten pro Seite die Ursache prüfen. Für den Pilot nur aggregierte Verbrauchsdaten erfassen. Vor Preisfreigabe das 95. Perzentil je Aufgabenart, die Wiederholungsrate und die tatsächlichen Anbieterrechnungen vergleichen.

## V8.1 · Prüfung der Billing-Voraussetzungen

Die erste Bestandsaufnahme fand im Debug-Build die seit November veraltete Bibliothek 7.1.1, lokale Kaufbestätigung und abweichende Testwerte. Der [aktuelle Debug-Client](../../android/app/src/debug/java/com/handscript/app/billing/SubscriptionManager.kt) nutzt nach dem [Migrationsleitfaden](https://developer.android.com/google/play/billing/migrate-gpblv9) die [Version 9.2.1](https://developer.android.com/google/play/billing/release-notes) einschließlich productsList und PendingPurchasesParams. Die lokale Bestätigung und der ungesicherte Kaufaufruf wurden aus dem Diagnose-Client entfernt. Er kann Produktdaten und Kaufstatus abfragen. Die App startet keine Käufe. Der alte UsageTracker akzeptiert keine lokale Freischaltung mehr und begrenzt seine freie Testannahme auf fünf Seiten. Er regelt keine echten Serverkontingente. Der Release-Build enthält weiterhin kein Billing. Produkte, verifizierte Kontobindung, Preisfreigabe, Kauf- und Bestätigungsablauf sowie RTDN fehlen. Die Library wurde gebaut, ohne einen Kauf auszulösen. [Debug-Prüfung](../test-results/gradle-qa.txt)

Die [fünf lokalen Prüfbeispiele](../research/monetization/test_subscription_policy.py) fixieren erwartete Zustände für die spätere Integration. Es gibt damit noch keinen verifizierten Kaufpfad. Folgende Abnahme bleibt offen.

1. Unterstützte Bibliothek in der künftigen Play-Variante integrieren. Monats- und Jahresbasispläne mit lokalisierten Preisen und geeigneten Angeboten über [ProductDetails und BillingFlow](https://developer.android.com/google/play/billing/integrate) laden. Beim Verbinden und bei Rückkehr Käufe abfragen. Bei ausstehender Zahlung keine Leistung gewähren.
2. Auf dem Server Paket, Produkt, Kontozuordnung und Kaufstatus über [Google Play Developer API](https://developer.android.com/google/play/billing/security) prüfen. Alte verknüpfte Rechte ablösen. Erst nach dauerhaft gespeicherter Berechtigung die Erstlieferung bestätigen. Kaufdaten nie in Diagnoseausgaben schreiben.
3. [RTDN](https://developer.android.com/google/play/billing/rtdn-reference) deduplizieren und jeweils den aktuellen Stand mit `purchases.subscriptionsv2.get` nachladen. Gemäß [Lebenszyklus](https://developer.android.com/google/play/billing/lifecycle/subscriptions) bleibt die Leistung während der Kulanzzeit und bei Kündigung bis zum bezahlten Ende aktiv. Bei Ablauf, Widerruf, Pause oder Account Hold sperren. Erstattung und Entzug des Zugangs getrennt prüfen.
4. Betreiber muss Produkte, Testkonten, Publisher-Zugang und Pub/Sub bereitstellen. Danach mit [Lizenztestern und Play Billing Lab](https://developer.android.com/google/play/billing/test) beide Laufzeiten, ausstehende und abgelehnte Zahlungen, Kündigung, Wiederherstellung, Rückerstattung, Zahlungsstörung und Reaktivierung prüfen. Nur Testzahlungsmittel verwenden.

### Nachtrag vom 29.12.2026 · Isolierte serverseitige Statusprüfung

Der [Play-Adapter](../../supabase/functions/_shared/play_subscription.ts) bereitet den Leseschritt für V08-027 vor. Er hat keinen eigenen HTTP-Endpunkt. Es existiert noch keine Verknüpfung mit der App, der produktiven Datenbank, einer OAuth-Identität oder dem Publisher-Konto. Die einzige öffentliche Prüffunktion fordert über einen injizierten serverseitigen HTTP-Client selbst [purchases.subscriptionsv2.get](https://developers.google.com/android-publisher/api-ref/rest/v3/purchases.subscriptionsv2/get) an. Sie akzeptiert keinen vom Gerät mitgelieferten Status. Das Paket `com.handscript.app` ist Teil des festen Google-API-Pfads, weil [SubscriptionPurchaseV2](https://developers.google.com/android-publisher/api-ref/rest/v3/purchases.subscriptionsv2) üblicherweise kein Paket zurückliefert.

Geprüft werden das vom Server erwartete verschleierte Konto, bisherige Bindung, Testumgebung, ein einzelnes automatisch verlängerbares Produkt, erlaubte Kombination aus Produkt und Basisplan, erfolgreiche Bestellung, Beginn und Ablauf samt Zeitzone sowie Bestätigungsstatus. Aktive Abos, laufende Kulanz und gekündigte Abos vor dem bezahlten Ende können ein Zwischenergebnis erhalten. Unbekannte Zustände, offene Zahlungen, Pause, Zahlungsunterbrechung, abgelaufene Rechte und konflikthafte Kontowechsel bleiben gesperrt. Verknüpfte Vorgänger, Mehrfachpositionen und Prepaid-Produkte benötigen eine eigene Prüfung. Bei Ersatz oder Widerruf muss der aufrufende Server den autoritativen Sperrvermerk mitgeben.

Der Client folgt keinen Redirects. Er verwendet ein Acht-Sekunden-Abbruchsignal, begrenzt die gelesene JSON-Antwort auf 64 KiB und gibt keine Rohdaten, Zugangsdaten, Kontokennungen, Bestellnummern oder intern aufgetretenen Fehlertexte zurück. Der spätere Transport und der OAuth-Anbieter müssen das Abbruchsignal respektieren. Ein Abfragefehler blockiert die neue Freigabe und ist kein Beleg für den Widerruf eines bereits verbuchten Kaufs.

**Noch erforderlich** · Die serverseitige Integration muss den angemeldeten Nutzer authentifizieren, die erwartete Kontobindung und Produktliste aus vertrauenswürdiger Konfiguration beziehen und vor jeder Freigabe Kauf, Inhaber, Ablauf und Sperrvermerke in derselben Datenbanktransaktion erneut prüfen. Bei `requires_atomic_binding` ist noch kein Premiumrecht erteilt. Erst nach eindeutiger Zuordnung und dauerhafter Bereitstellung darf die Bestätigung über Google erfolgen. Dieselben Regeln gelten für Wiederherstellung und Abowechsel. RTDN, Rückerstattungsabgleich, Transaktionen, Kaufbestätigung, Android-Anbindung und Play-Abnahme bleiben offen.

**Lokale Nachweise** · [51 Deno-Tests](../../supabase/tests/play_subscription.test.ts) mit ausschließlich simulierten Antworten bestanden. Der gesamte Supabase-Lauf zum Prüfzeitpunkt bestand 128 Tests. Lint für beide neuen Dateien war fehlerfrei. Deno lief mit lokalem Abhängigkeitscache ohne Netzwerkberechtigung. Es gab keinen echten Kauf und keinen Aufruf der Google Play Developer API.

```powershell
Set-Location C:\handwriting
deno lint supabase/functions/_shared/play_subscription.ts supabase/tests/play_subscription.test.ts
deno test --cached-only --no-lock supabase/tests/play_subscription.test.ts
deno test --cached-only --no-lock supabase/tests
```

### Nachtrag · Atomare Zuordnung im lokalen PostgreSQL-Test

Die [lokale Migration](../../supabase/migrations/20261229010000_play_binding.sql) und der [serverseitige Ablauf](../../supabase/functions/_shared/play_binding.ts) ergänzen den Leseschritt. Die Produktliste startet leer. Die vier Tabellen mit RLS verweigern direkte Zugriffe auch der Dienstrolle. Nur die Dienstrolle darf die fünf begrenzten Funktionen aufrufen. Das serverseitig erzeugte, undurchsichtige Kontokennzeichen muss später schon vor dem Checkout verwendet werden. Die Datenbank erhält einen SHA-256-Fingerabdruck des Kaufs, keine Rohbelege oder OAuth-Daten.

Die Prüfung verwendet ein einmaliges Ticket mit 30 Sekunden Gültigkeit. Ein neuer Versuch desselben Kontos ersetzt den alten. Eine Transaktionssperre je Fingerabdruck, ein eindeutiger Primärschlüssel und ein bedingtes Update sichern die Zuordnung. Der interne Status verwirft veraltete Prüfungen nach 24 Stunden, ausstehende Bestätigungen, abgelaufene Rechte und deaktivierte Angebote. Ein bestätigter Widerruf sperrt eine vorhandene Zuordnung dauerhaft bis zur Kontolöschung. Vor der ersten Zuordnung wird ein laufendes Ticket abgebrochen. Spätere Prüfungen müssen Google erneut fragen.

Der [PGlite-Test](../../supabase/tests/play_binding.cjs) lud alle drei Migrationen mit PGlite 0.6.3 in eine leere Speicherdatenbank. Geprüft wurden zwei vor der ersten Buchung gestartete Ansprüche, Inhaberwechsel, Wiederholung, Test- und Produktivtrennung, Ablauf, Widerruf, Kulanz, Zahlungssperre, Wiederherstellung, Kontolöschung und unveränderte KI-Limits. [Sechs Deno-Tests](../../supabase/tests/play_binding.test.ts) mit simulierten RPCs und Google-Antworten bestanden. Der aktualisierte Gesamtlauf bestand 134 Tests und beide neuen TypeScript-Dateien bestanden Lint.

```powershell
node supabase/tests/play_binding.cjs
deno lint supabase/functions/_shared/play_binding.ts supabase/tests/play_binding.test.ts
deno test --cached-only --no-lock supabase/tests
```

Node benötigt ein lokal auflösbares `@electric-sql/pglite`. Offen bleiben gleichzeitige Datenbankverbindungen unter Last, die echte PostgREST-Verknüpfung, serverseitige Nutzeranmeldung, Kaufbestätigung nach sicherer Auslieferung, RTDN, Tarifwechsel und die Abnahme durch Lizenztester. `recorded` bedeutet nur, dass die Zuordnung gespeichert wurde. Die App erhält keine Premiumfreigabe. Weder der Produktionsbestand noch die KI-Reservierung wurden geändert.
