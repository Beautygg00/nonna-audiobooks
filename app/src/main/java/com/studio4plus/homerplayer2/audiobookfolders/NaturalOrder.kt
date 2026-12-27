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

/**
 * Orders names the way people number chapters: "Capitolo 2" comes before "Capitolo 10".
 */
object NaturalOrder : Comparator<String> {

    private val chunks = Regex("\\d+|\\D+")

    override fun compare(a: String, b: String): Int {
        val chunksA = chunks.findAll(a).map { it.value }.toList()
        val chunksB = chunks.findAll(b).map { it.value }.toList()
        for (i in 0 until minOf(chunksA.size, chunksB.size)) {
            val result = compareChunks(chunksA[i], chunksB[i])
            if (result != 0) return result
        }
        val bySize = chunksA.size.compareTo(chunksB.size)
        return if (bySize != 0) bySize else a.compareTo(b)
    }

    private fun compareChunks(a: String, b: String): Int =
        if (a[0].isDigit() && b[0].isDigit()) {
            val numberA = a.trimStart('0')
            val numberB = b.trimStart('0')
            // Compare as text to support numbers of any length.
            if (numberA.length != numberB.length) numberA.length.compareTo(numberB.length)
            else numberA.compareTo(numberB)
        } else {
            a.compareTo(b, ignoreCase = true)
        }
}
