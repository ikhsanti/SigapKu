package com.sigapku.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sigapku.app.data.dao.CatatanKejadianDao
import com.sigapku.app.data.dao.PeringatanDao
import com.sigapku.app.data.dao.TasSiagaDao
import com.sigapku.app.data.entity.CatatanKejadianEntity
import com.sigapku.app.data.entity.PeringatanEntity
import com.sigapku.app.data.entity.TasSiagaEntity

// Menyediakan database Room aplikasi untuk Catatan Kejadian, Peringatan Darurat, dan Smart Tas Siaga.
@Database(
    entities = [
        CatatanKejadianEntity::class,
        PeringatanEntity::class,
        TasSiagaEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catatanKejadianDao(): CatatanKejadianDao
    abstract fun peringatanDao(): PeringatanDao
    abstract fun tasSiagaDao(): TasSiagaDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE catatan_kejadian ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0",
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
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `peringatan_darurat` (
                        `id` INTEGER NOT NULL,
                        `judul` TEXT NOT NULL,
                        `deskripsi` TEXT NOT NULL,
                        `tingkat` TEXT NOT NULL,
                        `wilayah` TEXT NOT NULL,
                        `sumber` TEXT NOT NULL,
                        `langkahAman` TEXT NOT NULL,
                        `latitude` REAL,
                        `longitude` REAL,
                        `createdAt` TEXT NOT NULL,
                        `isFromBmkg` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tas_siaga_items` (
                        `itemKey` TEXT NOT NULL,
                        `nama` TEXT NOT NULL,
                        `keterangan` TEXT NOT NULL,
                        `kategori` TEXT NOT NULL,
                        `dicentang` INTEGER NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `tanggalKedaluwarsa` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`itemKey`)
                    )
                    """.trimIndent(),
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
                    "app_database",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
