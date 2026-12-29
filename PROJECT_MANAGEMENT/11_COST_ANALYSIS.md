# Betriebskosten

Der dokumentierte erfolgreiche V1/V2-Lauf umfasste 2.779 Eingabe- und 943 Ausgabetokens. Modellrechnung und Backend-Buchung sind unterschiedlich. Die Werte sind USD, ohne Hosting, Steuern, Fehlversuche oder einmalige Profilanalyse.

| Erfolgreiche gleich große Anfragen | Modellrechnung zum dokumentierten Tarif | Konservative Backend-Buchung |
|---:|---:|---:|
| 1 | 0,0007494 | 0,001543 |
| 1.000 | 0,7494 | 1,543 |
| 10.000 | 7,494 | 15,43 |
| 100.000 | 74,94 | 154,30 |

[Der V3-Test](../Ergebnis_V3/Kostenanalyse.md) ergab 3.002 Eingabe- und 936 Ausgabetokens. Modellrechnung zum Standardpreis 0,0007682 USD. Die konservative SQL-Formel ergibt 0,001598 USD. Vom Versuchslimit 0,10 USD verbleiben rechnerisch 0,098402 USD nach diesem konservativen Ansatz. Der genehmigte Einzelversuch ist beendet. Eine weitere Anfrage ist nicht vorgesehen. Erlös, Play-Gebühren, Hosting und tatsächliche Nutzung pro Abonnent müssen vor einer Preisfreigabe getrennt kalkuliert werden. [Messgrundlage](../Ergebnis_V3/Kostenanalyse.md)

## V8 · Betrieb und Aboannahmen

[Modell und Grenzen](reports/V08_MONETARISIERUNG.md) · [Parameter](research/monetization/plan.json) · [Szenarien](research/monetization/scenarios.csv). Die Kalkulation ersetzt keine neuen Messungen oder freigegebenen Preise.
## Aktuelle Offline-Tokenmessung

[Messverfahren und Tabelle](reports/V03_SPRACHE.md) · Der Sprach- und Auftragsblock ohne Fachregel enthält 587 Tokens auf Deutsch und 487 auf Englisch. Mit mathematischem Hinweis und Lösungsweg sind es 608 bzw. 508, je 34 Tokens mehr als im reproduzierten Vorlauf. Bei unverändertem Aufgabenmix und ohne Caching entspricht das rechnerisch 34.000, 340.000 bzw. 3.400.000 zusätzlichen Anweisungstokens bei 1.000, 10.000 bzw. 100.000 solchen Mathematikanfragen. Die spätere Messung eines vollständigen echten Vorgangs ist oben verlinkt.
