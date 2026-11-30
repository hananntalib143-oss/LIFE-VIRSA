package com.example.data.repository

import com.example.data.local.Character
import com.example.data.local.CharacterAttributesDao
import com.example.data.local.CharacterAttributesEntity
import com.example.data.local.CharacterDao
import com.example.data.model.PlayerProfile
import kotlinx.coroutines.flow.Flow

class CharacterAttributesRepository(
    private val dao: CharacterAttributesDao,
    private val characterDao: CharacterDao? = null
) {
    fun observeAttributes(userId: String): Flow<CharacterAttributesEntity?> =
        dao.observeAttributes(userId)

    suspend fun getAttributesOnce(userId: String): CharacterAttributesEntity? =
        dao.getAttributesOnce(userId)

    suspend fun ensureInitialized(
        userId: String,
        characterName: String = "Citizen"
    ): CharacterAttributesEntity {
        val existing = dao.getAttributesOnce(userId)
        if (existing != null) return existing
        val initial = CharacterAttributesEntity(
            userId = userId,
            characterName = characterName.ifBlank { "Citizen" },
            health = 90,
            happiness = 82,
            energy = 88,
            mood = 84,
            socialStatus = 56,
            simDay = 1L,
            generalCondition = "Balanced",
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
        dao.upsertAttributes(initial)
        return initial
    }

    suspend fun syncFromProfile(profile: PlayerProfile): CharacterAttributesEntity {
        val health = profile.health.toInt().coerceIn(0, 100)
        val happiness = profile.happiness.toInt().coerceIn(0, 100)
        val energy = profile.energy.toInt().coerceIn(0, 100)
        val mood = profile.mood.toInt().coerceIn(0, 100)
        val social = profile.socialStatus.toInt().coerceIn(0, 100)
        val entity = CharacterAttributesEntity(
            userId = profile.userId,
            characterName = profile.characterName,
            health = health,
            happiness = happiness,
            energy = energy,
            mood = mood,
            socialStatus = social,
            simDay = profile.simDay,
            generalCondition = profile.generalCondition.ifBlank {
                deriveCondition(health, happiness, energy)
            },
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
        dao.upsertAttributes(entity)
        characterDao?.insertCharacter(
            Character(
                id = profile.userId,
                name = profile.characterName,
                age = profile.ageYears.toInt().coerceIn(0, 120),
                health = health,
                energy = energy,
                happiness = happiness,
                currentOccupation = profile.occupation
            )
        )
        return entity
    }

    suspend fun adjustAttributes(
        userId: String,
        healthDelta: Int = 0,
        happinessDelta: Int = 0,
        energyDelta: Int = 0,
        moodDelta: Int = 0,
        socialDelta: Int = 0
    ): CharacterAttributesEntity {
        val current = ensureInitialized(userId)
        val nextHealth = (current.health + healthDelta).coerceIn(0, 100)
        val nextHappiness = (current.happiness + happinessDelta).coerceIn(0, 100)
        val nextEnergy = (current.energy + energyDelta).coerceIn(0, 100)
        val nextMood = (current.mood + moodDelta).coerceIn(0, 100)
        val nextSocial = (current.socialStatus + socialDelta).coerceIn(0, 100)
        val updated = current.copy(
            health = nextHealth,
            happiness = nextHappiness,
            energy = nextEnergy,
            mood = nextMood,
            socialStatus = nextSocial,
            generalCondition = deriveCondition(nextHealth, nextHappiness, nextEnergy),
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
        dao.upsertAttributes(updated)
        characterDao?.updateStats(
            id = userId,
            health = nextHealth,
            energy = nextEnergy,
            happiness = nextHappiness
        )
        return updated
    }

    suspend fun setAttributes(
        userId: String,
        health: Int? = null,
        happiness: Int? = null,
        energy: Int? = null,
        mood: Int? = null,
        socialStatus: Int? = null
    ): CharacterAttributesEntity {
        val current = ensureInitialized(userId)
        val nextHealth = (health ?: current.health).coerceIn(0, 100)
        val nextHappiness = (happiness ?: current.happiness).coerceIn(0, 100)
        val nextEnergy = (energy ?: current.energy).coerceIn(0, 100)
        val nextMood = (mood ?: current.mood).coerceIn(0, 100)
        val nextSocial = (socialStatus ?: current.socialStatus).coerceIn(0, 100)
        val updated = current.copy(
            health = nextHealth,
            happiness = nextHappiness,
            energy = nextEnergy,
            mood = nextMood,
            socialStatus = nextSocial,
            generalCondition = deriveCondition(nextHealth, nextHappiness, nextEnergy),
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
        dao.upsertAttributes(updated)
        characterDao?.updateStats(
            id = userId,
            health = nextHealth,
            energy = nextEnergy,
            happiness = nextHappiness
        )
        return updated
    }

    suspend fun clearAttributes(userId: String) {
        dao.deleteByUserId(userId)
        characterDao?.deleteCharacterById(userId)
    }

    companion object {
        fun deriveCondition(health: Int, happiness: Int, energy: Int): String {
            val avg = (health + happiness + energy) / 3
            return when {
                health < 30 || energy < 20 -> "Needs Care"
                energy < 40 -> "Fatigued"
                avg >= 82 -> "Thriving"
                else -> "Balanced"
            }
        }
    }
}
