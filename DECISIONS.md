# Architecture decisions

## ADR-001: Programmatic handwriting, not generative images

**Decision:** Build a vector stroke engine from user samples.  
**Why:** Controllable, offline, reproducible, cheaper, and matches product differentiation.  
**Status:** Accepted

## ADR-002: Supabase backend

**Decision:** Use Supabase for auth, Postgres, storage, edge functions.  
**Why:** Cost-effective, RLS, fast to ship.  
**Status:** Accepted (awaiting project credentials)

## ADR-003: OpenAI only via Edge Functions

**Decision:** Android never holds the OpenAI secret.  
**Why:** Security.  
**Status:** Accepted

## ADR-004: Mock AI in debug

**Decision:** `USE_MOCK_AI=true` for debug builds.  
**Why:** Offline development and free unit tests.  
**Status:** Accepted

## ADR-005: JDK 21 for builds

**Decision:** Use Temurin 21, not Android Studio JBR 25.  
**Why:** Gradle 8.10.2 rejects Java 25.  
**Status:** Accepted

## ADR-006: Package name

**Decision:** `com.handscript.app`  
**Status:** Accepted (change before Play listing if desired)

## ADR-007: No GitHub

**Decision:** Keep all work local per owner restriction.  
**Status:** Accepted
