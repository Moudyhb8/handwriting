# Project plan – HandScript

## Goal

Ship a commercial Android app where users capture their handwriting, solve educational exercises with AI (via secure backend), review results, render pages in their handwriting, and export PDFs.

## Phases

| Phase | Focus | Priority |
|------|-------|----------|
| 1 | Local environment + Android project build | Done (initial) |
| 2 | Personalized handwriting engine + PDF | Primary milestone |
| 3 | Mathematical layout engine | High |
| 4 | Document import / camera / PDF | Medium |
| 5 | AI solver (mock + secure backend) | Medium |
| 6 | Document editor | Medium |
| 7 | Page composition / PDF polish | Medium |
| 8 | Full UI screen set | Ongoing |
| 9 | Supabase backend | After local engines |
| 10 | Billing / subscriptions | After core value |
| 11 | Cost monitoring | With billing |
| 12 | Security / privacy docs | Continuous |
| 13 | Offline behavior | Continuous |
| 14 | Testing expansion | Continuous |
| 15 | Play Store prep | Later |
| 16 | Monitoring | Later |

## Technical decisions (summary)

- Kotlin + Jetpack Compose + Hilt + Room/DataStore
- Clean architecture packages without over-abstraction
- Handwriting as versioned JSON vector glyphs
- Offline rendering after profile creation
- Supabase for auth/storage/functions
- OpenAI only through Edge Functions
- Google Play Billing + optional RevenueCat
- Mock AI enabled in debug builds

## Definition of done (product)

See master prompt §26. Features awaiting external accounts must be implemented and marked as configuration-blocked, not falsely marked operational.
