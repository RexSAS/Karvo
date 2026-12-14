package com.karvo.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** A training session with the racers (Racers page). [discipline] is the name, so it survives deleting the discipline. */
@Entity(tableName = "trainings")
data class Training(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val place: String = "",
    val discipline: String = "",
    val notes: String = "",
    /** Held and its attendance saved; until then it's programmed (or waiting to be confirmed) and doesn't count. */
    val confirmed: Boolean = false,
)

/** A racer who was at a training; absent racers have no row. */
@Entity(
    tableName = "training_racers",
    primaryKeys = ["trainingId", "racerId"],
    foreignKeys = [
        ForeignKey(entity = Training::class, parentColumns = ["id"], childColumns = ["trainingId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Racer::class, parentColumns = ["id"], childColumns = ["racerId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("racerId")],
)
data class Attendance(val trainingId: Long, val racerId: Long)

/**
 * A video of one racer at a session (their progress). The file is in the gallery, Movies/Karvo Racers/<name>/; this keeps
 * which session and racer it belongs to. Deleting the session or the racer drops the row, not the file.
 */
@Entity(
    tableName = "training_videos",
    foreignKeys = [
        ForeignKey(entity = Training::class, parentColumns = ["id"], childColumns = ["trainingId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Racer::class, parentColumns = ["id"], childColumns = ["racerId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("trainingId"), Index("racerId")],
)
data class TrainingVideo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainingId: Long,
    val racerId: Long,
    val uri: String,
    val takenAt: Long, // epoch millis
)

/** A racer's video with its session's day (the racer page). */
data class RacerVideo(val id: Long, val uri: String, val takenAt: Long, val date: LocalDate, val discipline: String = "")

/** A training row on the Racers page: how many racers were there. */
data class TrainingSummary(val id: Long, val date: LocalDate, val place: String, val discipline: String, val present: Int, val confirmed: Boolean = true)

@Dao
interface TrainingDao {
    @Query(
        "SELECT t.id, t.date, t.place, t.discipline, t.confirmed, (SELECT COUNT(*) FROM training_racers a WHERE a.trainingId = t.id) AS present " +
            "FROM trainings t ORDER BY t.date DESC, t.id DESC",
    )
    fun observeSummaries(): Flow<List<TrainingSummary>>

    /** The days of the sessions not confirmed yet (the evening reminder). */
    @Query("SELECT date FROM trainings WHERE confirmed = 0")
    fun observeUnconfirmedDates(): Flow<List<LocalDate>>

    /** Who was at which session, all of them (Statistics). */
    @Query("SELECT * FROM training_racers")
    fun observeAttendance(): Flow<List<Attendance>>

    /** Places used before, most recently used first. */
    @Query("SELECT place FROM trainings WHERE place != '' GROUP BY place ORDER BY MAX(date) DESC")
    fun observePlaces(): Flow<List<String>>

    @Query("SELECT * FROM trainings WHERE id = :id")
    suspend fun get(id: Long): Training?

    @Query("SELECT racerId FROM training_racers WHERE trainingId = :id")
    suspend fun presentIds(id: Long): List<Long>

    @Insert suspend fun insert(training: Training): Long
    @Update suspend fun update(training: Training)
    @Insert suspend fun insertAttendance(rows: List<Attendance>)

    @Query("SELECT * FROM training_videos WHERE trainingId = :trainingId ORDER BY takenAt")
    fun observeVideos(trainingId: Long): Flow<List<TrainingVideo>>

    @Query("SELECT v.id, v.uri, v.takenAt, t.date, t.discipline FROM training_videos v JOIN trainings t ON t.id = v.trainingId WHERE v.racerId = :racerId ORDER BY t.date DESC, v.takenAt DESC")
    fun observeRacerVideos(racerId: Long): Flow<List<RacerVideo>>

    @Insert suspend fun insertVideo(video: TrainingVideo): Long

    /** Every video's link (the PC's list); the files stay in the gallery. */
    @Query("SELECT * FROM training_videos ORDER BY takenAt DESC") fun observeAllVideos(): Flow<List<TrainingVideo>>
    @Query("SELECT * FROM training_videos WHERE id = :id") suspend fun getVideo(id: Long): TrainingVideo?

    @Query("SELECT * FROM training_videos WHERE racerId = :racerId") suspend fun videosOf(racerId: Long): List<TrainingVideo>

    @Query("UPDATE training_videos SET uri = :uri WHERE id = :id") suspend fun setVideoUri(id: Long, uri: String)

    @Query("DELETE FROM training_videos WHERE id = :id") suspend fun deleteVideo(id: Long)

    // Backups: everything of the Racers page at once, and replacing it all from a backup.
    @Query("SELECT * FROM racers") suspend fun allRacers(): List<Racer>
    @Query("SELECT * FROM disciplines") suspend fun allDisciplines(): List<Discipline>
    @Query("SELECT * FROM trainings") suspend fun allTrainings(): List<Training>
    @Query("SELECT * FROM training_racers") suspend fun allAttendance(): List<Attendance>
    @Query("SELECT * FROM training_videos") suspend fun allVideos(): List<TrainingVideo>
    @Insert suspend fun insertVideos(rows: List<TrainingVideo>)
    @Query("DELETE FROM training_videos") suspend fun clearVideos()
    @Query("DELETE FROM training_racers") suspend fun clearAttendanceAll()
    @Query("DELETE FROM trainings") suspend fun clearTrainings()
    @Query("DELETE FROM racers") suspend fun clearRacers()
    @Query("DELETE FROM disciplines") suspend fun clearDisciplines()
    @Query("SELECT * FROM races") suspend fun allRaces(): List<Race>
    @Query("SELECT * FROM race_results") suspend fun allRaceResults(): List<RaceResult>
    @Query("DELETE FROM race_results") suspend fun clearRaceResults()
    @Query("DELETE FROM races") suspend fun clearRaces()
    @Insert suspend fun insertRaces(rows: List<Race>)
    @Insert suspend fun insertRaceResults(rows: List<RaceResult>)
    @Insert suspend fun insertRacers(rows: List<Racer>)
    @Insert suspend fun insertDisciplines(rows: List<Discipline>)
    @Insert suspend fun insertTrainings(rows: List<Training>)

    @Insert suspend fun insertRacer(racer: Racer): Long

    /** Adds what a CSV import found missing ([com.karvo.domain.planRacersImport]); attendance matches racers by name. */
    @Transaction
    suspend fun importCsv(plan: com.karvo.domain.RacersCsv) {
        val ids = allRacers().associateTo(HashMap()) { it.name.trim().lowercase() to it.id }
        plan.racers.forEach { ids[it.name.trim().lowercase()] = insertRacer(it.copy(id = 0)) }
        insertDisciplines(plan.disciplines.map { Discipline(name = it) })
        plan.trainings.forEach { t ->
            val id = insert(Training(date = t.date, place = t.place, discipline = t.discipline, notes = t.notes, confirmed = t.confirmed))
            insertAttendance(t.present.mapNotNull { ids[it.trim().lowercase()] }.distinct().map { Attendance(id, it) })
        }
        plan.races.forEach { r ->
            val id = insertRace(r.race.copy(id = 0))
            insertRaceResults(r.results.map { it.copy(id = 0, raceId = id) })
        }
    }

    @Insert suspend fun insertRace(race: Race): Long

    @Transaction
    suspend fun snapshot(): com.karvo.data.backup.RacersData =
        com.karvo.data.backup.RacersData(allRacers(), allDisciplines(), allTrainings(), allAttendance(), allVideos(), allRaces(), allRaceResults())

    /** A restore: the Racers page becomes exactly the backup's, all or nothing. */
    @Transaction
    suspend fun replaceAll(d: com.karvo.data.backup.RacersData) {
        clearVideos(); clearAttendanceAll(); clearRaceResults(); clearRaces(); clearTrainings(); clearRacers(); clearDisciplines()
        insertRacers(d.racers); insertDisciplines(d.disciplines); insertTrainings(d.trainings); insertAttendance(d.attendance); insertVideos(d.videos)
        insertRaces(d.races); insertRaceResults(d.raceResults)
    }

    @Query("DELETE FROM training_racers WHERE trainingId = :id")
    suspend fun clearAttendance(id: Long)

    @Query("DELETE FROM trainings WHERE id = :id")
    suspend fun delete(id: Long)

    // Mass edits from selecting sessions on the Racers page.
    @Query("DELETE FROM trainings WHERE id IN (:ids)")
    suspend fun deleteAll(ids: Collection<Long>)

    @Query("UPDATE trainings SET discipline = :discipline WHERE id IN (:ids)")
    suspend fun setDiscipline(ids: Collection<Long>, discipline: String)

    @Query("UPDATE trainings SET place = :place WHERE id IN (:ids)")
    suspend fun setPlace(ids: Collection<Long>, place: String)

    @Query("SELECT * FROM training_racers WHERE trainingId IN (:ids)")
    suspend fun attendanceOf(ids: Collection<Long>): List<Attendance>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAttendanceKeeping(rows: List<Attendance>)

    @Query("DELETE FROM training_racers WHERE trainingId IN (:ids) AND racerId = :racerId")
    suspend fun markAbsent(ids: Collection<Long>, racerId: Long)

    /** In every training of [ids]: [present] racers were there, [absent] ones weren't; anyone else stays as they were. */
    @Transaction
    suspend fun setAttendance(ids: Collection<Long>, present: Collection<Long>, absent: Collection<Long>) {
        insertAttendanceKeeping(ids.flatMap { t -> present.map { Attendance(t, it) } })
        absent.forEach { markAbsent(ids, it) }
    }

    /** Saves the training and replaces who was present. */
    @Transaction
    suspend fun save(training: Training, present: Collection<Long>) {
        val id = if (training.id == 0L) insert(training) else training.id.also { update(training); clearAttendance(it) }
        insertAttendance(present.map { Attendance(id, it) })
    }
}
