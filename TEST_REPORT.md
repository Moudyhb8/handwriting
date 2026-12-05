# Test report

**Last run:** 2026-12-05 (local)  
**Command:** `.\gradlew.bat assembleDebug testDebugUnitTest`  
**Result:** BUILD SUCCESSFUL

## Unit tests executed

| Suite | Tests | Result |
|-------|------:|--------|
| GlyphNormalizerTest | 3 | PASS |
| HandwritingEngineTest | 4 | PASS |
| HandwritingLayoutQualityTest | 3 | PASS |
| ProfileSerializationTest | 1 | PASS |
| LatexMathParserTest | 6 | PASS |
| MathLayoutEngineTest | 3 | PASS |
| MathVerifierTest | 3 | PASS |
| MathCorpusTest | 103 | PASS |
| SolutionDocumentValidatorTest | 3 | PASS |
| MockAiSolverTest | 2 | PASS |
| DocumentContentTest | 3 | PASS |
| **Total** | **134** | **0 failures** |

## Emulator smoke (manual + ADB)

| Check | Result |
|-------|--------|
| Install debug APK on `Medium_Phone` | PASS |
| Launch → Welcome | PASS |
| Explore → Home | PASS |
| Bottom nav: Documents / Handwriting / Settings | PASS |
| Open document editor (page layout chips visible) | PASS |
| Settings shows Mock AI / Supabase / pages remaining | PASS |
| Editor “Solve / refresh AI solution” updates body via MockAiSolver | PASS |
| App FATAL crashes in logcat during smoke | None observed |

Screenshots: `documentation/screenshots/`.

## Not executed / still required manually

- Compose instrumentation (`SmokeNavigationTest`) — added, not executed this session
- Physical stylus pressure capture
- Live Supabase / OpenAI integration
- Play Billing purchase/restore against real products
- Camera permission + real photo import on device
- Multi-page PDF visual QA on printer / third-party note apps

## Notes

- Debug builds intentionally keep `USE_MOCK_AI=true`.
- Cloud AI path is compiled and selected when release/mock-flag + Supabase credentials allow.
