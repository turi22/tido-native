package id.thuhri.tido.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

@Composable
fun VinylCoverStack(
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFFF3D29B),
    vinylRotationDegrees: Float = 0f,
    coverContent: @Composable () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val maxW = maxWidth * 0.70f
        val maxH = maxHeight * 0.84f
        val coverSize = if (maxW < maxH) maxW else maxH

        val vinylSize = coverSize * 0.88f
        val outerRadius = coverSize * 0.095f
        val bezelPadding = 4.dp
        val innerRadius = if (outerRadius - bezelPadding > 10.dp) {
            outerRadius - bezelPadding
        } else {
            10.dp
        }

        val cardShape = RoundedCornerShape(outerRadius)
        val innerShape = RoundedCornerShape(innerRadius)

        Box(
            modifier = Modifier
                .size(coverSize)
                .offset(x = -coverSize * 0.02f),
            contentAlignment = Alignment.Center
        ) {
            // Layer 0: Piringan vinyl
            Box(
                modifier = Modifier
                    .zIndex(0f)
                    .size(vinylSize)
                    .offset(x = coverSize * 0.225f)
                    .tidoDropShadow(alpha = 0.60f, blurRadius = 22.dp, offsetY = 12.dp, cornerRadius = 999.dp)
                    .tidoDropShadow(alpha = 0.42f, blurRadius = 8.dp, offsetY = 4.dp, cornerRadius = 999.dp)
                    .graphicsLayer {
                        rotationZ = vinylRotationDegrees
                    }
                    .clip(CircleShape)
                    .drawBehind {
                        val outerR = size.minDimension / 2f

                        drawCircle(
                            brush = Brush.radialGradient(
                                0.00f to Color(0xFF0A0A0C),
                                0.55f to Color(0xFF1A1A1E),
                                0.85f to Color(0xFF0E0E11),
                                1.00f to Color(0xFF1E1E22),
                                center = center,
                                radius = outerR
                            ),
                            radius = outerR,
                            center = center
                        )

                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.00f to Color.Transparent,
                                0.10f to Color.White.copy(alpha = 0.09f),
                                0.22f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.62f to Color.White.copy(alpha = 0.07f),
                                0.76f to Color.Transparent,
                                1.00f to Color.Transparent,
                                center = center
                            ),
                            radius = outerR * 0.98f,
                            center = center
                        )

                        val grooveStep = (outerR * 0.032f).coerceAtLeast(2f)
                        val strokeW = 0.85.dp.toPx()
                        var r = outerR * 0.96f
                        var highlight = false
                        while (r > outerR * 0.36f) {
                            drawCircle(
                                color = if (highlight) {
                                    Color.White.copy(alpha = 0.048f)
                                } else {
                                    Color.Black.copy(alpha = 0.38f)
                                },
                                radius = r,
                                center = center,
                                style = Stroke(width = strokeW)
                            )
                            r -= grooveStep
                            highlight = !highlight
                        }

                        drawCircle(
                            color = Color.White.copy(alpha = 0.09f),
                            radius = outerR - 0.5.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
            )

            // Layer 1: Kartu kaca belakang (+4.2 deg)
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .size(coverSize)
                    .offset(x = coverSize * 0.012f, y = coverSize * 0.022f)
                    .graphicsLayer {
                        rotationZ = 4.2f
                    }
                    .tidoDropShadow(alpha = 0.44f, blurRadius = 18.dp, offsetY = 10.dp, spread = (-2).dp, cornerRadius = outerRadius)
                    .tidoDropShadow(alpha = 0.28f, blurRadius = 6.dp, offsetY = 3.dp, cornerRadius = outerRadius)
                    .clip(cardShape)
                    .background(
                        Brush.linearGradient(
                            0.00f to Color.Black.copy(alpha = 0.28f),
                            0.55f to Color.Black.copy(alpha = 0.38f),
                            1.00f to Color.Black.copy(alpha = 0.50f)
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = 0.07f),
                        shape = cardShape
                    )
            )

            // Layer 2: Kartu kaca depan (-5.5 deg)
            Box(
                modifier = Modifier
                    .zIndex(2f)
                    .size(coverSize)
                    .offset(x = -coverSize * 0.016f, y = -coverSize * 0.016f)
                    .graphicsLayer {
                        rotationZ = -5.5f
                    }
                    .tidoDropShadow(alpha = 0.48f, blurRadius = 18.dp, offsetY = 10.dp, spread = (-2).dp, cornerRadius = outerRadius)
                    .tidoDropShadow(alpha = 0.30f, blurRadius = 6.dp, offsetY = 3.dp, cornerRadius = outerRadius)
                    .clip(cardShape)
                    .background(accentColor.copy(alpha = 0.025f))
                    .background(
                        Brush.linearGradient(
                            0.00f to Color.Black.copy(alpha = 0.22f),
                            0.45f to Color.Black.copy(alpha = 0.32f),
                            1.00f to Color.Black.copy(alpha = 0.44f)
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = 0.095f),
                        shape = cardShape
                    )
            )

            // Layer 3: Cover utama + bingkai bezel
            Box(
                modifier = Modifier
                    .zIndex(3f)
                    .size(coverSize)
                    .tidoDropShadow(alpha = 0.72f, blurRadius = 28.dp, offsetY = 16.dp, spread = (-4).dp, cornerRadius = outerRadius)
                    .tidoDropShadow(alpha = 0.50f, blurRadius = 12.dp, offsetY = 6.dp, spread = (-2).dp, cornerRadius = outerRadius)
                    .clip(cardShape)
                    .background(
                        Brush.linearGradient(
                            0.0f to Color(0x991C222E),
                            0.5f to Color(0xB310151E),
                            1.0f to Color(0xCC0A0D12)
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.20f),
                            0.5f to Color.White.copy(alpha = 0.10f),
                            1.0f to Color.White.copy(alpha = 0.07f)
                        ),
                        shape = cardShape
                    )
                    .padding(bezelPadding)
                    .clip(innerShape)
                    .border(
                        width = 0.6.dp,
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = innerShape
                    )
            ) {
                coverContent()
            }
        }
    }
}
