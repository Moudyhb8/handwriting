# Google Play · Datensicherheit für HANDWRITING mit Luna

**Arbeitsentwurf. Kein veröffentlichtes Formular.** Bei einem gemeinsamen Paket alle ausgelieferten Varianten und Regionen berücksichtigen. Keine Deklaration der reinen Offline-Version übernehmen.

| Mögliche Play-Kategorie | Tatsächlicher Fluss und Zweck | Einordnung vor Freigabe |
|---|---|---|
| Personenbezogene Daten, E-Mail, Nutzer-IDs | Supabase Auth, Kontoerstellung, Login, Wiederherstellung und Sicherheit | Erhebung für die ab Version 15 erforderliche Anmeldung und Online-Prüfung beim Start. Abgleich der separaten Namensfelder und des Maildienstes ausstehend |
| Dateien und Dokumente, sonstige nutzergenerierte Inhalte | Ausgewählter Seitentext, Aufgaben, Nummern, Sprachhinweis und Antwortmodus. Supabase und OpenAI für die App-Funktion | Optional erhoben, Inhalt abgleichen. Auch ohne Original-PDF relevant |
| Fotos, sonstige nutzergenerierte Inhalte | Freigegebene Seitenbilder aus Fotos, Screenshots und PDFs sowie Schriftbilder für KI-Zuordnung | Optional erhoben, auch nach Zuschnitt |
| App-Aktivität, Interaktionen und andere Aktionen | Anfrageart, Zähler, kontobezogener Fingerabdruck, Zeiten, Kosten, Token, Status, Vorgangs-ID und Meldekategorie in Supabase | Online-Nutzung und freiwillige Meldungen, Funktion und Missbrauchsschutz. Abrechnungsdaten je Konto prüfen |
| Geräte- oder andere IDs, Diagnosedaten, sonstige Leistungsdaten und Interaktionen | ML Kit dokumentiert unter anderem Installationskennungen, Geräte- und Versionsdaten, Konfiguration, Latenz, Ereignisse und Fehler für Diagnose und Analyse | Gegen eingebundene Version und Netzwerk-Build prüfen. Kein pauschales Opt-out angeben |
| Lokale Inhalte | Lokaler Name, gespeicherte Schriftprofile, Dokumente, reine Offline-Lösungen und Exportziele | Für die lokale Speicherung allein keine Erhebung außerhalb des Geräts. Spätere Online-Auswahl und vom Nutzer veranlasstes Teilen getrennt prüfen |

## Weitere Daten und Varianten

Für die KI-Funktion die zufällige Wiederholungskennung, ihren kontogebundenen Prüfwert und den Antwortmodus als mögliche App-Aktivität erfassen. Bei Kontozugriff und Dienstanfragen können IP-Adresse, Verbindungszeit und technische Protokolle anfallen. Die Zweckbindung einschließlich etwaiger Ableitung eines ungefähren Standorts mit allen Anbietern prüfen. Keine Standortbestimmung aus einer IP-Adresse unterstellen.

Das aktuelle Release bindet den Play-Billing-Client nur im Debug-Quellensatz ein. Die vorbereitete Kaufprüfung erhält bei späterer Aktivierung den Kaufnachweis und prüft diesen bei Google. Vorgesehen sind unter anderem Prüfwert, pseudonyme Konto-Zuordnung, Produkt, Basisplan, Laufzeit, Status und Budget je Umgebung. Vor Aktivierung „Kaufverlauf“, Konto-IDs, Nutzungsdaten, mögliche Benachrichtigungen und Löschwege erneut bewerten. Eine Zahlungs- oder Kartennummer ist im eigenen Protokoll nicht vorgesehen. Bei optionalem Sammeln prüfen, ob eine echte Wahl besteht. Die Erfassung durch das SDK ist getrennt von der verpflichtenden Anmeldung zu bewerten.

## Offene Antworten

- Erhebung bei Online-Nutzung bejahen. Übertragungen an weisungsgebundene Dienstleister können von der Play-Angabe „geteilt“ ausgenommen sein. Rollen, Verträge und eigene Zwecke jedes Empfängers einschließlich SDK- und Mailanbieter einzeln belegen. Keine pauschale Verneinung.
- Flüchtige Verarbeitung gehört ins Formular. Wegen möglicher Anbieterprotokolle, Sicherheitsaufbewahrung und dauerhafter Metadaten die Ausnahme ohne belastbaren Nachweis nicht verwenden.
- HTTPS ist im eigenen Code vorgesehen. Die Aussage für sämtliche Übertragungen erst nach Prüfung der endgültigen Variante, SDKs und Dienste bestätigen. Keine unabhängige Sicherheitszertifizierung angeben.
- Konto per E-Mail und Passwort, [Löschung in der App und öffentlich im Web](Loeschung.md). Der Webweg fehlt. Selbstständige Entfernung lokaler Daten und Löschung einzelner Online-Daten getrennt dokumentieren.
- Drittinhalte, sensible Schulinformationen und unbeabsichtigte Identifikatoren in Aufgaben vor Versand vermeiden. Zielgruppe, Minderjährige und [öffentliche Hinweise](Datenschutz.md) vor Einreichung abstimmen.

Grundlage sind die [Play-Definitionen](https://support.google.com/googleplay/android-developer/answer/10787469?hl=de), [ML-Kit-Angaben](https://developers.google.com/ml-kit/android-data-disclosure) und [Vorgaben zur Kontolöschung](https://support.google.com/googleplay/android-developer/answer/13327111?hl=de).
