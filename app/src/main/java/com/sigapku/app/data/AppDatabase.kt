package com.sigapku.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sigapku.app.data.dao.CatatanKejadianDao
import com.sigapku.app.data.entity.CatatanKejadianEntity

// Menyediakan database Room aplikasi dan akses ke DAO catatan kejadian.
@Database(
    entities = [CatatanKejadianEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catatanKejadianDao(): CatatanKejadianDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE catatan_kejadian ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS catatan_kejadian")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `catatan_kejadian` (
                        `id` INTEGER NOT NULL,
                        `judul` TEXT NOT NULL,
                        `kategori` TEXT NOT NULL,
                        `tingkatBahaya` TEXT NOT NULL,
                        `lokasi` TEXT NOT NULL,
                        `deskripsi` TEXT NOT NULL,
                        `createAt` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
