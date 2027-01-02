# App Review für iPhone und iPad · Arbeitsstand 18

## Vor der Einreichung

Dieser Entwurf ist gesperrt. Die portable Swift-Prüfung deckt weder die Apple-Oberfläche noch Signierung oder Zustellung außerhalb des Labors ab. Die aktuelle Kontopflicht soll ein persönliches Schriftprofil, bearbeitbare Dokumente und bestätigte Fassungen auf weiteren Geräten verfügbar machen. Die vollständige Geräteabnahme und Prüfung der Kontopflicht stehen aus.

1. Alle zwölf Migrationen, den privaten Dateidienst und die serverseitige Bereinigung auf einer genehmigten Testumgebung prüfen. Supabase-Konto und separat bestätigte KI-Aufträge müssen dieselbe verifizierte Identität verwenden. Keine lokalen URLs in die Einreichung übernehmen.
2. Ein bestätigtes Prüfkonto mit synthetischer Schrift, Aufgabe und Text-PDF bereitstellen. Zusätzlich eine leere Identität für das Anlegen der Schrift und eine entbehrliche Identität für den Löschtest vorsehen. Keine echten Schulunterlagen. Zugangsdaten nur im vorgesehenen geschützten Feld von App Store Connect eintragen.
3. Der Prüfzugang verwendet die normale Anmeldung ohne versteckten Gastmodus. Eine separat freigegebene, begrenzte Kontingentzuteilung muss beide Wege bis zum Export ermöglichen. Erreichbarkeit, Verbrauchsgrenzen, Abmeldung und Widerruf auf iPhone und iPad vor Einreichung überprüfen. Eine Simulation muss als solche erkennbar bleiben.

## Review Notes · Draft pending device validation

Handwriting needs an internet connection and a confirmed account. The account stores your writing profile and supported documents so that you can continue on a second device. Opening the library does not request an AI response.

1. Sign in with the provided review account. Open My documents and select the supplied worksheet. Verify that your writing profile is available after signing in on the second device. With the empty test account, choose Set up handwriting, then Fill in a template. Save the confirmed sample and verify that My handwriting replaces the setup button.
2. Choose Solve homework. Inspect the selected test page before consenting to send it for processing. In Adjust solution, select b), ask why the answer uses hours, then request an alternative method. Compare the preview before applying or discarding the change.
3. Choose Convert a PDF for the selectable-text example. Change paper and ink, then save an independent copy to Files. Conversion must not solve the exercises.
4. To test deletion with a disposable account, open My profile, then Online account and Delete account. Reauthenticate and confirm. Check that the other device loses access. Exported copies in Files are independent of the account.

## Datenschutz und Grenzen

- In App Store Connect die verknüpften Daten E-Mail-Adresse, gegebenenfalls Name, Benutzer-ID und sonstige Nutzerinhalte für App-Funktionen mit dem tatsächlichen Dienst abgleichen. Auch gesicherte Schriftformen, Einstellungen und eventuell gespeicherte Wörter berücksichtigen. Keine Verwendung zum Tracking vorgesehen. [Apple App Privacy Details](https://developer.apple.com/app-store/app-privacy-details/) und [Datentypen im Datenschutzmanifest](https://developer.apple.com/documentation/bundleresources/app-privacy-configuration/nsprivacycollecteddatatypes/nsprivacycollecteddatatype)
- Den Betreiber, die Speicherregion, Verarbeitung durch Supabase, Zugriffsmöglichkeiten, Widerruf, Löschfristen und den Umgang mit Sicherungskopien in der veröffentlichten Datenschutzerklärung angeben. Die Schriftstände sind mit dem Konto verknüpft und serverseitig lesbar. Die App schützt die Übertragung mit HTTPS. Die Kodierung der Profildaten ist keine Ende-zu-Ende-Verschlüsselung.
- Die konkrete Entscheidung, ob die Funktionen wesentlich genug für eine verpflichtende Anmeldung sind, trifft Apple. [App Review Guidelines 2.1 und 5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/) und [Kontolöschung](https://developer.apple.com/support/offering-account-deletion-in-your-app/)

- Ergänzend die Kategorien für Dokumente, Bilder, Fragen, Antworten, Bearbeitungsdaten und Meldungen sowie den tatsächlichen Verwendungszweck mit dem produktiven Datenfluss abgleichen. Verarbeitungsfristen und Anbieterbedingungen vor der Abgabe freigeben. Stand 17 enthält einen KI-Dialog. Ein Anbieteraufruf wurde im lokalen Test nie bezahlt oder tatsächlich abgesendet.
