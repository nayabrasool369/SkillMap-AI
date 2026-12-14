package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CareerMatchCalculator
import com.example.model.UserProfile
import com.example.ui.components.GamificationStrip
import com.example.ui.components.JdMatcherCard
import com.example.ui.components.SkillBuddyCompanionCard
import com.example.ui.components.SkillCertificateDialog
import com.example.ui.theme.MintSecondary
import com.example.viewmodel.SkillMapUiState

@Composable
fun DashboardScreen(
    uiState: SkillMapUiState,
    profile: UserProfile,
    isSpeaking: Boolean,
    onToggleSpeakBuddy: () -> Unit,
    onNavigateToQuiz: () -> Unit,
    onNavigateToGapRadar: () -> Unit,
    onNavigateToMentorChat: () -> Unit,
    onAnalyzeJd: (String) -> Unit,
    onClearJdResult: () -> Unit,
    onSignOutOrExitDemo: () -> Unit
) {
    val targetRole = profile.roleEnum()
    val language = profile.languageEnum()
    var showCertificate by rememberSaveable { mutableStateOf(false) }
    val roleMatch = remember(targetRole, uiState.skills) {
        CareerMatchCalculator.computeRoleMatch(targetRole, uiState.skills)
    }
    val completedRoadmap = uiState.roadmap.count { it.completed }

    if (showCertificate) {
        SkillCertificateDialog(
            profile = profile,
            skills = uiState.skills,
            onDismiss = { showCertificate = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Hi, ${profile.studentName}!",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        if (uiState.isDemoMode) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "Demo Mode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Goal: ${targetRole.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onSignOutOrExitDemo,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = if (uiState.isDemoMode) "Exit Demo" else "Sign Out"
                    )
                }
            }
        }

        item {
            GamificationStrip(
                xpPoints = profile.xpPoints,
                streakDays = profile.streakDays,
                unlockedBadgesCount = profile.unlockedBadges.size,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        item {
            SkillBuddyCompanionCard(
                studentName = profile.studentName,
                mood = uiState.buddyMood,
                message = uiState.buddyStatusTip,
                language = language,
                isSpeaking = isSpeaking,
                onToggleSpeak = onToggleSpeakBuddy,
                onOpenChat = onNavigateToMentorChat,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Career Readiness", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${targetRole.title} • $completedRoadmap/${uiState.roadmap.size} roadmap tasks done",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${roleMatch.matchPercent}%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (roleMatch.gapSkills.isNotEmpty()) {
                        Text(
                            text = "Top Gaps: ${roleMatch.gapSkills.take(3).joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(
                            text = "Great alignment! Take a fresh quiz to boost your verified scores.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onNavigateToQuiz,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_start_quiz_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Skill Quiz", fontWeight = FontWeight.SemiBold)
                        }

                        FilledTonalButton(
                            onClick = onNavigateToGapRadar,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_open_radar_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gap Radar", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { showCertificate = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("view_skill_certificate_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Skill Certificate", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            JdMatcherCard(
                targetRole = targetRole,
                isAnalyzing = uiState.isAnalyzingJd,
                jdMatchResult = uiState.jdMatchResult,
                jdError = uiState.jdError,
                onAnalyzeJd = onAnalyzeJd,
                onClearResult = onClearJdResult,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text("Your Skill Matrix (${uiState.skills.size})", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${uiState.skills.count { it.verified }} verified",
                    style = MaterialTheme.typography.labelMedium,
                    color = MintSecondary
                )
            }
        }

        items(uiState.skills, key = { it.id.ifBlank { it.name } }) { skill ->
            val score = skill.effectiveScore()
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (skill.verified) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                                contentDescription = if (skill.verified) "Verified skill" else "Estimated skill",
                                tint = if (skill.verified) MintSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(skill.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${skill.category} • ${if (skill.verified) "Quiz Verified" else "Self-Assessed (${skill.levelEnum().label})"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = "$score%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (score >= 75) MintSecondary else MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { (score / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (skill.verified) MintSecondary else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}
