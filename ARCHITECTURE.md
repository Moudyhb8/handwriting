# Architecture

## Layers

```
Presentation (Compose + ViewModels)
    ↓
Domain models / use cases (lightweight)
    ↓
Data (profile store, Room later, network)
    ↓
Engines (handwriting, math layout, PDF, document import)
    ↓
Backend (Supabase Auth/DB/Storage/Edge Functions)
```

## Processing pipeline

1. User imports/scans exercise
2. Preprocess / preview / optional text extract
3. Authenticated request to Edge Function
4. OpenAI structured JSON solution
5. Validate schema + optional math verification
6. User reviews/edits structured document
7. Math layout → handwriting engine → page composition
8. PDF export + share
9. Local persistence; optional cloud sync

## Module map (packages)

- `handwriting.*` – capture, normalize, render, storage, fallback
- `math.*` – AST, LaTeX parser, layout
- `document.*` – importer, pdf exporter, layout
- `ai.*` – models, mock solver, future remote client
- `billing.*` – Play Billing
- `presentation.*` – UI
- `di` – Hilt

## Security boundaries

- OpenAI private key: **server only**
- Row Level Security on all user tables
- App uses anon key + user JWT
- Handwriting profiles private by default
- `allowBackup=false` for sensitive local data

## Offline

Works offline: profile capture/edit, rendering, math layout, local edit, PDF export.  
Needs network: AI solve, auth, sync, live subscription validation.
