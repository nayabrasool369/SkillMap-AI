package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BenchmarkComparison
import com.example.ui.theme.AmberGold
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SkillRadarChart(
    comparisons: List<BenchmarkComparison>,
    modifier: Modifier = Modifier
) {
    if (comparisons.size < 3) return

    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "radarScale"
    )

    val textMeasurer: TextMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurface
    val labelStyle = TextStyle(
        color = labelColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.12f)
                .padding(8.dp)
        ) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = (minOf(size.width, size.height) / 2f) * 0.64f
            if (radius <= 1f) return@Canvas
            val count = comparisons.size
            val angleStep = (2.0 * PI) / count

            // 1. Concentric reference polygons (25, 50, 75, 100%)
            listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { ring ->
                val ringPath = Path()
                for (i in 0 until count) {
                    val angle = -PI / 2.0 + i * angleStep
                    val x = cx + (cos(angle) * radius * ring).toFloat()
                    val y = cy + (sin(angle) * radius * ring).toFloat()
                    if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                }
                ringPath.close()
                drawPath(
                    path = ringPath,
                    color = gridColor,
                    style = Stroke(width = if (ring == 1.0f) 2.2f else 1.2f)
                )
            }

            // 2. Spokes + Axis Labels
            for (i in 0 until count) {
                val angle = -PI / 2.0 + i * angleStep
                val endX = cx + (cos(angle) * radius).toFloat()
                val endY = cy + (sin(angle) * radius).toFloat()
                drawLine(
                    color = gridColor,
                    start = Offset(cx, cy),
                    end = Offset(endX, endY),
                    strokeWidth = 1.2f
                )

                val item = comparisons[i]
                val labelText = "${item.benchmarkName.split(" ").take(2).joinToString(" ")}\n${item.userScore}%"
                val measured = textMeasurer.measure(labelText, style = labelStyle)
                val labelDist = radius + 24.dp.toPx()
                val lx = cx + (cos(angle) * labelDist).toFloat() - measured.size.width / 2f
                val ly = cy + (sin(angle) * labelDist).toFloat() - measured.size.height / 2f
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        lx.coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f)),
                        ly.coerceIn(0f, (size.height - measured.size.height).coerceAtLeast(0f))
                    )
                )
            }

            // 3. Industry Benchmark Polygon (Dashed Amber/Gold)
            val benchmarkPath = Path()
            comparisons.forEachIndexed { i, item ->
                val angle = -PI / 2.0 + i * angleStep
                val ratio = (item.targetScore / 100f).coerceIn(0.05f, 1f)
                val x = cx + (cos(angle) * radius * ratio).toFloat()
                val y = cy + (sin(angle) * radius * ratio).toFloat()
                if (i == 0) benchmarkPath.moveTo(x, y) else benchmarkPath.lineTo(x, y)
            }
            benchmarkPath.close()
            drawPath(
                path = benchmarkPath,
                color = AmberGold.copy(alpha = 0.14f)
            )
            drawPath(
                path = benchmarkPath,
                color = AmberGold,
                style = Stroke(
                    width = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            )

            // 4. User Verified/Estimated Score Polygon (Neon Mint)
            val userPath = Path()
            val userPoints = mutableListOf<Offset>()
            comparisons.forEachIndexed { i, item ->
                val angle = -PI / 2.0 + i * angleStep
                val ratio = ((item.userScore / 100f) * progress).coerceIn(0.05f, 1f)
                val x = cx + (cos(angle) * radius * ratio).toFloat()
                val y = cy + (sin(angle) * radius * ratio).toFloat()
                userPoints += Offset(x, y)
                if (i == 0) userPath.moveTo(x, y) else userPath.lineTo(x, y)
            }
            userPath.close()
            drawPath(
                path = userPath,
                color = MintBright.copy(alpha = 0.34f)
            )
            drawPath(
                path = userPath,
                color = MintSecondary,
                style = Stroke(width = 4f)
            )
            userPoints.forEach { pt ->
                drawCircle(color = MintSecondary, radius = 6.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = pt)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            RadarLegendItem(color = MintSecondary, label = "Your Score")
            Spacer(modifier = Modifier.width(20.dp))
            RadarLegendItem(color = AmberGold, label = "Role Benchmark")
        }
    }
}

@Composable
private fun RadarLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}
