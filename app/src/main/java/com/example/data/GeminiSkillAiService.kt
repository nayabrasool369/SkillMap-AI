package com.example.data

import android.util.Log
import com.example.model.BuddyMood
import com.example.model.InterviewEvaluation
import com.example.model.InterviewQuestion
import com.example.model.JdMatchAnalysis
import com.example.model.MentorLanguage
import com.example.model.MentorMessage
import com.example.model.MessageSender
import com.example.model.QuizQuestion
import com.example.model.RoadmapItem
import com.example.model.SkillLevel
import com.example.model.TargetJobRole
import com.example.model.UserSkill
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "GeminiSkillAi"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ExtractedSkillDraft(
    val name: String,
    val category: String,
    val level: SkillLevel
)

class GeminiSkillAiService {

    private val resumeSchema = Schema.obj(
        properties = mapOf(
            "skills" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Concise skill name, e.g. React / UI, Python, SQL & Databases"),
                        "category" to Schema.string(description = "Category like Frontend, Backend, Data, AI / ML, Mobile, Design, Tooling"),
                        "level" to Schema.enumeration(
                            values = listOf("BEGINNER", "INTERMEDIATE", "ADVANCED"),
                            description = "Estimated proficiency level from the resume"
                        )
                    )
                ),
                description = "Up to 8 extracted technical or design skills"
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "skillName" to Schema.string(description = "Which skill this question tests"),
                        "difficulty" to Schema.string(description = "Easy, Medium, or Hard"),
                        "scenario" to Schema.string(description = "Clear practical scenario or short coding problem"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 distinct multiple-choice answers"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index of the correct option (0..3)"),
                        "explanation" to Schema.string(description = "Friendly 2-sentence mentor explanation in the requested language")
                    )
                ),
                description = "Exactly 5 scenario or coding MCQs"
            )
        )
    )

    private val roadmapSchema = Schema.obj(
        properties = mapOf(
            "weeks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "weekNumber" to Schema.integer(description = "Week number from 1 to 4"),
                        "skillName" to Schema.string(description = "Target missing or weak skill"),
                        "topicTitle" to Schema.string(description = "Focused study topic for this week"),
                        "resourceSuggestion" to Schema.string(description = "Specific free learning resource name"),
                        "miniProjectIdea" to Schema.string(description = "Hands-on mini-project idea"),
                        "xpReward" to Schema.integer(description = "XP reward between 50 and 150")
                    )
                ),
                description = "4 weekly personalized study items"
            )
        )
    )

    private val interviewQuestionsSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.string(description = "Either 'HR' or 'Technical'"),
                        "focusSkill" to Schema.string(description = "Specific skill or competency assessed"),
                        "question" to Schema.string(description = "Clear interview question in the requested language")
                    )
                ),
                description = "Exactly 3 role-specific interview questions (1 HR + 2 Technical)"
            )
        )
    )

    private val interviewEvalSchema = Schema.obj(
        properties = mapOf(
            "confidenceScore" to Schema.integer(description = "Confidence & clarity score from 0 to 100"),
            "accuracyScore" to Schema.integer(description = "Technical/role accuracy score from 0 to 100"),
            "feedback" to Schema.string(description = "Encouraging 2-sentence evaluation of the answer"),
            "improvementTip" to Schema.string(description = "1 concrete, actionable tip to strengthen the answer")
        )
    )

    private val jdMatchSchema = Schema.obj(
        properties = mapOf(
            "jobTitleDetected" to Schema.string(description = "Concise job title detected from the job description"),
            "matchPercent" to Schema.integer(description = "Overall match percentage from 0 to 100"),
            "matchedKeywords" to Schema.array(
                items = Schema.string(),
                description = "Up to 8 skills/keywords from the JD that the student already possesses"
            ),
            "missingKeywords" to Schema.array(
                items = Schema.string(),
                description = "Up to 8 important keywords from the JD missing from the student's skills"
            ),
            "resumeTip" to Schema.string(description = "Practical 2-sentence advice on tailoring the resume")
        )
    )

    private val primaryResumeModel by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, resumeSchema, 4096) }
    private val fallbackResumeModel by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, resumeSchema, 4096) }

    private val primaryQuizModel by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema, 8192) }
    private val fallbackQuizModel by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema, 8192) }

    private val primaryRoadmapModel by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, roadmapSchema, 8192) }
    private val fallbackRoadmapModel by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, roadmapSchema, 8192) }

    private val primaryInterviewQModel by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, interviewQuestionsSchema, 4096) }
    private val fallbackInterviewQModel by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, interviewQuestionsSchema, 4096) }

    private val primaryInterviewEvalModel by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, interviewEvalSchema, 4096) }
    private val fallbackInterviewEvalModel by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, interviewEvalSchema, 4096) }

    private val primaryJdModel by lazy { createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, jdMatchSchema, 4096) }
    private val fallbackJdModel by lazy { createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, jdMatchSchema, 4096) }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = 2048
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemText) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun extractSkillsFromResume(
        resumeText: String,
        targetRole: TargetJobRole
    ): List<ExtractedSkillDraft> {
        val prompt = """
            Analyze the following student resume or bio for the target role "${targetRole.title}".
            Extract up to 8 concrete technical, analytical, or design skills mentioned or strongly evidenced,
            with a category and proficiency level (BEGINNER, INTERMEDIATE, or ADVANCED).
            
            Resume / Bio:
            $resumeText
        """.trimIndent()

        val jsonStr = runWithFallback(primaryResumeModel, fallbackResumeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Gemini returned an empty response.")

        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("skills")
        val result = mutableListOf<ExtractedSkillDraft>()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val name = item.optString("name").trim()
            if (name.isNotBlank()) {
                result += ExtractedSkillDraft(
                    name = name.take(55),
                    category = item.optString("category", "Core").take(35),
                    level = SkillLevel.fromRaw(item.optString("level"))
                )
            }
        }
        if (result.isEmpty()) {
            throw IllegalStateException("No skills could be extracted from that text. Try pasting more detail.")
        }
        return result
    }

    suspend fun generateAdaptiveQuiz(
        skills: List<UserSkill>,
        targetRole: TargetJobRole,
        language: MentorLanguage
    ): List<QuizQuestion> {
        val skillListText = if (skills.isEmpty()) {
            targetRole.benchmarks.keys.joinToString(", ")
        } else {
            skills.joinToString(", ") { "${it.name} (${it.levelEnum().label})" }
        }
        val langInstruction = languageStyleDirective(language)
        val prompt = """
            Generate exactly 5 practical, scenario-based or short coding multiple-choice questions
            to verify the student's proficiency for the target role "${targetRole.title}".
            Focus on these skills: $skillListText.
            Keep scenarios crisp (2-4 lines) and options clear and distinct (4 options each).
            Write the "explanation" field in this language style: $langInstruction
        """.trimIndent()

        val jsonStr = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Quiz generator returned an empty response.")

        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("questions")
        val questions = mutableListOf<QuizQuestion>()
        for (i in 0 until arr.length()) {
            val q = arr.getJSONObject(i)
            val optionsArr = q.getJSONArray("options")
            val options = (0 until optionsArr.length()).map { optionsArr.getString(it) }
            if (options.size >= 2) {
                questions += QuizQuestion(
                    id = "q_${i + 1}",
                    skillName = q.optString("skillName", targetRole.benchmarks.keys.first()),
                    difficulty = q.optString("difficulty", "Medium"),
                    scenario = q.getString("scenario"),
                    options = options.take(4),
                    correctIndex = q.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                    explanation = q.optString("explanation", "Great effort! Keep practicing this concept.")
                )
            }
        }
        if (questions.isEmpty()) throw IllegalStateException("Could not parse quiz questions.")
        return questions
    }

    suspend fun generatePersonalizedRoadmap(
        userId: String,
        missingSkills: List<String>,
        targetRole: TargetJobRole,
        language: MentorLanguage
    ): List<RoadmapItem> {
        val focusSkills = if (missingSkills.isEmpty()) {
            targetRole.benchmarks.keys.take(4).toList()
        } else {
            missingSkills.take(4)
        }
        val prompt = """
            Build a 4-week personalized learning roadmap (weeks 1 to 4) for a student aiming to become a "${targetRole.title}".
            Prioritize these missing or weak skills: ${focusSkills.joinToString(", ")}.
            For each week provide:
            - weekNumber (1..4)
            - skillName (under 55 chars)
            - topicTitle (concise topic under 100 chars)
            - resourceSuggestion (free reputable resource under 200 chars)
            - miniProjectIdea (practical mini-project under 250 chars)
            - xpReward (between 50 and 150)
            Keep descriptions motivating and tailored to ${languageStyleDirective(language)}.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryRoadmapModel, fallbackRoadmapModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Roadmap generator returned an empty response.")

        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("weeks")
        val items = mutableListOf<RoadmapItem>()
        for (i in 0 until arr.length()) {
            val w = arr.getJSONObject(i)
            val weekNum = w.optInt("weekNumber", i + 1).coerceIn(1, 12).toLong()
            val skill = w.optString("skillName", focusSkills.firstOrNull() ?: "Core Skills").take(58)
            items += RoadmapItem(
                id = "week_${weekNum}_${com.example.model.SkillCatalog.sanitizeDocId(skill)}_$i",
                userId = userId,
                weekNumber = weekNum,
                skillName = skill,
                topicTitle = w.optString("topicTitle", "Core Mastery").take(115),
                resourceSuggestion = w.optString("resourceSuggestion", "freeCodeCamp & Official Docs").take(235),
                miniProjectIdea = w.optString("miniProjectIdea", "Build a focused portfolio mini-project").take(295),
                xpReward = w.optInt("xpReward", 75).coerceIn(25, 300).toLong(),
                completed = false
            )
        }
        if (items.isEmpty()) throw IllegalStateException("Roadmap returned zero items.")
        return items
    }

    suspend fun streamMentorReply(
        history: List<MentorMessage>,
        userMessage: String,
        studentName: String,
        language: MentorLanguage,
        targetRole: TargetJobRole,
        skillSummary: String,
        onPartialText: (String) -> Unit
    ): Pair<String, BuddyMood> {
        val systemInstruction = """
            You are SkillBuddy, an adorable, energetic, and super supportive AI toy robot career mentor inside SkillMap AI.
            Student name: $studentName
            Target job role: ${targetRole.title}
            Student's current skill snapshot: $skillSummary
            
            CRITICAL LANGUAGE RULE:
            Respond STRICTLY in ${languageStyleDirective(language)}.
            Keep answers concise (3 to 6 warm, actionable sentences or crisp bullet points), practical, and encouraging.
            Do NOT use markdown tables. At the very end of your reply, optionally include nothing technical—just end warmly!
        """.trimIndent()

        val primaryChatModel = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction)
        val fallbackChatModel = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction)

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            val role = if (msg.senderEnum() == MessageSender.USER) "user" else "model"
            content(role) { text(msg.text) }
        }

        val reply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (reply.isBlank()) throw IllegalStateException("SkillBuddy returned an empty reply.")
        val lower = reply.lowercase()
        val inferredMood = when {
            "congrats" in lower || "awesome" in lower || "great job" in lower || "super" in lower || "శభాష్" in lower || "शाबाश" in lower || "அருமை" in lower || "சூப்பர்" in lower -> BuddyMood.CHEERING
            "step" in lower || "example" in lower || "means" in lower || "because" in lower || "first" in lower -> BuddyMood.EXPLAINING
            else -> BuddyMood.HAPPY
        }
        return reply.trim() to inferredMood
    }

    suspend fun generateMockInterviewQuestions(
        targetRole: TargetJobRole,
        skills: List<UserSkill>,
        language: MentorLanguage
    ): List<InterviewQuestion> {
        val skillSummary = if (skills.isEmpty()) {
            targetRole.benchmarks.keys.take(4).joinToString(", ")
        } else {
            skills.joinToString(", ") { "${it.name} (${it.effectiveScore()}%)" }
        }
        val prompt = """
            You are SkillBuddy acting as a friendly yet realistic AI Mock Interviewer for a "${targetRole.title}" candidate.
            Candidate's current skills: $skillSummary.
            Generate exactly 3 progressive interview questions:
            1) Question 1: HR / Behavioral motivation or teamwork question tailored to ${targetRole.title}.
            2) Question 2: Core Technical concept / practical debugging question for their top skill.
            3) Question 3: Real-world Technical scenario or system design question for ${targetRole.title}.
            Write every question strictly in: ${languageStyleDirective(language)}.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryInterviewQModel, fallbackInterviewQModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Interview generator returned an empty response.")

        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("questions")
        val questions = mutableListOf<InterviewQuestion>()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val qText = item.optString("question").trim()
            if (qText.isNotBlank()) {
                questions += InterviewQuestion(
                    index = questions.size,
                    type = item.optString("type", if (i == 0) "HR" else "Technical"),
                    focusSkill = item.optString("focusSkill", targetRole.shortTitle),
                    question = qText
                )
            }
        }
        if (questions.isEmpty()) throw IllegalStateException("Could not generate mock interview questions.")
        return questions.take(3)
    }

    suspend fun evaluateInterviewAnswer(
        question: InterviewQuestion,
        userAnswer: String,
        targetRole: TargetJobRole,
        language: MentorLanguage
    ): InterviewEvaluation {
        val prompt = """
            You are SkillBuddy evaluating a student's mock interview answer for the role "${targetRole.title}".
            Question (${question.type} - ${question.focusSkill}): ${question.question}
            Student's Answer: $userAnswer
            
            Score honestly yet encouragingly:
            - confidenceScore (0..100): structure, clarity, communication tone, and completeness.
            - accuracyScore (0..100): technical correctness and relevance to the question.
            Write "feedback" and "improvementTip" strictly in: ${languageStyleDirective(language)}.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryInterviewEvalModel, fallbackInterviewEvalModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Evaluator returned an empty response.")

        val obj = JSONObject(jsonStr)
        return InterviewEvaluation(
            questionIndex = question.index,
            question = question.question,
            userAnswer = userAnswer,
            confidenceScore = obj.optInt("confidenceScore", 70).coerceIn(10, 100),
            accuracyScore = obj.optInt("accuracyScore", 70).coerceIn(10, 100),
            feedback = obj.optString("feedback", "Good effort! Keep structuring your answers clearly."),
            improvementTip = obj.optString("improvementTip", "Add a concrete example or metric to make your answer stand out.")
        )
    }

    suspend fun analyzeJobDescription(
        jdText: String,
        skills: List<UserSkill>,
        targetRole: TargetJobRole,
        language: MentorLanguage
    ): JdMatchAnalysis {
        val skillSnapshot = if (skills.isEmpty()) {
            "No skills added yet (Target role: ${targetRole.title})"
        } else {
            skills.joinToString(", ") { "${it.name}: ${it.effectiveScore()}% (${if (it.verified) "verified" else "estimated"})" }
        }
        val prompt = """
            Compare the student's current verified/estimated skills against this pasted Job Description (from LinkedIn/Naukri).
            Student Target Role: ${targetRole.title}
            Student Skills: $skillSnapshot
            
            Job Description:
            $jdText
            
            Return:
            - jobTitleDetected: concise role title from the JD
            - matchPercent: realistic match percentage (0..100)
            - matchedKeywords: up to 8 skills/keywords from the JD that align with the student's skills
            - missingKeywords: up to 8 concrete keywords/skills required in the JD that the student should learn or add to their resume
            - resumeTip: 2 practical sentences in ${languageStyleDirective(language)} explaining how to close the gap and tailor their resume.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryJdModel, fallbackJdModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("JD Analyzer returned an empty response.")

        val obj = JSONObject(jsonStr)
        val matchedArr = obj.optJSONArray("matchedKeywords")
        val missingArr = obj.optJSONArray("missingKeywords")
        val matched = mutableListOf<String>()
        if (matchedArr != null) {
            for (i in 0 until matchedArr.length()) {
                matchedArr.optString(i).trim().takeIf { it.isNotBlank() }?.let { matched += it }
            }
        }
        val missing = mutableListOf<String>()
        if (missingArr != null) {
            for (i in 0 until missingArr.length()) {
                missingArr.optString(i).trim().takeIf { it.isNotBlank() }?.let { missing += it }
            }
        }
        return JdMatchAnalysis(
            jobTitleDetected = obj.optString("jobTitleDetected", targetRole.title).ifBlank { targetRole.title },
            matchPercent = obj.optInt("matchPercent", 60).coerceIn(5, 100),
            matchedKeywords = matched.distinct().take(8),
            missingKeywords = missing.distinct().take(8),
            resumeTip = obj.optString("resumeTip", "Highlight your verified projects and add the missing keywords as you practice them.")
        )
    }

    private fun languageStyleDirective(language: MentorLanguage): String = when (language) {
        MentorLanguage.ENGLISH -> "clear, friendly, encouraging English"
        MentorLanguage.TELUGU -> "natural, warm Telugu (using Telugu script, with common tech terms like React, API, SQL kept readable)"
        MentorLanguage.TANGLISH -> "friendly Tanglish / Tenglish (casual conversational Telugu written in English letters mixed naturally with English tech words, e.g., 'Super dosth! React hooks ante...')"
        MentorLanguage.TAMIL -> "warm, encouraging Tamil (using Tamil script, keeping standard tech terms like React, API, SQL, CI/CD clear)"
        MentorLanguage.HINDI -> "warm, encouraging Hindi (using Devanagari script, keeping standard tech terms like API, SQL, React clear)"
    }
}
