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

package com.studio4plus.homerplayer2.player

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.studio4plus.homerplayer2.audiobooks.AudiobookFileWithDuration
import com.studio4plus.homerplayer2.audiobooks.AudiobookPlaybackState
import com.studio4plus.homerplayer2.audiobooks.AudiobooksDao
import com.studio4plus.homerplayer2.player.ui.TapGuard
import com.studio4plus.homerplayer2.player.usecases.SpokenPhrases
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "en-rUS")
class SpokenPhrasesTests {

    private val chapters = listOf(Uri.parse("file:///1.mp3"), Uri.parse("file:///2.mp3"))
    private val phrases = SpokenPhrases(ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun `book in progress continues`() {
        val book = book(chapters[1], 0)
        assertEquals(
            "Stavi ascoltando: Pinocchio, parte 2 di 2. Tocca il tasto verde per continuare.",
            phrases.greeting(book, isBatteryLow = false))
        assertEquals("Continuo: Pinocchio, parte 2 di 2.", phrases.play(book))
    }

    @Test
    fun `new and finished books start from the beginning`() {
        assertEquals("Comincio: Pinocchio.", phrases.play(book(null, 0)))
        assertEquals("Comincio: Pinocchio.", phrases.play(book(chapters[0], 0)))
    }

    private fun inFile(name: String, progress: Float): Audiobook {
        val uri = Uri.parse("content://docs/tree/x/document/" + Uri.encode("primary:Audiolibri/Pinocchio/$name"))
        return book(uri, 60_000).copy(uris = listOf(chapters[0], uri), progress = progress)
    }

    @Test
    fun `chapter and percentage are spoken`() {
        assertEquals(
            "Stavi ascoltando: Pinocchio, capitolo 8, sei al 14 per cento. Tocca il tasto verde per continuare.",
            phrases.greeting(inFile("Capitolo 08.mp3", 0.145f), isBatteryLow = false))
        assertEquals("Continuo: Pinocchio, capitolo 10.", phrases.play(inFile("Capitolo 10.mp3", 0.5f)))
        assertEquals("Continuo: Pinocchio, parte 3.", phrases.play(inFile("Parte 3.mp3", 0.5f)))
    }

    @Test
    fun `percentage is grammatical and omitted when zero`() {
        fun greeting(progress: Float) =
            phrases.greeting(inFile("Capitolo 2.mp3", progress), isBatteryLow = false)
        assertTrue(greeting(0.085f).contains("sei all'8 per cento"))
        assertTrue(greeting(0.115f).contains("sei all'11 per cento"))
        assertTrue(greeting(0.855f).contains("sei all'85 per cento"))
        assertFalse(greeting(0.004f).contains("per cento"))
    }

    private fun stored(currentUri: Uri, vararg durations: Long?) = AudiobooksDao.AudiobookWithState(
        com.studio4plus.homerplayer2.audiobooks.Audiobook("id", "Pinocchio", "", null, Uri.EMPTY),
        AudiobookPlaybackState("id", false, currentUri, 60_000),
        chapters.zip(durations) { uri, duration -> AudiobookFileWithDuration("id", uri, duration) },
    ).toAudiobook()

    @Test
    fun `progress includes previous chapters`() {
        assertEquals(80, stored(chapters[1], 100_000L, 100_000L).progressPercent())
    }

    @Test
    fun `book whose current file is gone starts from the beginning`() {
        val book = stored(Uri.parse("file:///renamed.mp3"), 100_000L, 100_000L)
        assertEquals(0, book.progressPercent())
        assertEquals("Comincio: Pinocchio.", phrases.play(book))
    }

    @Test
    fun `unknown chapter duration doesn't crash`() {
        assertEquals(0, stored(chapters[1], null, 100_000L).progressPercent())
    }

    @Test
    fun `restarted book is announced`() {
        assertEquals("Ricomincio dall'inizio: Pinocchio.", phrases.restart(book(chapters[1], 0)))
    }

    @Test
    fun `progress is rounded down`() {
        val book = book(null, 0)
        assertEquals(0, book.progressPercent())
        assertEquals(37, book.copy(progress = 0.379f).progressPercent())
        assertEquals(99, book.copy(progress = 0.999f).progressPercent())
        assertEquals(100, book.copy(progress = 1.2f).progressPercent())
    }

    @Test
    fun `low battery is announced`() {
        assertEquals(
            "Fermato. Il segno è salvato. La batteria è quasi scarica. Metti il tablet in carica.",
            phrases.stopped(isBatteryLow = true))
    }

    @Test
    fun `taps are ignored for a second after screen change`() {
        var now = 5_000L
        val guard = TapGuard(now = { now })
        assertTrue(guard.isTapAllowed())
        guard.onScreenChanged()
        now += 999
        assertFalse(guard.isTapAllowed())
        now += 1
        assertTrue(guard.isTapAllowed())
    }

    private fun book(uri: Uri?, positionMs: Long) =
        Audiobook("id", "Pinocchio", uri, positionMs, isNew = false, uris = chapters, progress = 0f)
}
