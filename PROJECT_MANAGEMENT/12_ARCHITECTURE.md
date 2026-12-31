# Architektur

## Kontenstand 10

Die Wiederaufnahme einer Bestätigung verwendet PendingLink.exchanged im verschlüsselten SessionVault. Bei Netzverlust nach dem einmaligen Codeaustausch wird der Verifier entfernt. Die zurückgestellte Sitzung darf erst nach erneuter Serverprüfung der Adresse, des Kontos und der zeitlichen Gültigkeit als Sitzung dienen. Für einen abgelaufenen Wiederherstellungszugang ist ein neuer Link erforderlich. Die Laborvariante benutzt [eigene Gradle-Einstellungen](verification/accounts/accounts.gradle) und hat eine separate Kennung. [Nachweise](reports/V07_KONTEN.md).

ReadingExercises ergänzt den lokalen Solver um vollständige Satzmuster. NoteMatch rekonstruiert unbelegte Rasterzellen nur für den Vergleich. Originalmasken und Profilformat bleiben erhalten.

| Nutzeraktion | Datenweg und Grenze |
|---|---|
| Vorlage speichern und wieder einlesen | Studio → Sheets → CompactSheet → Android-Dateiauswahl. Nach dem Ausfüllen liest PdfInput anhand der Positionsmarken die Zellmasken und bewertet ihre Qualität. |
| Profil bestätigen | Die App speichert die Proben mit Profilkennung und Revision. Die gespeicherten Varianten stehen dem lokalen Renderer erneut zur Verfügung. |
| Getippte PDF umwandeln | Android gewährt Zugriff auf die ausgewählte Datei. Die PDF-Verarbeitung ermittelt Text und Seitengeometrie. StudioModel bewertet die Seitentypen. preparePaper und PaperPainter setzen die Vorschau und den PDF-Export. |
| Hausaufgaben | Lokale Regeln unterstützen bestimmte Aufgaben. Die optionale Cloud-Variante führt über Anmeldung und Freigabe zur Edge Function ai-solve. Modellantworten gehen als strukturierte Aufgaben an den Android-Renderer. |
| Kontolöschung | Authentifizierter Dienst delete-account. Lokale Dokumente und serverseitige Datensätze müssen getrennt geprüft werden. |
| Speicherung und Varianten | Room, lokale Profile und Einstellungen. HW_LUNA aktiviert Auth und OCR. Der PDF-Arbeiter läuft als isolierter Dienst. |

[Android](../android/app/src/main/java/com/handscript/app) · [Edge Functions](../supabase/functions) · [Migrationen](../supabase/migrations) · [Technologie](../TECHNOLOGIE.md)
