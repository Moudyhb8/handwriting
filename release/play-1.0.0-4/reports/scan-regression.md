# Scanprüfung der Wertetabelle

Im ersten lokalen Build des Codes 4 erkannte ML Kit die erste Zahl der Kopfzeile im neuen Scan nicht. Die sichtbaren Werte 1, 2, 4 wurden als 2, 4 an den Rechenteil übergeben. So erschienen für Aufgabe 4 nur 10 und 18. Die Teilaufgabe 1b war dagegen bereits korrekt als unleserlich gekennzeichnet. Die erste AAB-Datei wurde verworfen.

Die Korrektur vergleicht die Zahl erkannter Werte eines einfachen Tabellenkopfs mit den senkrechten Rasterlinien im Seitenbild. Bei einer Abweichung werden die tatsächlichen Zellinhalte enger angeordnet und lokal erneut gelesen. Nur ein vollständiger, mit den bereits gelesenen Werten konsistenter Kopf ist verwendbar. Wenn der Abgleich scheitert, bleibt die Aufgabe mit einem Tabellenhinweis offen. Es werden keine Zahlenreihen ergänzt.

Der Android-Test liest die unabhängige Eingabe aus dem privaten Testverzeichnis. In der APK sind weder das Blatt noch Lösungen dafür hinterlegt. Bei beliebigen Tabellen ohne erkennbare Grenzen, schiefen Scans und falsch gelesenen Ziffern bietet diese Prüfung keine Vollständigkeitsgarantie.
