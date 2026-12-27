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

package com.studio4plus.homerplayer2.audiobookfolders

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScannerRulesTests {

    @Test
    fun `chapters are in numeric order`() {
        val names = listOf("Capitolo 10.mp3", "Capitolo 2.mp3", "capitolo 1.mp3", "Capitolo 02b.mp3")
        assertEquals(
            listOf("capitolo 1.mp3", "Capitolo 2.mp3", "Capitolo 02b.mp3", "Capitolo 10.mp3"),
            names.sortedWith(NaturalOrder)
        )
    }

    @Test
    fun `numbers of any length don't crash`() {
        val long = "1".repeat(40)
        assertEquals(listOf("9", long), listOf(long, "9").sortedWith(NaturalOrder))
    }

    @Test
    fun `folders are ordered before chapters`() {
        val names = listOf("CD 10/1.mp3", "CD 2/11.mp3", "CD 2/3.mp3")
        assertEquals(
            listOf("CD 2/3.mp3", "CD 2/11.mp3", "CD 10/1.mp3"), names.sortedWith(NaturalOrder))
    }

    @Test
    fun `only audio files are chapters`() {
        assertTrue(isAudioFile("01.mp3", "audio/mpeg"))
        assertTrue(isAudioFile("Libro.M4B", "application/octet-stream"))
        assertTrue(isAudioFile("01.wma", "audio/x-ms-wma"))
        assertFalse(isAudioFile("copertina.jpg", "image/jpeg"))
        assertFalse(isAudioFile("lista.m3u", "audio/x-mpegurl"))
        assertFalse(isAudioFile("._01.mp3", "audio/mpeg"))
        assertFalse(isAudioFile("note", null))
    }
}
