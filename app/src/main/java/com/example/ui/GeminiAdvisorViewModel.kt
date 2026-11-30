package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AdvisorClient
import com.example.ai.CityOpportunity
import com.example.ai.GeminiAdvisorRepository
import com.example.data.model.PlayerProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAdvisorVM"

sealed interface AdvisorResponseState {
    data object Idle : AdvisorResponseState
    data object Loading : AdvisorResponseState
    data class Streaming(val text: String) : AdvisorResponseState
    data class Success(val text: String) : AdvisorResponseState
    data class Error(val message: String) : AdvisorResponseState
}

sealed interface OpportunityState {
    data object Idle : OpportunityState
    data object Loading : OpportunityState
    data class Success(val opportunity: CityOpportunity) : OpportunityState
    data class Error(val message: String) : OpportunityState
}

class GeminiAdvisorViewModel(
    private val repository: AdvisorClient = GeminiAdvisorRepository(),
    private val onLogError: (String, Throwable?) -> Unit = { msg, err -> Log.e(TAG, msg, err) }
) : ViewModel() {

    private val _advisorState = MutableStateFlow<AdvisorResponseState>(AdvisorResponseState.Idle)
    val advisorState: StateFlow<AdvisorResponseState> = _advisorState.asStateFlow()

    private val _opportunityState = MutableStateFlow<OpportunityState>(OpportunityState.Idle)
    val opportunityState: StateFlow<OpportunityState> = _opportunityState.asStateFlow()

    fun askAdvisor(
        userPrompt: String,
        profile: PlayerProfile,
        attributes: CharacterAttributesUiState? = null
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) {
            _advisorState.value = AdvisorResponseState.Error("Enter a question or pick a prompt below.")
            return
        }

        val contextSummary = buildCharacterContext(profile, attributes)
        viewModelScope.launch {
            _advisorState.value = AdvisorResponseState.Loading
            val accumulatedText = StringBuilder()
            try {
                withTimeout(GeminiAdvisorRepository.AI_TIMEOUT_MS) {
                    repository.streamLifeAdvice(trimmed, contextSummary).collect { chunk ->
                        if (chunk.isNotEmpty()) {
                            accumulatedText.append(chunk)
                            _advisorState.value = AdvisorResponseState.Streaming(accumulatedText.toString())
                        }
                    }
                }
                if (accumulatedText.isNotBlank()) {
                    _advisorState.value = AdvisorResponseState.Success(accumulatedText.toString().trim())
                } else {
                    _advisorState.value = AdvisorResponseState.Error("Model returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                onLogError("Advisor streaming timed out", e)
                _advisorState.value = AdvisorResponseState.Error(
                    "Request timed out after 60 seconds. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onLogError("Advisor streaming failed", e)
                _advisorState.value = AdvisorResponseState.Error(
                    e.localizedMessage ?: "Unable to reach Life Advisor."
                )
            }
        }
    }

    fun generateOpportunity(
        profile: PlayerProfile,
        attributes: CharacterAttributesUiState? = null
    ) {
        val contextSummary = buildCharacterContext(profile, attributes)
        viewModelScope.launch {
            _opportunityState.value = OpportunityState.Loading
            try {
                val opportunity = withTimeout(GeminiAdvisorRepository.AI_TIMEOUT_MS) {
                    repository.generateCityOpportunity(contextSummary)
                }
                _opportunityState.value = OpportunityState.Success(opportunity)
            } catch (e: TimeoutCancellationException) {
                onLogError("Opportunity generation timed out", e)
                _opportunityState.value = OpportunityState.Error(
                    "Opportunity generation timed out after 60 seconds. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onLogError("Opportunity generation failed", e)
                _opportunityState.value = OpportunityState.Error(
                    e.localizedMessage ?: "Failed to generate city opportunity."
                )
            }
        }
    }

    fun markOpportunityAccepted() {
        val current = _opportunityState.value
        if (current is OpportunityState.Success && !current.opportunity.accepted) {
            _opportunityState.value = OpportunityState.Success(current.opportunity.copy(accepted = true))
        }
    }

    fun clearAdvice() {
        _advisorState.value = AdvisorResponseState.Idle
    }

    fun clearOpportunity() {
        _opportunityState.value = OpportunityState.Idle
    }

    companion object {
        fun buildCharacterContext(
            profile: PlayerProfile,
            attributes: CharacterAttributesUiState?
        ): String {
            val health = attributes?.takeIf { it.isPersisted }?.health ?: profile.health.toInt()
            val happiness = attributes?.takeIf { it.isPersisted }?.happiness ?: profile.happiness.toInt()
            val energy = attributes?.takeIf { it.isPersisted }?.energy ?: profile.energy.toInt()
            val mood = attributes?.takeIf { it.isPersisted }?.mood ?: profile.mood.toInt()
            return buildString {
                appendLine("Name: ${profile.characterName}, Age: ${profile.ageYears}, Day: ${profile.simDay}")
                appendLine("City: ${profile.currentCity}, ${profile.currentCountry}")
                appendLine("Occupation: ${profile.occupation}, Education: ${profile.educationLevel}")
                appendLine("Current Activity: ${profile.currentActivity}")
                appendLine("Stats: Health $health/100, Energy $energy/100, Mood $mood/100, Happiness $happiness/100, Social ${profile.socialStatus}/100")
                appendLine("Finances: Cash $${profile.cashBalance}, Bank $${profile.bankBalance}, Monthly Salary $${profile.monthlySalary}, Expenses $${profile.monthlyExpenses}")
                append("Skills: Coding ${profile.codingSkill}, Leadership ${profile.leadershipSkill}, Communication ${profile.communicationSkill}, Finance ${profile.financeSkill}, Medical ${profile.medicalSkill}")
            }
        }
    }
}
