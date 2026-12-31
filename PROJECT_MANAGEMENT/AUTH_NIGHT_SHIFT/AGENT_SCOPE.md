# Zuständigkeit der zweiten Nachtschicht

**Apple-Build 16** · [V07-049](../reports/V07_APPLE_16.md) umfasst die iOS-Bibliothek, App-Oberfläche, Freigabeprüfung, Datenschutzmanifest und Tests, die neue Migration unter `supabase/migrations`, den zugehörigen lokalen Server- und Swift-Test, [Prüfanleitung](../../ios/APP_REVIEW.md) und `release/ios-16`. Android bleibt auf Stand 15.

**Ergänzung vom 31.12.2026** · [V07-048](../reports/V07_KONTOPFLICHT_15.md) umfasst die Anmeldepflicht in Android und Apple, Sitzungsprüfung, lokale Bibliotheks- und PDF-Zugriffe, Testziele, DE/EN-Unterlagen und Pakete unter `release/accounts-15` und `release/ios-15`. Die Dateiliste unten dokumentiert den historischen Umfang der ursprünglichen Nachtschicht.

Arbeitsstand am 30.12.2026 auf `ai_mode` ab `570713d253f691ec8add3321a80247ca2775c898`. Der Ausgangsstand enthielt ungesicherte lokale Änderungen. Vor dem Eingriff wurden Branch, Status, Diff, laufende Arbeiten, Emulatoren und Container geprüft. Die getrennte Kopie unter `C:\hw-auth02` übernahm den vorhandenen Android- und Supabase-Quellstand einschließlich lokaler Änderungen. Für die eigenen Builds und Tests kamen dort der AVD Auth02 auf 5592, eigene Container und synthetische Daten zum Einsatz.

Der Auftrag umfasst Kontozugang, Rückkehr zur gewählten Datei, Sitzung, Einstellungen, Mailvorlagen, optionales Google-Login, Datenbankrechte, Löschung sowie deren Tests und Dokumentation. Keine Änderung an vorhandenen Nutzerprofilen, Referenzen, früheren Releases oder am zentralen Aufgabenstand. Keine Bereitstellung, kein externer Mailversand, kein kostenpflichtiger Aufruf und kein Git-Push.

## Übernommene Projektdateien

19 vorhandene Dateien ergänzt, 19 neu angelegt. Der [Abgleich](reports/integration.json) enthält pro Pfad die SHA-256-Werte. Das Feld `before` bezieht sich auf den lokalen Arbeitsstand. [Hinweise zur Übernahme](INTEGRATION_HANDOVER.md)

| Änderung | Pfad ab Projektstamm |
|---|---|
| Bearbeitet | [android/app/build.gradle.kts](../../android/app/build.gradle.kts) |
| Bearbeitet | [android/app/src/androidTest/java/com/handscript/app/AuthTest.kt](../../android/app/src/androidTest/java/com/handscript/app/AuthTest.kt) |
| Neu | [android/app/src/authPreviewTest/java/com/handscript/app/PreviewIsolationTest.kt](../../android/app/src/authPreviewTest/java/com/handscript/app/PreviewIsolationTest.kt) |
| Neu | [android/app/src/authPreviewTest/java/com/handscript/app/PreviewJourneyTest.kt](../../android/app/src/authPreviewTest/java/com/handscript/app/PreviewJourneyTest.kt) |
| Neu | [android/app/src/authPreviewTest/java/com/handscript/app/PreviewPickerTest.kt](../../android/app/src/authPreviewTest/java/com/handscript/app/PreviewPickerTest.kt) |
| Neu | [android/app/src/authPreviewTest/java/com/handscript/app/PreviewRestartTest.kt](../../android/app/src/authPreviewTest/java/com/handscript/app/PreviewRestartTest.kt) |
| Neu | [android/app/src/authPreviewTest/java/com/handscript/app/PreviewUpdateTest.kt](../../android/app/src/authPreviewTest/java/com/handscript/app/PreviewUpdateTest.kt) |
| Neu | [android/app/src/google/assets/licenses/google_sans_ofl.txt](../../android/app/src/google/assets/licenses/google_sans_ofl.txt) |
| Neu | [android/app/src/google/java/com/handscript/app/auth/GoogleLogin.kt](../../android/app/src/google/java/com/handscript/app/auth/GoogleLogin.kt) |
| Neu | [android/app/src/google/java/com/handscript/app/auth/GoogleLoginButton.kt](../../android/app/src/google/java/com/handscript/app/auth/GoogleLoginButton.kt) |
| Neu | [android/app/src/google/res/drawable-nodpi/google_signin_g.png](../../android/app/src/google/res/drawable-nodpi/google_signin_g.png) |
| Neu | [android/app/src/google/res/font/google_sans_medium.ttf](../../android/app/src/google/res/font/google_sans_medium.ttf) |
| Neu | [android/app/src/googleTest/java/com/handscript/app/auth/GoogleLoginTest.kt](../../android/app/src/googleTest/java/com/handscript/app/auth/GoogleLoginTest.kt) |
| Neu | [android/app/src/main/assets/terms-de.txt](../../android/app/src/main/assets/terms-de.txt) |
| Neu | [android/app/src/main/assets/terms-en.txt](../../android/app/src/main/assets/terms-en.txt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/ai/remote/RemoteAiSolver.kt](../../android/app/src/main/java/com/handscript/app/ai/remote/RemoteAiSolver.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/auth/AuthRepository.kt](../../android/app/src/main/java/com/handscript/app/auth/AuthRepository.kt) |
| Neu | [android/app/src/main/java/com/handscript/app/auth/GoogleGrant.kt](../../android/app/src/main/java/com/handscript/app/auth/GoogleGrant.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/auth/SessionVault.kt](../../android/app/src/main/java/com/handscript/app/auth/SessionVault.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/MainActivity.kt](../../android/app/src/main/java/com/handscript/app/MainActivity.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/presentation/studio/Account.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/Account.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/presentation/studio/LunaUI.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/LunaUI.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/presentation/studio/Studio.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/Studio.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt) |
| Bearbeitet | [android/app/src/main/java/com/handscript/app/presentation/studio/Welcome.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/Welcome.kt) |
| Bearbeitet | [android/app/src/network/AndroidManifest.xml](../../android/app/src/network/AndroidManifest.xml) |
| Neu | [android/app/src/noGoogle/java/com/handscript/app/auth/GoogleLogin.kt](../../android/app/src/noGoogle/java/com/handscript/app/auth/GoogleLogin.kt) |
| Bearbeitet | [supabase/functions/delete-account/handler.ts](../../supabase/functions/delete-account/handler.ts) |
| Neu | [supabase/migrations/20261230030000_account_preferences.sql](../../supabase/migrations/20261230030000_account_preferences.sql) |
| Neu | [supabase/migrations/20261230040000_account_sessions.sql](../../supabase/migrations/20261230040000_account_sessions.sql) |
| Bearbeitet | [supabase/tests/access_v78.test.ts](../../supabase/tests/access_v78.test.ts) |
| Neu | [supabase/tests/account_sessions.cjs](../../supabase/tests/account_sessions.cjs) |
| Bearbeitet | [supabase/tests/concurrent_v7.py](../../supabase/tests/concurrent_v7.py) |
| Bearbeitet | [supabase/tests/delete-account.mjs](../../supabase/tests/delete-account.mjs) |
| Neu | [supabase/tests/lab_edge.ts](../../supabase/tests/lab_edge.ts) |
| Bearbeitet | [supabase/tests/local_stack.py](../../supabase/tests/local_stack.py) |
| Bearbeitet | [supabase/tests/play_access.cjs](../../supabase/tests/play_access.cjs) |
| Bearbeitet | [supabase/tests/stability.test.ts](../../supabase/tests/stability.test.ts) |

## Begleitdateien

Dieser Ordner einschließlich Vorlagen, Skripten, Galerien und Prüfprotokollen sowie [release/auth-preview](../../release/auth-preview/INSTALLATION.md) gehören ebenfalls zu diesem Auftrag. Das vollständige Dateiverzeichnis steht im Feld `modified_files` in [AUTH_STATE.json](AUTH_STATE.json). Lokale Dienstkonfiguration, private Labordateien und Build-Zwischenstände verbleiben außerhalb des Projekts.
