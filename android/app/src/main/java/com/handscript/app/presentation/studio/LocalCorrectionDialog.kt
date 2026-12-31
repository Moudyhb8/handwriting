package com.handscript.app.presentation.studio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.handscript.app.ai.model.ExerciseSolution

private const val correctionLimit = 500
private val lineBreaks = Regex("""[\r\n\u000B\u000C\u0085\u2028\u2029]+""")

@Composable
internal fun LocalCorrectionDialog(
    item: ExerciseSolution,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    // The local parser already separates the identifier. Keep leading operands intact.
    val original = remember(item) { item.recognizedQuestion.replace(lineBreaks, " ").trim() }
    var question by remember(item) { mutableStateOf(original) }
    val invalid = question.length > correctionLimit || lineBreaks.containsMatchIn(question) ||
        question.any { it.isISOControl() }

    WorksheetDialog(
        title = tr("Aufgabe prüfen", "Review exercise"),
        cancel = onDismiss,
        confirm = {
            Button(
                onClick = { onConfirm(question.trim()) },
                enabled = !invalid && question.isNotBlank()
            ) { Text(tr("Neu berechnen", "Recalculate")) }
        }
    ) {
        Detail(tr("Seite ", "Page ") + item.sourcePage + " · " +
            tr("Aufgabe ", "Exercise ") + item.exerciseId)
        OutlinedTextField(
            value = question,
            onValueChange = { value ->
                // Retain one over-limit character so a long paste stays visibly invalid.
                question = value.take(maxOf(correctionLimit + 1, original.length))
            },
            modifier = Modifier.fillMaxWidth(),
            // singleLine would flatten pasted newlines before validation.
            maxLines = 3,
            isError = invalid,
            label = { Text(tr("Aufgabe ohne Nummer", "Exercise without number")) },
            supportingText = if (invalid || question.length >= correctionLimit - 50) {
                {
                    if (invalid) Text(tr("Gib eine Zeile mit höchstens 500 Zeichen ein.",
                        "Enter one line of up to 500 characters."))
                    else Text("${question.length} / $correctionLimit")
                }
            } else null
        )
        Detail(tr("Die App berechnet diese Aufgabe offline neu und speichert das Ergebnis als Kopie.",
            "The app recalculates this exercise offline and saves the result as a copy."))
    }
}
