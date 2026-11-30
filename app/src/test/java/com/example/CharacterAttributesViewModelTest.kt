package com.example

import com.example.data.local.Character
import com.example.data.local.CharacterAttributesDao
import com.example.data.local.CharacterAttributesEntity
import com.example.data.local.CharacterDao
import com.example.data.model.PlayerProfile
import com.example.data.repository.CharacterAttributesRepository
import com.example.ui.CharacterViewModel
import com.example.ui.WellnessRoutine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterAttributesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class InMemoryCharacterAttributesDao : CharacterAttributesDao {
        private val store = MutableStateFlow<Map<String, CharacterAttributesEntity>>(emptyMap())

        override fun observeAttributes(userId: String): Flow<CharacterAttributesEntity?> =
            store.map { it[userId] }

        override suspend fun getAttributesOnce(userId: String): CharacterAttributesEntity? =
            store.value[userId]

        override suspend fun upsertAttributes(attributes: CharacterAttributesEntity) {
            store.value = store.value.toMutableMap().apply {
                put(attributes.userId, attributes)
            }
        }

        override suspend fun updateCoreAttributes(
            userId: String,
            health: Int,
            happiness: Int,
            energy: Int,
            mood: Int,
            socialStatus: Int,
            generalCondition: String,
            lastUpdatedEpochMs: Long
        ) {
            val current = store.value[userId] ?: return
            upsertAttributes(
                current.copy(
                    health = health,
                    happiness = happiness,
                    energy = energy,
                    mood = mood,
                    socialStatus = socialStatus,
                    generalCondition = generalCondition,
                    lastUpdatedEpochMs = lastUpdatedEpochMs
                )
            )
        }

        override suspend fun deleteByUserId(userId: String) {
            store.value = store.value.toMutableMap().apply { remove(userId) }
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun attributesPersistAcrossViewModelSessionsAndClampWithinBounds() = runTest {
        val dao = InMemoryCharacterAttributesDao()
        val userId = "player_session_1"

        // Session 1: constructed directly with CharacterAttributesDao
        val vm1 = CharacterViewModel(characterDao = dao, userId = userId)
        val collector1 = launch { vm1.characterState.collect {} }
        advanceUntilIdle()

        assertTrue(vm1.characterState.value.isPersisted)
        assertEquals(90, vm1.characterState.value.health)
        assertEquals(82, vm1.characterState.value.happiness)
        assertEquals(88, vm1.characterState.value.energy)

        vm1.updateCharacterState(health = 120, happiness = 45, energy = -10)
        advanceUntilIdle()
        assertEquals(100, vm1.characterState.value.health)
        assertEquals(45, vm1.characterState.value.happiness)
        assertEquals(0, vm1.characterState.value.energy)
        assertEquals("Needs Care", vm1.characterState.value.generalCondition)

        vm1.applyWellnessRoutine(WellnessRoutine.POWER_NAP)
        advanceUntilIdle()
        assertEquals(100, vm1.characterState.value.health)
        assertEquals(48, vm1.characterState.value.happiness)
        assertEquals(20, vm1.characterState.value.energy)
        collector1.cancel()

        // Session 2: New Repository + New CharacterViewModel reading persisted DAO state
        val repo2 = CharacterAttributesRepository(dao)
        val vm2 = CharacterViewModel(repo2, userId)
        val collector2 = launch { vm2.characterState.collect {} }
        advanceUntilIdle()

        val restored = vm2.characterState.first { it.isPersisted }
        assertEquals(100, restored.health)
        assertEquals(48, restored.happiness)
        assertEquals(20, restored.energy)
        collector2.cancel()
    }

    @Test
    fun characterEntity_syncsAndUpdatesViaCharacterDao() = runTest {
        val attrDao = InMemoryCharacterAttributesDao()
        val charStore = MutableStateFlow<Map<String, Character>>(emptyMap())
        val charDao = object : CharacterDao {
            override suspend fun insertCharacter(character: Character) {
                charStore.value = charStore.value.toMutableMap().apply { put(character.id, character) }
            }
            override suspend fun insertAll(characters: List<Character>) {
                charStore.value = charStore.value.toMutableMap().apply { characters.forEach { put(it.id, it) } }
            }
            override fun observeCharacterById(id: String): Flow<Character?> = charStore.map { it[id] }
            override fun observeAllCharacters(): Flow<List<Character>> = charStore.map { it.values.toList() }
            override suspend fun getCharacterById(id: String): Character? = charStore.value[id]
            override suspend fun updateCharacter(character: Character) = insertCharacter(character)
            override suspend fun updateStats(id: String, health: Int, energy: Int, happiness: Int) {
                val existing = charStore.value[id] ?: return
                insertCharacter(existing.copy(health = health, energy = energy, happiness = happiness))
            }
            override suspend fun updateOccupation(id: String, occupation: String) {
                val existing = charStore.value[id] ?: return
                insertCharacter(existing.copy(currentOccupation = occupation))
            }
            override suspend fun deleteCharacter(character: Character) {
                deleteCharacterById(character.id)
            }
            override suspend fun deleteCharacterById(id: String) {
                charStore.value = charStore.value.toMutableMap().apply { remove(id) }
            }
        }

        val repo = CharacterAttributesRepository(attrDao, charDao)
        repo.syncFromProfile(
            PlayerProfile(
                userId = "uid_char_1",
                characterName = "Tariq Mahmood",
                ageYears = 25L,
                health = 92L,
                energy = 80L,
                happiness = 86L,
                occupation = "Systems Engineer"
            )
        )

        val saved = charDao.getCharacterById("uid_char_1")!!
        assertEquals("Tariq Mahmood", saved.name)
        assertEquals(25, saved.age)
        assertEquals("Systems Engineer", saved.currentOccupation)

        repo.adjustAttributes("uid_char_1", healthDelta = 4, energyDelta = -10, happinessDelta = 5)
        val updated = charDao.getCharacterById("uid_char_1")!!
        assertEquals(96, updated.health)
        assertEquals(70, updated.energy)
        assertEquals(91, updated.happiness)

        charDao.updateOccupation("uid_char_1", "Principal Architect")
        assertEquals("Principal Architect", charDao.getCharacterById("uid_char_1")!!.currentOccupation)

        repo.clearAttributes("uid_char_1")
        assertEquals(null, charDao.getCharacterById("uid_char_1"))
    }
}
