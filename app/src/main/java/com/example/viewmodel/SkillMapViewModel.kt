package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExtractedSkillDraft
import com.example.data.GeminiSkillAiService
import com.example.data.SkillMapRepository
import com.example.model.BuddyMood
import com.example.model.CareerMatchCalculator
import com.example.model.DemoProfileFactory
import com.example.model.InterviewEvaluation
import com.example.model.InterviewQuestion
import com.example.model.JdMatchAnalysis
import com.example.model.MentorLanguage
import com.example.model.MentorMessage
import com.example.model.MessageSender
import com.example.model.QuizQuestion
import com.example.model.RoadmapItem
import com.example.model.SkillCatalog
import com.example.model.SkillLevel
import com.example.model.TargetJobRole
import com.example.model.UserProfile
import com.example.model.UserSkill
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VM_TAG = "SkillMapVM"

sealed interface QuizUiState {
    data object Idle : QuizUiState
    data object Generating : QuizUiState
    data class InProgress(
        val questions: List<QuizQuestion>,
        val currentIndex: Int = 0,
        val selectedOptionIndex: Int? = null,
        val isSubmitted: Boolean = false,
        val answersBySkill: Map<String, Pair<Int, Int>> = emptyMap() // skill -> (correct, total)
    ) : QuizUiState

    data class Completed(
        val totalCorrect: Int,
        val totalQuestions: Int,
        val skillScores: Map<String, Int>,
        val earnedXp: Int
    ) : QuizUiState

    data class Error(val message: String) : QuizUiState
}

sealed interface MockInterviewState {
    data object Idle : MockInterviewState
    data object GeneratingQuestions : MockInterviewState
    data class InProgress(
        val questions: List<InterviewQuestion>,
        val currentIndex: Int = 0,
        val evaluations: List<InterviewEvaluation> = emptyList(),
        val isEvaluating: Boolean = false,
        val errorMessage: String? = null
    ) : MockInterviewState {
        val currentQuestion: InterviewQuestion get() = questions[currentIndex]
        val currentEvaluation: InterviewEvaluation? get() = evaluations.firstOrNull { it.questionIndex == currentIndex }
    }

    data class Completed(
        val evaluations: List<InterviewEvaluation>,
        val avgConfidence: Int,
        val avgAccuracy: Int,
        val earnedXp: Int
    ) : MockInterviewState

    data class Error(val message: String) : MockInterviewState
}

data class SkillMapUiState(
    val isLoading: Boolean = true,
    val isDemoMode: Boolean = false,
    val profile: UserProfile? = null,
    val skills: List<UserSkill> = emptyList(),
    val roadmap: List<RoadmapItem> = emptyList(),
    val chatMessages: List<MentorMessage> = emptyList(),
    val buddyMood: BuddyMood = BuddyMood.HAPPY,
    val buddyStatusTip: String = MentorLanguage.ENGLISH.sampleGreeting,
    val isExtractingSkills: Boolean = false,
    val extractedDrafts: List<ExtractedSkillDraft> = emptyList(),
    val extractError: String? = null,
    val isSavingOnboarding: Boolean = false,
    val quizState: QuizUiState = QuizUiState.Idle,
    val isGeneratingRoadmap: Boolean = false,
    val roadmapError: String? = null,
    val isSendingChat: Boolean = false,
    val streamingBuddyReply: String? = null,
    val chatError: String? = null,
    val isInterviewMode: Boolean = false,
    val interviewState: MockInterviewState = MockInterviewState.Idle,
    val isAnalyzingJd: Boolean = false,
    val jdMatchResult: JdMatchAnalysis? = null,
    val jdError: String? = null,
    val errorBanner: String? = null
)

class SkillMapViewModel(
    private val repository: SkillMapRepository?,
    private val aiService: GeminiSkillAiService,
    private val currentUserId: String?,
    private val startInDemoMode: Boolean = false
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        if (startInDemoMode || repository == null || currentUserId.isNullOrBlank()) {
            val demoProfile = DemoProfileFactory.createProfile()
            val demoSkills = DemoProfileFactory.createSkills()
            val demoRoadmap = DemoProfileFactory.createRoadmap()
            val demoChat = DemoProfileFactory.createInitialChat()
            SkillMapUiState(
                isLoading = false,
                isDemoMode = true,
                profile = demoProfile,
                skills = demoSkills,
                roadmap = demoRoadmap,
                chatMessages = demoChat,
                buddyMood = BuddyMood.CHEERING,
                buddyStatusTip = demoProfile.languageEnum().sampleGreeting
            )
        } else {
            SkillMapUiState(isLoading = true, isDemoMode = false)
        }
    )
    val uiState: StateFlow<SkillMapUiState> = _uiState.asStateFlow()

    init {
        if (!startInDemoMode && repository != null && !currentUserId.isNullOrBlank()) {
            observeUserStreams(repository, currentUserId)
        }
    }

    private fun observeUserStreams(repo: SkillMapRepository, uid: String) {
        viewModelScope.launch {
            repo.observeProfile(uid)
                .catch { error -> handleStreamException("profile", error) }
                .collect { profile ->
                    _uiState.update { state ->
                        val tip = profile?.languageEnum()?.sampleGreeting ?: state.buddyStatusTip
                        state.copy(
                            isLoading = false,
                            profile = profile,
                            buddyStatusTip = if (state.chatMessages.isEmpty()) tip else state.buddyStatusTip
                        )
                    }
                }
        }
        viewModelScope.launch {
            repo.observeSkills(uid)
                .catch { error -> handleStreamException("skills", error) }
                .collect { skills ->
                    _uiState.update { it.copy(skills = skills) }
                }
        }
        viewModelScope.launch {
            repo.observeRoadmap(uid)
                .catch { error -> handleStreamException("roadmap", error) }
                .collect { roadmap ->
                    _uiState.update { it.copy(roadmap = roadmap) }
                }
        }
        viewModelScope.launch {
            repo.observeChatMessages(uid)
                .catch { error -> handleStreamException("chat", error) }
                .collect { messages ->
                    val latestBuddy = messages.lastOrNull { it.senderEnum() == MessageSender.BUDDY }
                    _uiState.update { state ->
                        state.copy(
                            chatMessages = messages,
                            buddyMood = latestBuddy?.moodEnum() ?: state.buddyMood,
                            buddyStatusTip = latestBuddy?.text ?: state.buddyStatusTip
                        )
                    }
                }
        }
    }

    private fun handleStreamException(streamName: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.e(VM_TAG, "Error observing $streamName", root)
        _uiState.update {
            it.copy(
                isLoading = false,
                errorBanner = root.message ?: "Unable to sync $streamName from cloud."
            )
        }
    }

    fun dismissErrorBanner() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun extractSkillsFromResume(resumeText: String, targetRole: TargetJobRole) {
        if (resumeText.trim().length < 15) {
            _uiState.update { it.copy(extractError = "Please paste at least a short bio or resume snippet.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExtractingSkills = true,
                    extractError = null,
                    buddyMood = BuddyMood.THINKING
                )
            }
            try {
                val drafts = aiService.extractSkillsFromResume(resumeText, targetRole)
                _uiState.update {
                    it.copy(
                        isExtractingSkills = false,
                        extractedDrafts = drafts,
                        buddyMood = BuddyMood.CHEERING
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Resume extraction timed out", e)
                _uiState.update {
                    it.copy(
                        isExtractingSkills = false,
                        extractError = "Gemini timed out while reading your resume. Please try again.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Resume extraction failed", e)
                _uiState.update {
                    it.copy(
                        isExtractingSkills = false,
                        extractError = e.localizedMessage ?: "Failed to extract skills.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            }
        }
    }

    fun clearExtractedDrafts() {
        _uiState.update { it.copy(extractedDrafts = emptyList(), extractError = null) }
    }

    fun completeOnboarding(
        studentName: String,
        language: MentorLanguage,
        targetRole: TargetJobRole,
        selectedSkills: List<ExtractedSkillDraft>
    ) {
        val trimmedName = studentName.trim()
        if (trimmedName.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Please enter your name to continue.") }
            return
        }
        val uid = currentUserId ?: "demo_student"
        val resolvedSkills = (if (selectedSkills.isEmpty()) {
            targetRole.benchmarks.keys.take(4).map {
                ExtractedSkillDraft(it, "Core", SkillLevel.BEGINNER)
            }
        } else {
            selectedSkills
        }).mapIndexed { index, draft ->
            UserSkill(
                id = SkillCatalog.sanitizeDocId(draft.name, "skill_$index"),
                userId = uid,
                name = draft.name,
                category = draft.category,
                selfLevel = draft.level.name,
                verifiedScore = draft.level.initialScore.toLong(),
                verified = false
            )
        }

        val initialMatch = CareerMatchCalculator.computeRoleMatch(targetRole, resolvedSkills)
        val missing = initialMatch.gapSkills.ifEmpty { targetRole.benchmarks.keys.take(4).toList() }
        val starterRoadmap = missing.take(4).mapIndexed { idx, skillName ->
            RoadmapItem(
                id = "week_${idx + 1}_${SkillCatalog.sanitizeDocId(skillName)}",
                userId = uid,
                weekNumber = (idx + 1).toLong(),
                skillName = skillName,
                topicTitle = "Core Foundations & Practical Patterns in $skillName",
                resourceSuggestion = "Official Docs + Interactive Practice Track",
                miniProjectIdea = "Build a focused portfolio mini-project showcasing $skillName for ${targetRole.shortTitle}.",
                xpReward = (60 + idx * 15).toLong(),
                completed = false
            )
        }

        val profile = UserProfile(
            userId = uid,
            studentName = trimmedName.take(80),
            preferredLanguage = language.name,
            targetRole = targetRole.name,
            onboarded = true,
            xpPoints = 60L,
            streakDays = 1L,
            quizzesCompleted = 0L,
            unlockedBadges = listOf("first_spark")
        )
        val welcome = MentorMessage(
            id = "welcome_buddy",
            userId = uid,
            sender = MessageSender.BUDDY.name,
            text = language.sampleGreeting,
            mood = BuddyMood.CHEERING.name,
            language = language.name
        )

        if (_uiState.value.isDemoMode || repository == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    profile = profile,
                    skills = resolvedSkills,
                    roadmap = starterRoadmap,
                    chatMessages = listOf(welcome),
                    buddyMood = BuddyMood.CHEERING,
                    buddyStatusTip = welcome.text
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingOnboarding = true, errorBanner = null) }
            val result = repository.saveFullOnboarding(profile, resolvedSkills, starterRoadmap, welcome)
            _uiState.update { state ->
                state.copy(
                    isSavingOnboarding = false,
                    errorBanner = result.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun loadDemoProfile() {
        val uid = currentUserId ?: "demo_student"
        val demoProfile = DemoProfileFactory.createProfile(uid)
        val demoSkills = DemoProfileFactory.createSkills(uid)
        val demoRoadmap = DemoProfileFactory.createRoadmap(uid)
        val demoWelcome = DemoProfileFactory.createInitialChat(uid, demoProfile.languageEnum()).first()

        if (_uiState.value.isDemoMode || repository == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    profile = demoProfile,
                    skills = demoSkills,
                    roadmap = demoRoadmap,
                    chatMessages = listOf(demoWelcome),
                    buddyMood = BuddyMood.CHEERING,
                    buddyStatusTip = demoWelcome.text,
                    quizState = QuizUiState.Idle
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingOnboarding = true, errorBanner = null) }
            val result = repository.saveFullOnboarding(demoProfile, demoSkills, demoRoadmap, demoWelcome)
            _uiState.update {
                it.copy(
                    isSavingOnboarding = false,
                    buddyMood = BuddyMood.CHEERING,
                    errorBanner = result.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun updateLanguageAndRole(language: MentorLanguage, targetRole: TargetJobRole) {
        val current = _uiState.value.profile ?: return
        if (_uiState.value.isDemoMode || repository == null) {
            _uiState.update {
                it.copy(
                    profile = current.copy(
                        preferredLanguage = language.name,
                        targetRole = targetRole.name
                    ),
                    buddyMood = BuddyMood.HAPPY,
                    buddyStatusTip = language.sampleGreeting
                )
            }
            return
        }
        viewModelScope.launch {
            val res = repository.updateLanguageAndRole(language, targetRole)
            res.exceptionOrNull()?.let { err ->
                _uiState.update { it.copy(errorBanner = err.localizedMessage) }
            }
        }
    }

    fun startAdaptiveQuiz() {
        val profile = _uiState.value.profile ?: return
        val skills = _uiState.value.skills
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    quizState = QuizUiState.Generating,
                    buddyMood = BuddyMood.THINKING
                )
            }
            try {
                val questions = aiService.generateAdaptiveQuiz(
                    skills = skills,
                    targetRole = profile.roleEnum(),
                    language = profile.languageEnum()
                )
                _uiState.update {
                    it.copy(
                        quizState = QuizUiState.InProgress(questions = questions),
                        buddyMood = BuddyMood.EXPLAINING
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Quiz generation timed out", e)
                _uiState.update {
                    it.copy(
                        quizState = QuizUiState.Error("Quiz generation timed out. Tap Retry to try again."),
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Quiz generation failed", e)
                _uiState.update {
                    it.copy(
                        quizState = QuizUiState.Error(e.localizedMessage ?: "Failed to generate adaptive quiz."),
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            }
        }
    }

    fun selectQuizOption(optionIndex: Int) {
        val current = _uiState.value.quizState as? QuizUiState.InProgress ?: return
        if (current.isSubmitted) return
        _uiState.update {
            it.copy(quizState = current.copy(selectedOptionIndex = optionIndex))
        }
    }

    fun submitQuizAnswer() {
        val current = _uiState.value.quizState as? QuizUiState.InProgress ?: return
        val selected = current.selectedOptionIndex ?: return
        if (current.isSubmitted) return

        val question = current.questions[current.currentIndex]
        val isCorrect = selected == question.correctIndex
        val prevPair = current.answersBySkill[question.skillName] ?: (0 to 0)
        val updatedPair = (prevPair.first + if (isCorrect) 1 else 0) to (prevPair.second + 1)

        _uiState.update {
            it.copy(
                quizState = current.copy(
                    isSubmitted = true,
                    answersBySkill = current.answersBySkill + (question.skillName to updatedPair)
                ),
                buddyMood = if (isCorrect) BuddyMood.CHEERING else BuddyMood.EXPLAINING
            )
        }
    }

    fun advanceQuiz() {
        val current = _uiState.value.quizState as? QuizUiState.InProgress ?: return
        if (current.currentIndex < current.questions.lastIndex) {
            _uiState.update {
                it.copy(
                    quizState = current.copy(
                        currentIndex = current.currentIndex + 1,
                        selectedOptionIndex = null,
                        isSubmitted = false
                    ),
                    buddyMood = BuddyMood.THINKING
                )
            }
            return
        }

        // Compute Verified Skill Scores (0..100%) for each tested skill
        val skillScores = current.answersBySkill.mapValues { (skillName, pair) ->
            val (correct, total) = pair
            val accuracy = if (total > 0) (correct.toFloat() / total.toFloat()) else 0.5f
            val existingBase = _uiState.value.skills.firstOrNull {
                it.name.equals(skillName, ignoreCase = true)
            }?.effectiveScore() ?: 50
            val blended = ((accuracy * 75f) + (existingBase * 0.25f)).toInt()
            blended.coerceIn(25, 100)
        }
        val totalCorrect = current.answersBySkill.values.sumOf { it.first }
        val totalQuestions = current.questions.size
        val earnedXp = 40 + (totalCorrect * 25)

        val profile = _uiState.value.profile ?: return
        val existingSkills = _uiState.value.skills
        val newXp = profile.xpPoints + earnedXp
        val newQuizCount = profile.quizzesCompleted + 1L
        val newStreak = (profile.streakDays + 1L).coerceAtLeast(1L)
        val badges = computeUnlockedBadges(
            currentBadges = profile.unlockedBadges,
            xpPoints = newXp,
            quizzesCompleted = newQuizCount,
            streakDays = newStreak,
            chatCount = _uiState.value.chatMessages.size,
            role = profile.roleEnum(),
            skills = existingSkills
        )

        _uiState.update {
            it.copy(
                quizState = QuizUiState.Completed(
                    totalCorrect = totalCorrect,
                    totalQuestions = totalQuestions,
                    skillScores = skillScores,
                    earnedXp = earnedXp
                ),
                buddyMood = BuddyMood.CHEERING
            )
        }

        if (_uiState.value.isDemoMode || repository == null) {
            val uid = profile.userId
            val mutableSkills = existingSkills.toMutableList()
            skillScores.forEach { (skillName, score) ->
                val idx = mutableSkills.indexOfFirst {
                    it.name.equals(skillName, ignoreCase = true) ||
                        skillName.lowercase() in it.name.lowercase() ||
                        it.name.lowercase() in skillName.lowercase()
                }
                if (idx >= 0) {
                    mutableSkills[idx] = mutableSkills[idx].copy(
                        verifiedScore = score.toLong(),
                        verified = true
                    )
                } else {
                    mutableSkills += UserSkill(
                        id = SkillCatalog.sanitizeDocId(skillName),
                        userId = uid,
                        name = skillName,
                        category = "Assessed",
                        selfLevel = SkillLevel.INTERMEDIATE.name,
                        verifiedScore = score.toLong(),
                        verified = true
                    )
                }
            }
            _uiState.update {
                it.copy(
                    profile = profile.copy(
                        xpPoints = newXp,
                        quizzesCompleted = newQuizCount,
                        streakDays = newStreak,
                        unlockedBadges = badges
                    ),
                    skills = mutableSkills.sortedByDescending { s -> s.effectiveScore() }
                )
            }
            return
        }

        viewModelScope.launch {
            val res = repository.applyQuizResults(
                updatedSkills = skillScores,
                existingSkills = existingSkills,
                newXp = newXp,
                newQuizzesCount = newQuizCount,
                newStreak = newStreak,
                badges = badges
            )
            res.exceptionOrNull()?.let { err ->
                _uiState.update { it.copy(errorBanner = err.localizedMessage) }
            }
        }
    }

    fun resetQuiz() {
        _uiState.update { it.copy(quizState = QuizUiState.Idle, buddyMood = BuddyMood.HAPPY) }
    }

    fun toggleRoadmapItem(item: RoadmapItem) {
        val profile = _uiState.value.profile ?: return
        val nextCompleted = !item.completed
        val delta = if (nextCompleted) item.xpReward else -item.xpReward
        val nextXp = (profile.xpPoints + delta).coerceAtLeast(0L)
        val badges = computeUnlockedBadges(
            currentBadges = profile.unlockedBadges,
            xpPoints = nextXp,
            quizzesCompleted = profile.quizzesCompleted,
            streakDays = profile.streakDays,
            chatCount = _uiState.value.chatMessages.size,
            role = profile.roleEnum(),
            skills = _uiState.value.skills
        )

        if (_uiState.value.isDemoMode || repository == null) {
            _uiState.update { state ->
                state.copy(
                    profile = profile.copy(xpPoints = nextXp, unlockedBadges = badges),
                    roadmap = state.roadmap.map {
                        if (it.id == item.id) it.copy(completed = nextCompleted) else it
                    },
                    buddyMood = if (nextCompleted) BuddyMood.CHEERING else BuddyMood.HAPPY
                )
            }
            return
        }

        viewModelScope.launch {
            val res = repository.toggleRoadmapItem(
                itemId = item.id,
                completed = nextCompleted,
                updatedXp = nextXp,
                badges = badges,
                streakDays = profile.streakDays,
                quizzesCompleted = profile.quizzesCompleted
            )
            res.exceptionOrNull()?.let { err ->
                _uiState.update { it.copy(errorBanner = err.localizedMessage) }
            }
        }
    }

    fun regenerateRoadmapWithAi() {
        val profile = _uiState.value.profile ?: return
        val match = CareerMatchCalculator.computeRoleMatch(profile.roleEnum(), _uiState.value.skills)
        val gaps = match.gapSkills.ifEmpty { profile.roleEnum().benchmarks.keys.take(4).toList() }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingRoadmap = true,
                    roadmapError = null,
                    buddyMood = BuddyMood.THINKING
                )
            }
            try {
                val items = aiService.generatePersonalizedRoadmap(
                    userId = profile.userId,
                    missingSkills = gaps,
                    targetRole = profile.roleEnum(),
                    language = profile.languageEnum()
                )
                if (_uiState.value.isDemoMode || repository == null) {
                    _uiState.update {
                        it.copy(
                            isGeneratingRoadmap = false,
                            roadmap = items,
                            buddyMood = BuddyMood.CHEERING
                        )
                    }
                } else {
                    val saveRes = repository.replaceRoadmap(items)
                    _uiState.update {
                        it.copy(
                            isGeneratingRoadmap = false,
                            buddyMood = BuddyMood.CHEERING,
                            roadmapError = saveRes.exceptionOrNull()?.localizedMessage
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Roadmap generation timed out", e)
                _uiState.update {
                    it.copy(
                        isGeneratingRoadmap = false,
                        roadmapError = "Roadmap generation timed out. Please try again.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Roadmap generation failed", e)
                _uiState.update {
                    it.copy(
                        isGeneratingRoadmap = false,
                        roadmapError = e.localizedMessage ?: "Failed to build AI roadmap.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            }
        }
    }

    fun sendMentorMessage(rawMessage: String) {
        val userText = rawMessage.trim()
        if (userText.isBlank() || _uiState.value.isSendingChat) return
        val profile = _uiState.value.profile ?: return
        val language = profile.languageEnum()
        val role = profile.roleEnum()
        val skillSummary = _uiState.value.skills.joinToString(", ") {
            "${it.name}: ${it.effectiveScore()}% (${if (it.verified) "verified" else "estimated"})"
        }.ifBlank { "Just starting out" }

        val historySnapshot = _uiState.value.chatMessages

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSendingChat = true,
                    streamingBuddyReply = "",
                    chatError = null,
                    buddyMood = BuddyMood.THINKING
                )
            }

            if (_uiState.value.isDemoMode || repository == null) {
                val userMsg = MentorMessage(
                    id = "user_${System.currentTimeMillis()}",
                    userId = profile.userId,
                    sender = MessageSender.USER.name,
                    text = userText,
                    mood = BuddyMood.HAPPY.name,
                    language = language.name
                )
                _uiState.update { it.copy(chatMessages = it.chatMessages + userMsg) }
            } else {
                repository.addChatMessage(MessageSender.USER, userText, BuddyMood.HAPPY, language)
            }

            try {
                val (replyText, mood) = aiService.streamMentorReply(
                    history = historySnapshot,
                    userMessage = userText,
                    studentName = profile.studentName,
                    language = language,
                    targetRole = role,
                    skillSummary = skillSummary,
                    onPartialText = { partial ->
                        _uiState.update { it.copy(streamingBuddyReply = partial) }
                    }
                )

                val nextXp = profile.xpPoints + 15L
                val badges = computeUnlockedBadges(
                    currentBadges = profile.unlockedBadges,
                    xpPoints = nextXp,
                    quizzesCompleted = profile.quizzesCompleted,
                    streakDays = profile.streakDays,
                    chatCount = historySnapshot.size + 2,
                    role = role,
                    skills = _uiState.value.skills
                )

                if (_uiState.value.isDemoMode || repository == null) {
                    val buddyMsg = MentorMessage(
                        id = "buddy_${System.currentTimeMillis()}",
                        userId = profile.userId,
                        sender = MessageSender.BUDDY.name,
                        text = replyText,
                        mood = mood.name,
                        language = language.name
                    )
                    _uiState.update {
                        it.copy(
                            isSendingChat = false,
                            streamingBuddyReply = null,
                            chatMessages = it.chatMessages + buddyMsg,
                            buddyMood = mood,
                            buddyStatusTip = replyText,
                            profile = profile.copy(xpPoints = nextXp, unlockedBadges = badges)
                        )
                    }
                } else {
                    repository.addChatMessage(MessageSender.BUDDY, replyText, mood, language)
                    repository.awardBadgeAndXp(nextXp, profile.streakDays, profile.quizzesCompleted, badges)
                    _uiState.update {
                        it.copy(
                            isSendingChat = false,
                            streamingBuddyReply = null,
                            buddyMood = mood,
                            buddyStatusTip = replyText
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Mentor chat timed out", e)
                _uiState.update {
                    it.copy(
                        isSendingChat = false,
                        streamingBuddyReply = null,
                        chatError = "SkillBuddy took too long to respond. Please try again.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Mentor chat failed", e)
                _uiState.update {
                    it.copy(
                        isSendingChat = false,
                        streamingBuddyReply = null,
                        chatError = e.localizedMessage ?: "SkillBuddy ran into a connection error.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            }
        }
    }

    fun toggleInterviewMode(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                isInterviewMode = enabled,
                buddyMood = if (enabled) BuddyMood.EXPLAINING else BuddyMood.HAPPY
            )
        }
        if (enabled && _uiState.value.interviewState is MockInterviewState.Idle) {
            startMockInterview()
        }
    }

    fun startMockInterview() {
        val profile = _uiState.value.profile ?: return
        val skills = _uiState.value.skills
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isInterviewMode = true,
                    interviewState = MockInterviewState.GeneratingQuestions,
                    buddyMood = BuddyMood.THINKING
                )
            }
            try {
                val questions = aiService.generateMockInterviewQuestions(
                    targetRole = profile.roleEnum(),
                    skills = skills,
                    language = profile.languageEnum()
                )
                _uiState.update {
                    it.copy(
                        interviewState = MockInterviewState.InProgress(questions = questions),
                        buddyMood = BuddyMood.EXPLAINING
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Mock interview generation timed out", e)
                _uiState.update {
                    it.copy(
                        interviewState = MockInterviewState.Error("Mock interview timed out. Tap Retry to start."),
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Mock interview generation failed", e)
                _uiState.update {
                    it.copy(
                        interviewState = MockInterviewState.Error(e.localizedMessage ?: "Unable to prepare mock interview."),
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            }
        }
    }

    fun submitInterviewAnswer(rawAnswer: String) {
        val answer = rawAnswer.trim()
        val current = _uiState.value.interviewState as? MockInterviewState.InProgress ?: return
        if (answer.isBlank() || current.isEvaluating || current.currentEvaluation != null) return
        val profile = _uiState.value.profile ?: return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    interviewState = current.copy(isEvaluating = true, errorMessage = null),
                    buddyMood = BuddyMood.THINKING
                )
            }
            try {
                val evaluation = aiService.evaluateInterviewAnswer(
                    question = current.currentQuestion,
                    userAnswer = answer,
                    targetRole = profile.roleEnum(),
                    language = profile.languageEnum()
                )
                val nextMood = if (evaluation.accuracyScore >= 75) BuddyMood.CHEERING else BuddyMood.EXPLAINING
                _uiState.update { state ->
                    val latest = state.interviewState as? MockInterviewState.InProgress ?: current
                    state.copy(
                        interviewState = latest.copy(
                            isEvaluating = false,
                            evaluations = latest.evaluations + evaluation,
                            errorMessage = null
                        ),
                        buddyMood = nextMood
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Interview evaluation timed out", e)
                _uiState.update {
                    it.copy(
                        interviewState = current.copy(
                            isEvaluating = false,
                            errorMessage = "Evaluation timed out. Please tap Submit Answer again."
                        ),
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Interview evaluation failed", e)
                _uiState.update {
                    it.copy(
                        interviewState = current.copy(
                            isEvaluating = false,
                            errorMessage = e.localizedMessage ?: "Failed to evaluate answer."
                        ),
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            }
        }
    }

    fun advanceInterviewQuestion() {
        val current = _uiState.value.interviewState as? MockInterviewState.InProgress ?: return
        if (current.currentIndex < current.questions.lastIndex) {
            _uiState.update {
                it.copy(
                    interviewState = current.copy(
                        currentIndex = current.currentIndex + 1,
                        errorMessage = null
                    ),
                    buddyMood = BuddyMood.EXPLAINING
                )
            }
            return
        }

        val evals = current.evaluations
        val avgConf = if (evals.isEmpty()) 0 else evals.map { it.confidenceScore }.average().toInt()
        val avgAcc = if (evals.isEmpty()) 0 else evals.map { it.accuracyScore }.average().toInt()
        val earnedXp = 60

        val profile = _uiState.value.profile
        if (profile != null) {
            val nextXp = profile.xpPoints + earnedXp
            val badges = computeUnlockedBadges(
                currentBadges = profile.unlockedBadges,
                xpPoints = nextXp,
                quizzesCompleted = profile.quizzesCompleted,
                streakDays = profile.streakDays,
                chatCount = _uiState.value.chatMessages.size + 2,
                role = profile.roleEnum(),
                skills = _uiState.value.skills
            )
            if (_uiState.value.isDemoMode || repository == null) {
                _uiState.update {
                    it.copy(
                        profile = profile.copy(xpPoints = nextXp, unlockedBadges = badges)
                    )
                }
            } else {
                viewModelScope.launch {
                    repository.awardBadgeAndXp(nextXp, profile.streakDays, profile.quizzesCompleted, badges)
                }
            }
        }

        _uiState.update {
            it.copy(
                interviewState = MockInterviewState.Completed(
                    evaluations = evals,
                    avgConfidence = avgConf,
                    avgAccuracy = avgAcc,
                    earnedXp = earnedXp
                ),
                buddyMood = BuddyMood.CHEERING
            )
        }
    }

    fun resetMockInterview() {
        _uiState.update { it.copy(interviewState = MockInterviewState.Idle, buddyMood = BuddyMood.HAPPY) }
        startMockInterview()
    }

    fun analyzeJobDescription(jdText: String) {
        val cleaned = jdText.trim()
        if (cleaned.length < 25) {
            _uiState.update { it.copy(jdError = "Please paste a job description (at least a few lines) to analyze.") }
            return
        }
        val profile = _uiState.value.profile ?: return
        val skills = _uiState.value.skills

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzingJd = true,
                    jdError = null,
                    buddyMood = BuddyMood.THINKING
                )
            }
            try {
                val result = aiService.analyzeJobDescription(
                    jdText = cleaned,
                    skills = skills,
                    targetRole = profile.roleEnum(),
                    language = profile.languageEnum()
                )
                _uiState.update {
                    it.copy(
                        isAnalyzingJd = false,
                        jdMatchResult = result,
                        jdError = null,
                        buddyMood = if (result.matchPercent >= 70) BuddyMood.CHEERING else BuddyMood.EXPLAINING
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "JD analysis timed out", e)
                _uiState.update {
                    it.copy(
                        isAnalyzingJd = false,
                        jdError = "JD analysis timed out. Please try again.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "JD analysis failed", e)
                _uiState.update {
                    it.copy(
                        isAnalyzingJd = false,
                        jdError = e.localizedMessage ?: "Failed to analyze job description.",
                        buddyMood = BuddyMood.HAPPY
                    )
                }
            }
        }
    }

    fun clearJdAnalysis() {
        _uiState.update { it.copy(jdMatchResult = null, jdError = null) }
    }

    private fun computeUnlockedBadges(
        currentBadges: List<String>,
        xpPoints: Long,
        quizzesCompleted: Long,
        streakDays: Long,
        chatCount: Int,
        role: TargetJobRole,
        skills: List<UserSkill>
    ): List<String> {
        val set = currentBadges.toMutableSet()
        set += "first_spark"
        if (quizzesCompleted >= 1L) set += "quiz_challenger"
        if (xpPoints >= 300L) set += "gap_buster"
        if (chatCount >= 2) set += "polyglot_learner"
        if (streakDays >= 3L) set += "streak_hero"
        val match = CareerMatchCalculator.computeRoleMatch(role, skills).matchPercent
        if (match >= 75) set += "career_ready"
        return set.toList()
    }
}
