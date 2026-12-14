package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.JdMatchAnalysis
import com.example.model.TargetJobRole
import com.example.ui.theme.MintSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JdMatcherCard(
    targetRole: TargetJobRole,
    isAnalyzing: Boolean,
    jdMatchResult: JdMatchAnalysis?,
    jdError: String?,
    onAnalyzeJd: (String) -> Unit,
    onClearResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    var jdInput by rememberSaveable { mutableStateOf("") }

    val sampleJd = rememberSampleJd(targetRole)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.WorkOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("JD Match Analyzer", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Paste a LinkedIn or Naukri job description",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                AssistChip(
                    onClick = { jdInput = sampleJd },
                    label = { Text("Sample JD", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("fill_sample_jd_chip")
                )
            }

            OutlinedTextField(
                value = jdInput,
                onValueChange = { jdInput = it },
                label = { Text("Paste Job Description") },
                placeholder = { Text("Requirements: React, TypeScript, Node.js, PostgreSQL, Docker, REST APIs...") },
                minLines = 3,
                maxLines = 6,
                enabled = !isAnalyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("jd_matcher_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Button(
                onClick = { onAnalyzeJd(jdInput) },
                enabled = !isAnalyzing && jdInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("analyze_jd_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Matching Skills Against JD...")
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyze JD Match", fontWeight = FontWeight.Bold)
                }
            }

            if (!jdError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = jdError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (jdMatchResult != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = jdMatchResult.jobTitleDetected,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Resume & Skill Alignment",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "${jdMatchResult.matchPercent}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (jdMatchResult.matchedKeywords.isNotEmpty()) {
                            Text(
                                text = "Matched Keywords (${jdMatchResult.matchedKeywords.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                jdMatchResult.matchedKeywords.forEach { kw ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = MintSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = kw,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (jdMatchResult.missingKeywords.isNotEmpty()) {
                            Text(
                                text = "Missing Keywords to Add (${jdMatchResult.missingKeywords.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                jdMatchResult.missingKeywords.forEach { kw ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AddCircleOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = kw,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = jdMatchResult.resumeTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = {
                                jdInput = ""
                                onClearResult()
                            }) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun rememberSampleJd(role: TargetJobRole): String = when (role) {
    TargetJobRole.FULL_STACK -> "Hiring Full-Stack Software Engineer (React, TypeScript, Node.js, Express, PostgreSQL, Redis, Docker, GitHub Actions CI/CD, System Design & REST APIs). Build responsive web apps and scalable backend microservices."
    TargetJobRole.DATA_ANALYST -> "Looking for a Data Analyst proficient in SQL, PostgreSQL, Python (Pandas/NumPy), Power BI / Tableau dashboards, A/B testing, Excel financial modeling, and stakeholder storytelling."
    TargetJobRole.AI_ML -> "Seeking AI/ML Engineer with Python, PyTorch, Machine Learning, LLM prompt engineering, RAG pipelines, vector databases, FastAPI deployment, and MLOps monitoring."
    TargetJobRole.MOBILE_APP -> "Android Mobile Developer needed: Kotlin, Jetpack Compose, Material 3, Coroutines, Firebase Firestore, REST APIs, Clean Architecture MVVM, and unit testing."
    TargetJobRole.UI_UX -> "UI/UX Product Designer: Figma interactive prototyping, scalable Design Systems, WCAG accessibility audits, wireframing, user research interviews, and usability testing."
}
