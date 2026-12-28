package app.recha

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.recha.exercise.Exercise
import app.recha.exercise.Track
import app.recha.lesson.AndroidStore
import app.recha.lesson.AppViewModel
import app.recha.lesson.EndScreen
import app.recha.lesson.LessonEvent
import app.recha.lesson.Progress
import app.recha.lesson.SettingsScreen
import app.recha.lesson.Statistics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StatisticsTest {
    private class Recorder : Statistics {
        val switches = mutableListOf<Boolean>()
        val events = mutableListOf<LessonEvent>()
        override fun turn(on: Boolean) { switches += on }
        override fun send(event: LessonEvent) { events += event }
    }

    private val progress = Progress(AndroidStore(ApplicationProvider.getApplicationContext<Context>()))
    private val recorder = Recorder()
    private fun model() = AppViewModel(progress, statistics = recorder) { FakePlayer() }

    private fun AppViewModel.finish() {
        repeat(100) { if (screen !is EndScreen) next() }
        check(screen is EndScreen)
    }

    private fun both(kind: String, track: Track?, stage: Int?) = listOf(LessonEvent(false, kind, track, stage), LessonEvent(true, kind, track, stage))

    @Test fun `si segnalano solo inizio, fine e tipo di lezione`() {
        val model = model()
        model.startLesson()
        model.finish()
        assertEquals(both("lezione", Track.MAIN, 1), recorder.events)

        recorder.events.clear()
        model.startPractice(Exercise.LICK, 1)
        model.finish()
        assertEquals(both("esercizio", Track.GUITAR, null), recorder.events)

        recorder.events.clear()
        model.startPractice(Exercise.NUMBER, 1)
        model.goHome()
        assertEquals(listOf(LessonEvent(false, "esercizio", Track.MAIN, Exercise.NUMBER.stage)), recorder.events)

        recorder.events.clear()
        model.startTest()
        model.finish()
        assertEquals(both("test", null, 1), recorder.events)

        recorder.events.clear()
        progress.acquireFromTest(Exercise.path)
        progress.pathFinished = true
        model.startLesson()
        model.finish()
        assertEquals(both("sessione", null, null), recorder.events)
    }

    @Test fun `la scelta resta anche dopo aver azzerato`() {
        val model = model()
        assertEquals(listOf(true), recorder.switches)
        model.openSettings()
        model.setStatistics(false)
        assertEquals(false, (model.screen as SettingsScreen).statistics)
        model.reset()
        model()
        assertEquals(listOf(true, false, false), recorder.switches)
    }

    @Test fun `dove non si raccolgono non c'e l'interruttore`() {
        val model = AppViewModel(progress) { FakePlayer() }
        model.openSettings()
        assertNull((model.screen as SettingsScreen).statistics)
    }
}
