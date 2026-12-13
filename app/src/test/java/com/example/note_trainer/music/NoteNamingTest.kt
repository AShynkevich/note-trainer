package com.example.note_trainer.music

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteNamingTest {

    @Test
    fun `english solfege keeps scientific octave numbers`() {
        assertEquals("re5", WrittenNote.of(74).solfegeLabel(russian = false))
        assertEquals("si3", WrittenNote.of(59).solfegeLabel(russian = false))
        assertEquals("sol4", WrittenNote.of(67).solfegeLabel(russian = false))
    }

    @Test
    fun `russian solfege names the octave instead of appending a number`() {
        // D5 is "ре второй октавы" — scientific octave 5 is Russian octave 2.
        assertEquals("рэ 2-й окт.", WrittenNote.of(74).solfegeLabel(russian = true))
        assertEquals("до 1-й окт.", WrittenNote.of(60).solfegeLabel(russian = true))
        assertEquals("фа 3-й окт.", WrittenNote.of(89).solfegeLabel(russian = true))
        assertEquals("си малой окт.", WrittenNote.of(59).solfegeLabel(russian = true))
    }

    @Test
    fun `letter label and staff step stay scientific`() {
        // The drawn position must not change with the display language.
        val note = WrittenNote.of(74)
        assertEquals("D5", note.label)
        assertEquals(6, note.staffStep) // fourth line from the bottom
    }
}
