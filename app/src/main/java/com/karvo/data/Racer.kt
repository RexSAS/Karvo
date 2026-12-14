package com.karvo.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** A racer in the user's squad (Racers page). */
@Entity(tableName = "racers")
data class Racer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val birthYear: Int? = null,
    val notes: String = "",
    /** The user's own group this athlete is in ("Under 14", "Masters"…); empty = none. */
    @ColumnInfo(defaultValue = "") val section: String = "",
)

/** A race discipline the user trains (Slalom, Giant slalom, …), listed on the Squad page. */
@Entity(tableName = "disciplines")
data class Discipline(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

const val MAX_RACER_NAME = 40

@Dao
interface RacerDao {
    @Query("SELECT * FROM racers ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Racer>>

    @Upsert
    suspend fun save(racer: Racer)

    /** Setup's mass edit: puts the selected athletes in [section] ("" = none). */
    @Query("UPDATE racers SET section = :section WHERE id IN (:ids)")
    suspend fun setSection(ids: Collection<Long>, section: String)

    @Query("DELETE FROM racers WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM disciplines ORDER BY id")
    fun observeDisciplines(): Flow<List<Discipline>>

    @Upsert
    suspend fun saveDiscipline(discipline: Discipline)

    @Query("DELETE FROM disciplines WHERE id = :id")
    suspend fun deleteDiscipline(id: Long)
}
