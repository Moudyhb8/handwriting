# API documentation

## Local / in-process APIs

### HandwritingEngine

```kotlin
fun renderText(
  text: String,
  profile: HandwritingProfile,
  pageConfig: PageConfig = PageConfig.a4(),
  renderConfig: RenderConfig = RenderConfig(),
): HandwritingRenderResult
```

### MathLayoutEngine

```kotlin
fun layout(expression: MathExpression, profile: HandwritingProfile, renderConfig: RenderConfig, originX, originY): MathBox
fun renderToPages(expressions: List<MathExpression>, profile, pageConfig, renderConfig): List<RenderedPage>
```

### AiSolver

```kotlin
suspend fun analyzeAndSolve(documentText: String, subjectHint: String? = null, languageHint: String? = null): SolutionDocument
```

Debug uses `MockAiSolver`.

## Backend Edge Function: `ai-solve`

`POST /functions/v1/ai-solve`

Headers:

- `Authorization: Bearer <user JWT>`
- `apikey: <anon key>`
- `x-idempotency-key: <uuid>` (recommended)

Body:

```json
{ "documentText": "...", "subjectHint": "calculus", "languageHint": "de" }
```

Response: versioned `SolutionDocument` JSON (see `ai/model/SolutionDocument.kt`).

Errors: 401 unauthorized, 402 allowance exhausted, 502 upstream AI failure, 503 missing OPENAI_API_KEY.

## Solution JSON schema (v1)

Fields: `schemaVersion`, `documentId`, `detectedLanguage`, `subject`, `exercises[]`, `warnings[]`.  
Exercise: `exerciseId`, `recognizedQuestion`, `assumptions[]`, `steps[]`, `finalResult`, `finalMathLatex`, `verification`, `uncertainty`, `warnings[]`.
