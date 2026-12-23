package com.pebblify.youtube.ui.screens.player

import com.pebblify.youtube.data.local.PlayerPreferences
import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.data.notes.NoteKind
import com.pebblify.youtube.data.notes.NotesRepository
import com.pebblify.youtube.data.notes.toNoteSubject
import com.pebblify.youtube.utils.PerformanceDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The note attached to whatever video is playing.
 *
 * Held beside [VideoPlayerViewModel] rather than inside it — the view model is already at its size
 * ceiling, and a note has nothing to do with playback.
 */
internal class PlayerNotes(
    private val notesRepository: NotesRepository,
    playerPreferences: PlayerPreferences,
    private val scope: CoroutineScope,
) {
    val enabled: StateFlow<Boolean> =
        playerPreferences.effectiveVideoNotesEnabled
            .stateIn(scope, SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS), false)

    private val _note = MutableStateFlow<String?>(null)
    val note: StateFlow<String?> = _note.asStateFlow()

    private var job: Job? = null

    fun observe(videoId: String) {
        job?.cancel()
        _note.value = null
        if (videoId.isBlank()) return
        job =
            scope.launch(PerformanceDispatcher.diskIO) {
                notesRepository.observe(NoteKind.Video, videoId).collect { _note.value = it?.text }
            }
    }

    /** [video] is saved with the note when it is the one the note is about. */
    fun save(
        videoId: String,
        text: String,
        video: Video?,
    ) {
        if (videoId.isBlank()) return
        val subject = video?.takeIf { it.id == videoId && it.title.isNotBlank() }?.toNoteSubject()
        scope.launch(PerformanceDispatcher.diskIO) {
            notesRepository.save(NoteKind.Video, videoId, text, subject)
        }
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
