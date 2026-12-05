package com.handscript.app.handwriting.model

/**
 * Characters requested during handwriting onboarding.
 * Latin + digits + common math/punctuation first.
 * Arabic and other scripts are architecturally reserved but not claimed as supported.
 */
object OnboardingCharset {
    val UPPERCASE: List<Char> = ('A'..'Z').toList()
    val LOWERCASE: List<Char> = ('a'..'z').toList()
    val DIGITS: List<Char> = ('0'..'9').toList()

    val MATH_OPERATORS: List<Char> = listOf(
        '+', '-', '×', '÷', '=', '≠', '≈', '<', '>', '≤', '≥',
        '±', '·', '∗', '/',
    )

    val BRACKETS: List<Char> = listOf('(', ')', '[', ']', '{', '}', '|')

    val ADVANCED_MATH: List<Char> = listOf(
        '∫', '∑', '∏', '√', '∞', '%', '°', '′', '″',
        '→', '←', '↔', '⇒', '∂', '∇', '∈', '∉', '⊂', '⊆', '∪', '∩',
        '∀', '∃', '¬', '∧', '∨',
    )

    val GREEK: List<Char> = listOf(
        'α', 'β', 'γ', 'δ', 'ε', 'θ', 'λ', 'μ', 'π', 'ρ', 'σ', 'τ', 'φ', 'ω',
        'Γ', 'Δ', 'Θ', 'Λ', 'Π', 'Σ', 'Φ', 'Ψ', 'Ω',
    )

    val PUNCTUATION: List<Char> = listOf(
        '.', ',', ';', ':', '!', '?', '\'', '"', '-', '–', '—', '_',
    )

    val CORE: List<Char> =
        UPPERCASE + LOWERCASE + DIGITS +
            listOf('+', '-', '=', '(', ')', '.', ',', '!', '?', '×', '÷', '<', '>', '/', '*', '^')

    /**
     * Minimal set for a first usable profile. Users can expand later.
     * Enough for short sentences, digits, and basic equations.
     */
    val QUICK_START: List<Char> = listOf(
        'A', 'B', 'C', 'D', 'E', 'H', 'I', 'L', 'M', 'N', 'O', 'R', 'S', 'T', 'U', 'W', 'X', 'Y',
        'a', 'c', 'd', 'e', 'g', 'h', 'i', 'l', 'm', 'n', 'o', 'r', 's', 't', 'u', 'x', 'y',
        '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
        '+', '-', '=', '(', ')', '.', ',',
    )

    val EXTENDED: List<Char> =
        CORE + MATH_OPERATORS + BRACKETS + ADVANCED_MATH + GREEK + PUNCTUATION

    /** Recommended onboarding groups shown in the UI. */
    val GROUPS: List<CharGroup> = listOf(
        CharGroup("Quick start", QUICK_START),
        CharGroup("Uppercase", UPPERCASE),
        CharGroup("Lowercase", LOWERCASE),
        CharGroup("Digits", DIGITS),
        CharGroup("Operators", listOf('+', '-', '×', '÷', '=', '<', '>', '≠', '≤', '≥')),
        CharGroup("Brackets", BRACKETS),
        CharGroup("Punctuation", listOf('.', ',', ';', ':', '!', '?', '\'', '"')),
        CharGroup("Advanced math", listOf('∫', '∑', '√', '∞', '%', 'π', 'θ', 'α', 'β', '→')),
    )

    data class CharGroup(val title: String, val characters: List<Char>)
}
