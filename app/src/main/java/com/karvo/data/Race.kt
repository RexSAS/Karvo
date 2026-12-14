package com.karvo.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * A race (Races on the Athletes page). [discipline] is the name, like a session's. [circuit] groups the races whose
 * points add up into standings ("Grand Prix Lattebusche"); empty = on its own.
 */
@Entity(tableName = "races")
data class Race(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val name: String = "",
    val place: String = "",
    val discipline: String = "",
    @ColumnInfo(defaultValue = "") val circuit: String = "",
    @ColumnInfo(defaultValue = "") val notes: String = "",
)

/**
 * One racer's line in a race's official results (imported from its PDF): everyone, not only the user's athletes, who
 * are found by name. [status] is a [com.karvo.domain.RaceStatus] ordinal; [time] as printed ("1'03.34").
 */
@Entity(
    tableName = "race_results",
    foreignKeys = [ForeignKey(entity = Race::class, parentColumns = ["id"], childColumns = ["raceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("raceId")],
)
data class RaceResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val raceId: Long,
    val category: String,
    val position: Int? = null,
    val bib: Int? = null,
    val name: String,
    val year: Int? = null,
    val club: String = "",
    val time: String = "",
    val points: Int? = null,
    val status: Int = 0,
    val note: String = "",
)

/** A race row on the list: how many results it has. */
data class RaceSummary(val id: Long, val date: LocalDate, val name: String, val place: String, val discipline: String, val circuit: String, val results: Int)

/** A result with its race (an athlete's page, a circuit's standings). */
data class ResultWithRace(
    val raceId: Long,
    val date: LocalDate,
    val raceName: String,
    val place: String,
    val discipline: String,
    val circuit: String,
    val category: String,
    val position: Int?,
    val name: String,
    val year: Int?,
    val club: String,
    val time: String,
    val points: Int?,
    val status: Int,
)

@Dao
interface RaceDao {
    @Query(
        "SELECT r.id, r.date, r.name, r.place, r.discipline, r.circuit, (SELECT COUNT(*) FROM race_results x WHERE x.raceId = r.id) AS results " +
            "FROM races r ORDER BY r.date DESC, r.id DESC",
    )
    fun observeSummaries(): Flow<List<RaceSummary>>

    @Query(
        "SELECT r.id AS raceId, r.date, r.name AS raceName, r.place, r.discipline, r.circuit, x.category, x.position, x.name, x.year, x.club, x.time, x.points, x.status " +
            "FROM race_results x JOIN races r ON r.id = x.raceId ORDER BY r.date DESC, r.id DESC, x.id",
    )
    fun observeAllResults(): Flow<List<ResultWithRace>>

    /** Race names used before, most recent first (suggested when typing one). */
    @Query("SELECT name FROM races WHERE name != '' GROUP BY name ORDER BY MAX(date) DESC")
    fun observeNames(): Flow<List<String>>

    @Query("SELECT circuit FROM races WHERE circuit != '' GROUP BY circuit ORDER BY MAX(date) DESC")
    fun observeCircuits(): Flow<List<String>>

    @Query("SELECT * FROM races WHERE id = :id") suspend fun get(id: Long): Race?
    @Query("SELECT * FROM race_results WHERE raceId = :id ORDER BY id") suspend fun resultsOf(id: Long): List<RaceResult>

    @Insert suspend fun insert(race: Race): Long
    @Update suspend fun update(race: Race)
    @Insert suspend fun insertResults(rows: List<RaceResult>)
    @Query("DELETE FROM race_results WHERE raceId = :id") suspend fun clearResults(id: Long)
    @Query("DELETE FROM races WHERE id = :id") suspend fun delete(id: Long)

    // Mass edits from selecting races on the Races view (results go with their race: the foreign key cascades).
    @Query("DELETE FROM races WHERE id IN (:ids)") suspend fun deleteAll(ids: Collection<Long>)
    @Query("UPDATE races SET circuit = :circuit WHERE id IN (:ids)") suspend fun setCircuit(ids: Collection<Long>, circuit: String)
    @Query("UPDATE races SET place = :place WHERE id IN (:ids)") suspend fun setPlace(ids: Collection<Long>, place: String)
    @Query("UPDATE races SET discipline = :discipline WHERE id IN (:ids)") suspend fun setDiscipline(ids: Collection<Long>, discipline: String)

    /** Saves the race and replaces its results; its id (new or not). */
    @Transaction
    suspend fun save(race: Race, results: List<RaceResult>): Long {
        val id = if (race.id == 0L) insert(race) else race.id.also { update(race); clearResults(it) }
        insertResults(results.map { it.copy(id = 0, raceId = id) })
        return id
    }
}
