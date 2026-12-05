# Known issues

1. **Java 25 vs Gradle 8.10.2** — Android Studio JBR cannot build; use Temurin 21 (`JAVA_HOME`).
2. **Cloud AI / auth** require owner-provided Supabase + OpenAI secrets (`REQUIRED_CONFIGURATION.md`).
3. **Camera scanning** uses TakePicture + SAF; CameraX deps present but live preview not wired; no on-device OCR yet.
4. **Play Billing** cannot be fully tested without Play Console products; local usage ledger approximates free/premium pages.
5. **Math parser** is a subset — unsupported LaTeX fails soft / partially.
6. **Arabic handwriting** not supported.
7. **Third-party note apps** may not treat PDF paths as editable ink strokes.
8. **Room** still uses `fallbackToDestructiveMigration()` — schema bumps wipe local documents until proper migrations are added.
9. **Instrumentation tests** exist (`SmokeNavigationTest`) but need an emulator/device test run.
10. **Editor freehand annotation / block reorder** not implemented yet.
