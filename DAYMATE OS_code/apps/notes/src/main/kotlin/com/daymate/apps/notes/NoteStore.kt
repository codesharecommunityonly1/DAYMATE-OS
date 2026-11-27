package com.daymate.apps.notes

/** Local note model. Storage is supplied by the future platform layer. */
data class Note(
    val id: String,
    val title: String,
    val body: String,
    val updatedAtMillis: Long,
) {
    init {
        require(id.isNotBlank()) { "note id must not be blank" }
        require(title.length <= MAX_TITLE_LENGTH) { "note title is too long" }
        require(body.length <= MAX_BODY_LENGTH) { "note body is too long" }
    }

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_BODY_LENGTH = 20_000
    }
}

class NoteStore {
    private val notes = LinkedHashMap<String, Note>()

    fun save(note: Note): Boolean {
        if (notes.containsKey(note.id)) return false
        notes[note.id] = note
        return true
    }

    fun find(id: String): Note? = notes[id]

    fun all(): List<Note> = notes.values.toList()
}
