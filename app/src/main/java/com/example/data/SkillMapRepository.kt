package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BuddyMood
import com.example.model.MentorLanguage
import com.example.model.MentorMessage
import com.example.model.MessageSender
import com.example.model.RoadmapItem
import com.example.model.SkillCatalog
import com.example.model.SkillLevel
import com.example.model.TargetJobRole
import com.example.model.UserProfile
import com.example.model.UserSkill
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SkillMapRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId in observeProfile" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeSkills(userId: String): Flow<List<UserSkill>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId in observeSkills" }
        val colRef = db.collection("users").document(uid).collection("skills")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserSkill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.effectiveScore() }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeRoadmap(userId: String): Flow<List<RoadmapItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId in observeRoadmap" }
        val colRef = db.collection("users").document(uid).collection("roadmap")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoadmapItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.weekNumber }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeChatMessages(userId: String): Flow<List<MentorMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Mismatched userId in observeChatMessages" }
        val colRef = db.collection("users").document(uid).collection("chatMessages")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MentorMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun saveFullOnboarding(
        profile: UserProfile,
        skills: List<UserSkill>,
        roadmap: List<RoadmapItem>,
        welcomeMessage: MentorMessage
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userDocPath = "users/$uid"
        return try {
            require(profile.studentName.trim().length in 1..80) { "Name must be 1 to 80 characters" }
            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()

            val batch = db.batch()
            if (existingUser.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "studentName" to profile.studentName.trim().take(80),
                        "preferredLanguage" to profile.preferredLanguage,
                        "targetRole" to profile.targetRole,
                        "onboarded" to true,
                        "xpPoints" to profile.xpPoints,
                        "streakDays" to profile.streakDays,
                        "quizzesCompleted" to profile.quizzesCompleted,
                        "unlockedBadges" to profile.unlockedBadges.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "studentName" to profile.studentName.trim().take(80),
                        "preferredLanguage" to profile.preferredLanguage,
                        "targetRole" to profile.targetRole,
                        "onboarded" to true,
                        "xpPoints" to profile.xpPoints.coerceIn(0L, 1_000_000L),
                        "streakDays" to profile.streakDays.coerceIn(0L, 3650L),
                        "quizzesCompleted" to profile.quizzesCompleted.coerceIn(0L, 10_000L),
                        "unlockedBadges" to profile.unlockedBadges.take(20),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Clear previous skills/roadmap on fresh onboarding or demo load
            val oldSkills = userRef.collection("skills").get().await()
            oldSkills.documents.forEach { batch.delete(it.reference) }
            val oldRoadmap = userRef.collection("roadmap").get().await()
            oldRoadmap.documents.forEach { batch.delete(it.reference) }

            skills.take(15).forEachIndexed { idx, skill ->
                val skillId = SkillCatalog.sanitizeDocId(skill.id.ifBlank { skill.name }, "skill_$idx")
                val skillRef = userRef.collection("skills").document(skillId)
                batch.set(
                    skillRef,
                    mapOf(
                        "userId" to uid,
                        "name" to skill.name.trim().take(60),
                        "category" to skill.category.trim().take(40).ifBlank { "Core" },
                        "selfLevel" to skill.selfLevel,
                        "verifiedScore" to skill.verifiedScore.coerceIn(0L, 100L),
                        "verified" to skill.verified,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            roadmap.take(12).forEachIndexed { idx, item ->
                val itemId = SkillCatalog.sanitizeDocId(item.id.ifBlank { "week_${item.weekNumber}_$idx" }, "week_$idx")
                val itemRef = userRef.collection("roadmap").document(itemId)
                batch.set(
                    itemRef,
                    mapOf(
                        "userId" to uid,
                        "weekNumber" to item.weekNumber.coerceIn(1L, 12L),
                        "skillName" to item.skillName.trim().take(60),
                        "topicTitle" to item.topicTitle.trim().take(120),
                        "resourceSuggestion" to item.resourceSuggestion.trim().take(240),
                        "miniProjectIdea" to item.miniProjectIdea.trim().take(300),
                        "xpReward" to item.xpReward.coerceIn(10L, 500L),
                        "completed" to item.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val existingChats = userRef.collection("chatMessages").get().await()
            if (existingChats.isEmpty) {
                val msgId = SkillCatalog.sanitizeDocId(welcomeMessage.id.ifBlank { "welcome_buddy" }, "msg")
                batch.set(
                    userRef.collection("chatMessages").document(msgId),
                    mapOf(
                        "userId" to uid,
                        "sender" to welcomeMessage.sender,
                        "text" to welcomeMessage.text.trim().take(4000),
                        "mood" to welcomeMessage.mood,
                        "language" to welcomeMessage.language,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocPath)
            Result.failure(e)
        }
    }

    suspend fun updateLanguageAndRole(
        language: MentorLanguage,
        role: TargetJobRole
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "preferredLanguage" to language.name,
                    "targetRole" to role.name,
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

    suspend fun applyQuizResults(
        updatedSkills: Map<String, Int>,
        existingSkills: List<UserSkill>,
        newXp: Long,
        newQuizzesCount: Long,
        newStreak: Long,
        badges: List<String>
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val batch = db.batch()

            batch.update(
                userRef,
                mapOf(
                    "xpPoints" to newXp.coerceIn(0L, 1_000_000L),
                    "quizzesCompleted" to newQuizzesCount.coerceIn(0L, 10_000L),
                    "streakDays" to newStreak.coerceIn(0L, 3650L),
                    "unlockedBadges" to badges.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            updatedSkills.forEach { (skillName, score) ->
                val clamped = score.coerceIn(0, 100).toLong()
                val match = existingSkills.firstOrNull {
                    it.name.equals(skillName, ignoreCase = true) ||
                        skillName.lowercase() in it.name.lowercase() ||
                        it.name.lowercase() in skillName.lowercase()
                }
                if (match != null && match.id.isNotBlank()) {
                    val skillRef = userRef.collection("skills").document(match.id)
                    batch.update(
                        skillRef,
                        mapOf(
                            "verifiedScore" to clamped,
                            "verified" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val skillId = SkillCatalog.sanitizeDocId(skillName, "skill")
                    val skillRef = userRef.collection("skills").document(skillId)
                    val level = when {
                        clamped >= 80 -> SkillLevel.ADVANCED.name
                        clamped >= 55 -> SkillLevel.INTERMEDIATE.name
                        else -> SkillLevel.BEGINNER.name
                    }
                    batch.set(
                        skillRef,
                        mapOf(
                            "userId" to uid,
                            "name" to skillName.trim().take(60),
                            "category" to "Assessed",
                            "selfLevel" to level,
                            "verifiedScore" to clamped,
                            "verified" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoadmapItem(
        itemId: String,
        completed: Boolean,
        updatedXp: Long,
        badges: List<String>,
        streakDays: Long,
        quizzesCompleted: Long
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Roadmap item ID cannot be blank" }
            val userRef = db.collection("users").document(uid)
            val itemRef = userRef.collection("roadmap").document(itemId)
            path = itemRef.path

            val batch = db.batch()
            batch.update(
                itemRef,
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "xpPoints" to updatedXp.coerceIn(0L, 1_000_000L),
                    "streakDays" to streakDays.coerceIn(0L, 3650L),
                    "quizzesCompleted" to quizzesCompleted.coerceIn(0L, 10_000L),
                    "unlockedBadges" to badges.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun replaceRoadmap(items: List<RoadmapItem>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val roadmapCol = db.collection("users").document(uid).collection("roadmap")
            path = roadmapCol.path
            val existing = roadmapCol.get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            items.take(12).forEachIndexed { idx, item ->
                val itemId = SkillCatalog.sanitizeDocId(item.id.ifBlank { "week_${item.weekNumber}_$idx" }, "week_$idx")
                batch.set(
                    roadmapCol.document(itemId),
                    mapOf(
                        "userId" to uid,
                        "weekNumber" to item.weekNumber.coerceIn(1L, 12L),
                        "skillName" to item.skillName.trim().take(60),
                        "topicTitle" to item.topicTitle.trim().take(120),
                        "resourceSuggestion" to item.resourceSuggestion.trim().take(240),
                        "miniProjectIdea" to item.miniProjectIdea.trim().take(300),
                        "xpReward" to item.xpReward.coerceIn(10L, 500L),
                        "completed" to item.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        sender: MessageSender,
        text: String,
        mood: BuddyMood,
        language: MentorLanguage
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("chatMessages")
            val docId = "msg_${System.currentTimeMillis()}_${(100..999).random()}"
            val docRef = colRef.document(docId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "sender" to sender.name,
                    "text" to text.trim().take(4000),
                    "mood" to mood.name,
                    "language" to language.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun awardBadgeAndXp(
        xpPoints: Long,
        streakDays: Long,
        quizzesCompleted: Long,
        badges: List<String>
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "xpPoints" to xpPoints.coerceIn(0L, 1_000_000L),
                    "streakDays" to streakDays.coerceIn(0L, 3650L),
                    "quizzesCompleted" to quizzesCompleted.coerceIn(0L, 10_000L),
                    "unlockedBadges" to badges.take(20),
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
}
