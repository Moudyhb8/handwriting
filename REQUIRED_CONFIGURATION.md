# Required configuration (owner actions)

Nothing below has been purchased or published. Templates exist locally.
Do not create paid accounts without explicit approval.

## Must provide for cloud AI + auth

| Item | Where to enter | Notes |
|------|----------------|-------|
| Supabase project URL | `android/gradle.properties` or `android/local.properties` as `SUPABASE_URL=...` (read by `app/build.gradle.kts` → `BuildConfig.SUPABASE_URL`) | Free tier OK to start |
| Supabase anon key | same files as `SUPABASE_ANON_KEY` → `BuildConfig.SUPABASE_ANON_KEY` | Public client key only |
| Supabase service role | Edge Function secrets / `backend/config/.env` | **Never** ship in the APK |
| OpenAI API key | Edge Function secret `OPENAI_API_KEY` | **Never** put in Android |
| OpenAI model name | Edge Function env `OPENAI_MODEL` (default `gpt-4.1-mini`) | Configurable |
| Billing webhook secret | Edge Function env `BILLING_WEBHOOK_SECRET` or `REVENUECAT_WEBHOOK_SECRET` | Protects `billing-webhook` |

### Android wiring checklist

1. Create a free Supabase project.
2. Apply SQL: `backend/supabase/migrations/001_initial_schema.sql` then `002_usage_helpers.sql`.
3. Deploy functions: `ai-solve`, `billing-webhook`.
4. Set function secrets: `OPENAI_API_KEY`, `OPENAI_MODEL`, `SUPABASE_SERVICE_ROLE_KEY`, webhook secret.
5. Put `SUPABASE_URL` and `SUPABASE_ANON_KEY` into Gradle properties (see `android/local.properties.example`).
6. Rebuild the app. Debug builds keep `USE_MOCK_AI=true` unless you change `app/build.gradle.kts`. Release sets `USE_MOCK_AI=false` and uses `RemoteAiSolver` when URL+anon key are present.

### Auth endpoints used by the app

- `POST /auth/v1/token?grant_type=password` — sign in
- `POST /auth/v1/signup` — register
- `POST /auth/v1/recover` — password reset email
- `POST /auth/v1/token?grant_type=refresh_token` — session restore
- `POST /functions/v1/ai-solve` — secure OpenAI proxy (JWT required)

## Must provide for monetization

| Item | Notes |
|------|------|
| Google Play Console developer account | Paid one-time registration — **ask before creating** |
| Application package `com.handscript.app` | Reserve in Play Console |
| Subscription products | `handscript_premium_monthly` (€9.99 / 40 pages), `handscript_premium_yearly` |
| Server entitlement validation | `billing-webhook` Edge Function (+ optional RevenueCat) |

## Optional

- Crash reporting (Firebase Crashlytics / Sentry)
- Privacy policy hosting URL
- Legal entity details for Impressum (Germany)

## Local-only mode (works today without credentials)

- Handwriting capture / profile storage / quick-start onboarding
- Rendering + math layout
- Document editor with autosave (Room)
- Mock AI solve pipeline + local usage tracker (3 free pages / month)
- PDF export / share
