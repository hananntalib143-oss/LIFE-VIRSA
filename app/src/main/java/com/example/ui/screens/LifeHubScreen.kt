package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ai.CityOpportunity
import com.example.core.brand.LifeVistaLogo
import com.example.core.brand.LogoVariant
import com.example.data.model.AcademicRecord
import com.example.data.model.CareerApplication
import com.example.data.model.PlayerProfile
import com.example.simulation.CourseOffering
import com.example.simulation.JobListing
import com.example.simulation.SimulationCatalog
import com.example.ui.AdvisorResponseState
import com.example.ui.OpportunityState
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.SignatureTeal
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.io.File
import java.io.FileOutputStream

@Composable
fun LifeHubScreen(
    profile: PlayerProfile,
    applications: List<CareerApplication>,
    academics: List<AcademicRecord>,
    initialTab: Int = 0,
    advisorState: AdvisorResponseState = AdvisorResponseState.Idle,
    opportunityState: OpportunityState = OpportunityState.Idle,
    onAskAdvisor: (String) -> Unit = {},
    onGenerateOpportunity: () -> Unit = {},
    onAcceptOpportunity: (CityOpportunity) -> Unit = {},
    onClearAdvice: () -> Unit = {},
    onSubmitInterview: (JobListing, Int, String) -> Unit,
    onEnrollCourse: (CourseOffering) -> Unit,
    onAdvanceCourse: (AcademicRecord, Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val tabs = listOf("Careers", "Education", "Certificates", "Resume", "Advisor")
    var selectedTab by rememberSaveable(initialTab) {
        mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex))
    }
    var jobSearch by rememberSaveable { mutableStateOf("") }
    var selectedJobCategory by rememberSaveable { mutableStateOf("All") }
    var activeInterviewJob by remember { mutableStateOf<JobListing?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("life_tab_${title.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            0 -> CareersTab(
                profile = profile,
                applications = applications,
                jobSearch = jobSearch,
                selectedCategory = selectedJobCategory,
                onSearchChange = { jobSearch = it },
                onCategorySelect = { selectedJobCategory = it },
                onStartInterview = { activeInterviewJob = it }
            )
            1 -> EducationTab(
                academics = academics,
                onEnroll = onEnrollCourse,
                onStudy = { onAdvanceCourse(it, false) },
                onTakeExam = { onAdvanceCourse(it, true) }
            )
            2 -> CertificatesTab(
                profile = profile,
                academics = academics,
                onExportCertificate = { record ->
                    exportCertificatePng(context, profile.characterName, record)
                        .onSuccess { onShowMessage("Certificate exported & ready to share.") }
                        .onFailure { onShowMessage("Could not export certificate: ${it.localizedMessage}") }
                }
            )
            3 -> ResumeAndSkillsTab(profile = profile)
            4 -> LifeAdvisorTab(
                profile = profile,
                advisorState = advisorState,
                opportunityState = opportunityState,
                onAskAdvisor = onAskAdvisor,
                onGenerateOpportunity = onGenerateOpportunity,
                onAcceptOpportunity = onAcceptOpportunity,
                onClearAdvice = onClearAdvice
            )
        }
    }

    activeInterviewJob?.let { job ->
        RealisticInterviewDialog(
            profile = profile,
            job = job,
            onDismiss = { activeInterviewJob = null },
            onFinish = { score, feedback ->
                onSubmitInterview(job, score, feedback)
                activeInterviewJob = null
            }
        )
    }
}

@Composable
private fun CareersTab(
    profile: PlayerProfile,
    applications: List<CareerApplication>,
    jobSearch: String,
    selectedCategory: String,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onStartInterview: (JobListing) -> Unit
) {
    val categories = listOf("All", "Technology", "Management", "Education", "Finance", "Healthcare")
    val filteredJobs = remember(jobSearch, selectedCategory) {
        SimulationCatalog.jobs.filter { job ->
            val matchCat = selectedCategory == "All" || job.category.equals(selectedCategory, ignoreCase = true)
            val matchQuery = jobSearch.isBlank() ||
                job.title.contains(jobSearch, ignoreCase = true) ||
                job.companyName.contains(jobSearch, ignoreCase = true) ||
                job.city.contains(jobSearch, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Career & Interview Portal", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = jobSearch,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search professions, companies, or cities...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("job_search_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onCategorySelect(cat) },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        items(filteredJobs, key = { it.jobId }) { job ->
            val playerSkill = SimulationCatalog.evaluatePlayerSkill(profile, job.requiredSkillKey)
            val meetsSkill = playerSkill >= job.requiredSkillMin
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.title, style = MaterialTheme.typography.titleLarge)
                            Text("${job.companyName} • ${job.city}", style = MaterialTheme.typography.bodySmall, color = PremiumGold)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$${job.annualSalary}/yr",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(job.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Requirement: ${job.requiredSkillKey.replaceFirstChar { it.uppercase() }} ≥ ${job.requiredSkillMin} (Yours: $playerSkill)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (meetsSkill) SuccessGreen else WarningAmber
                    )
                    Button(
                        onClick = { onStartInterview(job) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_job_${job.jobId}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Apply & Start Simulated Interview")
                    }
                }
            }
        }

        if (applications.isNotEmpty()) {
            item {
                Text(
                    "Application & Interview History",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 8.dp)
                )
            }
            items(applications, key = { it.id }) { app ->
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(app.jobTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${app.status} (${app.interviewScore}/100)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (app.status == "HIRED") SuccessGreen else WarningAmber
                            )
                        }
                        Text("${app.companyName} • ${app.city}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (app.feedback.isNotBlank()) {
                            Text(app.feedback, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealisticInterviewDialog(
    profile: PlayerProfile,
    job: JobListing,
    onDismiss: () -> Unit,
    onFinish: (Int, String) -> Unit
) {
    val questions = remember(job.category) { SimulationCatalog.questionsForCategory(job.category) }
    var stepIndex by remember { mutableIntStateOf(-1) } // -1 intro, 0..n-1 questions, n summary
    var selectedOptionIndex by remember { mutableIntStateOf(0) }
    var techSum by remember { mutableIntStateOf(0) }
    var commSum by remember { mutableIntStateOf(0) }
    val rationales = remember { mutableListOf<String>() }

    val baseSkill = SimulationCatalog.evaluatePlayerSkill(profile, job.requiredSkillKey)
    val skillBonus = ((baseSkill - job.requiredSkillMin) / 4).coerceIn(-6, 12)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    stepIndex < 0 -> "Interview: ${job.title}"
                    stepIndex < questions.size -> "Question ${stepIndex + 1} of ${questions.size}"
                    else -> "Interview Assessment"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    stepIndex < 0 -> {
                        Text("${job.interviewerName} — ${job.interviewerRole}", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                        Text(
                            "Welcome ${profile.characterName}. Today's simulated assessment evaluates ${job.category} reasoning, communication clarity, and your existing ${job.requiredSkillKey} proficiency ($baseSkill).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    stepIndex < questions.size -> {
                        val q = questions[stepIndex]
                        Text(q.focusArea.uppercase(), style = MaterialTheme.typography.labelSmall, color = SignatureTeal)
                        Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                        q.options.forEachIndexed { idx, opt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedOptionIndex == idx,
                                    onClick = { selectedOptionIndex = idx }
                                )
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
                    else -> {
                        val rawAvg = ((techSum + commSum) / (questions.size * 2)).coerceIn(0, 100)
                        val finalScore = (rawAvg * 2.7f + skillBonus).toInt().coerceIn(25, 99)
                        val hired = finalScore >= 70
                        Text(
                            text = if (hired) "OFFER EXTENDED • Score $finalScore/100" else "NOT SELECTED • Score $finalScore/100",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (hired) SuccessGreen else DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = rationales.joinToString(" "),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        stepIndex < 0 -> {
                            stepIndex = 0
                            selectedOptionIndex = 0
                        }
                        stepIndex < questions.size -> {
                            val chosen = questions[stepIndex].options[selectedOptionIndex]
                            techSum += chosen.technicalScore
                            commSum += chosen.communicationScore
                            rationales.add(chosen.rationale)
                            stepIndex += 1
                            selectedOptionIndex = 0
                        }
                        else -> {
                            val rawAvg = ((techSum + commSum) / (questions.size * 2)).coerceIn(0, 100)
                            val finalScore = (rawAvg * 2.7f + skillBonus).toInt().coerceIn(25, 99)
                            val feedback = if (finalScore >= 70) {
                                "Strong alignment and reasoning. ${rationales.firstOrNull().orEmpty()}"
                            } else {
                                "Develop ${job.requiredSkillKey} (min ${job.requiredSkillMin}) and focus on structured problem-solving. ${rationales.firstOrNull().orEmpty()}"
                            }
                            onFinish(finalScore, feedback)
                        }
                    }
                },
                modifier = Modifier.testTag("interview_next_button")
            ) {
                Text(
                    when {
                        stepIndex < 0 -> "Begin Interview"
                        stepIndex < questions.size - 1 -> "Next Question"
                        stepIndex == questions.size - 1 -> "Submit Answers"
                        else -> "Confirm Decision"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Withdraw") }
        }
    )
}

@Composable
private fun EducationTab(
    academics: List<AcademicRecord>,
    onEnroll: (CourseOffering) -> Unit,
    onStudy: (AcademicRecord) -> Unit,
    onTakeExam: (AcademicRecord) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                "Active Enrollments",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            )
        }
        items(academics, key = { it.id }) { rec ->
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.courseName, style = MaterialTheme.typography.titleMedium)
                            Text("${rec.institutionName} (${rec.institutionCity})", style = MaterialTheme.typography.bodySmall, color = PremiumGold)
                        }
                        if (rec.completed) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = SuccessGreen)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { rec.progressPercent.coerceIn(0L, 100L) / 100f },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = SignatureTeal
                    )
                    Text(
                        "Progress: ${rec.progressPercent}% • Attendance: ${rec.attendancePercent}% • Assignments: ${rec.assignmentsDone} • Exam: ${rec.examScore}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!rec.completed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onStudy(rec) },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("study_course_${rec.id}")
                            ) {
                                Text("Attend Class (+30%)")
                            }
                            Button(
                                onClick = { onTakeExam(rec) },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("exam_course_${rec.id}")
                            ) {
                                Text("Sit Final Exam")
                            }
                        }
                    } else {
                        Text(
                            "Completed • Virtual Certificate ID: ${rec.certificateCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SuccessGreen
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Available Programs",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 8.dp)
            )
        }
        items(SimulationCatalog.courses, key = { it.courseId }) { course ->
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.School, contentDescription = null, tint = SignatureTeal, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(course.courseName, style = MaterialTheme.typography.titleMedium)
                        Text("${course.institutionName} • ${course.city} • Tuition: $${course.tuitionCost}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { onEnroll(course) }) {
                        Text("Enroll")
                    }
                }
            }
        }
    }
}

@Composable
private fun CertificatesTab(
    profile: PlayerProfile,
    academics: List<AcademicRecord>,
    onExportCertificate: (AcademicRecord) -> Unit
) {
    val earned = academics.filter { it.completed }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                "Virtual Achievement Certificates",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            )
        }
        if (earned.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Virtual Certificates Earned Yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Complete a course and pass its final exam in the Education tab to generate your signed Virtual Achievement Certificate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(earned, key = { it.id }) { cert ->
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MidnightNavy),
                    border = BorderStroke(1.5.dp, PremiumGold)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LifeVistaLogo(variant = LogoVariant.SECONDARY_HORIZONTAL, emblemSize = 28.dp)
                            QrMatrixBadge(seed = cert.certificateCode, modifier = Modifier.size(52.dp))
                        }
                        Surface(
                            color = PremiumGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "VIRTUAL ACHIEVEMENT CERTIFICATE • SIMULATION MILESTONE ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                color = PremiumGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text("Awarded to ${profile.characterName}", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(cert.courseName, style = MaterialTheme.typography.titleMedium, color = SignatureTeal)
                        Text(
                            "${cert.institutionName} (${cert.institutionCity}) • Score ${cert.examScore}% • ${cert.completionDateLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            "Certificate ID: ${cert.certificateCode} • Signature: LV-SIG-${cert.certificateCode.hashCode().toUInt().toString(16).uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Text(
                            "Disclaimer: In-game virtual achievement only. Not an officially accredited academic qualification.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                        Button(
                            onClick = { onExportCertificate(cert) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download & Share Certificate")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrMatrixBadge(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(color = Color.White, size = size)
        val grid = 9
        val cell = size.width / grid
        val hash = seed.hashCode()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val cornerFinder = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                val bit = ((hash xor (r * 31 + c * 17)) and 1) == 0
                if (cornerFinder || bit) {
                    drawRect(
                        color = MidnightNavy,
                        topLeft = Offset(c * cell + 1f, r * cell + 1f),
                        size = Size(cell - 1.5f, cell - 1.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumeAndSkillsTab(profile: PlayerProfile) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Citizen Resume & Skills", style = MaterialTheme.typography.headlineMedium)
                    Text("${profile.characterName} • ${profile.occupation}", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                    Text("Location: ${profile.currentCity}, ${profile.currentCountry} • Education: ${profile.educationLevel}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    SkillRow("Software & Systems (Coding)", profile.codingSkill.toInt())
                    SkillRow("Leadership & Operations", profile.leadershipSkill.toInt())
                    SkillRow("Communication & Pedagogy", profile.communicationSkill.toInt())
                    SkillRow("Finance & Economics", profile.financeSkill.toInt())
                    SkillRow("Medical & Clinical Care", profile.medicalSkill.toInt())
                }
            }
        }
    }
}

@Composable
private fun SkillRow(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$score / 100", style = MaterialTheme.typography.labelLarge, color = SignatureTeal)
        }
        LinearProgressIndicator(
            progress = { score.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = PremiumGold
        )
    }
}

private fun exportCertificatePng(
    context: Context,
    playerName: String,
    cert: AcademicRecord
): Result<Unit> = runCatching {
    val bmp = Bitmap.createBitmap(1200, 760, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor("#0B1220"))
    val borderPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#C6A46B")
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }
    canvas.drawRect(32f, 32f, 1168f, 728f, borderPaint)
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#C6A46B")
        textSize = 44f
        typeface = Typeface.DEFAULT_BOLD
    }
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 52f
        typeface = Typeface.DEFAULT_BOLD
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#39C6B2")
        textSize = 34f
    }
    val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#99A6B8")
        textSize = 24f
    }
    canvas.drawText("LIFE VISTA • VIRTUAL ACHIEVEMENT CERTIFICATE", 80f, 120f, titlePaint)
    canvas.drawText(playerName, 80f, 250f, whitePaint)
    canvas.drawText(cert.courseName, 80f, 330f, subPaint)
    canvas.drawText("${cert.institutionName} (${cert.institutionCity})", 80f, 400f, smallPaint)
    canvas.drawText("Score: ${cert.examScore}%  |  Date: ${cert.completionDateLabel}", 80f, 460f, smallPaint)
    canvas.drawText("Certificate ID: ${cert.certificateCode}", 80f, 520f, smallPaint)
    canvas.drawText("VIRTUAL ACHIEVEMENT CERTIFICATE — Simulation Milestone Only (Not Accredited)", 80f, 650f, smallPaint)

    val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
    val outFile = File(dir, "${cert.certificateCode}.png")
    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, "Share Virtual Certificate"))
}
