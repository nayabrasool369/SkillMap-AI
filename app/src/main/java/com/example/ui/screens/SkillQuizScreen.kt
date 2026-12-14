package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BuddyMood
import com.example.model.MentorLanguage
import com.example.model.TargetJobRole
import com.example.ui.components.SkillBuddyMascot
import com.example.ui.theme.MintSecondary
import com.example.viewmodel.QuizUiState

@Composable
fun SkillQuizScreen(
    quizState: QuizUiState,
    targetRole: TargetJobRole,
    language: MentorLanguage,
    buddyMood: BuddyMood,
    isSpeaking: Boolean,
    onStartQuiz: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onSubmitAnswer: () -> Unit,
    onAdvanceQuiz: () -> Unit,
    onResetQuiz: () -> Unit,
    onSpeakText: (String) -> Unit,
    onOpenGapRadar: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (quizState) {
                    is QuizUiState.Idle -> {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SkillBuddyMascot(mood = BuddyMood.HAPPY, size = 112.dp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Adaptive Skill Quiz", style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Gemini AI will generate 5 real-world scenario & coding questions tailored to your skills for ${targetRole.title}. SkillBuddy will give instant feedback in ${language.displayName}!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = onStartQuiz,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("start_adaptive_quiz_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Filled.Quiz, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generate 5-Question Quiz", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    is QuizUiState.Generating -> {
                        Card(shape = RoundedCornerShape(24.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SkillBuddyMascot(mood = BuddyMood.THINKING, size = 110.dp)
                                Spacer(modifier = Modifier.height(14.dp))
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Crafting 5 tailored scenarios with Gemini AI...",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Calibrating for ${targetRole.shortTitle} in ${language.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is QuizUiState.Error -> {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = "Couldn't Load Quiz",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = quizState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onStartQuiz,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry")
                                }
                            }
                        }
                    }

                    is QuizUiState.InProgress -> {
                        val question = quizState.questions[quizState.currentIndex]
                        val isCorrect = quizState.isSubmitted && quizState.selectedOptionIndex == question.correctIndex

                        // Progress + Buddy Reaction Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SkillBuddyMascot(
                                mood = buddyMood,
                                isSpeaking = isSpeaking,
                                size = 64.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Question ${quizState.currentIndex + 1} of ${quizState.questions.size}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${question.skillName} • ${question.difficulty}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (quizState.currentIndex + 1).toFloat() / quizState.questions.size.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }

                        // Scenario Card
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = question.scenario,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }

                        // Options
                        question.options.forEachIndexed { idx, optionText ->
                            val selected = quizState.selectedOptionIndex == idx
                            val borderColor = when {
                                quizState.isSubmitted && idx == question.correctIndex -> MintSecondary
                                quizState.isSubmitted && selected && idx != question.correctIndex -> MaterialTheme.colorScheme.error
                                selected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            }
                            val containerColor = when {
                                quizState.isSubmitted && idx == question.correctIndex -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                quizState.isSubmitted && selected && idx != question.correctIndex -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.surface
                            }

                            Card(
                                onClick = { onSelectOption(idx) },
                                enabled = !quizState.isSubmitted,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(if (selected || (quizState.isSubmitted && idx == question.correctIndex)) 2.dp else 1.dp, borderColor),
                                colors = CardDefaults.cardColors(containerColor = containerColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_option_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = ('A' + idx).toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Feedback card after submission
                        if (quizState.isSubmitted) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCorrect) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.tertiaryContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isCorrect) "SkillBuddy: Spot On!" else "SkillBuddy: Great Try!",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedButton(
                                            onClick = { onSpeakText(question.explanation) },
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Listen to explanation",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isSpeaking) "Stop" else "Speak", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(question.explanation, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        Button(
                            onClick = { if (quizState.isSubmitted) onAdvanceQuiz() else onSubmitAnswer() },
                            enabled = quizState.selectedOptionIndex != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("quiz_submit_next_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = when {
                                    !quizState.isSubmitted -> "Check Answer"
                                    quizState.currentIndex < quizState.questions.lastIndex -> "Next Question"
                                    else -> "Finish & Calculate Verified Scores"
                                },
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }

                    is QuizUiState.Completed -> {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SkillBuddyMascot(mood = BuddyMood.CHEERING, size = 110.dp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Verified Skills Updated!", style = MaterialTheme.typography.headlineSmall)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Scored ${quizState.totalCorrect}/${quizState.totalQuestions} • Earned +${quizState.earnedXp} XP!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MintSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                quizState.skillScores.forEach { (skill, score) ->
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MintSecondary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(skill, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text("$score%", style = MaterialTheme.typography.titleSmall, color = MintSecondary, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Button(
                                    onClick = onOpenGapRadar,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("View Updated Skill-Gap Radar", fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onResetQuiz,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Take Another Quiz")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
