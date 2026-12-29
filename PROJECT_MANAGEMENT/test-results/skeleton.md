# V4.3 · Mittellinien und sichtbare Punkte

Beim Ausdünnen konnte ein abgesetzter Punkt aus 2 × 2 Pixeln vollständig verschwinden. Der erste JVM-Lauf von SkeletonTest.smallDetachedDotSurvivesThinning lieferte für ein i nur einen Pfad statt zwei. Bei der parallelen Entfernung waren alle vier Nachbarn zur Löschung vorgesehen. SampleSkeleton erhält jetzt einen Punkt, sofern das Quadrat auf allen Seiten frei liegt. Angeschlossene Striche werden wie bisher verarbeitet.

- [Vier JVM-Tests](jvm.txt) prüfen abgesetzte Punkte von 1 × 1 bis 8 × 8 Pixeln, zwei Punkte gleichzeitig am oberen Rand, eine geschlossene Schleife mit freiem Innenraum sowie die beiden getrennten Striche eines Gleichheitszeichens.
- [NotesTest.smallDotVisibleInBothPreviewAndExport](android-dot.txt) verwendet eine synthetische, nur für den Test erzeugte Maske und die V4-Verarbeitung über OpticalInk, PaperPainter und Android PdfRenderer. Der Test zeichnet ein kleines i auf eine leere Seite ohne Seitennummer und öffnet die temporäre Ausgabe. Bei dreifacher Auflösung müssen zwei getrennte Tintenbereiche sichtbar sein. Die vertikale Abweichung ihrer Anfänge zwischen Vorschau und Export darf jeweils höchstens zwei Pixel betragen. Das Profil muss seine ursprüngliche Maske behalten. Diese Prüfung sowie der [gesamte ausgewählte Android-Lauf](android-continuation.txt) waren erfolgreich.

Die [frühere Importkorrektur](quality.md) betraf seitlich versetzte Punkte. Dieser zweite Fehler lag nach der Übernahme im Rendering. Die Prüfung deckt keine komplette Bewertung der natürlichen Strichstärke ab.

## Stiftstärke in OpticalInk

Der [Android-Test der Varianten](android-weights.txt) prüft synthetische Schleifen mit gleicher Außenkontur. Die erste Annahme, eine 26 Pixel breite Linie müsse entfernt werden, war zu streng. Der Filter richtet sich nach der normalisierten Strichbreite. Diese Variante bleibt bei der geprüften Referenz erhalten und bekommt dieselbe Zielstärke wie die drei mittleren Formen mit 7, 9 und 10 Pixeln. Im zweiten Kontrollprofil fallen die 1 und 33 Pixel breiten Varianten desselben Zeichens auf der Renderkopie weg. Eine einzelne dünne Probe eines anderen Zeichens bleibt erhalten, weil keine Alternative vorhanden ist. Die Test-PDF ließ sich erneut öffnen. Das serialisierte Ausgangsprofil war nach dem Rendern unverändert.

Diese Kontrolle prüft die gewählte Stiftstärke und die Auswahl der Formen. Wahrgenommene Tintendichte und Kantenschärfe auf realen Seiten benötigen zusätzlich den visuellen Variantenvergleich.

## Portable Strichprofile

TraceProfile wies im ersten Test auch bei einem vorhandenen Stamm einen i-Punkt aus einem einzelnen Koordinaten- und Drucktripel zurück. Jetzt genügt ein einzelner Kontakt für diesen Teil der Form. Mindestens ein Pfad muss weiterhin zwei oder mehr Punkte haben. [NightWritingTest](jvm.txt) prüft Punkt, Stamm, Nachbarzeichen und Grundlinie sowie die Ablehnung leerer, verkürzter und ausschließlich aus Einzelpunkten bestehender Formen. Diese Änderung betrifft das portable Format handwriting/1. Einzelne Stiftkontakte in PDF-InkList-Annotationen durchlaufen einen eigenen Importweg. Dort waren bis zur folgenden Korrektur mindestens zwei Punktpaare pro Pfad erforderlich.
## Einzelne Kontakte in PDF-Anmerkungen

PdfWorker übernimmt gültige einzelne Koordinatenpaare und prüft das Punktbudget vor dem Kopieren der Werte. Die Registrierung und die Begrenzung auf die betreffende Vorlagenzelle bleiben erhalten. Bei einem Buchstaben braucht der Vektorimport zusätzlich mindestens eine Linie mit Bewegung. Die Importvorschau zeichnet den einzelnen Punkt auch bei einer Annotation ohne eigene Darstellung. Die freie Notizansicht zeichnet Kontakte auf dem Vektorbild mit. Hat eine Seite nur Einzelkontakte, bleibt die gerenderte Seite Grundlage für die Erkennung.

[InkTapTest](../../android/app/src/androidTest/java/com/handscript/app/InkTapTest.kt) erzeugt auf Android eine Vorlage mit Stamm, i-Punkt, zwei losen Kontakten im Nachbarfeld und einer ungeraden Koordinatenfolge. Der Worker liefert vier gültige Pfade im richtigen Koordinatensystem. Stamm und Punkt erreichen das Profil als zwei Pfade mit drei und einem Punkt. Das Nachbarfeld wird nicht als Vektorbuchstabe akzeptiert. Der bisherige Ink-Import aus editable.pdf besteht weiterhin. Beide Fälle bestanden in den [33 Android-Tests](android-qa.txt).
