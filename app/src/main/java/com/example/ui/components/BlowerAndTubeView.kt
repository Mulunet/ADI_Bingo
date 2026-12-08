package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BingoColumn
import com.example.data.model.DrawnBall
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.RobotoSlabFontFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class PhysicsBall(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color
)

@Composable
fun BlowerAndTubeView(
    visibleTubeBalls: List<DrawnBall>,
    totalDrawnCount: Int,
    maxTurns: Int,
    isActive: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = Color(0xFF14192D),
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 7.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            BlowerGlobeCanvas(
                isActive = isActive,
                modifier = Modifier
                    .size(if (compact) 52.dp else 78.dp)
                    .testTag("blower_globe")
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (visibleTubeBalls.isEmpty()) strings.preparingDraw else strings.latestBalls,
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        color = CreamText
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$totalDrawnCount / $maxTurns",
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamText,
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("draw_progress_text")
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 40.dp else 50.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.2f),
                                    Color.White.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.25f)
                                )
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            color = Color.White.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (visibleTubeBalls.isEmpty()) {
                        Text(
                            text = strings.waitingFirstBall,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamText.copy(alpha = 0.65f),
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp, Alignment.Start),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            visibleTubeBalls.forEachIndexed { index, ball ->
                                val isNewest = index == visibleTubeBalls.lastIndex
                                AnimatedContent(
                                    targetState = ball.number,
                                    transitionSpec = {
                                        (scaleIn() + fadeIn()).togetherWith(fadeOut())
                                    },
                                    label = "tube_ball_$index"
                                ) { _ ->
                                    BingoBallBadge(
                                        ball = ball,
                                        size = when {
                                            compact && isNewest -> 31.dp
                                            compact -> 23.dp
                                            isNewest -> 36.dp
                                            else -> 28.dp
                                        },
                                        isHighlighted = isNewest
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BingoBallBadge(
    ball: DrawnBall,
    size: Dp = 40.dp,
    isHighlighted: Boolean = false
) {
    val baseColor = ball.column.color
    Box(
        modifier = Modifier
            .size(size)
            .shadow(if (isHighlighted) 6.dp else 2.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        baseColor.copy(alpha = 0.85f),
                        baseColor,
                        Color.Black.copy(alpha = 0.65f)
                    ),
                    center = Offset(0.35f, 0.3f)
                )
            )
            .border(
                width = if (isHighlighted) 2.dp else 1.dp,
                color = if (isHighlighted) Color.White else Color.Black.copy(alpha = 0.45f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.66f)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = ball.column.letter,
                    fontSize = (size.value * 0.19f).sp,
                    lineHeight = (size.value * 0.2f).sp,
                    fontWeight = FontWeight.Bold,
                    color = baseColor
                )
                Text(
                    text = ball.number.toString(),
                    fontFamily = RobotoSlabFontFamily,
                    fontSize = (size.value * 0.31f).sp,
                    lineHeight = (size.value * 0.32f).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )
            }
        }
    }
}

@Composable
private fun BlowerGlobeCanvas(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = remember {
        listOf(
            BingoColumn.B.color,
            BingoColumn.I.color,
            BingoColumn.N.color,
            BingoColumn.G.color,
            BingoColumn.O.color
        )
    }

    val balls = remember {
        val rng = Random(42)
        List(32) { idx ->
            val angle = rng.nextFloat() * 6.28f
            val dist = rng.nextFloat() * 0.6f
            PhysicsBall(
                x = 0.5f + cos(angle) * dist * 0.5f,
                y = 0.5f + sin(angle) * dist * 0.5f,
                vx = (rng.nextFloat() - 0.5f) * 0.04f,
                vy = (rng.nextFloat() - 0.5f) * 0.04f,
                color = palette[idx % palette.size]
            )
        }
    }

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isActive) {
        while (true) {
            for (ball in balls) {
                if (isActive) {
                    ball.vy += 0.0018f
                    if (ball.y > 0.72f && ball.x in 0.32f..0.68f) {
                        ball.vy -= 0.015f
                        ball.vx += (Random.nextFloat() - 0.5f) * 0.014f
                    }
                    ball.vx *= 0.992f
                    ball.vy *= 0.992f
                } else {
                    ball.vy += 0.003f
                    ball.vx *= 0.92f
                    ball.vy *= 0.92f
                }

                ball.x += ball.vx
                ball.y += ball.vy

                val dx = ball.x - 0.5f
                val dy = ball.y - 0.5f
                val maxR = 0.41f
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > maxR && dist > 0.0001f) {
                    val nx = dx / dist
                    val ny = dy / dist
                    ball.x = 0.5f + nx * maxR
                    ball.y = 0.5f + ny * maxR
                    val dot = ball.vx * nx + ball.vy * ny
                    val bounce = if (isActive) 1.75f else 1.25f
                    ball.vx -= bounce * dot * nx
                    ball.vy -= bounce * dot * ny
                }
            }
            frameTick++
            delay(32L)
        }
    }

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF3A1C71), Color(0xFF1A0850), Color(0xFF0B0326)),
                center = center,
                radius = r
            ),
            radius = r,
            center = center
        )

        val ballRadius = r * 0.14f
        for (ball in balls) {
            val bx = ball.x * size.width
            val by = ball.y * size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f), ball.color, Color.Black.copy(alpha = 0.55f)),
                    center = Offset(bx - ballRadius * 0.35f, by - ballRadius * 0.35f),
                    radius = ballRadius * 1.4f
                ),
                radius = ballRadius,
                center = Offset(bx, by)
            )
        }

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.7f, size.height * 0.7f)
            ),
            radius = r * 0.92f,
            center = center
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = r - 1.5.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}
