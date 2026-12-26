package org.reelvault.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Title::class, WatchLog::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun titleDao(): TitleDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        // Keeps everything you already saved and adds the new columns and the history table.
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE titles ADD COLUMN seasonEpisodes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE titles ADD COLUMN posterPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE titles ADD COLUMN timesWatched INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE titles SET timesWatched = 1 WHERE status = 'COMPLETED'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS watch_log (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "titleId INTEGER NOT NULL, " +
                        "watchedAt INTEGER NOT NULL, " +
                        "label TEXT NOT NULL)"
                )
            }
        }

        // Adds the custom order. Existing titles start in the order they were added.
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE titles ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE titles SET sortOrder = id")
            }
        }

        // Adds hours played and platform for games.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE titles ADD COLUMN hoursPlayed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE titles ADD COLUMN platform TEXT NOT NULL DEFAULT ''")
            }
        }

        // Adds your own lists (tags) to each title.
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE titles ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "reelvault.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { instance = it }
            }
    }
}
