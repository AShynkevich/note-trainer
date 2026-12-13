package com.example.note_trainer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * True when the resolved UI language is Russian. Used only for strings that live in the music layer
 * (solfège names, note-value names), where a resource lookup per enum entry would be noise.
 */
@Composable
fun isRussianUi(): Boolean = LocalConfiguration.current.locales[0].language == "ru"
