package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsDao {
    @Query("SELECT * FROM classified_sms ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ClassifiedSmsEntity>>

    @Query("SELECT * FROM classified_sms ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<ClassifiedSmsEntity>

    @Query("SELECT id FROM classified_sms")
    suspend fun getAllIds(): List<Long>

    @Query("SELECT * FROM classified_sms WHERE id = :id")
    suspend fun getById(id: Long): ClassifiedSmsEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<ClassifiedSmsEntity>)

    @Upsert
    suspend fun upsert(item: ClassifiedSmsEntity)

    @Upsert
    suspend fun upsertAll(items: List<ClassifiedSmsEntity>)

    @Query("UPDATE classified_sms SET isCouponUsed = :used WHERE id = :id")
    suspend fun setCouponUsed(id: Long, used: Boolean)

    @Query("UPDATE classified_sms SET isRead = 1 WHERE senderAddress = :senderAddress AND isRead = 0")
    suspend fun markThreadAsRead(senderAddress: String)

    @Query("UPDATE classified_sms SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllAsRead(): Int

    @Query("UPDATE classified_sms SET category = :category, classificationSource = 'MANUAL', confidence = 1.0 WHERE id = :id")
    suspend fun updateCategoryManual(id: Long, category: String)

    @Query("UPDATE classified_sms SET category = :category, classificationSource = 'MANUAL', confidence = 1.0 WHERE senderAddress = :senderAddress")
    suspend fun updateSenderCategoryManual(senderAddress: String, category: String)

    @Query("DELETE FROM classified_sms WHERE id = :id")
    suspend fun deleteById(id: Long)
}
