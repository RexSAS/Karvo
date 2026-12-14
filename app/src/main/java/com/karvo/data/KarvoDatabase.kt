package com.karvo.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Lesson::class, Event::class, Rate::class, Racer::class, Discipline::class, Training::class, Attendance::class, TrainingVideo::class, Race::class, RaceResult::class], version = 6, exportSchema = true)
@TypeConverters(Converters::class)
abstract class KarvoDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao
    abstract fun eventDao(): EventDao
    abstract fun rateDao(): RateDao
    abstract fun racerDao(): RacerDao
    abstract fun trainingDao(): TrainingDao
    abstract fun raceDao(): RaceDao
}
