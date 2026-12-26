# Datensicherheit · deutscher Arbeitsentwurf

Keine bestätigte Play-Erklärung. Lokal verarbeitete Originale, lokale Namen und Profile werden nicht allein durch den Import übertragen. Eine freigegebene Seite oder Probe kann selbst personenbezogene Angaben enthalten.

| Mögliche Play-Kategorie | Empfänger und Zweck | Einordnung vor Abgabe |
|---|---|---|
| Personenbezogene Daten, E-Mail, Nutzer-IDs | Supabase Auth für Konto, Bestätigung und Sicherheit. Anmeldedaten und Tokens gehören zum Anmeldevorgang. | Optional für die App, erforderlich für Luna. Kontodaten persistent. |
| Dateien und Dokumente, weitere nutzergenerierte Inhalte, gegebenenfalls Fotos/Bilder und enthaltene persönliche Angaben | Supabase-Funktion und OpenAI für Aufgaben, Seitenbilder oder Schriftproben | Freiwillige Übermittlung nach Auswahl. Als Erhebung berücksichtigen. Keine biometrische Identifizierung vorgesehen. Bildkategorie und eventuell sensible Inhalte mit der Console abgleichen. |
| App-Aktivität, Interaktionen und andere Nutzerinhalte | Supabase speichert Konto-ID, Aktion, Zeit, Zähler, Vorgangs-ID und optionale Meldungskategorie für Funktion, Missbrauchsschutz und Moderation. | Laufmetadaten bei Cloud-Nutzung, Meldung freiwillig. Keine Dokumentanhänge. |
| Geräte- oder andere IDs, Diagnosen, ungefähre Standortdaten | Mögliche Netzmetadaten, IP, SDK- und Providerprotokolle | Umfang, Zweck, Ableitungen und Pflichtstatus ungeklärt. ML Kit und transitive SDKs mit Internetzugriff gesondert bewerten. |

Für jede Kategorie prüfen, ob eine Weitergabe vorliegt. Eine Ausnahme für Auftragsverarbeitung erst bei geklärter Anbieterrolle verwenden. Weder flüchtige Verarbeitung noch null Speicherung aus store=false ableiten. Die App und der Modellaufruf verwenden HTTPS. Transport aller SDKs und Dienste am finalen AAB prüfen. Keine Aussagen zu Werbung, Verkauf, Training, Regionen oder Sicherheitszertifizierung ohne Beleg. Auth-Löschung und Kaskaden, Aufbewahrung, Backups, Anbieterfristen, öffentliches Löschformular und alle aktiven Tracks prüfen. Keine pauschale Angabe „keine Daten erhoben“.

Zusätzlich werden ein kontobezogener Anfragefingerabdruck, Tokenzahlen, Kostenreserve und Status für Missbrauchsschutz und Budgetkontrolle erfasst. Tagesbeträge ohne Kontokennung bleiben nach Kontolöschung erhalten.
