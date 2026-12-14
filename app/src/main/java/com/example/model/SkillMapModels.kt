package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MentorLanguage(
    val displayName: String,
    val subtitle: String,
    val speechLocaleTag: String,
    val sampleGreeting: String
) {
    ENGLISH(
        displayName = "English",
        subtitle = "Clear & encouraging English",
        speechLocaleTag = "en-US",
        sampleGreeting = "Hey there! I'm SkillBuddy, your AI learning companion. Let's map your skills and level up together!"
    ),
    TELUGU(
        displayName = "Telugu",
        subtitle = "తెలుగులో సులభంగా",
        speechLocaleTag = "te-IN",
        sampleGreeting = "నమస్కారం! నేను మీ SkillBuddy ని. మనం కలిసి మీ స్కిల్స్‌ని మెరుగుపరుచుకుని కలల ఉద్యోగాన్ని సాధిద్దాం!"
    ),
    TANGLISH(
        displayName = "Tanglish",
        subtitle = "Telugu + English mix",
        speechLocaleTag = "en-IN",
        sampleGreeting = "Hey dosth! Nenu mee SkillBuddy ni. Manam kalisi nee skills ni super ga boost cheddam, ready aa?"
    ),
    TAMIL(
        displayName = "Tamil",
        subtitle = "தமிழில் எளிமையாக",
        speechLocaleTag = "ta-IN",
        sampleGreeting = "வணக்கம் நண்பா! நான் உங்கள் SkillBuddy. நாம் சேர்ந்து உங்கள் திறன்களை மேம்படுத்தி கனவு வேலையைப் பெறுவோம்!"
    ),
    HINDI(
        displayName = "Hindi",
        subtitle = "सरल हिन्दी में",
        speechLocaleTag = "hi-IN",
        sampleGreeting = "नमस्ते दोस्त! मैं आपका SkillBuddy हूँ। चलिए साथ मिलकर आपकी स्किल्स को मज़बूत बनाते हैं!"
    );

    companion object {
        fun fromRaw(raw: String?): MentorLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class TargetJobRole(
    val title: String,
    val shortTitle: String,
    val tagline: String,
    val benchmarks: Map<String, Int>
) {
    FULL_STACK(
        title = "Full-Stack Developer",
        shortTitle = "Full-Stack",
        tagline = "Frontend UI, APIs, Databases & Cloud",
        benchmarks = linkedMapOf(
            "React / UI" to 85,
            "TypeScript / JS" to 85,
            "Node.js / APIs" to 80,
            "SQL & Databases" to 75,
            "Git & DevOps" to 70,
            "System Design" to 65
        )
    ),
    DATA_ANALYST(
        title = "Data Analyst",
        shortTitle = "Data Analyst",
        tagline = "SQL, BI Dashboards, Python & Statistics",
        benchmarks = linkedMapOf(
            "SQL & Querying" to 90,
            "Python / Pandas" to 80,
            "Data Visualization" to 85,
            "Statistics & A/B" to 75,
            "Excel & Modeling" to 85,
            "Storytelling" to 75
        )
    ),
    AI_ML(
        title = "AI/ML Engineer",
        shortTitle = "AI/ML Eng",
        tagline = "Deep Learning, LLMs, Python & MLOps",
        benchmarks = linkedMapOf(
            "Python" to 90,
            "Machine Learning" to 85,
            "Deep Learning" to 80,
            "LLMs & Prompting" to 80,
            "Math & Linear Alg" to 75,
            "Data Pipelines" to 70
        )
    ),
    MOBILE_APP(
        title = "Mobile App Developer",
        shortTitle = "Mobile Dev",
        tagline = "Kotlin / Compose, APIs & Architecture",
        benchmarks = linkedMapOf(
            "Kotlin / Swift" to 90,
            "Compose / UI" to 85,
            "REST & Cloud" to 80,
            "Architecture" to 80,
            "Local Storage" to 75,
            "Testing & Polish" to 70
        )
    ),
    UI_UX(
        title = "UI/UX Designer",
        shortTitle = "UI/UX Design",
        tagline = "Figma, Design Systems & Prototyping",
        benchmarks = linkedMapOf(
            "Figma & Prototypes" to 90,
            "Design Systems" to 85,
            "User Research" to 80,
            "Wireframing" to 85,
            "Accessibility" to 75,
            "Usability Testing" to 75
        )
    );

    companion object {
        fun fromRaw(raw: String?): TargetJobRole =
            entries.firstOrNull { it.name == raw } ?: FULL_STACK
    }
}

enum class SkillLevel(val label: String, val initialScore: Int) {
    BEGINNER("Beginner", 40),
    INTERMEDIATE("Intermediate", 65),
    ADVANCED("Advanced", 85);

    companion object {
        fun fromRaw(raw: String?): SkillLevel =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class BuddyMood(val label: String) {
    HAPPY("Happy"),
    THINKING("Thinking"),
    CHEERING("Cheering"),
    EXPLAINING("Explaining");

    companion object {
        fun fromRaw(raw: String?): BuddyMood =
            entries.firstOrNull { it.name == raw } ?: HAPPY
    }
}

enum class MessageSender {
    USER,
    BUDDY;

    companion object {
        fun fromRaw(raw: String?): MessageSender =
            entries.firstOrNull { it.name == raw } ?: BUDDY
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val studentName: String = "",
    val preferredLanguage: String = MentorLanguage.ENGLISH.name,
    val targetRole: String = TargetJobRole.FULL_STACK.name,
    val onboarded: Boolean = false,
    val xpPoints: Long = 0L,
    val streakDays: Long = 1L,
    val quizzesCompleted: Long = 0L,
    val unlockedBadges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun languageEnum(): MentorLanguage = MentorLanguage.fromRaw(preferredLanguage)
    fun roleEnum(): TargetJobRole = TargetJobRole.fromRaw(targetRole)
}

@Keep
@IgnoreExtraProperties
data class UserSkill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Core",
    val selfLevel: String = SkillLevel.BEGINNER.name,
    val verifiedScore: Long = 0L,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun levelEnum(): SkillLevel = SkillLevel.fromRaw(selfLevel)

    fun effectiveScore(): Int =
        if (verified) verifiedScore.toInt().coerceIn(0, 100)
        else levelEnum().initialScore
}

@Keep
@IgnoreExtraProperties
data class RoadmapItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekNumber: Long = 1L,
    val skillName: String = "",
    val topicTitle: String = "",
    val resourceSuggestion: String = "",
    val miniProjectIdea: String = "",
    val xpReward: Long = 50L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MentorMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = MessageSender.BUDDY.name,
    val text: String = "",
    val mood: String = BuddyMood.HAPPY.name,
    val language: String = MentorLanguage.ENGLISH.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun senderEnum(): MessageSender = MessageSender.fromRaw(sender)
    fun moodEnum(): BuddyMood = BuddyMood.fromRaw(mood)
    fun languageEnum(): MentorLanguage = MentorLanguage.fromRaw(language)
}

data class QuizQuestion(
    val id: String,
    val skillName: String,
    val difficulty: String,
    val scenario: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class BenchmarkComparison(
    val benchmarkName: String,
    val targetScore: Int,
    val userScore: Int,
    val isVerified: Boolean
) {
    val gap: Int get() = (targetScore - userScore).coerceAtLeast(0)
}

data class CareerMatchResult(
    val role: TargetJobRole,
    val matchPercent: Int,
    val strongSkills: List<String>,
    val gapSkills: List<String>
)

data class SkillBadge(
    val id: String,
    val title: String,
    val description: String,
    val xpRequired: Int
)

data class InterviewQuestion(
    val index: Int,
    val type: String,
    val focusSkill: String,
    val question: String
)

data class InterviewEvaluation(
    val questionIndex: Int,
    val question: String,
    val userAnswer: String,
    val confidenceScore: Int,
    val accuracyScore: Int,
    val feedback: String,
    val improvementTip: String
)

data class JdMatchAnalysis(
    val jobTitleDetected: String,
    val matchPercent: Int,
    val matchedKeywords: List<String>,
    val missingKeywords: List<String>,
    val resumeTip: String
)

object SkillCatalog {
    val popularSkills: List<Pair<String, String>> = listOf(
        "React / UI" to "Frontend",
        "TypeScript / JS" to "Frontend",
        "Node.js / APIs" to "Backend",
        "SQL & Databases" to "Data",
        "Python" to "Programming",
        "Machine Learning" to "AI / ML",
        "LLMs & Prompting" to "AI / ML",
        "Kotlin / Compose" to "Mobile",
        "Git & DevOps" to "Tooling",
        "Figma & Prototypes" to "Design",
        "Design Systems" to "Design",
        "Data Visualization" to "Data",
        "System Design" to "Architecture",
        "User Research" to "Design"
    )

    val badges: List<SkillBadge> = listOf(
        SkillBadge("first_spark", "First Spark", "Completed your SkillMap profile setup", 50),
        SkillBadge("quiz_challenger", "Quiz Challenger", "Finished an Adaptive Skill Quiz", 150),
        SkillBadge("gap_buster", "Gap Buster", "Reached 300+ XP on your roadmap", 300),
        SkillBadge("polyglot_learner", "SkillBuddy Pal", "Chatted with SkillBuddy AI mentor", 100),
        SkillBadge("career_ready", "Career Architect", "Hit 75%+ Career Match score", 500),
        SkillBadge("streak_hero", "Streak Hero", "Maintained a 3+ day learning streak", 250)
    )

    fun sanitizeDocId(raw: String, fallbackPrefix: String = "item"): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9_\\-]+"), "_")
            .trim('_')
            .take(64)
        return if (cleaned.isBlank()) "${fallbackPrefix}_${System.currentTimeMillis()}" else cleaned
    }
}

object CareerMatchCalculator {
    private val synonymTokens = mapOf(
        "react / ui" to listOf("react", "ui", "frontend", "html", "css", "compose"),
        "typescript / js" to listOf("typescript", "javascript", "js", "ts"),
        "node.js / apis" to listOf("node", "express", "api", "rest", "backend"),
        "sql & databases" to listOf("sql", "postgres", "mysql", "database", "firestore"),
        "sql & querying" to listOf("sql", "query", "postgres", "mysql", "database"),
        "python / pandas" to listOf("python", "pandas", "numpy"),
        "data visualization" to listOf("visualization", "tableau", "power bi", "charts"),
        "statistics & a/b" to listOf("statistics", "stats", "a/b", "math"),
        "excel & modeling" to listOf("excel", "sheets", "modeling"),
        "storytelling" to listOf("storytelling", "communication", "presentation"),
        "python" to listOf("python"),
        "machine learning" to listOf("machine learning", "ml", "scikit", "regression"),
        "deep learning" to listOf("deep learning", "pytorch", "tensorflow", "neural"),
        "llms & prompting" to listOf("llm", "gemini", "prompt", "ai", "rag"),
        "math & linear alg" to listOf("math", "linear algebra", "calculus", "statistics"),
        "data pipelines" to listOf("pipeline", "etl", "spark", "sql"),
        "kotlin / swift" to listOf("kotlin", "swift", "android", "java"),
        "compose / ui" to listOf("compose", "ui", "jetpack", "react", "figma"),
        "rest & cloud" to listOf("rest", "api", "cloud", "firebase", "node"),
        "architecture" to listOf("architecture", "mvvm", "system design", "clean"),
        "local storage" to listOf("room", "sqlite", "storage", "sql"),
        "testing & polish" to listOf("testing", "junit", "robolectric", "qa"),
        "figma & prototypes" to listOf("figma", "prototype", "ui"),
        "design systems" to listOf("design system", "material", "tokens", "ui"),
        "user research" to listOf("research", "interview", "persona"),
        "wireframing" to listOf("wireframe", "flow", "ux"),
        "accessibility" to listOf("accessibility", "a11y", "contrast"),
        "usability testing" to listOf("usability", "testing", "heuristics"),
        "git & devops" to listOf("git", "docker", "ci", "devops"),
        "system design" to listOf("system design", "architecture", "scalability")
    )

    fun compareForRole(
        role: TargetJobRole,
        skills: List<UserSkill>
    ): List<BenchmarkComparison> {
        return role.benchmarks.map { (benchmark, target) ->
            val tokens = synonymTokens[benchmark.lowercase()] ?: listOf(benchmark.lowercase())
            val matched = skills.filter { skill ->
                val lower = skill.name.lowercase()
                lower == benchmark.lowercase() || tokens.any { token -> token in lower }
            }
            val best = matched.maxByOrNull { it.effectiveScore() }
            BenchmarkComparison(
                benchmarkName = benchmark,
                targetScore = target,
                userScore = best?.effectiveScore() ?: 15,
                isVerified = best?.verified == true
            )
        }
    }

    fun computeRoleMatch(role: TargetJobRole, skills: List<UserSkill>): CareerMatchResult {
        val comparisons = compareForRole(role, skills)
        if (comparisons.isEmpty()) return CareerMatchResult(role, 0, emptyList(), emptyList())
        val ratios = comparisons.map { comp ->
            (comp.userScore.toFloat() / comp.targetScore.coerceAtLeast(1).toFloat()).coerceIn(0f, 1.05f)
        }
        val avgPercent = ((ratios.average()) * 100.0).toInt().coerceIn(8, 99)
        val strong = comparisons.filter { it.userScore >= it.targetScore - 10 }.map { it.benchmarkName }
        val gaps = comparisons.filter { it.gap >= 15 }.sortedByDescending { it.gap }.map { it.benchmarkName }
        return CareerMatchResult(
            role = role,
            matchPercent = avgPercent,
            strongSkills = strong,
            gapSkills = gaps
        )
    }

    fun rankAllRoles(skills: List<UserSkill>): List<CareerMatchResult> =
        TargetJobRole.entries.map { computeRoleMatch(it, skills) }
            .sortedByDescending { it.matchPercent }
}

object DemoProfileFactory {
    fun createProfile(userId: String = "demo_student"): UserProfile = UserProfile(
        userId = userId,
        studentName = "Aarav Reddy",
        preferredLanguage = MentorLanguage.TANGLISH.name,
        targetRole = TargetJobRole.FULL_STACK.name,
        onboarded = true,
        xpPoints = 240L,
        streakDays = 4L,
        quizzesCompleted = 2L,
        unlockedBadges = listOf("first_spark", "quiz_challenger", "polyglot_learner", "streak_hero")
    )

    fun createSkills(userId: String = "demo_student"): List<UserSkill> = listOf(
        UserSkill(
            id = "react_ui",
            userId = userId,
            name = "React / UI",
            category = "Frontend",
            selfLevel = SkillLevel.ADVANCED.name,
            verifiedScore = 84L,
            verified = true
        ),
        UserSkill(
            id = "typescript_js",
            userId = userId,
            name = "TypeScript / JS",
            category = "Frontend",
            selfLevel = SkillLevel.INTERMEDIATE.name,
            verifiedScore = 76L,
            verified = true
        ),
        UserSkill(
            id = "nodejs_apis",
            userId = userId,
            name = "Node.js / APIs",
            category = "Backend",
            selfLevel = SkillLevel.INTERMEDIATE.name,
            verifiedScore = 58L,
            verified = true
        ),
        UserSkill(
            id = "sql_databases",
            userId = userId,
            name = "SQL & Databases",
            category = "Data",
            selfLevel = SkillLevel.BEGINNER.name,
            verifiedScore = 42L,
            verified = false
        ),
        UserSkill(
            id = "git_devops",
            userId = userId,
            name = "Git & DevOps",
            category = "Tooling",
            selfLevel = SkillLevel.INTERMEDIATE.name,
            verifiedScore = 64L,
            verified = true
        ),
        UserSkill(
            id = "system_design",
            userId = userId,
            name = "System Design",
            category = "Architecture",
            selfLevel = SkillLevel.BEGINNER.name,
            verifiedScore = 35L,
            verified = false
        )
    )

    fun createRoadmap(userId: String = "demo_student"): List<RoadmapItem> = listOf(
        RoadmapItem(
            id = "week_1_sql",
            userId = userId,
            weekNumber = 1L,
            skillName = "SQL & Databases",
            topicTitle = "Relational Joins, Indexes & Query Tuning",
            resourceSuggestion = "PostgreSQL Tutorial + SQLBolt Interactive Lessons",
            miniProjectIdea = "Build a Student Course Tracker schema with normalized tables & analytics queries.",
            xpReward = 75L,
            completed = true
        ),
        RoadmapItem(
            id = "week_2_node",
            userId = userId,
            weekNumber = 2L,
            skillName = "Node.js / APIs",
            topicTitle = "REST Error Handling, Auth Middleware & Rate Limiting",
            resourceSuggestion = "Node.js Express Best Practices & Roadmap.sh Backend",
            miniProjectIdea = "Create a JWT-protected Bookmark API with Zod input validation.",
            xpReward = 90L,
            completed = false
        ),
        RoadmapItem(
            id = "week_3_system_design",
            userId = userId,
            weekNumber = 3L,
            skillName = "System Design",
            topicTitle = "Caching with Redis, Load Balancing & Queues",
            resourceSuggestion = "System Design Primer (GitHub) + ByteByteGo Visuals",
            miniProjectIdea = "Design a URL shortener architecture diagram with cache-aside strategy.",
            xpReward = 100L,
            completed = false
        ),
        RoadmapItem(
            id = "week_4_devops",
            userId = userId,
            weekNumber = 4L,
            skillName = "Git & DevOps",
            topicTitle = "Docker Multi-Stage Builds & GitHub Actions CI",
            resourceSuggestion = "Docker Official Getting Started + GitHub Skills",
            miniProjectIdea = "Containerize a React + Node full-stack app with automated test workflow.",
            xpReward = 100L,
            completed = false
        )
    )

    fun createInitialChat(userId: String = "demo_student", language: MentorLanguage = MentorLanguage.TANGLISH): List<MentorMessage> = listOf(
        MentorMessage(
            id = "welcome_buddy",
            userId = userId,
            sender = MessageSender.BUDDY.name,
            text = language.sampleGreeting,
            mood = BuddyMood.CHEERING.name,
            language = language.name
        )
    )
}
