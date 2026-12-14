package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.BuddyMood
import com.example.model.MentorLanguage
import com.example.ui.theme.AmberGold
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MintBright
import com.example.ui.theme.VioletAccent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SkillBuddyMascot(
    mood: BuddyMood,
    isSpeaking: Boolean = false,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "skillBuddyAnim")
    val bobOffset by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mood == BuddyMood.CHEERING) 650 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )

    val visorAccent = when (mood) {
        BuddyMood.HAPPY -> MintBright
        BuddyMood.THINKING -> VioletAccent
        BuddyMood.CHEERING -> AmberGold
        BuddyMood.EXPLAINING -> Color(0xFF38BDF8)
    }

    Spacer(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bobOffset * (this.size.height / 120f)
            }
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                if (w <= 1f || h <= 1f) {
                    return@drawWithCache onDrawBehind {}
                }

                val cx = w / 2f
                val cy = h / 2f
                val auraRadius = (w * 0.48f).coerceAtLeast(1f)
                val auraBrush = Brush.radialGradient(
                    colors = listOf(visorAccent.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = auraRadius
                )

                val headTop = cy - h * 0.24f
                val headW = w * 0.58f
                val headH = h * 0.48f
                val headLeft = cx - headW / 2f
                val headCorner = CornerRadius(w * 0.16f, w * 0.16f)
                val headBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF4338CA), Color(0xFF1E1B4B)),
                    startY = headTop,
                    endY = headTop + headH
                )

                val visorMarginX = w * 0.06f
                val visorMarginY = h * 0.07f
                val visorLeft = headLeft + visorMarginX
                val visorTop = headTop + visorMarginY
                val visorW = headW - visorMarginX * 2f
                val visorH = headH - visorMarginY * 2f
                val visorCorner = CornerRadius(w * 0.11f, w * 0.11f)

                val earRadius = w * 0.075f
                val eyeY = visorTop + visorH * 0.42f
                val leftEyeX = cx - visorW * 0.22f
                val rightEyeX = cx + visorW * 0.22f
                val eyeRadius = w * 0.052f
                val cheeringStroke = Stroke(width = w * 0.036f, cap = StrokeCap.Round)

                val mouthY = visorTop + visorH * 0.72f
                val mouthPath = Path().apply {
                    moveTo(cx - visorW * 0.16f, mouthY - h * 0.01f)
                    quadraticTo(cx, mouthY + h * 0.055f, cx + visorW * 0.16f, mouthY - h * 0.01f)
                }
                val mouthStroke = Stroke(width = w * 0.032f, cap = StrokeCap.Round)

                val torsoTop = headTop + headH + h * 0.03f
                val torsoW = w * 0.36f
                val torsoH = h * 0.16f
                val torsoCorner = CornerRadius(w * 0.08f, w * 0.08f)
                val sparkleAngles = floatArrayOf(-0.8f, -2.3f, 0.5f, 2.6f)

                onDrawBehind {
                    if (isSpeaking) {
                        drawCircle(
                            color = visorAccent.copy(alpha = 0.22f * (1f - pulse * 0.6f)),
                            radius = w * (0.44f + pulse * 0.06f),
                            center = Offset(cx, cy)
                        )
                    }

                    drawCircle(
                        brush = auraBrush,
                        radius = auraRadius,
                        center = Offset(cx, cy)
                    )

                    drawLine(
                        color = IndigoPrimary,
                        start = Offset(cx, headTop),
                        end = Offset(cx, headTop - h * 0.14f),
                        strokeWidth = w * 0.045f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = visorAccent,
                        radius = w * (0.065f + pulse * 0.015f),
                        center = Offset(cx, headTop - h * 0.16f)
                    )

                    if (mood == BuddyMood.THINKING) {
                        for (i in 0..2) {
                            val dotAlpha = if (((pulse * 3).toInt() % 3) == i) 1f else 0.35f
                            drawCircle(
                                color = AmberGold.copy(alpha = dotAlpha),
                                radius = w * 0.032f,
                                center = Offset(cx + w * 0.22f + i * w * 0.08f, headTop - h * (0.10f + i * 0.04f))
                            )
                        }
                    }

                    if (mood == BuddyMood.CHEERING) {
                        for (idx in sparkleAngles.indices) {
                            val ang = sparkleAngles[idx]
                            val dist = w * (0.40f + 0.04f * sin(wavePhase + idx))
                            drawCircle(
                                color = if (idx % 2 == 0) AmberGold else MintBright,
                                radius = w * 0.035f,
                                center = Offset(cx + cos(ang) * dist, cy + sin(ang) * dist)
                            )
                        }
                    }

                    drawCircle(color = IndigoPrimary, radius = earRadius, center = Offset(cx - w * 0.31f, cy + h * 0.01f))
                    drawCircle(color = IndigoPrimary, radius = earRadius, center = Offset(cx + w * 0.31f, cy + h * 0.01f))

                    drawRoundRect(
                        brush = headBrush,
                        topLeft = Offset(headLeft, headTop),
                        size = Size(headW, headH),
                        cornerRadius = headCorner
                    )

                    drawRoundRect(
                        color = Color(0xFF090D1F),
                        topLeft = Offset(visorLeft, visorTop),
                        size = Size(visorW, visorH),
                        cornerRadius = visorCorner
                    )

                    when (mood) {
                        BuddyMood.CHEERING -> {
                            drawArc(
                                color = visorAccent,
                                startAngle = 190f,
                                sweepAngle = 160f,
                                useCenter = false,
                                topLeft = Offset(leftEyeX - eyeRadius, eyeY - eyeRadius * 0.5f),
                                size = Size(eyeRadius * 2f, eyeRadius * 1.4f),
                                style = cheeringStroke
                            )
                            drawArc(
                                color = visorAccent,
                                startAngle = 190f,
                                sweepAngle = 160f,
                                useCenter = false,
                                topLeft = Offset(rightEyeX - eyeRadius, eyeY - eyeRadius * 0.5f),
                                size = Size(eyeRadius * 2f, eyeRadius * 1.4f),
                                style = cheeringStroke
                            )
                        }
                        BuddyMood.THINKING -> {
                            drawCircle(color = visorAccent, radius = eyeRadius * 0.85f, center = Offset(leftEyeX, eyeY))
                            drawCircle(color = visorAccent, radius = eyeRadius * 1.05f, center = Offset(rightEyeX, eyeY - h * 0.015f))
                        }
                        else -> {
                            drawCircle(color = visorAccent, radius = eyeRadius, center = Offset(leftEyeX, eyeY))
                            drawCircle(color = visorAccent, radius = eyeRadius, center = Offset(rightEyeX, eyeY))
                            drawCircle(color = Color.White, radius = eyeRadius * 0.32f, center = Offset(leftEyeX - eyeRadius * 0.3f, eyeY - eyeRadius * 0.3f))
                            drawCircle(color = Color.White, radius = eyeRadius * 0.32f, center = Offset(rightEyeX - eyeRadius * 0.3f, eyeY - eyeRadius * 0.3f))
                        }
                    }

                    if (isSpeaking || mood == BuddyMood.EXPLAINING) {
                        val barCount = 5
                        val spacing = visorW * 0.08f
                        val startX = cx - ((barCount - 1) * spacing) / 2f
                        for (i in 0 until barCount) {
                            val amp = if (isSpeaking) {
                                (0.025f + 0.035f * abs(sin(wavePhase + i * 0.9f))) * h
                            } else {
                                (0.02f + (i % 2) * 0.02f) * h
                            }
                            drawLine(
                                color = visorAccent,
                                start = Offset(startX + i * spacing, mouthY - amp),
                                end = Offset(startX + i * spacing, mouthY + amp),
                                strokeWidth = w * 0.028f,
                                cap = StrokeCap.Round
                            )
                        }
                    } else {
                        drawPath(
                            path = mouthPath,
                            color = visorAccent,
                            style = mouthStroke
                        )
                    }

                    drawRoundRect(
                        color = IndigoPrimary,
                        topLeft = Offset(cx - torsoW / 2f, torsoTop),
                        size = Size(torsoW, torsoH),
                        cornerRadius = torsoCorner
                    )
                    drawCircle(
                        color = visorAccent,
                        radius = w * 0.036f,
                        center = Offset(cx, torsoTop + torsoH * 0.5f)
                    )
                }
            }
    )
}

@Composable
fun SkillBuddyCompanionCard(
    studentName: String,
    mood: BuddyMood,
    message: String,
    language: MentorLanguage,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    SkillBuddyMascot(
                        mood = mood,
                        isSpeaking = isSpeaking,
                        size = 82.dp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SkillBuddy",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${mood.label} • ${language.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = message.ifBlank { "Hey $studentName! Ready to crush your next skill goal?" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onToggleSpeak,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("buddy_speak_button")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isSpeaking) "Stop speaking" else "Listen to SkillBuddy",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSpeaking) "Stop" else "Listen",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = onOpenChat,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("buddy_chat_shortcut_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Ask SkillBuddy",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Buddy", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
