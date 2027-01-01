# HANDWRITING – MASTER DEVELOPMENT & RELEASE ROADMAP

## 01.01.2027 · Verbindlicher Onlinebetrieb

[Produktauftrag](PRODUCT_FLOW.md) hat Vorrang. V07-050 bis V07-055 ersetzen Gastbetrieb, Offline-Zugang und freiwillige Gerätesicherung. Frühere Abnahmen bleiben historische Befunde.

## Fortschreibung vom 30.12.2026 · Konten im Hauptprojekt

Die lokale Freigabe für V07-002 ist mit [Konten 10](reports/V07_KONTEN.md) abgeschlossen. V07-001, V07-017 und V07-028 bleiben für die tatsächliche Umgebung offen. Nach der Kontoabnahme folgten die [Korrektur für aktive Kaufprüfungen](reports/V08_RTDN.md), der [Durchlauf mit 100 PDF-Dateien](test-results/accounts/corpus.json), [Schrifterkennung](reports/V04_KONTROLLSEITEN.md), [Fachaufgaben](reports/V05_FACHBLAETTER.md), Speichermangel, Netzabbruch und Bedienflächen. Die [Test-APK](../release/accounts-10/INSTALLATION.md) ist eine lokale Laborversion. Die vorliegende [lokale Kontovorschau 9](AUTH_NIGHT_SHIFT/TEST_RESULTS.md) ist Arbeitsgrundlage. Ihre Dateien sind bereits im Hauptprojekt. Für den weiteren Stand gelten zentral [Aufgaben](04_TASK_BOARD.md), [Übergabe](14_SESSION_HANDOVER.md) und [Betreiberentscheidungen](MOUDY_TODO.md). Die Reihenfolge für die Abnahme ist der lokale E-Mail-Ablauf mit echter Auth- und Postfachsoftware, anschließend die getrennte Betriebsfreigabe für SMTP und Zielsystem. Die bisherigen Freigabe- und Kostengrenzen gelten fort.

## Ursprünglicher Entwicklungsauftrag

Du übernimmst ab sofort die weitere technische Entwicklung,
Qualitätssicherung, Produktoptimierung und Vorbereitung
der kommerziellen Veröffentlichung meiner Android-App
HANDWRITING.

Projektverzeichnis:

C:\handwriting

Supabase Project Ref:

rxdujzuesgdrbpaaztwu

Android Package:

com.handscript.app

Unterstützte Sprachen:

- Deutsch
- Englisch

Die App ist bereits weit entwickelt. Untersuche den
tatsächlichen Projektstand vollständig, bevor du Änderungen
vornimmst.

Deine Aufgabe ist es, die bestehende Anwendung schrittweise
zu einem professionellen, stabilen, wirtschaftlichen und
veröffentlichungsfähigen Produkt weiterzuentwickeln.

Arbeite wie ein erfahrenes Produktentwicklungsteam mit
folgenden Kompetenzen:

- Senior Android Development
- Kotlin
- Jetpack Compose
- Software Architecture
- Backend Development
- Supabase
- PostgreSQL
- Cloud Infrastructure
- Artificial Intelligence
- Computer Vision
- Handwriting Recognition
- Handwriting Synthesis
- PDF Processing
- UX/UI Design
- Mobile App Marketing
- Subscription Economics
- Quality Assurance
- Automated Testing
- Application Security
- Privacy Engineering
- Google Play Release Management

Arbeite eigenständig und behalte stets das Gesamtprodukt
im Blick.

Das oberste Ziel ist eine einfach bedienbare App, die
tatsächlich von echten Menschen verwendet werden kann.

============================================================
0. DAUERHAFTES PROJEKTMANAGEMENT UND FORTSCHRITTSSPEICHER
============================================================

Das ist deine allererste Aufgabe.

Erstelle im Projektstamm folgenden Ordner:

C:\handwriting\PROJECT_MANAGEMENT\

Erstelle darin folgende Struktur:

PROJECT_MANAGEMENT/
│
├── 00_START_HERE.md
├── 01_MASTER_ROADMAP.md
├── 02_CURRENT_STATUS.md
├── 03_NEXT_ACTION.md
├── 04_TASK_BOARD.md
├── 05_DECISIONS.md
├── 06_KNOWN_ISSUES.md
├── 07_CHANGELOG.md
├── 08_TEST_MATRIX.md
├── 09_RELEASE_CHECKLIST.md
├── 10_EXTERNAL_REQUIREMENTS.md
├── 11_COST_ANALYSIS.md
├── 12_ARCHITECTURE.md
├── 13_PRODUCT_REQUIREMENTS.md
├── 14_SESSION_HANDOVER.md
├── 15_RISKS.md
├── 16_CONTINUE_PROMPT.txt
├── PROJECT_STATE.json
│
├── phases/
├── reports/
├── screenshots/
├── comparisons/
├── test-results/
├── research/
├── marketing/
└── release/

Erstelle zusätzlich im Projektstamm:

HANDWRITING_MASTER.md

Diese Datei muss direkt auf den Projektmanagement-Ordner
und den aktuellen Fortschritt verweisen.

Falls bereits eine AGENTS.md existiert, ergänze dort
kompatible Hinweise zur Fortsetzung dieses Projekts.

Falls keine existiert, erstelle eine kurze AGENTS.md mit
projektbezogenen Entwicklungs- und Fortsetzungshinweisen.

Bestehende Anweisungen und Dokumentationen erhalten.

Die vorhandene HANDWRITING_FORTSCHRITT.md bleibt erhalten
und wird weiterhin aktualisiert.

------------------------------------------------------------
0.1 MASTER ROADMAP
------------------------------------------------------------

Speichere die vollständige Roadmap aus diesem Auftrag
dauerhaft in:

01_MASTER_ROADMAP.md

Übernimm alle Anforderungen, Details, Phasen,
Abnahmekriterien, technischen Ziele und offenen Punkte.

Erstelle keine stark verkürzte Zusammenfassung.

Jede Phase erhält zusätzlich eine eigene Datei unter phases/.

Beispiel:

V03_NATURAL_ANSWERS.md
V04_HANDWRITING_ENGINE.md
V05_ADVANCED_INPUT.md
V06_USER_EXPERIENCE.md
V07_BACKEND_AUTH.md
V08_MONETIZATION.md
V09_PRIVACY_SECURITY.md
V10_QUALITY_ASSURANCE.md
V11_MARKETING.md
RC01_CLOUD.md
RC02_CLOUD.md
RELEASE_1_0.md

Jede einzelne Aufgabe benötigt eine eindeutige ID.

Beispiel:

V04-001
V04-002
V04-003

Jede Aufgabe enthält:

- ID
- Beschreibung
- Ziel
- Priorität
- Abhängigkeiten
- Betroffene Komponenten
- Implementierungsstatus
- Teststatus
- Abnahmekriterien
- Nachweise
- Offene Probleme
- Nächster konkreter Schritt

------------------------------------------------------------
0.2 STATUSSYSTEM
------------------------------------------------------------

Verwende folgende Zustände:

TODO
IN_PROGRESS
IMPLEMENTED
TESTING
VERIFIED
BLOCKED
NEEDS_USER
DEFERRED

VERIFIED darf nur verwendet werden, wenn die betreffende
Funktion tatsächlich überprüft wurde und entsprechende
Nachweise vorhanden sind.

Implementierung und Verifikation sind getrennt zu behandeln.

Berechne den Fortschritt aus den tatsächlich abgeschlossenen
Aufgaben und dokumentiere die Berechnungsgrundlage.

Erfinde keine Fortschrittswerte.

------------------------------------------------------------
0.3 AUTOMATISCHE FORTSETZUNG NACH KONTEXTLIMIT
------------------------------------------------------------

Dieser Abschnitt besitzt höchste Priorität.

Verlasse dich niemals ausschließlich auf deinen Chatverlauf
oder dein internes Kontextfenster.

Der aktuelle Projektstand muss jederzeit aus den Dateien
im Projektmanagement-Ordner rekonstruierbar sein.

Aktualisiere den Fortschritt:

- Zu Beginn jeder Arbeitssitzung
- Vor Beginn einer größeren Aufgabe
- Nach jeder abgeschlossenen Teilaufgabe
- Nach jeder wesentlichen Codeänderung
- Nach jedem relevanten Testdurchlauf
- Nach jeder Architekturentscheidung
- Beim Auftreten eines Blockers
- Vor längeren Builds
- Nach längeren Builds
- Vor dem Ende einer Arbeitssitzung
- Während längerer Arbeiten regelmäßig

Warte mit der Dokumentation niemals bis zum Schluss.

Aktualisiere insbesondere:

02_CURRENT_STATUS.md
03_NEXT_ACTION.md
04_TASK_BOARD.md
14_SESSION_HANDOVER.md
PROJECT_STATE.json

Verwende für PROJECT_STATE.json mindestens folgende Struktur:

{
  "project": "HANDWRITING",
  "current_phase": "",
  "current_task": "",
  "current_subtask": "",
  "status": "",
  "branch": "",
  "last_known_commit": "",
  "working_tree_summary": "",
  "last_completed_task": "",
  "last_verified_task": "",
  "modified_files": [],
  "important_files": [],
  "last_successful_command": "",
  "last_failed_command": "",
  "last_test_results": [],
  "open_problems": [],
  "blocked_tasks": [],
  "pending_user_actions": [],
  "next_action": "",
  "next_command": "",
  "remaining_authorized_budget_usd": null,
  "last_updated": ""
}

Fülle diese Felder mit tatsächlichen Daten.

Keine API-Schlüssel, Passwörter, Zugriffstokens,
personenbezogenen Dokumente oder sonstigen Secrets
in diesen Dateien speichern.

Aktualisiere die wichtigsten Statusdateien zuverlässig
und möglichst atomar.

------------------------------------------------------------
0.4 VORGEHEN BEI EINEM NEUEN CHAT
------------------------------------------------------------

Bei jeder zukünftigen Arbeitssitzung:

1. Lies HANDWRITING_MASTER.md.
2. Lies PROJECT_MANAGEMENT/00_START_HERE.md.
3. Lies die aktuelle PROJECT_STATE.json.
4. Lies 02_CURRENT_STATUS.md.
5. Lies 03_NEXT_ACTION.md.
6. Lies 14_SESSION_HANDOVER.md.
7. Lies die aktuelle Phasendokumentation.
8. Prüfe Git-Status, Branch und tatsächlichen Diff.
9. Gleiche dokumentierten und tatsächlichen Stand ab.
10. Setze die nächste offene ausführbare Aufgabe fort.

Keine vollständige Neuentwicklung beginnen.

Keine bereits verifizierten Aufgaben ohne konkreten
Grund erneut durchführen.

Wenn eine Codeänderung bestehende Funktionen betrifft,
die erforderlichen Regressionstests wiederholen.

Erstelle in 16_CONTINUE_PROMPT.txt einen kurzen,
dauerhaft verwendbaren Fortsetzungsprompt.

============================================================
1. BESTANDSAUFNAHME UND PRODUKT-AUDIT
============================================================

Nach Erstellung des Fortschrittssystems beginnt unmittelbar
die tatsächliche Arbeit.

Untersuche das gesamte vorhandene Projekt.

Insbesondere:

- README.md
- AGENTS.md
- HANDWRITING_FORTSCHRITT.md
- SUPABASE_PRODUCTION_STATUS.md
- PILOT.md
- TECHNOLOGIE.md
- Vorhandene Release-Dokumentationen
- Vorhandene Marketingberichte
- Vorhandene Testberichte
- HANDWRITING_Test_01
- Ergebnis_V2
- Ergebnis_V3, falls vorhanden
- HANDWRITING_DATA
- HANDWRITING_100, falls vorhanden
- Android-Quellcode
- Backend-Quellcode
- Datenbankmigrationen
- Supabase Edge Functions
- Gradle-Konfiguration
- Manifeste
- Abhängigkeiten
- Lokale Datenspeicherung
- Bestehende Tests
- Vorhandene Build-Varianten
- Vorhandene Dokumentationsskripte

Prüfe, welche Anforderungen bereits vorhanden sind,
welche teilweise implementiert wurden und welche
vollständig fehlen.

Erhalte alle funktionierenden Komponenten.

Keine pauschale Neuentwicklung.
Keine unnötige Migration auf neue Frameworks.
Keine Entfernung bestehender Funktionen ohne Begründung.

------------------------------------------------------------
1.1 VOLLSTÄNDIGER VISUELLER PRODUKT-AUDIT
------------------------------------------------------------

Starte die aktuelle App auf einem isolierten Android-Emulator.

Prüfe sämtliche erreichbaren Seiten.

- Splashscreen
- Onboarding
- Startseite
- Registrierung
- Anmeldung
- Passwort vergessen
- Profil
- Handschrifteinrichtung
- Vorlagenauswahl
- Schriftprobenimport
- Schrifterkennung
- PDF-Import
- PDF-Vorschau
- Stiloptionen
- Aufgabenlöser
- Dokumentenübersicht
- Einstellungen
- Datenschutz
- Fehlermeldungen
- Premiumseite
- Abonnementverwaltung
- Export
- Teilen
- Kontolöschung

Prüfe jeden erreichbaren Button und jeden relevanten
Navigationspfad.

Verwende ausschließlich isolierte Testdaten und Testkonten.

Keine echten Käufe oder Löschungen persönlicher Konten.

Erstelle echte Screenshots der App.

Prüfe zusätzlich:

- Kleine Displays
- Große Displays
- Tablets
- Hochformat
- Querformat
- Systemschriftvergrößerung
- Dunkelmodus
- Deutsche Sprache
- Englische Sprache
- Leere Zustände
- Ladezustände
- Fehlerzustände
- Offlinezustände

Erstelle unter reports/:

INITIAL_PRODUCT_AUDIT.md

Erstelle zusätzlich eine lokal navigierbare HTML-Galerie
aller Screenshots.

Bewerte die App aus Sicht eines neuen Nutzers,
eines wiederkehrenden Nutzers und eines zahlenden Kunden.

Dokumentiere konkrete Probleme mit Screenshot,
betroffener Datei und Verbesserungsvorschlag.

Beginne nach dem Audit direkt mit der Umsetzung.

============================================================
2. PRODUKTVISION UND GRUNDREGELN
============================================================

HANDWRITING ist eine zweisprachige Android-App für:

1. Persönliche Handschrifterkennung
2. Umwandlung getippter PDFs in Handschrift
3. KI-gestützte Bearbeitung und Erklärung von Aufgaben
4. Erstellung persönlicher handschriftlicher Lernunterlagen
5. Export und Verwaltung fertiger PDFs

Zielgruppen:

- Schüler
- Studenten
- Auszubildende
- Berufstätige
- Nutzer digitaler Notizbücher
- Nutzer von Tablets und digitalen Stiften

Die App soll extrem einfach bleiben.

Der Nutzer soll keine technischen Kenntnisse benötigen.

Keine verpflichtende manuelle Texteingabe für die
Dokumenterstellung.

Keine verpflichtende Schreibfläche innerhalb der App.

Die Handschrift wird über externe Schriftproben eingerichtet.

Die Aufgaben werden über PDF oder Bilder bereitgestellt.

Der Nutzer soll mit möglichst wenigen Schritten vom
Startbildschirm zum fertigen Ergebnis gelangen.

Die Anwendung muss vollständig auf Deutsch und Englisch
verfügbar sein.

Keine unnötige Überladung der Benutzeroberfläche.

============================================================
V3 – NATÜRLICHE KI-ANTWORTEN
============================================================

Prüfe zuerst, welcher Stand von V3 bereits umgesetzt wurde.

Die bisherigen Verbesserungen aus V2 müssen erhalten bleiben.

Ziele:

- Natürliche Formulierungen
- Kürzere und verständlichere Antworten
- Weniger unnötige Erklärungen
- Keine überflüssigen Chatbot-Floskeln
- Keine Wiederholung der Aufgabenstellung
- Keine mehrfachen identischen Rechenergebnisse
- Keine unnötigen Überschriften
- Keine übertriebene Formatierung
- Sinnvolle Satzlängen
- Fachlich korrekte Lösungen
- Erkennung des Bildungsniveaus
- Erkennung des Aufgabenoperators
- Deutsch und Englisch

Vermeide in gewöhnlicher Prosa möglichst:

- Semikolons
- Doppelte Bindestriche
- Lange Gedankenstriche
- Künstliche Übergangsformulierungen
- Unnötige Zusammenfassungen
- Übermäßige Klammerausdrücke
- Dekorative Sonderzeichen

Mathematische Zeichen, Programmcode, negative Zahlen,
notwendige Bindestriche und fachliche Schreibweisen
müssen korrekt erhalten bleiben.

Antworten müssen zum Fach passen:

Mathematik:
Kurze Rechenwege und korrekte Ergebnisse.

Physik:
Formel, Einsetzen, Ergebnis und Einheit.

Informatik:
Verständliche technische Erklärung und korrekter Code.

Deutsch:
Natürlich formulierter Fließtext.

Englisch:
Dem Sprachniveau entsprechende Formulierungen.

Geschichte:
Nachvollziehbare Argumentation.

Biologie:
Korrekte Fachbegriffe und verständliche Erklärungen.

Beweise:
Vollständige logische und mathematische Begründungen.

Berücksichtige folgende Aufgabenoperatoren:

- Nenne
- Berechne
- Bestimme
- Erkläre
- Begründe
- Beschreibe
- Vergleiche
- Diskutiere
- Analysiere
- Beweise
- Skizziere
- Fasse zusammen

Optimiere den Systemprompt für niedrige Betriebskosten.

- Kompakte statische Anweisungen
- Dynamische Fachregeln
- Keine unnötigen Zusatzanfragen
- Keine unnötigen Ausgabe-Tokens
- Nutzung sinnvoller Cachemöglichkeiten
- Deterministische lokale Formatprüfung

Der vollständige Entwicklungsauftrag darf nicht als
Systemprompt an die OpenAI API übertragen werden.

Prüfe die Ursache der vier verworfenen Modellversuche
aus dem ersten Entwicklungstest.

Vergleiche bei einer autorisierten Live-Abnahme:

- Tatsächliche V2-Antwort
- Tatsächliche V3-Antwort
- Eingabetokens
- Ausgabetokens
- Kosten
- Laufzeit
- Fachliche Richtigkeit
- Sprachqualität
- PDF-Ergebnis

Eine neue KI-Antwort ist für die tatsächliche Abnahme
der Promptänderungen erforderlich.

Verwende ausschließlich das noch verfügbare,
bereits ausdrücklich autorisierte Testbudget.

Bei fehlendem Budget alle lokalen Arbeiten fortsetzen.

============================================================
V4 – HANDSCHRIFTERKENNUNG UND SCHRIFTTECHNOLOGIE
============================================================

Diese Phase besitzt höchste technische Priorität.

Der letzte bekannte Vergleichstest ergab:

- 427 gesetzte Zeichen
- 244 Zeichen aus Schriftproben
- 183 angenäherte Zeichen
- 52 gespeicherte Einzelproben
- 25 unterschiedliche Zeichen
- 14 Wortformen

Prüfe diese Angaben am aktuellen Stand.

Untersuche, warum trotz einer mehrseitigen Schriftprobe
relativ wenige unterschiedliche Zeichen übernommen werden.

------------------------------------------------------------
V4.1 SCHRIFTPROBEN VERBESSERN
------------------------------------------------------------

Implementiere oder optimiere:

- Automatische Qualitätsbewertung
- Schärfeerkennung
- Kontrastnormalisierung
- Perspektivkorrektur
- Entfernung störender Schatten
- Entfernung von Papierlinien
- Erkennung karierter Hintergründe
- Erkennung von Tintenfarben
- Seitenausrichtung
- Zeilensegmentierung
- Wortsegmentierung
- Einzelzeichenerkennung
- Erkennung verbundener Schreibschrift
- Erkennung mathematischer Symbole
- Trennung von Text und Zeichnungen
- Mehrseitige Schriftproben
- Zusammenführung mehrerer Proben
- Erkennung tatsächlicher Duplikate
- Bewertung der Zuordnungssicherheit

Unterscheide zwischen:

- Sicher erkannten Zeichen
- Unsicheren Zeichen
- Nicht erkannten Zeichen
- Angenäherten Zeichen
- Persönlichen Wortbildern
- Persönlichen Buchstabenverbindungen

Vermeide falsche Zuordnungen.

Erhalte mehrere unterschiedliche echte Varianten.

Untersuche bestehende Begrenzungen der Variantenanzahl.

------------------------------------------------------------
V4.2 INTELLIGENTE PROFILABDECKUNG
------------------------------------------------------------

Zeige dem Nutzer verständlich:

- Wie gut seine Handschrift erkannt wurde
- Welche wichtigen Zeichen fehlen
- Ob die Probe für Text ausreicht
- Ob die Probe für Mathematik ausreicht
- Welche Ergänzungen den größten Nutzen bringen

Ermögliche eine gezielte Ergänzung fehlender Zeichen.

Generiere bei Bedarf eine individuelle PDF-Vorlage,
die ausschließlich relevante fehlende Zeichen enthält.

Diese Vorlage soll außerhalb der App ausgefüllt und
anschließend erneut importiert werden können.

Bestehende Schriftproben müssen erhalten bleiben.

Keine unnötigen technischen Meldungen.

Keine erfundenen Prozentangaben.

------------------------------------------------------------
V4.3 NATÜRLICHE HANDSCHRIFTSYNTHESE
------------------------------------------------------------

Erhalte die Verbesserungen aus V2:

- SampleSkeleton.kt
- OpticalInk.kt
- TraceProfile.kt
- NaturalWriting.kt
- Paper.kt
- PaperPainter.kt
- SolutionSheet.kt
- SolutionTable.kt

Passe Dateipfade an den tatsächlichen Projektstand an.

Verbessere:

- Individuelle Buchstabenformen
- Oberlängen
- Unterlängen
- Kleinbuchstabenhöhe
- Ziffernhöhe
- Grundneigung
- Bogenformen
- Schleifen
- Strichansätze
- Strichenden
- Verbindungen zwischen Buchstaben
- Abstand innerhalb eines Wortes
- Abstand zwischen Wörtern
- Grundlinienbewegung
- Natürliche Zeilenanfänge
- Rhythmus innerhalb längerer Wörter
- Unterschiedliche Wortpositionen
- Satzanfänge
- Doppelbuchstaben
- Persönliche Schreibgewohnheiten

Die Variation soll tatsächliche Konturen verändern.

Vermeide bloße Wiederholung derselben Form mit
minimaler Drehung oder Skalierung.

Vermeide gleichzeitig übertriebene Zufallsbewegungen.

Alle Zeichen müssen wie mit demselben Stift
geschrieben wirken.

Erhalte einheitliche Strichstärken und Kantenschärfen.

Simuliere Schreibdruck nur im fachlich sinnvollen Umfang.

Aus statischen PDFs lassen sich Geschwindigkeit,
Druck und Strichreihenfolge lediglich annähern.

Diese Grenzen müssen technisch und im Marketing
ehrlich berücksichtigt werden.

------------------------------------------------------------
V4.4 REFERENZDATENBANK
------------------------------------------------------------

Untersuche die vorhandene Sammlung HANDWRITING_100.

Die Sammlung enthält ungefähr:

- 20 deutsche Mitschriften
- 10 englische Mitschriften
- 20 Mathematikseiten
- 20 Übungslösungen
- 10 Tabellen
- 10 Formeln und Diagramme
- 10 unterschiedliche Stilbeispiele

Prüfe das vorhandene manifest.json und die Quellenliste.

Unterscheide Anzahl der Seiten, Anzahl der Quellen
und Anzahl tatsächlich unterschiedlicher Handschriften.

Erstelle eine geeignete Architektur zur Verwaltung
von Referenzmerkmalen.

Mögliche Komponenten:

- handwriting_references
- handwriting_features
- writing_styles
- layout_patterns
- letter_variants
- math_patterns
- reference_licenses
- quality_scores

Verwende bestehende Tabellen, wenn diese geeignet sind.

Analysiere nach Möglichkeit:

- Buchstabenproportionen
- Strichbreiten
- Neigungswinkel
- Buchstabenverbindungen
- Wortabstände
- Zeilenabstände
- Seitenränder
- Überschriftenverhältnisse
- Tabellenaufbau
- Mathematische Schreibweisen

Prüfe vor produktiver Nutzung jede Quelle hinsichtlich
Lizenz, Herkunft und erlaubter kommerzieller Verwendung.

Die Referenzdatenbank soll allgemeine Schriftmerkmale
und Layoutmuster bereitstellen.

Keine ungeprüfte Übernahme fremder persönlicher
Schriftprofile in die kommerzielle App.

Keine automatische Aufnahme privater Nutzerhandschriften.

Keine vollständige Übertragung der Referenzdatenbank
bei jeder KI-Anfrage.

Keine kostenpflichtige Massenanalyse ohne Freigabe.

Die persönliche Handschrift des Nutzers hat Vorrang.

------------------------------------------------------------
V4.5 ABNAHME
------------------------------------------------------------

Vergleiche Vorher-Nachher-Ergebnisse mit:

- Zehn kleinen n
- Zehn Zweien
- Zehn Nullen
- Wiederholten Wörtern
- Deutschen Umlauten
- Englischen Wörtern
- Zahlen
- Uhrzeiten
- Tabellen
- Brüchen
- Formeln
- Längeren Absätzen

Dokumentiere:

- Echte Varianten
- Erzeugte Varianten
- Profilabdeckung
- Strichbreite
- Grundlinienabweichung
- Lesbarkeit
- Wiedererkennbarkeit
- Fehlerhafte Zuordnungen

Verwende unabhängige Vergleichsseiten.

============================================================
V5 – BILDERKENNUNG UND KOMPLEXE AUFGABEN
============================================================

Erweitere die unterstützten Eingabeformate.

Ziel:

- PDF hochladen
- Foto aufnehmen
- Bild aus Galerie auswählen
- Screenshot importieren
- Mehrere Bilder zusammenfügen
- Mehrseitige Aufgaben hochladen
- Dokumente über Android Teilen empfangen

Implementiere bei Bedarf:

- Automatische Dokumentenerkennung
- Automatisches Zuschneiden
- Manuelle Korrektur des Ausschnitts
- Perspektivkorrektur
- Drehung
- Schattenkorrektur
- Beleuchtungsverbesserung
- Schärfebewertung
- Seitenreihenfolge
- Bildkomprimierung
- Vorschau vor Übertragung

Beachte Android Photo Picker und minimale Berechtigungen.

Keine unnötigen Zugriffe auf andere persönliche Dateien.

KI-Analyse erfolgt über das bestehende Cloud-Backend.

Keine neue lokale generative KI.

Bestehende lokale PDF-Verarbeitung und Bildoptimierung
dürfen zur Kosten- und Qualitätsverbesserung genutzt werden.

------------------------------------------------------------
V5.1 KOMPLEXE AUFGABENARTEN
------------------------------------------------------------

Prüfe und verbessere:

- Einfache Mathematik
- Dezimalzahlen
- Negative Zahlen
- Prozentrechnung
- Bruchrechnung
- Gleichungen
- Gleichungssysteme
- Potenzen
- Wurzeln
- Integralrechnung
- Differentialrechnung
- Matrizen
- Vektoren
- Statistik
- Wahrscheinlichkeitsrechnung
- Geometrie
- Physik
- Chemie
- Biologie
- Geschichte
- Deutsch
- Englisch
- Informatik
- Programmierung
- Universitätsaufgaben
- Mehrseitige Aufgabenstellungen
- Aufgaben mit Bildern
- Textaufgaben
- Tabellen
- Diagramme
- Koordinatensysteme
- Mathematische Beweise

Prüfe die Grenzen des bestehenden PDF-Renderers.

Erweitere ihn bei Bedarf um einen strukturierten
mathematischen Layout- und Diagrammrenderer.

Vermeide erfundene Zeichnungen oder falsche Ergebnisse.

Bei unleserlichen oder unvollständigen Aufgaben
verständlich auf das Problem hinweisen.

------------------------------------------------------------
V5.2 ANTWORTMODI
------------------------------------------------------------

Implementiere drei einfache Modi:

1. Nur Ergebnis
2. Mit Lösungsweg
3. Ausführlich erklärt

Standard:

Mit Lösungsweg

Wenn die Aufgabenstellung ausdrücklich eine Begründung
oder einen vollständigen Rechenweg verlangt, muss die
App diesen berücksichtigen.

Die Auswahl soll leicht erreichbar sein und keine
zusätzliche komplizierte Einrichtung verursachen.

============================================================
V6 – USER EXPERIENCE UND PRODUKTDESIGN
============================================================

Die App soll modern, hochwertig und intuitiv wirken.

Keine unnötige Komplexität.

Erhalte die vorhandene visuelle Identität, sofern
sie sich im Audit bewährt.

------------------------------------------------------------
V6.1 STARTSEITE
------------------------------------------------------------

Die wichtigsten Funktionen:

1. PDF umwandeln
2. Aufgaben lösen
3. Meine Handschrift
4. Meine Dokumente

Prüfe folgende einfache Navigation:

- Start
- Dokumente
- Profil

Vermeide doppelte Navigationswege und unnötige Reiter.

Erweiterte Einstellungen sollen erst sichtbar werden,
wenn sie benötigt werden.

------------------------------------------------------------
V6.2 ONBOARDING
------------------------------------------------------------

- Kurze verständliche Einführung
- Nutzen der App sofort sichtbar
- Beispiel für Original und Ergebnis
- Überspringbare Einführung
- Kostenloses Beispieldokument
- Keine unnötige Kontopflicht für lokale Funktionen
- Keine unnötigen Berechtigungsabfragen
- Verständliche Einführung in die Schriftprobe
- Optionaler Vorher-Nachher-Vergleich

Das Onboarding soll möglichst kurz bleiben.

------------------------------------------------------------
V6.3 DOKUMENTENVERWALTUNG
------------------------------------------------------------

Implementiere oder überprüfe:

- Zuletzt bearbeitete Dokumente
- Dokumentenvorschau
- Dokument öffnen
- Dokument umbenennen
- Dokument löschen
- Dokument teilen
- Dokument duplizieren
- Dokument erneut exportieren
- Dokumente sortieren
- Suche bei größeren Dokumentensammlungen
- Sichere Wiederherstellung nach App-Neustart

Erhalte bestehende Dokumente und Profilrevisionen.

------------------------------------------------------------
V6.4 VERARBEITUNGSABLAUF
------------------------------------------------------------

Zeige verständliche Zustände:

- Dokument wird eingelesen
- Handschrift wird analysiert
- Aufgaben werden erkannt
- Lösung wird erstellt
- Handschrift wird erzeugt
- PDF wird vorbereitet
- Fertig

Keine erfundenen Fortschrittsprozente.

Ermögliche kontrollierten Abbruch.

Verhindere doppelte KI-Anfragen durch mehrfaches Tippen.

Ermögliche nach Möglichkeit:

- Vorschau vor Export
- Einzelne Aufgaben erneut bearbeiten lassen
- Stil ändern
- Papier ändern
- Schriftfarbe ändern
- Ergebnis erneut speichern

Eine reine Stiländerung darf keine neue kostenpflichtige
KI-Anfrage verursachen.

------------------------------------------------------------
V6.5 BEDIENBARKEIT
------------------------------------------------------------

Prüfe:

- Dark Mode
- Light Mode
- Android-Systemdesign
- Verschiedene Bildschirmgrößen
- Tablets
- Hoch- und Querformat
- Große Systemschrift
- Touch-Ziele
- TalkBack
- Farbkontraste
- Android-Zurück-Navigation
- Systemtastatur
- Ladezustände
- Fehlermeldungen
- Offlinezustände

Alle Texte müssen verständlich und vollständig
lokalisiert sein.

Keine unübersetzten Platzhalter.

============================================================
V7 – REGISTRIERUNG, SMTP UND BACKEND
============================================================

Vorhandenes Supabase-Projekt:

rxdujzuesgdrbpaaztwu

Bereits gemeldete Migrationen:

20261216010000_accounts.sql
20261226010000_luna.sql

Bereits gemeldete Edge Functions:

ai-solve
delete-account

Prüfe den aktuellen Zustand.

Keine vorhandenen Migrationen blind erneut anwenden.

------------------------------------------------------------
V7.1 AUTHENTIFIZIERUNG
------------------------------------------------------------

Prüfe und vervollständige:

- Registrierung per E-Mail
- Anmeldung
- E-Mail-Bestätigung
- Passwort vergessen
- Passwort zurücksetzen
- Sitzungswiederherstellung
- Sichere Sitzungsspeicherung
- Abmeldung
- Kontolöschung
- Fehlerhafte Anmeldungen
- Abgelaufene Links
- Ungültige Sitzungen
- Bereits registrierte E-Mail
- Android Deep Links

Bewerte eine optionale Google-Anmeldung.

Halte die lokale Nutzung ohne Konto möglich,
soweit technisch und wirtschaftlich sinnvoll.

------------------------------------------------------------
V7.2 SMTP
------------------------------------------------------------

Bereite einen produktionsfähigen SMTP-Zugang vor.

Prüfe geeignete Anbieter anhand aktueller offizieller
Preise und Dokumentationen.

Berücksichtige:

- Zustellbarkeit
- Kosten
- Einrichtung
- Versandlimits
- Datenschutz
- Domainverifizierung

Erstelle deutsche und englische E-Mail-Vorlagen für:

- Registrierung
- E-Mail-Bestätigung
- Passwort zurücksetzen
- Sicherheitsrelevante Benachrichtigungen

Keine kostenpflichtigen Dienste eigenständig buchen.

Dokumentiere genau, welche Zugangsdaten oder
Domain-Einstellungen vom Betreiber benötigt werden.

------------------------------------------------------------
V7.3 BACKEND-STABILITÄT
------------------------------------------------------------

Überprüfe:

- Sichere Benutzertrennung
- Row Level Security
- Serverseitige Berechtigungen
- Anfragevalidierung
- Dateigrößenlimits
- Seitenlimits
- Nutzungskontingente
- Rate Limits
- Parallelitätslimits
- Kostenreservierungen
- Verbrauchserfassung
- Wiederholte Anfragen
- Idempotenz
- Abgebrochene KI-Aufträge
- Fehlerhafte Modellantworten
- Zeitüberschreitungen
- Konsistente Kontolöschung
- Datenschutzfreundliche Protokollierung

Prüfe insbesondere die bisherige Vorabreservierung
von 0,40 USD pro KI-Auftrag.

Entwickle eine dynamische und konservative
Kostenreservierung, falls erforderlich.

Keine Umgehung bestehender Schutzmechanismen.

============================================================
V8 – MONETARISIERUNG UND GOOGLE PLAY BILLING
============================================================

Ziel ist ein wirtschaftlich tragfähiges Abonnementmodell.

Folgende Tarife sind zunächst Arbeitshypothesen.

FREE:

- 0 Euro
- Ein Handschriftprofil
- Fünf PDF-Umwandlungen monatlich
- Fünf KI-Aufgabenseiten monatlich
- Zwei Papierarten
- Zwei Schriftfarben
- PDF-Export
- Keine Werbung

PRO:

- 4,99 Euro monatlich
- Optional 39,99 Euro jährlich
- Fünf Handschriftprofile
- Unbegrenzte lokale PDF-Umwandlungen
- 150 KI-Aufgabenseiten monatlich
- Alle Papierarten
- Alle Schriftfarben
- Erweiterte Stileinstellungen
- PDF-Export
- Keine Werbung

Die Preise und Kontingente sind konfigurierbar
vorzubereiten und wirtschaftlich zu bewerten.

Keine verbindliche Veröffentlichung dieser Preise
ohne abschließende Entscheidung des Betreibers.

------------------------------------------------------------
V8.1 GOOGLE PLAY BILLING
------------------------------------------------------------

Implementiere oder vervollständige:

- Aktuelle unterstützte Billing Library
- Produktabfrage
- Monatliches Abonnement
- Jährliches Abonnement
- Kaufvorgang
- Kaufbestätigung
- Serverseitige Kaufverifizierung
- Wiederherstellung von Käufen
- Kündigung
- Abgelaufene Abonnements
- Zahlungsprobleme
- Rückerstattungen
- Pending Purchases
- Grace Period
- Account Hold
- Entitlement-Synchronisation
- Serverseitige Premium-Berechtigungen
- Real-time Developer Notifications, falls erforderlich

Prüfe alle Anforderungen anhand der aktuellen
offiziellen Google-Dokumentation.

Keine Premiumfreischaltung ausschließlich anhand
lokaler Android-Einstellungen.

Keine echten Käufe tätigen.

Nutze Testprodukte und Testkonten, soweit verfügbar.

------------------------------------------------------------
V8.2 KOSTEN UND WIRTSCHAFTLICHKEIT
------------------------------------------------------------

Der bisherige Test ergab ungefähr:

2.779 Eingabetokens
943 Ausgabetokens
0,0007494 USD rechnerische Standardkosten
0,001543 USD konservative Backend-Verbuchung

Diese Werte gelten nur für den entsprechenden Testfall.

Erstelle eine Kostenanalyse für:

- Kurze Mathematikaufgabe
- Lange Mathematikaufgabe
- Textaufgabe
- Mehrseitiges Arbeitsblatt
- Bildaufgabe
- Komplexe Universitätsaufgabe
- Handschriftanalyse
- Profilergänzung
- Fehlgeschlagene Anfragen
- Wiederholungsversuche

Kalkuliere Szenarien für:

- 100 Nutzer
- 1.000 Nutzer
- 10.000 Nutzer
- 100.000 Nutzer

Berücksichtige:

- OpenAI-Kosten
- Supabase-Kosten
- Datenbankkosten
- Storage
- Datenübertragung
- SMTP
- Google-Play-Gebühren
- Umsatzsteuer, soweit anwendbar
- Kosten kostenloser Nutzer
- Zahlungsrückerstattungen
- Missbrauch
- Durchschnittliche und maximale Nutzung

Unterscheide Umsatz, Deckungsbeitrag und Gewinn.

Erstelle Vorschläge für wirtschaftlich sinnvolle
Nutzungslimits und Warnschwellen.

Keine unbegrenzte kostenpflichtige KI-Nutzung anbieten.

============================================================
V9 – DATENSCHUTZ, SICHERHEIT UND COMPLIANCE
============================================================

Die App verarbeitet potenziell persönliche Dokumente
und individuelle Schriftproben.

Führe eine vollständige defensive Sicherheits- und
Datenschutzprüfung der eigenen Implementierung durch.

Orientiere dich an aktuellen offiziellen Quellen.

------------------------------------------------------------
V9.1 DATENSCHUTZ
------------------------------------------------------------

Prüfe und dokumentiere:

- Welche Daten verarbeitet werden
- Welche Daten lokal bleiben
- Welche Daten übertragen werden
- Welche Daten Supabase verarbeitet
- Welche Daten OpenAI verarbeitet
- Speicherdauer
- Löschfristen
- Zugriffsmöglichkeiten
- Zweck der Verarbeitung
- Datenminimierung
- Umgang mit Minderjährigen
- Verwendung von Schriftproben
- Rechtliche Grundlagen
- Erforderliche Einwilligungen
- Auftragsverarbeitung
- Internationale Datenübertragungen

Bereite vor:

- Datenschutzerklärung DE
- Privacy Policy EN
- Nutzungsbedingungen DE
- Terms of Service EN
- Anbieterinformationen
- Support-Seite
- Kontolöschseite
- Datenschutzinformationen in der App
- Google Play Data Safety

Erfinde keine Betreiberinformationen.

Kennzeichne Punkte, die eine rechtliche Prüfung
oder Betreiberentscheidung erfordern.

------------------------------------------------------------
V9.2 TECHNISCHE SICHERHEIT
------------------------------------------------------------

Prüfe insbesondere:

- Keine API-Schlüssel in APK oder AAB
- Keine Secrets im Repository
- Keine Secrets in Logs
- Sichere Token-Speicherung
- Sichere private Dateien
- Löschung temporärer Dokumente
- Angemessene Dateiberechtigungen
- Sichere Verarbeitung hochgeladener PDFs
- Ressourcenbegrenzungen
- Sichere Fehlerbehandlung
- Abhängigkeitsprüfung
- Schutz persönlicher Daten in Backups
- Netzwerkkommunikation
- Authentifizierte Backend-Aufrufe
- Schutz der KI-Kostenlimits

Keine offensiven Tests gegen fremde Systeme.

Keine Sicherheitsmechanismen deaktivieren,
um Tests erfolgreich erscheinen zu lassen.

------------------------------------------------------------
V9.3 KI-VERANTWORTUNG
------------------------------------------------------------

Implementiere oder überprüfe:

- Sichtbare KI-Kennzeichnung
- Meldefunktion für problematische KI-Antworten
- Speicherung und Bearbeitung von Meldungen
- Schutz vor missbräuchlicher Verwendung
- Umgang mit unsicheren Antworten
- Hinweise zu möglichen KI-Fehlern
- Schutz vor unzulässiger Nachahmung fremder Unterschriften
- Verantwortungsvolle Nutzung persönlicher Schriftprofile

Die App soll als Lernhilfe und persönlicher
Handschrift-PDF-Generator positioniert werden.

Prüfe die aktuellen Google-Play-Richtlinien zu
KI-generierten Inhalten und irreführenden Funktionen.

============================================================
V10 – UMFASSENDE QUALITÄTSSICHERUNG
============================================================

Erstelle eine vollständige Teststrategie.

Zielwerte für die schrittweise Abnahme:

- 30 unterschiedliche freiwillige Testpersonen
- 100 unterschiedliche Aufgabenblätter
- 100 unterschiedliche PDF-Dokumente
- 50 deutsche KI-Aufgaben
- 50 englische KI-Aufgaben
- 10 unterschiedliche Android-Gerätekonfigurationen
- 50 Fehlerszenarien
- 20 Abonnement-Szenarien

Diese Werte sind langfristige Qualitätsziele.

Verwende zunächst geeignete synthetische Testdaten
und vorhandene freigegebene Referenzen.

Erfinde keine realen Testpersonen oder Testergebnisse.

Führe keine kostenpflichtige Massentestserie ohne
ausdrückliche Budgetfreigabe durch.

------------------------------------------------------------
V10.1 TESTARTEN
------------------------------------------------------------

- Unit Tests
- Integrationstests
- Instrumentierungstests
- UI-Tests
- Regressionstests
- Screenshot-Vergleiche
- PDF-Vergleiche
- Datenbankmigrationstests
- Authentifizierungstests
- Abonnementtests
- Lokalisierungstests
- Speicherverbrauchsmessungen
- Laufzeitmessungen
- Barrierefreiheit
- Update-Tests
- Neuinstallationstests
- Wiederherstellung nach Prozessende

------------------------------------------------------------
V10.2 FEHLERSZENARIEN
------------------------------------------------------------

Teste unter anderem:

- Kein Internet
- Langsames Internet
- Internetabbruch
- Abgelaufene Sitzung
- Ungültige Sitzung
- Leeres API-Guthaben
- Erreichtes Tageslimit
- Erreichtes Monatslimit
- Beschädigte PDF
- Passwortgeschützte PDF
- Sehr große PDF
- Sehr viele Seiten
- Leere PDF
- Unleserliche Handschrift
- Unvollständige Schriftprobe
- Fehlende Buchstaben
- Abgebrochene Verarbeitung
- App-Absturz
- Gerätestart
- Prozessende
- Wenig Speicherplatz
- Fehlende Dateiberechtigung
- Mehrfaches Tippen
- Gleichzeitige Anfragen
- Falsche KI-Antwort
- Unvollständiges JSON
- Serverfehler
- Timeout
- Abgebrochenes Abonnement
- Abgelaufenes Abonnement

Dokumentiere tatsächliche Ergebnisse.

------------------------------------------------------------
V10.3 PERFORMANCE
------------------------------------------------------------

Miss und optimiere:

- App-Startzeit
- Zeit bis zur ersten Vorschau
- PDF-Importdauer
- PDF-Exportdauer
- Speicherverbrauch
- CPU-Belastung
- Akkubelastung
- APK-Größe
- AAB-Größe
- KI-Antwortzeit
- Zeit bis zur fertigen Handschrift-PDF

Prüfe große Dokumente und schwächere Geräte.

Keine Blockierung des Android-Hauptthreads.

Keine unnötigen Neuberechnungen.

Keine Qualitätsverschlechterung zur künstlichen
Verbesserung von Benchmarks.

============================================================
V11 – MARKETING UND PRODUKTPOSITIONIERUNG
============================================================

Arbeite aus Sicht eines erfahrenen App-Marketing-Teams.

Untersuche den tatsächlichen Markt und die aktuelle
Konkurrenz anhand verlässlicher Quellen.

------------------------------------------------------------
V11.1 MARKTANALYSE
------------------------------------------------------------

Analysiere:

- Vergleichbare Handschrift-Apps
- PDF-Konverter
- KI-Lernhilfen
- Hausaufgaben-Apps
- Digitale Notiz-Apps
- Preise
- Abonnementmodelle
- Rezensionen
- Häufige Nutzerbeschwerden
- Nutzerwünsche
- Differenzierungsmerkmale

Erfinde keine Downloadzahlen, Umsätze oder Bewertungen.

Dokumentiere Quellen und Abrufdatum.

------------------------------------------------------------
V11.2 BRANDING
------------------------------------------------------------

Prüfe:

- Endgültiger App-Name
- Wiedererkennbarkeit
- App-Icon
- Farbpalette
- Typografie
- Splashscreen
- Einheitliche Gestaltung
- Wiedererkennbare visuelle Identität
- Verständlichkeit des Produktversprechens

Bestehenden Produktnamen nicht ohne meine Entscheidung
verbindlich ändern.

------------------------------------------------------------
V11.3 STORE-VORBEREITUNG
------------------------------------------------------------

Erstelle:

- Google-Play-Titel DE und EN
- Kurzbeschreibung DE und EN
- Vollständige Beschreibung DE und EN
- Keyword-Analyse
- ASO-Strategie
- Feature Graphic
- Hochwertige echte App-Screenshots
- Vorher-Nachher-Demonstrationen
- Tablet-Screenshots
- Werbevideo-Konzept
- Support-Texte
- FAQ DE und EN
- Release Notes

Prüfe die aktuell geltenden Google-Play-Vorgaben.

Verwende ausschließlich tatsächlich vorhandene Funktionen
in Store-Texten und Werbematerialien.

------------------------------------------------------------
V11.4 LANDINGPAGE UND MARKETINGPLAN
------------------------------------------------------------

Bereite eine kleine professionelle Landingpage vor.

Mit:

- Produktbeschreibung
- Echten Beispielen
- Funktionsübersicht
- Screenshots
- FAQ
- Support
- Datenschutzerklärung
- Nutzungsbedingungen
- Kontolöschung
- Sprachauswahl DE/EN

Bereite zusätzlich vor:

- TikTok-Marketingstrategie
- Instagram-Reels-Strategie
- YouTube-Shorts-Ideen
- 30-Tage-Launch-Plan
- Content-Ideen
- Werbebotschaften
- Zielgruppen
- Organische Nutzergewinnung
- Conversion-Optimierung

Keine externen Veröffentlichungen.
Keine Werbeanzeigen eigenständig bezahlen.
Keine Nachrichten an fremde Personen senden.

============================================================
RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE
============================================================

Sobald die wesentlichen Funktionen umgesetzt und die
kritischen Probleme behoben wurden, erstelle einen
vollständigen Cloud Release Candidate.

Erhalte bestehende ältere Offline-Releases als Archiv.

Verwende die tatsächlich vorgesehene Cloud-Konfiguration.

Prüfe:

- Release-Build
- R8
- ProGuard-Regeln
- Release-Manifest
- Berechtigungen
- Signierungsvoraussetzungen
- AAB-Validierung
- APK-Validierung
- Versionsnummer
- Versionscode
- Ziel-API
- Native Bibliotheken
- 16-KB-Kompatibilität, soweit relevant
- Supabase-Konfiguration
- KI-Funktionen
- Authentifizierung
- Billing
- Datenschutz
- Deutsch und Englisch

Erstelle:

release/cloud-rc1/

Mit:

- Installierbarer Test-APK
- Release-AAB
- R8-Mapping
- Prüfsummen
- Testbericht
- Bekannten Problemen
- Screenshot-Galerie
- Installationsanleitung
- Pilotplan
- Google-Play-Checkliste

Keine produktiven Schlüssel im Repository speichern.

Kein Hochladen zu Google Play ohne meine Freigabe.

============================================================
RC2 CLOUD – TESTS MIT ECHTEN NUTZERN
============================================================

Bereite einen strukturierten Pilotversuch vor.

Testpersonen sollen freiwillig und mit entsprechender
Information teilnehmen.

Erstelle einen verständlichen Testablauf.

Testaufgaben:

1. App installieren.
2. Onboarding durchführen.
3. Handschrift einrichten.
4. Eigene Schriftprobe importieren.
5. Getippte PDF umwandeln.
6. Aufgabe lösen lassen.
7. Stil ändern.
8. PDF speichern.
9. Dokument wieder öffnen.
10. Ergebnis bewerten.

Erstelle einen Feedbackbogen.

Bewertung von 1 bis 10:

- Verständlichkeit
- Bedienbarkeit
- Design
- Geschwindigkeit
- Handschrifterkennung
- Wiedererkennbarkeit
- Natürlichkeit
- Lösungsqualität
- Zuverlässigkeit
- Zahlungsbereitschaft

Bereite die technische Auswertung vor.

Keine erfundenen Rückmeldungen.

Die tatsächlichen Nutzertests werden durchgeführt,
wenn entsprechende Testpersonen verfügbar sind.

Nach echten Rückmeldungen:

- Fehler priorisieren
- Probleme reproduzieren
- Ursachen beheben
- Regressionstests durchführen
- RC2 erstellen

============================================================
RELEASE 1.0 – GOOGLE PLAY
============================================================

Bereite sämtliche notwendigen Veröffentlichungsschritte vor.

Prüfe die aktuellen offiziellen Vorgaben unmittelbar
vor der Veröffentlichung erneut.

Insbesondere:

- Google-Play-Entwicklerkonto
- Identitätsverifizierung
- App-Paketname
- Versionscode
- Upload-Schlüssel
- Play App Signing
- Signiertes Android App Bundle
- Ziel-API
- Data Safety
- Datenschutzerklärung
- Support-E-Mail
- Anbieterinformationen
- Kontolöschung
- Altersfreigabe
- Zielgruppenangaben
- App-Zugriff für Google-Prüfer
- Testkonto für die Prüfung
- Berechtigungserklärungen
- KI-Richtlinien
- Billing-Produkte
- Store-Eintrag
- Deutsche Store-Texte
- Englische Store-Texte
- Screenshots
- Feature Graphic
- Release Notes
- Interner Test
- Geschlossener Test
- Produktionszugriff

Prüfe insbesondere, ob für mein konkretes Entwicklerkonto
die Verpflichtung zu einem geschlossenen Test mit mindestens
zwölf Testern über mindestens 14 Tage gilt.

Dokumentiere alle externen Voraussetzungen mit:

- Direktem Link
- Exakter Anleitung
- Benötigten Informationen
- Zuständigkeit
- Aktuellem Status

Der finale Upload und die Veröffentlichung erfolgen
ausschließlich nach meiner ausdrücklichen Freigabe.

============================================================
ARBEITSREGELN FÜR ALLE PHASEN
============================================================

1. Arbeite selbstständig.

2. Erstelle nicht ausschließlich Konzepte und Berichte.
   Implementiere die notwendigen Änderungen tatsächlich.

3. Erhalte bestehende funktionierende Komponenten.

4. Respektiere vorhandene lokale Änderungen.

5. Prüfe vor jedem größeren Umbau die tatsächliche Ursache.

6. Verwende aktuelle offizielle Dokumentationen bei
   technischen, sicherheitsrelevanten und rechtlichen Fragen.

7. Verwende etablierte und gepflegte Technologien.

8. Keine unnötigen neuen Abhängigkeiten.

9. Keine unnötige Verkomplizierung der App.

10. Behalte wirtschaftliche Betriebskosten im Blick.

11. Verwende vorhandene Ressourcen und Infrastruktur.

12. Halte Dokumentation und tatsächlichen Code synchron.

13. Führe nach Änderungen die passenden Tests durch.

14. Prüfe Ergebnisse auch visuell.

15. Dokumentiere konkrete Beweise erfolgreicher Tests.

16. Gib keine ungetesteten Funktionen als fertig aus.

17. Erfinde keine Testergebnisse.

18. Dokumentiere technische Grenzen ehrlich.

19. Kein Git-Push ohne Freigabe.

20. Keine produktive Veröffentlichung ohne Freigabe.

21. Keine kostenpflichtigen Dienste buchen.

22. Keine eigenständige Erhöhung von API-Kostenlimits.

23. Keine Offenlegung von Zugangsdaten.

24. Keine Löschung persönlicher Daten oder vorhandener
    Release-Artefakte.

25. Keine produktiven Datenbankänderungen ohne die dafür
    erforderliche ausdrückliche Freigabe.

26. Keine ungeprüften Backend-Deployments.

27. Kein Training mit persönlichen Nutzerhandschriften
    ohne entsprechende Einwilligung und Nutzungsrechte.

28. Verwende für Tests bevorzugt isolierte Umgebungen.

29. Wenn Geräte, Zugangsdaten oder externe Voraussetzungen
    fehlen, setze alle unabhängigen Arbeiten fort.

30. Verliere niemals den Gesamtfortschritt aus dem Blick.

============================================================
PRIORITÄTEN
============================================================

P0 – KRITISCH

- Datenverlust
- Sicherheitsprobleme
- Abstürze
- Unkontrollierte API-Kosten
- Fehlerhafte Zahlungen
- Unbrauchbare Hauptfunktionen
- Datenschutzprobleme
- Veröffentlichungsblocker

P1 – HOCH

- Handschriftqualität
- Schrifterkennung
- KI-Antwortqualität
- PDF-Export
- Registrierung
- Benutzerführung
- Fehlerbehandlung
- Bedienbarkeit

P2 – MITTEL

- Performanceverbesserungen
- Erweiterte Eingabeformate
- Zusätzliche Einstellungen
- Komfortfunktionen
- Erweiterte Dokumentenverwaltung

P3 – OPTIONAL

- Zusätzliche Designvarianten
- Zusätzliche Papierarten
- Weitere Personalisierungsoptionen
- Experimentelle Funktionen
- Spätere Produkterweiterungen

Kritische Probleme dürfen die Reihenfolge der Roadmap
überschreiben.

Ansonsten arbeite in der vorgesehenen Reihenfolge.

============================================================
FORTLAUFENDE AUSFÜHRUNG
============================================================

Arbeite möglichst lange und sinnvoll innerhalb der
verfügbaren Ressourcen und Ausführungszeit.

Nutze das verfügbare Kontextfenster für tatsächlichen
Projektfortschritt.

Verschwende keine Tokens für unnötige Wiederholungen,
bereits erledigte Analysen oder überflüssige Berichte.

Beende deine Arbeit nicht nach der Erstellung der Roadmap.

Beende deine Arbeit nicht nach der Bestandsaufnahme.

Beende deine Arbeit nicht nach dem ersten erfolgreichen Test.

Wenn eine Phase abgeschlossen ist, aktualisiere sämtliche
relevanten Statusdateien und beginne unmittelbar mit der
nächsten ausführbaren Phase.

Wenn eine Aufgabe blockiert ist:

1. Dokumentiere die Ursache.
2. Dokumentiere die bereits unternommenen Versuche.
3. Dokumentiere den notwendigen nächsten Schritt.
4. Markiere die Aufgabe als BLOCKED oder NEEDS_USER.
5. Arbeite an der nächsten unabhängigen Aufgabe weiter.

Wenn eine Entscheidung ausschließlich vom Projektinhaber
getroffen werden kann, sammle sie in:

10_EXTERNAL_REQUIREMENTS.md

Unterbrich die gesamte Arbeit nur, wenn wirklich keine
weitere sinnvolle und erlaubte Tätigkeit möglich ist.

============================================================
PFLICHT ZUR ÜBERGABE
============================================================

Aktualisiere regelmäßig 14_SESSION_HANDOVER.md.

Diese Datei muss jederzeit folgende Fragen beantworten:

- In welcher Phase befinden wir uns?
- Was ist das aktuelle Ziel?
- Was wurde bereits implementiert?
- Was wurde tatsächlich getestet?
- Welche Dateien wurden verändert?
- Welche Probleme sind offen?
- Welche Änderungen sind noch uncommittet?
- Welche Tests sind zuletzt fehlgeschlagen?
- Welche Tests sind erfolgreich?
- Was ist der letzte erfolgreiche Build?
- Welche externen Voraussetzungen fehlen?
- Welche Kosten wurden verursacht?
- Welche Freigaben liegen vor?
- Was ist die nächste konkrete Aufgabe?
- Welche Datei muss als Nächstes geöffnet werden?
- Welcher Befehl muss als Nächstes ausgeführt werden?

Ein neuer Codex-Chat muss anhand dieser Informationen
ohne erneute Erklärung des gesamten Projekts weiterarbeiten
können.

Speichere den Fortschritt bereits während der Arbeit,
da ein Kontextlimit oder Sitzungsabbruch jederzeit
unerwartet eintreten kann.

============================================================
JETZT STARTEN
============================================================

Beginne unmittelbar mit:

1. Prüfung des tatsächlichen Projektverzeichnisses.
2. Prüfung vorhandener Projektanweisungen.
3. Erstellung des vollständigen Projektmanagementsystems.
4. Dauerhafter Speicherung dieser gesamten Roadmap.
5. Erstellung des Task Boards.
6. Erfassung des tatsächlichen Entwicklungsstands.
7. Vollständigem Produkt-Audit.
8. Erstellung der Screenshot-Galerie.
9. Bearbeitung der wichtigsten offenen Probleme.
10. Fortsetzung der Roadmap ab der ersten noch nicht
    vollständig verifizierten relevanten Phase.

Arbeite anschließend kontinuierlich weiter.

Das Ziel ist eine professionelle, stabile, wirtschaftliche
und für die Veröffentlichung vorbereitete Android-App.

BEGINNE JETZT MIT DER TATSÄCHLICHEN UMSETZUNG.
