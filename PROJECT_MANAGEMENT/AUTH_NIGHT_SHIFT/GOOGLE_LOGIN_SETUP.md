# Mit Google fortfahren

**Stand 30.12.2026 · Lokal vorbereitet, externe Freigabe offen.** In der Auth-Vorschau bleibt Google ausgeblendet. In den geprüften Projektdateien und den Namen der Umgebungsvariablen war keine freigegebene OAuth-Webclient-ID erkennbar. Es gab keinen Zugriff auf die Google-Konten der Nutzer, keinen Login bei Google und keine Änderung einer Cloud-Konfiguration.

## Welche Kennungen zusammengehören

| Installationsweg | Paket | Zertifikat für den Android-OAuth-Client |
|---|---|---|
| Entwicklungs-Build | `com.handscript.app.debug` | Lokaler SHA-1 unten, nur für ein isoliertes Testprojekt |
| Auth-Vorschau | `com.handscript.app.authpreview` | Google ist aus. Bei einer gesonderten Testfreigabe den tatsächlichen APK-Fingerabdruck prüfen und einen eigenen Testclient anlegen. |
| Cloud-Vorschau 8 | `com.handscript.app` | Lokal mit dem Debug-Zertifikat signiert. Dieses Paar aus Paket und Testzertifikat nicht im Produktivprojekt registrieren. |
| Play-Auslieferung | `com.handscript.app` | Der SHA-1 des **App-Signaturschlüssels** aus Play fehlt. Auch den SHA-256 für HTTPS-App-Links dokumentieren. Für verschiedene aktiv ausgelieferte Signaturschlüssel jeweils eine Zuordnung prüfen. |
| Selbst verteilte Release-APK | `com.handscript.app` | Nur bei geplanter Direktverteilung das tatsächlich zur Installation verwendete Release-Zertifikat registrieren. Gradle hat derzeit keinen Release-Signierer konfiguriert. |

Öffentliche Fingerabdrücke aus `gradlew.bat :app:signingReport` in der isolierten Kopie. `apksigner verify --print-certs` bestätigte dieselben Werte für [Preview 8](../../release/cloud-preview/HANDWRITING-Preview.apk). Paket und Version stammen aus `aapt2 dump badging`.

| Debug-Zertifikat | Wert |
|---|---|
| SHA-1 | `E0:96:7B:C0:B9:BE:5B:76:3C:56:14:F5:02:27:52:C0:9F:D5:AD:49` |
| SHA-256 | `42:B2:B4:A1:76:29:36:7C:49:75:29:89:70:DC:FA:0D:1C:58:9A:D6:84:AE:83:E7:30:9F:1E:F4:76:67:82:9D` |

Den Wert für Play unter [Play Console](https://play.google.com/console/) → HANDWRITING → Testen und veröffentlichen → Einrichtung → App-Integrität → App-Signatur → Zertifikat des App-Signaturschlüssels ablesen. Das Upload-Zertifikat hat einen anderen Zweck. Siehe [Client authentication](https://developers.google.com/android/guides/client-auth) und [App-Signierung](https://developer.android.com/studio/publish/app-signing).

## Einrichtung nach Freigabe

1. **Testprojekt und Zuständigkeit festlegen.** In der [Google Auth Platform](https://console.cloud.google.com/auth/overview) das richtige Google-Cloud-Projekt wählen. Für den ersten Lauf ein getrenntes Testprojekt mit freigegebenem Supabase-Testprojekt und ausschließlich zugelassenen Testpersonen verwenden. Für den späteren Produktivlauf die Schritte mit den echten Paket- und Play-Daten wiederholen. Keine Verträge oder öffentlichen Erklärungen ohne Freigabe bestätigen.
2. **Zustimmungsbildschirm einrichten.** Unter [Branding](https://console.cloud.google.com/auth/branding) HANDWRITING, erreichbares Supportpostfach, Ansprechpartner, genehmigte Website, Datenschutzerklärung, Nutzungsbedingungen und autorisierte Domains hinterlegen. Unter [Zielgruppe](https://console.cloud.google.com/auth/audience) im Testmodus bleiben und nur freigegebene Nutzer eintragen. [Datenzugriff](https://console.cloud.google.com/auth/scopes) auf `openid`, `userinfo.email` und `userinfo.profile` begrenzen. Vor Veröffentlichung [Markenprüfung](https://developers.google.com/identity/verification/authentication-verification) und Datenschutz für diese Datenübermittlung klären.
3. **Android-Clients anlegen.** [Clients](https://console.cloud.google.com/auth/clients) → Client erstellen → Android → eindeutiger Name, Paket und SHA-1 aus der jeweiligen Tabellenzeile. Je unterschiedlicher Kombination einen eigenen Android-Client anlegen. Die so erzeugten öffentlichen IDs getrennt erfassen.
4. **Web-Client anlegen.** Im selben Projekt unter Clients → Client erstellen → Webanwendung die Web-ID für das Ziel des ID-Tokens anlegen. Für den von Supabase unterstützten Browser-OAuth-Weg die Callback-URL aus dem Dashboard exakt als autorisierten Redirect eintragen. Für den vorgesehenen Produktionsstand lautet sie bei unverändertem Standard-Host `https://rxdujzuesgdrbpaaztwu.supabase.co/auth/v1/callback`. Im Test nur die URL des Testprojekts verwenden. Die Android-Mail-Links für Bestätigung und Reset bleiben getrennt. Nur für einen tatsächlich verwendeten Web-Client dessen öffentliche Website als erlaubten JavaScript-Ursprung eintragen. Die native Android-App startet keinen Browser-Redirect.
5. **Supabase konfigurieren.** [Dashboard](https://supabase.com/dashboard) → ausgewähltes Projekt → Authentication → Sign In / Providers → Google. Die erlaubten Client-IDs durch Kommas trennen, Web-ID zuerst und danach die jeweils zugelassenen Android-IDs. Web-Secret ausschließlich im geschützten Provider-Feld eintragen, wenn erforderlich. `Skip nonce checks` ausgeschaltet lassen. E-Mail-Bestätigung und serverseitige Regeln beibehalten. Speichern und erst nach dieser Konfiguration den Build freigeben. Siehe [Google mit Supabase](https://supabase.com/docs/guides/auth/social-sign-in/auth-google).
6. **Build aktivieren.** Gradle-Properties aus der freigegebenen Umgebung beziehen. Benötigt werden `HW_AUTH=true` oder `HW_LUNA=true`, die HTTPS-Origin `SUPABASE_URL`, der öffentliche Publishable- oder Anon-Key in `SUPABASE_ANON_KEY`, `HW_GOOGLE=true` und die öffentliche **Web-ID** in `HW_GOOGLE_WEB_CLIENT_ID`. Das Android-Paket erhält weder das Web-Secret noch einen Service-Role-Schlüssel. Die Auswahl der SDK-Dateien erfolgt beim Build. Ohne Google-Schalter wird ausschließlich der deaktivierte Adapter kompiliert. Bei leerer Web-ID oder fehlender Supabase-Konfiguration bleibt die Schaltfläche ebenfalls verborgen. Die Formatprüfung erkennt keine falsche Zuordnung eines gültig geformten Clients. Deshalb die tatsächliche Installation im Testtrack prüfen.
7. **Abnahme und Rücknahme.** In beiden Sprachen ein neues und ein zuvor verknüpftes Testkonto prüfen, Auswahl abbrechen, falsches Konto bei erneuter Anmeldung wählen, Netzwerk unterbrechen, App neu starten, abmelden und erneut Konto auswählen. Die verknüpfte Identität muss die erwartete Supabase-ID behalten. Nach einer Löschung die Ablehnung der bisherigen Sitzung prüfen. Ein erneuter Google-Login kann ein neues Konto anlegen. Für eine Rücknahme zuerst eine alternative Anmeldung für reine Google-Konten absichern und dann mit deaktiviertem Google-Schalter bauen. Provideränderungen gesondert freigeben.

## Verhalten und Grenzen

- Der [Android Credential Manager](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation) startet den expliziten Schaltflächenablauf mit `GetSignInWithGoogleOption`. Keine automatische Auswahl beim App-Start. Die ID wird über das Google-SDK aus einem Google-Credential gelesen. Die App übernimmt keine vom Dialog gemeldete Identität ungeprüft.
- Pro Auswahl entstehen 32 Zufallsbytes mit `SecureRandom`. Google erhält SHA-256 der Base64url-Nonce als klein geschriebenes Hex. Nur Supabase erhält beim ID-Token-Austausch den Rohwert und das Google-ID-Token über HTTPS. Die App speichert diese beiden Werte nicht. Die Supabase-Sitzung wird getrennt über den vorhandenen Vault verwaltet. Der Server prüft Token, Ziel und Nonce. Der lokale Test prüft die Anfragestruktur und den Kontrollfluss. Eine echte Tokenprüfung durch den Anbieter bleibt offen.
- Bei gleicher bestätigter Adresse kann Supabase [Identitäten automatisch verknüpfen](https://supabase.com/docs/guides/auth/auth-identity-linking). Die App führt keine eigenen Konten anhand einer E-Mail zusammen und verknüpft unterschiedliche Adressen nicht manuell. Bei einer sensiblen Änderung prüft das Repository die ID der neuen Sitzung gegen das aktuelle Konto. Die Auswahl eines anderen Google-Kontos kann beim Anbieter eine separate Anmeldung beziehungsweise Registrierung auslösen. Sie darf keine Änderung am bisherigen Konto ausführen.
- Nach Abmeldung und erfolgreicher Löschung fordert die App über `clearCredentialState` das Aufheben der App-Sitzung bei den Anmeldeanbietern an. Schlägt das fehl, bleibt die lokale Abmeldung wirksam. Die Google-Kontoverbindung lässt sich bei Bedarf unter [Google-Konto → Verbindungen](https://myaccount.google.com/connections) separat widerrufen. HANDWRITING löscht kein Google-Konto.
- Der Google-Build bringt über AndroidX Biometric die normalen Manifestberechtigungen `USE_BIOMETRIC` und `USE_FINGERPRINT` mit. HANDWRITING fordert keine biometrischen Rohdaten an. Vor der Freigabe den zusammengeführten Release-Manifeststand und den Google-Play-Datensicherheitsbogen erneut prüfen.
- Der [stabile Credential Manager 1.6.0](https://developer.android.com/jetpack/androidx/releases/credentials) ist mit dem vorhandenen Kotlin-Compiler verwendbar. Das [Google-Maven-Repository](https://dl.google.com/dl/android/maven2/com/google/android/libraries/identity/googleid/googleid/maven-metadata.xml) listet Google ID 1.2.1. Dessen Kotlin-Metadaten 2.4 waren mit dem Projektcompiler 2.1 nicht lesbar. Die Option verwendet daher 1.2.0 mit Metadaten 2.1. Beim nächsten Compiler-Upgrade erneut prüfen.
- Für die Schaltfläche gelten [Googles Markenregeln](https://developers.google.com/identity/branding-guidelines). Verwendet werden das [Original-G](https://developers.google.com/static/identity/images/g-logo.png), ein weißer Hintergrund, dunkle Schrift, 12 dp Außenabstand und 10 dp zwischen Logo und Text. [Google Sans Medium](https://fonts.google.com/specimen/Google+Sans) ist als Zeichenauswahl für die beiden Beschriftungen über die [Google Fonts CSS API](https://fonts.googleapis.com/css2?family=Google+Sans:wght@500&text=Mit%20Google%20fortfahren%20Continue%20with%20Google) lokal eingebunden. Die [OFL-Lizenz](../../android/app/src/google/assets/licenses/google_sans_ofl.txt) wird mit dem Google-Build ausgeliefert. Keine Laufzeitabfrage bei Google Fonts.

## Lokalen Adaptertest wiederholen

Im Android-Arbeitsverzeichnis in PowerShell ausführen. Die SDK-Variante kann ohne Client-ID kompiliert und mit Testdoubles geprüft werden.

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.handscript.app.auth.GoogleLoginTest -PHW_AUTH=true -PHW_GOOGLE=true --max-workers=1
```

[Lokaler Testbeleg](test-results/google-login.txt) · [Offene Betreiberaufgaben](MOUDY_TODO.md)
