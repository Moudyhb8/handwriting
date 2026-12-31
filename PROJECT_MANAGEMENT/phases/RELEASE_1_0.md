# RELEASE_1_0

[Vollständiger Auftrag](../01_MASTER_ROADMAP.md) · [Task Board](../04_TASK_BOARD.md)

## RELEASE-001 · Abnahme · RELEASE 1.0 – GOOGLE PLAY

P0 · TESTING · Teststatus: Checkliste mit der unsignierten lokalen Vorschau 1.0.0 (8), den Play-Vorlagen und den offenen Pilotpunkten abgeglichen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · RELEASE 1.0 – GOOGLE PLAY: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: 09_RELEASE_CHECKLIST.md
- Offen: Kein abgenommenes, mit dem Upload-Schlüssel signiertes Paket und kein bestätigter Play-Eintrag.
- Nächster Schritt: Freigaben, echten Pilot und Einreichungsprüfung derselben Version zusammenführen.

## RELEASE-002 · Google-Play-Entwicklerkonto

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Google-Play-Entwicklerkonto: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Entwicklerkonto und Identitätsstatus im richtigen Play-Eintrag prüfen.

## RELEASE-003 · Identitätsverifizierung

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Identitätsverifizierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Entwicklerkonto und Identitätsstatus im richtigen Play-Eintrag prüfen.

## RELEASE-004 · App-Paketname

P0 · VERIFIED · Teststatus: Paket com.handscript.app in Gradle und zusammengeführtem Manifest bestätigt.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: App-Paketname: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Der Play-Eintrag ist separat zu prüfen.
- Nächster Schritt: Bei Änderungen am betroffenen Ablauf wiederholen.

## RELEASE-005 · Versionscode

P0 · TESTING · Teststatus: Der Prüfbau trägt Versionscode 8. Das reguläre Gradle-Skript setzt weiterhin 6.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Versionscode: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Ein freier Code für den Play-Eintrag ist unbestätigt.
- Nächster Schritt: Nach Einrichtung des Kontos die tatsächlichen Versionscodes aller Tracks prüfen und den endgültigen Code festlegen.

## RELEASE-006 · Upload-Schlüssel

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Upload-Schlüssel: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Eintrag und vorgesehenes öffentliches Upload-Zertifikat abgleichen.

## RELEASE-007 · Play App Signing

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Play App Signing: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Eintrag und vorgesehenes öffentliches Upload-Zertifikat abgleichen.

## RELEASE-008 · Signiertes Android App Bundle

P0 · BLOCKED · Teststatus: Lokales Bundle ohne Play-Signatur geprüft.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: RC02-026 und explizite Freigabe

Abnahme: Signiertes Android App Bundle: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Freigegebener Kandidat und Play-Freigaben fehlen.
- Nächster Schritt: Nach Bestätigung der Voraussetzungen das finale Paket prüfen. Kein Upload ohne ausdrückliche Freigabe.

## RELEASE-009 · Ziel-API

P0 · TESTING · Teststatus: Ziel-API 36 und Mindest-API 26 im lokalen Paket mit android/app/build.gradle.kts abgeglichen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Ziel-API: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Die zum tatsächlichen Veröffentlichungstermin geltende Play-Anforderung ist damit nicht bestätigt.
- Nächster Schritt: Offizielle Vorgabe unmittelbar vor Einreichung mit dem endgültigen Bundle vergleichen.

## RELEASE-010 · Data Safety

P0 · TESTING · Teststatus: Die lokalen deutschen und englischen Angaben trennen Kontodaten, freigegebene Inhalte, SDK-Diagnose, Meldungen und optionale Kaufprüfung.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Data Safety: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V09_DATENSCHUTZ.md
- Offen: Anbieterrollen, Fristen, SDK-Datenverkehr und die tatsächlichen verteilten Varianten sind unbestätigt.
- Nächster Schritt: Verträge und alle ausgelieferten Varianten abgleichen und das Play-Formular freigeben lassen.

## RELEASE-011 · Datenschutzerklärung

P0 · TESTING · Teststatus: Zwei lokale HTML-Entwürfe und die Datenschutzhinweise in der Android-Vorschau sind belegt.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Datenschutzerklärung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V09_DATENSCHUTZ.md
- Offen: Verantwortlicher, Kontakt, verbindliche Fristen und öffentliche Datenschutz-URL fehlen.
- Nächster Schritt: Betreiberangaben ergänzen und nach Freigabe den Webzugriff ohne Anmeldung prüfen.

## RELEASE-012 · Support-E-Mail

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Support-E-Mail: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Kontakt, Anbieter, Zielgruppe und Einstufung für die Play Console bestätigen.

## RELEASE-013 · Anbieterinformationen

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Anbieterinformationen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Kontakt, Anbieter, Zielgruppe und Einstufung für die Play Console bestätigen.

## RELEASE-014 · Kontolöschung

P0 · TESTING · Teststatus: App-Löschweg, Datenbankkaskaden und beide lokalen Webentwürfe mit Musteranfrage geprüft. Die isolierten Löschfälle sind in V07_DEPLOYMENT dokumentiert.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kontolöschung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/privacy/DATENFLUSS.md
- Offen: Der öffentliche Löschweg ohne installierte App und die Bestätigung durch den Betreiber fehlen.
- Nächster Schritt: Betreuten Kanal mit Verifikation und Rückmeldung freigeben und mit einem Testkonto prüfen.

## RELEASE-015 · Altersfreigabe

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Altersfreigabe: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Kontakt, Anbieter, Zielgruppe und Einstufung für die Play Console bestätigen.

## RELEASE-016 · Zielgruppenangaben

P0 · TESTING · Teststatus: Punkt 6 verlangt tatsächliche Altersgruppen und Zielländer. Erwachsene sind im Pilot vorgesehen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zielgruppenangaben: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: MOUDY_TODO.md
- Offen: Der Pilot bestimmt nicht die Play-Zielgruppe. Die Ansprache von Schülern ist noch zu klären.
- Nächster Schritt: Den vorgesehenen Nutzerkreis bestätigen und die passenden Zielgruppen- und Familienangaben prüfen.

## RELEASE-017 · App-Zugriff für Google-Prüfer

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: App-Zugriff für Google-Prüfer: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Isolierten Prüferzugang und sichere Übergabe an die Play Console vorbereiten.

## RELEASE-018 · Testkonto für die Prüfung

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Testkonto für die Prüfung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Isolierten Prüferzugang und sichere Übergabe an die Play Console vorbereiten.

## RELEASE-019 · Berechtigungserklärungen

P0 · TESTING · Teststatus: Preview-APK mit Internet, Netzwerkstatus und interner Empfängerberechtigung. Keine pauschalen Datei-, Medien- oder Kamerarechte festgestellt.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Berechtigungserklärungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Kein endgültiges Play-Paket oder zugehöriger Konsolenabgleich.
- Nächster Schritt: Berechtigungen aus dem freigegebenen Bundle mit den erforderlichen Erklärungen abgleichen.

## RELEASE-020 · KI-Richtlinien

P0 · TESTING · Teststatus: Hinweise, Opt-in, Meldeauswahl und Zuordnung der Meldungen zu KI-Vorgängen im Arbeitsbaum und in lokalen Prüfungen belegt.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: KI-Richtlinien: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V09_DATENSCHUTZ.md
- Offen: Produktionsfunktion weiterhin älter. Bearbeitungsweg und Rückkopplung in die Moderation sind nicht abgenommen.
- Nächster Schritt: Echte Meldungsbearbeitung im autorisierten Testprojekt prüfen und Verantwortliche festlegen.

## RELEASE-021 · Billing-Produkte

P0 · NEEDS_USER · Teststatus: Lokaler Abgleich mit den Play-Unterlagen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestätigung des Kontoinhabers

Abnahme: Billing-Produkte: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Kontoinhaber oder Betreiber muss die Angaben für diesen Eintrag bestätigen.
- Nächster Schritt: Tarife, Produktkennungen und Lizenztester für das tatsächliche Play-Konto festlegen.

## RELEASE-022 · Store-Eintrag

P0 · TESTING · Teststatus: Titel, Grafiken, Beschreibungen und Versionshinweise für Vorschau 8 in Deutsch und Englisch vorhanden.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Store-Eintrag: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V11_VORSCHAU_8.md
- Offen: Name, Kategorie, Länder, Kontakt und Umfang der veröffentlichten Variante sind offen.
- Nächster Schritt: Freigegebene Produktangaben und aktuelle Materialien mit dem vorgesehenen Play-Eintrag abgleichen.

## RELEASE-023 · Deutsche Store-Texte

P0 · TESTING · Teststatus: Deutschen Titel, Kurztext und Beschreibung für Vorschau 8 mit 28, 74 und 1.929 Zeichen bestätigt. Der Text benennt die laufende Luna-Prüfung.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Deutsche Store-Texte: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V11_VORSCHAU_8.md
- Offen: Die Beschreibung ist auf die Vorschau zugeschnitten, die Play-Variante ist nicht freigegeben.
- Nächster Schritt: Name, Verfügbarkeit und tatsächliche Dienste vor der finalen deutschen Fassung bestätigen.

## RELEASE-024 · Englische Store-Texte

P0 · TESTING · Teststatus: Englischen Titel, Kurztext und Beschreibung für Vorschau 8 mit 27, 67 und 1.681 Zeichen bestätigt. Luna wird als noch in Prüfung beschrieben.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Englische Store-Texte: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V11_VORSCHAU_8.md
- Offen: Unbestätigter Umfang der Play-Variante und vorläufiger Vorschauhinweis.
- Nächster Schritt: Die englische Fassung gegen dieselben freigegebenen Dienste und Produktangaben wie die deutsche prüfen.

## RELEASE-025 · Screenshots

P0 · TESTING · Teststatus: 26 RGB-Aufnahmen der Vorschau geprüft. Je Sprache fünf Telefonbilder mit 1080 × 2400, vier mit 1080 × 1920 und vier Tabletansichten mit 1600 × 2560 Pixeln.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Screenshots: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V11_VORSCHAU_8.md
- Offen: Englische Beispielinhalte, knappe Wortgrenzen und endgültige Bildauswahl sind laut Bildbericht offen.
- Nächster Schritt: Neutrale Beispiele je Sprache und die Screenshots gegen das endgültige Paket prüfen.

## RELEASE-026 · Feature Graphic

P0 · VERIFIED · Teststatus: Beide Grafiken in marketing/play-de und marketing/play-en geöffnet und visuell geprüft. Je 1024 × 500 Pixel RGB ohne Alphakanal. Lokaler Vorher-Nachher-Vergleich mit korrekten Sprachfassungen.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Feature Graphic: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V11_VORSCHAU_8.md
- Offen: Kein offener Punkt im geprüften Umfang.
- Nächster Schritt: Bei Änderungen von Name, Symbol oder Vergleichsansicht vor Einreichung erneut abgleichen.

## RELEASE-027 · Release Notes

P0 · TESTING · Teststatus: Die Versionshinweise in Deutsch und Englisch haben 297 und 245 Zeichen und nennen ausdrücklich Vorschau 1.0.0 (8).

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Release Notes: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: reports/V11_VORSCHAU_8.md
- Offen: Keine bestätigte Play-Version oder verteilte Vorversion als Vergleichsbasis.
- Nächster Schritt: Änderungen und Funktionsstand mit dem freigegebenen Versionscode abgleichen und Vorschauvermerk anpassen.

## RELEASE-028 · Interner Test

P0 · BLOCKED · Teststatus: Lokales Bundle ohne Play-Signatur geprüft.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: RC02-026 und explizite Freigabe

Abnahme: Interner Test: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Freigegebener Kandidat und Play-Freigaben fehlen.
- Nächster Schritt: Nach Bestätigung der Voraussetzungen das finale Paket prüfen. Kein Upload ohne ausdrückliche Freigabe.

## RELEASE-029 · Geschlossener Test

P0 · BLOCKED · Teststatus: Lokales Bundle ohne Play-Signatur geprüft.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: RC02-026 und explizite Freigabe

Abnahme: Geschlossener Test: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Freigegebener Kandidat und Play-Freigaben fehlen.
- Nächster Schritt: Nach Bestätigung der Voraussetzungen das finale Paket prüfen. Kein Upload ohne ausdrückliche Freigabe.

## RELEASE-030 · Produktionszugriff

P0 · BLOCKED · Teststatus: Lokales Bundle ohne Play-Signatur geprüft.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: RC02-026 und explizite Freigabe

Abnahme: Produktionszugriff: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PLAY_ABGLEICH.md
- Offen: Freigegebener Kandidat und Play-Freigaben fehlen.
- Nächster Schritt: Nach Bestätigung der Voraussetzungen das finale Paket prüfen. Kein Upload ohne ausdrückliche Freigabe.

## RELEASE-031 · Direktem Link

P0 · VERIFIED · Teststatus: Alle 13 Betreiberzeilen enthalten mindestens einen direkten offiziellen HTTPS-Verweis. Insgesamt 31 HTTPS-Verweise im Leitfaden. Zieladressen lokal geprüft, kein Online-Abruf.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Direktem Link: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: MOUDY_TODO.md
- Offen: Kein offener Punkt im geprüften Umfang.
- Nächster Schritt: App-spezifische Konsolenverweise nach Zuweisung eines Eintrags ergänzen.

## RELEASE-032 · Exakter Anleitung

P0 · TESTING · Teststatus: Zweisprachige Prüferanleitung anhand der aktuellen Konten- und App-Texte ausgearbeitet. Keine Zugangsdaten hinterlegt.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Exakter Anleitung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: release/PRUEFZUGANG.md
- Offen: Prüfkonto, tatsächlicher Release und kontospezifische Console-Menüs sind noch offen.
- Nächster Schritt: Nach Kontoeinrichtung die konkrete Menüfolge, Testpflicht und den Prüfzugang dokumentieren.

## RELEASE-033 · Benötigten Informationen

P0 · VERIFIED · Teststatus: Alle 13 Betreiberpunkte führen die erforderlichen Angaben auf. Abgedeckt sind Kontotyp, Bestätigungen, Kontakt, Zielgruppe, öffentliche Zertifikatsdaten, Tarife und Prüfzugang.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Benötigten Informationen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: MOUDY_TODO.md
- Offen: Kein offener Punkt im geprüften Umfang.
- Nächster Schritt: Bei Änderungen der gewählten Anbieter und Play-Konfiguration die Eingabeliste aktualisieren.

## RELEASE-034 · Zuständigkeit

P0 · VERIFIED · Teststatus: Alle 13 Schritte trennen verbindliche Entscheidungen des Projektinhabers von den anschließend ausführbaren technischen Tätigkeiten. Der lokale Play-Abgleich ergänzt Rollen je Karte.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zuständigkeit: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: MOUDY_TODO.md
- Offen: Kein offener Punkt im geprüften Umfang.
- Nächster Schritt: Bei Zuweisung weiterer Rollen die Zuständigkeiten im Leitfaden abgleichen.

## RELEASE-035 · Aktuellem Status

P0 · VERIFIED · Teststatus: Die Einleitung trennt ausdrücklich bestätigte Lücken von fehlenden Nachweisen. Die 13 Punkte kennzeichnen noch ausstehende Entscheidungen, bedingte Abos und nicht erteilte Freigaben.

Ziel: RELEASE 1.0 – GOOGLE PLAY

Komponenten: Play Console, Release-Artefakte  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Aktuellem Status: mit reproduzierbarem Nachweis gegen die Vorgaben in „RELEASE 1.0 – GOOGLE PLAY“ prüfen.

- Nachweis: MOUDY_TODO.md
- Offen: Kein offener Punkt im geprüften Umfang.
- Nächster Schritt: Bei jeder erteilten Freigabe oder bestätigten Einrichtung den dokumentierten Status aktualisieren.
