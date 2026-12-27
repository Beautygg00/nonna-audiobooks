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

package com.studio4plus.homerplayer2.player.usecases

import android.content.Context
import com.studio4plus.homerplayer2.R
import com.studio4plus.homerplayer2.player.Audiobook
import com.studio4plus.homerplayer2.player.progressPercent
import org.koin.core.annotation.Factory

private const val BOOK_START_THRESHOLD_MS = 15_000L

private val NAMED_CHAPTER = Regex("""\b(capitolo|parte)[\s_-]*0*(\d+)""", RegexOption.IGNORE_CASE)

fun Audiobook.isAtStart(): Boolean =
    currentUri == null ||
        currentUri !in uris ||
        (currentUri == uris.firstOrNull() && currentPositionMs < BOOK_START_THRESHOLD_MS)

/** Everything the app says aloud. */
@Factory
class SpokenPhrases(private val context: Context) {

    fun greeting(book: Audiobook, isBatteryLow: Boolean): String {
        val phrase =
            if (book.isAtStart()) {
                context.getString(R.string.voice_greeting_new, book.displayName)
            } else {
                val place = listOfNotNull(book.displayName, chapter(book), percent(book))
                context.getString(R.string.voice_greeting_continue, place.joinToString(", "))
            }
        return phrase.withBattery(isBatteryLow)
    }

    fun play(book: Audiobook): String {
        return if (book.isAtStart()) {
            context.getString(R.string.voice_play_new, book.displayName)
        } else {
            val place = listOfNotNull(book.displayName, chapter(book))
            context.getString(R.string.voice_play_continue, place.joinToString(", "))
        }
    }

    fun restart(book: Audiobook): String =
        context.getString(R.string.voice_restart, book.displayName)

    fun stopped(isBatteryLow: Boolean): String =
        context.getString(R.string.voice_stopped).withBattery(isBatteryLow)

    fun chooseBook(book: Audiobook): String =
        context.getString(R.string.voice_choose_book, book.displayName)

    fun onlyOneBook(book: Audiobook): String =
        context.getString(R.string.voice_only_one_book, book.displayName)

    fun finished(): String = context.getString(R.string.voice_finished)

    fun unreadable(): String = context.getString(R.string.voice_unreadable)

    fun noBooks(): String = context.getString(R.string.voice_no_books)

    /** The number in the file name, if it says what it is, otherwise the position of the file. */
    private fun chapter(book: Audiobook): String? {
        val index = book.uris.indexOf(book.currentUri)
        if (index < 0) return null
        val fileName = book.uris[index].lastPathSegment.orEmpty().substringAfterLast('/')
        val named = NAMED_CHAPTER.find(fileName)
        return when {
            named != null -> {
                val (kind, number) = named.destructured
                val phrase =
                    if (kind.equals("parte", ignoreCase = true)) R.string.voice_part
                    else R.string.voice_chapter
                context.getString(phrase, number)
            }
            book.uris.size > 1 ->
                context.getString(R.string.voice_part_of, index + 1, book.uris.size)
            else -> null
        }
    }

    private fun percent(book: Audiobook): String? {
        val percent = book.progressPercent()
        val phrase = when (percent) {
            0 -> return null
            // Numbers that start with a vowel.
            1, 8, 11, in 80..89 -> R.string.voice_percent_vowel
            else -> R.string.voice_percent
        }
        return context.getString(phrase, percent)
    }

    private fun String.withBattery(isLow: Boolean) =
        if (isLow) this + " " + context.getString(R.string.voice_battery_low) else this
}
