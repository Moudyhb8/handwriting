# Testkonten und lokaler Betrieb

**Zwölf definierte Fälle pro Durchlauf** wurden mit zufälligen, nur im Arbeitsspeicher gehaltenen Passwörtern in der lokalen Supabase-Instanz erstellt. Belege siehe [Konten](test-results/lab-accounts.txt) und [Zusatzprüfungen](test-results/lab-faults.txt). Die Zählung bezeichnet die zwölf Rollen einer Abnahme. Neustarts und Wiederholungen verwenden frische Identitäten. Die kurzlebigen Fehlerproben, Diagnosen und Android-Konten zählen separat.

| Fall | Geprüfter Zustand |
|---|---|
| ACCOUNT_01 | Normale Anmeldung vor der Bestätigung abgelehnt. Die Adresse bleibt unbestätigt. |
| ACCOUNT_02 | Kostenloses Konto, Zugriff nur auf die eigenen Daten. Tarifangabe in den Benutzer-Metadaten wirkungslos. |
| ACCOUNT_03 | Bestätigtes Konto plus separat erzeugte lokale TraceProfile-Datei mit vier geometrischen Zeichen. |
| ACCOUNT_04 | Bestätigtes Konto plus drei lokal erzeugte und wieder eingelesene Übungs-PDFs. |
| ACCOUNT_05 | Das Ende einer eigenen Sitzung wurde lokal in die Vergangenheit gesetzt. Keine Verlängerung und kein Profilzugriff. |
| ACCOUNT_06 | Fünf von fünf Seiten im lokalen Testplan verbraucht. Die nächste Anfrage erhält HTTP 429. |
| ACCOUNT_07 | Simulierte aktive Testbindung mit Auslieferungsbeleg ergibt Pro. |
| ACCOUNT_08 | Abgelaufene Testbindung fällt auf den kostenlosen Tarif zurück. |
| ACCOUNT_09 | Registrierung, Bestätigung, Reset und doppelte Adressbestätigung über den deutschen Mailpit-Posteingang. |
| ACCOUNT_10 | Eigener KI-Testlauf und Meldung, anschließend vollständige Löschung. Neun Datenbankabfragen auf verbliebene Zeilen, Anmeldung und Refresh geprüft. |
| ACCOUNT_11 | Unabhängige zweite Identität. Fremde Profiländerungen und Meldungen abgewiesen. Die Löschung des anderen Kontos hat dieses Konto nicht entfernt. |
| ACCOUNT_12 | Derselbe Mailablauf wie bei ACCOUNT_09 auf Englisch. |

Die ergänzenden Dateien der Fälle 03 und 04 liegen unter dem gewählten Laborpfad in fixtures, dann im jeweiligen Laufordner und Fallordner. Die Konten selbst besitzen keine Cloud-Kopien dieser Dateien. Die Laborprüfung erzeugt die Dateien, sie importiert sie nicht automatisch in Android. Der tatsächliche Geräteablauf wird separat im [Testbericht](TEST_RESULTS.md) bewertet.

## Lokale Umgebung

Benötigt werden Docker Desktop mit lokalem Linux-Kontext, Python 3.13, PyJWT, PyMuPDF und Deno. Im Test waren PyJWT 2.15.1, PyMuPDF 2.3 und Deno 2.9.10 vorhanden. Der lokale Launcher verwendet die vorhandenen Images von public.ecr.aws/supabase für postgres 17.11.0.006, gotrue v2.197.0, postgrest v16.5, mailpit v1.31.3 und kong 2.8.1. Aus dem letzten Image läuft nur nginx als Reverse-Proxy. Der Launcher lädt keine Images automatisch nach. Für Deno muss der Cache für die Importe einschließlich Zod 4.1.12 bereits vorhanden sein. Die für den Test installierten Python-Zusatzmodule können im Unterordner libs des Labors abgelegt sein.

Die folgenden Befehle gelten aus dem Projektstamm mit integriertem Stand oder aus der isolierten Arbeitskopie. Der vorhandene Lauf verwendet den hier angegebenen Laborpfad. Die Umgebungsvariablen auch in weiteren Terminals setzen. Ist Deno bereits im PATH, entfällt die letzte Zeile. Der dort verwendete Pfad ist die lokal geprüfte Deno-Installation dieses Laufs und kann auf anderen Rechnern abweichen.

~~~powershell
$env:HW_AUTH02_LAB = 'C:\hw-auth02\lab'
$authScripts = 'PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts'
$env:HW_DENO = "$env:LOCALAPPDATA\npm-cache\_npx\05b6ef7b13673c57\node_modules\deno\deno.exe"
~~~

Bei einer Neuinstallation nur die benötigten Bibliotheken und Images aus vertrauenswürdigen Quellen bereitstellen. Optional lassen sich die Python-Module lokal isolieren.

~~~powershell
python -m pip install --target "$env:HW_AUTH02_LAB\libs" PyJWT==2.15.1 PyMuPDF==2.3
~~~

| Zweck | Befehl |
|---|---|
| Nur bei leerem Labor erstmalig die eigenen Dienste mit allen Migrationen starten | python -B "$authScripts/lab.py" start |
| Bereits vorhandene eigene Container wieder starten | python -B "$authScripts/lab.py" resume |
| Erreichbarkeit und lokale Portbindung kontrollieren | python -B "$authScripts/lab.py" check |
| Eigenen Server für Löschung und simulierte KI im eigenen Terminal starten | python -B "$authScripts/lab.py" edge |
| Erster Lauf ohne vorhandene Registrierungsdatei | python -B "$authScripts/lab_accounts.py" seed |
| Bereits vorhandenen Testlauf kontrolliert ersetzen und erneut prüfen | python -B "$authScripts/lab_accounts.py" reset |
| Sicherheitsbenachrichtigungen, Versandfehler, Ablauf und Sperrung prüfen | python -B "$authScripts/lab_faults.py" |
| Verbliebene Konten des aktuellen Prüflaufs bereinigen | python -B "$authScripts/lab_accounts.py" cleanup |
| Nach dem Beenden des Deno-Terminals mit Strg+C die eigenen Docker-Dienste anhalten | python -B "$authScripts/lab.py" stop |

Beim Start des Edge-Dienstes erhält Deno nur Netzwerkrechte für 127.0.0.1 auf den Ports 56321 und 56331. Die Modellantwort ist ein lokaler Testwert. Die Produktionslogik für Eigentümerprüfung, Reservierung, Abschluss und Meldungen läuft mit echten Datenbanktransaktionen. Der Testplan license-test wird ausschließlich im Labor eingeschaltet. Die Fehlerproben starten einen weiteren kurzlebigen GoTrue-Prozess mit abweichenden Einstellungen. Die Hauptinstanz läuft dabei weiter.

## Trennung, Wiederholung und Aufbewahrung

- Der Projektmarker ist hw-auth02-lab. PostgreSQL, GoTrue und PostgREST sind nur intern verbunden. Auf dem Host lauschen der API-Proxy auf 127.0.0.1 Port 56321, Mailpit auf Port 56324 und der lokale Deno-Dienst auf Port 56331. Der kurzzeitige Testprozess nutzt Port 56328. Der [Android-Testzugang](scripts/bridge.py) hat ein eigenes TLS-Frontend. Lokales HTTP hinter der TLS-Brücke und synthetische Adressen sind ausschließlich für diesen Prüfstand vorgesehen.
- Die Mailpit-Oberfläche unter [lokalem Posteingang](http://127.0.0.1:56324/) enthält verwendbare Einmallinks. Die App-Anmeldung vor dem Öffnen auf demselben Gerät beginnen. Keine Links, Nachrichtendaten oder Bildschirmfotos dieses unbereinigten Posteingangs teilen. Die passenden Galeriebilder enthalten harmlose Ersatzwerte.
- Die Datei fixture-registry.json im gewählten Labor enthält ausschließlich lokale Laufkennungen, synthetische Adressen und UUIDs. Die Bereinigung verlangt die passende Laufkennung, Nummer, UUID und aktuelle Adresse. Sie lässt manuell oder durch die App erstellte Konten in Ruhe. Ein gelöschtes Wegwerfkonto wird übersprungen. Für einen manuellen Login ein eigenes synthetisches Konto im lokalen App-Ablauf anlegen. Die zufälligen Passwörter der Testmatrix werden absichtlich nicht gespeichert.
- Stoppen bewahrt den Containerzustand und das Datenbankvolumen. Mailpit läuft ohne garantierte Persistenz über einen Neustart. Die Dateien in fixtures bleiben auch nach cleanup erhalten. Im Docker-Backend sind unter anderem synthetische Auth-Daten, Passwort-Hashes, Sitzungen und die für dieses Labor erzeugten Servergeheimnisse in der Containerkonfiguration vorhanden. Personen mit Zugriff auf Docker oder den lokalen Rechner können diese Daten einsehen. Weder Docker-Inspektionen noch Rohdaten exportieren. Das Labor nur auf einem vertrauenswürdigen Rechner betreiben.
- Für vollständiges Verwerfen zunächst die eigenen Prüffälle bereinigen, den Testzugang und Deno beenden und die eigenen Container stoppen. Anschließend bei Bedarf in Docker Desktop ausschließlich die fünf Elemente hw-auth02-db, hw-auth02-auth, hw-auth02-rest, hw-auth02-mail und hw-auth02-gateway mit dem passenden Projektmarker und den zugehörigen Laborvolumes entfernen. Die lokalen Laborordner separat behandeln. Andere Arbeitsverzeichnisse, Emulatoren und Docker-Projekte bleiben unverändert.

[Launcher](scripts/lab.py) · [Testkonten](scripts/lab_accounts.py) · [Zusatzfälle](scripts/lab_faults.py) · [Edge-Testserver](../../supabase/tests/lab_edge.ts) · [Datenbank und Rückfall](DATABASE_SETUP.md)
