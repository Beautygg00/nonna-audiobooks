/*
 * MIT License
 *
 * Copyright (c) 2026 Marcin Simonides
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.studio4plus.homerplayer2.player.ui

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio4plus.homerplayer2.audiobooks.AudiobooksDao
import com.studio4plus.homerplayer2.battery.BatteryState
import com.studio4plus.homerplayer2.battery.BatteryStateProvider
import com.studio4plus.homerplayer2.player.Audiobook
import com.studio4plus.homerplayer2.player.PlaybackUiStateRepository
import com.studio4plus.homerplayer2.player.progressPercent
import com.studio4plus.homerplayer2.player.toAudiobook
import com.studio4plus.homerplayer2.player.usecases.SpokenPhrases
import com.studio4plus.homerplayer2.speech.SpeakResult
import com.studio4plus.homerplayer2.speech.Speaker
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.annotation.KoinViewModel
import timber.log.Timber

private const val LOW_BATTERY_LEVEL = 0.2f

// The speech engine is slow to start right after the tablet is turned on.
private val GREETING_INIT_TIMEOUT = 15.seconds

@KoinViewModel
class PlayerViewModel(
    private val playbackState: PlaybackState,
    audiobooksDao: AudiobooksDao,
    batteryStateProvider: BatteryStateProvider,
    private val playbackUiStateRepository: PlaybackUiStateRepository,
    private val speaker: Speaker,
    private val phrases: SpokenPhrases,
) : ViewModel(), DefaultLifecycleObserver {

    sealed interface ViewState {
        data object Initializing : ViewState
        data object NoBooks : ViewState
        data class ChooseBook(val title: String, val progressPercent: Int) : ViewState
        data class Playing(val title: String) : ViewState
    }

    private data class Library(val books: List<Audiobook>, val selectedIndex: Int) {
        val selected: Audiobook? = books.getOrNull(selectedIndex)
    }

    private val library: Flow<Library> = combine(
        audiobooksDao.getAll().map { books -> books.map { it.toAudiobook() } },
        playbackUiStateRepository.lastSelectedBookId(),
    ) { books, selectedId ->
        Library(books, books.indexOfFirst { it.id == selectedId }.coerceAtLeast(0))
    }

    private val mediaState: StateFlow<PlaybackState.MediaState> = playbackState.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlaybackState.MediaState.Initializing)

    // True from the tap on the play button until the player starts: the title is being spoken.
    private val isStarting = MutableStateFlow(false)

    val viewState: StateFlow<ViewState> = combine(
        library, mediaState, isStarting
    ) { library, mediaState, isStarting ->
        val book = library.selected
        when {
            mediaState is PlaybackState.MediaState.Initializing -> ViewState.Initializing
            book == null -> ViewState.NoBooks
            isStarting || mediaState is PlaybackState.MediaState.Playing ->
                ViewState.Playing(book.displayName)
            else -> ViewState.ChooseBook(book.displayName, book.progressPercent())
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ViewState.Initializing)

    private val batteryState: StateFlow<BatteryState?> = batteryStateProvider.batteryState
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val tapGuard = TapGuard(now = SystemClock::elapsedRealtime)
    private var speechJob: Job? = null

    init {
        mediaState
            .onEach { if (it is PlaybackState.MediaState.Playing) isStarting.value = false }
            .launchIn(viewModelScope)
        playbackState.events
            .onEach { event ->
                isStarting.value = false
                tapGuard.onScreenChanged()
                when (event) {
                    PlaybackState.Event.BookFinished -> say(phrases.finished())
                    PlaybackState.Event.PlaybackError -> say(phrases.unreadable())
                }
            }
            .launchIn(viewModelScope)
        viewModelScope.launch { speaker.warmUp() }
    }

    override fun onStart(owner: LifecycleOwner) {
        speechJob?.cancel()
        speechJob = viewModelScope.launch {
            var state = viewState.first { it !is ViewState.Initializing }
            if (state is ViewState.NoBooks) {
                // The first scan of the folder may still be running.
                state = withTimeoutOrNull(4.seconds) { viewState.first { it is ViewState.ChooseBook } }
                    ?: state
            }
            when (state) {
                is ViewState.NoBooks -> speak(phrases.noBooks())
                is ViewState.ChooseBook ->
                    library.first().selected?.let {
                        speak(phrases.greeting(it, isBatteryLow()), GREETING_INIT_TIMEOUT)
                    }
                else -> Unit
            }
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        // Don't cut off the title that is about to be followed by playback.
        if (!isStarting.value) silence()
    }

    override fun onCleared() {
        speaker.shutdown()
        playbackState.shutdown()
        super.onCleared()
    }

    fun onPlay() {
        if (!tapGuard.isTapAllowed() || viewState.value !is ViewState.ChooseBook) return
        tapGuard.onScreenChanged()
        isStarting.value = true
        silence()
        speechJob = viewModelScope.launch {
            val book = library.first().selected
            if (book == null) {
                isStarting.value = false
                return@launch
            }
            speak(phrases.play(book))
            Timber.i("Play ${book.displayName}, currentUri: ${book.currentUri}")
            playbackState.play(book)
        }
    }

    fun onStop() {
        if (!tapGuard.isTapAllowed()) return
        stopPlayback()
        say(phrases.stopped(isBatteryLow()))
    }

    fun onOtherBooks() {
        if (!tapGuard.isTapAllowed()) return
        stopPlayback()
        speechJob = viewModelScope.launch {
            library.first().selected?.let { speak(phrases.chooseBook(it)) }
        }
    }

    fun onSeekBack() {
        if (!tapGuard.isTapAllowed() || isStarting.value) return
        playbackState.seekBack()
    }

    /**
     * Plays the current book from its beginning. The old position is kept until playback starts, so
     * stopping while the message is being spoken undoes it.
     */
    fun onRestartBook() {
        if (isStarting.value || viewState.value !is ViewState.Playing) return
        silence()
        playbackState.stop()
        isStarting.value = true
        speechJob = viewModelScope.launch {
            val book = library.first().selected
            if (book == null) {
                isStarting.value = false
                return@launch
            }
            speak(phrases.restart(book))
            Timber.i("Restart ${book.displayName}")
            playbackState.play(book.copy(currentUri = null, currentPositionMs = 0))
        }
    }

    fun onPreviousBook() = changeBook(-1)

    fun onNextBook() = changeBook(1)

    private fun changeBook(offset: Int) {
        if (!tapGuard.isTapAllowed() || viewState.value !is ViewState.ChooseBook) return
        silence()
        speechJob = viewModelScope.launch {
            val library = library.first()
            if (library.books.isEmpty()) return@launch
            val book = library.books[(library.selectedIndex + offset).mod(library.books.size)]
            if (library.books.size == 1) {
                speak(phrases.onlyOneBook(book))
            } else {
                playbackUiStateRepository.updateLastSelectedBookId(book.id)
                speak(book.displayName)
            }
        }
    }

    private fun stopPlayback() {
        tapGuard.onScreenChanged()
        silence()
        isStarting.value = false
        playbackState.stop()
    }

    private fun silence() {
        speechJob?.cancel()
        speaker.stop()
    }

    private fun say(text: String) {
        silence()
        speechJob = viewModelScope.launch { speak(text) }
    }

    /** Never blocks for long: the app has to work even when speech doesn't. */
    private suspend fun speak(text: String, initTimeout: Duration = 2.seconds) {
        Timber.i("Say: $text")
        val result = withTimeoutOrNull(30.seconds) { speaker.speakAndWait(text, initTimeout) }
        if (result != SpeakResult.SUCCESS) Timber.w("Speech failed: $result")
    }

    private fun isBatteryLow(): Boolean =
        (batteryState.value as? BatteryState.Discharging)?.let { it.level <= LOW_BATTERY_LEVEL }
            ?: false
}
