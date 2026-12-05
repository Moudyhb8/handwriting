# Handwriting engine

## Design principles

1. Capture real strokes (not screenshots)
2. Store reusable vector glyphs with variants
3. Normalize without destroying personal style
4. Render offline with deterministic seeds
5. Never call AI for ink generation

## Data model

- `StrokePoint`: x, y, t, pressure, tilt
- `Stroke`: ordered points + index
- `Glyph`: characterId, unicode, strokes, bbox, baseline, advance, variantId
- `HandwritingProfile`: glyph map, spacing, angle, thickness, style prefs, schemaVersion

Serialization: Kotlinx Serialization JSON, schemaVersion = 1.

## Capture

`StrokeRecorder` + Compose `StrokeCaptureCanvas` records pen-down/move/up. Works with finger; records pressure when the pointer provides it.

## Normalization

`GlyphNormalizer`:

- smoothing window
- near-duplicate point reduction
- scale to target height (default 100)
- translate to local origin
- baseline estimate from stroke endings

## Variants

Up to 5 variants per character. `VariantSelector` uses profile occurrence counters + seeded randomness for reproducible pages.

## Fallback

`FallbackGlyphLibrary` supplies procedural strokes for missing characters and marks `isFallback=true` so the editor can highlight gaps.

## Rendering

`HandwritingEngine.renderText(text, profile, pageConfig, renderConfig)` → `HandwritingRenderResult` with pages of placed glyphs/strokes.

Controlled jitter: baseline + position, capped by config.

## PDF

`PdfExporter` draws stroke paths into `android.graphics.pdf.PdfDocument`. Page backgrounds: blank, lined, squared, dotted.

## Onboarding charset

Latin A–Z/a–z, digits, operators, brackets, punctuation, selected Greek/advanced math. Arabic reserved — not claimed supported.
