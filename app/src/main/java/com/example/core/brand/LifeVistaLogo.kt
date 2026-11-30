package com.example.core.brand

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SignatureTeal
import com.example.ui.theme.SoftWhite

enum class LogoVariant {
    PRIMARY,
    SECONDARY_HORIZONTAL,
    COMPACT_ICON,
    MONOCHROME,
    LIGHT_BACKGROUND,
    DARK_BACKGROUND,
    SPLASH_ANIMATED,
    SMALL_NAV
}

@Composable
fun LifeVistaLogo(
    variant: LogoVariant = LogoVariant.PRIMARY,
    modifier: Modifier = Modifier,
    emblemSize: Dp = when (variant) {
        LogoVariant.SPLASH_ANIMATED -> 112.dp
        LogoVariant.PRIMARY -> 72.dp
        LogoVariant.SECONDARY_HORIZONTAL -> 36.dp
        LogoVariant.COMPACT_ICON -> 40.dp
        LogoVariant.SMALL_NAV -> 24.dp
        else -> 44.dp
    },
    reducedMotion: Boolean = false
) {
    val goldColor = when (variant) {
        LogoVariant.MONOCHROME -> MaterialTheme.colorScheme.onSurface
        LogoVariant.LIGHT_BACKGROUND -> Color(0xFF96733B)
        else -> PremiumGold
    }
    val tealColor = when (variant) {
        LogoVariant.MONOCHROME -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        LogoVariant.LIGHT_BACKGROUND -> Color(0xFF1E7E70)
        else -> SignatureTeal
    }
    val wordColor = when (variant) {
        LogoVariant.LIGHT_BACKGROUND -> MidnightNavy
        LogoVariant.DARK_BACKGROUND -> PureWhite
        LogoVariant.MONOCHROME -> MaterialTheme.colorScheme.onSurface
        else -> SoftWhite
    }

    when (variant) {
        LogoVariant.COMPACT_ICON, LogoVariant.SMALL_NAV, LogoVariant.MONOCHROME -> {
            LifeVistaEmblem(
                size = emblemSize,
                goldColor = goldColor,
                tealColor = tealColor,
                animated = false,
                modifier = modifier
            )
        }

        LogoVariant.SECONDARY_HORIZONTAL, LogoVariant.LIGHT_BACKGROUND, LogoVariant.DARK_BACKGROUND -> {
            Row(
                modifier = modifier.semantics { contentDescription = "LIFE VISTA" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                LifeVistaEmblem(
                    size = emblemSize,
                    goldColor = goldColor,
                    tealColor = tealColor,
                    animated = false
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "LIFE VISTA",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = wordColor
                        )
                    )
                    if (variant != LogoVariant.SECONDARY_HORIZONTAL) {
                        Text(
                            text = "A WORLD OF LIVES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                color = SecondaryText
                            )
                        )
                    }
                }
            }
        }

        LogoVariant.PRIMARY, LogoVariant.SPLASH_ANIMATED -> {
            Column(
                modifier = modifier.semantics {
                    contentDescription = "LIFE VISTA. A World of Lives. A Universe of Choices."
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LifeVistaEmblem(
                    size = emblemSize,
                    goldColor = goldColor,
                    tealColor = tealColor,
                    animated = variant == LogoVariant.SPLASH_ANIMATED && !reducedMotion
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "LIFE VISTA",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = wordColor
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "A WORLD OF LIVES. A UNIVERSE OF CHOICES.",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 1.6.sp,
                        color = goldColor
                    )
                )
            }
        }
    }
}

@Composable
fun LifeVistaEmblem(
    size: Dp,
    goldColor: Color = PremiumGold,
    tealColor: Color = SignatureTeal,
    animated: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "lv_orbit")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rotation"
    )
    val horizonPulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "horizon_pulse"
    )

    val effectiveAngle = if (animated) orbitAngle else 18f
    val effectiveHorizon = if (animated) horizonPulse else 0.9f

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val strokeThin = (w * 0.032f).coerceAtLeast(1.4f)
            val strokeMonogram = (w * 0.085f).coerceAtLeast(2.4f)
            val center = Offset(w / 2f, h / 2f)

            // Outer orbital arc
            rotate(degrees = effectiveAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            tealColor.copy(alpha = 0.1f),
                            tealColor.copy(alpha = 0.85f),
                            goldColor.copy(alpha = 0.9f),
                            tealColor.copy(alpha = 0.1f)
                        )
                    ),
                    startAngle = 20f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(w * 0.06f, h * 0.06f),
                    size = Size(w * 0.88f, h * 0.88f),
                    style = Stroke(width = strokeThin, cap = StrokeCap.Round)
                )
                // Orbital node dot
                drawCircle(
                    color = tealColor,
                    radius = (w * 0.038f).coerceAtLeast(2f),
                    center = Offset(w * 0.89f, h * 0.35f)
                )
            }

            // Inner tilted orbital ellipse
            rotate(degrees = -22f + effectiveAngle * 0.35f, pivot = center) {
                drawOval(
                    color = goldColor.copy(alpha = 0.42f),
                    topLeft = Offset(w * 0.14f, h * 0.28f),
                    size = Size(w * 0.72f, h * 0.44f),
                    style = Stroke(width = strokeThin * 0.85f)
                )
            }

            // Horizon arc below monogram
            drawArc(
                color = tealColor.copy(alpha = effectiveHorizon),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.62f),
                size = Size(w * 0.64f, h * 0.34f),
                style = Stroke(width = strokeThin * 1.1f, cap = StrokeCap.Round)
            )

            // Geometric "L" path
            val lPath = Path().apply {
                moveTo(w * 0.30f, h * 0.27f)
                lineTo(w * 0.30f, h * 0.66f)
                lineTo(w * 0.50f, h * 0.66f)
            }
            drawPath(
                path = lPath,
                color = goldColor,
                style = Stroke(
                    width = strokeMonogram,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Geometric "V" path interlocking cleanly
            val vPath = Path().apply {
                moveTo(w * 0.46f, h * 0.28f)
                lineTo(w * 0.59f, h * 0.66f)
                lineTo(w * 0.73f, h * 0.28f)
            }
            drawPath(
                path = vPath,
                color = PureWhite,
                style = Stroke(
                    width = strokeMonogram,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
