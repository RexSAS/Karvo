package com.karvo.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** 2.1: lessons gain a nullable paid date; existing lessons become unpaid. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE lessons ADD COLUMN paidOn INTEGER")
    }
}

/** 3.2: day notes (one per day). */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `day_notes` (`date` INTEGER NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`date`))")
    }
}

/** 3.2: several events per day replace the one-note-per-day table of the 3.2 test builds; notes become events. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` INTEGER NOT NULL, `text` TEXT NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_events_date` ON `events` (`date`)")
        db.execSQL("INSERT INTO events (date, text) SELECT date, text FROM day_notes ORDER BY date")
        db.execSQL("DROP TABLE day_notes")
    }
}

/** 3.8: several hourly rates; each lesson may name its rate (null = the default). */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `rates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `cents` INTEGER NOT NULL, `color` INTEGER NOT NULL, `isDefault` INTEGER NOT NULL)")
        db.execSQL("ALTER TABLE lessons ADD COLUMN rateId INTEGER")
    }
}

/** Racers page: the racers in the user's squad, the disciplines they train, and the trainings with who was there. */
fun migration5To6(defaultDisciplines: List<String>) = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `racers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `birthYear` INTEGER, `notes` TEXT NOT NULL, `section` TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE IF NOT EXISTS `disciplines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `trainings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` INTEGER NOT NULL, `place` TEXT NOT NULL, `discipline` TEXT NOT NULL, `notes` TEXT NOT NULL, `confirmed` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `training_racers` (`trainingId` INTEGER NOT NULL, `racerId` INTEGER NOT NULL, PRIMARY KEY(`trainingId`, `racerId`), FOREIGN KEY(`trainingId`) REFERENCES `trainings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`racerId`) REFERENCES `racers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_training_racers_racerId` ON `training_racers` (`racerId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `training_videos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trainingId` INTEGER NOT NULL, `racerId` INTEGER NOT NULL, `uri` TEXT NOT NULL, `takenAt` INTEGER NOT NULL, FOREIGN KEY(`trainingId`) REFERENCES `trainings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`racerId`) REFERENCES `racers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_training_videos_trainingId` ON `training_videos` (`trainingId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_training_videos_racerId` ON `training_videos` (`racerId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `races` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` INTEGER NOT NULL, `name` TEXT NOT NULL, `place` TEXT NOT NULL, `discipline` TEXT NOT NULL, `circuit` TEXT NOT NULL DEFAULT '', `notes` TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE IF NOT EXISTS `race_results` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `raceId` INTEGER NOT NULL, `category` TEXT NOT NULL, `position` INTEGER, `bib` INTEGER, `name` TEXT NOT NULL, `year` INTEGER, `club` TEXT NOT NULL, `time` TEXT NOT NULL, `points` INTEGER, `status` INTEGER NOT NULL, `note` TEXT NOT NULL, FOREIGN KEY(`raceId`) REFERENCES `races`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_race_results_raceId` ON `race_results` (`raceId`)")
        seedDisciplines(db, defaultDisciplines)
    }
}

/** The disciplines a new squad starts with (editable and deletable): on upgrade above, and when a new install creates the database. */
fun seedDisciplines(db: SupportSQLiteDatabase, names: List<String>) {
    names.forEach { db.execSQL("INSERT INTO disciplines (name) VALUES (?)", arrayOf(it)) }
}
