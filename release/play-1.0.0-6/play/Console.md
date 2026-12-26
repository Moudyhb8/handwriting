# Google Play · Cloud-Variante · offene Punkte am 26.12.2026

Fortschreibung der [Checkliste für Version 5](../../play-1.0.0-5/play/Console.md). Aussagen zum vollständigen Offline-Betrieb und zum App-Zugriff ohne Konto sind für Luna überholt.

## KI-Inhalte und Meldungen

Google verlangt Schutz vor verbotenen Inhalten einschließlich Ausbeutung und Täuschung sowie eine Meldemöglichkeit innerhalb der App. Rückmeldungen müssen in die Sicherheitsarbeit einfließen. Siehe [Richtlinie für KI-Inhalte](https://support.google.com/googleplay/android-developer/answer/13985936) und [Beispiele](https://support.google.com/googleplay/android-developer/answer/14094294?hl=en).

- Die Funktion ist auf Lernhilfe und Transkription beschränkt. Keine Werkzeuge, keine vom Dokument bestimmten Ziele. Der Modellauftrag verbietet unter anderem Missbrauch, Fälschung und betrügerische Abgabe. Ablehnungen und als unsicher gekennzeichnete Ausgaben werden verworfen. Ein Modellurteil garantiert keine Inhaltsfilterung. Missbrauch mit Bildern und Text sowie Fälschungen, Unterschriften und Umgehungsversuche vor Freigabe gesondert bewerten und gegebenenfalls zusätzliche Filter einführen.
- Lösungsblatt und Vorschau tragen einen KI-Hinweis. `KI-Lösung melden` und `KI-Zuordnung melden` öffnen direkt in der App die Kategorien gefährlich, anstößig, Datenschutz, irreführend und sonstiges. Für den Vorgang ist das ursprüngliche Konto erforderlich. Die Funktion bestätigt nur eine gespeicherte oder bereits vorhandene Meldung. Die erste Kategorie bleibt erhalten.
- [ ] Betreiber muss `ai_reports` mit eingeschränktem Zugriff regelmäßig bearbeiten. Über `ai_runs` sind Aktion und Zeitpunkt zuordenbar. Originalinhalte sind aus der Meldung nicht rekonstruierbar. Häufungen bewerten, Vorfälle eskalieren, mit eigenen Beispielen reproduzieren, Filter anpassen und Abschluss in `reviewed_at` dokumentieren. Meldeweg einschließlich Konto- und Netzwerkfehlern in beiden Sprachen abnehmen.

## Zielgruppe und App-Inhalte

- [ ] Der Marketingentwurf nennt Studierende. Arbeitsannahme für die erste Fassung sind Erwachsene ab 18 in Studium und Weiterbildung. Keine bestätigte Altersstufe oder technische Alterskontrolle. „Hausaufgaben“ kann Minderjährige ansprechen. Design, tatsächliche Nutzer, Screenshots und Werbung mit dem Betreiber abgleichen und die [Zielgruppe](https://support.google.com/googleplay/android-developer/answer/9867159?hl=en) wahrheitsgemäß auswählen. Für eine ausschließliche Erwachsenenfreigabe die Play-Option zur Einschränkung minderjähriger Nutzer prüfen. Keine rein formale Einstufung zur Umgehung von Schutzanforderungen.
- [ ] Bei Minderjährigen Datenschutz, Altersgrenzen der Dienste und Schutzkonzept neu bewerten. Bei Kindern oder gemischter Zielgruppe mit Kindern vor Freigabe [Families](https://support.google.com/googleplay/android-developer/answer/9893335) einschließlich SDKs und Datenübertragung erfüllen. IARC, Werbeangaben, Länder, Händlerstatus und Geschäftsmodell abschließen.
- [ ] Rechtlicher Betreiber mit Anschrift, Support-E-Mail, Datenschutzkontakt, öffentliche [Datenschutzerklärung](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en) ohne Anmeldung sowie öffentlicher Weg zur [Kontolöschung](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en) fehlen. In-App-Pfad und Webantrag einschließlich zugehöriger Daten prüfen. Anbieterrollen, Verarbeitung, Speicherdauer, Regionen, Rechtsgrundlagen und Löschfristen belegen. [Data Safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) für alle aktiven Versionen und SDKs abschließen.
- [ ] In „App-Zugriff“ einen funktionierenden bestätigten Review-Zugang mit ausreichendem Kontingent sicher bereitstellen. Keine Anmeldedaten im Repository. Deutsch und Englisch prüfen. [Release-Checkliste](../RELEASE.md) abschließen.

## Entwurf für den Review

DE · Ohne Anmeldung starten, Handschrift einrichten und eine ausgefüllte Vorlage importieren. Getippte PDF wählen oder lokal rechnen. Für Luna unter Mein Profil das Online-Konto öffnen und mit dem bereitgestellten Testkonto anmelden. Hausaufgaben mit Luna lösen, Material prüfen, senden und Lösung ansehen. Für Schriftproben eigene Notizen importieren, Ausschnitte mit Luna zuordnen und Vorschau öffnen. Beide KI-Ergebnisse lassen sich in der App melden.

EN · Start without signing in, set up handwriting and import a completed template. Choose a typed PDF or solve offline. For Luna, open Online account in My profile and use the supplied reviewer account. Select Solve with Luna, review the material, send and preview the solution. For handwriting, import your notes, label samples with Luna and open the preview. Both AI results can be reported inside the app.

## Zahlungen und Backend

Die Cloud-Version führt keine Käufe durch. Das interne Kostenkontingent wird vom Betreiber getragen. Vor Verkauf von KI-Kontingenten oder Abonnements für digitale Leistungen die dann geltende [Google-Play-Zahlungsrichtlinie](https://support.google.com/googleplay/android-developer/answer/9858738) einschließlich länderabhängiger Ausnahmen prüfen, Billing sowie serverseitige Kaufprüfung implementieren und Store-Angaben aktualisieren. Betriebsstand und fehlende Mailzustellung siehe [Backendstatus](../../../SUPABASE_PRODUCTION_STATUS.md).
