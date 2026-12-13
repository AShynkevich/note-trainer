package com.example.note_trainer.debug

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.note_trainer.music.Saxophone
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.staff.StaffView
import com.example.note_trainer.ui.theme.NotetrainerTheme
import com.example.note_trainer.ui.theme.StaffInk
import com.example.note_trainer.ui.theme.StaffPaper

/**
 * Debug-only: every written note of the saxophone range with its staff rendering, so ledger lines,
 * accidental placement and stem directions can be inspected on a device.
 *
 * Launch with: adb shell am start -n com.example.note_trainer/.debug.StaffGalleryActivity
 */
class StaffGalleryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotetrainerTheme {
                Gallery()
            }
        }
    }
}

@Composable
private fun Gallery() {
    val context = LocalContext.current
    val notes = (Saxophone.WRITTEN_LOW_MIDI..Saxophone.WRITTEN_HIGH_MIDI)
        .map { WrittenNote.of(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StaffPaper)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { (context as? Activity)?.finish() }) {
                Text("← Закрыть")
            }
            Text(
                text = "Все ноты диапазона (debug)",
                style = MaterialTheme.typography.titleSmall,
                color = StaffInk,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(notes) { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${note.label}  ${note.solfegeLabel}  s${note.staffStep}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StaffInk,
                        modifier = Modifier.width(120.dp),
                    )
                    StaffView(
                        note = note,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp),
                    )
                }
            }
        }
    }
}
