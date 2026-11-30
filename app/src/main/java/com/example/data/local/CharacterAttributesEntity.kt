package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "character_attributes")
data class CharacterAttributesEntity(
    @PrimaryKey val userId: String,
    val characterName: String,
    val health: Int,
    val happiness: Int,
    val energy: Int,
    val mood: Int,
    val socialStatus: Int,
    val simDay: Long,
    val generalCondition: String,
    val lastUpdatedEpochMs: Long
)

@Dao
interface CharacterAttributesDao {
    @Query("SELECT * FROM character_attributes WHERE userId = :userId LIMIT 1")
    fun observeAttributes(userId: String): Flow<CharacterAttributesEntity?>

    @Query("SELECT * FROM character_attributes WHERE userId = :userId LIMIT 1")
    suspend fun getAttributesOnce(userId: String): CharacterAttributesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttributes(attributes: CharacterAttributesEntity)

    @Query(
        """
        UPDATE character_attributes
        SET health = :health,
            happiness = :happiness,
            energy = :energy,
            mood = :mood,
            socialStatus = :socialStatus,
            generalCondition = :generalCondition,
            lastUpdatedEpochMs = :lastUpdatedEpochMs
        WHERE userId = :userId
        """
    )
    suspend fun updateCoreAttributes(
        userId: String,
        health: Int,
        happiness: Int,
        energy: Int,
        mood: Int,
        socialStatus: Int,
        generalCondition: String,
        lastUpdatedEpochMs: Long
    )

    @Query("DELETE FROM character_attributes WHERE userId = :userId")
    suspend fun deleteByUserId(userId: String)
}
