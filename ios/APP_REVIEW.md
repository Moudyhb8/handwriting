# App Review für iPhone und iPad · Build 16

## Vor der Einreichung

Der lokale Teststand ist keine Einreichung. Die Apple-Prüfung benötigt einen funktionierenden, von außen erreichbaren Dienst, eine dauerhaft erreichbare Datenschutzerklärung und ein bereits bestätigtes Testkonto. Die bisherigen Links zum lokalen Labor sind auf einem Apple-Prüfgerät nicht nutzbar.

1. In der freigegebenen Umgebung die vorangegangenen Kontomigrationen, den aktuellen Löschdienst und die [Migration für die Schriftbibliothek](../supabase/migrations/20261231010000_ink_library.sql) prüfen. Die Tabelle im Schema `hw_ink` bleibt privat. Die App nutzt vier Funktionen im Schema `public`. Registrierung, Wiederherstellung, Widerruf, Konto- und Profillöschung mit Testkonten auf echten Geräten ausprobieren.
2. Ein eigenes bestätigtes Prüfkonto mit E-Mail und Passwort bereitstellen. Auf dem iPhone **Handschrift einrichten → Schriftprofil importieren** wählen, die [synthetische Schrift](HandwritingTests/Fixtures/Review-16.json) aus „Dateien“ laden und das Profil speichern. Die Dateiauswahl für die getippte PDF kann abgebrochen werden. **Schriften im Konto → Handschrift sichern → Review 16** öffnen und das Zielkonto bestätigen. Die Datei enthält zehn künstlich gezeichnete Buchstaben. Sie wird nur dem Testziel hinzugefügt.
3. Auf einem zweiten Gerät mit diesem Konto anmelden, den gesicherten Stand als Kopie übernehmen, eine getippte PDF öffnen und exportieren. Die App muss weiterhin den auf dem zweiten Gerät gespeicherten Stand verwenden können, nachdem eine Kontokopie gelöscht wurde. Den Stand „Review 16“ wieder bereitstellen. Mit einem separaten zweiten Testkonto kontrollieren, dass keine Dokumente, Schriftproben oder Sicherungen sichtbar sind. Den Löschablauf mit einem entbehrlichen Konto prüfen.
4. Ausschließlich die dafür vorgesehenen Felder in App Store Connect mit den Anmeldedaten des Testkontos befüllen. Den folgenden englischen Text erst nach erfolgreicher Prüfung des eingereichten Builds und der bereitgestellten Sicherung verwenden. Keine verborgene Freischaltung, kein Gerätefilter und keine Sonderrechte für Reviewer.

## Review Notes

Handwriting uses a verified email account to keep each person's writing profiles and documents separate and to retrieve saved handwriting on another iPhone or iPad. A handwriting profile contains the character shapes that the app uses to render the user's typed PDFs. PDFs are processed on the device. Saving a handwriting profile to the account is an explicit action.

1. Tap **Sign in or create an account**. Use the verified account provided in App Store Connect. No access to an email inbox is needed for this sign-in.
2. On the home screen, tap **Saved handwriting**. Under **In your account**, choose **Review 16 → Use a copy**. This creates a separate local profile and selects it for PDF conversion.
3. Close the library. Tap **Choose typed PDF** and open a PDF with selectable text. Review the preview and use **Save PDF**. The sample profile covers the ten letters in “abendlicht”.
4. To test transfer, open **Saved handwriting → Back up handwriting**, choose the local profile, check the destination account and confirm. Sign in on a second device with the same account and refresh **Saved handwriting**. Each backup can be deleted individually with the trash button.
5. For account deletion, open **My profile → Online account → Delete account**, enter the current password and confirm. This removes the account and all its saved handwriting from the service. Local documents become inaccessible. Previously exported copies remain with their file providers.

## Datenschutz und Grenzen

- In App Store Connect die verknüpften Daten E-Mail-Adresse, gegebenenfalls Name, Benutzer-ID und sonstige Nutzerinhalte für App-Funktionen mit dem tatsächlichen Dienst abgleichen. Auch gesicherte Schriftformen, Einstellungen und eventuell gespeicherte Wörter berücksichtigen. Keine Verwendung zum Tracking vorgesehen. [Apple App Privacy Details](https://developer.apple.com/app-store/app-privacy-details/) und [Datentypen im Datenschutzmanifest](https://developer.apple.com/documentation/bundleresources/app-privacy-configuration/nsprivacycollecteddatatypes/nsprivacycollecteddatatype)
- Den Betreiber, die Speicherregion, Verarbeitung durch Supabase, Zugriffsmöglichkeiten, Widerruf, Löschfristen und den Umgang mit Sicherungskopien in der veröffentlichten Datenschutzerklärung angeben. Die Schriftstände sind mit dem Konto verknüpft und serverseitig lesbar. Die App schützt die Übertragung mit HTTPS. Die Kodierung der Profildaten ist keine Ende-zu-Ende-Verschlüsselung.
- Die konkrete Entscheidung, ob die Funktionen wesentlich genug für eine verpflichtende Anmeldung sind, trifft Apple. [App Review Guidelines 2.1 und 5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/) und [Kontolöschung](https://developer.apple.com/support/offering-account-deletion-in-your-app/)
