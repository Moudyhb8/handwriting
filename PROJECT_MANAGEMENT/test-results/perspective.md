# Perspektivische Notizen

Die [synthetische Eingabe](Perspektive.pdf) enthält ein liniertes Blatt auf dunkler Fläche. Zur Kontrolle wurde Caveat auf 1200 × 1800 Pixel gesetzt und auf ein Viereck mit den Ecken (185,143), (1025,70), (1150,1720) und (54,1680) abgebildet. Dieselbe Datei wurde in der deutschen App auf Handwriting01 unter Android API 37 wiederholt geöffnet.

- [Ohne Korrektur](../screenshots/53-Perspektive-vorher-DE.png) erschienen 15 vermeintliche Zeilen. Die erste bestand nur aus Hilfslinien.
- [Nach der Projektion](../screenshots/54-Perspektive-nachher-DE.png) blieben zwei Zeilen. Die interpolierten Übergänge zur Unterlage verzerrten aber die Wortgrenzen.
- Nach Ausschluss der vier äußersten Pixel der Arbeitskopie stimmen die drei Wortbereiche in [Zeile 1](../screenshots/56-Perspektive-Rand-DE.png) und [Zeile 2](../screenshots/57-Perspektive-Rand2-DE.png). Die Texterkennung verwechselt weiterhin L und C in „Licht“.

NotePerspective sucht vier helle Papierkanten auf dunkler Unterlage und verlangt auf jeder Kante mindestens 33 passende Punkte aus 40 Messungen. Fehlt eine Kante, wird die Projektion ausgelassen. Die Abbildung verwendet das Seitenverhältnis der Eingabeseite. Sie kann Schrift direkt am Rand beschneiden. Sie ist für ein einzelnes großes Blatt mit sichtbarem Rand vorgesehen. Unruhige Hintergründe und echte Kamerabilder sind offen.

Der JVM-Test prüft die Eckpunkte sowie fehlende Kanten und leere Bilder. NotesTest prüft mit einer zweiten, per Android-Matrix erzeugten Seite die Anzahl der Zeilen und die Breiten aller sechs Regionen. [Android-Protokoll](android-continuation.txt) · [JVM](jvm.txt)
