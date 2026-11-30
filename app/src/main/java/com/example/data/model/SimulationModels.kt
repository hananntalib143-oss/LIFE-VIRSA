package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    val userId: String = "",
    val characterName: String = "",
    val ageYears: Long = 22L,
    val birthCity: String = "Attock",
    val birthCountry: String = "Pakistan",
    val currentCity: String = "Attock",
    val currentCountry: String = "Pakistan",
    val occupation: String = "University Graduate",
    val educationLevel: String = "Bachelor's Track",
    val currentActivity: String = "Starting a new chapter",
    val generalCondition: String = "Balanced",
    val weatherSummary: String = "Clear • 24°C",
    val simDay: Long = 1L,
    val simTimeLabel: String = "08:30 AM",
    val health: Long = 88L,
    val energy: Long = 90L,
    val mood: Long = 82L,
    val happiness: Long = 80L,
    val socialStatus: Long = 52L,
    val cashBalance: Long = 1200L,
    val bankBalance: Long = 8500L,
    val monthlySalary: Long = 0L,
    val monthlyExpenses: Long = 950L,
    val codingSkill: Long = 38L,
    val leadershipSkill: Long = 32L,
    val communicationSkill: Long = 45L,
    val financeSkill: Long = 30L,
    val medicalSkill: Long = 20L,
    val avatarUri: String? = null,
    val publicDiscoverable: Boolean = false,
    val savedLocationIds: List<String> = emptyList(),
    val favoriteLocationIds: List<String> = emptyList(),
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("characterName", characterName.trim().take(60))
        put("ageYears", ageYears.coerceIn(0L, 120L))
        put("birthCity", birthCity.take(80))
        put("birthCountry", birthCountry.take(80))
        put("currentCity", currentCity.take(80))
        put("currentCountry", currentCountry.take(80))
        put("occupation", occupation.take(80))
        put("educationLevel", educationLevel.take(80))
        put("currentActivity", currentActivity.take(120))
        put("generalCondition", generalCondition.take(60))
        put("weatherSummary", weatherSummary.take(80))
        put("simDay", simDay.coerceAtLeast(1L))
        put("simTimeLabel", simTimeLabel.take(40))
        put("health", health.coerceIn(0L, 100L))
        put("energy", energy.coerceIn(0L, 100L))
        put("mood", mood.coerceIn(0L, 100L))
        put("happiness", happiness.coerceIn(0L, 100L))
        put("socialStatus", socialStatus.coerceIn(0L, 100L))
        put("cashBalance", cashBalance.coerceAtLeast(0L))
        put("bankBalance", bankBalance)
        put("monthlySalary", monthlySalary.coerceAtLeast(0L))
        put("monthlyExpenses", monthlyExpenses.coerceAtLeast(0L))
        put("codingSkill", codingSkill.coerceIn(0L, 100L))
        put("leadershipSkill", leadershipSkill.coerceIn(0L, 100L))
        put("communicationSkill", communicationSkill.coerceIn(0L, 100L))
        put("financeSkill", financeSkill.coerceIn(0L, 100L))
        put("medicalSkill", medicalSkill.coerceIn(0L, 100L))
        avatarUri?.takeIf { it.isNotBlank() }?.let { put("avatarUri", it.take(500)) }
        put("publicDiscoverable", publicDiscoverable)
        put("savedLocationIds", savedLocationIds.take(50))
        put("favoriteLocationIds", favoriteLocationIds.take(50))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

enum class RelationType {
    PARENT, SIBLING, GRANDPARENT, EXTENDED, CHILD, SPOUSE;

    companion object {
        fun safeValueOf(raw: String): RelationType =
            entries.firstOrNull { it.name == raw } ?: EXTENDED
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val relationType: String = RelationType.PARENT.name,
    val generationLevel: Long = -1L,
    val ageYears: Long = 45L,
    val occupation: String = "",
    val personality: String = "",
    val currentActivity: String = "",
    val relationshipScore: Long = 75L,
    val familyHistory: String = "",
    val birthCity: String = "Attock",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "fullName" to fullName.take(80),
        "relationType" to RelationType.safeValueOf(relationType).name,
        "generationLevel" to generationLevel.coerceIn(-2L, 2L),
        "ageYears" to ageYears.coerceIn(0L, 120L),
        "occupation" to occupation.take(80),
        "personality" to personality.take(80),
        "currentActivity" to currentActivity.take(120),
        "relationshipScore" to relationshipScore.coerceIn(0L, 100L),
        "familyHistory" to familyHistory.take(400),
        "birthCity" to birthCity.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class ResponsibilityCategory {
    WORK, CLASS, FAMILY, BILL, BUSINESS, APPOINTMENT;

    companion object {
        fun safeValueOf(raw: String): ResponsibilityCategory =
            entries.firstOrNull { it.name == raw } ?: APPOINTMENT
    }
}

@Keep
@IgnoreExtraProperties
data class LifeResponsibility(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ResponsibilityCategory.WORK.name,
    val scheduledTime: String = "10:00 AM",
    val locationName: String = "City Center",
    val completed: Boolean = false,
    val priority: Long = 2L,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "title" to title.take(120),
        "category" to ResponsibilityCategory.safeValueOf(category).name,
        "scheduledTime" to scheduledTime.take(40),
        "locationName" to locationName.take(100),
        "completed" to completed,
        "priority" to priority.coerceIn(1L, 3L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class ApplicationStatus {
    APPLIED, INTERVIEWING, OFFERED, HIRED, REJECTED;

    companion object {
        fun safeValueOf(raw: String): ApplicationStatus =
            entries.firstOrNull { it.name == raw } ?: APPLIED
    }
}

@Keep
@IgnoreExtraProperties
data class CareerApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val companyName: String = "",
    val category: String = "",
    val city: String = "",
    val salaryAnnual: Long = 0L,
    val status: String = ApplicationStatus.APPLIED.name,
    val interviewScore: Long = 0L,
    val feedback: String = "",
    val resumeSummary: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "jobId" to jobId.take(60),
        "jobTitle" to jobTitle.take(100),
        "companyName" to companyName.take(100),
        "category" to category.take(60),
        "city" to city.take(80),
        "salaryAnnual" to salaryAnnual.coerceAtLeast(0L),
        "status" to ApplicationStatus.safeValueOf(status).name,
        "interviewScore" to interviewScore.coerceIn(0L, 100L),
        "feedback" to feedback.take(500),
        "resumeSummary" to resumeSummary.take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class EducationLevel {
    SCHOOL, COLLEGE, UNIVERSITY, INSTITUTE;

    companion object {
        fun safeValueOf(raw: String): EducationLevel =
            entries.firstOrNull { it.name == raw } ?: UNIVERSITY
    }
}

@Keep
@IgnoreExtraProperties
data class AcademicRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val institutionName: String = "",
    val institutionCity: String = "",
    val level: String = EducationLevel.UNIVERSITY.name,
    val courseName: String = "",
    val subjectArea: String = "",
    val progressPercent: Long = 0L,
    val attendancePercent: Long = 100L,
    val examScore: Long = 0L,
    val assignmentsDone: Long = 0L,
    val completed: Boolean = false,
    val certificateCode: String = "",
    val completionDateLabel: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "institutionName" to institutionName.take(120),
        "institutionCity" to institutionCity.take(80),
        "level" to EducationLevel.safeValueOf(level).name,
        "courseName" to courseName.take(120),
        "subjectArea" to subjectArea.take(80),
        "progressPercent" to progressPercent.coerceIn(0L, 100L),
        "attendancePercent" to attendancePercent.coerceIn(0L, 100L),
        "examScore" to examScore.coerceIn(0L, 100L),
        "assignmentsDone" to assignmentsDone.coerceIn(0L, 50L),
        "completed" to completed,
        "certificateCode" to certificateCode.take(64),
        "completionDateLabel" to completionDateLabel.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class AssetType {
    PROPERTY, BUSINESS, PURCHASE, BANK_TX, GALLERY_PHOTO;

    companion object {
        fun safeValueOf(raw: String): AssetType =
            entries.firstOrNull { it.name == raw } ?: PURCHASE
    }
}

@Keep
@IgnoreExtraProperties
data class VirtualAsset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assetType: String = AssetType.PROPERTY.name,
    val title: String = "",
    val subtitle: String = "",
    val city: String = "Attock",
    val valueAmount: Long = 0L,
    val monthlyYield: Long = 0L,
    val details: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "assetType" to AssetType.safeValueOf(assetType).name,
        "title" to title.take(120),
        "subtitle" to subtitle.take(160),
        "city" to city.take(80),
        "valueAmount" to valueAmount,
        "monthlyYield" to monthlyYield,
        "details" to details.take(400),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class AppChannel {
    SMS, EMAIL, SOCIAL, CALL_LOG, CALENDAR;

    companion object {
        fun safeValueOf(raw: String): AppChannel =
            entries.firstOrNull { it.name == raw } ?: SMS
    }
}

enum class CharacterIdentityType {
    NPC, ORGANIZATION, PLAYER;

    companion object {
        fun safeValueOf(raw: String): CharacterIdentityType =
            entries.firstOrNull { it.name == raw } ?: NPC
    }
}

@Keep
@IgnoreExtraProperties
data class PhoneMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appChannel: String = AppChannel.SMS.name,
    val senderName: String = "",
    val senderType: String = CharacterIdentityType.NPC.name,
    val subject: String = "",
    val body: String = "",
    val unread: Boolean = true,
    val timestampLabel: String = "Today",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "appChannel" to AppChannel.safeValueOf(appChannel).name,
        "senderName" to senderName.take(80),
        "senderType" to CharacterIdentityType.safeValueOf(senderType).name,
        "subject" to subject.take(120),
        "body" to body.take(500),
        "unread" to unread,
        "timestampLabel" to timestampLabel.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val actionType: String = "REPORT",
    val reason: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "targetId" to targetId.take(128),
        "targetName" to targetName.take(80),
        "actionType" to if (actionType == "BLOCK") "BLOCK" else "REPORT",
        "reason" to reason.take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PublicPlayer(
    val userId: String = "",
    val displayName: String = "",
    val city: String = "Attock",
    val country: String = "Pakistan",
    val occupation: String = "Citizen",
    val socialStatus: Long = 50L,
    val discoverable: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(60),
        "city" to city.take(80),
        "country" to country.take(80),
        "occupation" to occupation.take(80),
        "socialStatus" to socialStatus.coerceIn(0L, 100L),
        "discoverable" to discoverable,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
