package com.karvo.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TrainingDaoTest {
    private lateinit var db: KarvoDatabase
    private lateinit var dao: TrainingDao

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, KarvoDatabase::class.java).allowMainThreadQueries().build()
        dao = db.trainingDao()
    }

    @After fun tearDown() = db.close()

    @Test fun editingReplacesWhoWasThereAndDeletingARacerDropsTheirAttendance() = runTest {
        listOf("Anna", "Bea", "Carlo").forEach { db.racerDao().save(Racer(name = it)) }
        val (anna, bea, carlo) = db.racerDao().observeAll().first().map { it.id }

        dao.save(Training(date = LocalDate.of(2026, 12, 9), place = "Cervinia", discipline = "Slalom"), listOf(anna, bea))
        val t = dao.observeSummaries().first().single()
        assertEquals(2, t.present)

        dao.save(dao.get(t.id)!!.copy(place = "Pila"), listOf(bea, carlo))
        assertEquals(setOf(bea, carlo), dao.presentIds(t.id).toSet())
        assertEquals("Pila", dao.get(t.id)!!.place)

        db.racerDao().delete(carlo)
        assertEquals(1, dao.observeSummaries().first().single().present)

        dao.save(Training(date = LocalDate.of(2026, 12, 10)), listOf(anna, bea))
        assertEquals(mapOf(anna to 1, bea to 2), dao.observeAttendance().first().groupingBy { it.racerId }.eachCount())

        // Programmed: not confirmed until saved on its day; only those days get the evening reminder.
        dao.save(Training(date = LocalDate.of(2026, 12, 20)), emptyList())
        dao.save(Training(date = LocalDate.of(2026, 12, 11), confirmed = true), listOf(anna))
        assertEquals(true, LocalDate.of(2026, 12, 20) in dao.observeUnconfirmedDates().first())
        assertEquals(false, LocalDate.of(2026, 12, 11) in dao.observeUnconfirmedDates().first())
        assertEquals(true, dao.observeSummaries().first().first { it.date == LocalDate.of(2026, 12, 11) }.confirmed)

        // A backup's copy, restored over a changed page, gives back exactly what was saved.
        val saved = dao.snapshot()
        db.racerDao().save(Racer(name = "Dario"))
        dao.deleteAll(saved.trainings.map { it.id })
        dao.replaceAll(com.karvo.data.backup.racersFromJson(com.karvo.data.backup.racersToJson(saved)))
        val back = dao.snapshot()
        assertEquals(saved.racers, back.racers)
        assertEquals(saved.trainings.toSet(), back.trainings.toSet())
        assertEquals(saved.attendance.toSet(), back.attendance.toSet())

        // A renamed racer's videos get their new place.
        val t5 = dao.observeSummaries().first().first().id
        val v = dao.insertVideo(com.karvo.data.TrainingVideo(trainingId = t5, racerId = anna, uri = "file:///Movies/Karvo%20Racers/Anna/a.mp4", takenAt = 1))
        dao.setVideoUri(v, "file:///Movies/Karvo%20Racers/Annie/a.mp4")
        assertEquals(listOf("file:///Movies/Karvo%20Racers/Annie/a.mp4"), dao.videosOf(anna).map { it.uri })
    }

    @Test fun massEditsTouchOnlyTheSelectedSessionsAndMarkedRacers() = runTest {
        listOf("Anna", "Bea", "Carlo").forEach { db.racerDao().save(Racer(name = it)) }
        val (anna, bea, carlo) = db.racerDao().observeAll().first().map { it.id }
        listOf(9, 10, 11).forEach { d -> dao.save(Training(date = LocalDate.of(2026, 12, d), place = "Pila"), listOf(anna, carlo)) }
        val (t11, t10, t9) = dao.observeSummaries().first().map { it.id }

        dao.setAttendance(listOf(t9, t10), present = listOf(bea), absent = listOf(anna))
        assertEquals(setOf(bea, carlo), dao.presentIds(t9).toSet()) // Carlo left as he was
        assertEquals(setOf(anna, carlo), dao.presentIds(t11).toSet()) // not selected

        dao.setPlace(listOf(t9, t10), "Cervinia")
        dao.setDiscipline(listOf(t10), "Slalom")
        assertEquals(listOf("Pila", "Cervinia", "Cervinia"), listOf(t11, t10, t9).map { dao.get(it)!!.place })
        assertEquals("Slalom", dao.get(t10)!!.discipline)

        dao.deleteAll(listOf(t9, t10))
        assertEquals(listOf(t11), dao.observeSummaries().first().map { it.id })
    }
}
