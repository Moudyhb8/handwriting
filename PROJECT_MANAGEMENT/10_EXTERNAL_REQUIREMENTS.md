# Externe Voraussetzungen

| Verantwortlich | Benötigt | Was davon abhängt |
|---|---|---|
| Projektinhaber | Freigabe von Serverversion, Migrationen und Kostenlimits für die spätere Auslieferung | Aktueller Android-Client und Kaufprüfung in der Zielumgebung. |
| Betreiber | Absenderdomain, DNS-Zugriff und bestätigter Versanddienst | Zustellbarkeit für Registrierung und Passwortwiederherstellung. [Supabase SMTP](https://supabase.com/docs/guides/auth/auth-smtp) |
| Play-Kontoinhaber | Kontotyp, Erstellungsdatum und Testtrack | Für persönliche Konten nach dem 13.11.2023 gilt vor Produktionszugang ein geschlossener Test mit mindestens zwölf über 14 zusammenhängende Tage angemeldeten Testern. [Google Play](https://support.google.com/googleplay/android-developer/answer/14151465) |
| Produktinhaber | Zielgruppe, Supportadresse, Betreiberangaben, Datenschutz- und Lösch-URL, Retention-Verträge | Store, Data Safety und Kontoeröffnung. [Kontolöschung](https://support.google.com/googleplay/android-developer/answer/13327111) |
| Play-Kontoinhaber | Produkt-IDs, Preisregionen, Testkäufer, Berechtigung für Kaufverifikation | Freischaltung von Plus/Pro und Abo-Wiederherstellung. [Play Billing](https://developer.android.com/google/play/billing/security) |
| Pilotleitung | Einwilligung und isolierte Geräte für echte Schriftproben | Bewertung der Wiedererkennbarkeit und Aufgabe ohne Anleitung. |
| Rechteinhaber | Reichweite der Lizenzen einzelner Referenzseiten klären | Veröffentlichung und kommerzielle Nutzung der Beispiele. |

## Abgeschlossener Sprachvergleich

Die Erlaubnis für eine separate, auf das Testkonto begrenzte Funktion wurde für genau eine Modellantwort genutzt. Die Funktion ist entfernt. Die Produktionsfunktion blieb unverändert. [Belege](../Ergebnis_V3/Testbericht_V3.md) · [Kostenansatz](11_COST_ANALYSIS.md). Keine erneute Anfrage aus dem rechnerischen Rest ableiten. Laut Rückmeldung sind Play-Produkte, bestätigtes Upload-Zertifikat und freiwillige Pilotgruppe noch nicht eingerichtet.
