package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CachedPlaceEntity
import com.example.data.local.MapVisualStyle
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserSettings
import com.example.data.model.AcademicRecord
import com.example.data.model.AppChannel
import com.example.data.model.ApplicationStatus
import com.example.data.model.AssetType
import com.example.data.model.CareerApplication
import com.example.data.model.CharacterIdentityType
import com.example.data.model.FamilyMember
import com.example.data.model.LifeResponsibility
import com.example.data.model.PhoneMessage
import com.example.data.model.PlayerProfile
import com.example.data.model.PublicPlayer
import com.example.data.model.RelationType
import com.example.data.model.ResponsibilityCategory
import com.example.data.model.SafetyReport
import com.example.data.model.VirtualAsset
import com.example.data.remote.unwrapFirestoreMessage
import com.example.data.repository.LifeVistaRepository
import com.example.maps.PlaceCategory
import com.example.maps.WorldCatalog
import com.example.simulation.CourseOffering
import com.example.simulation.JobListing
import com.example.simulation.PropertyListing
import com.example.simulation.ShopItem
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class GeoPoint(val latitude: Double, val longitude: Double)

class LifeVistaViewModel(
    private val repository: LifeVistaRepository,
    private val settingsDataStore: SettingsDataStore,
    val currentUserId: String
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsDataStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())

    val profileState: StateFlow<UiState<PlayerProfile?>> = repository.observePlayerProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(error.unwrapFirestoreMessage("Unable to load LIFE VISTA profile.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val family: StateFlow<List<FamilyMember>> = repository.observeFamily(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val responsibilities: StateFlow<List<LifeResponsibility>> = repository.observeResponsibilities(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val applications: StateFlow<List<CareerApplication>> = repository.observeApplications(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val academics: StateFlow<List<AcademicRecord>> = repository.observeAcademics(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val assets: StateFlow<List<VirtualAsset>> = repository.observeAssets(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val messages: StateFlow<List<PhoneMessage>> = repository.observeMessages(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val safetyReports: StateFlow<List<SafetyReport>> = repository.observeSafetyReports(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicPlayers: StateFlow<List<PublicPlayer>> = repository.observePublicPlayers(currentUserId)
        .catch { if (it is CancellationException && it.cause == null) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cachedPlaces: StateFlow<List<CachedPlaceEntity>> = repository.observeAllPlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WorldCatalog.curatedPlaces)

    private val _selectedCity = MutableStateFlow("Attock")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _selectedCategory = MutableStateFlow<PlaceCategory?>(null)
    val selectedCategory: StateFlow<PlaceCategory?> = _selectedCategory.asStateFlow()

    private val _mapSearchQuery = MutableStateFlow("")
    val mapSearchQuery: StateFlow<String> = _mapSearchQuery.asStateFlow()

    private val _liveSearchLoading = MutableStateFlow(false)
    val liveSearchLoading: StateFlow<Boolean> = _liveSearchLoading.asStateFlow()

    private val _userLocation = MutableStateFlow<GeoPoint?>(null)
    val userLocation: StateFlow<GeoPoint?> = _userLocation.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureWorldPlacesSeeded()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showNotice(message: String) {
        _snackbarMessage.value = message
    }

    // --- SETTINGS ---
    fun completeOnboarding() = viewModelScope.launch { settingsDataStore.setOnboardingCompleted(true) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    fun setTextScale(scale: Float) = viewModelScope.launch { settingsDataStore.setTextScale(scale) }
    fun setSimulationSpeed(speed: Int) = viewModelScope.launch { settingsDataStore.setSimulationSpeed(speed) }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setNotificationsEnabled(enabled) }
    fun setWorldProgression(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setWorldProgressionEnabled(enabled) }
    fun setMapStyle(style: MapVisualStyle) = viewModelScope.launch { settingsDataStore.setMapStyle(style) }
    fun setMusicEnabled(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setMusicEnabled(enabled) }
    fun setSfxEnabled(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setSoundEffectsEnabled(enabled) }
    fun setAudioVolume(vol: Float) = viewModelScope.launch { settingsDataStore.setAudioVolume(vol) }
    fun setReducedMotion(reduced: Boolean) = viewModelScope.launch { settingsDataStore.setReducedMotion(reduced) }
    fun setScreenReaderHints(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setScreenReaderHints(enabled) }
    fun setHighContrast(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setHighContrast(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setHapticsEnabled(enabled) }

    // --- CHARACTER CREATION ---
    fun createNewLife(name: String, city: String, track: String, publicOptIn: Boolean) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.bootstrapNewCharacter(name, city, track, publicOptIn)
            _isMutating.value = false
            res.onSuccess {
                _selectedCity.value = city
                _snackbarMessage.value = "Life initialized in $city."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to initialize character."
            }
        }
    }

    // --- SIMULATION LOOP ---
    fun advanceDay(profile: PlayerProfile) {
        viewModelScope.launch {
            val speed = settings.value.simulationSpeed.coerceIn(1, 5)
            val nextDay = profile.simDay + speed
            val nextAge = if (nextDay % 30L == 0L) (profile.ageYears + 1L).coerceAtMost(120L) else profile.ageYears
            val propertyYield = assets.value.filter { it.assetType == AssetType.PROPERTY.name || it.assetType == AssetType.BUSINESS.name }
                .sumOf { it.monthlyYield / 30L } * speed
            val dailyIncome = ((profile.monthlySalary - profile.monthlyExpenses) / 30L) * speed + propertyYield
            val nextBank = (profile.bankBalance + dailyIncome).coerceAtLeast(-1000000L)
            val nextEnergy = (profile.energy - 12L).coerceIn(15L, 100L)
            val nextMood = (profile.mood - 2L).coerceIn(20L, 100L)
            val times = listOf("08:30 AM", "11:45 AM", "03:15 PM", "06:40 PM", "09:10 PM")
            val nextTime = times[(nextDay % times.size).toInt()]

            val res = repository.updateProfileFields(
                mapOf(
                    "simDay" to nextDay,
                    "ageYears" to nextAge,
                    "simTimeLabel" to nextTime,
                    "bankBalance" to nextBank,
                    "energy" to nextEnergy,
                    "mood" to nextMood,
                    "currentActivity" to "Day $nextDay • Active in ${profile.currentCity}"
                )
            )
            res.onSuccess {
                if (dailyIncome != 0L) {
                    repository.addAsset(
                        VirtualAsset(
                            userId = currentUserId,
                            assetType = AssetType.BANK_TX.name,
                            title = if (dailyIncome > 0) "Daily Income & Yield" else "Daily Living Costs",
                            subtitle = "Day $nextDay Settlement",
                            city = profile.currentCity,
                            valueAmount = dailyIncome,
                            monthlyYield = 0L,
                            details = "Automated daily financial ledger update."
                        )
                    )
                }
                _snackbarMessage.value = "Advanced to Day $nextDay (${if (dailyIncome >= 0) "+$${dailyIncome}" else "-$${-dailyIncome}"})."
            }.onFailure {
                _snackbarMessage.value = it.unwrapFirestoreMessage("Could not advance simulation day.")
            }
        }
    }

    fun restAndRecover(profile: PlayerProfile) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                mapOf(
                    "energy" to (profile.energy + 30L).coerceAtMost(100L),
                    "health" to (profile.health + 8L).coerceAtMost(100L),
                    "mood" to (profile.mood + 10L).coerceAtMost(100L),
                    "generalCondition" to "Rested & Clear",
                    "currentActivity" to "Resting at residence in ${profile.currentCity}"
                )
            )
            res.onSuccess { _snackbarMessage.value = "Restored energy and wellness." }
                .onFailure { _snackbarMessage.value = it.unwrapFirestoreMessage("Unable to update rest status.") }
        }
    }

    fun syncWellnessAttributes(
        health: Int,
        happiness: Int,
        energy: Int,
        mood: Int,
        socialStatus: Int,
        generalCondition: String,
        routineLabel: String
    ) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                mapOf(
                    "health" to health.toLong().coerceIn(0L, 100L),
                    "happiness" to happiness.toLong().coerceIn(0L, 100L),
                    "energy" to energy.toLong().coerceIn(0L, 100L),
                    "mood" to mood.toLong().coerceIn(0L, 100L),
                    "socialStatus" to socialStatus.toLong().coerceIn(0L, 100L),
                    "generalCondition" to generalCondition.take(60),
                    "currentActivity" to "$routineLabel (Saved locally & synced)"
                )
            )
            res.onSuccess {
                _snackbarMessage.value = "$routineLabel applied and saved."
            }.onFailure {
                _snackbarMessage.value = "$routineLabel saved locally on device."
            }
        }
    }

    fun toggleResponsibility(profile: PlayerProfile, item: LifeResponsibility) {
        viewModelScope.launch {
            val nextDone = !item.completed
            repository.toggleResponsibility(item.id, nextDone).onSuccess {
                if (nextDone) {
                    val isBill = item.category == ResponsibilityCategory.BILL.name
                    val deltaCash = if (isBill) -180L else 0L
                    repository.updateProfileFields(
                        mapOf(
                            "bankBalance" to (profile.bankBalance + deltaCash),
                            "happiness" to (profile.happiness + 4L).coerceAtMost(100L),
                            "socialStatus" to (profile.socialStatus + 2L).coerceAtMost(100L)
                        )
                    )
                }
                _snackbarMessage.value = if (nextDone) "Completed: ${item.title}" else "Reopened: ${item.title}"
            }.onFailure {
                _snackbarMessage.value = it.unwrapFirestoreMessage("Could not update schedule item.")
            }
        }
    }

    fun addCalendarResponsibility(title: String, category: ResponsibilityCategory, time: String, location: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addResponsibility(
                LifeResponsibility(
                    userId = currentUserId,
                    title = title.trim(),
                    category = category.name,
                    scheduledTime = time.ifBlank { "04:00 PM" },
                    locationName = location.ifBlank { _selectedCity.value },
                    completed = false,
                    priority = 2L
                )
            ).onSuccess {
                _snackbarMessage.value = "Scheduled: $title"
            }.onFailure {
                _snackbarMessage.value = it.unwrapFirestoreMessage("Could not schedule activity.")
            }
        }
    }

    // --- WORLD MAP ENGINE ---
    fun selectCity(city: String) {
        _selectedCity.value = city
    }

    fun selectCategory(category: PlaceCategory?) {
        _selectedCategory.value = category
    }

    fun updateMapSearchQuery(query: String) {
        _mapSearchQuery.value = query
    }

    fun searchOnlinePlaces() {
        val query = _mapSearchQuery.value.trim()
        if (query.length < 2) {
            _snackbarMessage.value = "Enter at least 2 characters to search OpenStreetMap."
            return
        }
        viewModelScope.launch {
            _liveSearchLoading.value = true
            val result = repository.searchLivePlaces(query)
            _liveSearchLoading.value = false
            result.onSuccess { list ->
                if (list.isEmpty()) {
                    _snackbarMessage.value = "No live OpenStreetMap matches for \"$query\"."
                } else {
                    list.firstOrNull()?.city?.let { _selectedCity.value = it }
                    _snackbarMessage.value = "Found ${list.size} real-world place(s) via OpenStreetMap."
                }
            }.onFailure {
                _snackbarMessage.value = "Offline or network unreachable — showing cached local map locations."
            }
        }
    }

    fun setUserGeoLocation(lat: Double, lon: Double) {
        _userLocation.value = GeoPoint(lat, lon)
    }

    fun toggleSavedPlace(profile: PlayerProfile, placeId: String) {
        viewModelScope.launch {
            val next = if (placeId in profile.savedLocationIds) {
                profile.savedLocationIds - placeId
            } else {
                (profile.savedLocationIds + placeId).take(50)
            }
            repository.updateProfileFields(mapOf("savedLocationIds" to next))
                .onSuccess { _snackbarMessage.value = if (placeId in next) "Location saved." else "Removed from saved places." }
        }
    }

    fun toggleFavoritePlace(profile: PlayerProfile, placeId: String) {
        viewModelScope.launch {
            val next = if (placeId in profile.favoriteLocationIds) {
                profile.favoriteLocationIds - placeId
            } else {
                (profile.favoriteLocationIds + placeId).take(50)
            }
            repository.updateProfileFields(mapOf("favoriteLocationIds" to next))
                .onSuccess { _snackbarMessage.value = if (placeId in next) "Added to favorites." else "Removed from favorites." }
        }
    }

    fun interactWithPlace(profile: PlayerProfile, place: CachedPlaceEntity) {
        viewModelScope.launch {
            val cat = PlaceCategory.entries.firstOrNull { it.name == place.category } ?: PlaceCategory.CIVIC
            when (cat) {
                PlaceCategory.EDUCATION -> {
                    val res = repository.updateProfileFields(
                        mapOf(
                            "codingSkill" to (profile.codingSkill + 3L).coerceAtMost(100L),
                            "communicationSkill" to (profile.communicationSkill + 2L).coerceAtMost(100L),
                            "energy" to (profile.energy - 10L).coerceAtLeast(10L),
                            "currentActivity" to "Attending seminar at ${place.name.take(55)}"
                        )
                    )
                    res.onSuccess { _snackbarMessage.value = "Completed simulated lecture at ${place.name}." }
                }

                PlaceCategory.HEALTHCARE -> {
                    if (profile.bankBalance < 150L) {
                        _snackbarMessage.value = "Insufficient funds ($150 needed for clinical checkup)."
                        return@launch
                    }
                    repository.updateProfileFields(
                        mapOf(
                            "health" to (profile.health + 16L).coerceAtMost(100L),
                            "bankBalance" to (profile.bankBalance - 150L),
                            "generalCondition" to "Medically Cleared",
                            "currentActivity" to "Wellness visit at ${place.name.take(55)}"
                        )
                    ).onSuccess {
                        repository.addAsset(
                            VirtualAsset(
                                userId = currentUserId,
                                assetType = AssetType.BANK_TX.name,
                                title = "Clinical Checkup",
                                subtitle = place.name,
                                city = place.city,
                                valueAmount = -150L,
                                monthlyYield = 0L,
                                details = "Simulated preventive checkup at ${place.name}."
                            )
                        )
                        _snackbarMessage.value = "Checkup complete (+16 Health, -$150)."
                    }
                }

                PlaceCategory.TRANSPORTATION -> {
                    val cityCfg = WorldCatalog.findCityConfig(place.city)
                    repository.updateProfileFields(
                        mapOf(
                            "currentCity" to cityCfg.city,
                            "currentCountry" to cityCfg.country,
                            "weatherSummary" to cityCfg.defaultWeather,
                            "currentActivity" to "Arrived via ${place.name.take(55)}"
                        )
                    ).onSuccess {
                        _selectedCity.value = cityCfg.city
                        _snackbarMessage.value = "Relocated to ${cityCfg.city}, ${cityCfg.country}."
                    }
                }

                PlaceCategory.RECREATION -> {
                    repository.updateProfileFields(
                        mapOf(
                            "mood" to (profile.mood + 14L).coerceAtMost(100L),
                            "happiness" to (profile.happiness + 12L).coerceAtMost(100L),
                            "energy" to (profile.energy - 4L).coerceAtLeast(10L),
                            "currentActivity" to "Relaxing near ${place.name.take(55)}"
                        )
                    ).onSuccess {
                        _snackbarMessage.value = "Refreshed at ${place.name} (+14 Mood)."
                    }
                }

                else -> {
                    repository.updateProfileFields(
                        mapOf(
                            "socialStatus" to (profile.socialStatus + 2L).coerceAtMost(100L),
                            "currentCity" to place.city,
                            "currentCountry" to place.country,
                            "currentActivity" to "Visiting ${place.name.take(60)}"
                        )
                    ).onSuccess {
                        _snackbarMessage.value = "Checked in at ${place.name}."
                    }
                }
            }
        }
    }

    // --- CAREERS & INTERVIEW ---
    fun submitInterviewResult(
        profile: PlayerProfile,
        job: JobListing,
        totalScore: Int,
        feedback: String
    ) {
        viewModelScope.launch {
            val hired = totalScore >= 70
            val status = if (hired) ApplicationStatus.HIRED else ApplicationStatus.REJECTED
            val resume = "City: ${profile.currentCity} • Edu: ${profile.educationLevel} • Coding ${profile.codingSkill}, Lead ${profile.leadershipSkill}, Comm ${profile.communicationSkill}"

            val app = CareerApplication(
                userId = currentUserId,
                jobId = job.jobId,
                jobTitle = job.title,
                companyName = job.companyName,
                category = job.category,
                city = job.city,
                salaryAnnual = job.annualSalary,
                status = status.name,
                interviewScore = totalScore.toLong().coerceIn(0L, 100L),
                feedback = feedback,
                resumeSummary = resume
            )
            repository.recordCareerOutcome(app).onSuccess {
                if (hired) {
                    val monthly = job.annualSalary / 12L
                    repository.updateProfileFields(
                        mapOf(
                            "occupation" to job.title,
                            "monthlySalary" to monthly,
                            "socialStatus" to (profile.socialStatus + 8L).coerceAtMost(100L),
                            "happiness" to (profile.happiness + 10L).coerceAtMost(100L),
                            "currentActivity" to "Onboarded at ${job.companyName}"
                        )
                    )
                    repository.addResponsibility(
                        LifeResponsibility(
                            userId = currentUserId,
                            title = "${job.title} Shift",
                            category = ResponsibilityCategory.WORK.name,
                            scheduledTime = "09:00 AM",
                            locationName = "${job.companyName}, ${job.city}",
                            completed = false,
                            priority = 1L
                        )
                    )
                    repository.addPhoneMessage(
                        PhoneMessage(
                            userId = currentUserId,
                            appChannel = AppChannel.EMAIL.name,
                            senderName = "${job.companyName} Talent Team",
                            senderType = CharacterIdentityType.ORGANIZATION.name,
                            subject = "Official Offer: ${job.title}",
                            body = "Congratulations ${profile.characterName}! Based on your interview score ($totalScore/100), you have been hired at $${job.annualSalary}/yr.",
                            unread = true,
                            timestampLabel = "Day ${profile.simDay}"
                        )
                    )
                    _snackbarMessage.value = "Hired as ${job.title} ($${job.annualSalary}/yr)!"
                } else {
                    repository.addPhoneMessage(
                        PhoneMessage(
                            userId = currentUserId,
                            appChannel = AppChannel.EMAIL.name,
                            senderName = "${job.companyName} Talent Team",
                            senderType = CharacterIdentityType.ORGANIZATION.name,
                            subject = "Interview Feedback: ${job.title}",
                            body = "Score: $totalScore/100. $feedback Build your skills in Education and apply again soon.",
                            unread = true,
                            timestampLabel = "Day ${profile.simDay}"
                        )
                    )
                    _snackbarMessage.value = "Interview scored $totalScore/100. Constructive feedback sent to Email."
                }
            }.onFailure {
                _snackbarMessage.value = it.unwrapFirestoreMessage("Could not save interview outcome.")
            }
        }
    }

    // --- EDUCATION & CERTIFICATES ---
    fun enrollCourse(profile: PlayerProfile, course: CourseOffering) {
        viewModelScope.launch {
            if (profile.bankBalance < course.tuitionCost) {
                _snackbarMessage.value = "Need $${course.tuitionCost} in bank to enroll."
                return@launch
            }
            val record = AcademicRecord(
                userId = currentUserId,
                institutionName = course.institutionName,
                institutionCity = course.city,
                level = course.level.name,
                courseName = course.courseName,
                subjectArea = course.subjectArea,
                progressPercent = 10L,
                attendancePercent = 100L,
                examScore = 0L,
                assignmentsDone = 0L,
                completed = false,
                certificateCode = "",
                completionDateLabel = ""
            )
            repository.enrollCourse(record).onSuccess {
                repository.updateProfileFields(
                    mapOf("bankBalance" to (profile.bankBalance - course.tuitionCost))
                )
                repository.addAsset(
                    VirtualAsset(
                        userId = currentUserId,
                        assetType = AssetType.BANK_TX.name,
                        title = "Tuition: ${course.courseName}",
                        subtitle = course.institutionName,
                        city = course.city,
                        valueAmount = -course.tuitionCost,
                        monthlyYield = 0L,
                        details = "Academic enrollment fee."
                    )
                )
                _snackbarMessage.value = "Enrolled in ${course.courseName}!"
            }
        }
    }

    fun advanceCourseWork(profile: PlayerProfile, record: AcademicRecord, isExamAttempt: Boolean) {
        viewModelScope.launch {
            if (profile.energy < 10L) {
                _snackbarMessage.value = "Low energy! Rest on Home Dashboard first."
                return@launch
            }
            val progressDelta = if (isExamAttempt) (100L - record.progressPercent).coerceAtLeast(25L) else 30L
            val examScore = if (isExamAttempt) {
                (72L + (profile.codingSkill + profile.communicationSkill) / 10L).coerceIn(68L, 98L)
            } else {
                record.examScore.coerceAtLeast(75L)
            }
            repository.updateAcademicProgress(
                record = record,
                progressDelta = progressDelta,
                assignmentDelta = if (isExamAttempt) 1L else 1L,
                examScore = examScore,
                simDay = profile.simDay
            ).onSuccess { updated ->
                repository.updateProfileFields(
                    mapOf(
                        "energy" to (profile.energy - 10L).coerceAtLeast(5L),
                        "codingSkill" to (profile.codingSkill + 4L).coerceAtMost(100L),
                        "communicationSkill" to (profile.communicationSkill + 3L).coerceAtMost(100L),
                        "leadershipSkill" to (profile.leadershipSkill + 3L).coerceAtMost(100L),
                        "financeSkill" to (profile.financeSkill + 3L).coerceAtMost(100L),
                        "medicalSkill" to (profile.medicalSkill + 3L).coerceAtMost(100L),
                        "educationLevel" to if (updated.completed) "Certified: ${updated.courseName.take(36)}" else profile.educationLevel
                    )
                )
                if (updated.completed) {
                    repository.addPhoneMessage(
                        PhoneMessage(
                            userId = currentUserId,
                            appChannel = AppChannel.EMAIL.name,
                            senderName = updated.institutionName,
                            senderType = CharacterIdentityType.ORGANIZATION.name,
                            subject = "Virtual Achievement Certificate Issued",
                            body = "Certificate ID ${updated.certificateCode} issued for ${updated.courseName} (Exam: ${updated.examScore}%). View or export in the Life tab.",
                            unread = true,
                            timestampLabel = "Day ${profile.simDay}"
                        )
                    )
                    _snackbarMessage.value = "Course completed! Virtual Certificate ${updated.certificateCode} generated."
                } else {
                    _snackbarMessage.value = "Coursework logged (${updated.progressPercent}% complete)."
                }
            }
        }
    }

    // --- FAMILY ---
    fun spendTimeWithFamily(profile: PlayerProfile, member: FamilyMember, interactionTitle: String) {
        viewModelScope.launch {
            repository.interactWithFamilyMember(
                member = member,
                deltaRelationship = 6L,
                newActivity = interactionTitle
            ).onSuccess {
                repository.updateProfileFields(
                    mapOf(
                        "happiness" to (profile.happiness + 6L).coerceAtMost(100L),
                        "mood" to (profile.mood + 6L).coerceAtMost(100L)
                    )
                )
                _snackbarMessage.value = "$interactionTitle with ${member.fullName} (+6 Relationship)."
            }
        }
    }

    fun addDescendant(profile: PlayerProfile, childName: String) {
        if (childName.trim().length < 2) return
        viewModelScope.launch {
            val child = FamilyMember(
                userId = currentUserId,
                fullName = childName.trim(),
                relationType = RelationType.CHILD.name,
                generationLevel = 1L,
                ageYears = 1L,
                occupation = "Infant / Next Generation",
                personality = "Bright & Expressive",
                currentActivity = "Growing up in ${profile.currentCity}",
                relationshipScore = 95L,
                familyHistory = "Next-generation heir of ${profile.characterName}'s legacy.",
                birthCity = profile.currentCity
            )
            repository.addFamilyMember(child).onSuccess {
                repository.updateProfileFields(
                    mapOf("happiness" to (profile.happiness + 15L).coerceAtMost(100L))
                )
                _snackbarMessage.value = "Welcomed ${child.fullName} into your family lineage!"
            }
        }
    }

    // --- SMARTPHONE ECOSYSTEM (BANK, REAL ESTATE, SHOP, BUSINESS, SOCIAL, GALLERY, SAFETY) ---
    fun transferFunds(profile: PlayerProfile, depositToBank: Boolean, amount: Long) {
        if (amount <= 0L) return
        viewModelScope.launch {
            if (depositToBank && profile.cashBalance < amount) {
                _snackbarMessage.value = "Not enough cash on hand."
                return@launch
            }
            if (!depositToBank && profile.bankBalance < amount) {
                _snackbarMessage.value = "Insufficient bank balance."
                return@launch
            }
            val nextCash = if (depositToBank) profile.cashBalance - amount else profile.cashBalance + amount
            val nextBank = if (depositToBank) profile.bankBalance + amount else profile.bankBalance - amount
            repository.updateProfileFields(
                mapOf("cashBalance" to nextCash, "bankBalance" to nextBank)
            ).onSuccess {
                repository.addAsset(
                    VirtualAsset(
                        userId = currentUserId,
                        assetType = AssetType.BANK_TX.name,
                        title = if (depositToBank) "Cash Deposit" else "ATM Withdrawal",
                        subtitle = "Vista National Bank",
                        city = profile.currentCity,
                        valueAmount = if (depositToBank) amount else -amount,
                        monthlyYield = 0L,
                        details = "Manual wallet/bank transfer."
                    )
                )
                _snackbarMessage.value = "Transferred $${amount}."
            }
        }
    }

    fun purchaseProperty(profile: PlayerProfile, listing: PropertyListing) {
        viewModelScope.launch {
            if (profile.bankBalance < listing.price) {
                _snackbarMessage.value = "Need $${listing.price} in bank to acquire ${listing.title}."
                return@launch
            }
            repository.updateProfileFields(
                mapOf(
                    "bankBalance" to (profile.bankBalance - listing.price),
                    "mood" to (profile.mood + listing.moodBonus).coerceAtMost(100L),
                    "socialStatus" to (profile.socialStatus + 8L).coerceAtMost(100L)
                )
            ).onSuccess {
                repository.addAsset(
                    VirtualAsset(
                        userId = currentUserId,
                        assetType = AssetType.PROPERTY.name,
                        title = listing.title,
                        subtitle = "${listing.neighborhood}, ${listing.city}",
                        city = listing.city,
                        valueAmount = listing.price,
                        monthlyYield = listing.monthlyRentOrYield,
                        details = listing.description
                    )
                )
                _snackbarMessage.value = "Acquired ${listing.title} (+$${listing.monthlyRentOrYield}/mo yield)!"
            }
        }
    }

    fun purchaseShopItem(profile: PlayerProfile, item: ShopItem) {
        viewModelScope.launch {
            if (profile.bankBalance < item.price) {
                _snackbarMessage.value = "Insufficient bank balance for ${item.title}."
                return@launch
            }
            val updates = mutableMapOf<String, Any>("bankBalance" to (profile.bankBalance - item.price))
            when (item.effectType) {
                "CODING" -> updates["codingSkill"] = (profile.codingSkill + 8L).coerceAtMost(100L)
                "FINANCE" -> updates["financeSkill"] = (profile.financeSkill + 8L).coerceAtMost(100L)
                "HEALTH" -> {
                    updates["health"] = (profile.health + 18L).coerceAtMost(100L)
                    updates["energy"] = (profile.energy + 15L).coerceAtMost(100L)
                }
                "COMMUNICATION" -> {
                    updates["communicationSkill"] = (profile.communicationSkill + 8L).coerceAtMost(100L)
                    updates["leadershipSkill"] = (profile.leadershipSkill + 6L).coerceAtMost(100L)
                }
                "MOOD" -> {
                    updates["mood"] = (profile.mood + 14L).coerceAtMost(100L)
                    updates["socialStatus"] = (profile.socialStatus + 10L).coerceAtMost(100L)
                }
            }
            repository.updateProfileFields(updates).onSuccess {
                repository.addAsset(
                    VirtualAsset(
                        userId = currentUserId,
                        assetType = AssetType.PURCHASE.name,
                        title = item.title,
                        subtitle = item.benefitLabel,
                        city = profile.currentCity,
                        valueAmount = item.price,
                        monthlyYield = 0L,
                        details = "Category: ${item.category}"
                    )
                )
                _snackbarMessage.value = "Purchased ${item.title} (${item.benefitLabel})."
            }
        }
    }

    fun launchBusiness(profile: PlayerProfile, name: String, sector: String) {
        val cleanName = name.trim()
        if (cleanName.length < 3) return
        val startupCost = 2500L
        viewModelScope.launch {
            if (profile.bankBalance < startupCost) {
                _snackbarMessage.value = "Need $$startupCost startup capital in bank."
                return@launch
            }
            repository.updateProfileFields(
                mapOf(
                    "bankBalance" to (profile.bankBalance - startupCost),
                    "leadershipSkill" to (profile.leadershipSkill + 5L).coerceAtMost(100L),
                    "financeSkill" to (profile.financeSkill + 5L).coerceAtMost(100L),
                    "socialStatus" to (profile.socialStatus + 6L).coerceAtMost(100L)
                )
            ).onSuccess {
                repository.addAsset(
                    VirtualAsset(
                        userId = currentUserId,
                        assetType = AssetType.BUSINESS.name,
                        title = cleanName,
                        subtitle = "$sector Venture • ${profile.currentCity}",
                        city = profile.currentCity,
                        valueAmount = startupCost,
                        monthlyYield = 950L,
                        details = "Active locally managed enterprise generating monthly revenue."
                    )
                )
                _snackbarMessage.value = "Launched $cleanName (+$950/mo projected yield)!"
            }
        }
    }

    fun sendPhoneMessage(channel: AppChannel, recipientOrSender: String, subject: String, body: String, senderType: CharacterIdentityType) {
        if (body.isBlank()) return
        viewModelScope.launch {
            repository.addPhoneMessage(
                PhoneMessage(
                    userId = currentUserId,
                    appChannel = channel.name,
                    senderName = recipientOrSender.ifBlank { "Vista Contact" },
                    senderType = senderType.name,
                    subject = subject.ifBlank { channel.name },
                    body = body.trim().take(500),
                    unread = false,
                    timestampLabel = "Just now"
                )
            ).onSuccess {
                _snackbarMessage.value = "Sent via ${channel.name}."
            }
        }
    }

    fun markMessageRead(msg: PhoneMessage) {
        if (!msg.unread) return
        viewModelScope.launch {
            repository.markMessageRead(msg.id)
        }
    }

    fun updatePlayerAvatar(profile: PlayerProfile, uriString: String) {
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("avatarUri" to uriString.take(500))).onSuccess {
                repository.addAsset(
                    VirtualAsset(
                        userId = currentUserId,
                        assetType = AssetType.GALLERY_PHOTO.name,
                        title = "Profile Portrait Snapshot",
                        subtitle = "Day ${profile.simDay} • ${profile.currentCity}",
                        city = profile.currentCity,
                        valueAmount = 0L,
                        monthlyYield = 0L,
                        details = uriString.take(400)
                    )
                )
                _snackbarMessage.value = "Profile photo updated via Android Photo Picker."
            }
        }
    }

    fun togglePublicDirectory(profile: PlayerProfile, discoverable: Boolean) {
        viewModelScope.launch {
            repository.syncPublicPlayerCard(profile, discoverable).onSuccess {
                _snackbarMessage.value = if (discoverable) {
                    "Visible in Real Registered Players directory."
                } else {
                    "Hidden from public player directory."
                }
            }
        }
    }

    fun blockOrReportTarget(targetId: String, targetName: String, actionType: String, reason: String) {
        viewModelScope.launch {
            repository.submitSafetyReport(targetId, targetName, actionType, reason).onSuccess {
                _snackbarMessage.value = if (actionType == "BLOCK") {
                    "Blocked $targetName."
                } else {
                    "Moderation report submitted for $targetName."
                }
            }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteAllUserData()
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "All cloud simulation records deleted."
                onComplete()
            }.onFailure {
                _snackbarMessage.value = it.unwrapFirestoreMessage("Could not delete cloud data.")
            }
        }
    }
}
