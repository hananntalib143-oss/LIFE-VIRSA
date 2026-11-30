package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CharacterAttributesDao
import com.example.data.local.CharacterAttributesEntity
import com.example.data.model.PlayerProfile
import com.example.data.repository.CharacterAttributesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CharacterAttributesUiState(
    val userId: String = "",
    val characterName: String = "",
    val health: Int = 90,
    val happiness: Int = 82,
    val energy: Int = 88,
    val mood: Int = 84,
    val socialStatus: Int = 56,
    val simDay: Long = 1L,
    val generalCondition: String = "Balanced",
    val isPersisted: Boolean = false
)

typealias CharacterUiState = CharacterAttributesUiState

enum class WellnessRoutine(
    val label: String,
    val healthDelta: Int,
    val happinessDelta: Int,
    val energyDelta: Int,
    val moodDelta: Int,
    val socialDelta: Int
) {
    BRISK_WALK("Brisk Walk", healthDelta = 8, happinessDelta = 5, energyDelta = -6, moodDelta = 6, socialDelta = 0),
    MINDFUL_BREAK("Unwind & Reflect", healthDelta = 2, happinessDelta = 10, energyDelta = 4, moodDelta = 8, socialDelta = 0),
    POWER_NAP("Power Nap", healthDelta = 4, happinessDelta = 3, energyDelta = 20, moodDelta = 4, socialDelta = 0),
    COMMUNITY_OUTREACH("Social Visit", healthDelta = 0, happinessDelta = 8, energyDelta = -5, moodDelta = 5, socialDelta = 6)
}

class CharacterViewModel(
    private val repository: CharacterAttributesRepository,
    val userId: String = DEFAULT_LOCAL_USER_ID
) : ViewModel() {

    constructor(
        characterDao: CharacterAttributesDao,
        userId: String = DEFAULT_LOCAL_USER_ID
    ) : this(
        repository = CharacterAttributesRepository(characterDao),
        userId = userId
    )

    val characterState: StateFlow<CharacterAttributesUiState> = repository.observeAttributes(userId)
        .map { entity ->
            if (entity == null) {
                CharacterAttributesUiState(userId = userId, isPersisted = false)
            } else {
                CharacterAttributesUiState(
                    userId = entity.userId,
                    characterName = entity.characterName,
                    health = entity.health,
                    happiness = entity.happiness,
                    energy = entity.energy,
                    mood = entity.mood,
                    socialStatus = entity.socialStatus,
                    simDay = entity.simDay,
                    generalCondition = entity.generalCondition,
                    isPersisted = true
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CharacterAttributesUiState(userId = userId, isPersisted = false)
        )

    val uiState: StateFlow<CharacterAttributesUiState>
        get() = characterState

    init {
        viewModelScope.launch {
            repository.ensureInitialized(userId)
        }
    }

    fun syncFromProfile(profile: PlayerProfile) {
        viewModelScope.launch {
            repository.syncFromProfile(profile)
        }
    }

    fun applyWellnessRoutine(
        routine: WellnessRoutine,
        onPersisted: ((CharacterAttributesEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val updated = repository.adjustAttributes(
                userId = userId,
                healthDelta = routine.healthDelta,
                happinessDelta = routine.happinessDelta,
                energyDelta = routine.energyDelta,
                moodDelta = routine.moodDelta,
                socialDelta = routine.socialDelta
            )
            onPersisted?.invoke(updated)
        }
    }

    fun adjustAttributes(
        healthDelta: Int = 0,
        happinessDelta: Int = 0,
        energyDelta: Int = 0,
        moodDelta: Int = 0,
        socialDelta: Int = 0,
        onPersisted: ((CharacterAttributesEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val updated = repository.adjustAttributes(
                userId = userId,
                healthDelta = healthDelta,
                happinessDelta = happinessDelta,
                energyDelta = energyDelta,
                moodDelta = moodDelta,
                socialDelta = socialDelta
            )
            onPersisted?.invoke(updated)
        }
    }

    fun setAttributes(
        health: Int? = null,
        happiness: Int? = null,
        energy: Int? = null,
        mood: Int? = null,
        socialStatus: Int? = null,
        onPersisted: ((CharacterAttributesEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val updated = repository.setAttributes(
                userId = userId,
                health = health,
                happiness = happiness,
                energy = energy,
                mood = mood,
                socialStatus = socialStatus
            )
            onPersisted?.invoke(updated)
        }
    }

    fun updateCharacterState(
        health: Int? = null,
        happiness: Int? = null,
        energy: Int? = null,
        mood: Int? = null,
        socialStatus: Int? = null
    ) = setAttributes(
        health = health,
        happiness = happiness,
        energy = energy,
        mood = mood,
        socialStatus = socialStatus
    )

    fun clearLocalAttributes() {
        viewModelScope.launch {
            repository.clearAttributes(userId)
        }
    }

    companion object {
        const val DEFAULT_LOCAL_USER_ID = "default_local"
    }
}
