# Übergabe

2026-12-30T02:32:10+01:00 · A6 · LOCAL_VERIFIED

Auth Preview 9 mit lokalem Backend im Hauptprojekt integriert. Die eigene Testumgebung ist gestoppt. Externe Freigaben stehen aus.

Bei Fortsetzung den integrierten Stand prüfen. Für manuelle Tests das isolierte Labor gemäß Installationsanleitung starten. Vor A7 die Betreiberentscheidungen und die ausdrücklich erlaubte Testumgebung abgleichen.

Siehe [Arbeitsstand](AUTH_STATE.json) und [Protokoll](CHANGELOG.md).

[Start](START_HERE.md) · [Morgenbericht](MORNING_REPORT.md) · [Integration](INTEGRATION_HANDOVER.md) · [Testfälle](TEST_RESULTS.md) · [Betreiberentscheidungen](MOUDY_TODO.md)

Die Arbeitskopie liegt unter `C:\hw-auth02`. Die fünf eigenen Container und der eigene Emulator auf 5592 sind gestoppt, die elf verbleibenden Testrollen liegen nur im Labor. Die [Testversion](../../release/auth-preview/INSTALLATION.md) benötigt das dazugehörige TLS-Zertifikat. Kein externer Dienst wurde verändert.

~~~powershell
Set-Location C:\handwriting
python -B PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts/verify_delivery.py
~~~
