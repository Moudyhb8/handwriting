# V4.4 · Lokale Referenzdatenbank

`python PROJECT_MANAGEMENT/research/catalog.py` erstellt die acht Tabellen in SQLite im Arbeitsspeicher und erzeugt `reference_features.csv` aus den durch SHA-256 geprüften Manifestbildern. Abgleich mit Quellen.csv, Integritätsprüfung, Fremdschlüsselprüfung und negativer Freigabetest erfolgreich. Kein Upload, kein Training und keine Verknüpfung mit Nutzerprofilen.

100 Seiten in sieben Manifestgruppen. 20 Deutsch, 10 Englisch, 20 Mathematik, 20 Übungslösungen, 10 Tabellen, 10 Formeln und Diagramme sowie 10 Stilbeispiele. Wie in REFERENCE_AUDIT.md beschrieben belegen die Quellen weder verschiedene Personen noch die kommerziellen Bildrechte. Die Ansicht approved_features lieferte null Zeilen. Eine Freigabe erfordert einen dokumentierten Nachweis, Prüfer, Datum und Geltungsbereich.

Die CSV enthält Messungen an verkleinerten Seiten. Dunkle und helle Strecken, horizontale Bänder, Linienkandidaten, Kontrast, Bedeckung und Ränder sind erste Schätzwerte. Kästchen, Vordrucke und Diagramme können die Werte verfälschen. Sie sind keine geprüften persönlichen Buchstaben- oder Wortmaße. writing_styles, letter_variants und math_patterns haben ein Schema und bleiben bis zur Kuratierung leer. Die manuelle Prüfung von Stilen, Symbolen, Linien und Lizenzen ist offen.
