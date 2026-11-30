package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CachedPlaceEntity::class, CharacterAttributesEntity::class, Character::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun worldPlaceDao(): WorldPlaceDao
    abstract fun characterAttributesDao(): CharacterAttributesDao
    abstract fun characterDao(): CharacterDao

    companion object {
        const val DATABASE_NAME = "life_vista_world.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_attributes` (
                        `userId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `health` INTEGER NOT NULL,
                        `happiness` INTEGER NOT NULL,
                        `energy` INTEGER NOT NULL,
                        `mood` INTEGER NOT NULL,
                        `socialStatus` INTEGER NOT NULL,
                        `simDay` INTEGER NOT NULL,
                        `generalCondition` TEXT NOT NULL,
                        `lastUpdatedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `characters` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `health` INTEGER NOT NULL,
                        `energy` INTEGER NOT NULL,
                        `happiness` INTEGER NOT NULL,
                        `currentOccupation` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
