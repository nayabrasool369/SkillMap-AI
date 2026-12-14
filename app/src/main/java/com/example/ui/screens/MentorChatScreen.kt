package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BuddyMood
import com.example.model.MentorLanguage
import com.example.model.MentorMessage
import com.example.model.MessageSender
import com.example.model.UserProfile
import com.example.ui.components.MockInterviewView
import com.example.ui.components.SkillBuddyMascot
import com.example.viewmodel.MockInterviewState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MentorChatScreen(
    profile: UserProfile,
    messages: List<MentorMessage>,
    streamingReply: String?,
    isSending: Boolean,
    chatError: String?,
    buddyMood: BuddyMood,
    isSpeaking: Boolean,
    activeUtteranceId: String?,
    isInterviewMode: Boolean,
    interviewState: MockInterviewState,
    onToggleInterviewMode: (Boolean) -> Unit,
    onStartInterview: () -> Unit,
    onSubmitInterviewAnswer: (String) -> Unit,
    onAdvanceInterviewQuestion: () -> Unit,
    onSelectLanguage: (MentorLanguage) -> Unit,
    onSendMessage: (String) -> Unit,
    onSpeakMessage: (String, MentorLanguage, String) -> Unit
) {
    val activeLanguage = profile.languageEnum()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = remember(activeLanguage) {
        when (activeLanguage) {
            MentorLanguage.TELUGU -> listOf(
                "నా స్కిల్ గ్యాప్ ఎలా తగ్గించుకోవాలి?",
                "ఈ వారం ఏ ప్రాజెక్ట్ చేయాలి?",
                "మోటివేషన్ ఇవ్వు!"
            )
            MentorLanguage.TANGLISH -> listOf(
                "Naa top skill gap ni ela improve cheyali?",
                "Oka cool mini-project idea cheppu!",
                "Interview ki quick tips ivvu dosth!"
            )
            MentorLanguage.TAMIL -> listOf(
                "என் டாப் ஸ்கில் கேப்பை எப்படி குறைப்பது?",
                "இந்த வாரம் ஒரு மினி-புராஜெக்ட் சொல்லுங்கள்!",
                "இன்டர்வியூ டிப்ஸ் சொல்லுங்கள் நண்பா!"
            )
            MentorLanguage.HINDI -> listOf(
                "अपना स्किल गैप कैसे कम करूँ?",
                "इस हफ्ते कौन सा मिनी-प्रोजेक्ट बनाऊँ?",
                "इंटरव्यू के लिए मोटिवेशन दो!"
            )
            MentorLanguage.ENGLISH -> listOf(
                "How do I close my top skill gap?",
                "Suggest a mini-project for my portfolio",
                "Quiz me on a key interview concept!"
            )
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + if (streamingReply != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // SkillBuddy Toy Mentor Header
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkillBuddyMascot(
                        mood = buddyMood,
                        isSpeaking = isSpeaking,
                        size = 72.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isInterviewMode) "SkillBuddy Interviewer" else "SkillBuddy Mentor",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mood: ${buddyMood.label} • Speaking ${activeLanguage.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Interview Mode",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = isInterviewMode,
                            onCheckedChange = onToggleInterviewMode,
                            modifier = Modifier.testTag("interview_mode_toggle")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MentorLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = lang == activeLanguage,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        if (isInterviewMode) {
            MockInterviewView(
                interviewState = interviewState,
                targetRole = profile.roleEnum(),
                language = activeLanguage,
                isSpeaking = isSpeaking,
                activeUtteranceId = activeUtteranceId,
                onStartInterview = onStartInterview,
                onSubmitAnswer = onSubmitInterviewAnswer,
                onNextQuestion = onAdvanceInterviewQuestion,
                onSpeakText = onSpeakMessage
            )
        } else {
            // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 760.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id.ifBlank { "${it.sender}_${it.text.hashCode()}" } }) { msg ->
                val isBuddy = msg.senderEnum() == MessageSender.BUDDY
                val utteranceTag = msg.id.ifBlank { "msg_${msg.text.hashCode()}" }
                val speakingThis = isSpeaking && activeUtteranceId == utteranceTag

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isBuddy) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 320.dp),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isBuddy) 4.dp else 18.dp,
                            bottomEnd = if (isBuddy) 18.dp else 4.dp
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isBuddy) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primary
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isBuddy) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onPrimary
                            )
                            if (isBuddy) {
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(
                                        onClick = { onSpeakMessage(msg.text, activeLanguage, utteranceTag) },
                                        modifier = Modifier.testTag("speak_msg_$utteranceTag")
                                    ) {
                                        Icon(
                                            imageVector = if (speakingThis) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (speakingThis) "Stop audio" else "Listen to SkillBuddy",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (speakingThis) "Stop" else "Listen", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (streamingReply != null) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        Card(
                            modifier = Modifier.widthIn(max = 320.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = streamingReply.ifBlank { "SkillBuddy is thinking..." },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!chatError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .widthIn(max = 740.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = chatError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Quick Doubt Chips
        FlowRow(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { suggestion ->
                AssistChip(
                    onClick = { if (!isSending) onSendMessage(suggestion) },
                    label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Input Composer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask SkillBuddy in ${activeLanguage.displayName}...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("mentor_chat_input"),
                shape = RoundedCornerShape(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilledIconButton(
                onClick = {
                    val toSend = inputText
                    inputText = ""
                    onSendMessage(toSend)
                },
                enabled = inputText.isNotBlank() && !isSending,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("mentor_chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message to SkillBuddy"
                )
            }
        }
        }
    }
}
