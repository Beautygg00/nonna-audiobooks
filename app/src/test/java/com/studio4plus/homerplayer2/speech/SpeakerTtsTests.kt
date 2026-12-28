package com.studio4plus.homerplayer2.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, shadows = [FakeTextToSpeech::class])
class SpeakerTtsTests {

    private val speaker =
        SpeakerTts(ApplicationProvider.getApplicationContext()) { Locale.ITALY }

    @Before
    fun setup() {
        FakeTextToSpeech.reset()
    }

    @Test
    fun `reuses the connection while it works`() = runBlocking {
        assertEquals(SpeakResult.SUCCESS, speaker.speakAndWait("Pinocchio", 5.seconds))
        assertEquals(SpeakResult.SUCCESS, speaker.speakAndWait("Piccole donne", 5.seconds))
        assertEquals(1, FakeTextToSpeech.instances.size)
    }

    @Test
    fun `reconnects and says the text when the system has killed the speech engine`() =
        runBlocking {
            assertEquals(SpeakResult.SUCCESS, speaker.speakAndWait("Pinocchio", 5.seconds))
            FakeTextToSpeech.instances.single().isConnected = false

            assertEquals(SpeakResult.SUCCESS, speaker.speakAndWait("Piccole donne", 5.seconds))
            assertEquals(listOf("Pinocchio", "Piccole donne"), FakeTextToSpeech.spoken)
        }

    @Test
    fun `gives up after one reconnection`() = runBlocking {
        FakeTextToSpeech.connectNew = false

        assertEquals(SpeakResult.ERROR_SAY, speaker.speakAndWait("Pinocchio", 5.seconds))
        assertEquals(2, FakeTextToSpeech.instances.size)
    }
}

/** A speech engine whose connection can break, like when the system kills its process. */
@Implements(TextToSpeech::class)
class FakeTextToSpeech {
    @Volatile var isConnected = connectNew
    private var listener: UtteranceProgressListener? = null

    @Implementation
    fun __constructor__(context: Context, onInit: TextToSpeech.OnInitListener) {
        instances.add(this)
        callback { onInit.onInit(TextToSpeech.SUCCESS) }
    }

    // Keeps the real class from looking for an engine.
    @Implementation fun initTts(): Int = TextToSpeech.SUCCESS

    @Implementation
    fun setOnUtteranceProgressListener(listener: UtteranceProgressListener): Int {
        this.listener = listener
        return TextToSpeech.SUCCESS
    }

    @Implementation
    fun setLanguage(locale: Locale): Int = TextToSpeech.LANG_COUNTRY_AVAILABLE

    @Implementation
    fun speak(text: CharSequence, queueMode: Int, params: Bundle?, utteranceId: String): Int {
        if (!isConnected) return TextToSpeech.ERROR
        spoken.add(text.toString())
        callback { listener?.onDone(utteranceId) }
        return TextToSpeech.SUCCESS
    }

    @Implementation fun stop(): Int = TextToSpeech.SUCCESS

    @Implementation fun shutdown() = Unit

    private fun callback(action: () -> Unit) {
        thread {
            Thread.sleep(50)
            action()
        }
    }

    companion object {
        val instances = mutableListOf<FakeTextToSpeech>()
        val spoken = mutableListOf<String>()
        var connectNew = true

        fun reset() {
            instances.clear()
            spoken.clear()
            connectNew = true
        }
    }
}
