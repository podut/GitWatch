package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import java.time.Duration
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import kotlin.math.cos
import kotlin.math.sin

// ============================================================
// GitWatch Design System — Colors
// ============================================================

object GwColors {
    // Core palette
    val Background = Color(0xFF0D0D1A)
    val Surface = Color(0xFF1A1A2E)
    val SurfaceLight = Color(0xFF252542)
    val BackgroundDim = Color(0xFF07070F)

    // Accent colors
    val Primary = Color(0xFFBB86FC)
    val PrimaryDim = Color(0xFF9C64FF)
    val Secondary = Color(0xFF4DD0E1)
    val Tertiary = Color(0xFFFFD54F)
    val Accent = Color(0xFFF48FB1)

    // Semantic
    val Success = Color(0xFF66BB6A)
    val Error = Color(0xFFEF5350)
    val Warning = Color(0xFFFFA726)
    val OnSurface = Color(0xFFE8E8ED)
    val OnSurfaceDim = Color(0xFF8E8E9A)
    val OnSurfaceDisabled = Color(0xFF4A4A5A)
    val LiveGreen = Color(0xFF76FF03)

    // Diff
    val DiffAddBg = Color(0xFF0D2818)
    val DiffRemoveBg = Color(0xFF2D0F0F)
    val DiffAddText = Color(0xFF66BB6A)
    val DiffRemoveText = Color(0xFFEF5350)
    val DiffBg = Color(0xFF12121E)

    // Language dot colors
    val langColors = mapOf(
        "Kotlin" to Color(0xFFA97BFF),
        "Java" to Color(0xFFE76F00),
        "Python" to Color(0xFF3572A5),
        "JavaScript" to Color(0xFFF7DF1E),
        "TypeScript" to Color(0xFF3178C6),
        "Shell" to Color(0xFF89E051),
        "Go" to Color(0xFF00ADD8),
        "Rust" to Color(0xFFDEA584),
        "C++" to Color(0xFFF34B7D),
        "Swift" to Color(0xFFFFAC45),
        "Dart" to Color(0xFF00B4AB),
        "Ruby" to Color(0xFFCC342D),
        "C#" to Color(0xFF178600),
        "PHP" to Color(0xFF4F5D95),
        "HTML" to Color(0xFFE34C26),
        "CSS" to Color(0xFF563D7C),
    )
}

// ============================================================
// Canvas Icon System
// ============================================================

enum class GwIconType {
    Repo, Branch, Commit, Issue, PullRequest, Actions,
    Contributors, Star, Fork, Event, Check, Cross, Lock
}

@Composable
fun GwIcon(
    icon: GwIconType,
    modifier: Modifier = Modifier,
    tint: Color = GwColors.Primary,
) {
    Canvas(modifier = modifier.size(20.dp)) {
        when (icon) {
            GwIconType.Repo -> drawRepoIcon(tint)
            GwIconType.Branch -> drawBranchIcon(tint)
            GwIconType.Commit -> drawCommitIcon(tint)
            GwIconType.Issue -> drawIssueIcon(tint)
            GwIconType.PullRequest -> drawPrIcon(tint)
            GwIconType.Actions -> drawActionsIcon(tint)
            GwIconType.Contributors -> drawPeopleIcon(tint)
            GwIconType.Star -> drawStarIcon(tint)
            GwIconType.Fork -> drawForkIcon(tint)
            GwIconType.Event -> drawBellIcon(tint)
            GwIconType.Check -> drawCheckIcon(tint)
            GwIconType.Cross -> drawCrossIcon(tint)
            GwIconType.Lock -> drawLockIcon(tint)
        }
    }
}

@Composable
fun GwIconCircle(
    icon: GwIconType,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    iconSize: Dp = 14.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        GwIcon(icon = icon, tint = color, modifier = Modifier.size(iconSize))
    }
}

// --- Repo: folder shape ---
private fun DrawScope.drawRepoIcon(tint: Color) {
    val sw = size.width * 0.09f
    val s = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val p = Path().apply {
        moveTo(size.width * 0.12f, size.height * 0.22f)
        lineTo(size.width * 0.38f, size.height * 0.22f)
        lineTo(size.width * 0.48f, size.height * 0.32f)
        lineTo(size.width * 0.88f, size.height * 0.32f)
        lineTo(size.width * 0.88f, size.height * 0.78f)
        lineTo(size.width * 0.12f, size.height * 0.78f)
        close()
    }
    drawPath(p, tint, style = s)
}

// --- Branch: diverging lines with dots ---
private fun DrawScope.drawBranchIcon(tint: Color) {
    val sw = size.width * 0.09f
    val r = size.width * 0.09f
    drawLine(tint, Offset(size.width * 0.3f, size.height * 0.78f), Offset(size.width * 0.3f, size.height * 0.22f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.3f, size.height * 0.45f), Offset(size.width * 0.7f, size.height * 0.22f), sw, StrokeCap.Round)
    drawCircle(tint, r, Offset(size.width * 0.3f, size.height * 0.82f))
    drawCircle(tint, r, Offset(size.width * 0.3f, size.height * 0.18f))
    drawCircle(tint, r, Offset(size.width * 0.7f, size.height * 0.18f))
}

// --- Commit: circle node with horizontal lines ---
private fun DrawScope.drawCommitIcon(tint: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.28f
    val sw = size.width * 0.09f
    drawCircle(tint, r, Offset(cx, cy), style = Stroke(sw))
    drawCircle(tint, r * 0.3f, Offset(cx, cy))
    drawLine(tint, Offset(0f, cy), Offset(cx - r - sw, cy), sw, StrokeCap.Round)
    drawLine(tint, Offset(cx + r + sw, cy), Offset(size.width, cy), sw, StrokeCap.Round)
}

// --- Issue: circle with exclamation ---
private fun DrawScope.drawIssueIcon(tint: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.38f
    val sw = size.width * 0.09f
    drawCircle(tint, r, Offset(cx, cy), style = Stroke(sw))
    drawLine(tint, Offset(cx, cy - r * 0.42f), Offset(cx, cy + r * 0.12f), sw * 1.3f, StrokeCap.Round)
    drawCircle(tint, sw * 0.65f, Offset(cx, cy + r * 0.48f))
}

// --- Pull Request: two vertical lines with merge diagonal ---
private fun DrawScope.drawPrIcon(tint: Color) {
    val sw = size.width * 0.09f
    val r = size.width * 0.09f
    drawLine(tint, Offset(size.width * 0.25f, size.height * 0.78f), Offset(size.width * 0.25f, size.height * 0.22f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.75f, size.height * 0.22f), Offset(size.width * 0.75f, size.height * 0.78f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.25f, size.height * 0.55f), Offset(size.width * 0.75f, size.height * 0.35f), sw, StrokeCap.Round)
    drawCircle(tint, r, Offset(size.width * 0.25f, size.height * 0.82f))
    drawCircle(tint, r, Offset(size.width * 0.25f, size.height * 0.18f))
    drawCircle(tint, r, Offset(size.width * 0.75f, size.height * 0.18f))
    drawCircle(tint, r, Offset(size.width * 0.75f, size.height * 0.82f))
}

// --- Actions: play button in circle ---
private fun DrawScope.drawActionsIcon(tint: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.38f
    val sw = size.width * 0.09f
    drawCircle(tint, r, Offset(cx, cy), style = Stroke(sw))
    val p = Path().apply {
        moveTo(cx - r * 0.22f, cy - r * 0.38f)
        lineTo(cx + r * 0.42f, cy)
        lineTo(cx - r * 0.22f, cy + r * 0.38f)
        close()
    }
    drawPath(p, tint)
}

// --- Contributors: two person silhouettes ---
private fun DrawScope.drawPeopleIcon(tint: Color) {
    val sw = size.width * 0.08f
    val s = Stroke(sw, cap = StrokeCap.Round)
    drawCircle(tint, size.width * 0.12f, Offset(size.width * 0.35f, size.height * 0.28f))
    drawArc(tint, 180f, 180f, false,
        Offset(size.width * 0.13f, size.height * 0.48f),
        Size(size.width * 0.44f, size.height * 0.34f), style = s)
    drawCircle(tint, size.width * 0.10f, Offset(size.width * 0.65f, size.height * 0.32f))
    drawArc(tint, 180f, 180f, false,
        Offset(size.width * 0.46f, size.height * 0.52f),
        Size(size.width * 0.38f, size.height * 0.28f), style = s)
}

// --- Star: 5-pointed filled star ---
private fun DrawScope.drawStarIcon(tint: Color) {
    val path = Path()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outer = size.minDimension * 0.44f
    val inner = outer * 0.4f
    for (i in 0 until 5) {
        val oa = -Math.PI / 2 + 2 * Math.PI * i / 5
        val ia = -Math.PI / 2 + 2 * Math.PI * (i + 0.5) / 5
        val ox = cx + outer * cos(oa).toFloat()
        val oy = cy + outer * sin(oa).toFloat()
        val ix = cx + inner * cos(ia).toFloat()
        val iy = cy + inner * sin(ia).toFloat()
        if (i == 0) path.moveTo(ox, oy) else path.lineTo(ox, oy)
        path.lineTo(ix, iy)
    }
    path.close()
    drawPath(path, tint)
}

// --- Fork: Y-shaped merge with dots ---
private fun DrawScope.drawForkIcon(tint: Color) {
    val sw = size.width * 0.09f
    val r = size.width * 0.08f
    val cx = size.width / 2f
    drawCircle(tint, r, Offset(size.width * 0.25f, size.height * 0.18f))
    drawCircle(tint, r, Offset(size.width * 0.75f, size.height * 0.18f))
    drawCircle(tint, r, Offset(cx, size.height * 0.82f))
    drawLine(tint, Offset(size.width * 0.25f, size.height * 0.28f), Offset(cx, size.height * 0.55f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.75f, size.height * 0.28f), Offset(cx, size.height * 0.55f), sw, StrokeCap.Round)
    drawLine(tint, Offset(cx, size.height * 0.55f), Offset(cx, size.height * 0.72f), sw, StrokeCap.Round)
}

// --- Event: bell shape ---
private fun DrawScope.drawBellIcon(tint: Color) {
    val cx = size.width / 2f
    val sw = size.width * 0.08f
    val s = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val p = Path().apply {
        moveTo(size.width * 0.22f, size.height * 0.62f)
        cubicTo(
            size.width * 0.22f, size.height * 0.25f,
            size.width * 0.78f, size.height * 0.25f,
            size.width * 0.78f, size.height * 0.62f,
        )
        lineTo(size.width * 0.82f, size.height * 0.7f)
        lineTo(size.width * 0.18f, size.height * 0.7f)
        close()
    }
    drawPath(p, tint, style = s)
    drawLine(tint, Offset(cx, size.height * 0.1f), Offset(cx, size.height * 0.2f), sw, StrokeCap.Round)
    drawCircle(tint, sw * 0.8f, Offset(cx, size.height * 0.8f))
}

// --- Check: checkmark ---
private fun DrawScope.drawCheckIcon(tint: Color) {
    val sw = size.width * 0.12f
    drawLine(tint, Offset(size.width * 0.18f, size.height * 0.5f), Offset(size.width * 0.4f, size.height * 0.72f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.4f, size.height * 0.72f), Offset(size.width * 0.82f, size.height * 0.28f), sw, StrokeCap.Round)
}

// --- Cross: X ---
private fun DrawScope.drawCrossIcon(tint: Color) {
    val sw = size.width * 0.12f
    drawLine(tint, Offset(size.width * 0.22f, size.height * 0.22f), Offset(size.width * 0.78f, size.height * 0.78f), sw, StrokeCap.Round)
    drawLine(tint, Offset(size.width * 0.78f, size.height * 0.22f), Offset(size.width * 0.22f, size.height * 0.78f), sw, StrokeCap.Round)
}

// --- Lock: padlock ---
private fun DrawScope.drawLockIcon(tint: Color) {
    val sw = size.width * 0.09f
    val s = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(tint,
        topLeft = Offset(size.width * 0.22f, size.height * 0.45f),
        size = Size(size.width * 0.56f, size.height * 0.38f),
        cornerRadius = CornerRadius(size.width * 0.06f),
        style = s)
    drawArc(tint, 180f, 180f, false,
        Offset(size.width * 0.3f, size.height * 0.12f),
        Size(size.width * 0.4f, size.height * 0.38f),
        style = s)
}

// ============================================================
// Reusable Components
// ============================================================

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp))
    }
}

@Composable
fun ErrorScreen(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GwIcon(GwIconType.Cross, tint = GwColors.Error, modifier = Modifier.size(24.dp))
            Text(
                text = message,
                color = GwColors.Error,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp),
            )
        }
    }
}

@Composable
fun EmptyScreen(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = GwColors.OnSurfaceDim, fontSize = 12.sp)
    }
}

@Composable
fun StatBadge(icon: GwIconType, value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        GwIconCircle(icon = icon, color = color, size = 30.dp, iconSize = 14.dp)
        Text(value, fontSize = 11.sp, color = GwColors.OnSurface, modifier = Modifier.padding(top = 2.dp))
        Text(label, fontSize = 8.sp, color = GwColors.OnSurfaceDim)
    }
}

@Composable
fun DiffBlock(lines: List<String>, maxLines: Int = 12) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(GwColors.DiffBg)
            .padding(8.dp),
    ) {
        lines.take(maxLines).forEach { line ->
            val bg = when {
                line.startsWith("+") -> GwColors.DiffAddBg
                line.startsWith("-") -> GwColors.DiffRemoveBg
                else -> Color.Transparent
            }
            val fg = when {
                line.startsWith("+") -> GwColors.DiffAddText
                line.startsWith("-") -> GwColors.DiffRemoveText
                else -> GwColors.OnSurfaceDim
            }
            Text(
                text = line,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(2.dp))
                    .background(bg)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: GwIconType? = null,
    tint: Color = GwColors.Primary,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (icon != null) {
            GwIcon(icon, tint = tint, modifier = Modifier.size(16.dp))
            Box(Modifier.size(6.dp))
        }
        Text(title, color = GwColors.OnSurface)
    }
}

// ============================================================
// Utility
// ============================================================

fun formatTimeAgo(isoDate: String): String {
    return try {
        val created = OffsetDateTime.parse(isoDate)
        val now = OffsetDateTime.now()
        val duration = Duration.between(created, now)
        when {
            duration.isNegative -> "now"
            duration.toMinutes() < 1 -> "now"
            duration.toMinutes() < 60 -> "${duration.toMinutes()}m"
            duration.toHours() < 24 -> "${duration.toHours()}h"
            duration.toDays() < 30 -> "${duration.toDays()}d"
            else -> "${duration.toDays() / 30}mo"
        }
    } catch (_: DateTimeParseException) {
        ""
    }
}
