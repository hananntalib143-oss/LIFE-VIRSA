package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "characters")
data class Character(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val health: Int,
    val energy: Int,
    val happiness: Int,
    val currentOccupation: String
)

@Dao
interface CharacterDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: Character)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(characters: List<Character>)

    @Query("SELECT * FROM characters WHERE id = :id LIMIT 1")
    fun observeCharacterById(id: String): Flow<Character?>

    @Query("SELECT * FROM characters ORDER BY name ASC")
    fun observeAllCharacters(): Flow<List<Character>>

    @Query("SELECT * FROM characters WHERE id = :id LIMIT 1")
    suspend fun getCharacterById(id: String): Character?

    @Update
    suspend fun updateCharacter(character: Character)

    @Query(
        """
        UPDATE characters
        SET health = :health,
            energy = :energy,
            happiness = :happiness
        WHERE id = :id
        """
    )
    suspend fun updateStats(id: String, health: Int, energy: Int, happiness: Int)

    @Query("UPDATE characters SET currentOccupation = :occupation WHERE id = :id")
    suspend fun updateOccupation(id: String, occupation: String)

    @Delete
    suspend fun deleteCharacter(character: Character)

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteCharacterById(id: String)
}
