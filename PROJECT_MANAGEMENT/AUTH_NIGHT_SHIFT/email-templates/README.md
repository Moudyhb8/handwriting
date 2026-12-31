# E-Mail-Vorlagen für HANDWRITING

[14 gerenderte Beispiele](index.html) · [SMTP-Einrichtung](../SMTP_SETUP.md) · [Mailpit-Beleg](../test-results/mailpit-templates.txt) · [Prüfung der Vorschau](../test-results/mail-browser.txt)

Zu jeder Nachricht gehören eine HTML-Datei, ein Betreff in `.subject.txt` und eine Textfassung in `.plain.txt`. Die deutschen und englischen Fassungen liegen in [de](de/) und [en](en/). Die fünf [automatischen Varianten](auto/) enthalten bedingte Betreffzeilen und HTML für Supabase Auth. Die Sicherheitsnachrichten enthalten bewusst keinen Anmeldelink. Für die drei Aktionen setzt Supabase genau einen Link je zugestellter Nachricht ein.

## Zuordnung

Im freigegebenen Projekt unter [Authentication → Emails → Templates](https://supabase.com/dashboard/project/rxdujzuesgdrbpaaztwu/auth/templates) jeweils den passenden Betreff und HTML-Inhalt übernehmen. Die [Supabase-Dokumentation](https://supabase.com/docs/guides/auth/auth-email-templates) beschreibt Felder und Voraussetzungen. Bei neueren Free-Projekten kann die Bearbeitung ohne eigenen Versanddienst beschränkt sein.

| Dateien | Ereignis | Voraussetzung |
|---|---|---|
| `auto/confirmation` | Confirm sign up | Confirm email aktiviert. Einmaliger, von Auth erzeugter Link |
| `auto/recovery` | Reset password | PKCE-Anfrage auf dem Zielgerät. Die App speichert die zugehörige Anfrage |
| `auto/email_change` | Change email address | Secure email change beibehalten. Je eine Nachricht an die bisherige und neue Adresse. Erst nach beiden Bestätigungen abschließen |
| `auto/password_changed` | Password changed | Sicherheitsbenachrichtigung `password_changed_notification` separat aktivieren |
| `auto/email_changed` | Email address changed | Sicherheitsbenachrichtigung `email_changed_notification` separat aktivieren. Vor Freigabe den tatsächlichen Supportweg prüfen |
| `de/welcome`, `en/welcome` | Konto bestätigt | Optionaler eigener Versand erst nach nachgewiesener Bestätigung. Kein natives Supabase-Auth-Ereignis für diese Nachricht |
| `de/deleted`, `en/deleted` | Löschung bestätigt | Separater serverseitiger Ablauf nach verifizierter Löschung und Kontrolle der Kaskaden. Noch kein Versandprozess aktiv |

Bei einem zusätzlichen Versandprozess nur den zur Transaktion gehörenden verifizierten Empfänger verwenden, den Ereignisbezug gegen Mehrfachversand sichern und nach Abschluss oder Ablauf des freigegebenen kurzen Wiederholungsfensters entfernen. Bei unklarer Löschung keine Bestätigung verschicken. Versandfehler dürfen die Kontolöschung nicht zurücknehmen. Willkommens- und Löschbestätigungen bleiben bis zur Freigabe ausgeschaltet. Keine Werbeinhalte und keine Auth-Geheimnisse in diesen Nachrichten.

## Sprache und Sicherheit

- Die App übermittelt beim Anlegen des Kontos `data.language` und speichert Änderungen der Kontosprache in den Benutzer-Metadaten. Die Go-Vorlagen wählen mit `.Data.language` bei `de` die deutsche Fassung. Bei `en`, fehlendem oder nicht unterstütztem Wert fällt die Wahl auf Englisch. Bei Passwort-Reset ist der bereits gespeicherte Wert maßgeblich. Eine lokale Sprachänderung ohne Speichern am Konto wird dem Server nicht mitgeteilt.
- Metadaten dienen ausschließlich der Sprachauswahl. Sie steuern keine Adressaten oder Rechte und werden nicht in den Text geschrieben. Das einzige Linkziel ist `{{ .ConfirmationURL }}` der aktiven Auth-Nachricht. Keine von Hand eingebauten Ablaufzeiten, Tokens, Callback-Parameter oder Trackingdienste. Die Beispieldateien unter `samples` verwenden ausschließlich einen lokalen Seitenanker.
- Im Dashboard stehen HTML und Betreff zur Verfügung. Die Textfassungen sind eine Referenz für einen Versanddienst mit eigenem Textteil. Im Labor erzeugte GoTrue selbst einen lesbaren Textteil. Diesen beim externen Dienst erneut prüfen. Eine Änderung der App-Sprache eines bestehenden Google-Kontos muss über eine bestätigte Kontoänderung gespeichert werden, damit die nächste Mail sie berücksichtigen kann.
- [Versand per Hook](https://supabase.com/docs/guides/auth/auth-hooks/send-email-hook) würde den Auth-Versand ersetzen und verlangt eine eigene Prüfung von Signatur, Empfängern, Ereignissen, Wiederholungen und Linkbildung. Für die vorliegenden Auth-Vorlagen ist kein solcher Dienst eingerichtet.

## Prüfungen wiederholen

Aus `PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT` ausführen.

```powershell
python -B email-templates/render.py --check
python -B email-templates/gallery.py --check --browser
python -B scripts/mailpit_verify.py --all
```

Der Browserlauf verwendet Playwright und Edge offline. Bei Textänderungen zuerst `render.py` und danach `gallery.py` ohne `--check` ausführen. Die Laborkonfiguration von [lab.py](../scripts/lab.py) bindet das Verzeichnis der adaptiven HTML-Dateien lesend ein und liest Betreffzeilen beim Start.

Der Mailpit-Test verlangt das eigene Docker-Labor und passende bereits zugestellte Nachrichten. Die drei Auth-Aktionen wurden in [lab_accounts.py](../scripts/lab_accounts.py) ausgeführt. Die beiden optionalen Sicherheitsmeldungen wurden separat in [lab_faults.py](../scripts/lab_faults.py) mit einer zweiten, isolierten Auth-Instanz aktiviert. Der Lauf mit `--all` verifiziert alle zehn Kombinationen der fünf nativen Ereignisse und der zwei Sprachen. Ohne `--all` werden mindestens die vier Anmeldebestätigungen und Rücksetz-Mails für DE/EN erwartet. Pro Typ und Sprache wird die jüngste passende Nachricht geprüft. Er kontrolliert Betreff, HTML bis auf den variablen Link, den lokalen Bestätigungsendpunkt oder die Linkfreiheit der Sicherheitsmeldung und den Textteil. Er ruft keine Links auf. `python -B scripts/mailpit_verify.py --all --capture` erzeugt die belegten Aufnahmen in Edge aus den geprüften E-Mail-Inhalten. Die Darstellung enthält eine lokale Kopfzeile. Adressat, Nachrichtenkennung und realer Link gelangen nicht in die Ansicht. Das Browserbild stellt die Nachricht dar, keine Zustellung in einem externen Mailprogramm.
