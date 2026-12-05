# Development status

**Updated:** 2026-12-05  
**Current phase:** Phase 2 productization in progress (engines solid; AI/auth/billing wired for credentials)  
**Overall progress (acceptance-weighted):** ~52%

## Build status

- **assembleDebug:** SUCCESS
- **testDebugUnitTest:** SUCCESS (**134** unit tests, **0** failures)
- **Debug APK:** `android/app/build/outputs/apk/debug/app-debug.apk` (~21.9 MB)
- **Emulator:** `Medium_Phone` install + launch verified (welcome → home → editor/settings/docs/handwriting)
- **JDK:** Temurin 21 (`JAVA_HOME`)
- **Gradle:** 8.10.2 wrapper
- **AGP / Kotlin:** 8.8.2 / 2.1.10

## Verified vs claimed (audit)

| Area | Status | Evidence |
|------|--------|----------|
| Handwriting engine | **Working** | Unit + emulator; improved optical metrics |
| Math parser/layout/verifier | **Working** | 100+ corpus/unit tests |
| PDF export | **Working** | Demo + document-linked export |
| Room documents | **Working** | Create/load/delete; editor autosave |
| Handwriting onboarding | **Improved** | Quick-start set, progress, skip, live preview, variants |
| AI solve pipeline | **Local complete / cloud gated** | `SolutionPipeline` + mock; `RemoteAiSolver` when configured |
| Auth | **Client ready / needs credentials** | Supabase REST auth + session restore |
| Billing | **Scaffold + local usage** | Play Billing client + local 3/40 page ledger; no real purchases |
| Camera OCR | **Partial** | Import works; OCR still backend/multimodal |
| Instrumentation UI tests | **Added, not run in CI this session** | `SmokeNavigationTest` present |

## Completed this session

### Audit + emulator
- [x] Code/docs audit (mock AI always bound; editor lacked document IDs; auth no-ops; Room already present)
- [x] Install/launch debug APK on emulator; screenshots under `documentation/screenshots/`
- [x] Logcat: no app FATAL/crash during smoke navigation

### Handwriting
- [x] Optical proportions for punctuation/lowercase; adaptive smoothing
- [x] Consistent EM-box scaling + pressure-aware stroke transform
- [x] Quick-start charset, progress bar, skip/resume, live normalized preview, multi-variant chips
- [x] Persist active profile via DataStore
- [x] Layout quality unit tests

### AI pipeline
- [x] `SolutionPipeline` (validate → verify → usage deduct, duplicate protection)
- [x] `RemoteAiSolver` (Supabase Edge Function; no OpenAI key in app)
- [x] DI respects `USE_MOCK_AI` / missing Supabase config (mock retained for debug/tests)
- [x] Import → confirm text → solve → open editor by document ID
- [x] Editor solve / autosave / page layout / load-by-id

### Backend templates
- [x] `ai-solve` atomic page deduction + timeout/rate-limit handling
- [x] `billing-webhook` entitlement stub
- [x] `002_usage_helpers.sql` renewal + account data deletion helper

### Billing / usage
- [x] Local `UsageTracker` (free 3 / premium 40, monthly renew, history, duplicate keys)
- [x] Subscription UI shows remaining pages + restore query
- [x] Purchase sheet still requires Play Console products (not initiated as paid work)

### UX
- [x] Document continuity across import/list/editor/export
- [x] Settings shows config/usage; local session clear
- [x] Auth screens wired to `AuthViewModel`

## Remaining high priority

1. Owner provides Supabase + OpenAI secrets (see `REQUIRED_CONFIGURATION.md`)
2. Live CameraX preview + stronger preprocessing/OCR path
3. Freehand annotation layer / block reordering in editor
4. Run instrumentation tests on emulator CI-style
5. Play Console products + webhook entitlement (ask before paid account)
6. Dark/landscape polish pass on every screen

## External dependencies / manual actions

See `REQUIRED_CONFIGURATION.md`. No paid accounts created. No GitHub usage. No publish. No real purchases.

## Known problems

See `KNOWN_ISSUES.md`.
