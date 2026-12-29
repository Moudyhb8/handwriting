# Lokale Paketprüfung für RC1 Cloud

Stand 29.12.2026. **Kein Cloud-RC vorhanden.** Der Prüfer liest ausschließlich das vorbereitete Verzeichnis `release/cloud-rc1` am Projektstamm. Er erstellt und signiert kein Paket, lädt nichts hoch und liest keine Zugangskonfiguration. Die bisherigen [Offline-Prüfungen](../../../verification/check_rc.py) und [Debug-Matrix](../../../verification/build_record.py) bleiben getrennt.

## Reproduktion

Vom Repository-Stamm aus starten. Versionscode 7 und Versionsname 1.0.0 sind hier nur Beispiele. Im echten Lauf die zur Version gehörenden Werte nach Bestätigung in der Play Console einsetzen.

```powershell
python -B PROJECT_MANAGEMENT/release/preflight/test_preflight.py -v
python -B PROJECT_MANAGEMENT/release/preflight/preflight.py --version-code 7 --version-name 1.0.0
```

Zwölf Tests mit synthetischen Dateien bestanden. Der anschließende Lauf gegen den vorgesehenen Pfad endete erwartungsgemäß mit `BLOCKED: package missing` und Exit 1. Keine Release-Artefakte wurden dabei hergestellt.

## Dateinamen für dieses Prüfwerkzeug

| Relativer Pfad im künftigen Paket | Erwartung |
|---|---|
| HANDWRITING.aab und HANDWRITING.apk | Release-Bundle und daraus erstellte universelle Test-APK |
| manifest.xml | Lesbarer XML-Export des Release-Manifests für die geprüfte Version |
| mapping.txt | R8-Zuordnungen aus demselben Build. Zugriff intern beschränken |
| TEST_REPORT.md und KNOWN_ISSUES.md | Tatsächliche Prüfergebnisse und verbleibende Probleme |
| INSTALL.md, PILOT.md, PLAY_CHECKLIST.md | Installationshinweise, Pilotplan und Play-Checkliste |
| screens/index.md | Verzeichnis mit relativen Links zu allen Bildern |
| screens/de/01-home.png und screens/en/01-home.png | Beispielnamen für mindestens eine geprüfte PNG-Datei je Sprache. Weitere Bilder nach dem Muster zwei Ziffern, Bindestrich, Kleinbuchstaben, Zahlen oder Bindestriche |
| SHA256SUMS | UTF-8. Je Datei SHA-256 in kleinen Hexzeichen, zwei Leerzeichen und der relative Pfad mit Schrägstrichen. Die Prüfliste selbst wird ausgelassen |

Zuerst nur bereinigte, separat geprüfte Inhalte bereitstellen. Keine gesamten Ordner kopieren. Insbesondere keine Pilotantworten, privaten Schriftproben, Export-PDFs, Gerätelogs, Schlüssel oder ungeprüften Screenshots hinzufügen. Für den Pilotplan kann der [Arbeitsentwurf](../pilot/PILOT.md) als Grundlage dienen. Begleitmaterial außerhalb der Paketliste über geprüfte interne Verweise erschließen.

Mit `--print-checksums` gibt der Prüfer nach erfolgreichen Strukturprüfungen einen **Vorschlag** für die Liste aus. Der Modus prüft keine vorhandenen Hashes. Eine unabhängig aufbewahrte Prüfliste der freigegebenen Quelldateien vorziehen. Bei Abweichungen die Ursache klären und keine vorhandenen Werte automatisch ersetzen.

## Aussagekraft

Der Prüfer kontrolliert Inventar, Dateigrößen, Verknüpfungen, Hashabdeckung, Release-Flags, Paketkennung, SDK-Werte des aktuellen Projekts, Berechtigungsrahmen, R8-Kennung, Sprachgalerie und typische private Dateitypen oder sensible Muster. Für das Bundle und die universelle APK werden ZIP-Struktur, DEX-Kennung, ARM64-OCR, native Bibliotheken und die Ausrichtung der ELF-Ladesegmente geprüft. Beide Archive müssen dieselben nativen Bibliotheken enthalten. Die Dateinamen und Größenlimits sind lokale Prüfkonventionen.

Die Inhaltsprüfung findet keine personenbezogenen Daten in Pixeln zuverlässig. Textinhalte, Screenshots, Anbieterfreigaben und Datenschutz müssen manuell geprüft werden. Der getrennte XML-Export beweist allein keine Übereinstimmung mit den Binärmanifesten. Ein erfolgreiches Ergebnis ersetzt weder bundletool, apksigner, Zertifikatsvergleich, ZIP-Ausrichtungsprüfung oder 16-KiB-Gerätetest noch Abnahmen von OCR, Auth, Billing und KI. Die SHA-256-Liste ist keine Signatur. Ohne diese separaten Nachweise bleibt die Release-Freigabe offen.
