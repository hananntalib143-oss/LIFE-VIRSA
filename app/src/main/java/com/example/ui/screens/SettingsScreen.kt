package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.brand.LifeVistaLogo
import com.example.core.brand.LogoVariant
import com.example.data.local.MapVisualStyle
import com.example.data.local.UserSettings
import com.example.data.model.PlayerProfile
import com.example.ui.LifeVistaViewModel
import com.example.ui.theme.DangerRed
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.SignatureTeal
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: PlayerProfile?,
    settings: UserSettings,
    viewModel: LifeVistaViewModel,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var legalDialogTitle by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings Center") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. ACCOUNT & PRIVACY
            item {
                SettingsSectionCard("Account & Privacy") {
                    Text("Signed in UID: ${viewModel.currentUserId.take(12)}…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (profile != null) {
                        SettingsSwitchRow(
                            title = "Public Player Directory",
                            subtitle = "Show non-PII citizen card to registered players",
                            checked = profile.publicDiscoverable,
                            onCheckedChange = { viewModel.togglePublicDirectory(profile, it) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.weight(1f).testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                        Button(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            modifier = Modifier.weight(1f).testTag("settings_delete_account_button")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Data")
                        }
                    }
                }
            }

            // 2. APPEARANCE
            item {
                SettingsSectionCard("Appearance") {
                    Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Text("Interface Text Scale: ${String.format("%.2f", settings.textScale)}x", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = settings.textScale,
                        onValueChange = { viewModel.setTextScale(it) },
                        valueRange = 0.85f..1.30f
                    )
                }
            }

            // 3. GAME SIMULATION
            item {
                SettingsSectionCard("Game Simulation") {
                    Text("Simulation Speed", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 5).forEach { spd ->
                            FilterChip(
                                selected = settings.simulationSpeed == spd,
                                onClick = { viewModel.setSimulationSpeed(spd) },
                                label = { Text("${spd}x Day") }
                            )
                        }
                    }
                    SettingsSwitchRow("Simulation Notifications", "Alerts for salaries, certificates, and family events", settings.notificationsEnabled) {
                        viewModel.setNotificationsEnabled(it)
                    }
                    SettingsSwitchRow("World Progression", "Advance weather and economic ledger automatically", settings.worldProgressionEnabled) {
                        viewModel.setWorldProgression(it)
                    }
                }
            }

            // 4. MAP SETTINGS
            item {
                SettingsSectionCard("Map Settings & Attribution") {
                    Text("Map Visual Style", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MapVisualStyle.entries.forEach { st ->
                            FilterChip(
                                selected = settings.mapStyle == st,
                                onClick = { viewModel.setMapStyle(st) },
                                label = { Text(st.label.substringBefore(" ")) }
                            )
                        }
                    }
                    Text(
                        "Data Sources: OpenStreetMap Nominatim contributors & Curated Civic Registry. Device GPS is optional and never required for manual city search.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 5. AUDIO & HAPTICS
            item {
                SettingsSectionCard("Audio & Haptics") {
                    SettingsSwitchRow("Ambient Music", "Subtle soundscape cues", settings.musicEnabled) { viewModel.setMusicEnabled(it) }
                    SettingsSwitchRow("Sound Effects", "UI interaction feedback", settings.soundEffectsEnabled) { viewModel.setSfxEnabled(it) }
                    SettingsSwitchRow("Haptic Feedback", "Tactile response on primary actions", settings.hapticsEnabled) { viewModel.setHapticsEnabled(it) }
                    Text("Master Volume: ${(settings.audioVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = settings.audioVolume, onValueChange = { viewModel.setAudioVolume(it) })
                }
            }

            // 6. ACCESSIBILITY
            item {
                SettingsSectionCard("Accessibility") {
                    SettingsSwitchRow("Reduced Motion", "Minimize orbital and transition animations", settings.reducedMotion) { viewModel.setReducedMotion(it) }
                    SettingsSwitchRow("High Contrast Mode", "Sharpen borders and surface contrast", settings.highContrast) { viewModel.setHighContrast(it) }
                    SettingsSwitchRow("Screen Reader Hints", "Extended accessibility semantics", settings.screenReaderHints) { viewModel.setScreenReaderHints(it) }
                }
            }

            // 7. LEGAL
            item {
                SettingsSectionCard("Legal & Compliance") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { legalDialogTitle = "Privacy Policy" }, modifier = Modifier.weight(1f)) {
                            Text("Privacy")
                        }
                        OutlinedButton(onClick = { legalDialogTitle = "Terms of Service" }, modifier = Modifier.weight(1f)) {
                            Text("Terms")
                        }
                        OutlinedButton(onClick = { legalDialogTitle = "Open Source Licenses" }, modifier = Modifier.weight(1f)) {
                            Text("Licenses")
                        }
                    }
                }
            }

            // 8. ABOUT
            item {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LifeVistaLogo(variant = LogoVariant.PRIMARY, emblemSize = 56.dp)
                        Spacer(Modifier.height(6.dp))
                        Text("Concept Creator: Hanan Talib", style = MaterialTheme.typography.titleMedium, color = SignatureTeal)
                        Text("A Project by Hanan Talib", style = MaterialTheme.typography.bodyMedium)
                        Text("© 2026 Hanan Talib. All Rights Reserved.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Version 1.0.0 • Support: support@lifevista.app", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account & Simulation Data?") },
            text = { Text("This permanently deletes your character, family tree, certificates, assets, and public profile from Cloud Firestore.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount { onSignOut() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text("Permanently Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    legalDialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { legalDialogTitle = null },
            icon = { Icon(Icons.Default.Gavel, contentDescription = null, tint = PremiumGold) },
            title = { Text(title) },
            text = {
                Text(
                    when (title) {
                        "Privacy Policy" -> "LIFE VISTA stores your simulation records privately under your authenticated Google UID. Coarse location is optional and never collected without your explicit tap. You may delete all data anytime from Account settings."
                        "Terms of Service" -> "LIFE VISTA is a persistent life simulation platform. Virtual currencies, real estate, interviews, and Virtual Achievement Certificates are for entertainment and simulation purposes only and carry no real-world accreditation or monetary value."
                        else -> "Built with Jetpack Compose, Material 3, Firebase Firestore & Auth, Jetpack Credential Manager, Room, DataStore, Retrofit, Moshi, Coil, and OpenStreetMap Nominatim attribution."
                    }
                )
            },
            confirmButton = {
                Button(onClick = { legalDialogTitle = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
