package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FamilyMember
import com.example.data.model.PlayerProfile
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.SignatureTeal
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyTreeScreen(
    profile: PlayerProfile,
    family: List<FamilyMember>,
    onInteractMember: (FamilyMember, String) -> Unit,
    onAddDescendant: (String) -> Unit
) {
    var selectedMember by remember { mutableStateOf<FamilyMember?>(null) }
    var showAddDescendantDialog by remember { mutableStateOf(false) }
    var childNameInput by remember { mutableStateOf("") }

    val grandparents = family.filter { it.generationLevel <= -2L }
    val parents = family.filter { it.generationLevel == -1L }
    val peers = family.filter { it.generationLevel == 0L }
    val children = family.filter { it.generationLevel >= 1L }

    val avgBond = if (family.isEmpty()) 80 else family.map { it.relationshipScore }.average().toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // FAMILY OVERVIEW & HOUSEHOLD FINANCE
        item {
            Card(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountTree, contentDescription = null, tint = PremiumGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Family & Generational Legacy", style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Household Net", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$${profile.bankBalance + profile.cashBalance}", style = MaterialTheme.typography.titleLarge, color = SuccessGreen)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Family Harmony", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$avgBond%", style = MaterialTheme.typography.titleLarge, color = SignatureTeal)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddDescendantDialog = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("add_descendant_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Expand Next Generation (Add Child / Heir)")
                    }
                }
            }
        }

        // INTERACTIVE VISUAL GENERATIONAL TREE
        item {
            Card(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Interactive Family Tree", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tap any relative to inspect history & connect.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    if (grandparents.isNotEmpty()) {
                        GenerationLabel("Grandparents (Generation -2)")
                        TreeNodeRow(members = grandparents, onSelect = { selectedMember = it })
                        GenerationConnectorLine()
                    }
                    if (parents.isNotEmpty()) {
                        GenerationLabel("Parents (Generation -1)")
                        TreeNodeRow(members = parents, onSelect = { selectedMember = it })
                        GenerationConnectorLine()
                    }
                    GenerationLabel("Your Generation (Generation 0)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        PlayerSelfTreeNode(profile = profile)
                        peers.forEach { peer ->
                            FamilyTreeNodeChip(member = peer, onClick = { selectedMember = peer })
                        }
                    }
                    if (children.isNotEmpty()) {
                        GenerationConnectorLine()
                        GenerationLabel("Next Generation (Generation +1)")
                        TreeNodeRow(members = children, onSelect = { selectedMember = it })
                    }
                }
            }
        }

        // DIRECTORY OF ALL FAMILY MEMBERS
        item {
            Text(
                "Family Directory (${family.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
            )
        }
        items(family, key = { it.id }) { member ->
            Card(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { selectedMember = member }
                    .testTag("family_member_${member.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${member.fullName} (${member.ageYears})", style = MaterialTheme.typography.titleMedium)
                        Text("${member.relationType} • ${member.occupation}", style = MaterialTheme.typography.bodySmall, color = PremiumGold)
                        Text(member.currentActivity, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = SignatureTeal, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${member.relationshipScore}%", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    selectedMember?.let { member ->
        ModalBottomSheet(onDismissRequest = { selectedMember = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(member.fullName, style = MaterialTheme.typography.headlineMedium)
                Text("${member.relationType} • Age ${member.ageYears} • Born in ${member.birthCity}", style = MaterialTheme.typography.bodyMedium, color = PremiumGold)
                Text("Occupation: ${member.occupation}", style = MaterialTheme.typography.bodyMedium)
                Text("Personality: ${member.personality}", style = MaterialTheme.typography.bodyMedium)
                Text("Current Activity: ${member.currentActivity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Family History: ${member.familyHistory}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bond Level", style = MaterialTheme.typography.labelLarge)
                    Text("${member.relationshipScore}%", style = MaterialTheme.typography.labelLarge, color = SignatureTeal)
                }
                LinearProgressIndicator(
                    progress = { member.relationshipScore.coerceIn(0L, 100L) / 100f },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = SignatureTeal
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onInteractMember(member, "Shared a thoughtful conversation")
                            selectedMember = null
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Talk")
                    }
                    OutlinedButton(
                        onClick = {
                            onInteractMember(member, "Gathered for family dinner")
                            selectedMember = null
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dinner")
                    }
                    OutlinedButton(
                        onClick = {
                            onInteractMember(member, "Celebrated a family milestone")
                            selectedMember = null
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Celebration, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gift")
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showAddDescendantDialog) {
        AlertDialog(
            onDismissRequest = { showAddDescendantDialog = false },
            title = { Text("Continue Family Legacy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Welcome a child into Generation +1 in ${profile.currentCity}.")
                    OutlinedTextField(
                        value = childNameInput,
                        onValueChange = { childNameInput = it },
                        label = { Text("Child Full Name") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddDescendant(childNameInput)
                        childNameInput = ""
                        showAddDescendantDialog = false
                    },
                    enabled = childNameInput.trim().length >= 2
                ) {
                    Text("Welcome to Family")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDescendantDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GenerationLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun GenerationConnectorLine() {
    val lineColor = PremiumGold.copy(alpha = 0.55f)
    Canvas(modifier = Modifier.width(120.dp).height(26.dp)) {
        drawLine(
            color = lineColor,
            start = Offset(size.width / 2f, 0f),
            end = Offset(size.width / 2f, size.height),
            strokeWidth = 3f
        )
        drawLine(
            color = lineColor,
            start = Offset(size.width * 0.2f, size.height * 0.5f),
            end = Offset(size.width * 0.8f, size.height * 0.5f),
            strokeWidth = 2f
        )
    }
}

@Composable
private fun TreeNodeRow(
    members: List<FamilyMember>,
    onSelect: (FamilyMember) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        members.take(3).forEach { member ->
            FamilyTreeNodeChip(member = member, onClick = { onSelect(member) })
        }
    }
}

@Composable
private fun PlayerSelfTreeNode(profile: PlayerProfile) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.5.dp, PremiumGold),
        modifier = Modifier.widthIn(min = 104.dp, max = 148.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(profile.characterName.substringBefore(" "), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PremiumGold)
            Text("YOU • ${profile.ageYears}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun FamilyTreeNodeChip(member: FamilyMember, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, SignatureTeal.copy(alpha = 0.45f)),
        modifier = Modifier
            .widthIn(min = 96.dp, max = 148.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                member.fullName.substringBefore(" "),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                "${member.relationType} • ${member.relationshipScore}%",
                style = MaterialTheme.typography.labelSmall,
                color = SignatureTeal,
                maxLines = 1
            )
        }
    }
}
