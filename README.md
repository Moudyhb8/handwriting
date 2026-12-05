# HandScript

Android application that combines AI-assisted educational solving with a **programmatic personalized handwriting engine**.

Handwriting is captured as vector strokes, stored in a local profile, and rendered offline. AI image generation is **not** used for handwritten pages.

## Workspace layout

```
handwriting/
  android/          # Kotlin + Jetpack Compose app
  backend/          # Supabase migrations + Edge Functions
  database/         # Schema references
  documentation/    # Extra docs
  scripts/          # Helper scripts
  *.md              # Project status and architecture docs
```

## Prerequisites

- Windows 10/11 (verified on this machine)
- JDK 17 or 21 (Temurin 21 recommended)
- Android SDK with platform 35 + build-tools
- Android Studio (optional but recommended)

This environment was configured with:

- JDK: Eclipse Temurin 21
- Android SDK: `%LOCALAPPDATA%\Android\Sdk`
- Platforms: android-35
- Gradle: 8.10.2 (wrapper)

## Configure

1. Open `android/` in Android Studio **or** build from CLI.
2. `android/local.properties` must contain your SDK path:

```
sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
```

3. Optional secrets go in `android/gradle.properties` or CI secrets (never commit keys):

```
SUPABASE_URL=...
SUPABASE_ANON_KEY=...
REVENUECAT_API_KEY=...
```

4. Backend secrets: copy `backend/config/.env.example` → `.env` and configure Supabase + OpenAI.

## Build

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
cd android
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

Debug APK output:

`android/app/build/outputs/apk/debug/app-debug.apk`

## Run

- Emulator AVD available on this machine: `Medium_Phone`
- Or install the debug APK on a device with USB debugging

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Medium_Phone
.\gradlew.bat installDebug
```

## Phase 1–2 milestone (implemented)

1. Capture handwritten characters (finger/stylus)
2. Save/load handwriting profiles locally (JSON)
3. Render sentences, numbers, and equations
4. Render A4 pages with variant selection + controlled jitter
5. Export PDF via Android `PdfDocument`
6. LaTeX subset parser + math layout engine
7. Mock AI solver for offline development

## Important constraints

- No GitHub usage for this project per owner instruction
- Do not publish or create paid accounts without approval
- OpenAI keys must stay on the backend only
- Generated handwriting is digitally synthesized — educational transparency is required

## Docs index

| File | Purpose |
|------|---------|
| `PROJECT_PLAN.md` | Phased plan |
| `DEVELOPMENT_STATUS.md` | Live status |
| `ARCHITECTURE.md` | System design |
| `HANDWRITING_ENGINE.md` | Engine details |
| `MATHEMATICAL_ENGINE.md` | Math layout |
| `REQUIRED_CONFIGURATION.md` | External accounts/keys |
| `NEXT_STEPS.md` | Resume checklist |
