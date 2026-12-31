# Store-Aufnahmen im Tablet- und Telefonformat

30. Dezember 2026 · Handwriting 1.0.0 (8) · R8-optimierter Build mit Testsignatur. Die Bilder zeigen die echte Oberfläche des isolierten Android-Emulators Handwriting01 mit synthetischen Testdaten. Die Größenangaben basieren auf dem eingestellten Android-Display. Ein physisches Tablet wurde hier nicht geprüft.

| Bildschirm | Tablet DE | Tablet EN | Telefon DE | Telefon EN |
|---|---|---|---|---|
| Vergleich der Beispielschrift | [DE](DE-01-example.png) | [EN](EN-01-example.png) | [DE](../phone916-v8/DE-01-example.png) | [EN](../phone916-v8/EN-01-example.png) |
| Vorschau der Lernseite | [DE](DE-02-preview.png) | [EN](EN-02-preview.png) | [DE](../phone916-v8/DE-02-preview.png) | [EN](../phone916-v8/EN-02-preview.png) |
| Startseite | [DE](DE-03-start.png) | [EN](EN-03-start.png) | [DE](../phone916-v8/DE-03-start.png) | [EN](../phone916-v8/EN-03-start.png) |
| Dokumente | [DE](DE-04-library.png) | [EN](EN-04-library.png) | [DE](../phone916-v8/DE-04-library.png) | [EN](../phone916-v8/EN-04-library.png) |

Die [unveränderten Originale](../../screenshots/FULL_APP_AUDIT/) liegen für Tablets als Nummer 62 bis 65 vor, für Telefone als Nummer 70 bis 73. Tablet-Ansichten sind 1600 × 2560 bei 320 dpi breit genug für die zweispaltige Startseite. Telefonaufnahmen zeigen den einspaltigen Ablauf bei 1080 × 1920 und 420 dpi. Alle 16 Dateien sind 24-Bit-PNGs. [Die lokale Prüfung](../release_grid_assets.py) vergleicht jeden RGB-Kanal bei Originalauflösung und kontrolliert die [Prüfsummen des Aufnahmelaufs](../../test-results/continuation/release-grid.json). Es wurde weder zugeschnitten noch gestreckt.

„Meine Schrift“ und „Der Wasserkreislauf“ stammen aus dem Testspeicher. Die App behält die Namen und die Sprache der PDF auch auf Englisch bei. Auf der Vorschauseite sind 358 von 653 Zeichen aus der Probe ausgewiesen. Der Text enthält geschätzte Formen. Bei „1 Verdunstung“ und „Wasser verdunstet und steigt“ sind auf dem Tablet einzelne Abstände knapp. Vor einer öffentlichen Auswahl den künftigen Kandidaten kontrollieren, auch mit einem englischen Testdokument. Die übrigen [Store-Prüfungen](../../reports/V11_VORSCHAU_8.md) gelten weiterhin.
