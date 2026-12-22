package com.sigapku.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sigapku.app.data.entity.PeringatanEntity
import com.sigapku.app.data.entity.TasSiagaEntity

@Dao
interface PeringatanDao {
    @Query("SELECT * FROM peringatan_darurat ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<PeringatanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PeringatanEntity>)

    @Query("DELETE FROM peringatan_darurat")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(items: List<PeringatanEntity>) {
        clearAll()
        insertAll(items)
    }
}

@Dao
interface TasSiagaDao {
    @Query("SELECT * FROM tas_siaga_items ORDER BY isCustom ASC, kategori ASC, nama ASC")
    suspend fun getAll(): List<TasSiagaEntity>

    @Query("SELECT * FROM tas_siaga_items WHERE itemKey = :key LIMIT 1")
    suspend fun getByKey(key: String): TasSiagaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TasSiagaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TasSiagaEntity>)

    @Query("UPDATE tas_siaga_items SET dicentang = 0, updatedAt = :timestamp")
    suspend fun uncheckAll(timestamp: Long)

    @Query("DELETE FROM tas_siaga_items WHERE itemKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM tas_siaga_items")
    suspend fun clearAll()

    @Query("DELETE FROM tas_siaga_items")
    fun clearAllBlocking()

    @Transaction
    suspend fun replaceAll(items: List<TasSiagaEntity>) {
        clearAll()
        upsertAll(items)
    }
}
