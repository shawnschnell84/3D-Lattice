package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LatticeAmber
import com.example.ui.theme.LatticeBlack
import com.example.ui.theme.LatticeBorder
import com.example.ui.theme.LatticeBorderBright
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeRed
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextPrimary
import com.example.ui.theme.LatticeTextSecondary

@Composable
fun TacticalCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LatticeBorder,
    backgroundColor: Color = LatticeSurface,
    showCornerAccents: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(2.dp))
            .border(1.dp, borderColor, RoundedCornerShape(2.dp))
            .then(
                if (showCornerAccents) {
                    Modifier.drawBehind {
                        val stroke = 2.dp.toPx()
                        val length = 8.dp.toPx()
                        // Top-left
                        drawLine(borderColor, Offset(0f, 0f), Offset(length, 0f), stroke)
                        drawLine(borderColor, Offset(0f, 0f), Offset(0f, length), stroke)
                        // Top-right
                        drawLine(borderColor, Offset(size.width - length, 0f), Offset(size.width, 0f), stroke)
                        drawLine(borderColor, Offset(size.width, 0f), Offset(size.width, length), stroke)
                        // Bottom-left
                        drawLine(borderColor, Offset(0f, size.height - length), Offset(0f, size.height), stroke)
                        drawLine(borderColor, Offset(0f, size.height), Offset(length, size.height), stroke)
                        // Bottom-right
                        drawLine(borderColor, Offset(size.width - length, size.height), Offset(size.width, size.height), stroke)
                        drawLine(borderColor, Offset(size.width, size.height - length), Offset(size.width, size.height), stroke)
                    }
                } else Modifier
            )
            .padding(12.dp)
    ) {
        content()
    }
}

@Composable
fun TacticalBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LatticeCyan,
    isPulsing: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by if (isPulsing) {
        infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alpha"
        )
    } else {
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1000)),
            label = "staticAlpha"
        )
    }

    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.12f * alpha), RoundedCornerShape(2.dp))
            .border(1.dp, color.copy(alpha = 0.6f * alpha), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isPulsing) {
            Icon(
                imageVector = Icons.Default.FiberManualRecord,
                contentDescription = null,
                tint = color.copy(alpha = alpha),
                modifier = Modifier.size(8.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
fun MetricDisplayBox(
    label: String,
    value: String,
    unit: String = "",
    modifier: Modifier = Modifier,
    accentColor: Color = LatticeCyan,
    subValue: String? = null
) {
    Column(
        modifier = modifier
            .background(LatticeCard, RoundedCornerShape(2.dp))
            .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
            .padding(8.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = LatticeTextMuted,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = unit,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    color = LatticeTextSecondary
                )
            }
        }
        if (subValue != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subValue,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                color = LatticeTextMuted
            )
        }
    }
}

@Composable
fun TacticalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = LatticeCyan,
    textColor: Color = LatticeBlack,
    enabled: Boolean = true,
    testTag: String = "tactical_button"
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .height(44.dp)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(2.dp),
        color = if (enabled) color else LatticeBorder,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) textColor else LatticeTextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) textColor else LatticeTextMuted,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
fun TacticalOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = LatticeCyan,
    enabled: Boolean = true,
    testTag: String = "tactical_outlined_button"
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .height(40.dp)
            .background(LatticeCard, RoundedCornerShape(2.dp))
            .border(1.dp, if (enabled) color else LatticeBorder, RoundedCornerShape(2.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) color else LatticeTextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) color else LatticeTextMuted,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
fun TacticalSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueDisplay: String,
    modifier: Modifier = Modifier,
    accentColor: Color = LatticeCyan
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = LatticeTextSecondary
            )
            Text(
                text = valueDisplay,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = LatticeBorder
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
fun TacticalHeaderTape(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badgeText: String = "LIVE",
    badgeColor: Color = LatticeCyan
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(LatticeSurface)
            .border(1.dp, LatticeBorder)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = title.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = LatticeTextPrimary,
                letterSpacing = 1.sp
            )
            Text(
                text = subtitle,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = LatticeTextMuted
            )
        }
        TacticalBadge(
            text = badgeText,
            color = badgeColor,
            isPulsing = badgeText == "STREAMING" || badgeText == "LIVE"
        )
    }
}
