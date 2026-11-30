package com.example.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.core.brand.LifeVistaLogo
import com.example.core.brand.LogoVariant
import com.example.data.local.UserSettings
import com.example.di.AppContainerProvider
import com.example.ui.CharacterViewModel
import com.example.ui.GeminiAdvisorViewModel
import com.example.ui.LifeVistaViewModel
import com.example.ui.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.NewLifeGenesisScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LifeVistaTheme
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.SignatureTeal
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun LifeVistaAppRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val appContainer = remember(context) { AppContainerProvider.getContainer(context) }
    val settingsStore = appContainer.settingsDataStore
    val userSettings by settingsStore.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var showSplash by rememberSaveable { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    LifeVistaTheme(
        themeMode = userSettings.themeMode,
        highContrast = userSettings.highContrast,
        textScale = userSettings.textScale
    ) {
        if (showSplash) {
            SplashScreen(
                reducedMotion = userSettings.reducedMotion,
                onFinished = { showSplash = false }
            )
        } else if (!userSettings.onboardingCompleted) {
            OnboardingScreen(
                onComplete = {
                    scope.launch { settingsStore.setOnboardingCompleted(true) }
                }
            )
        } else {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = {})
            } else {
                val uid = user.uid
                key(uid) {
                    val vm: LifeVistaViewModel = viewModel(
                        key = uid,
                        factory = appContainer.lifeVistaViewModelFactory(uid, auth)
                    )
                    val characterVm: CharacterViewModel = viewModel(
                        key = "char_$uid",
                        factory = appContainer.characterViewModelFactory(uid)
                    )
                    val advisorVm: GeminiAdvisorViewModel = viewModel(
                        key = "ai_$uid",
                        factory = appContainer.geminiAdvisorViewModelFactory()
                    )
                    AuthenticatedShell(
                        viewModel = vm,
                        characterViewModel = characterVm,
                        advisorViewModel = advisorVm,
                        userDisplayName = user.displayName.orEmpty(),
                        onSignOut = {
                            signOut(credentialManager, scope)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    viewModel: LifeVistaViewModel,
    characterViewModel: CharacterViewModel,
    advisorViewModel: GeminiAdvisorViewModel,
    userDisplayName: String,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val characterState by characterViewModel.characterState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val family by viewModel.family.collectAsStateWithLifecycle()
    val responsibilities by viewModel.responsibilities.collectAsStateWithLifecycle()
    val applications by viewModel.applications.collectAsStateWithLifecycle()
    val academics by viewModel.academics.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val safetyReports by viewModel.safetyReports.collectAsStateWithLifecycle()
    val publicPlayers by viewModel.publicPlayers.collectAsStateWithLifecycle()
    val places by viewModel.cachedPlaces.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val mapSearchQuery by viewModel.mapSearchQuery.collectAsStateWithLifecycle()
    val liveSearchLoading by viewModel.liveSearchLoading.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val navController = rememberNavController()
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    fun triggerHaptic() {
        if (settings.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    when (val state = profileState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LifeVistaLogo(variant = LogoVariant.COMPACT_ICON, emblemSize = 56.dp)
                    CircularProgressIndicator(color = PremiumGold)
                    Text("Synchronizing LIFE VISTA world...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Connection Notice", style = MaterialTheme.typography.titleLarge)
                        Text(state.message, style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = onSignOut) { Text("Switch Google Account") }
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                NewLifeGenesisScreen(
                    isCreating = isMutating,
                    defaultDisplayName = userDisplayName,
                    onCreateLife = { name, city, track, optIn ->
                        triggerHaptic()
                        viewModel.createNewLife(name, city, track, optIn)
                    }
                )
            } else {
                LaunchedEffect(
                    profile.characterName,
                    profile.ageYears,
                    profile.occupation,
                    profile.health,
                    profile.happiness,
                    profile.energy,
                    profile.mood,
                    profile.socialStatus,
                    profile.simDay,
                    profile.generalCondition
                ) {
                    characterViewModel.syncFromProfile(profile)
                }

                LifeVistaNavigationScaffold(
                    navController = navController,
                    snackbarHostState = snackbarHostState,
                    profile = profile,
                    characterState = characterState,
                    settings = settings,
                    family = family,
                    responsibilities = responsibilities,
                    applications = applications,
                    academics = academics,
                    assets = assets,
                    messages = messages,
                    publicPlayers = publicPlayers,
                    safetyReports = safetyReports,
                    places = places,
                    selectedCity = selectedCity,
                    selectedCategory = selectedCategory,
                    mapSearchQuery = mapSearchQuery,
                    liveSearchLoading = liveSearchLoading,
                    userLocation = userLocation,
                    viewModel = viewModel,
                    characterViewModel = characterViewModel,
                    advisorViewModel = advisorViewModel,
                    onTriggerHaptic = ::triggerHaptic,
                    onOpenNotifications = { showNotificationsSheet = true },
                    onSignOut = onSignOut
                )

                if (showNotificationsSheet) {
                    ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = PremiumGold)
                                Spacer(Modifier.width(8.dp))
                                Text("Notifications", style = MaterialTheme.typography.headlineMedium)
                            }
                            val unread = messages.filter { it.unread }
                            if (unread.isEmpty()) {
                                Text("You are all caught up.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                unread.take(6).forEach { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(12.dp)) {
                                            Text(
                                                msg.senderName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = SignatureTeal
                                            )
                                            Text(msg.body, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}
