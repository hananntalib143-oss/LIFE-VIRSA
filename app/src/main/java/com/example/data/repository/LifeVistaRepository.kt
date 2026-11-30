package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.CachedPlaceEntity
import com.example.data.local.WorldPlaceDao
import com.example.data.model.AcademicRecord
import com.example.data.model.AppChannel
import com.example.data.model.ApplicationStatus
import com.example.data.model.AssetType
import com.example.data.model.CareerApplication
import com.example.data.model.CharacterIdentityType
import com.example.data.model.EducationLevel
import com.example.data.model.FamilyMember
import com.example.data.model.LifeResponsibility
import com.example.data.model.PhoneMessage
import com.example.data.model.PlayerProfile
import com.example.data.model.PublicPlayer
import com.example.data.model.RelationType
import com.example.data.model.ResponsibilityCategory
import com.example.data.model.SafetyReport
import com.example.data.model.VirtualAsset
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.maps.NominatimApiService
import com.example.maps.PlaceCategory
import com.example.maps.WorldCatalog
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LifeVistaRepository(
    private val db: FirebaseFirestore,
    private val worldPlaceDao: WorldPlaceDao,
    private val nominatimApi: NominatimApiService,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, worldPlaceDao: WorldPlaceDao) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        worldPlaceDao = worldPlaceDao,
        nominatimApi = NominatimApiService.create()
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing LIFE VISTA.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    // --- WORLD GEOGRAPHY (ROOM + LIVE NOMINATIM) ---

    suspend fun ensureWorldPlacesSeeded() {
        if (worldPlaceDao.count() == 0) {
            worldPlaceDao.insertAll(WorldCatalog.curatedPlaces)
        }
    }

    fun observeAllPlaces(): Flow<List<CachedPlaceEntity>> = worldPlaceDao.observeAllPlaces()

    suspend fun searchLivePlaces(query: String): Result<List<CachedPlaceEntity>> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return Result.success(emptyList())
        return try {
            val results = nominatimApi.searchPlaces(trimmed)
            val mapped = results.mapNotNull { dto ->
                val lat = dto.lat.toDoubleOrNull() ?: return@mapNotNull null
                val lon = dto.lon.toDoubleOrNull() ?: return@mapNotNull null
                val title = dto.name?.takeIf { it.isNotBlank() }
                    ?: dto.displayName.substringBefore(",").trim()
                val cityName = dto.address?.city ?: dto.address?.town ?: dto.address?.village ?: "Global"
                val cat = when (dto.category?.lowercase()) {
                    "amenity" -> when (dto.type?.lowercase()) {
                        "university", "college", "school", "library" -> PlaceCategory.EDUCATION
                        "hospital", "clinic", "pharmacy" -> PlaceCategory.HEALTHCARE
                        "bank", "restaurant", "marketplace" -> PlaceCategory.BUSINESS
                        else -> PlaceCategory.CIVIC
                    }
                    "aeroway", "railway" -> PlaceCategory.TRANSPORTATION
                    "leisure", "tourism" -> PlaceCategory.RECREATION
                    else -> PlaceCategory.CIVIC
                }
                CachedPlaceEntity(
                    placeId = "osm_${dto.placeId}",
                    name = title,
                    category = cat.name,
                    subCategory = dto.type?.replaceFirstChar { it.uppercase() } ?: "Place",
                    continent = "Global",
                    country = dto.address?.country ?: "International",
                    provinceOrState = dto.address?.state ?: "Region",
                    district = cityName,
                    city = cityName,
                    neighborhood = dto.address?.suburb ?: cityName,
                    address = dto.displayName,
                    latitude = lat,
                    longitude = lon,
                    phone = "Not provided by OSM",
                    website = "Not listed",
                    operatingHours = "Check local listing",
                    attribution = "Live search via OpenStreetMap Nominatim",
                    hasSimulatedInterior = false,
                    simulatedSummary = "Verified real-world coordinates. No custom simulated interior built for this external location yet."
                )
            }
            if (mapped.isNotEmpty()) {
                worldPlaceDao.insertAll(mapped)
            }
            Result.success(mapped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- REALTIME FIRESTORE STREAMS ---

    fun observePlayerProfile(uid: String): Flow<PlayerProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeFamily(uid: String): Flow<List<FamilyMember>> = flow {
        val path = "users/$uid/family"
        emitAll(
            db.collection("users").document(uid).collection("family")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<FamilyMember> { it.generationLevel }.thenByDescending { it.ageYears })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeResponsibilities(uid: String): Flow<List<LifeResponsibility>> = flow {
        val path = "users/$uid/responsibilities"
        emitAll(
            db.collection("users").document(uid).collection("responsibilities")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LifeResponsibility::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<LifeResponsibility> { it.completed }.thenBy { it.priority })
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeApplications(uid: String): Flow<List<CareerApplication>> = flow {
        val path = "users/$uid/applications"
        emitAll(
            db.collection("users").document(uid).collection("applications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CareerApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAcademics(uid: String): Flow<List<AcademicRecord>> = flow {
        val path = "users/$uid/academics"
        emitAll(
            db.collection("users").document(uid).collection("academics")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AcademicRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAssets(uid: String): Flow<List<VirtualAsset>> = flow {
        val path = "users/$uid/assets"
        emitAll(
            db.collection("users").document(uid).collection("assets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VirtualAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMessages(uid: String): Flow<List<PhoneMessage>> = flow {
        val path = "users/$uid/messages"
        emitAll(
            db.collection("users").document(uid).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PhoneMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSafetyReports(uid: String): Flow<List<SafetyReport>> = flow {
        val path = "users/$uid/safety_reports"
        emitAll(
            db.collection("users").document(uid).collection("safety_reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePublicPlayers(uid: String): Flow<List<PublicPlayer>> = flow {
        val path = "public_players"
        emitAll(
            db.collection("public_players")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- BOOTSTRAP NEW CHARACTER & FAMILY LINEAGE ---

    suspend fun bootstrapNewCharacter(
        characterName: String,
        originCity: String,
        startingTrack: String,
        publicDiscoverable: Boolean
    ): Result<Unit> {
        val cleanName = characterName.trim().take(60)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Character name must be at least 2 characters."))
        }
        val cityConfig = WorldCatalog.findCityConfig(originCity)
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path

            val surname = cleanName.substringAfterLast(" ", "Tariq")
            val isTech = startingTrack == "Technology"
            val isMedical = startingTrack == "Healthcare"
            val isBusiness = startingTrack == "Business"

            val profile = PlayerProfile(
                userId = uid,
                characterName = cleanName,
                ageYears = 22L,
                birthCity = cityConfig.city,
                birthCountry = cityConfig.country,
                currentCity = cityConfig.city,
                currentCountry = cityConfig.country,
                occupation = when {
                    isTech -> "Software Intern"
                    isMedical -> "Clinical Trainee"
                    isBusiness -> "Venture Associate"
                    else -> "University Graduate"
                },
                educationLevel = "Bachelor's Track",
                currentActivity = "Settling into ${cityConfig.neighborhoods.firstOrNull() ?: cityConfig.city}",
                generalCondition = "Energized",
                weatherSummary = cityConfig.defaultWeather,
                simDay = 1L,
                simTimeLabel = "09:00 AM",
                health = 90L,
                energy = 88L,
                mood = 84L,
                happiness = 82L,
                socialStatus = 56L,
                cashBalance = 1400L,
                bankBalance = 12500L,
                monthlySalary = 1800L,
                monthlyExpenses = 950L,
                codingSkill = if (isTech) 52L else 34L,
                leadershipSkill = if (isBusiness) 48L else 34L,
                communicationSkill = 46L,
                financeSkill = if (isBusiness) 50L else 32L,
                medicalSkill = if (isMedical) 46L else 22L,
                publicDiscoverable = publicDiscoverable,
                savedLocationIds = listOf(WorldCatalog.curatedPlaces.first { it.city == cityConfig.city }.placeId),
                favoriteLocationIds = emptyList()
            )

            val batch = db.batch()
            batch.set(userRef, profile.toCreateMap())

            val familySeeds = listOf(
                FamilyMember(
                    userId = uid,
                    fullName = "Haji Ibrahim $surname",
                    relationType = RelationType.GRANDPARENT.name,
                    generationLevel = -2L,
                    ageYears = 74L,
                    occupation = "Retired Educator",
                    personality = "Wise & Measured",
                    currentActivity = "Tending the courtyard orchard",
                    relationshipScore = 88L,
                    familyHistory = "Founded the family library in ${cityConfig.city} and taught three decades of civic history.",
                    birthCity = cityConfig.city
                ),
                FamilyMember(
                    userId = uid,
                    fullName = "Tariq $surname",
                    relationType = RelationType.PARENT.name,
                    generationLevel = -1L,
                    ageYears = 51L,
                    occupation = "Civil Engineer",
                    personality = "Principled & Supportive",
                    currentActivity = "Reviewing municipal bridge plans",
                    relationshipScore = 85L,
                    familyHistory = "Built regional roads across ${cityConfig.provinceOrState} while prioritizing family education.",
                    birthCity = cityConfig.city
                ),
                FamilyMember(
                    userId = uid,
                    fullName = "Saima $surname",
                    relationType = RelationType.PARENT.name,
                    generationLevel = -1L,
                    ageYears = 47L,
                    occupation = "School Principal",
                    personality = "Warm & Organized",
                    currentActivity = "Preparing faculty schedule",
                    relationshipScore = 90L,
                    familyHistory = "Known across ${cityConfig.city} for mentoring scholarship students.",
                    birthCity = cityConfig.city
                ),
                FamilyMember(
                    userId = uid,
                    fullName = "Amina $surname",
                    relationType = RelationType.SIBLING.name,
                    generationLevel = 0L,
                    ageYears = 19L,
                    occupation = "Pre-Med Student",
                    personality = "Curious & Witty",
                    currentActivity = "Studying anatomy notes",
                    relationshipScore = 82L,
                    familyHistory = "Aspiring physician who loves weekend walks near ${cityConfig.riverOrFeatureName}.",
                    birthCity = cityConfig.city
                )
            )
            familySeeds.forEach { member ->
                val ref = userRef.collection("family").document()
                batch.set(ref, member.toCreateMap())
            }

            val tasks = listOf(
                LifeResponsibility(
                    userId = uid,
                    title = "Morning Campus Orientation",
                    category = ResponsibilityCategory.CLASS.name,
                    scheduledTime = "10:30 AM",
                    locationName = "${cityConfig.city} Academic Hub",
                    completed = false,
                    priority = 1L
                ),
                LifeResponsibility(
                    userId = uid,
                    title = "Evening Family Dinner",
                    category = ResponsibilityCategory.FAMILY.name,
                    scheduledTime = "07:30 PM",
                    locationName = "${cityConfig.neighborhoods.firstOrNull() ?: cityConfig.city} Home",
                    completed = false,
                    priority = 2L
                ),
                LifeResponsibility(
                    userId = uid,
                    title = "Monthly Utilities Settlement",
                    category = ResponsibilityCategory.BILL.name,
                    scheduledTime = "Day 1 Due",
                    locationName = "Vista Bank App",
                    completed = false,
                    priority = 2L
                )
            )
            tasks.forEach { task ->
                batch.set(userRef.collection("responsibilities").document(), task.toCreateMap())
            }

            val starterCourse = AcademicRecord(
                userId = uid,
                institutionName = if (cityConfig.city == "Attock") "COMSATS University Islamabad - Attock Campus" else "National University of Sciences & Technology (NUST)",
                institutionCity = cityConfig.city,
                level = EducationLevel.UNIVERSITY.name,
                courseName = "Foundations of Civic & Digital Systems",
                subjectArea = startingTrack,
                progressPercent = 40L,
                attendancePercent = 95L,
                examScore = 0L,
                assignmentsDone = 2L,
                completed = false,
                certificateCode = "",
                completionDateLabel = ""
            )
            batch.set(userRef.collection("academics").document(), starterCourse.toCreateMap())

            val welcomeBank = VirtualAsset(
                userId = uid,
                assetType = AssetType.BANK_TX.name,
                title = "Family Heritage Endowment",
                subtitle = "Initial Deposit • Vista National Bank",
                city = cityConfig.city,
                valueAmount = 12500L,
                monthlyYield = 0L,
                details = "Starting savings established by your family in ${cityConfig.city}."
            )
            batch.set(userRef.collection("assets").document(), welcomeBank.toCreateMap())

            val starterMsgs = listOf(
                PhoneMessage(
                    userId = uid,
                    appChannel = AppChannel.SMS.name,
                    senderName = "Saima $surname (Mother)",
                    senderType = CharacterIdentityType.NPC.name,
                    subject = "Dinner tonight",
                    body = "We are proud of your new chapter in ${cityConfig.city}. Come by at 7:30 PM when you finish exploring!",
                    unread = true,
                    timestampLabel = "09:05 AM"
                ),
                PhoneMessage(
                    userId = uid,
                    appChannel = AppChannel.EMAIL.name,
                    senderName = "LIFE VISTA Civic Registry",
                    senderType = CharacterIdentityType.ORGANIZATION.name,
                    subject = "Welcome to LIFE VISTA World Network",
                    body = "Your persistent citizen profile is active. Real-world places on the map link to simulated campuses, clinics, and career hubs.",
                    unread = true,
                    timestampLabel = "Day 1"
                ),
                PhoneMessage(
                    userId = uid,
                    appChannel = AppChannel.SOCIAL.name,
                    senderName = "Hamza Raza • Simulated Citizen",
                    senderType = CharacterIdentityType.NPC.name,
                    subject = cityConfig.city,
                    body = "Beautiful morning light over ${cityConfig.riverOrFeatureName}. Great day for a walk or a new project.",
                    unread = false,
                    timestampLabel = "1h ago"
                )
            )
            starterMsgs.forEach { msg ->
                batch.set(userRef.collection("messages").document(), msg.toCreateMap())
            }

            if (publicDiscoverable) {
                val pubRef = db.collection("public_players").document(uid)
                val pub = PublicPlayer(
                    userId = uid,
                    displayName = cleanName,
                    city = cityConfig.city,
                    country = cityConfig.country,
                    occupation = profile.occupation,
                    socialStatus = profile.socialStatus,
                    discoverable = true
                )
                batch.set(pubRef, pub.toCreateMap())
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- PLAYER MUTATIONS ---

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPublicPlayerCard(profile: PlayerProfile, discoverable: Boolean): Result<Unit> {
        var path = "public_players/unknown"
        return try {
            val uid = requireUserId()
            val pubRef = db.collection("public_players").document(uid)
            path = pubRef.path
            val existing = pubRef.get().await()
            if (existing.exists()) {
                pubRef.update(
                    mapOf(
                        "displayName" to profile.characterName.take(60),
                        "city" to profile.currentCity.take(80),
                        "country" to profile.currentCountry.take(80),
                        "occupation" to profile.occupation.take(80),
                        "socialStatus" to profile.socialStatus.coerceIn(0L, 100L),
                        "discoverable" to discoverable,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val pub = PublicPlayer(
                    userId = uid,
                    displayName = profile.characterName,
                    city = profile.currentCity,
                    country = profile.currentCountry,
                    occupation = profile.occupation,
                    socialStatus = profile.socialStatus,
                    discoverable = discoverable
                )
                pubRef.set(pub.toCreateMap()).await()
            }
            updateProfileFields(mapOf("publicDiscoverable" to discoverable))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleResponsibility(itemId: String, completed: Boolean): Result<Unit> {
        var path = "users/unknown/responsibilities/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("responsibilities").document(itemId)
            path = ref.path
            ref.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addResponsibility(responsibility: LifeResponsibility): Result<Unit> {
        var path = "users/unknown/responsibilities"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("responsibilities").document()
            path = ref.path
            ref.set(responsibility.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun interactWithFamilyMember(
        member: FamilyMember,
        deltaRelationship: Long,
        newActivity: String
    ): Result<Unit> {
        var path = "users/unknown/family/${member.id}"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank())
            val ref = db.collection("users").document(uid).collection("family").document(member.id)
            path = ref.path
            val nextScore = (member.relationshipScore + deltaRelationship).coerceIn(0L, 100L)
            ref.update(
                mapOf(
                    "relationshipScore" to nextScore,
                    "currentActivity" to newActivity.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addFamilyMember(member: FamilyMember): Result<Unit> {
        var path = "users/unknown/family"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("family").document()
            path = ref.path
            ref.set(member.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCareerOutcome(application: CareerApplication): Result<Unit> {
        var path = "users/unknown/applications"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("applications").document()
            path = ref.path
            ref.set(application.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun enrollCourse(record: AcademicRecord): Result<Unit> {
        var path = "users/unknown/academics"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("academics").document()
            path = ref.path
            ref.set(record.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAcademicProgress(
        record: AcademicRecord,
        progressDelta: Long,
        assignmentDelta: Long,
        examScore: Long?,
        simDay: Long
    ): Result<AcademicRecord> {
        var path = "users/unknown/academics/${record.id}"
        return try {
            val uid = requireUserId()
            require(record.id.isNotBlank())
            val ref = db.collection("users").document(uid).collection("academics").document(record.id)
            path = ref.path
            val newProgress = (record.progressPercent + progressDelta).coerceIn(0L, 100L)
            val newAssignments = (record.assignmentsDone + assignmentDelta).coerceIn(0L, 50L)
            val newExam = examScore?.coerceIn(0L, 100L) ?: record.examScore
            val isCompleted = newProgress >= 100L && newExam >= 60L
            val certCode = if (isCompleted && record.certificateCode.isBlank()) {
                "LV-CERT-${UUID.randomUUID().toString().take(8).uppercase()}"
            } else {
                record.certificateCode
            }
            val dateLabel = if (isCompleted && record.completionDateLabel.isBlank()) {
                "Day $simDay • 2026"
            } else {
                record.completionDateLabel
            }

            ref.update(
                mapOf(
                    "progressPercent" to newProgress,
                    "attendancePercent" to (record.attendancePercent + 1L).coerceAtMost(100L),
                    "assignmentsDone" to newAssignments,
                    "examScore" to newExam,
                    "completed" to isCompleted,
                    "certificateCode" to certCode,
                    "completionDateLabel" to dateLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                record.copy(
                    progressPercent = newProgress,
                    assignmentsDone = newAssignments,
                    examScore = newExam,
                    completed = isCompleted,
                    certificateCode = certCode,
                    completionDateLabel = dateLabel
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addAsset(asset: VirtualAsset): Result<Unit> {
        var path = "users/unknown/assets"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("assets").document()
            path = ref.path
            ref.set(asset.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPhoneMessage(message: PhoneMessage): Result<Unit> {
        var path = "users/unknown/messages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("messages").document()
            path = ref.path
            ref.set(message.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMessageRead(msgId: String): Result<Unit> {
        var path = "users/unknown/messages/$msgId"
        return try {
            val uid = requireUserId()
            require(msgId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("messages").document(msgId)
            path = ref.path
            ref.update(mapOf("unread" to false, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSafetyReport(targetId: String, targetName: String, actionType: String, reason: String): Result<Unit> {
        var path = "users/unknown/safety_reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("safety_reports").document()
            path = ref.path
            val report = SafetyReport(
                userId = uid,
                targetId = targetId.ifBlank { "unknown_target" },
                targetName = targetName.ifBlank { "User" },
                actionType = actionType,
                reason = reason.ifBlank { "User privacy / safety preference" }
            )
            ref.set(report.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val subCollections = listOf(
                "family",
                "responsibilities",
                "applications",
                "academics",
                "assets",
                "messages",
                "safety_reports"
            )
            for (sub in subCollections) {
                val docs = userRef.collection(sub).get().await()
                if (!docs.isEmpty) {
                    val batch = db.batch()
                    docs.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            val pubRef = db.collection("public_players").document(uid)
            if (pubRef.get().await().exists()) {
                pubRef.delete().await()
            }
            if (userRef.get().await().exists()) {
                userRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
