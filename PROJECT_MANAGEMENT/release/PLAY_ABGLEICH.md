# HANDWRITING · Lokaler Abgleich für Google Play 1.0

29.12.2026 · ai_mode · **Keine Veröffentlichungsfreigabe.** Alle 35 Karten der Phase RELEASE_1_0 sind unten aufgeführt. Der Abgleich verwendet ausschließlich Projektdateien. Er enthält keine aktuelle Prüfung externer Vorgaben, der Play Console oder eines Betreiberkontos. Die Statusangaben beschreiben die lokale Beleglage und ersetzen keine Abnahme.

**Reihenfolge.** Zuerst klärt der Kontoinhaber den Play-Eintrag, Zugang und Versionscode. Die Produktleitung legt Zielgruppe, Länder, Cloud-Funktionen und Bezahlmodell fest. Der Betreiber bestätigt Kontakt, Datenverarbeitung und Löschung. Die Entwicklung gleicht das Backend im zugelassenen Ziel ab und erstellt nach Freigabe den Kandidaten. Nach Tests am endgültigen Paket, echten Pilotbeurteilungen und der Prüfung der dann geltenden Vorgaben entscheidet der Kontoinhaber über den nächsten Track. Upload und Veröffentlichung bleiben jeweils einer ausdrücklichen Freigabe vorbehalten.

## Konto und Paket

| Karte | Lokaler Nachweis und Status | Zuständigkeit und nächster Nachweis |
|---|---|---|
| RELEASE-001 | [Release-Checkliste](../09_RELEASE_CHECKLIST.md) · Gesamtfreigabe offen | Produktleitung und QA führen Testbericht, freigegebenes Bundle und Konsolenstatus für dieselbe Version zusammen. Aktuelle Vorgaben unmittelbar vor Einreichung erneut prüfen. |
| RELEASE-002 | [Externe Voraussetzungen](../10_EXTERNAL_REQUIREMENTS.md) · Kontozuordnung offen | Kontoinhaber bestätigt Entwicklerkonto, Kontotyp, Erstellungsdatum und Berechtigungen für den Eintrag. Keine Zugangsdaten ins Projekt übernehmen. |
| RELEASE-003 | [Betreiberfelder](privacy/de/Hilfe.md) · Identität unbestätigt | Kontoinhaber prüft den Verifizierungsstatus im vorgesehenen Konto. Nur Status, Prüfdatum und verbleibende Schritte dokumentieren. |
| RELEASE-004 | [Gradle](../../android/app/build.gradle.kts) und [Manifestnachweis](../test-results/release-manifest.txt) · Lokal übereinstimmend | Entwicklung behält com.handscript.app bei. Kontoinhaber vergleicht mit dem bestehenden Play-Eintrag. Debug- und isolierte Testkennungen ausschließen. |
| RELEASE-005 | [Versionsstand](../../android/app/build.gradle.kts) · 1.0.0 (6), Nummer für Cloud offen | Release-Verantwortliche prüfen bereits belegte Codes aller Tracks und archivierten Bundles. Höheren freien Code vor dem endgültigen Build festlegen. Das Beispiel 7 im Prüfer ist keine Reservierung. |
| RELEASE-006 | [Paketprüfung](preflight/README.md) · Upload-Zertifikat offen | Schlüsselverantwortliche vergleichen den öffentlichen SHA-256-Zertifikatsfingerabdruck mit dem vorgesehenen Upload-Zertifikat. Privaten Schlüssel und Passwörter ausschließlich im gesicherten Signierverfahren verwenden. |
| RELEASE-007 | [Signierungsaufgabe](../09_RELEASE_CHECKLIST.md) · Konsolenstatus unbekannt | Kontoinhaber bestätigt Play App Signing, App-Signaturzertifikat und Zuständigkeit für den Upload-Schlüssel getrennt. |
| RELEASE-008 | [Preflight](preflight/README.md) · Cloud-Paket fehlt | Entwicklung erzeugt erst nach Freigabe das signierte AAB, validiert es mit bundletool und prüft Signatur und SHA-256. Daraus Test-APK ableiten, Installations- und Updateversuch dokumentieren. Der lokale Prüfer deckt nur Struktur und Integrität ab. |
| RELEASE-009 | [Build-Konfiguration](../../android/app/build.gradle.kts) und [QA](../reports/V10_QUALITAET.md) · minSdk 26, targetSdk 36 lokal | Entwicklung vergleicht das finale Bundle mit der dann für App und Veröffentlichungszeitpunkt geltenden Ziel-API. Native Bibliotheken, 16-KiB-Lauf und verbleibende Lint-Befunde prüfen. |

## Daten, Nutzer und Inhalte

| Karte | Lokaler Nachweis und Status | Zuständigkeit und nächster Nachweis |
|---|---|---|
| RELEASE-010 | [Data Safety DE](privacy/de/Data-Safety.md) und [EN](privacy/en/Data-Safety.md) · Entwürfe | Datenschutzverantwortliche gleichen alle gleichzeitig verteilten Varianten mit Konto-, Diagnose-, Dokument-, Bild-, Melde- und gegebenenfalls Kaufdaten ab. Anbieterrollen und Speicherfristen belegen. |
| RELEASE-011 | [Datenschutz DE](privacy/de/Datenschutz.md) und [EN](privacy/en/Privacy.md) · Öffentliche URL fehlt | Betreiber vervollständigt Angaben, legt eine erreichbare HTML-Adresse fest und prüft die Übereinstimmung von App, Website und Store. Keine Datei wurde veröffentlicht. |
| RELEASE-012 | [Hilfeseite DE](privacy/de/Hilfe.md) und [EN](privacy/en/Help.md) · Kontakt fehlt | Supportleitung nennt ein betreutes Postfach und testet nach Freigabe den Empfang. Den gleichen Kontakt in Hilfe, Store und Datenschutz prüfen. |
| RELEASE-013 | [Rechtstexte DE](privacy/de/Nutzungsbedingungen.md) und [EN](privacy/en/Terms.md) · Betreiber offen | Betreiber ergänzt rechtlichen Namen, Anschrift, Vertretung, gegebenenfalls Registerangaben und verantwortliche Kontaktstelle. Mit Kontoverifizierung abgleichen. |
| RELEASE-014 | [Löschung DE](privacy/de/Loeschung.md), [EN](privacy/en/Deletion.md) und [Backend](../reports/V07_BACKEND.md) · Externer Anfrageweg fehlt | Betreiber stellt einen betreuten Löschweg ohne Neuinstallation bereit. QA prüft beide Wege im freigegebenen Testziel einschließlich Kontodaten, Sitzungen, Meldungen, Sicherungen und separat verbleibender lokaler Dateien. |
| RELEASE-015 | [Inhaltsbeschreibung](../reports/V11_STORE.md) · Keine Einstufung dokumentiert | Produktleitung beantwortet den Inhaltsfragebogen für die konkrete Variante einschließlich erzeugter KI-Inhalte. Ergebnis je Land festhalten. |
| RELEASE-016 | [Zielgruppenhypothesen](../marketing/LAUNCH.md) und [Datenschutzprüfung](../reports/V09_DATENSCHUTZ.md) · Entscheidung fehlt | Produktleitung legt Altersgruppen und Länder anhand der tatsächlichen Ansprache fest. Minderjährige und die Eignung der eingesetzten Dienste gesondert beurteilen. |
| RELEASE-017 | [Ablauf DE](pilot/DE.md) und [EN](pilot/EN.md) · Prüferanleitung ausstehend | QA erstellt für die endgültige Version getrennte Schritte für lokale Nutzung, Konto, Aufgabenbild, KI-Lösung, Schriftzuordnung, Meldung, Export und ggf. Bezahlschranke. Mit neutralem Material vollständig durchspielen. |
| RELEASE-018 | [Auth-Nachweis](../reports/V07_BACKEND.md) · Kein freigegebener Prüferzugang | Betreiber gibt einen separaten Prüferzugang mit Testinhalten und ausreichendem Kontingent frei. Erreichbarkeit, Anmeldung und Rücksetzung prüfen. Zugang nur über den vorgesehenen geschützten Kanal bereitstellen. |
| RELEASE-019 | [Zusammengeführtes Manifest](../test-results/release-manifest.txt) · Zwischenstand | Entwicklung prüft Internet, Netzwerkstatus und app-interne Empfängerberechtigung am finalen AAB. Der Nachweis zeigt optionale Kamera-Hardware und keine allgemeine Kamera-, Speicher- oder Kaufberechtigung. Bei Billing erneut abgleichen. |
| RELEASE-020 | [KI-Meldungen und Schutzmaßnahmen](../reports/V09_DATENSCHUTZ.md) und [V3-Nachweis](../reports/V03_SPRACHE.md) · Teilprüfung | Betreiber benennt Moderationsverantwortliche und Bearbeitungsweg. QA prüft problematische Antworten und Schriftzuordnungen bis zur Bearbeitung. Modellqualität und reale Kosten im freigegebenen Testziel prüfen. |
| RELEASE-021 | [Kalkulation](../reports/V08_MONETARISIERUNG.md), [Annahmen](../research/monetization/plan.json) und [Szenarien](../research/monetization/scenarios.csv) · Keine Produktfreigabe | Produktleitung entscheidet über Bezahlstart, Produkt-IDs, Preise, Länder, Limits und Kostenbudget. 4,99 € monatlich und 39,99 € jährlich sind Modellannahmen. Die Prognose empfiehlt, das Jahresangebot zurückzustellen. Vor einer Aktivierung Kauf, Bestätigung, Berechtigung, Wiederherstellung und Erstattung testen. |

## Store und Verteilung

| Karte | Lokaler Nachweis und Status | Zuständigkeit und nächster Nachweis |
|---|---|---|
| RELEASE-022 | [Store-Übersicht](../reports/V11_STORE.md) · Entwurf | Produktleitung bestätigt Name, Kategorie, Sprachen und sichtbaren Funktionsumfang. Die aktuelle Arbeitsfassung liegt im Marketingordner. Die [ältere Offline-Vorlage](../../release/play/README.md) bleibt Archiv. |
| RELEASE-023 | [Titel](../marketing/play-de/title.txt), [Kurztext](../marketing/play-de/short.txt), [Haupttext](../marketing/play-de/full.txt), [Cloud-Zusatz](../marketing/play-de/cloud.txt) · Deutsch vorbereitet | Redaktion übernimmt den Zusatz nur bei geprüfter Luna-Funktion. Aussagen zu Konto, Kosten und lokalen Funktionen mit dem finalen Build vergleichen. |
| RELEASE-024 | [Title](../marketing/play-en/title.txt), [Short](../marketing/play-en/short.txt), [Full](../marketing/play-en/full.txt), [Cloud](../marketing/play-en/cloud.txt) · Englisch vorbereitet | Englische Redaktion gleicht Aussagen, Begriffe und Schaltflächen mit App und deutscher Freigabefassung ab. |
| RELEASE-025 | [Galerie](../marketing/screens/index.html) · Debug-Material | QA nimmt Telefon- und Tabletansichten mit neutralen Daten in beiden Sprachen im finalen Build neu auf. Keine Kontodetails, privaten Proben oder unfreigegebenen Funktionen zeigen. |
| RELEASE-026 | [Grafik DE](../marketing/play-de/feature.png) und [EN](../marketing/play-en/feature.png) · Entwürfe | Design prüft die abgebildete Variante und die verwendeten Rechte. Bei geändertem Funktionsumfang beide Grafikfassungen neu erzeugen. |
| RELEASE-027 | [Versionshinweise DE](../marketing/play-de/notes.txt) und [EN](../marketing/play-en/notes.txt) · Entwürfe | Redaktion prüft Unterschiede zur tatsächlich verteilten Vorversion. Hinweise dem bestätigten Code zuordnen und verfügbare Cloud-Neuerungen in beiden Sprachen ergänzen. |
| RELEASE-028 | [Lokale Testmatrix](../08_TEST_MATRIX.md) · Kein interner Play-Test belegt | Kontoinhaber entscheidet über Track und Testgruppe. Nach ausdrücklicher Upload-Freigabe vom Track installieren, Update, Offline-Start und serverabhängige Funktionen prüfen und protokollieren. |
| RELEASE-029 | [Kontotyp und Testbedingungen](../10_EXTERNAL_REQUIREMENTS.md) sowie [Pilotplan](pilot/PILOT.md) · Anwendbarkeit offen | Kontoinhaber prüft für den Eintrag, ob die in der Roadmap genannte Bedingung von zwölf Testpersonen über 14 Tage greift. Konkrete Vorgabe, Start, Dauer und Teilnahme in der Console dokumentieren. Das lokale Pilotformular belegt keine Track-Teilnahme. |
| RELEASE-030 | [Freigabestand](../09_RELEASE_CHECKLIST.md) · Kein Produktionszugriff belegt | Kontoinhaber prüft Zugang, gegebenenfalls erforderlichen Antrag, Rückmeldung und offene Aufgaben. Erst nach dokumentierter Entscheidung und ausdrücklicher Freigabe fortfahren. |

## Nachweisführung für externe Schritte

| Karte | Umsetzung und verbleibender Schritt |
|---|---|
| RELEASE-031 | Die Tabellen verweisen direkt auf lokale Arbeitsstände. [Externe Voraussetzungen](../10_EXTERNAL_REQUIREMENTS.md) enthalten frühere Quellen. Der Kontoinhaber ergänzt verifizierte, eintragsspezifische Konsolenverweise vor Ausführung. |
| RELEASE-032 | Der [Entwurf des Prüfzugangs](PRUEFZUGANG.md) enthält den App-Ablauf in DE und EN. Zugänge und die tatsächlichen Schritte der Console bleiben bis zur Varianten- und Kontowahl offen. |
| RELEASE-033 | Benötigte Eingaben stehen je Zeile. Ausstehend sind insbesondere Kontotyp und -datum, freier Code, öffentliche Zertifikatsfingerabdrücke, Anbieterdaten, öffentliche URLs, Testzugang und Tarifentscheidung. |
| RELEASE-034 | Zuständigkeiten sind Rollen. Die Projektleitung benennt die tatsächlich verantwortlichen Personen für Play, Schlüssel, Betrieb, Datenschutz, Produkt, Redaktion, Support und QA. |
| RELEASE-035 | Der lokale Status steht je Zeile. Bei der Übernahme in die Veröffentlichung je Nachweis Datum, Version, zuständige Rolle und Ergebnis ergänzen. Keine Zugangsdaten, Anmeldelinks oder Testerdaten ablegen. |

**Abgleichgrenze.** Die 35 Karten-IDs wurden mit der Phase im [Aufgabenbestand](../tasks.json) verglichen und die direkten lokalen Verweise in dieser Datei auf Existenz geprüft. Keine externen Seiten aufgerufen, keine Kontodaten eingesehen und kein Release-Artefakt erzeugt.
