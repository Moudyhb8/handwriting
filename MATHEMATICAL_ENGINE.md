# Mathematical engine

## Purpose

Lay out 2D mathematics, then draw characters through the handwriting engine. Structural marks (fraction bars, radicals) are generated programmatically.

## AST (`MathExpression`)

Text, Number, Variable, Operator, Fraction, Power, Subscript, Root, Integral, Summation, Product, Limit, Matrix, Vector, Equation, Group, Sequence, Absolute, Piecewise.

## Parser

`LatexMathParser` supports a practical LaTeX subset:

- `\frac{a}{b}`, nested fractions
- `x^2`, `x_1`
- `\sqrt{...}`, `\sqrt[n]{...}`
- `\sum`, `\prod`, `\int` with limits
- `\lim`
- basic `matrix` / `pmatrix` / `bmatrix`
- Greek and operator commands (`\alpha`, `\times`, `\leq`, …)
- parentheses / absolute value

### Limitations

- Not a full TeX engine
- Align environments and advanced macros unsupported
- Complex piecewise / cases syntax limited
- Implicit multiplication not specially typed

## Layout

`MathLayoutEngine` recursively computes width/height/baseline and places child boxes. Outputs glyphs + structural strokes compatible with PDF export.

## Tests

Parser and layout unit tests included; expand toward 100 representative cases in `tests/fixtures/math/`.
