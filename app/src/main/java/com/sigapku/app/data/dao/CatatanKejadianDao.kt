package com.sigapku.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sigapku.app.data.entity.CatatanKejadianEntity

// Menyediakan operasi cache lokal untuk catatan kejadian.
@Dao
interface CatatanKejadianDao {
    @Query("SELECT * FROM catatan_kejadian ORDER BY id DESC")
    suspend fun getAll(): List<CatatanKejadianEntity>

    @Query("SELECT * FROM catatan_kejadian WHERE id = :id")
    suspend fun getById(id: Long): CatatanKejadianEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<CatatanKejadianEntity>)

    @Query("DELETE FROM catatan_kejadian WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM catatan_kejadian")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(list: List<CatatanKejadianEntity>) {
        clearAll()
        insertAll(list)
    }
}
