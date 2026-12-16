# Vom eigenen „s“ zur fertigen Seite

[Startblatt](verification/Handwriting-Start.pdf) · [Drei „s“ im Beispieldokument](verification/Demo.pdf) · [Gesetzte Wiederholungen](verification/Varianten.pdf) · [A4 mit Mathe](verification/Mathe-Beispiel.pdf) · [Bedienung](Bilder_APP/index.html)

## Was die App bereits kann

1. Schreibe im Startblatt das normale „s“ und möglichst auch die zwei weiteren „s“ in deinem üblichen Tempo. Die Unterschiede dürfen klein sein. Die übrigen Felder sind einzeln optional. Für Großbuchstaben gibt es die zweite Seite im [kompletten Satz](verification/Handwriting-Komplett.pdf). Das [Matheblatt](verification/Handwriting-Mathe.pdf) hat größere Felder. Es überschneidet sich bewusst mit dem Komplettsatz und kann als zweite Probe dienen.
2. Beim Import ordnet die App jedes Feld über Seitencode und Position einem Zeichen zu. Die vier Eckmarken müssen sichtbar bleiben. Die Wahl der [Goodnotes-Exportoption](https://support.goodnotes.com/hc/en-us/articles/8537070839183-Choose-Between-Editable-and-Flattened-PDF-Export) beeinflusst, wie Stifteingaben im PDF liegen. Bei brauchbaren InkList-Daten übernimmt die App Linienzüge. Sonst sucht sie in der gerenderten Seite nach dunklen Pixeln, zieht die gedruckte Vorlage ab und legt transparente Masken an. Die konkrete Umsetzung beider Goodnotes-Optionen ist noch an Originaldateien zu messen.
3. Das Profil speichert bis zu fünf Proben je Zeichen. Bei aktivierter Variation wechselt der Satz bei unmittelbar wiederholten Buchstaben zwischen verfügbaren Varianten. Selbst mit einer einzigen Probe kann sich die Platzierung ändern. Schmale und breite Buchstaben werden beim Schätzen der Streuung getrennt betrachtet.
4. Unter **Stil** lässt sich die Stärke ändern. In neuen Dokumenten steht sie auf 80 %. Bei 0 % bleiben Formen und Grundlinie unverändert. Mehrere echte Varianten dürfen weiterhin wechseln. Ältere Dokumente starten ohne zusätzliche Verformung. Die Quelldaten bleiben erhalten.
5. Layout und Export greifen auf dieselbe Folge von Positionen und Transformationen zu. Der Dokumentwert für den Zufallsgenerator, Absatz, Wiederholung, Wortanfang und Zeichenposition sorgen für reproduzierbare Ergebnisse. Der Umbruch berücksichtigt die veränderten Breiten. Nach einer inhaltlichen Änderung kann der betroffene Absatz anders aussehen.

## Wie erfolgt die Auswahl bei vorgegebenem PDF-Layout?

Die aktuelle Version verwendet Seitenindex und Zeichenposition für die Auswahl. Die Satzanalyse berücksichtigt auch Text über Zeilen- und Seitengrenzen. Eine ausdrücklich als Wortende markierte Form hat dort Vorrang vor den gewöhnlichen Proben desselben Zeichens. Auf der Schreibfläche lassen sich auch Satzanfang, Wortanfang und Wortmitte markieren. Importierte Einzelproben bleiben ohne solche Angaben. **Varianten neu mischen** ändert den gespeicherten Zufallswert. Bei einer einzigen unveränderten Probe und ausgeschalteter Variation kann das Bild dabei gleich bleiben.

Im Modus **Originalpositionen** nimmt der Renderer nur einen Teil der normalen Höhen-, Grundlinien- und Neigungsänderung vor. Die Zeichen folgen dem Winkel der Quelle. [Beispiel mit Tabelle](verification/Ebenen-Ausgabe.pdf) und [Grenzen der Einpassung](README.md#was-im-pdf-bleibt) zeigen das Verhalten bei wenig Platz.

## Wie stark darf sich die Form ändern?

Für jeden mehrfach erfassten Buchstaben berechnet die App die mittlere absolute relative Abweichung seiner Breiten vom eigenen Mittelwert. Der mittlere Eintrag der sortierten Werte bestimmt die maximale Breitenänderung. Die Grenze liegt zwischen 2 und 6 %, ohne Mehrfachprobe bei 4,3 %. Diese Grenzen sind vorläufige Gestaltungsentscheidungen. Die reale Verteilung persönlicher Handschriften ist noch zu messen.

Bei voller Stärke streut die Höhe um höchstens 3,6 %. Pro Wort teilt die Schrift eine leichte Neigung und Verschiebung. Pro Buchstabe kommen kleine Änderungen von Winkel, Neigung, Höhe, Breite, Grundlinie und Abstand hinzu. Die Zufallswerte liegen häufiger nahe der Mitte als an den Grenzen. Ziffern, Operatoren, griechische Zeichen des Matheblatts und die Ersatzschrift erhalten keine zusätzliche Verformung. Das normale √ ist ein einzelnes Schriftzeichen. Für strukturierte Ausdrücke gibt es die getrennte experimentelle Formelseite.

Die Methode bewahrt die Linien der Probe. Aus nur einem isolierten Zeichen erfährt sie wenig über verbundene Schreibschrift, Schleifen oder den Übergang von „s“ zu „t“. Ein erkennbar anderer Duktus braucht weitere echte Proben. Derzeit erzeugt kein neuronales Modell neue Handschrift.

## Technische Einstiegspunkte

Alle Android-Pfade beginnen in [com.handscript.app](android/app/src/main/java/com/handscript/app).

| Bereich | Einstieg | Prüfpunkt |
|---|---|---|
| A4 und Registrierung | document/sample/CompactSheet.kt, Ink.kt, Import.kt | Leerer Bogen bleibt leer, Drehung und ältere V1-Codes |
| Handschrift | handwriting/storage/HandwritingProfileStore.kt, handwriting/render/NaturalWriting.kt | Profilrevision bleibt reproduzierbar, keine Kopie eines Nachbarzeichens bei vorhandenen Alternativen |
| Satz | handwriting/render/Paper.kt, document/pdf/PaperPainter.kt | Masken und Pfade folgen demselben Umbruch |
| Bedienung | presentation/studio/Welcome.kt, Home.kt, Profiles.kt, Editor.kt | Lokaler Name, Vorlagenauswahl, Nachtrag, Mathepalette, Vorschau |
| Nachweise | [WritingTest](android/app/src/test/java/com/handscript/app/WritingTest.kt), [CompactTest](android/app/src/androidTest/java/com/handscript/app/CompactTest.kt) | Grenzen, reproduzierbares Layout, V2 leer und voll, drei verschiedene „s“ |

Die Gestaltung orientiert sich an der Hierarchie von Inhalt und Bedienelementen in [Apples Materialleitfaden](https://developer.apple.com/design/human-interface-guidelines/materials). Die Oberfläche läuft nativ mit Compose. Name und Daten bleiben auf dem Gerät. Bei vorhandener Gerätesperre fordert die lokale Einrichtung eine Bestätigung über [KeyguardManager](https://developer.android.com/reference/android/app/KeyguardManager) an. Der Name ist keine Zugriffskontrolle für gespeicherte Dokumente. Die Illustration und die synthetischen Testproben verwenden [Caveat](https://github.com/google/fonts/tree/main/ofl/caveat) mit [beiliegender Lizenz](android/app/src/main/assets/fonts/OFL-Caveat.txt).

## Welche Technik könnte den Stil weiter verbessern?

| Ansatz | Geeignet für | Konkreter Versuch |
|---|---|---|
| [Latent Doodle Space](https://research.google/pubs/latent-doodle-space/) | Statistische Formvariation zwischen korrespondierenden Strichen | Bei echten Stiftdaten Startpunkt, Richtung und Reihenfolge angleichen. Nur bei passenden Strichen Zwischenformen testen. |
| [Android MotionEvent](https://developer.android.com/develop/ui/compose/touch-input/stylus-input/advanced-stylus-features) und [ML Kit Digital Ink](https://developers.google.com/ml-kit/vision/digital-ink-recognition/android) | Erfassung von Stiftmerkmalen und Erkennung zeitlich geordneter Striche | Mit echtem Stift Druck, Zeit und Abbruch prüfen. Erkennung als Hinweis auf ein falsch gefülltes Feld testen. Bei Bildmasken fehlen zeitliche Daten. |
| [VATr, CVPR 2023](https://openaccess.thecvf.com/content/CVPR2023/papers/Pippi_Handwritten_Text_Generation_From_Visual_Archetypes_CVPR_2023_paper.pdf) | Neue Wörter nach visuellen Buchstaben- und Stilbeispielen | Unbekannte deutsche Wörter einschließlich ä, ö, ü und ß gegen den aktuellen Satz vergleichen. Die [Codelizenz](https://github.com/aimagelab/VATr/blob/main/LICENSE) getrennt von Daten und Gewichten prüfen. |
| [Diffusion Brush, ICCV 2025](https://openaccess.thecvf.com/content/ICCV2025/papers/Dai_Beyond_Isolated_Words_Diffusion_Brush_for_Handwritten_Text-Line_Generation_ICCV_2025_paper.pdf) | Zusammenhängende Zeilen mit wechselnden Wortabständen | Zeilenrhythmus, fehlende Zeichen und Buchstabenverwechslungen separat messen. Matheausdrücke zunächst im vorhandenen Renderer lassen. |
| [LiteRT für Android](https://developers.google.com/edge/litert/android) und [ONNX Runtime Mobile](https://onnxruntime.ai/docs/tutorials/mobile/) | Lokale Ausführung eines geeigneten Modells | Zuerst unterstützte Operatoren, Modellgröße und Speicherbedarf ermitteln. Erst nach erfolgreichem Modellvergleich auf einem definierten Android-Gerät messen. |

## Entscheidung über einen KI-Versuch

Für den [Pilot](PILOT.md) pro Person eine freigegebene Vorlage und einen separat geschriebenen Vergleichstext aufnehmen. Namen durch lokale Codes ersetzen. Testwörter aus den Stilproben heraushalten. Eine gleich lange Textprobe bei 0 und 80 % sowie die echte Referenz verdeckt und in wechselnder Reihenfolge zeigen. Abfragen, welche Probe zur Person passt und welche Zeichen falsch gelesen werden. Beispiele sind „Wasser“, „Straße“, „dasselbe“, „fließen“, „größer“, „Schlüssel“ und „√(16) + 2² = 8“.

Erst bei messbaren Schwächen ein generatives Modell in einem getrennten Versuch vergleichen. Für jedes Wort die Abweichungen zwischen beabsichtigtem Text und unabhängiger Transkription erfassen. Schon ein verlorenes Minus oder ein vertauschtes Gleichheitszeichen ist für das Beispiel ein Fehler. Zusätzlich Wiedererkennung, Zeit bis zur ersten Vorschau, Spitzenbedarf an Speicher, Dateigröße und Verhalten ohne Netz prüfen. Vor einer Integration müssen Einwilligung, Datenherkunft, Gewichts- und Modelllizenzen geklärt sein. Private Proben bleiben aus Trainingssätzen und externen Diensten ausgeschlossen.

Alle gezeigten Schriftbeispiele sind synthetisch. Sie belegen den technischen Ablauf. Eine Blindstudie mit echten Handschriften steht aus.
