# Datenfluss 17 · Bestandsabgleich vor der Migration

Stand 01.01.2027 auf main. Die zehn bestehenden Migrationen behalten ihren Vertrag. GoTrue liefert Identität und Sitzung. Die vier hw_ink_* Funktionen arbeiten mit unveränderlichen Kopien in hw_ink.versions (20 Plätze, 1,5 MiB, keine aktive Revision). hw_ink.owner_id prüft Sitzung, Bestätigung, Sperre und Anmeldeart. Android kennt diesen Apple-Kopierweg noch nicht. Die lokalen Bibliotheken ersetzen keinen Abgleich. ai-solve und die serverseitigen Reservierungen bleiben getrennt von Kontodaten. delete-account entfernt die Auth-Identität, Daten mit Fremdschlüssel werden kaskadiert entfernt. Käufe werden nur serverseitig verifiziert.

|Aktion und Zustand|Gerät|Dienst und Zugang|Daten und Frist|Kosten|Fehler und Test|
|---|---|---|---|---|---|
|Start → angemeldet|Tresor lesen, privat gesperrt|Auth user, hw_flow state, bestätigte Sitzung|Sitzung bis Ablauf oder Abmeldung|0|Verbindungsansicht, Widerruf|
|Registrieren → Postfach|PKCE speichern|Auth signup, verify|einmaliger Nachweis bis Ablauf|0|Link abgelaufen, Mailpit|
|Anmelden → Start|Identität bestätigen|Auth token, user|Gerätetresor bis Abmeldung|0|Passwort falsch, Mailpit|
|Einführung → Start|Beispiele darstellen|hw_flow intro, Eigentümer|Versionsnummer bis Kontolöschung|0|Wiederholung zulässig, flow17|
|Synchronisieren → Liste|Änderungsstand abgleichen|hw_flow state, Eigentümer|Metadaten bis Löschung|0|Lücke durch Vollabruf schließen, flow17|
|Speichern → bestätigt|Basis und Vorgang mitsenden|hw_flow put, Eigentümer|Version bis Löschung|0|Konflikt, flow17|
|Öffnen → Vorschau|gewählte Revision lesen|hw_flow get, Eigentümer|private Fassung bis Löschung|0|Fremdzugriff verweigert, flow17|
|Rückgängig → neue Fassung|Referenz auf Vorgänger|hw_flow undo, Eigentümer|Version bis Löschung|0|veraltete Basis, flow17|
|Löschen → entfernt|Bestätigung auf allen Geräten|hw_flow delete, Eigentümer|Inhalt sofort, Löschmarke bis Kontolöschung|0|kein Wiederbeleben, flow17|
|Abmelden → gesperrt|Tresor schließen|Auth logout|Kontoinhalte bleiben|0|lokale Abmeldung, ink_vault|
|Konto löschen → gesperrt|erneut legitimieren|delete-account, Auth Admin|Kaskade bei Löschung|0|isolierter SQL-Test, kein Live-Aufruf|
|Verbindung verloren → gesperrt|Inhalt verdecken, Zugriff aussetzen|erneut Auth user und hw_flow state|Entwurf der Sitzung bleibt geschützt|0|Erneut versuchen, PreviewJourneyTest.productFlow|
|Vorlage → Zeichen prüfen|lokale Felder auswerten|keine Übertragung bis Bestätigung|Probe lokal bis Verwerfen oder Übernahme|0|leere Vorlage abgewiesen, ausgefüllte Vorlage gespeichert, PreviewJourneyTest.fullTemplate|
|Mitschrift → Auswahl|Ausschnitte lokal erstellen|ai-solve handwriting nach Zustimmung|markierte Felder, Bestätigung im Profil|1 simuliert möglich|unsichere Zuordnung, handwriting.test.ts|
|Profil → neue Fassung|Formen validieren|hw_flow put mit Basisprofil|bestätigte Formen bis Löschen|0|veraltete Basis, flow17|
|Fassungen vergleichen|bei 409 lokale Fassung im privaten Kontoordner aufbewahren, nach Neustart anbieten|hw_flow state und get mit Besitzerprüfung|getrennte Entwurfsdatei bis zur bestätigten Kopie|0|neuere Revision bleibt erhalten, PreviewJourneyTest.conflictWhileEditing|
|Als Kopie behalten|eigene Dokument-ID und getrennte Zuordnung der Aufgaben, keine Referenz auf alte PDF|hw_flow put mit Basis 0 und Wiederholungsschlüssel, anschließend state und get|neue Version bis zur Löschung, Entwurfsdatei erst nach Bestätigung entfernen|0|Neustart und Prüfung im zweiten Client, recoverConflict und reopenConflictCopy|
|Aktive Schrift wechseln|lokale Auswahl abgleichen|hw_flow activate, baseActive|aktive Referenz bis Wechsel|0|Konflikt, flow17|
|Aufgabenblatt → Vorschau|PDF einlesen, gewählte Seiten bestätigen|ai-solve homework, bestätigter Login, Reservierung|nur Auswahl im Auftrag, Lösung bis Löschung|1 je Versand|Abbruch, Doppeltipp, PreviewJourneyTest.adjustment|
|Getippte PDF → neue Schrift|Text und Ebenen extrahieren|lokal bei bestätigter Sitzung|Originalebenen bislang lokal|0|keine Lösung und unveränderte Schrift in PreviewJourneyTest.templateConversion, Systemauswahl offen|
|Handschriftliche Fremd-PDF → Text|Scan von eigener Probe trennen|gezielte Transkription offen|keine automatische Übermittlung|offen|keine vollständige Umsetzung|
|b) → Erklärung|Aufgabe und Anweisung auswählen|ai-solve ask prüft Eigentümer und Fassung|Nachricht situationsbezogen, Antwort temporär|1|falsche ID und abgelaufene Basis, flow_review|
|b) → neuer Rechenweg|Schritte lokal gegenprüfen|ai-solve revise mit Zustimmung|Vorschlag bis Verwerfen oder Annahme|1|unklarer Kontext, flow_review|
|Vorschau → Verwerfen|Vorschlag entfernen|lokal mit bestätigter Sitzung|flüchtiger Zustand|0|Prüfung der Wiederaufnahme offen|
|Annehmen → Rücknahme|vorige Lösung im Editor halten|zwei hw_flow put mit Basisrevision|Versionen bis Löschung|0|Konflikt, PreviewJourneyTest.adjustment|
|PDF speichern → privater Export|Renderer mit Vorschauzustand|account-file POST, hw_flow put|geprüfte PDF bis Dokumentlöschung, Entwurf 15 Minuten|0|Limit und Prüfsumme, flow_storage|
|PDF erneut laden → Dateien|SHA-256 und Größe prüfen|account-file GET, bestätigter Besitzer|unabhängige externe Kopie bleibt beim Nutzer|0|Neustart und Bytevergleich, PreviewJourneyTest.reopenFile sowie flow_storage --swift|
|Aufräumen → Objekt entfernt|kein Clientzugriff|account-file collect, ausschließlich Server|unbestätigte Datei ab Ablauf, Schutzzeit siehe SYNC_ABNAHME|0|erneute Ausführung, flow_storage|
|KI melden → Eingang|Kategorie auswählen|bestehender geschützter Meldeweg|bestehende Meldedaten, Fristen prüfen|0|aktueller Gerätetest offen|
|Kennwort vergessen → zurücksetzen|PKCE und ausstehende Bestätigung|GoTrue recover und verify|kurzlebiger Link, keine Dokumentfreigabe|0|abgelaufener Link, AccountTests|
|Anmeldewege verknüpfen|noch keine fertige Oberfläche|Providerfreigabe und sichere Verknüpfung offen|keine Zusammenführung|0|Geräteabnahme offen|

Die Spalte Kosten zählt mögliche Modellanfragen. Im aktuellen Prüflauf entstand kein realer Modellverbrauch. Die Zeile zu hw_flow undo beschreibt den Serververtrag. Die Editoren schreiben eine wiederhergestellte Fassung über put. Nachweise und Grenzen stehen in [SYNC_ABNAHME](SYNC_ABNAHME.md).
