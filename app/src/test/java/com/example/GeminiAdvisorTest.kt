package com.example

import com.example.ai.AdvisorClient
import com.example.ai.CityOpportunity
import com.example.data.model.PlayerProfile
import com.example.ui.AdvisorResponseState
import com.example.ui.CharacterAttributesUiState
import com.example.ui.GeminiAdvisorViewModel
import com.example.ui.OpportunityState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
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
class GeminiAdvisorTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleProfile = PlayerProfile(
        userId = "uid_ai_test",
        characterName = "Zainab Malik",
        ageYears = 24L,
        currentCity = "Islamabad",
        currentCountry = "Pakistan",
        occupation = "Junior Software Engineer",
        educationLevel = "Bachelor's in CS",
        codingSkill = 72L,
        communicationSkill = 65L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun askAdvisor_streamsChunksToSuccessState() = runTest {
        val fakeClient = object : AdvisorClient {
            override fun streamLifeAdvice(userPrompt: String, characterContext: String): Flow<String> = flow {
                emit("Focus on architecture ")
                emit("and mentorship in Islamabad.")
            }

            override suspend fun generateCityOpportunity(characterContext: String): CityOpportunity {
                error("Unused")
            }
        }
        val vm = GeminiAdvisorViewModel(repository = fakeClient, onLogError = { _, _ -> })

        vm.askAdvisor("What should I learn next?", sampleProfile)
        advanceUntilIdle()

        val state = vm.advisorState.value
        assertTrue(state is AdvisorResponseState.Success)
        assertEquals(
            "Focus on architecture and mentorship in Islamabad.",
            (state as AdvisorResponseState.Success).text
        )
    }

    @Test
    fun askAdvisor_rejectsBlankPromptAndSurfacesClientErrors() = runTest {
        val failingClient = object : AdvisorClient {
            override fun streamLifeAdvice(userPrompt: String, characterContext: String): Flow<String> = flow {
                throw IllegalStateException("App Check attestation rejected (403)")
            }

            override suspend fun generateCityOpportunity(characterContext: String): CityOpportunity {
                throw IllegalStateException("Network unavailable")
            }
        }
        val logs = mutableListOf<String>()
        val vm = GeminiAdvisorViewModel(
            repository = failingClient,
            onLogError = { msg, _ -> logs.add(msg) }
        )

        vm.askAdvisor("   ", sampleProfile)
        assertTrue(vm.advisorState.value is AdvisorResponseState.Error)

        vm.askAdvisor("How do I grow?", sampleProfile)
        advanceUntilIdle()
        val errorState = vm.advisorState.value
        assertTrue(errorState is AdvisorResponseState.Error)
        assertEquals("App Check attestation rejected (403)", (errorState as AdvisorResponseState.Error).message)
        assertTrue(logs.isNotEmpty())
    }

    @Test
    fun generateOpportunity_populatesSuccessAndMarksAccepted() = runTest {
        val expected = CityOpportunity(
            title = "Tech Meetup at Blue Area",
            summary = "Connect with engineers and product leads across Islamabad.",
            category = "Career",
            suggestedAction = "Present your latest project notes.",
            healthDelta = 2,
            happinessDelta = 8,
            energyDelta = -5
        )
        val fakeClient = object : AdvisorClient {
            override fun streamLifeAdvice(userPrompt: String, characterContext: String): Flow<String> = flow {}
            override suspend fun generateCityOpportunity(characterContext: String): CityOpportunity = expected
        }
        val vm = GeminiAdvisorViewModel(repository = fakeClient, onLogError = { _, _ -> })

        vm.generateOpportunity(
            sampleProfile,
            CharacterAttributesUiState(userId = "uid_ai_test", health = 95, happiness = 88, energy = 77, isPersisted = true)
        )
        advanceUntilIdle()

        val state = vm.opportunityState.value
        assertTrue(state is OpportunityState.Success)
        assertEquals("Tech Meetup at Blue Area", (state as OpportunityState.Success).opportunity.title)
        assertEquals(false, state.opportunity.accepted)

        vm.markOpportunityAccepted()
        val acceptedState = vm.opportunityState.value as OpportunityState.Success
        assertTrue(acceptedState.opportunity.accepted)
    }

    @Test
    fun buildCharacterContext_usesPersistedAttributesWhenAvailable() {
        val context = GeminiAdvisorViewModel.buildCharacterContext(
            profile = sampleProfile,
            attributes = CharacterAttributesUiState(
                userId = "uid_ai_test",
                health = 99,
                happiness = 91,
                energy = 64,
                mood = 87,
                isPersisted = true
            )
        )
        assertTrue(context.contains("Islamabad"))
        assertTrue(context.contains("Health 99/100"))
        assertTrue(context.contains("Energy 64/100"))
        assertTrue(context.contains("Happiness 91/100"))
    }
}
