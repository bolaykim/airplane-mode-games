package com.minesweeper.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airplanemodegames.i18n.tr
import kotlinx.coroutines.delay

enum class FaceMood {
    IDLE,
    NERVOUS,
    SURPRISED,
    SNEAKY_FLAG,
    WON,
    LOST,
}

@Composable
fun AnimatedGameFace(
    mood: FaceMood,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
) {
    // Periodic blink when idle
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(mood) {
        if (mood == FaceMood.IDLE) {
            while (true) {
                delay(2800L)
                isBlinking = true
                delay(130L)
                isBlinking = false
            }
        } else {
            isBlinking = false
        }
    }

    // Subtle eye scanning when idle
    val infiniteTransition = rememberInfiniteTransition(label = "faceIdle")
    val lookOffset by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eyeScan",
    )

    // Pop bounce on reaction / win
    val scale = remember { Animatable(1f) }
    val shakeX = remember { Animatable(0f) }

    LaunchedEffect(mood) {
        when (mood) {
            FaceMood.SURPRISED, FaceMood.SNEAKY_FLAG -> {
                scale.snapTo(1.16f)
                scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            FaceMood.WON -> {
                scale.snapTo(0.85f)
                scale.animateTo(1.15f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
                scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            FaceMood.LOST -> {
                val offsets = listOf(-8f, 8f, -6f, 6f, -3f, 3f, 0f)
                for (target in offsets) {
                    shakeX.animateTo(target, tween(45))
                }
            }
            else -> {
                scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy))
                shakeX.snapTo(0f)
            }
        }
    }

    // Sunglasses drop animation for WON
    val shadesDrop by animateFloatAsState(
        targetValue = if (mood == FaceMood.WON) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "shadesDrop",
    )

    val restartLabel = tr("Restart game", "Yeniden başlat", "Neu starten", "Recommencer", "Reiniciar", "重新开始")
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                translationX = shakeX.value
            }
            .clip(CircleShape)
            .semantics { contentDescription = restartLabel }
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = (minOf(w, h) / 2f) * 0.90f

            val faceTop = when (mood) {
                FaceMood.LOST -> Color(0xFFFECACA)
                FaceMood.WON -> Color(0xFFFEF08A)
                else -> Color(0xFFFDE047)
            }
            val faceBottom = when (mood) {
                FaceMood.LOST -> Color(0xFFF87171)
                FaceMood.WON -> Color(0xFFEAB308)
                else -> Color(0xFFF59E0B)
            }
            val faceStroke = when (mood) {
                FaceMood.LOST -> Color(0xFFDC2626)
                else -> Color(0xFFB45309)
            }
            val featureColor = Color(0xFF1E293B)

            // Face circle with radial/vertical shading + glossy highlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(faceTop, faceBottom),
                    center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                    radius = r * 1.45f,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.32f),
                radius = r * 0.88f,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.05f),
            )
            drawCircle(
                color = faceStroke,
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = r * 0.10f),
            )

            // Cute rosy cheeks
            if (mood == FaceMood.IDLE || mood == FaceMood.WON || mood == FaceMood.SNEAKY_FLAG) {
                val cheekColor = Color(0xFFF87171).copy(alpha = 0.35f)
                drawCircle(cheekColor, radius = r * 0.14f, center = Offset(cx - r * 0.50f, cy + r * 0.14f))
                drawCircle(cheekColor, radius = r * 0.14f, center = Offset(cx + r * 0.50f, cy + r * 0.14f))
            }

            val leftEyeX = cx - r * 0.34f
            val rightEyeX = cx + r * 0.34f
            val eyeY = cy - r * 0.16f
            val eyeR = r * 0.12f
            val strokeW = r * 0.11f

            // Eyes
            when (mood) {
                FaceMood.LOST -> {
                    // X_X eyes
                    val d = r * 0.13f
                    for (ex in listOf(leftEyeX, rightEyeX)) {
                        drawLine(featureColor, Offset(ex - d, eyeY - d), Offset(ex + d, eyeY + d), strokeW, StrokeCap.Round)
                        drawLine(featureColor, Offset(ex + d, eyeY - d), Offset(ex - d, eyeY + d), strokeW, StrokeCap.Round)
                    }
                }
                FaceMood.SNEAKY_FLAG -> {
                    // Left eye squinting/winking, right eye open with raised brow
                    drawLine(
                        featureColor,
                        Offset(leftEyeX - r * 0.14f, eyeY),
                        Offset(leftEyeX + r * 0.14f, eyeY),
                        strokeW,
                        StrokeCap.Round,
                    )
                    drawCircle(featureColor, radius = eyeR, center = Offset(rightEyeX, eyeY))
                    drawLine(
                        featureColor,
                        Offset(rightEyeX - r * 0.16f, eyeY - r * 0.24f),
                        Offset(rightEyeX + r * 0.16f, eyeY - r * 0.30f),
                        strokeW * 0.85f,
                        StrokeCap.Round,
                    )
                }
                FaceMood.NERVOUS, FaceMood.SURPRISED -> {
                    // Wide surprised eyes with white sclera + tiny pupils
                    val wideR = r * 0.18f
                    drawCircle(Color.White, radius = wideR, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color.White, radius = wideR, center = Offset(rightEyeX, eyeY))
                    drawCircle(featureColor, radius = wideR * 0.45f, center = Offset(leftEyeX, eyeY))
                    drawCircle(featureColor, radius = wideR * 0.45f, center = Offset(rightEyeX, eyeY))
                    // Sweat drop on forehead when nervous
                    if (mood == FaceMood.NERVOUS) {
                        val dropX = cx + r * 0.56f
                        val dropY = cy - r * 0.46f
                        val dropPath = Path().apply {
                            moveTo(dropX, dropY - r * 0.16f)
                            quadraticBezierTo(dropX + r * 0.14f, dropY + r * 0.06f, dropX, dropY + r * 0.12f)
                            quadraticBezierTo(dropX - r * 0.14f, dropY + r * 0.06f, dropX, dropY - r * 0.16f)
                            close()
                        }
                        drawPath(dropPath, color = Color(0xFF38BDF8))
                    }
                }
                FaceMood.WON -> {
                    // Eyes behind sunglasses
                    drawCircle(featureColor, radius = eyeR, center = Offset(leftEyeX, eyeY))
                    drawCircle(featureColor, radius = eyeR, center = Offset(rightEyeX, eyeY))
                }
                FaceMood.IDLE -> {
                    if (isBlinking) {
                        for (ex in listOf(leftEyeX, rightEyeX)) {
                            drawLine(
                                featureColor,
                                Offset(ex - r * 0.13f, eyeY),
                                Offset(ex + r * 0.13f, eyeY),
                                strokeW,
                                StrokeCap.Round,
                            )
                        }
                    } else {
                        val pupilShift = lookOffset * r * 0.06f
                        drawCircle(featureColor, radius = eyeR, center = Offset(leftEyeX + pupilShift, eyeY))
                        drawCircle(featureColor, radius = eyeR, center = Offset(rightEyeX + pupilShift, eyeY))
                    }
                }
            }

            // Sunglasses animation for WON
            if (shadesDrop > 0.01f) {
                val lensY = (cy - r * 0.9f) + (r * 0.62f * shadesDrop)
                val lensW = r * 0.56f
                val lensH = r * 0.34f
                val shadesColor = Color(0xFF0F172A)
                drawRoundRect(
                    color = shadesColor,
                    topLeft = Offset(cx - r * 0.64f, lensY),
                    size = Size(lensW, lensH),
                    cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
                )
                drawRoundRect(
                    color = shadesColor,
                    topLeft = Offset(cx + r * 0.08f, lensY),
                    size = Size(lensW, lensH),
                    cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
                )
                // Bridge
                drawLine(
                    color = shadesColor,
                    start = Offset(cx - r * 0.08f, lensY + lensH * 0.35f),
                    end = Offset(cx + r * 0.08f, lensY + lensH * 0.35f),
                    strokeWidth = strokeW,
                )
                // Glint on lenses
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(cx - r * 0.52f, lensY + lensH * 0.22f),
                    end = Offset(cx - r * 0.36f, lensY + lensH * 0.72f),
                    strokeWidth = strokeW * 0.55f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(cx + r * 0.20f, lensY + lensH * 0.22f),
                    end = Offset(cx + r * 0.36f, lensY + lensH * 0.72f),
                    strokeWidth = strokeW * 0.55f,
                    cap = StrokeCap.Round,
                )
            }

            // Mouth
            when (mood) {
                FaceMood.NERVOUS, FaceMood.SURPRISED -> {
                    // Big surprised "O" mouth
                    drawCircle(
                        color = featureColor,
                        radius = r * 0.18f,
                        center = Offset(cx, cy + r * 0.34f),
                        style = Stroke(width = strokeW),
                    )
                }
                FaceMood.LOST -> {
                    // Wavy dizzy mouth + silly tongue sticking out
                    val mouthY = cy + r * 0.36f
                    val tonguePath = Path().apply {
                        moveTo(cx + r * 0.04f, mouthY)
                        quadraticBezierTo(cx + r * 0.18f, mouthY + r * 0.34f, cx + r * 0.30f, mouthY + r * 0.04f)
                        close()
                    }
                    drawPath(tonguePath, color = Color(0xFFEF4444))
                    val wavy = Path().apply {
                        moveTo(cx - r * 0.36f, mouthY + r * 0.04f)
                        quadraticBezierTo(cx - r * 0.18f, mouthY - r * 0.14f, cx, mouthY + r * 0.02f)
                        quadraticBezierTo(cx + r * 0.18f, mouthY + r * 0.16f, cx + r * 0.36f, mouthY - r * 0.02f)
                    }
                    drawPath(
                        wavy,
                        color = featureColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                FaceMood.SNEAKY_FLAG -> {
                    // Mischievous smirk
                    val smirk = Path().apply {
                        moveTo(cx - r * 0.28f, cy + r * 0.30f)
                        quadraticBezierTo(cx + r * 0.06f, cy + r * 0.46f, cx + r * 0.34f, cy + r * 0.20f)
                    }
                    drawPath(smirk, color = featureColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                }
                FaceMood.WON -> {
                    // Big proud grin
                    val grin = Path().apply {
                        moveTo(cx - r * 0.42f, cy + r * 0.20f)
                        quadraticBezierTo(cx, cy + r * 0.64f, cx + r * 0.42f, cy + r * 0.20f)
                        close()
                    }
                    drawPath(grin, color = Color.White)
                    drawPath(grin, color = featureColor, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
                }
                FaceMood.IDLE -> {
                    // Friendly smile
                    val smile = Path().apply {
                        moveTo(cx - r * 0.36f, cy + r * 0.22f)
                        quadraticBezierTo(cx, cy + r * 0.56f, cx + r * 0.36f, cy + r * 0.22f)
                    }
                    drawPath(smile, color = featureColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                }
            }
        }
    }
}
