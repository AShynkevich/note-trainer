package com.example.note_trainer.music

/** A note placed on the practice timeline, measured in 1/16-of-a-whole-note units. */
data class NoteStep(val startUnits: Int, val note: WrittenNote) {

    val lengthUnits: Int get() = note.duration.units

    val endUnits: Int get() = startUnits + lengthUnits
}
