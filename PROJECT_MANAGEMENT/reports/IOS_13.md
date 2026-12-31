# V06-063 · Handwriting für iPhone und iPad

**Stand am 31.12.2026** · Apple-Quellprojekt in Prüfung. Der iOS-Build, die Simulatoren und das physische Gerät sind noch offen.

[Xcode-Projekt als ZIP](../../release/ios-13/HANDWRITING-iOS-13.zip) · [Anleitung](../../ios/README.md) · [Prüfsumme](../../release/ios-13/SHA256.txt) · [Swift-Testlauf](../test-results/Apple_13/Swift.txt)

## Umfang

Die [auf dem Galaxy A51 geprüfte lokale Fassung 1.0.2 (13)](../../release/writing-13/INSTALLATION.md) dient als Referenz. Die neue App verwendet SwiftUI ab iOS und iPadOS 17. Alle 127 Zeichenformen aus HandTraces.kt und die vorhandene Schrift Caveat sind übernommen. Das Projekt enthält den Einstieg, Profile, die Vorlagen, Notiz- und Profilimport, direkte Eingabe, die lokale Rechenfunktion, PDF-Editor mit Stilwahl, Teilen, Speichern und Bibliothek. Apple Vision übernimmt die lokale Texterkennung, PDFKit die PDF-Verarbeitung. Die Inhalte der Android-Bibliothek werden nicht automatisch kopiert.

Die App nutzt den geschützten App-Speicher ohne Geräte-Backup für ihre Bibliothek. Das Apple-Projekt hat keine externe KI, keine Online-Anmeldung und keine Käufe. Der geplante Bundle-Identifier com.handscript.app ist vorläufig. Er wurde nicht registriert. Keine Änderung an Android, Konten, Signierung, Produktivsystemen oder API-Budget.

## Prüfergebnisse unter Windows mit isoliertem Linux-Swift 6.0.3

| Prüfung | Ergebnis |
|---|---|
| Syntax | 28 Swift-Dateien der App, vier für Unit-Tests, eine für UI-Tests geparst |
| XCTest ohne Apple-SDK | 21 von 21 bestanden. Sechs Profiltests, vier für Schrift und Mathematik, sieben für Aufgaben, vier für die Bibliothek |
| Beispielkatalog der Aufgaben | 38 erwartete Verhaltensweisen im separaten Abgleich, davon vier bewusst ungelöste Bildaufgaben |
| Projekt | Alle 131 Projektelemente eingelesen. Drei Zielzuordnungen, Projektverweise und Ressourcen geprüft. plutil akzeptiert Projekt, beide Sprachen, Info.plist und PrivacyInfo.xcprivacy |
| Archiv | 55 Dateien entpackt bzw. aus dem Archiv gelesen und byteweise mit den Projektdateien verglichen. Enthält keine Profile aus der Gerätebibliothek und keine Signierdaten |

Für die lokalen Swift-Tests lagen die Linux-Header in einem separaten temporären Verzeichnis. Die Warnungen zu libc und SDKSettings.json betreffen diese isolierte Umgebung. Der Swift-Compiler konnte alle 21 portablen Tests übersetzen und ausführen. Die Syntaxprüfung deckt die Typen und die Laufzeit der Apple-Frameworks nicht ab.

### Schrift und Seitenaufteilung

[Wasserkreislauf](../test-results/Apple_13/Geometrie-1.png) · [Querformat](../test-results/Apple_13/Geometrie-2.png) · [Umlaute und Strichstärke](../test-results/Apple_13/Schriftprobe.png)

Diese Bilder sind **Prüfansichten der Swift-Geometrie**. Für den Vergleich wurden die Android-Testdateien B-Start.pdf und C-Ergaenzen.pdf mit einem lokalen PDF-Leser als Graustufenraster bereitgestellt. Die Swift-Auswertung übernahm eine und sieben Proben. Der lokale Leser lieferte auch die Zeilenpositionen von positions.pdf. Ein temporärer Zeichenkontext protokollierte die Pfade aus dem Swift-Zeichner. Von 653 Zeichen entfielen 415 auf das Hochformat und 238 auf das Querformat. 358 stammten aus Proben, 295 wurden angenähert. Die Geometrie meldete keine fehlenden Formen und keinen Überlauf. Bei „erwärmt“ steht der Buchstabenkörper auf der Zeile. Die Testbilder belegen weder ein iOS-Rendering noch identische Ausgaben unter PDFKit.

## Abnahme auf Apple-Hardware

Unter macOS im entpackten Projekt mit installiertem [Xcode](https://developer.apple.com/support/xcode/) und je einem iPhone- und iPad-Simulator ausführen.

```bash
bash Scripts/test-apple.sh
```

Der Lauf umfasst insgesamt 30 Fälle pro Simulator. Sieben Apple-spezifische Unit-Tests und zwei UI-Tests benötigen noch die erste Ausführung. In den Ergebnisdateien die angehängte PDF „Wasserkreislauf-iOS.pdf“ gegen die [Android-Ausgabe](../../release/writing-13/Wasserkreislauf.pdf) prüfen. Vor einer Freigabe müssen insbesondere die PDFKit-Textpositionen, die Hintergründe komplexer PDFs, das Zeichnen auf dem iPad, Kamera und Bilderkennung, das Öffnen aus Dateien, VoiceOver und die Signierung auf dem Zielgerät geprüft werden. Der Hintergrund im Originalformat wird gerastert. Text auf Bildern oder dicht gesetzte Tabellen können dabei sichtbar abweichen. Keine Freigabe und kein Upload.

Die bisherige Erkennungsaufgabe V04-001 bleibt mit H025 in [Kontrollseiten](V04_KONTROLLSEITEN.md) dokumentiert. Die Apple-Testdateien sind keine unabhängigen neuen Kontrollseiten.
