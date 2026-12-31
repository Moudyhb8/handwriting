
- 2026-12-30T01:53:54+01:00 · A1 · Arbeitskopie bereit, eigene Dienste und AVD werden vorbereitet · git status, git diff, git worktree list, docker ps, adb devices

- 2026-12-30T01:55:29+01:00 · A2 · AVD 5592 und Build der Vorversion gestartet, Konto- und Sitzungslogik in Arbeit · gradlew assembleDebug (Vorversion 8)

- 2026-12-30T01:59:39+01:00 · A3 · Kontodialoge und PDF-Fortsetzung integriert. Vorversion 8 erfolgreich installiert. · assembleDebug assembleDebugAndroidTest

- 2026-12-30T02:02:04+01:00 · A4 · Preview 9 und Test-APK gebaut. Lokale Auth und Mailpit erreichbar, Update beginnt. · gradlew assembleDebug assembleDebugAndroidTest

- 2026-12-30T02:02:36+01:00 · A4 · Sitzung übernommen, Testaufruf für das Laden der Dokumente korrigieren · PreviewUpdateTest#after

- 2026-12-30T02:05:15+01:00 · A4 · Updateprüfung und erster deutscher Kontodurchlauf bestanden. Erneuter Mailversand erfordert eine neue PKCE-Challenge. · PreviewUpdateTest#after, AuthTest, PreviewJourneyTest

- 2026-12-30T02:06:41+01:00 · A4 · Neue S256-Challenge bei erneutem Versand, Formulartrennung und Freigabe der PDF-Berechtigung korrigiert. · assembleDebug assembleDebugAndroidTest

- 2026-12-30T02:11:59+01:00 · A5 · UI-Prüfung läuft in beiden Sprachen. Mailvorlagen, Fehlerszenarien und Deno-Suiten bestanden. · device.py, lab_accounts.py, lab_faults.py, gallery.py

- 2026-12-30T02:15:00+01:00 · A5 · 48 Aufnahmen und beide Sprachen geprüft, Kaltstarts und echte PKCE-Wiederholung bestanden. · device.py, verify_preview.py --logs, gallery.py --check

- 2026-12-30T02:16:03+01:00 · A6 · Nicht verdeckte Startbilder aufgenommen. Rotation DE/EN geprüft. Erneute Updateprüfung mit finaler APK und AVD-Neustart. · device.py, adb reboot nur Auth02

- 2026-12-30T02:19:51+01:00 · A6 · Finale Abnahme der Vorversion und zwei echte Kontowechsel bestanden. Übernahme nur nach SHA-256-Abgleich. · git status, git diff, integration.py

- 2026-12-30T02:20:38+01:00 · A6 · 37 Dateien ohne Konflikt integriert. Zusatzkonten werden getrennt von den zwölf Rollen bereinigt, Dienste neu gestartet. · python integration.py apply

- 2026-12-30T02:27:58+01:00 · A6 · 38 Quelldateien übernommen, Dateiauswahl und Paket erneut geprüft. Eigene Dienste und AVD beendet. · PreviewPickerTest DE und EN, gallery.py --check, preview.ps1 stop

- 2026-12-30T02:32:10+01:00 · A6 · Auth Preview 9 mit lokalem Backend im Hauptprojekt integriert. Die eigene Testumgebung ist gestoppt. Externe Freigaben stehen aus. · python -B PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts/verify_delivery.py
