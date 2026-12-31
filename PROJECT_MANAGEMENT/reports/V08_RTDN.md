# V08-038 · Eingang von Play-Abomeldungen

## 30.12.2026 · Bereinigung bei erneuter Zustellung

Ein bereits früher angelegter Vorgang kann unmittelbar vor der Sieben-Tage-Grenze eine neue kurze Prüfreservierung erhalten. Der bisherige Filter nach Erstellungszeit entfernte in diesem Fall auch die noch laufende Prüfung. Der neue Test in play_access.cjs meldete vor der Korrektur „prune removed an active lease“. In der noch ausstehenden Migration 20261230020000_play_notifications.sql entfernt play_notice_prune nur alte, abgeschlossene oder abgelaufene Einträge. Der ursprüngliche Zeitstempel wird bei erneuter Zustellung weiterhin beibehalten. Das Ergebnis kann damit noch verarbeitet werden.

[Sechs Datenbanktests und isolierter PostgreSQL-Lauf](../test-results/accounts/sql.txt) bestanden. 16 konkurrierende Aufräumvorgänge ließen die verlängerte Reservierung und den frischen Vorgang bestehen. Die abgelaufene und die erledigte Altreservierung verschwanden. Nach Abschluss ließ sich auch die verlängerte Reservierung entfernen. Die erste Version des zusätzlichen Lasttests wartete fälschlich auf eine Budgetsperre. Der Test verwendet jetzt eine eigene gemeinsame Startsperre, die von der eigentlichen Bereinigung unabhängig ist.

Die Änderung betrifft die im Ziel noch nicht eingespielte Migrationsdatei. Prüfen in bereits früher eingerichteten, isolierten Datenbanken erfordert einen frischen Testbestand oder ein separates Funktionsupdate. Die laufende Kontenumgebung und das produktive System wurden nicht migriert. Es gibt keinen eingerichteten produktiven Zeitplan oder eine echte Play-Benachrichtigung.

**Nachtrag vom 30.12.2026** · Der [neue Stand](V08_PRODUKTE.md) ergänzt einen HTTP-Eingang, einen mit lokalen Schlüsseln geprüften Signaturprüfer, PostgreSQL-Reservierungen und die erneute Aboabfrage bei einer Stornomeldung. Die folgenden Grenzen der Bibliothek beschreiben den Vorlauf. Kein Endpunkt wurde bereitgestellt.

**Stand 29.12.2026.** Der [lokale Serveradapter](../../supabase/functions/_shared/play_rtdn.ts) verarbeitet verpackte Pub/Sub-Nachrichten. Er bietet keinen öffentlichen Endpunkt und erteilt keine Premiumrechte. Alle Identitäts-, Speicher- und Publisher-Aufrufe der Tests verwenden lokale Simulationen. Es wurden weder Google-Projekte noch Kaufdaten oder Produktivsysteme aufgerufen oder verändert.

## Vertrauensgrenze

1. Der künftige HTTP-Eingang muss den Körper schon beim Lesen auf 32 KiB begrenzen. Der Adapter prüft die Bytezahl nochmals. Der serverseitig bereitgestellte OIDC-Prüfer muss die Google-Signatur und Gültigkeit vor Rückgabe der verifizierten Angaben prüfen. Der Adapter vergleicht zusätzlich Aussteller, Zielgruppe, bestätigte Dienstkonto-Adresse und Zeitstempel mit der vertrauenswürdigen Konfiguration. Die Absenderprüfung darf niemals nur den JWT-Inhalt dekodieren. [Google Cloud zur Authentifizierung von Push-Abos](https://docs.cloud.google.com/pubsub/docs/authenticate-push-subscriptions).
2. Der konfigurierte Name des Pub/Sub-Abos und die Paketkennung `com.handscript.app` müssen exakt stimmen. Zusätzliche Datenfelder sind zulässig. Mehrdeutige Kombinationen von Meldungsarten, falsche Pakete oder beschädigte Base64-Daten werden abgewiesen. Testmeldungen verursachen weder Belegabruf noch Datenbankänderung. [Google Play zur RTDN-Struktur](https://developer.android.com/google/play/billing/rtdn-reference).
3. Für eine Aboänderung erhält die serverseitige Speicherfunktion `begin` nur Umgebung, Abo, Nachrichten-ID und den Belegfingerabdruck. Sie muss die Nachricht atomar nach Umgebung, Abo und Nachrichten-ID reservieren und eine bestehende, nicht widerrufene Kontobindung prüfen. Unbekannte oder anderweitig verknüpfte Belege dürfen dadurch keinem Konto neu zugeordnet werden. Parallele Zustellungen warten auf einen weiteren Versuch. Bereits verbuchte IDs lösen keinen zweiten Google-Abruf aus.
4. Eine neue Meldung löst über [checkPlaySubscription](../../supabase/functions/_shared/play_subscription.ts) einen frischen Abruf des Abostands aus. Der Nachrichtentyp, der Zeitpunkt und behauptete Premium- oder Kontofelder bestimmen das Ergebnis nicht. So verursacht auch eine verspätete Meldung eine aktuelle Prüfung. Die Umgebung und erlaubten Produkte kommen aus der Serverkonfiguration.
5. Nur ein geprüftes vorläufiges Ergebnis oder ein vom Publisher bestätigter inaktiver beziehungsweise ausstehender Stand erreicht `record`. Dort müssen die Reservierung, die unveränderte Kontobindung und die letzte gültige Prüfung in derselben Transaktion überprüft werden. Erst danach darf die ID als erledigt gelten. Bei unklarer Speicherung darf `release` ausschließlich offene Reservierungen lösen. Fehlende Berechtigungen, Zeitüberschreitungen und Kontokonflikte verändern keine Rechte.

## Ergebnisse und offene Integration

| Ergebnis | Bedeutung für den späteren Zustelldienst |
|---|---|
| `test`, `duplicate`, `rechecked` | Testnachricht, bereits bearbeitete ID oder gespeicherte erneute Prüfung. Keine Kaufbestätigung gegenüber Google. |
| `retry` | Verarbeitung unvollständig. Begrenzte Wiederholungen und eine Warteschlange für dauerhaft nicht verarbeitbare Nachrichten vorsehen. |
| `rejected` | Identität oder Eingabe unzulässig. Ohne Beleg, Nachrichtenkörper oder Anmeldedaten protokollieren. |
| `unsupported` | Separate Verarbeitung für stornierte Käufe, Einmalprodukte und Rückerstattungsanfragen erforderlich. Vor einer Bestätigung an Pub/Sub zuverlässig an den zuständigen Dienst weitergeben. |

Ein Produktivbetrieb erfordert noch eine konfigurierte Pub/Sub-Zustellung mit eingeschränkten Veröffentlichungsrechten, einen echten OIDC-Prüfer, getrennte Umgebungen, eine dauerhafte atomare Speicherung von Nachrichten-IDs und Prüfvorgängen mit geregelter Löschfrist sowie die serverseitige Zuordnung bereits gebundener Belege. Die bestehenden SQL-Funktionen allein übernehmen diese neue Zustelllogik nicht. Ein Lizenztest mit echten Zustellungen, verzögerten Nachrichten, Kontolöschung und Rückerstattung steht aus. Die [bestehende Play-Prüfung](V08_MONETARISIERUNG.md) bleibt eigenständig.

## Lokale Prüfung

[Sieben neue Tests](../../supabase/tests/play_rtdn.test.ts) bestanden für Identität, Testnachrichten, falsche Pakete, beschädigte Eingaben, Mehrfachzustellung, veraltete Meldungen, Neubewertung nach Fehlern und Kontowechsel. Eine zweite gleichzeitige Zustellung startete keinen zusätzlichen Publisher-Abruf. Die gemeinsame Suite mit den beiden bestehenden Play-Testdateien bestand mit 64 Tests und null Fehlern. Kein echter Signaturtest und keine echte Pub/Sub-Quittierung.

```powershell
deno test --cached-only --no-lock supabase/tests/play_rtdn.test.ts supabase/tests/play_binding.test.ts supabase/tests/play_subscription.test.ts
```
