package com.example.simulation

import com.example.data.model.EducationLevel
import com.example.data.model.PlayerProfile

data class JobListing(
    val jobId: String,
    val title: String,
    val companyName: String,
    val category: String,
    val city: String,
    val annualSalary: Long,
    val requiredSkillKey: String,
    val requiredSkillMin: Int,
    val description: String,
    val interviewerName: String,
    val interviewerRole: String
)

data class InterviewOption(
    val label: String,
    val technicalScore: Int,
    val communicationScore: Int,
    val rationale: String
)

data class InterviewQuestion(
    val prompt: String,
    val focusArea: String,
    val options: List<InterviewOption>
)

data class CourseOffering(
    val courseId: String,
    val courseName: String,
    val institutionName: String,
    val city: String,
    val level: EducationLevel,
    val subjectArea: String,
    val skillRewardKey: String,
    val tuitionCost: Long
)

data class PropertyListing(
    val propertyId: String,
    val title: String,
    val city: String,
    val neighborhood: String,
    val price: Long,
    val monthlyRentOrYield: Long,
    val moodBonus: Int,
    val description: String
)

data class ShopItem(
    val itemId: String,
    val title: String,
    val category: String,
    val price: Long,
    val benefitLabel: String,
    val effectType: String
)

data class SimulatedNpc(
    val npcId: String,
    val fullName: String,
    val city: String,
    val occupation: String,
    val personality: String,
    val bio: String
)

object SimulationCatalog {

    val jobs: List<JobListing> = listOf(
        JobListing(
            jobId = "job_android_eng",
            title = "Android Systems Engineer",
            companyName = "Margalla Digital Labs",
            category = "Technology",
            city = "Islamabad",
            annualSalary = 54000L,
            requiredSkillKey = "coding",
            requiredSkillMin = 40,
            description = "Design resilient offline-first Kotlin applications, optimize UI state pipelines, and mentor junior engineers.",
            interviewerName = "Farhan Qureshi",
            interviewerRole = "Principal Engineering Lead (Simulated)"
        ),
        JobListing(
            jobId = "job_ops_manager",
            title = "Regional Operations Manager",
            companyName = "Potohar Logistics Group",
            category = "Management",
            city = "Attock",
            annualSalary = 46000L,
            requiredSkillKey = "leadership",
            requiredSkillMin = 35,
            description = "Coordinate multi-district supply routes between Attock and Islamabad while improving team retention.",
            interviewerName = "Sadia Khanum",
            interviewerRole = "Director of People & Operations (Simulated)"
        ),
        JobListing(
            jobId = "job_lecturer",
            title = "University Computing Lecturer",
            companyName = "COMSATS Attock Campus",
            category = "Education",
            city = "Attock",
            annualSalary = 42000L,
            requiredSkillKey = "communication",
            requiredSkillMin = 40,
            description = "Deliver undergraduate software architecture seminars, supervise final-year capstones, and guide student growth.",
            interviewerName = "Dr. Usman Raza",
            interviewerRole = "Department Chair (Simulated)"
        ),
        JobListing(
            jobId = "job_fin_analyst",
            title = "Investment & Risk Analyst",
            companyName = "Crescent Capital Advisory",
            category = "Finance",
            city = "Islamabad",
            annualSalary = 58000L,
            requiredSkillKey = "finance",
            requiredSkillMin = 35,
            description = "Evaluate municipal infrastructure portfolios, model cashflow sensitivity, and brief executive clients.",
            interviewerName = "Nadia Malik",
            interviewerRole = "Managing Partner (Simulated)"
        ),
        JobListing(
            jobId = "job_med_officer",
            title = "Community Medical Officer",
            companyName = "DHQ Clinical Outreach",
            category = "Healthcare",
            city = "Attock",
            annualSalary = 52000L,
            requiredSkillKey = "medical",
            requiredSkillMin = 30,
            description = "Lead preventive patient triage, coordinate community immunization clinics, and document clinical outcomes.",
            interviewerName = "Dr. Ayesha Siddiqui",
            interviewerRole = "Chief Medical Superintendent (Simulated)"
        )
    )

    fun questionsForCategory(category: String): List<InterviewQuestion> {
        return when (category) {
            "Technology" -> listOf(
                InterviewQuestion(
                    prompt = "A production mobile screen freezes during offline-to-online sync. How do you diagnose and resolve it?",
                    focusArea = "Technical Reasoning",
                    options = listOf(
                        InterviewOption("Profile main-thread blocking, move Room/network work to Dispatchers.IO, and expose a single immutable StateFlow.", 34, 30, "Structured root-cause isolation and modern coroutine architecture."),
                        InterviewOption("Increase loading spinner timeout and ask users to restart the app.", 10, 14, "Avoids diagnosing the threading bottleneck."),
                        InterviewOption("Disable offline caching completely so only live requests run.", 14, 18, "Hurts reliability for users on unstable connections.")
                    )
                ),
                InterviewQuestion(
                    prompt = "A critical security rule mismatch blocks valid writes after release. What is your immediate workflow?",
                    focusArea = "Engineering Discipline",
                    options = listOf(
                        InterviewOption("Reproduce with emulator unit tests, verify payload parity against schema rules, and ship an atomic patch.", 35, 32, "Zero-trust verification without weakening security boundaries."),
                        InterviewOption("Temporarily open all database write rules until next sprint.", 5, 10, "Creates a severe security exposure."),
                        InterviewOption("Blame the backend team without checking client serialization.", 8, 8, "Lacks collaborative ownership.")
                    )
                ),
                InterviewQuestion(
                    prompt = "How do you explain a 2-week architecture refactor to a non-technical product lead?",
                    focusArea = "Communication",
                    options = listOf(
                        InterviewOption("Frame it around measurable user impact: fewer crashes, faster startup, and safer future releases.", 28, 35, "Translates engineering trade-offs into clear business value."),
                        InterviewOption("Send a 40-page stack trace and ask them to trust engineering.", 12, 10, "Fails to bridge technical and product alignment."),
                        InterviewOption("Skip informing them and delay feature delivery silently.", 6, 6, "Erodes team trust.")
                    )
                )
            )

            "Management" -> listOf(
                InterviewQuestion(
                    prompt = "Two regional supervisors disagree on shift scheduling during peak transit volume. How do you step in?",
                    focusArea = "Leadership & Conflict Resolution",
                    options = listOf(
                        InterviewOption("Review throughput metrics together, co-design a fair rotating roster, and set clear handoff checkpoints.", 34, 34, "Balances empathy, fairness, and operational data."),
                        InterviewOption("Pick the more senior supervisor's plan without listening to the other.", 12, 12, "Damages morale and misses valid constraints."),
                        InterviewOption("Tell both teams to sort it out privately without guidance.", 8, 10, "Leaves a leadership vacuum during peak operations.")
                    )
                ),
                InterviewQuestion(
                    prompt = "Fuel and transit costs spike 14% mid-quarter. What is your first strategic move?",
                    focusArea = "Operational Judgment",
                    options = listOf(
                        InterviewOption("Audit route utilization, consolidate underfilled dispatches, and renegotiate bulk depot windows.", 35, 30, "Targets structural efficiency before cutting headcount."),
                        InterviewOption("Cut employee training budgets immediately.", 12, 15, "Short-sighted cost cut that harms long-term capability."),
                        InterviewOption("Wait until the end of the year to review the variance.", 6, 8, "Delays necessary corrective action.")
                    )
                ),
                InterviewQuestion(
                    prompt = "A high-performing coordinator feels burned out. How do you respond?",
                    focusArea = "People Care",
                    options = listOf(
                        InterviewOption("Hold a candid 1:1, redistribute urgent load temporarily, and establish sustainable coverage.", 30, 35, "Protects team longevity and psychological safety."),
                        InterviewOption("Remind them that deadlines are non-negotiable and add more tasks.", 5, 6, "Accelerates attrition."),
                        InterviewOption("Ignore the signs as long as metrics look fine this week.", 10, 10, "Risks sudden burnout and turnover.")
                    )
                )
            )

            "Education" -> listOf(
                InterviewQuestion(
                    prompt = "Half of a second-year class struggles with recursion while the other half is ready to move ahead. What do you do?",
                    focusArea = "Pedagogy",
                    options = listOf(
                        InterviewOption("Use visual call-stack tracing in a brief lab reset while offering extension challenges to advanced peers.", 34, 34, "Differentiated instruction keeps the whole cohort engaged."),
                        InterviewOption("Skip ahead to stay on syllabus regardless of comprehension.", 10, 12, "Leaves foundational gaps."),
                        InterviewOption("Assign extra homework without classroom explanation.", 12, 14, "Increases frustration without clarity.")
                    )
                ),
                InterviewQuestion(
                    prompt = "A student submits plagiarized coursework due to deadline panic. How do you handle it?",
                    focusArea = "Academic Integrity & Mentorship",
                    options = listOf(
                        InterviewOption("Enforce policy transparently, discuss root causes privately, and require an original supervised make-up assessment.", 32, 34, "Upholds standards while mentoring ethical habits."),
                        InterviewOption("Ignore it to keep course pass rates artificially high.", 5, 8, "Compromises academic integrity."),
                        InterviewOption("Publicly shame the student in front of the lecture hall.", 8, 6, "Counterproductive and unprofessional.")
                    )
                ),
                InterviewQuestion(
                    prompt = "How do you connect theoretical coursework to local industry careers?",
                    focusArea = "Curriculum Vision",
                    options = listOf(
                        InterviewOption("Pair core theory with real regional case studies, code reviews, and portfolio capstones.", 33, 33, "Builds job-ready judgment alongside fundamentals."),
                        InterviewOption("Focus strictly on memorizing textbook definitions.", 12, 12, "Limits practical transfer."),
                        InterviewOption("Cancel theory entirely in favor of tool tutorials.", 14, 14, "Weakens long-term adaptability.")
                    )
                )
            )

            else -> listOf(
                InterviewQuestion(
                    prompt = "You face an unexpected surge in client demand with limited afternoon capacity. How do you prioritize?",
                    focusArea = "Decision Triage",
                    options = listOf(
                        InterviewOption("Triage by urgency and impact, communicate realistic wait times early, and delegate routine steps.", 34, 34, "Calm, structured prioritization under pressure."),
                        InterviewOption("Handle whoever arrived loudest first.", 8, 10, "Fails objective triage."),
                        InterviewOption("Promise everyone immediate completion without checking capacity.", 10, 12, "Breaks trust when delays happen.")
                    )
                ),
                InterviewQuestion(
                    prompt = "You spot a compliance discrepancy in a colleague's report just before submission. Next step?",
                    focusArea = "Ethics & Accuracy",
                    options = listOf(
                        InterviewOption("Verify the figures, walk through the correction respectfully with your colleague, and document the fix.", 35, 32, "Protects integrity and team trust."),
                        InterviewOption("Submit it anyway so deadlines aren't missed.", 4, 8, "Creates compliance liability."),
                        InterviewOption("Quietly delete the section without telling anyone.", 6, 8, "Introduces hidden errors.")
                    )
                ),
                InterviewQuestion(
                    prompt = "What motivates your long-term growth in this profession?",
                    focusArea = "Purpose & Communication",
                    options = listOf(
                        InterviewOption("Building measurable civic value while continuously sharpening analytical and communication craft.", 31, 35, "Demonstrates authentic purpose and growth mindset."),
                        InterviewOption("Only maximizing short-term pay with minimal responsibility.", 10, 10, "Signals low commitment."),
                        InterviewOption("I haven't thought past next month.", 12, 12, "Lacks career direction.")
                    )
                )
            )
        }
    }

    val courses: List<CourseOffering> = listOf(
        CourseOffering(
            courseId = "crs_cs_arch",
            courseName = "Mobile & Distributed Systems Architecture",
            institutionName = "COMSATS University Islamabad - Attock Campus",
            city = "Attock",
            level = EducationLevel.UNIVERSITY,
            subjectArea = "Computer Science",
            skillRewardKey = "coding",
            tuitionCost = 600L
        ),
        CourseOffering(
            courseId = "crs_exec_lead",
            courseName = "Civic Leadership & Strategic Operations",
            institutionName = "National University of Sciences & Technology (NUST)",
            city = "Islamabad",
            level = EducationLevel.UNIVERSITY,
            subjectArea = "Management",
            skillRewardKey = "leadership",
            tuitionCost = 750L
        ),
        CourseOffering(
            courseId = "crs_fin_lit",
            courseName = "Corporate Finance & Portfolio Analytics",
            institutionName = "Lahore University of Management Sciences (LUMS)",
            city = "Lahore",
            level = EducationLevel.INSTITUTE,
            subjectArea = "Finance & Economics",
            skillRewardKey = "finance",
            tuitionCost = 550L
        ),
        CourseOffering(
            courseId = "crs_clin_care",
            courseName = "Public Health & Clinical Diagnostics",
            institutionName = "Pakistan Institute of Medical Sciences (PIMS)",
            city = "Islamabad",
            level = EducationLevel.COLLEGE,
            subjectArea = "Healthcare",
            skillRewardKey = "medical",
            tuitionCost = 500L
        ),
        CourseOffering(
            courseId = "crs_comm_rhetoric",
            courseName = "Executive Communication & Pedagogy",
            institutionName = "Government Postgraduate College Attock",
            city = "Attock",
            level = EducationLevel.COLLEGE,
            subjectArea = "Humanities",
            skillRewardKey = "communication",
            tuitionCost = 350L
        )
    )

    val properties: List<PropertyListing> = listOf(
        PropertyListing(
            propertyId = "prop_attock_apt",
            title = "Civil Lines Courtyard Residence",
            city = "Attock",
            neighborhood = "Civil Lines",
            price = 12000L,
            monthlyRentOrYield = 240L,
            moodBonus = 10,
            description = "Quiet brick townhouse near DHQ Hospital and shaded avenues."
        ),
        PropertyListing(
            propertyId = "prop_isb_f8",
            title = "Margalla Vista Studio Loft",
            city = "Islamabad",
            neighborhood = "Sector F-8",
            price = 28000L,
            monthlyRentOrYield = 580L,
            moodBonus = 15,
            description = "Contemporary apartment overlooking the Margalla Hills."
        ),
        PropertyListing(
            propertyId = "prop_lhr_gulberg",
            title = "Gulberg Terrace Suite",
            city = "Lahore",
            neighborhood = "Gulberg III",
            price = 34000L,
            monthlyRentOrYield = 690L,
            moodBonus = 16,
            description = "Modern urban suite in the heart of Gulberg's commercial corridor."
        )
    )

    val shopItems: List<ShopItem> = listOf(
        ShopItem("shop_workstation", "Precision Developer Laptop", "Hardware", 1400L, "+8 Coding Skill", "CODING"),
        ShopItem("shop_ledger_pro", "Financial Modeling Suite", "Software", 650L, "+8 Finance Skill", "FINANCE"),
        ShopItem("shop_wellness_kit", "Executive Wellness & Sleep Kit", "Health", 420L, "+18 Health & +15 Energy", "HEALTH"),
        ShopItem("shop_comm_books", "Classical Rhetoric & Strategy Library", "Books", 300L, "+8 Communication & +6 Leadership", "COMMUNICATION"),
        ShopItem("shop_ebike", "Commuter Electric Scooter", "Mobility", 1800L, "+14 Mood & +10 Social Status", "MOOD")
    )

    val simulatedNpcs: List<SimulatedNpc> = listOf(
        SimulatedNpc("npc_hamza", "Hamza Raza", "Attock", "Civil Architect", "Observant & Generous", "Simulated Citizen • Working on riverfront restoration blueprints in Attock."),
        SimulatedNpc("npc_maham", "Maham Noor", "Islamabad", "Pediatric Resident", "Compassionate & Driven", "Simulated Citizen • Completing evening rounds at PIMS Islamabad."),
        SimulatedNpc("npc_bilal", "Bilal Qureshi", "Attock", "Coffee Roaster & Entrepreneur", "Energetic & Optimistic", "Simulated Citizen • Launching a specialty roastery near Fawara Chowk."),
        SimulatedNpc("npc_elena", "Elena Vance", "London", "Urban Mobility Planner", "Analytical & Calm", "Simulated Citizen • Researching sustainable transit corridors.")
    )

    fun evaluatePlayerSkill(profile: PlayerProfile, key: String): Int = when (key) {
        "coding" -> profile.codingSkill.toInt()
        "leadership" -> profile.leadershipSkill.toInt()
        "communication" -> profile.communicationSkill.toInt()
        "finance" -> profile.financeSkill.toInt()
        "medical" -> profile.medicalSkill.toInt()
        else -> 40
    }
}
