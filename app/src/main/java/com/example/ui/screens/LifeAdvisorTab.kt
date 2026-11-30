package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.CityOpportunity
import com.example.data.model.PlayerProfile
import com.example.ui.AdvisorResponseState
import com.example.ui.OpportunityState
import com.example.ui.theme.DangerRed
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.SignatureTeal
import com.example.ui.theme.SuccessGreen

@Composable
fun LifeAdvisorTab(
    profile: PlayerProfile,
    advisorState: AdvisorResponseState,
    opportunityState: OpportunityState,
    onAskAdvisor: (String) -> Unit,
    onGenerateOpportunity: () -> Unit,
    onAcceptOpportunity: (CityOpportunity) -> Unit,
    onClearAdvice: () -> Unit
) {
    var promptInput by rememberSaveable { mutableStateOf("") }
    val quickPrompts = listOf(
        "What career move fits my current skills?",
        "Build a 3-day skill growth plan in ${profile.currentCity}.",
        "How should I improve my work-life balance and energy?",
        "How can I prepare financially for my next promotion?"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = PremiumGold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Life & Career Advisor", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Tailored guidance for ${profile.characterName} in ${profile.currentCity}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts.forEachIndexed { idx, starter ->
                            AssistChip(
                                onClick = {
                                    promptInput = starter
                                    onAskAdvisor(starter)
                                },
                                label = {
                                    Text(
                                        when (idx) {
                                            0 -> "Career Next Step"
                                            1 -> "3-Day Skill Plan"
                                            2 -> "Energy & Balance"
                                            else -> "Financial Growth"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("advisor_quick_prompt_$idx")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text("Ask about your career, skills, or city strategy") },
                        placeholder = { Text("e.g., How can I qualify for a Senior role in ${profile.currentCity}?") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("advisor_prompt_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onAskAdvisor(promptInput) },
                            enabled = advisorState !is AdvisorResponseState.Loading &&
                                advisorState !is AdvisorResponseState.Streaming,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("advisor_submit_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (advisorState is AdvisorResponseState.Loading ||
                                    advisorState is AdvisorResponseState.Streaming
                                ) {
                                    "Thinking..."
                                } else {
                                    "Ask Advisor"
                                }
                            )
                        }
                        if (advisorState !is AdvisorResponseState.Idle) {
                            OutlinedButton(
                                onClick = onClearAdvice,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("advisor_clear_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        if (advisorState !is AdvisorResponseState.Idle) {
            item {
                AdvisorResponseCard(
                    state = advisorState,
                    onRetry = {
                        val query = promptInput.ifBlank { quickPrompts.first() }
                        onAskAdvisor(query)
                    }
                )
            }
        }

        item {
            OpportunityGeneratorCard(
                cityName = profile.currentCity,
                state = opportunityState,
                onGenerate = onGenerateOpportunity,
                onAccept = onAcceptOpportunity
            )
        }
    }
}

@Composable
private fun AdvisorResponseCard(
    state: AdvisorResponseState,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .testTag("advisor_response_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            when (state) {
                is AdvisorResponseState.Error -> DangerRed
                is AdvisorResponseState.Streaming,
                is AdvisorResponseState.Success -> SignatureTeal.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (state) {
                AdvisorResponseState.Idle -> Unit
                AdvisorResponseState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = SignatureTeal, strokeWidth = 2.5.dp)
                        Text("Consulting LIFE VISTA Advisor...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is AdvisorResponseState.Streaming -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Advisor Guidance", style = MaterialTheme.typography.titleMedium, color = SignatureTeal)
                        Text("Streaming", style = MaterialTheme.typography.labelSmall, color = PremiumGold)
                    }
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = SignatureTeal
                    )
                    Text(state.text, style = MaterialTheme.typography.bodyMedium)
                }
                is AdvisorResponseState.Success -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                        Text("Advisor Guidance", style = MaterialTheme.typography.titleMedium, color = SignatureTeal)
                    }
                    Text(state.text, style = MaterialTheme.typography.bodyMedium)
                }
                is AdvisorResponseState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(20.dp))
                        Text("Advisor Unavailable", style = MaterialTheme.typography.titleMedium, color = DangerRed)
                    }
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            }
        }
    }
}

@Composable
private fun OpportunityGeneratorCard(
    cityName: String,
    state: OpportunityState,
    onGenerate: () -> Unit,
    onAccept: (CityOpportunity) -> Unit
) {
    Card(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = SignatureTeal,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily City Opportunity", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Discover a structured activity tailored to $cityName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onGenerate,
                enabled = state !is OpportunityState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("generate_opportunity_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (state is OpportunityState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating Opportunity...")
                } else {
                    Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate City Opportunity")
                }
            }

            when (state) {
                OpportunityState.Idle, OpportunityState.Loading -> Unit
                is OpportunityState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DangerRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Generation Error", style = MaterialTheme.typography.labelLarge, color = DangerRed)
                            Text(state.message, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is OpportunityState.Success -> {
                    val opp = state.opportunity
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("opportunity_result_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = opp.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = PremiumGold.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = opp.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PremiumGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(opp.summary, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Action: ${opp.suggestedAction}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SignatureTeal
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                DeltaChip("Health", opp.healthDelta)
                                DeltaChip("Happiness", opp.happinessDelta)
                                DeltaChip("Energy", opp.energyDelta)
                            }
                            Button(
                                onClick = { onAccept(opp) },
                                enabled = !opp.accepted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("accept_opportunity_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (opp.accepted) "Opportunity Completed" else "Accept Opportunity")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaChip(label: String, delta: Int) {
    val sign = if (delta >= 0) "+$delta" else "$delta"
    val tone = when {
        delta > 0 -> SuccessGreen
        delta < 0 -> DangerRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tone.copy(alpha = 0.14f)
    ) {
        Text(
            text = "$label $sign",
            style = MaterialTheme.typography.labelMedium,
            color = tone,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
