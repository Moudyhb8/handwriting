# V08_MONETIZATION

[Vollständiger Auftrag](../01_MASTER_ROADMAP.md) · [Task Board](../04_TASK_BOARD.md)

## V08-001 · Abnahme · V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

P0 · TESTING · Teststatus: Tarifvertrag zwischen Kostenmodell und Datenbank, Seitenquoten, Zustände, Kaufbestätigung und Meldungen lokal geprüft.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein Play-Testtrack, keine freigegebenen Produkte oder produktive Leistung.
- Nächster Schritt: Getrennten Lizenztest mit genau einem Monatsprodukt vorbereiten.

## V08-002 · 0 Euro

P0 · VERIFIED · Teststatus: Free mit null Euro in der Tarifdatei. 14 wirtschaftliche und Abo-Prüfungen einschließlich des ausschließlich kostenlosen Szenarios bestanden.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 0 Euro: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Die Preise und Grenzen sind Vorschläge. Der Release aktiviert keine Tarife.
- Nächster Schritt: Vor Veröffentlichung die Tragfähigkeit der kostenlosen Nutzung erneut prüfen.

## V08-003 · Ein Handschriftprofil

P0 · TESTING · Teststatus: Der Free-Vertrag liefert ein Profil. Die SQL-Antwort stimmt mit der Tarifdatei überein.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Ein Handschriftprofil: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Erstellung im regulären Profilimport ist nicht gesperrt.
- Nächster Schritt: Beim späteren Aktivieren zweites Profil ablehnen und vorhandene Profile bewahren.

## V08-004 · Fünf PDF-Umwandlungen monatlich

P0 · TESTING · Teststatus: Free liefert ein Limit von fünf lokalen PDF-Umwandlungen pro Monat.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Fünf PDF-Umwandlungen monatlich: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein aktiver monatlicher Zähler im lokalen Exportpfad.
- Nächster Schritt: Offline-Zählzeitpunkt und Wechsel des Monats vor Produktivfreigabe prüfen.

## V08-005 · Fünf KI-Aufgabenseiten monatlich

P0 · VERIFIED · Teststatus: PostgreSQL prüfte 16 parallele Buchungen zu fünf Seiten. Genau eine Reservierung, anschließend null Seiten. Neue und ältere Clients über denselben optionalen Seitenpfad.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Fünf KI-Aufgabenseiten monatlich: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Die Preise und Grenzen sind Vorschläge. Der Release aktiviert keine Tarife.
- Nächster Schritt: Nach isolierter Tarifaktivierung die Abweisung der sechsten Seite prüfen.

## V08-006 · Zwei Papierarten

P0 · TESTING · Teststatus: Der serverseitige Free-Vertrag liefert zwei Papiere.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zwei Papierarten: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Noch keine Auswahl der zwei freigegebenen Hintergründe in der App.
- Nächster Schritt: Zwei Papierarten festlegen und bestehende Dokumente bei Tarifwechsel lesbar halten.

## V08-007 · Zwei Schriftfarben

P0 · TESTING · Teststatus: Der serverseitige Free-Vertrag liefert zwei Tintenfarben.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zwei Schriftfarben: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine tarifgebundene Begrenzung der Farbauswahl im Release.
- Nächster Schritt: Farben festlegen und Auswahl mit vorhandenen Dokumenten prüfen.

## V08-008 · PDF-Export

P0 · VERIFIED · Teststatus: Free meldet export=true. Vorhandener lokaler PDF-Export ist ohne Abo nutzbar und durch den PDF-Bestand belegt.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: PDF-Export: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Der spätere Tarifschalter ist inaktiv.
- Nächster Schritt: Export auch nach Ausschöpfung des Umwandlungskontingents prüfen.

## V08-009 · Keine Werbung

P0 · VERIFIED · Teststatus: Free meldet ads=false. Der App-Abhängigkeitsblock enthält kein Werbe-SDK.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Keine Werbung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine aktive Tarifschranke erforderlich.
- Nächster Schritt: Bei SDK-Änderungen die Werbefreiheit kontrollieren.

## V08-010 · 4,99 Euro monatlich

P0 · VERIFIED · Teststatus: Konfigurierbarer Monatswert von 4,99 Euro in plan.json mit test_quota_and_charges der Modellrechnung geprüft.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 4,99 Euro monatlich: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Die Preise und Grenzen sind Vorschläge. Der Release aktiviert keine Tarife.
- Nächster Schritt: Monatsangebot vor Anlage in der Play Console freigeben und regionalen Preis abgleichen.

## V08-011 · Optional 39,99 Euro jährlich

P0 · VERIFIED · Teststatus: Optionaler Jahreswert 39,99 Euro in plan.json und 12-Monatsrechnung geprüft. Volllastszenario kann zu Verlusten führen.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Optional 39,99 Euro jährlich: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Die Preise und Grenzen sind Vorschläge. Der Release aktiviert keine Tarife.
- Nächster Schritt: Jahresangebot bis zur gesonderten Wirtschaftlichkeitsfreigabe deaktiviert lassen.

## V08-012 · Fünf Handschriftprofile

P0 · TESTING · Teststatus: Pro-Vertrag liefert fünf Profile nach geprüfter Zuordnung und Bereitstellung.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Fünf Handschriftprofile: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Produktive Anlage und Downgrade noch nicht tarifgebunden.
- Nächster Schritt: Grenze bei fünf Profilen prüfen, vorhandene Profile beim Downgrade bewahren.

## V08-013 · Unbegrenzte lokale PDF-Umwandlungen

P0 · TESTING · Teststatus: Pro-Vertrag liefert keine Begrenzung für lokale PDF-Umwandlungen.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Unbegrenzte lokale PDF-Umwandlungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine tarifabhängige Umschaltung im regulären Umwandlungspfad.
- Nächster Schritt: Nach Freigabe den lokalen Ablauf über die Free-Grenze hinaus prüfen.

## V08-014 · 150 KI-Aufgabenseiten monatlich

P0 · VERIFIED · Teststatus: 24 synthetische erfolgreiche Sechsseiter und eine letzte Buchung mit sechs Seiten erschöpften genau 150 Seiten. Weitere Anfrage blockiert. Monatswechsel und Kontentrennung geprüft.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 150 KI-Aufgabenseiten monatlich: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Globale Kostenlimits bleiben vorrangig, kein Leistungsversprechen.
- Nächster Schritt: Vor Angebot reale Kosten unter Volllast und Freigabe der Betriebsgrenzen klären.

## V08-015 · Alle Papierarten

P0 · TESTING · Teststatus: Pro-Vertrag liefert keinen Papierdeckel und stimmt mit der Tarifdatei überein.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Alle Papierarten: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Die tatsächliche Papierauswahl verwendet noch keine bezahlten Rechte.
- Nächster Schritt: Den Tarifwechsel an allen vorhandenen Hintergründen erproben.

## V08-016 · Alle Schriftfarben

P0 · TESTING · Teststatus: Pro-Vertrag liefert keine Begrenzung der Tintenfarben.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Alle Schriftfarben: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein Wechsel zwischen Free- und Pro-Farbumfang im Release.
- Nächster Schritt: Bei Aktivierung alle Farben mit frischer Berechtigung freigeben.

## V08-017 · Erweiterte Stileinstellungen

P0 · TESTING · Teststatus: Pro meldet advanced=true, Free meldet false. Vertrag mit Planmodell geprüft.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Erweiterte Stileinstellungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Erweiterte Stile sind im eigentlichen Editor noch nicht tarifabhängig.
- Nächster Schritt: Konkrete Stilfunktionen festlegen und Zugriff nach Ablauf prüfen.

## V08-018 · PDF-Export

P0 · TESTING · Teststatus: Pro meldet export=true, der lokale PDF-Export ist unabhängig verfügbar.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: PDF-Export: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Noch kein Export nach tatsächlich aktivierter Pro-Berechtigung.
- Nächster Schritt: Im Testtrack mit aktivem Abo ein vollständiges Lösungsblatt exportieren.

## V08-019 · Keine Werbung

P0 · VERIFIED · Teststatus: Pro-Vertrag meldet ads=false. Weder ein Kaufpfad noch der reguläre App-Build enthalten ein eingebundenes Werbe-SDK.

Ziel: V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Keine Werbung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Die Tarifabnahme bei Google steht separat aus.
- Nächster Schritt: Bei Änderungen im Release-Abhängigkeitsbaum erneut prüfen.

## V08-020 · Abnahme · V8.1 GOOGLE PLAY BILLING

P0 · TESTING · Teststatus: Android-Debug, signierter Publisher-Zugriff, PostgreSQL, Tarifzustände, neue Push-Prüfung und simulierte Bestätigung lokal geprüft.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · V8.1 GOOGLE PLAY BILLING: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein vollständiger Google-Lizenzdurchlauf mit dem Zielpaket.
- Nächster Schritt: Erst isoliertes Backend abnehmen und Testprodukt mit sicherer Auslieferung einrichten.

## V08-021 · Aktuelle unterstützte Billing Library

P0 · VERIFIED · Teststatus: Billing 9.2.1 als Debug-Abhängigkeit, mit offizieller Veröffentlichung vom 08.12.2026 abgeglichen. Reguläre Unterstützung von Version 9 bis 31.08.2028.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Aktuelle unterstützte Billing Library: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine Billing-Abhängigkeit im bisherigen Release.
- Nächster Schritt: Vor Testtrack erneut aktuelle Version und Paketmanifest prüfen.

## V08-022 · Produktabfrage

P0 · TESTING · Teststatus: Debug-Quellweg fragt abonnierbare Produkt-IDs ab und filtert Play-Produktdaten und Basispläne.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Produktabfrage: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine realen regionalen Produktdaten verfügbar.
- Nächster Schritt: Monatsprodukt nach Einrichtung im Testtrack laden und Preis, Region sowie Laufzeit prüfen.

## V08-023 · Monatliches Abonnement

P0 · TESTING · Teststatus: Produkt-ID handscript_premium_monthly und Basisplan monthly dokumentiert. Monatsbeispiel lokal geprüft.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Monatliches Abonnement: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein aktives Monatsprodukt.
- Nächster Schritt: Plan nach Freigabe mit Testzahlmittel abnehmen.

## V08-024 · Jährliches Abonnement

P0 · TESTING · Teststatus: Optionale Produkt-ID handscript_premium_yearly und Basisplan yearly dokumentiert. Jahres- und Monatsbeispiele getrennt geprüft.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Jährliches Abonnement: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine Freigabe des Jahresangebots und keine Prüfung der Planwechsel.
- Nächster Schritt: Kosten und Doppelabschluss vor einer späteren Aktivierung absichern.

## V08-025 · Kaufvorgang

P0 · TESTING · Teststatus: Sitzungsgebundene Konto-ID und Checkout-Parameter im Debug-Code vorbereitet.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kaufvorgang: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein Start eines echten Kaufdialogs vorgesehen, Testprodukte fehlen.
- Nächster Schritt: Kauf erst mit passender Paketkennung und bestätigter Auslieferung aktivieren.

## V08-026 · Kaufbestätigung

P0 · TESTING · Teststatus: Lokale Sequenz aus Prüfung, dauerhafter Bereitstellung, exklusiver 45-Sekunden-Sperre, Bestätigung und erneuter Abfrage geprüft.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kaufbestätigung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine echte Bestätigung und kein autonomer Wiederanlauf nach Prozessende.
- Nächster Schritt: Mit Lizenztester und gesicherter Belegquelle auch Timeout nach Bestätigung prüfen.

## V08-027 · Serverseitige Kaufverifizierung

P0 · VERIFIED · Teststatus: 72 lokale Play-Tests, 7 Android-JVM-Tests sowie 2 PGlite-Prüfungen.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Serverseitige Kaufverifizierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PUBLISHER.md
- Offen: Verifizierte lokale Anbindung mit simuliertem Transport. Keine Play-Lizenz oder produktive Berechtigung.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-028 · Wiederherstellung von Käufen

P0 · TESTING · Teststatus: Gleicher Beleg wurde erneut geprüft. Doppelte Belege, fremde Konten, fehlende Käufe und unklare Antworten führen zu keiner lokalen Rechtevergabe.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Wiederherstellung von Käufen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein Gerätewechsel mit realem Lizenzkonto.
- Nächster Schritt: Neuinstallation mit bestehendem Abo und getrenntem zweiten Konto prüfen.

## V08-029 · Kündigung

P0 · VERIFIED · Teststatus: Gekündigtes Abo behält die bestätigte Restlaufzeit. Publisher-Adapter, Bindung und gelieferte SQL-Rechte mit synthetischen Zuständen geprüft.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kündigung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Google-Kündigungsdialog und reale Laufzeit im Testtrack offen.
- Nächster Schritt: Im Lizenztest Kündigung vor und nach Ende der bezahlten Zeit beobachten.

## V08-030 · Abgelaufene Abonnements

P0 · VERIFIED · Teststatus: Ablauf, veraltete Prüfung und bestätigter inaktiver Zustand unterbinden Pro. SQL-Prüfung und signierte synthetische Ablaufmeldung bestanden.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abgelaufene Abonnements: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine reale Verlängerung abgewartet.
- Nächster Schritt: Bei Lizenzprüfung die automatische Erneuerung auslaufen lassen.

## V08-031 · Zahlungsprobleme

P0 · TESTING · Teststatus: Kulanz, Zahlungssperre, bestätigte Erholung und ausbleibende Freigabe bei Anbieterfehlern geprüft.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zahlungsprobleme: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Fehlende Kundenführung zur Aktualisierung des Zahlungsmittels.
- Nächster Schritt: Im Lizenztest Zahlungsfehler und sicheren Wechsel zu Google Play prüfen.

## V08-032 · Rückerstattungen

P0 · TESTING · Teststatus: Signierte synthetische Stornomeldung löste einen aktuellen Publisher-Abruf und eine Sperre bei bestätigtem Ablauf aus.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Rückerstattungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kein echter Erstattungsabgleich oder automatischer Abgleich verpasster Meldungen.
- Nächster Schritt: Teilrückzahlung, alte Verlängerung, Erstattung ohne Widerruf sowie endgültigen Entzug im Lizenztest unterscheiden.

## V08-033 · Pending Purchases

P0 · VERIFIED · Teststatus: Pending-Belege erzeugen keinen Bestätigungsaufruf. Android, Deno und serverseitige Zustandsprüfung blockieren Freigabe.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Pending Purchases: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Verzögerte Testzahlung auf Google Play nicht durchgeführt.
- Nächster Schritt: Langsame Lizenztest-Zahlung mit Erfolg und Abbruch nachholen.

## V08-034 · Grace Period

P0 · VERIFIED · Teststatus: Bestätigte Kulanz bewahrt Pro bis zum aktualisierten Ablauf. Deno-Zustände und beide PostgreSQL-Vertragstests bestanden.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Grace Period: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Dauer im Play-Produkt noch nicht gewählt.
- Nächster Schritt: Kulanz und Übergang in Zahlungssperre im Testtrack kontrollieren.

## V08-035 · Account Hold

P0 · VERIFIED · Teststatus: Account Hold wird beim Publisher als inaktiv behandelt. Bereits gelieferte Rechte entfallen und werden erst nach erfolgreicher Prüfung wiederhergestellt.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Account Hold: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Keine reale Zahlungssperre erzeugt.
- Nächster Schritt: Sperre und Erholung anhand eines Play-Lizenzkontos abnehmen.

## V08-036 · Entitlement-Synchronisation

P0 · TESTING · Teststatus: Separate serverseitige Tarifabfrage und neu geprüfte Zustände aus Wiederherstellung und Echtzeitmeldungen vorhanden.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Entitlement-Synchronisation: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Reguläre Android-Oberfläche und Hintergrundabgleich fehlen.
- Nächster Schritt: Kontowechsel, Neustart und Synchronisation nach einem externen Widerruf prüfen.

## V08-037 · Serverseitige Premium-Berechtigungen

P0 · VERIFIED · Teststatus: Dienstrollen-RPCs, aktuelle Bindung, Bereitstellung, Ablauf, Widerruf, Eigentümer- und Umgebungstrennung sowie tatsächliche Seitenreservierungen in PostgreSQL geprüft.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Serverseitige Premium-Berechtigungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_PRODUKTE.md
- Offen: Kontingente sind im Auslieferungszustand deaktiviert.
- Nächster Schritt: In der Testumgebung beide Schalter zusammen aktivieren und Schutzgrenzen prüfen.

## V08-038 · Real-time Developer Notifications, falls erforderlich

P0 · TESTING · Teststatus: Lokaler RTDN-Eingang und Deduplikation mit PostgreSQL. Grenzfehler der Bereinigung reproduziert und behoben. Auch 16 gleichzeitige Bereinigungen erhalten die aktive Reservierung.

Ziel: V8.1 GOOGLE PLAY BILLING

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Real-time Developer Notifications, falls erforderlich: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.1 GOOGLE PLAY BILLING“ prüfen.

- Nachweis: reports/V08_RTDN.md
- Offen: Echte Pub/Sub-Zustellung, Wiederholungsschlange und zeitgesteuerte Bereinigung fehlen.
- Nächster Schritt: Eigene Push-Identität und Testthema vorsehen, danach ungültige und verspätete Zustellungen testen.

## V08-039 · Abnahme · V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-040 · Kurze Mathematikaufgabe

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kurze Mathematikaufgabe: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-041 · Lange Mathematikaufgabe

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Lange Mathematikaufgabe: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-042 · Textaufgabe

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Textaufgabe: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-043 · Mehrseitiges Arbeitsblatt

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Mehrseitiges Arbeitsblatt: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-044 · Bildaufgabe

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Bildaufgabe: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-045 · Komplexe Universitätsaufgabe

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Komplexe Universitätsaufgabe: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-046 · Handschriftanalyse

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Handschriftanalyse: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-047 · Profilergänzung

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Profilergänzung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-048 · Fehlgeschlagene Anfragen

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Fehlgeschlagene Anfragen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-049 · Wiederholungsversuche

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Wiederholungsversuche: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-050 · 100 Nutzer

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 100 Nutzer: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-051 · 1.000 Nutzer

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 1.000 Nutzer: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-052 · 10.000 Nutzer

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 10.000 Nutzer: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-053 · 100.000 Nutzer

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 100.000 Nutzer: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-054 · OpenAI-Kosten

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: OpenAI-Kosten: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-055 · Supabase-Kosten

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Supabase-Kosten: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-056 · Datenbankkosten

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Datenbankkosten: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-057 · Storage

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Storage: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-058 · Datenübertragung

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Datenübertragung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-059 · SMTP

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: SMTP: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-060 · Google-Play-Gebühren

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Google-Play-Gebühren: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-061 · Umsatzsteuer, soweit anwendbar

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Umsatzsteuer, soweit anwendbar: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-062 · Kosten kostenloser Nutzer

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kosten kostenloser Nutzer: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-063 · Zahlungsrückerstattungen

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zahlungsrückerstattungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-064 · Missbrauch

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Missbrauch: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V08-065 · Durchschnittliche und maximale Nutzung

P0 · VERIFIED · Teststatus: Szenario- und Schwellenberechnungen mit Test-01-Messwerten und gekennzeichneten Annahmen, 14 lokale Tests.

Ziel: V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT

Komponenten: Play Billing, Android, Supabase  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Durchschnittliche und maximale Nutzung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT“ prüfen.

- Nachweis: reports/V08_MONETARISIERUNG.md
- Offen: Modellrechnung. Keine Preis- oder Steuerfreigabe. Keine neuen Modellmessungen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.
