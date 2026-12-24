# Datensicherheit · Handwriting 1.0.0 (5)

Arbeitsblatt für den Eintrag com.handscript.app, Stand 24.12.2026. Nur der hier geprüfte Build mit OCR und ohne Online-Konto ist abgedeckt. Google fasst die Datensicherheit für alle aktuell vertriebenen Versionen und Regionen zusammen. [Formular und Ausnahmen](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)

| Bereich | Befund für diesen Build | Einordnung für das Formular |
|---|---|---|
| Dateien und Dokumente | Eingabe-PDFs, Auszüge, Seitenbilder, Aufgaben und Lösungen werden auf dem Gerät verarbeitet. Kein Dokumentversand durch die App an einen Server. | Für ausschließlich lokale Verarbeitung keine Sammlung oder Weitergabe dieser Inhalte angeben. |
| Name und Handschrift | Freiwilliger Anzeigename, Proben, Vektoren und Profilrevisionen liegen im privaten App-Speicher. Ab Android 13 verwaltet Android die Sprachwahl, auf älteren Geräten die App lokal. Keine serverseitige Identifizierung. Die optionale Bestätigung der Gerätesperre läuft über Android. | Für diese lokalen Funktionen kein Transfer personenbezogener Daten. |
| Dateiauswahl, Speichern, Teilen | Der Nutzer bestimmt Anbieter und Empfänger. Nur eine ausgelöste Ausgabe wird an das gewählte Ziel übergeben. Anbieter können selbst synchronisieren. | Nutzergesteuerte Übertragung mit erwartbarem Ziel anhand der Google-Ausnahme beurteilen. Keine Hintergrundfreigabe. |
| Werbung und Konten | Kein Werbe-SDK im Ablauf, kein Billing, keine Kontoerstellung oder Anmeldung bei einem Dienst. | Keine Werbung, keine Online-Kontoerstellung, kein Web-Löschweg für ein Konto. |
| Technische SDK-Daten | ML Kit Latin 16.0.1 inklusive Modell und DataTransport. Im finalen Manifest fehlen INTERNET und ACCESS_NETWORK_STATE. Das Testgerät war offline. | Offenen SDK-Abgleich unten abschließen, bevor die Gesamtfrage zur Sammlung beantwortet wird. |

## Offener SDK-Abgleich

[Google ML Kit](https://developers.google.com/ml-kit/android-data-disclosure) beschreibt für aktuelle SDKs Geräte-, App-, Nutzungs- und Leistungsdaten, Fehler und Kennungen. Diese allgemeine Beschreibung ist keine Messung der tatsächlich ausgelieferten Variante. Aus fehlender Internetberechtigung folgt, dass der App-Prozess keinen direkten Internetzugriff hat. Ein Test im Flugmodus kann Weitergaben über andere Dienste und andere aktive Versionen nicht ausschließen.

Bei tatsächlich übertragenen SDK-Daten die passenden Kategorien **Geräte- oder andere IDs**, **App-Interaktionen**, **Diagnose** und gegebenenfalls **sonstige App-Leistungsdaten** prüfen. Zweck wäre gemäß SDK-Angaben die Analyse und Diagnose. Die Einstufung für obligatorisch oder optional, temporäre Verarbeitung, Verschlüsselung beim Transport und Weitergabe anhand der aktiven SDK-Versionen abschließen. Google nennt HTTPS und für die dort beschriebenen SDK-Daten keine Weitergabe an Dritte. Keine pauschale Zusicherung für die gesamte App-Familie ableiten.

## Löschung und Kontakt

Dokumente im Papierkorb der Übersicht, Schriften in der Profilverwaltung und den Namen im lokalen Profil entfernen. Das Löschen einer Schrift löscht keine Dokumenttexte. App-Daten über Android vollständig zurücksetzen. Externe Kopien bei den jeweiligen Zielen entfernen. Die Datenschutzerklärung ist in der App unter „Mein Profil“ verfügbar. Für die öffentliche Seite fehlen bestätigte Betreiber- und Kontaktdaten und eine veröffentlichte URL. Die ausschließlich interne Testspur ist von der Formularpflicht ausgenommen. Für andere aktive Spuren ist die Erklärung auch bei reiner lokaler Verarbeitung erforderlich.
