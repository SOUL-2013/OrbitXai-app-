package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun OrbitxBackground(
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LocalOrbitxColors.current
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val glow = ext.accentGlow

    val pulse = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "bg_orb")
        val value by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.75f,
            animationSpec = infiniteRepeatable(
                animation = tween(5500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bg_pulse"
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = if (ext.isDark) 0.16f * pulse else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.18f),
                        radius = size.maxDimension * 0.65f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = if (ext.isDark) 0.09f else 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.85f),
                        radius = size.maxDimension * 0.5f
                    )
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = LocalOrbitxColors.current.glassBorder,
    backgroundColor: Color = LocalOrbitxColors.current.glassSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(backgroundColor)
        .border(1.dp, borderColor, shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(modifier = baseModifier, content = content)
}

@Composable
fun OrbitxLogoMark(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val glow = LocalOrbitxColors.current.accentGlow
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = 0.45f), primary.copy(alpha = 0.12f), Color.Transparent),
                center = center,
                radius = this.size.minDimension * 0.5f
            ),
            radius = this.size.minDimension * 0.5f,
            center = center
        )
        rotate(degrees = -28f, pivot = center) {
            drawOval(
                brush = Brush.linearGradient(listOf(glow, primary)),
                topLeft = Offset(center.x - radius, center.y - radius * 0.48f),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 0.96f),
                style = Stroke(width = this.size.minDimension * 0.09f, cap = StrokeCap.Round)
            )
        }
        rotate(degrees = 28f, pivot = center) {
            drawOval(
                brush = Brush.linearGradient(listOf(primary, glow)),
                topLeft = Offset(center.x - radius, center.y - radius * 0.48f),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 0.96f),
                style = Stroke(width = this.size.minDimension * 0.07f, cap = StrokeCap.Round)
            )
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, glow, primary)),
            radius = this.size.minDimension * 0.15f,
            center = center
        )
    }
}

@Composable
fun OrbitxHeroOrb(
    size: Dp = 88.dp,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val glow = LocalOrbitxColors.current.accentGlow
    val scale = if (reducedMotion) 1f else {
        val transition = rememberInfiniteTransition(label = "hero_orb")
        val anim by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_scale"
        )
        anim
    }

    Box(
        modifier = modifier
            .size(size * 1.35f)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = 0.34f * scale),
                            primary.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    radius = (this.size.minDimension / 2f) * scale
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_orbitx_orb_1796208920814),
            contentDescription = "ORBITX AI orbital intelligence emblem",
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, glow.copy(alpha = 0.45f), CircleShape),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun OrbitxBadge(
    text: String,
    color: Color = LocalOrbitxColors.current.accentGlow,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}
