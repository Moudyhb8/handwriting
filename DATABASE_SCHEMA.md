# Database schema

Source of truth: `backend/supabase/migrations/001_initial_schema.sql`

## Tables

- `profiles` – 1:1 with `auth.users`
- `handwriting_profiles` – JSON payload backups
- `documents` – structured editable documents
- `document_pages` – page payloads + render seeds
- `ai_requests` – idempotent AI calls + token/cost fields
- `usage_events` – page allowance ledger
- `subscriptions` – entitlement + remaining pages
- `export_records` – export audit

## Security

RLS enabled; users access only their rows. Subscriptions are selectable by owner; mutations should go through service role / edge functions.
