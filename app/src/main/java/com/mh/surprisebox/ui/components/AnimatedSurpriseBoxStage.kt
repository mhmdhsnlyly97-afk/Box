package com.mh.surprisebox.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mh.surprisebox.R
import com.mh.surprisebox.domain.model.BoxOpeningState
import com.mh.surprisebox.ui.theme.BrandBlue
import com.mh.surprisebox.ui.theme.BrandCyan
import com.mh.surprisebox.ui.theme.BrandPurple

@Composable
fun AnimatedSurpriseBoxStage(
    openingState: BoxOpeningState,
    reduceMotion: Boolean,
    onBoxClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOpening = openingState is BoxOpeningState.Opening
    val isRevealing = openingState is BoxOpeningState.Revealing ||
        openingState is BoxOpeningState.Completed
    val isBoxOpen = isOpening || isRevealing
    val isClickable = openingState is BoxOpeningState.Idle || openingState is BoxOpeningState.Error

    // Subtle idle float only when closed and motion is enabled (zero background ticks otherwise)
    val effectiveIdleOffset = if (!reduceMotion && !isBoxOpen) {
        val infiniteTransition = rememberInfiniteTransition(label = "box_idle_float")
        val idleFloatDp by infiniteTransition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "idle_float_y",
        )
        idleFloatDp.dp
    } else {
        0.dp
    }

    // Gentle preparation shake when Opening starts
    val shakeTranslationX = remember { Animatable(0f) }
    val shakeRotationZ = remember { Animatable(0f) }

    LaunchedEffect(openingState, reduceMotion) {
        if (openingState is BoxOpeningState.Opening && !reduceMotion) {
            shakeTranslationX.snapTo(0f)
            shakeRotationZ.snapTo(0f)
            shakeTranslationX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 260
                    (-10f) at 50
                    10f at 110
                    (-6f) at 170
                    6f at 220
                    0f at 260
                },
            )
        } else {
            shakeTranslationX.snapTo(0f)
            shakeRotationZ.snapTo(0f)
        }
    }

    LaunchedEffect(openingState, reduceMotion) {
        if (openingState is BoxOpeningState.Opening && !reduceMotion) {
            shakeRotationZ.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 260
                    (-2.5f) at 50
                    2.5f at 110
                    (-1.5f) at 170
                    1.5f at 220
                    0f at 260
                },
            )
        }
    }

    val lidLiftDp by animateDpAsState(
        targetValue = when {
            reduceMotion -> 0.dp
            isRevealing -> (-24).dp
            isOpening -> (-16).dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "lid_lift",
    )

    val lidTiltDeg by animateFloatAsState(
        targetValue = when {
            reduceMotion -> 0f
            isRevealing -> -7f
            isOpening -> -4f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "lid_tilt",
    )

    val innerGlowAlpha by animateFloatAsState(
        targetValue = when {
            isRevealing -> if (reduceMotion) 0.45f else 0.85f
            isOpening -> if (reduceMotion) 0.35f else 0.65f
            else -> 0f
        },
        animationSpec = tween(durationMillis = if (reduceMotion) 120 else 280),
        label = "inner_glow",
    )

    val boxScale by animateFloatAsState(
        targetValue = when {
            reduceMotion -> 1f
            isRevealing -> 1.03f
            isOpening -> 1.01f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 350f),
        label = "box_scale",
    )

    val emergingCategory = when (openingState) {
        is BoxOpeningState.Revealing -> openingState.surprise.category.displayName
        is BoxOpeningState.Completed -> openingState.surprise.category.displayName
        else -> null
    }

    Box(
        modifier = modifier
            .size(236.dp)
            .offset(y = effectiveIdleOffset)
            .graphicsLayer {
                scaleX = boxScale
                scaleY = boxScale
                translationX = shakeTranslationX.value
                rotationZ = shakeRotationZ.value
            }
            .testTag("home_box_illustration"),
        contentAlignment = Alignment.Center,
    ) {
        // Inner radiant glow emitted when the box opens
        if (innerGlowAlpha > 0.01f) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("box_inner_glow"),
            ) {
                val glowCenter = Offset(size.width / 2f, size.height * 0.42f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BrandCyan.copy(alpha = innerGlowAlpha * 0.65f),
                            BrandBlue.copy(alpha = innerGlowAlpha * 0.38f),
                            BrandPurple.copy(alpha = innerGlowAlpha * 0.18f),
                            Color.Transparent,
                        ),
                        center = glowCenter,
                        radius = size.minDimension * 0.62f,
                    ),
                    center = glowCenter,
                    radius = size.minDimension * 0.62f,
                )
            }
        }

        // Main rounded box showcase preserving the original illustration
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (isBoxOpen) 14.dp else 10.dp,
            tonalElevation = 3.dp,
            border = BorderStroke(
                width = if (isBoxOpen) 1.5.dp else 1.dp,
                color = if (isBoxOpen) {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
            modifier = Modifier
                .size(216.dp)
                .clip(RoundedCornerShape(32.dp))
                .clickable(
                    enabled = isClickable,
                    onClickLabel = stringResource(R.string.home_open_box_cta),
                    onClick = onBoxClick,
                ),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Box lower body (stationary)
                Image(
                    painter = painterResource(id = R.drawable.img_surprise_box_hero),
                    contentDescription = stringResource(R.string.cd_surprise_box_illustration),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            clipRect(
                                top = size.height * 0.42f,
                                bottom = size.height,
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )

                // Inner light seam inside the opened box
                if (innerGlowAlpha > 0.01f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val seamCenter = Offset(size.width / 2f, size.height * 0.42f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = innerGlowAlpha * 0.9f),
                                    BrandCyan.copy(alpha = innerGlowAlpha * 0.65f),
                                    Color.Transparent,
                                ),
                                center = seamCenter,
                                radius = size.width * 0.48f,
                            ),
                            center = seamCenter,
                            radius = size.width * 0.48f,
                        )
                    }
                }

                // Box lid & ribbon bow (lifts smoothly during Opening / Revealing)
                Image(
                    painter = painterResource(id = R.drawable.img_surprise_box_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = lidLiftDp.toPx()
                            rotationZ = lidTiltDeg
                        }
                        .drawWithContent {
                            clipRect(
                                top = 0f,
                                bottom = size.height * 0.42f,
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
            }
        }

        // Emerging surprise badge during Revealing state
        AnimatedVisibility(
            visible = emergingCategory != null,
            enter = if (reduceMotion) {
                fadeIn(tween(100))
            } else {
                fadeIn(tween(220)) + scaleIn(initialScale = 0.75f, animationSpec = spring(dampingRatio = 0.7f))
            },
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("box_emerging_badge"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = emergingCategory.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
