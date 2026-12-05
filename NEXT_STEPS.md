# Next steps (for this or a future agent session)

1. Ensure `JAVA_HOME` points to Temurin 21.
2. `cd android && .\gradlew.bat assembleDebug testDebugUnitTest`
3. Start emulator `Medium_Phone`, install APK, re-run smoke + `connectedDebugAndroidTest` if desired.
4. When owner provides credentials: set `SUPABASE_URL` / `SUPABASE_ANON_KEY`, deploy migrations + Edge Functions, flip debug mock flag if testing remote AI.
5. Add CameraX live preview and stronger import preprocessing.
6. Editor: freehand annotation layer + step reordering.
7. Replace Room destructive migration with versioned migrations before any external beta.
8. Play Console products + webhook entitlement only after owner approves paid account.
9. Keep `DEVELOPMENT_STATUS.md` / `TEST_REPORT.md` updated after each phase.

Do not use GitHub. Do not publish. Do not create paid accounts without approval.
