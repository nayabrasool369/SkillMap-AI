package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExtractedSkillDraft
import com.example.model.BuddyMood
import com.example.model.MentorLanguage
import com.example.model.SkillCatalog
import com.example.model.SkillLevel
import com.example.model.TargetJobRole
import com.example.ui.components.SkillBuddyMascot
import com.example.viewmodel.SkillMapUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    uiState: SkillMapUiState,
    onExtractResume: (String, TargetJobRole) -> Unit,
    onCompleteOnboarding: (String, MentorLanguage, TargetJobRole, List<ExtractedSkillDraft>) -> Unit,
    onLoadDemoProfile: () -> Unit
) {
    var studentName by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf(MentorLanguage.ENGLISH) }
    var selectedRole by remember { mutableStateOf(TargetJobRole.FULL_STACK) }
    var inputTab by remember { mutableIntStateOf(0) } // 0 = Resume AI, 1 = Manual Chips
    var resumeText by remember { mutableStateOf("") }
    val chosenSkills = remember { mutableStateListOf<ExtractedSkillDraft>() }

    LaunchedEffect(uiState.extractedDrafts) {
        if (uiState.extractedDrafts.isNotEmpty()) {
            chosenSkills.clear()
            chosenSkills.addAll(uiState.extractedDrafts)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkillBuddyMascot(mood = uiState.buddyMood, size = 60.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Welcome to SkillMap AI", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Let's personalize your career & mentor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onLoadDemoProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_load_demo_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Load Demo Profile (1-Click Setup)", fontWeight = FontWeight.SemiBold)
            }

            // 1. Name
            OutlinedTextField(
                value = studentName,
                onValueChange = { studentName = it },
                label = { Text("Your Name") },
                placeholder = { Text("e.g., Ananya Sharma") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )

            // 2. Preferred Mentor Language
            Text("Preferred Mentor Language", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MentorLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text("${lang.displayName} (${lang.subtitle})") },
                        leadingIcon = if (selectedLanguage == lang) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}")
                    )
                }
            }

            // 3. Target Job Role
            Text("Target Job Role", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TargetJobRole.entries.forEach { role ->
                    val isSelected = selectedRole == role
                    Card(
                        onClick = { selectedRole = role },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("role_card_${role.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(role.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    role.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected role",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Resume AI Extraction OR Manual Skill Chips
            Text("Your Current Skills", style = MaterialTheme.typography.titleMedium)
            TabRow(selectedTabIndex = inputTab) {
                Tab(
                    selected = inputTab == 0,
                    onClick = { inputTab = 0 },
                    text = { Text("Paste Resume (AI)") }
                )
                Tab(
                    selected = inputTab == 1,
                    onClick = { inputTab = 1 },
                    text = { Text("Select Skills") }
                )
            }

            if (inputTab == 0) {
                OutlinedTextField(
                    value = resumeText,
                    onValueChange = { resumeText = it },
                    label = { Text("Paste Resume / Projects / Bio") },
                    placeholder = { Text("Built React dashboards, REST APIs in Node.js, PostgreSQL queries, and Git CI pipelines...") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_text_input")
                )

                Button(
                    onClick = { onExtractResume(resumeText, selectedRole) },
                    enabled = !uiState.isExtractingSkills,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("extract_resume_skills_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (uiState.isExtractingSkills) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gemini AI Extracting Skills...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Extract Skills with Gemini AI", fontWeight = FontWeight.Bold)
                    }
                }

                if (!uiState.extractError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = uiState.extractError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "Tap skills to add, or tap added skills below to cycle Beginner / Intermediate / Advanced.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkillCatalog.popularSkills.forEach { (name, category) ->
                        val existing = chosenSkills.firstOrNull { it.name == name }
                        FilterChip(
                            selected = existing != null,
                            onClick = {
                                if (existing == null) {
                                    chosenSkills += ExtractedSkillDraft(name, category, SkillLevel.INTERMEDIATE)
                                } else {
                                    chosenSkills.remove(existing)
                                }
                            },
                            label = { Text(name) }
                        )
                    }
                }
            }

            if (chosenSkills.isNotEmpty()) {
                Text(
                    text = "Selected Skills (${chosenSkills.size}) — tap to cycle level:",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chosenSkills.forEachIndexed { idx, draft ->
                        FilterChip(
                            selected = true,
                            onClick = {
                                val nextLevel = when (draft.level) {
                                    SkillLevel.BEGINNER -> SkillLevel.INTERMEDIATE
                                    SkillLevel.INTERMEDIATE -> SkillLevel.ADVANCED
                                    SkillLevel.ADVANCED -> SkillLevel.BEGINNER
                                }
                                chosenSkills[idx] = draft.copy(level = nextLevel)
                            },
                            label = { Text("${draft.name} • ${draft.level.label}") }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    onCompleteOnboarding(studentName, selectedLanguage, selectedRole, chosenSkills.toList())
                },
                enabled = !uiState.isSavingOnboarding && studentName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("complete_onboarding_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (uiState.isSavingOnboarding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Launch My SkillMap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
