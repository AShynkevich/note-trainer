package com.example.note_trainer.ui.settings

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.note_trainer.R
import java.util.Locale

/** A label with a switch on the trailing edge. */
@Composable
internal fun ToggleRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

/**
 * Per-app language switch. Uses the framework `LocaleManager` (API 33+), which persists the choice
 * and recreates the activity with the new configuration.
 */
@Composable
internal fun LanguageSection() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        LanguageSectionApi33()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun LanguageSectionApi33() {
    val context = LocalContext.current
    val localeManager = remember(context) { context.getSystemService(LocaleManager::class.java) }
    val current = localeManager.applicationLocales

    val followsSystem = current.isEmpty
    val language = if (followsSystem) null else current[0].language

    Section(stringResource(R.string.label_language)) {
        ChipRow {
            FilterChip(
                selected = followsSystem,
                onClick = { localeManager.applicationLocales = LocaleList.getEmptyLocaleList() },
                label = { Text(stringResource(R.string.language_system)) },
            )
            FilterChip(
                selected = language == "en",
                onClick = { localeManager.applicationLocales = LocaleList(Locale.ENGLISH) },
                label = { Text(stringResource(R.string.language_english)) },
            )
            FilterChip(
                selected = language == "ru",
                onClick = {
                    localeManager.applicationLocales = LocaleList(Locale.forLanguageTag("ru"))
                },
                label = { Text(stringResource(R.string.language_russian)) },
            )
        }
    }
}
