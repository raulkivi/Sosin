package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raulkivi.sosin.R

/** The dots and dashes of one letter; [startsWord] is set on the first letter of every word but the first. */
data class MorseLetter(val marks: String, val startsWord: Boolean)

/** Splits written Morse ("... --- / -") into letters. Anything but dots and dashes inside a letter is left out. */
fun morseLetters(morse: String): List<MorseLetter> =
    morse.split('/').flatMapIndexed { wordIndex, word ->
        word.split(' ')
            .map { letter -> letter.filter { it == '.' || it == '-' } }
            .filter { it.isNotEmpty() }
            .mapIndexed { letterIndex, marks -> MorseLetter(marks, startsWord = wordIndex > 0 && letterIndex == 0) }
    }

/**
 * Morse code drawn as solid dots and bars, which are easier to read than typed characters.
 * Letters stay whole when the row wraps. A screen reader gets the written code instead.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorseMarks(
    morse: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    markSize: Dp = 10.dp,
) {
    val description = stringResource(R.string.morse_marks_description, morse)
    val letters = remember(morse) { morseLetters(morse) }
    if (letters.isEmpty()) return // nothing to show yet, and nothing to read out
    FlowRow(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(markSize * 1.4f),
        verticalArrangement = Arrangement.spacedBy(markSize * 0.9f),
    ) {
        letters.forEach { letter ->
            Row(
                modifier = Modifier.padding(start = if (letter.startsWord) markSize * 1.6f else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(markSize / 2),
            ) {
                letter.marks.forEach { mark ->
                    Box(Modifier.size(width = if (mark == '-') markSize * 2.6f else markSize, height = markSize).background(color, CircleShape))
                }
            }
        }
    }
}
