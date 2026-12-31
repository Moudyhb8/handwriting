# Produkt und Store-Vorschau · 1.0.0 (8)

30.12.2026 · Lokale Prüfung. Die aktuellen Telefonaufnahmen zeigen den mit R8 optimierten Android-Build **mit Testsignatur**. Eine Abnahme des für Play signierten Pakets steht aus. Es gab keine Veröffentlichung und keinen Kauf.

## Was die App vermittelt

- **Deutsch** · „Verwandle getippte PDFs mit deiner Handschrift in persönliche Lernblätter.“
- **English** · “Turn typed PDFs into personal study sheets in your own handwriting.”

Das Beispiel vor der Einrichtung zeigt die Eingabe neben der handschriftlichen Fassung. Voraussetzung für den beworbenen Ablauf ist eine PDF mit markierbarem Text. Die Schrift stammt aus einer extern ausgefüllten Vorlage oder aus eigenen Notizen als PDF. Auf die Zeichenzuordnung folgen die Vorschau, die Auswahl von Papier und Tinte sowie das Speichern oder Teilen. Für diesen Weg genügt ein lokales Profil. Die Texte auf beiden Seiten benennen außerdem den separaten Übungsmodus, einfache lokale Rechnungen und bis zu sechs Bilder.

Die Beispiele richten sich an Studierende, Auszubildende, Berufstätige und Lernende, die etwa ein digitales Notizbuch mit Stift verwenden. Für den ersten Pilot sind Erwachsene vorgesehen. Der Betreiber muss die tatsächlichen [Altersgruppen für Google Play](https://support.google.com/googleplay/android-developer/answer/9285070?hl=en) festlegen, die Ansprache von Schülern abgleichen und bei Einbeziehung von Kindern die entsprechenden Vorgaben erfüllen. Die Produktzuordnung ist geprüft. Zur Verständlichkeit bei echten Nutzern liegen keine Pilotdaten vor.

Die Startseite zeigt Luna. Laut [lesendem Backend-Abgleich](../test-results/continuation/remote-state.json) sind die beiden produktiven Funktionen auf Version 1. Die Entwürfe nennen die noch laufende Prüfung, ein bestätigtes Konto, die Freigabe vor einer Übermittlung, relevante Inhalte, Supabase und OpenAI, Fehlermöglichkeiten und die Meldung in der App. Die neuen Antwortmodi bleiben aus der Werbung heraus. Abos stehen nicht zur Verfügung.

## Materialien und Textprüfung

| Entwurf | Deutsch | English |
|---|---|---|
| Titel und Kurztext | [28](../marketing/play-de/title.txt) / [74](../marketing/play-de/short.txt) | [27](../marketing/play-en/title.txt) / [67](../marketing/play-en/short.txt) |
| Beschreibung inkl. Online-Hinweis | [1.929 Zeichen](../marketing/play-de/preview-8.txt) | [1,681 characters](../marketing/play-en/preview-8.txt) |
| Versionshinweise | [297](../marketing/play-de/notes.txt) | [245](../marketing/play-en/notes.txt) |
| Hilfe und Produktseite | [FAQ](../marketing/play-de/FAQ.md) · [Website](../marketing/site/index.html) | [FAQ](../marketing/play-en/FAQ.md) · [Website](../marketing/site/en.html) |
| Feature-Grafik | [1024 × 500](../marketing/play-de/feature.png) | [1024 × 500](../marketing/play-en/feature.png) |

Zeichen gezählt ohne abschließenden Zeilenumbruch. Die Gesamtbeschreibung besteht aus dem lokalen Hauptteil mit 1.557 bzw. 1.325 Zeichen, zwei Zeilenumbrüchen und 370 bzw. 354 Zeichen Online-Hinweis. Alle drei Store-Felder liegen innerhalb der [Vorgaben für Titel, Kurztext und Beschreibung](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en). Vor Play das Wort Vorschau und den Status der Online-Funktionen erneut abgleichen.

Die [Suchstrategie](../marketing/ASO.md), das [Storyboard](../marketing/STORYBOARD.md) und der [30-Tage-Plan](../marketing/LAUNCH.md) beginnen mit dem persönlichen Lernblatt. Der Vergleich von getipptem und handgeschriebenem Text ist der erste visuelle Beleg. Für Suchvolumen, Wiedererkennung und die Wirkung bei Interessenten gibt es bisher keine Messwerte.

## Gestaltung und Bilder

Der bestehende Name Handwriting steht in beiden Store-Titeln. Die Android-Beschriftung lautet HANDWRITING. Die endgültige Namensentscheidung bleibt beim Betreiber. Das [Play-Symbol](../marketing/play-icon.png) verwendet die weißen Pfade des adaptiven Android-Symbols auf #4E55DA. Es ist quadratisch, 512 × 512 Pixel groß, hat 32 Bit je Pixel und keine vorgeformten Ecken. Das [Websymbol](../marketing/site/icon.svg) verwendet dieselben Pfade mit abgerundetem Hintergrund. Grundlage sind die [Play-Vorgaben für App-Symbole](https://developer.android.com/distribute/google-play/resources/icon-design-specifications).

Im App-Kopf steht weiterhin das eigenständige Gesture-Zeichen auf einem Verlauf von #445FF4 nach #4246D9 und der fett gesetzte Name. Für eine durchgehend identische Bildmarke bleibt die Entscheidung über dieses Zeichen offen. Die Grafik verwendet eine serifenlose Schrift mit blauem Akzent. Die Website kombiniert Georgia für große Titel mit Systemschrift für Bedienung und Fließtext. In den Tages- und Nachtthemen wurde kein eigener Startbildschirm mit abweichendem Symbol gefunden.

Der [Android-Systemstart](https://developer.android.com/develop/ui/views/launch/splash-screen) zeigt beim Kaltstart auf dem Emulator das zentrierte, kreisförmig maskierte Launcher-Symbol. Die beiden sichtgeprüften Aufnahmen [hell](../test-results/continuation/splash/light.png) und [dunkel](../test-results/continuation/splash/dark.png) zeigen die weißen Pfade vor blauem Hintergrund. Die dunkle Aufnahme zeigt zusätzlich am äußeren Rand die laufende Android-Fensteranimation. [release_splash.py](../verification/continuation/release_splash.py) prüfte die Logo-Position, den Wechsel des Hintergrunds und das anschließende Erscheinen der PDF-Aktion. [Messwerte und Prüfsummen](../test-results/continuation/splash/checks.json) gehören zu diesen Kaltstarts.

[Zehn neue Telefonbilder](../marketing/screens-v8/) verwenden die unveränderten RGB-Werte der [Audit-Aufnahmen](../screenshots/FULL_APP_AUDIT/). Die vollständig deckende Alphakomponente entfällt für das 24-Bit-Format. Die Reihenfolge für beide Sprachen ist Beispielvergleich, Vorschau, Start, Dokumente, Aufgaben. Das deutsche Testdokument und der Profilname bleiben in der englischen App in ihrer Originalsprache. Das separat verlinkte [Beispiel-PDF](../comparisons/v5/Aufgaben-Fotos.pdf) ist im Webauftritt als älteres deutsches Beispiel mit synthetischer Testschrift ausgewiesen.

## Displayprüfung und zusätzliche Storebilder

Auf Handwriting01 mit dem isolierten Testnutzer 10 im Flugmodus hat [release_grid.py](../verification/continuation/release_grid.py) 28 Aufnahmen erstellt. Die [Aufnahmedaten mit Prüfsummen](../test-results/continuation/release-grid.json) zeigen 12 Startseiten mit sichtbarer PDF-Aktion und vorhandenem Schriftprofil. Geprüft wurden beide Sprachen bei folgenden Einstellungen.

| Ansicht | Abmessungen | Schrift | Befund |
|---|---|---|---|
| Kleinbild | 720 × 1280 bei 360 dpi | 100 und 140 % | Die Dateiauswahl bleibt oben. Bei 140 % sind beide Aufgabenaktionen nach einmaligem Scrollen vollständig sichtbar. Zusätzliche Aufnahmen [DE](../screenshots/FULL_APP_AUDIT/DE-74-small140-scroll.png) und [EN](../screenshots/FULL_APP_AUDIT/EN-74-small140-scroll.png) zeigen den erreichten Zustand. |
| Dunkles Design | 1080 × 2400 bei 420 dpi | 100 % | Start und Dokumente in beiden Sprachen aufgenommen. |
| Großschrift | 1080 × 2400 bei 420 dpi | 140 % | Suche, Dokumenttitel und Beispielzugang bleiben erreichbar. |
| Tablet | 1600 × 2560 bei 320 dpi | 100 % | Die App ordnet Profil und Aktionen zweispaltig an. |
| Telefon 9:16 | 1080 × 1920 bei 420 dpi | 100 % | Einspaltige Ansicht. Vergleich, Vorschau, Start und Dokumente je Sprache aufgenommen. |

[Die Bildauswahl mit direkten Links](../marketing/tablet-v8/README.md) ergänzt die bisherigen zehn Aufnahmen um acht Tablet- und acht 9:16-Telefonbilder. [release_grid_assets.py](../marketing/release_grid_assets.py) prüfte die Rohbilder gegen die Protokolle und alle RGB-Kanäle der 16 neuen Store-Dateien. Die ursprüngliche Auflösung, Dichte, Schriftgröße, App-Sprache und Nachteinstellung wurden wiederhergestellt. Das Tablet ist eine Displaykonfiguration des Emulators. Eine Prüfung auf echter Hardware steht aus.

**Vor einer Veröffentlichung**

1. Die acht alten Telefonaufnahmen 01-DE und 02-EN unter [screens](../marketing/screens/) archiviert lassen. Die zehn neuen 1080 × 2400 Aufnahmen erfüllen das allgemeine [Play-Format](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en) mit einem Verhältnis von 2,22 und maximal 2,3. Für empfohlene Flächen vorzugsweise die vier neuen [9:16-Aufnahmen je Sprache](../marketing/phone916-v8/) verwenden.
2. Die alten Tablet-Bilder 09-EN und 10-DE durch die [neuen Tablet-Ansichten](../marketing/tablet-v8/) ersetzen. Die Vorschau zeigt einzelne knappe Wortgrenzen, etwa bei „1 Verdunstung“. Vor der endgültigen Bildauswahl erneut kontrollieren.
3. Englische Beispielnamen und Dokumente für die Store-Auswahl vorbereiten. Nur fiktive Inhalte verwenden. Alle Aufnahmen gegen den endgültig signierten Stand prüfen und bei Abweichungen wiederholen. Insbesondere die Sichtbarkeit von Luna auf der Startseite und die Beispielansicht beider Grafiken abgleichen.
4. Namen, Zielgruppe, Supportadresse und Verantwortliche bestätigen. Datenschutz, Bedingungen, Löschweg und Datensicherheit fachlich freigeben. Erst nach Freigabe die öffentlichen URLs und einen funktionierenden externen Löschweg prüfen. Die lokalen Hilfeseiten wurden nur als Entwürfe abgenommen.

## Tatsächlich ausgeführte Prüfungen

- [check_brand.py](../marketing/check_brand.py) bestand den Abgleich von Manifest, Namen, adaptiven und monochromen Symbolen, Vektorpfaden, Play-Symbol, App-Farben und allen zehn RGB-Paaren. Sechs Text-Hintergrund-Paare pro Webdesign erreichten mindestens 6,01 zu 1 im hellen und 9,55 zu 1 im dunklen Design.
- [store_assets.py](../marketing/store_assets.py) erzeugte die beiden RGB-Grafiken und prüfte Größe und Pixel der Bildschirmfotos. [check_aso.py](../marketing/check_aso.py) bestätigte für beide Sprachen die gemeinsamen Bildquellen, sechs Funktionsmerkmale, die zusammengefügte Beschreibung und Hinweise zu Version, Luna und Abos.
- [build.py --check](../marketing/site/build.py) bestätigte den Stand der HTML-Dateien. [check.py](../marketing/site/check.py) lief in Edge über Playwright offline bei 320, 390, 768, 1024 und 1440 Pixeln, jeweils hell und dunkel in beiden Sprachen. 20 Kombinationen bestanden die Prüfungen auf Überbreite, Bilder, Navigation, sechs per Tastatur bedienbare Fragen und Sprachwechsel. Alle zehn lokalen Zielseiten zu Hilfe, Datenschutz, Bedingungen, Kontolöschung und Datensicherheit wurden geöffnet und auf Sprache und Hauptüberschrift geprüft. Keine externen Seitenanfragen.
- Visuell geprüft wurden Start, beide Feature-Grafiken, die [deutsche Desktopseite](../marketing/site/de-1440.png), die [englische Mobilansicht](../marketing/site/en-390.png) und beide Galerien [DE](../marketing/site/screens-de.png) / [EN](../marketing/site/screens-en.png). Die lokalen Seiten belegen weder ein erreichbares Supportpostfach noch eine produktive Löschung.
