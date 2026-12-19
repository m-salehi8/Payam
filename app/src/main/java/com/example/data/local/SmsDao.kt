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

    @Query("SELECT * FROM classified_sms WHERE body = :body AND timestamp BETWEEN :minTs AND :maxTs")
    suspend fun findByBodyAndTimeWindow(
        body: String,
        minTs: Long,
        maxTs: Long
    ): List<ClassifiedSmsEntity>

    @Query("SELECT * FROM classified_sms WHERE senderAddress IN (:addresses) AND isRead = 0 AND isOutgoing = 0 ORDER BY timestamp ASC")
    suspend fun getUnreadForAddresses(addresses: List<String>): List<ClassifiedSmsEntity>

    @Query("SELECT * FROM classified_sms WHERE isRead = 0 AND isOutgoing = 0 AND category != 'SPAM' ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentUnreadNonSpam(limit: Int = 20): List<ClassifiedSmsEntity>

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

    @Query("UPDATE classified_sms SET isRead = 1 WHERE senderAddress IN (:addresses) AND isRead = 0")
    suspend fun markThreadAsReadByAddresses(addresses: List<String>)

    @Query(
        """
        UPDATE classified_sms
        SET isRead = 0
        WHERE id = (
            SELECT id FROM classified_sms
            WHERE senderAddress IN (:addresses) AND isOutgoing = 0
            ORDER BY timestamp DESC
            LIMIT 1
        )
        """
    )
    suspend fun markLatestIncomingUnreadByAddresses(addresses: List<String>): Int

    @Query("UPDATE classified_sms SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllAsRead(): Int

    @Query("UPDATE classified_sms SET category = :category, classificationSource = 'MANUAL', confidence = 1.0 WHERE id = :id")
    suspend fun updateCategoryManual(id: Long, category: String)

    @Query("UPDATE classified_sms SET category = :category, classificationSource = 'MANUAL', confidence = 1.0 WHERE senderAddress = :senderAddress")
    suspend fun updateSenderCategoryManual(senderAddress: String, category: String)

    @Query("UPDATE classified_sms SET category = :category, classificationSource = 'MANUAL', confidence = 1.0 WHERE senderAddress IN (:addresses)")
    suspend fun updateSenderCategoryManualByAddresses(addresses: List<String>, category: String)

    @Query("DELETE FROM classified_sms WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM classified_sms WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}
