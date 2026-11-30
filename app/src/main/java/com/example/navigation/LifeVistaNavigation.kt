package com.example.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.core.brand.LifeVistaLogo
import com.example.core.brand.LogoVariant
import com.example.data.local.CachedPlaceEntity
import com.example.data.local.UserSettings
import com.example.data.model.AcademicRecord
import com.example.data.model.CareerApplication
import com.example.data.model.FamilyMember
import com.example.data.model.LifeResponsibility
import com.example.data.model.PhoneMessage
import com.example.data.model.PlayerProfile
import com.example.data.model.PublicPlayer
import com.example.data.model.SafetyReport
import com.example.data.model.VirtualAsset
import com.example.maps.PlaceCategory
import com.example.ui.CharacterAttributesUiState
import com.example.ui.CharacterViewModel
import com.example.ui.GeminiAdvisorViewModel
import com.example.ui.GeoPoint
import com.example.ui.LifeVistaViewModel
import com.example.ui.screens.FamilyTreeScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LifeHubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartphoneScreen
import com.example.ui.screens.VirtualPhoneApp
import com.example.ui.screens.WorldMapScreen

object LifeVistaRoutes {
    const val HOME = "home"
    const val WORLD = "world"
    const val LIFE = "life"
    const val LIFE_PATTERN = "life?tab={tab}"
    const val FAMILY = "family"
    const val PHONE = "phone"
    const val PHONE_PATTERN = "phone?app={app}"
    const val SETTINGS = "settings"

    fun lifeRoute(initialTab: Int = 0): String = "$LIFE?tab=$initialTab"
    fun phoneRoute(initialApp: VirtualPhoneApp? = null): String =
        if (initialApp == null) PHONE else "$PHONE?app=${initialApp.name}"
}

enum class PrimaryDestination(
    val baseRoute: String,
    val navPattern: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(
        baseRoute = LifeVistaRoutes.HOME,
        navPattern = LifeVistaRoutes.HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    WORLD(
        baseRoute = LifeVistaRoutes.WORLD,
        navPattern = LifeVistaRoutes.WORLD,
        label = "World",
        selectedIcon = Icons.Filled.Public,
        unselectedIcon = Icons.Outlined.Public
    ),
    LIFE(
        baseRoute = LifeVistaRoutes.LIFE,
        navPattern = LifeVistaRoutes.LIFE_PATTERN,
        label = "Life",
        selectedIcon = Icons.Filled.School,
        unselectedIcon = Icons.Outlined.School
    ),
    FAMILY(
        baseRoute = LifeVistaRoutes.FAMILY,
        navPattern = LifeVistaRoutes.FAMILY,
        label = "Family",
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups
    ),
    PHONE(
        baseRoute = LifeVistaRoutes.PHONE,
        navPattern = LifeVistaRoutes.PHONE_PATTERN,
        label = "Phone",
        selectedIcon = Icons.Filled.Smartphone,
        unselectedIcon = Icons.Outlined.Smartphone
    )
}

fun NavHostController.navigateToPrimaryDestination(
    destination: PrimaryDestination,
    routeOverride: String? = null
) {
    val target = routeOverride ?: destination.baseRoute
    navigate(target) {
        popUpTo(graph.findStartDestination().id) {
            saveState = routeOverride == null
        }
        launchSingleTop = true
        restoreState = routeOverride == null
    }
}

@Composable
fun LifeVistaNavigationScaffold(
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    profile: PlayerProfile,
    characterState: CharacterAttributesUiState,
    settings: UserSettings,
    family: List<FamilyMember>,
    responsibilities: List<LifeResponsibility>,
    applications: List<CareerApplication>,
    academics: List<AcademicRecord>,
    assets: List<VirtualAsset>,
    messages: List<PhoneMessage>,
    publicPlayers: List<PublicPlayer>,
    safetyReports: List<SafetyReport>,
    places: List<CachedPlaceEntity>,
    selectedCity: String,
    selectedCategory: PlaceCategory?,
    mapSearchQuery: String,
    liveSearchLoading: Boolean,
    userLocation: GeoPoint?,
    viewModel: LifeVistaViewModel,
    characterViewModel: CharacterViewModel,
    advisorViewModel: GeminiAdvisorViewModel,
    onTriggerHaptic: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSignOut: () -> Unit
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isPrimaryScreen = currentDestination?.route != LifeVistaRoutes.SETTINGS
    val unreadPhoneCount = messages.count { it.unread }
    val advisorState by advisorViewModel.advisorState.collectAsStateWithLifecycle()
    val opportunityState by advisorViewModel.opportunityState.collectAsStateWithLifecycle()

    fun isSelected(dest: PrimaryDestination): Boolean {
        return currentDestination?.hierarchy?.any {
            val route = it.route ?: return@any false
            route == dest.baseRoute || route.startsWith("${dest.baseRoute}?")
        } == true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isPrimaryScreen && !useRail) {
                    LifeVistaBottomNavigationBar(
                        isSelected = ::isSelected,
                        unreadPhoneCount = unreadPhoneCount,
                        onSelectDestination = { dest ->
                            onTriggerHaptic()
                            navController.navigateToPrimaryDestination(dest)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isPrimaryScreen && useRail) {
                    LifeVistaNavigationRail(
                        isSelected = ::isSelected,
                        unreadPhoneCount = unreadPhoneCount,
                        onSelectDestination = { dest ->
                            onTriggerHaptic()
                            navController.navigateToPrimaryDestination(dest)
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = PrimaryDestination.HOME.baseRoute,
                        enterTransition = {
                            if (settings.reducedMotion) EnterTransition.None else fadeIn(tween(180))
                        },
                        exitTransition = {
                            if (settings.reducedMotion) ExitTransition.None else fadeOut(tween(180))
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(PrimaryDestination.HOME.navPattern) {
                            HomeDashboardScreen(
                                profile = profile,
                                responsibilities = responsibilities,
                                unreadMessages = messages,
                                attributes = characterState,
                                onApplyWellnessRoutine = { routine ->
                                    onTriggerHaptic()
                                    characterViewModel.applyWellnessRoutine(routine) { updated ->
                                        viewModel.syncWellnessAttributes(
                                            health = updated.health,
                                            happiness = updated.happiness,
                                            energy = updated.energy,
                                            mood = updated.mood,
                                            socialStatus = updated.socialStatus,
                                            generalCondition = updated.generalCondition,
                                            routineLabel = routine.label
                                        )
                                    }
                                },
                                onAdvanceDay = { onTriggerHaptic(); viewModel.advanceDay(profile) },
                                onRest = { onTriggerHaptic(); viewModel.restAndRecover(profile) },
                                onToggleResponsibility = {
                                    onTriggerHaptic()
                                    viewModel.toggleResponsibility(profile, it)
                                },
                                onOpenWorld = {
                                    navController.navigateToPrimaryDestination(PrimaryDestination.WORLD)
                                },
                                onOpenFamily = {
                                    navController.navigateToPrimaryDestination(PrimaryDestination.FAMILY)
                                },
                                onOpenCareer = {
                                    navController.navigateToPrimaryDestination(
                                        PrimaryDestination.LIFE,
                                        LifeVistaRoutes.lifeRoute(0)
                                    )
                                },
                                onOpenAdvisor = {
                                    navController.navigateToPrimaryDestination(
                                        PrimaryDestination.LIFE,
                                        LifeVistaRoutes.lifeRoute(4)
                                    )
                                },
                                onOpenBusinessApp = {
                                    navController.navigateToPrimaryDestination(
                                        PrimaryDestination.PHONE,
                                        LifeVistaRoutes.phoneRoute(VirtualPhoneApp.BUSINESS)
                                    )
                                },
                                onOpenBankingApp = {
                                    navController.navigateToPrimaryDestination(
                                        PrimaryDestination.PHONE,
                                        LifeVistaRoutes.phoneRoute(VirtualPhoneApp.BANKING)
                                    )
                                },
                                onOpenPropertiesApp = {
                                    navController.navigateToPrimaryDestination(
                                        PrimaryDestination.PHONE,
                                        LifeVistaRoutes.phoneRoute(VirtualPhoneApp.REAL_ESTATE)
                                    )
                                },
                                onOpenPhone = {
                                    navController.navigateToPrimaryDestination(PrimaryDestination.PHONE)
                                },
                                onOpenNotifications = onOpenNotifications,
                                onOpenSettings = {
                                    navController.navigate(LifeVistaRoutes.SETTINGS) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(PrimaryDestination.WORLD.navPattern) {
                            WorldMapScreen(
                                profile = profile,
                                places = places,
                                selectedCity = selectedCity,
                                selectedCategory = selectedCategory,
                                searchQuery = mapSearchQuery,
                                mapStyle = settings.mapStyle,
                                liveSearchLoading = liveSearchLoading,
                                userLocation = userLocation,
                                onSelectCity = { viewModel.selectCity(it) },
                                onSelectCategory = { viewModel.selectCategory(it) },
                                onSearchQueryChange = { viewModel.updateMapSearchQuery(it) },
                                onSearchOnline = { viewModel.searchOnlinePlaces() },
                                onCycleMapStyle = { viewModel.setMapStyle(it) },
                                onUserLocationUpdated = { lat, lon ->
                                    viewModel.setUserGeoLocation(lat, lon)
                                },
                                onInteractPlace = {
                                    onTriggerHaptic()
                                    viewModel.interactWithPlace(profile, it)
                                },
                                onToggleSavePlace = { viewModel.toggleSavedPlace(profile, it) },
                                onToggleFavoritePlace = {
                                    viewModel.toggleFavoritePlace(profile, it)
                                },
                                onShowMessage = { viewModel.showNotice(it) }
                            )
                        }

                        composable(
                            route = PrimaryDestination.LIFE.navPattern,
                            arguments = listOf(
                                navArgument("tab") {
                                    type = NavType.IntType
                                    defaultValue = 0
                                }
                            )
                        ) { backStackEntry ->
                            val initialTab = backStackEntry.arguments?.getInt("tab") ?: 0
                            LifeHubScreen(
                                profile = profile,
                                applications = applications,
                                academics = academics,
                                initialTab = initialTab,
                                advisorState = advisorState,
                                opportunityState = opportunityState,
                                onAskAdvisor = { prompt ->
                                    onTriggerHaptic()
                                    advisorViewModel.askAdvisor(prompt, profile, characterState)
                                },
                                onGenerateOpportunity = {
                                    onTriggerHaptic()
                                    advisorViewModel.generateOpportunity(profile, characterState)
                                },
                                onAcceptOpportunity = { opp ->
                                    onTriggerHaptic()
                                    advisorViewModel.markOpportunityAccepted()
                                    characterViewModel.adjustAttributes(
                                        healthDelta = opp.healthDelta,
                                        happinessDelta = opp.happinessDelta,
                                        energyDelta = opp.energyDelta
                                    ) { updated ->
                                        viewModel.syncWellnessAttributes(
                                            health = updated.health,
                                            happiness = updated.happiness,
                                            energy = updated.energy,
                                            mood = updated.mood,
                                            socialStatus = updated.socialStatus,
                                            generalCondition = updated.generalCondition,
                                            routineLabel = opp.title
                                        )
                                    }
                                },
                                onClearAdvice = { advisorViewModel.clearAdvice() },
                                onSubmitInterview = { job, score, fb ->
                                    onTriggerHaptic()
                                    viewModel.submitInterviewResult(profile, job, score, fb)
                                },
                                onEnrollCourse = {
                                    onTriggerHaptic()
                                    viewModel.enrollCourse(profile, it)
                                },
                                onAdvanceCourse = { rec, exam ->
                                    onTriggerHaptic()
                                    viewModel.advanceCourseWork(profile, rec, exam)
                                },
                                onShowMessage = { viewModel.showNotice(it) }
                            )
                        }

                        composable(PrimaryDestination.FAMILY.navPattern) {
                            FamilyTreeScreen(
                                profile = profile,
                                family = family,
                                onInteractMember = { member, action ->
                                    onTriggerHaptic()
                                    viewModel.spendTimeWithFamily(profile, member, action)
                                },
                                onAddDescendant = { childName ->
                                    onTriggerHaptic()
                                    viewModel.addDescendant(profile, childName)
                                }
                            )
                        }

                        composable(
                            route = PrimaryDestination.PHONE.navPattern,
                            arguments = listOf(
                                navArgument("app") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val appName = backStackEntry.arguments?.getString("app")
                            val initialApp = appName?.let { raw ->
                                VirtualPhoneApp.entries.firstOrNull { it.name == raw }
                            }
                            SmartphoneScreen(
                                profile = profile,
                                family = family,
                                responsibilities = responsibilities,
                                assets = assets,
                                messages = messages,
                                publicPlayers = publicPlayers,
                                safetyReports = safetyReports,
                                initialApp = initialApp,
                                onNavigateToMaps = {
                                    navController.navigateToPrimaryDestination(PrimaryDestination.WORLD)
                                },
                                onNavigateToJobs = {
                                    navController.navigateToPrimaryDestination(
                                        PrimaryDestination.LIFE,
                                        LifeVistaRoutes.lifeRoute(0)
                                    )
                                },
                                onNavigateToSettings = {
                                    navController.navigate(LifeVistaRoutes.SETTINGS) {
                                        launchSingleTop = true
                                    }
                                },
                                onBankTransfer = { toBank, amt ->
                                    onTriggerHaptic()
                                    viewModel.transferFunds(profile, toBank, amt)
                                },
                                onPurchaseProperty = {
                                    onTriggerHaptic()
                                    viewModel.purchaseProperty(profile, it)
                                },
                                onPurchaseShopItem = {
                                    onTriggerHaptic()
                                    viewModel.purchaseShopItem(profile, it)
                                },
                                onLaunchBusiness = { name, sec ->
                                    onTriggerHaptic()
                                    viewModel.launchBusiness(profile, name, sec)
                                },
                                onSendMessage = { ch, rec, sub, body, st ->
                                    viewModel.sendPhoneMessage(ch, rec, sub, body, st)
                                },
                                onMarkMessageRead = { viewModel.markMessageRead(it) },
                                onAddSchedule = { title, cat, time, loc ->
                                    viewModel.addCalendarResponsibility(title, cat, time, loc)
                                },
                                onUpdateAvatarUri = {
                                    viewModel.updatePlayerAvatar(profile, it)
                                },
                                onBlockOrReport = { id, name, type, reason ->
                                    viewModel.blockOrReportTarget(id, name, type, reason)
                                }
                            )
                        }

                        composable(LifeVistaRoutes.SETTINGS) {
                            SettingsScreen(
                                profile = profile,
                                settings = settings,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onSignOut = {
                                    characterViewModel.clearLocalAttributes()
                                    onSignOut()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeVistaBottomNavigationBar(
    isSelected: (PrimaryDestination) -> Boolean,
    unreadPhoneCount: Int,
    onSelectDestination: (PrimaryDestination) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        PrimaryDestination.entries.forEach { dest ->
            val selected = isSelected(dest)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectDestination(dest) },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                icon = {
                    DestinationIcon(
                        destination = dest,
                        selected = selected,
                        unreadPhoneCount = unreadPhoneCount
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun LifeVistaNavigationRail(
    isSelected: (PrimaryDestination) -> Boolean,
    unreadPhoneCount: Int,
    onSelectDestination: (PrimaryDestination) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight()
    ) {
        Spacer(Modifier.height(12.dp))
        LifeVistaLogo(variant = LogoVariant.SMALL_NAV)
        Spacer(Modifier.height(16.dp))
        PrimaryDestination.entries.forEach { dest ->
            val selected = isSelected(dest)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectDestination(dest) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                icon = {
                    DestinationIcon(
                        destination = dest,
                        selected = selected,
                        unreadPhoneCount = unreadPhoneCount
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun DestinationIcon(
    destination: PrimaryDestination,
    selected: Boolean,
    unreadPhoneCount: Int
) {
    val iconVector = if (selected) destination.selectedIcon else destination.unselectedIcon
    if (destination == PrimaryDestination.PHONE && unreadPhoneCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(unreadPhoneCount.coerceAtMost(99).toString()) }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = destination.label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = destination.label)
    }
}
