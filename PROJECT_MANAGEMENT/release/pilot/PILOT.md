# Pilotplan für RC1 Cloud und die Vorbereitung von RC2

**Stand 29.12.2026. Keine Teilnehmenden, keine erhobenen Daten, keine Testeinladungen.** Der Plan ist bei einer späteren RC1-Paketierung zu verlinken. Er ersetzt weder die Freigabe des Cloud-Builds noch einen Test mit echten Personen.

[Deutsch mit Fragebogen](DE.md) · [English with questionnaire](EN.md) · [Leere CSV](feedback.csv) · [Lokale Auswertung](evaluate.py) · [Automatisierte Prüfungen](test_evaluate.py)

**[Offline-Formular öffnen](formular.html)** · Das einzelne HTML-Dokument läuft direkt in einem Browser mit JavaScript. Keine Installation oder Serververbindung erforderlich. Die Formularsprache kann unabhängig von der getesteten App-Sprache gewechselt werden. Zum Schluss eine CSV lokal herunterladen und die Eingaben löschen. Einzelheiten stehen im [Prüfbericht zum Formular](../../reports/RC02_FORMULAR.md).

## Vorbereitung durch die Testleitung

1. Geprüfte Test-APK, Versionscode, Prüfsumme, Sprache und zugelassene isolierte Testumgebung im internen Versuchsprotokoll festhalten. Lokale Daten anderer Personen ausschließen. Keine privaten Bestandsgeräte zurücksetzen.
2. Vor dem Start Betreiber, Kontakt, Zweck, Empfänger, Dauer, Löschdatum, Widerruf, Zugriffsrechte und Altersvoraussetzungen verbindlich festlegen. [Offene Datenschutzpunkte](../../reports/V09_DATENSCHUTZ.md) klären. Beteiligung und optionalen Cloud-Test separat erklären und dokumentieren. Ohne Zustimmung keine Daten erfassen. Einwilligungsnachweise getrennt, zugriffsbeschränkt und außerhalb des Repositorys verwalten.
3. Je Sprache eine neutrale getippte PDF mit den Sätzen „Neun Nullen und zwei Zahlen. Um 19:30 geht es los.“ oder „Nine zeros and two numbers. We start at 19:30.“ bereitstellen. Für den optionalen Onlineteil ein eigenes Blatt mit „1a) 25 + 12“ und „1b) 48 − 17“ nutzen. Die Antworten 37 und 31 dienen nur der Testleitung zur Kontrolle. Keine personenbezogenen Unterlagen oder Unterschriften in der Cloud. Testkonto, Kostenlimit und Serverfreigabe gesondert sicherstellen. Ohne Freigabe Onlineteil überspringen.
4. Eine freiwillige Sitzung je Person und Build auswerten. Zu Beginn keine Bedienhinweise geben. Bei einer Nachfrage helfen und den Schritt als unterstützt festhalten. Falsch erkannte Zeichen, überlappende Zeilen, fehlende Inhalte oder Fehler beim Wiederöffnen getrennt mit neutralen Reproduktionsdaten dokumentieren. Keine Kopien der Handschrift, Kontokennung oder Screenshots der Testperson aufnehmen.
5. Nach der Sitzung lokale Testprofile, Dokumente, Kamera- und Exportkopien auf dem isolierten Testgerät gemeinsam entfernen. Wiederholungen und wartende Importe schließen. Online-Löschung und Fristen getrennt prüfen. Für einen Rückzug den pseudonymen Datensatz anhand des Codes entfernen und die Auswertung vor Weiterverwendung neu erstellen.

## Kodierung

Die Vorlage bleibt leer. Für echte Tests eine Kopie in einem geschützten Ordner außerhalb des Projekts verwenden. UTF-8 und Komma als Trennzeichen beibehalten. Die CSV enthält keine Namen, Adressen, Freitexte, Konten, Dateien oder Gerätekennungen.

- `code` ist ein pro Person und Build zufällig vergebener Code aus zwölf kleinen Hexadezimalzeichen. `version_code` enthält den positiven Android-Versionscode. `language` ist de oder en. `cloud_opt_in` ist yes oder no. Dieses Feld ersetzt keine Einwilligung.
- Die zehn Spalten von `install` bis `review` folgen den Schritten 1 bis 10. `ok` steht für selbstständig geschafft, `help` für mit Hilfe geschafft, `fail` für versucht und nicht geschafft, `skip` für ausgelassen. Leer bedeutet unbekannt. Bei no in der Cloud-Spalte muss `solve` den Wert skip tragen.
- Die zehn Spalten von `clarity` bis `willingness_to_pay` folgen den Fragebogenzeilen. Nur ganze Zahlen von 1 bis 10 eintragen. Keine Angabe bleibt leer. `recognition` nur nach erfolgreichem Probenimport, `solution_quality` nur nach tatsächlich gezeigter Lösung werten. Zahlungsbereitschaft ist eine Selbsteinschätzung ohne Preisvorgabe.
- `first_pdf_s` misst optional die Zeit vom ersten Start bis zum ersten bestätigten Speichern. `preview_s` misst vom Bestätigen der getippten Eingabe bis zur sichtbaren Vorschau. Sekunden mit Dezimalpunkt. Bei nicht erreichter Messmarke leer lassen.

## Auswertung

Vom Projektstamm aus prüfen die folgenden Befehle ausschließlich synthetische Eingaben im Arbeitsspeicher und die leere Vorlage.

```powershell
python -B PROJECT_MANAGEMENT/release/pilot/test_evaluate.py -v
python -B PROJECT_MANAGEMENT/release/pilot/evaluate.py
```

Der zweite Befehl nimmt als optionales Argument den Pfad zur ausgefüllten, geschützten CSV. Die Ausgabe enthält Gruppenzahlen, keine Codes. Der Anteil selbstständiger Erfolge ist ok geteilt durch ok, help und fail zusammen. Ohne Versuche bleibt der Anteil unbekannt. Für Bewertungen und Zeiten werden Median, gültige Anzahl und Anzahl fehlender Werte ausgewiesen. Sehr kleine Gruppen nicht öffentlich ausgeben. Daten verschiedener Builds getrennt auswerten.

[Die bestehende Vorlagenauswertung](../../../verification/pilot.py) gruppiert ausfüllbare und reduzierte PDFs nach Vorlagenversion, erkannten Feldern und Wiederkehr. Sie bleibt für diesen eigenen Versuch unverändert. Für die neuen zehn Schritte und Skalen fehlen dort die passenden Felder. Beide Verfahren verwenden den Median gültiger Zeiten und behandeln fehlende Werte als unbekannt.

## Technischer Nachweis und Folgeschritte

Neun lokale Tests bestanden. Sie prüfen die leere Vorlage, Spaltenfehler, beide Sprachen, Mediane, fehlende Werte, die Erfolgsquote, Wertebereiche, widersprüchliche Angaben, doppelte Codes und unterschiedliche Versionen. Die Standardauswertung meldet null Teilnehmende und keinen Versionscode. Es liegen keine Pilotbewertungen vor.

Erst nach echten Rückmeldungen Probleme priorisieren. Bei Datenverlust, ungewollter Übertragung oder unzulässigen Kosten den betroffenen Ablauf stoppen. Blockierende Import-, Lösungs- oder Exportfehler vor kosmetischen Problemen behandeln. Für jedes reproduzierbare Problem neutrale Eingabe, Build, Schritte, Soll, Ist und Häufigkeit festhalten. Ursache beheben, Regressionstest ergänzen und mit demselben Testfall wiederholen. RC2 erst nach belegter Abnahme erstellen.


## Zusatzprüfung für Stand 17

Noch keine Teilnehmenden. [Leeres Erfassungsblatt](flow17.csv) für 30 freiwillige Personen. Pro Person und geprüftem Gerät nur eine zufällige Kennung, keine Mail, PDF, Schriftbilder oder Dialogtexte. Vorab Einwilligung, Minderjährigenschutz und gesonderte Entscheidung zur KI-Verarbeitung klären. Der bestehende Fragebogen bleibt erhalten. Das neue Blatt ergänzt ihn unabhängig von der bisherigen Auswertung.

1. Zehn Android-Telefone, fünf Android-Tablets, zehn iPhones und fünf iPads als vorgeschlagene Verteilung der Erstgeräte. Zusätzlich pro Person nach Möglichkeit mit demselben Konto auf die jeweils andere Plattform wechseln. Deutsch und Englisch abdecken. Die Plattformspalte unterscheidet Erst- und Zweitmessung. Auswertung pro Person entdoppeln.
2. Ohne Hilfe eine Schrift anlegen. Erfolgsquote aus gespeicherten Profilen je begonnenem Versuch. Falsch bestätigte Zeichen durch Zahl aller bestätigten Zeichen teilen. Jeweils 1 bis 5 für Lesbarkeit und Wiedererkennbarkeit erfassen. 1 bedeutet unlesbar beziehungsweise fremd, 5 sehr gut lesbar beziehungsweise eindeutig meine Schrift.
3. Test 03 öffnen, erklären, ändern, zurücknehmen und als PDF speichern. Zahl der manuellen Korrekturen und Zeit in Sekunden vom ersten Start bis zum ersten erfolgreich abgeschlossenen Export erfassen. Zusätzlich Öffnungszeit bis zur ersten sichtbaren Seite und Exportzeit messen. Bei Abbruch keine Nullzeit eintragen.
4. Kontostand auf zweitem Gerät, Verlust der Verbindung und erneute Freigabe prüfen. Modellaufrufe und tatsächliche USD ausschließlich aus freigegebener serverseitiger Messung eintragen. Fehlende Werte leer lassen. Simulationen getrennt halten. Keine externe Einladung und kein Pilotstart ohne Freigabe.
