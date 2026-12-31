# Externe Voraussetzungen

**Apple 16** · Für die [Schriftbibliothek](reports/V07_APPLE_16.md) kommt die zehnte Migration zum bisherigen Stand hinzu. Freigabe und tatsächlichen Migrationsstand vor der Bereitstellung prüfen. Die Kontopflicht ist anhand des funktionsfähigen Gerätewechsels und der getrennten Bibliotheken abnehmen zu lassen. [Prüfanleitung](../ios/APP_REVIEW.md)

Stand nach [Kontopflicht 15](reports/V07_KONTOPFLICHT_15.md). E-Mail-Bestätigung und Passwortabläufe sind über das lokale Testpostfach möglich. Externer Absender, Versanddienst, Domainfreigabe, Rückleitung und Freigabe der sieben ausstehenden Migrationen sowie der geänderten Funktionen bleiben offen. Google-Login erfordert getrennte Konfiguration. Auch die lokale App braucht jetzt eine bestätigte Sitzung. Für die Store-Prüfung einen funktionsfähigen Zugang vorsehen. Für Apple die Notwendigkeit des Kontos mit [5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) abgleichen.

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

## Freigaben vom 30.12.2026

Der [Betreiberleitfaden](MOUDY_TODO.md) trennt persönliche Entscheidungen von technischen Arbeiten. Der [lesende Abgleich](reports/V07_DEPLOYMENT.md) bestätigte den alten Produktivstand. [Kaufkonfiguration](reports/V08_PRODUKTE.md) und [Datenschutzentwürfe](release/privacy/DATENFLUSS.md) sind lokal vorbereitet.

### Vor der Verteilung

Die [13 Betreiberentscheidungen](MOUDY_TODO.md) trennen bestätigte Lücken von fehlenden Nachweisen. Die interne Vorschau benötigt keine neue Betriebsfreigabe zur lokalen Prüfung. Für Produktivmigration, neue Modellkosten, Kaufprüfung oder Veröffentlichung liegt in dieser Sitzung keine Freigabe vor.
