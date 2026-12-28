package com.waveskein.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** A text field that gets only a string puts the caret before it. */
fun String.withCaretAtEnd() = TextFieldValue(this, TextRange(length))
