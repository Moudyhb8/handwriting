# HANDWRITING · Datenschutzerklärung

**Entwurf für die Cloud-Version. Vor Veröffentlichung müssen die offenen Betreiberangaben, Rechtsgrundlagen, Empfänger, Regionen und Fristen ergänzt werden.**

## Wer verantwortlich ist

Verantwortlicher und Kontakt für deine Rechte stehen im [Anbieter- und Hilfebereich](Hilfe.md). Die Benennung eines Datenschutzbeauftragten ist zu prüfen.

## Auf deinem Gerät

Ab Version 15 setzt die App für alle Funktionen ein bestätigtes Konto voraus. Beim Start prüft sie deine Anmeldung online über Supabase. Nach der Anmeldung kannst du auf deinem Gerät PDFs umwandeln, eine eigene Handschrift einrichten und unterstützte Aufgaben lösen. Die Anmeldung überträgt keine Dokumente oder Schriftprofile. Du wählst Dateien mit der Systemauswahl aus, teilst sie aus einer anderen App oder nutzt eine Kamera-App. Diese Apps und externe Speicheranbieter können Daten selbst verarbeiten. Für ein Bildblatt verarbeitet HANDWRITING bis zu sechs Fotos oder Screenshots. Du kannst sie drehen, zuschneiden, ausrichten, aufhellen und sortieren. Die Vorschau zeigt den gewählten Bereich.

Im App-Speicher liegen je nach Nutzung dein freiwilliger lokaler Anzeigename, Einstellungen, Schriftformen und Profilstände, Dokumente, Seitenhintergründe, Lösungen, Vorgangsnummern und gegebenenfalls ein Blatt, das auf die Schrifteinrichtung wartet. Die lokale Sammlung gehört zum Android-Benutzerprofil. Wer sich unter demselben Android-Profil mit einem anderen bestätigten Konto anmeldet, kann dieselben lokalen Dateien sehen. Du kannst Dokumente und Profile in der App löschen. Prüfe vorher, welche Dokumente alte Schriftstände brauchen. Das Löschen der App-Daten entfernt auch lokale Einstellungen und Sitzungen. Originaldateien, Exporte und geteilte Kopien löschst du beim jeweiligen Anbieter oder Empfänger.

Die App löscht temporäre Importkopien nach der Verarbeitung, soweit sie nicht für eine Wiederholung gebraucht werden. Nach einem Abbruch können Dateien verbleiben. Beim erneuten Start prüft sie auf veraltete Arbeitsblätter und Ausgabekopien, die älter als 24 Stunden sind. Das ist keine garantierte Löschung nach 24 Stunden.

Google ML Kit erkennt Text auf dem Gerät. Google beschreibt für gebündelte Funktionen die Verarbeitung von Geräte- und App-Informationen, Installationskennungen sowie Nutzungs-, Konfigurations-, Fehler- und Leistungsdaten zur Diagnose und Analyse. Die konkrete SDK-Version, Fristen und Empfänger sind vor Veröffentlichung zu bestätigen. [Google ML Kit](https://developers.google.com/ml-kit/android-data-disclosure)

## Erforderliches Konto und optionale KI

Supabase verarbeitet E-Mail-Adresse, gegebenenfalls gesonderte Kontoangaben, Anmeldedaten, Bestätigungen, Wiederherstellung und Sitzungen. Der Versanddienst erhält die für Kontomails nötigen Angaben. Der Android Keystore schützt die lokal gespeicherte Sitzung. Wenn nach Öffnen des Links die Verbindung abbricht, kann die App die Bestätigung mit einem verschlüsselten Zwischenergebnis fortsetzen. Sie prüft die Identität erneut und verwirft ausstehende Bestätigungen nach einer Stunde bei der nächsten Sitzungs- oder Linkprüfung. Beim Netzwerkzugriff fallen technische Verbindungsdaten an.

Vor dem Senden kannst du die Auswahl prüfen. Für Aufgaben erhält Supabase den freigegebenen Seitentext, ausgewählte vollständige Seitenbilder nach deinen Anpassungen, Nummern, Sprachhinweis und gegebenenfalls Antwortmodus. Bei der Schriftanalyse sind es die gewählten Ausschnitte mit Nummern und Sprachhinweis. Die Funktion leitet das Aufgaben- oder Schriftmaterial mit Arbeitsanweisungen an OpenAI weiter. Das Original-PDF, das gespeicherte Profil und die Anmeldedaten sind keine vorgesehenen Modell-Eingaben. In einem Seitenbild können Randnotizen und Namen sichtbar sein. Verwende nur eigene Schrift und lasse sensible Angaben, Daten Dritter und Unterschriften weg. Deine Auswahl kannst du vor der Übertragung abbrechen. Danach kann die App die Übertragung nicht rückgängig machen.

Die KI erstellt Lernlösungen oder schlägt Zuordnungen zu deinen tatsächlichen Schriftformen vor. Sie kann Fehler machen. Prüfe beides vor der Verwendung. Über „KI-Lösung melden“ oder „KI-Zuordnung melden“ sendest du dem Betreiber die Vorgangskennung und eine Kategorie zur Überprüfung. Die Meldung enthält keine Kopie des Blatts oder der Antwort.

## Anfragen, Zugriff und Kosten

Supabase erhält außerdem eine zufällige Anfragekennung für den Modellaufruf. Der aktuelle Entwurf speichert einen Prüfwert der Kennung je Konto. Eine bewusst neu freigegebene Anfrage kann erneut auf dein Kontingent angerechnet werden. Beim nächsten Sitzungsabruf oder Linkversuch entfernt die App abgelaufene Bestätigungsdaten, die älter als eine Stunde sind. Abmelden entfernt die lokale Sitzung. Die Bestätigung der Abmeldung beim Server kann bei einem Verbindungsfehler ausbleiben.

Bei Verbindungen verarbeiten die Dienste technische Daten wie IP-Adresse und Zeitpunkt. Offen sind deren genaue Protokollierung, berechtigte Mitarbeiter, Verarbeitungsorte und Fristen. Die normale Release-Variante bietet derzeit keinen Kauf an. Vor Aktivierung eines Tarifes müssen die Verarbeitung des Kaufnachweises durch Google Play und Supabase sowie die Fristen für Kaufzuordnung und Freischaltung ergänzt werden.

## Speicherung und Löschung

Die App-Funktion fordert bei OpenAI keine Speicherung zur späteren Abfrage an. [OpenAI](https://developers.openai.com/api/docs/guides/your-data) nennt für die Missbrauchsüberwachung standardmäßig bis zu 30 Tage mit möglichen Ausnahmen, etwa bei gesetzlichen oder Sicherheitsanforderungen. Projekteinstellungen und Sonderregeln für Bilder müssen bestätigt werden.

Für Sicherheit und Kostenkontrolle speichert Supabase Kontokennung, Zeiten, Vorgangsnummer, Aktionsart, einen kontobezogenen Prüfwert der Anfrage, Status, Zähler, verfügbare Tokenzahlen und reservierte Kosten. Meldungen enthalten zusätzlich Kategorie und Bearbeitungszeitpunkte. Eine automatische Löschfrist für aktive Konten ist noch festzulegen. Bei [Kontolöschung](Loeschung.md) sieht das Datenbankschema die Löschung verknüpfter Kontodaten und Meldungen vor. Tageskosten ohne Kontokennung bleiben erhalten. Die Fristen für Protokolle, Sicherungen und verbleibende Sitzungen sind getrennt zu bestätigen.

## Deine Rechte

Je nach anwendbarem Recht kannst du Auskunft, Berichtigung, Löschung, Einschränkung oder Übertragung verlangen, einer Verarbeitung widersprechen, eine Einwilligung für die Zukunft widerrufen oder dich bei einer zuständigen Aufsichtsbehörde beschweren. Die lokale Nutzung bleibt ohne Freigabe für Luna möglich. Die für dein Land geltenden Altersgrenzen, Rechtsgrundlagen je Zweck und Garantien bei Übermittlungen in andere Länder müssen vor Freigabe ergänzt werden.
