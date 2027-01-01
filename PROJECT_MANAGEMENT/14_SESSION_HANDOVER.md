# Übergabe

2027-01-01T19:17:26+01:00 · main · 3a0d8c360d

V07-053 in [dieser Phase](phases/V07_BACKEND_AUTH.md). In android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt bei prepareInput die Behandlung reiner Bildseiten vom Lösungsweg trennen. Zuerst in PreviewJourneyTest.kt mit synthetischer Scan-PDF prüfen, dass vor Zustimmung kein Auftrag entsteht und das eigene Schriftprofil unverändert bleibt.

Zuletzt abgeschlossen wurde V07-056. Der letzte verifizierte Schritt war V07-056.

## Prüfstand

Start-Labor.ps1 -Modus Starttest mit endgültigem Paket und beiden Startarten erfolgreich. Die Demo nutzt die synthetisch ausgefüllte Vorlage. Kein externer Dienst wurde verändert. Lauf 24 und 25. Speichern der ausgefüllten Vorlage wegen nicht unterstützter Zeichen abgelehnt. Nach Korrektur des Vorlagenalphabets und Trennung der beiden erzeugten Ersatzformen behoben.

- [Lokale Galerie](test-results/Flow17/index.html) und [Prüfprotokoll](test-results/Flow17/gallery.txt) · [PowerShell-Helfer](test-results/Flow17/starttest2.txt) · [E-Mail-Texte](test-results/Flow17/mail.txt) · [Gesamtbericht](reports/PRODUCT_FLOW_ABNAHME.md).
- Zusätzlich vier [Prüfungen mit fünf und 24 Seiten](test-results/Flow17/measurements.txt) bestanden. 24 Seiten mit Renderfassung 2 in 0,977 s exportiert. Erster Bildpuffer nach 4,629 s. Sichtbare erste Seite noch nicht getrennt gemessen.
- [Telefon](test-results/Flow17/device28.txt) und [Tablet-Ansicht](test-results/Flow17/device29.txt) je 24 Prüfungen bestanden. Leere und ausgefüllte Vorlage, Swift-Transfer, Lösung, private Exportdatei, Dokumentkonflikt und getippte Umwandlung. [Acht PDF-Dateien](test-results/Flow17/pages.txt).
- [Build](test-results/Flow17/verify7.txt) · [Bestand](test-results/Flow17/inventory.txt) · [Paket](../release/flow-17/ANLEITUNG.md) · [Aktuelle Prüfsummen](../release/flow-17/SHA256SUMS.txt). 301 Android-Debug- und 292 Release-Tests bestanden. Keine bezahlten Aufrufe, keine Veröffentlichung.
- [Sicherer Dateitransfer](test-results/Flow17/storage5.txt) · [Swift](test-results/Flow17/swift9.txt) · [Apple-Skripte](test-results/Flow17/iosCI3.txt) · [Deno](test-results/Flow17/denofinal.txt) · [Pixelvergleich](test-results/Flow17/pdf-comparison.txt).
- [Bericht mit früheren Zwischenständen](reports/PRODUCT_FLOW_ABNAHME.md) · [Befehle](verification/accounts/FLOW17.md) · [Arbeitsblatt](../android/app/src/androidTest/assets/flow17.pdf) · [Lösung](test-results/Flow17/phone-de-template.pdf) · [Umwandlung](test-results/Flow17/phone-de-convert.pdf).

[Konten 10](reports/V07_KONTEN.md) · [Labor und APK](../release/accounts-10/INSTALLATION.md) · [Gerät](test-results/accounts/device.txt) · [Galerie DE/EN](screenshots/ACCOUNTS/index.html) · [Fachblätter](reports/V05_FACHBLAETTER.md) · [Kontrollseiten](reports/V04_KONTROLLSEITEN.md)

## Historische Referenz der Vorschau 8

[Build](test-results/continuation/acceptance-final.txt) · [Android](test-results/continuation/android-final.txt) · [JVM Debug](test-results/continuation/debug-tests.txt) · [JVM Release](test-results/continuation/release-tests.txt) · [Backend](test-results/continuation/v10-transport.txt) · [Optimierter Testlauf](reports/CONTINUATION_02.md) · [Galerie](screenshots/FULL_APP_AUDIT/index.html)

[Prüfbericht](reports/V10_FORTSETZUNG.md) · [PDF-Vergleich](comparisons/continuation/Schriftvergleich.pdf) · [Play-Vorlagen](reports/V11_VORSCHAU_8.md) · [Release-Abgleich](release/PLAY_ABGLEICH.md)

[Testversion](../release/cloud-preview/INSTALLATION.md) · [274 Einzelbewertungen](test-results/continuation/aufgaben.csv) · [Betreiberaufgaben](MOUDY_TODO.md)

## Offene Punkte

- Siehe [Gesamtbericht](reports/PRODUCT_FLOW_ABNAHME.md). Ungeprüfte persönliche Schriftqualität, Übernahme von Altbeständen, Originalebenen, Transkription und Folgewerte. Konfliktkopie nur für Dokumente auf neuem Papier auf Android lokal geprüft.
- Google, Apple und Identitätsverknüpfung unvollständig. Kein Nachweis echter Zustellung, Kaufrechte, Freigabe, Signierung oder Pilot.
- SwiftUI und CryptoKit erfordern Xcode. Kein Apple-Hardwaretest. Die Datenübertragung wurde unter Linux geprüft.
- Alle Änderungen sind lokal. Keine Live-Konfiguration erfasst oder geändert. Vor Freigabe Schlüssel ersetzen und Löschjob, Speicherfristen, Kontingente sowie alle Plattformen im genehmigten System prüfen.
- Siehe MOUDY_TODO.md für Play-Konto, Zertifikat, Testprodukte, Anbieter- und Rechtsangaben, Mail, Pilotgruppe sowie Freigaben. Keine neue Modellfreigabe.

Früherer Einzelversuch abgeschlossen. Keine neuen Modellkosten. Freigegebener Betrag für diesen Lauf 0 USD. Der frühere rechnerische Rest ist keine Freigabe. [Kosten und Freigaben](11_COST_ANALYSIS.md) · [Externe Voraussetzungen](10_EXTERNAL_REQUIREMENTS.md)

216 Einträge in git status --short. Details in modified_files. [Dateiliste und Commit](PROJECT_STATE.json).

## Nächster Schritt

In android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt bei prepareInput die Behandlung reiner Bildseiten vom Lösungsweg trennen. Zuerst in PreviewJourneyTest.kt mit synthetischer Scan-PDF prüfen, dass vor Zustimmung kein Auftrag entsteht und das eigene Schriftprofil unverändert bleibt.

```powershell
Get-Content android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt -Encoding UTF8 | Select-String 'private suspend fun prepareInput' -Context 0,28
```
