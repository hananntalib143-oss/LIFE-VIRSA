package com.example.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class CityOpportunity(
    val title: String,
    val summary: String,
    val category: String,
    val suggestedAction: String,
    val healthDelta: Int,
    val happinessDelta: Int,
    val energyDelta: Int,
    val accepted: Boolean = false
)

interface AdvisorClient {
    fun streamLifeAdvice(userPrompt: String, characterContext: String): Flow<String>
    suspend fun generateCityOpportunity(characterContext: String): CityOpportunity
}

class GeminiAdvisorRepository : AdvisorClient {

    private val advisorModel by lazy {
        Firebase.ai.generativeModel(modelName = GEMINI_MODEL_NAME)
    }

    private val opportunitySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Concise title for the local opportunity"),
                "summary" to Schema.string(description = "1-2 sentence description tailored to the character's city and situation"),
                "category" to Schema.enumeration(
                    values = listOf("Career", "Education", "Civic", "Wellness", "Entrepreneurship"),
                    description = "Opportunity domain"
                ),
                "suggestedAction" to Schema.string(description = "Concrete next step the character can take today"),
                "healthDelta" to Schema.integer(description = "Health change from -10 to 15"),
                "happinessDelta" to Schema.integer(description = "Happiness change from -5 to 15"),
                "energyDelta" to Schema.integer(description = "Energy change from -15 to 15")
            )
        )
    }

    private val opportunityModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = opportunitySchema
            }
        )
    }

    override fun streamLifeAdvice(userPrompt: String, characterContext: String): Flow<String> {
        val fullPrompt = buildString {
            appendLine("You are the LIFE VISTA Life & Career Advisor, giving practical, grounded guidance for a citizen inside the LIFE VISTA life simulation.")
            appendLine("Keep your response concise (3-5 clear bullet points or short paragraphs), specific to the citizen's city, skills, occupation, and current condition.")
            appendLine("Do not invent real-world external credentials or claim real-world accreditation.")
            appendLine()
            appendLine("Citizen Profile:")
            appendLine(characterContext)
            appendLine()
            appendLine("Question:")
            appendLine(userPrompt.trim())
        }
        return advisorModel.generateContentStream(fullPrompt).map { chunk ->
            chunk.text.orEmpty()
        }
    }

    override suspend fun generateCityOpportunity(characterContext: String): CityOpportunity {
        val prompt = buildString {
            appendLine("Generate one realistic daily opportunity in the citizen's current city for the LIFE VISTA simulation.")
            appendLine("Tailor it to their city, skills, career track, and current health/energy/happiness levels.")
            appendLine("Use moderate, balanced deltas for healthDelta (-10..15), happinessDelta (-5..15), and energyDelta (-15..15).")
            appendLine()
            appendLine("Citizen Profile:")
            appendLine(characterContext)
        }
        val response = withTimeout(AI_TIMEOUT_MS) {
            opportunityModel.generateContent(prompt)
        }
        val jsonString = response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Model returned an empty response.")
        return parseOpportunityJson(jsonString)
    }

    companion object {
        const val GEMINI_MODEL_NAME = "gemini-3.8-flash"
        const val AI_TIMEOUT_MS = 60_000L

        fun parseOpportunityJson(jsonString: String): CityOpportunity {
            val json = JSONObject(jsonString)
            val title = json.getString("title").trim()
            val summary = json.getString("summary").trim()
            val category = json.optString("category", "Career").ifBlank { "Career" }.trim()
            val suggestedAction = json.getString("suggestedAction").trim()
            if (title.isEmpty() || summary.isEmpty() || suggestedAction.isEmpty()) {
                throw IllegalStateException("Opportunity response was missing required fields.")
            }
            val healthDelta = json.optInt("healthDelta", 0).coerceIn(-10, 15)
            val happinessDelta = json.optInt("happinessDelta", 5).coerceIn(-5, 15)
            val energyDelta = json.optInt("energyDelta", -5).coerceIn(-15, 15)
            return CityOpportunity(
                title = title,
                summary = summary,
                category = category,
                suggestedAction = suggestedAction,
                healthDelta = healthDelta,
                happinessDelta = happinessDelta,
                energyDelta = energyDelta
            )
        }
    }
}
