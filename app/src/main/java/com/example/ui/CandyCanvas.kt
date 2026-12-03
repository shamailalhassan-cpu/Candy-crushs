package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.clipPath
import com.example.game.BOARD_SIZE
import com.example.game.BeamEffect
import com.example.game.CandyType
import com.example.game.PopBurst
import com.example.game.SpecialType
import com.example.ui.theme.BlueberryCore
import com.example.ui.theme.BlueberryDark
import com.example.ui.theme.BlueberryLight
import com.example.ui.theme.CandyGoldAccent
import com.example.ui.theme.GrapeCore
import com.example.ui.theme.GrapeDark
import com.example.ui.theme.GrapeLight
import com.example.ui.theme.LemonCore
import com.example.ui.theme.LemonDark
import com.example.ui.theme.LemonLight
import com.example.ui.theme.MintCore
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintLight
import com.example.ui.theme.StrawberryCore
import com.example.ui.theme.StrawberryDark
import com.example.ui.theme.StrawberryLight
import com.example.ui.theme.TangerineCore
import com.example.ui.theme.TangerineDark
import com.example.ui.theme.TangerineLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class CandyPalette(val light: Color, val core: Color, val dark: Color)

fun candyPaletteFor(type: CandyType): CandyPalette {
  return when (type) {
    CandyType.STRAWBERRY -> CandyPalette(StrawberryLight, StrawberryCore, StrawberryDark)
    CandyType.LEMON -> CandyPalette(LemonLight, LemonCore, LemonDark)
    CandyType.MINT -> CandyPalette(MintLight, MintCore, MintDark)
    CandyType.BLUEBERRY -> CandyPalette(BlueberryLight, BlueberryCore, BlueberryDark)
    CandyType.TANGERINE -> CandyPalette(TangerineLight, TangerineCore, TangerineDark)
    CandyType.GRAPE -> CandyPalette(GrapeLight, GrapeCore, GrapeDark)
  }
}

@Composable
fun GlossyCandyCanvas(
  type: CandyType,
  special: SpecialType,
  isSelected: Boolean,
  modifier: Modifier = Modifier,
) {
  val palette = remember(type) { candyPaletteFor(type) }

  val pulseTransition = rememberInfiniteTransition(label = "special_candy_fx")
  val auraPulse by
    pulseTransition.animateFloat(
      initialValue = 0.65f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "aura_pulse",
    )
  val sparklePhase by
    pulseTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2400, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sparkle_phase",
    )

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) * 0.38f

    // Glowing aura behind special power-up candies
    if (special != SpecialType.NONE) {
      val auraColor =
        if (special == SpecialType.CROSS_BLASTER) CandyGoldAccent else palette.light
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                auraColor.copy(alpha = 0.58f * auraPulse),
                palette.core.copy(alpha = 0.25f * auraPulse),
                Color.Transparent,
              ),
            center = Offset(cx, cy),
            radius = r * 1.48f,
          ),
        radius = r * 1.48f,
        center = Offset(cx, cy),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.72f * auraPulse),
        radius = r * 1.15f,
        center = Offset(cx, cy),
        style = Stroke(width = w * 0.04f),
      )
    }

    // Selected ring highlight
    if (isSelected) {
      drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = r * 1.24f,
        center = Offset(cx, cy),
        style = Stroke(width = w * 0.06f),
      )
    }

    // Soft drop shadow
    val shapePath = buildCandyPath(type, cx, cy, r)
    val shadowPath = buildCandyPath(type, cx, cy + r * 0.12f, r)
    drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.30f))

    // Glossy 3D gradient fill
    val fillBrush =
      Brush.radialGradient(
        colors = listOf(palette.light, palette.core, palette.dark),
        center = Offset(cx - r * 0.28f, cy - r * 0.30f),
        radius = r * 1.45f,
      )
    drawPath(path = shapePath, brush = fillBrush)

    // Power-up directional stripes clipped to candy body
    if (special != SpecialType.NONE) {
      clipPath(shapePath) {
        drawSpecialStripes(
          special = special,
          cx = cx,
          cy = cy,
          r = r,
          auraPulse = auraPulse,
        )
      }
    }

    // Crisp rim outline
    drawPath(
      path = shapePath,
      color = Color.White.copy(alpha = if (special != SpecialType.NONE) 0.78f else 0.34f),
      style = Stroke(width = w * 0.036f, join = StrokeJoin.Round),
    )

    // Specular glossy highlight pill on upper-left
    drawOval(
      brush =
        Brush.linearGradient(
          colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.08f)),
          start = Offset(cx - r * 0.5f, cy - r * 0.65f),
          end = Offset(cx + r * 0.1f, cy - r * 0.1f),
        ),
      topLeft = Offset(cx - r * 0.46f, cy - r * 0.60f),
      size = Size(r * 0.56f, r * 0.30f),
    )
    drawCircle(
      color = Color.White.copy(alpha = 0.75f),
      radius = r * 0.09f,
      center = Offset(cx + r * 0.22f, cy - r * 0.42f),
    )

    // Special power-up directional indicator arrows & orbiting sparkles
    if (special != SpecialType.NONE) {
      drawSpecialBadgeAndSparkles(
        special = special,
        cx = cx,
        cy = cy,
        r = r,
        phase = sparklePhase,
        pulse = auraPulse,
      )
    }
  }
}

private fun buildCandyPath(type: CandyType, cx: Float, cy: Float, r: Float): Path {
  return when (type) {
    CandyType.STRAWBERRY ->
      Path().apply {
        // Plump glossy heart
        moveTo(cx, cy + r * 0.92f)
        cubicTo(cx - r * 1.15f, cy + r * 0.30f, cx - r * 1.05f, cy - r * 0.85f, cx, cy - r * 0.32f)
        cubicTo(
          cx + r * 1.05f,
          cy - r * 0.85f,
          cx + r * 1.15f,
          cy + r * 0.30f,
          cx,
          cy + r * 0.92f,
        )
        close()
      }
    CandyType.LEMON ->
      Path().apply {
        // Rounded 5-point star
        val outerR = r * 1.05f
        val innerR = r * 0.54f
        for (i in 0 until 10) {
          val angle = -PI / 2.0 + i * (PI / 5.0)
          val rad = if (i % 2 == 0) outerR else innerR
          val x = cx + (cos(angle) * rad).toFloat()
          val y = cy + (sin(angle) * rad).toFloat()
          if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
      }
    CandyType.MINT ->
      Path().apply {
        // Emerald diamond gem
        moveTo(cx, cy - r * 0.98f)
        lineTo(cx + r * 0.94f, cy)
        lineTo(cx, cy + r * 0.98f)
        lineTo(cx - r * 0.94f, cy)
        close()
      }
    CandyType.BLUEBERRY ->
      Path().apply {
        // Plump droplet / orb
        moveTo(cx, cy - r * 1.02f)
        cubicTo(
          cx + r * 1.05f,
          cy - r * 0.25f,
          cx + r * 1.05f,
          cy + r * 0.96f,
          cx,
          cy + r * 0.96f,
        )
        cubicTo(
          cx - r * 1.05f,
          cy + r * 0.96f,
          cx - r * 1.05f,
          cy - r * 0.25f,
          cx,
          cy - r * 1.02f,
        )
        close()
      }
    CandyType.TANGERINE ->
      Path().apply {
        // Cushioned rounded square pillow
        val left = cx - r * 0.88f
        val top = cy - r * 0.88f
        val size = r * 1.76f
        addRoundRect(
          androidx.compose.ui.geometry.RoundRect(
            left = left,
            top = top,
            right = left + size,
            bottom = top + size,
            cornerRadius = CornerRadius(r * 0.45f, r * 0.45f),
          )
        )
      }
    CandyType.GRAPE ->
      Path().apply {
        // Jewel hexagon
        for (i in 0 until 6) {
          val angle = -PI / 2.0 + i * (PI / 3.0)
          val x = cx + (cos(angle) * r * 0.98f).toFloat()
          val y = cy + (sin(angle) * r * 0.98f).toFloat()
          if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
      }
  }
}

private fun DrawScope.drawSpecialStripes(
  special: SpecialType,
  cx: Float,
  cy: Float,
  r: Float,
  auraPulse: Float,
) {
  val stripeColor = Color.White.copy(alpha = 0.65f + 0.20f * auraPulse)
  val stripeWidth = r * 0.20f
  if (special == SpecialType.ROW_BLASTER || special == SpecialType.CROSS_BLASTER) {
    for (offset in listOf(-r * 0.45f, 0f, r * 0.45f)) {
      drawLine(
        color = stripeColor,
        start = Offset(cx - r * 1.2f, cy + offset),
        end = Offset(cx + r * 1.2f, cy + offset),
        strokeWidth = stripeWidth,
      )
    }
  }
  if (special == SpecialType.COLUMN_BLASTER || special == SpecialType.CROSS_BLASTER) {
    for (offset in listOf(-r * 0.45f, 0f, r * 0.45f)) {
      drawLine(
        color = stripeColor,
        start = Offset(cx + offset, cy - r * 1.2f),
        end = Offset(cx + offset, cy + r * 1.2f),
        strokeWidth = stripeWidth,
      )
    }
  }
}

private fun DrawScope.drawSpecialBadgeAndSparkles(
  special: SpecialType,
  cx: Float,
  cy: Float,
  r: Float,
  phase: Float,
  pulse: Float,
) {
  // Center gold star core for Cross Blaster, or directional chevrons for Row/Column Blaster
  if (special == SpecialType.CROSS_BLASTER) {
    drawCircle(
      color = CandyGoldAccent.copy(alpha = 0.95f),
      radius = r * 0.30f,
      center = Offset(cx, cy),
    )
    drawCircle(
      color = Color.White,
      radius = r * 0.14f,
      center = Offset(cx, cy),
    )
  } else if (special == SpecialType.ROW_BLASTER) {
    val chev = r * 0.22f
    val stroke = Stroke(width = r * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Left arrow
    drawPath(
      path =
        Path().apply {
          moveTo(cx - r * 0.72f, cy - chev)
          lineTo(cx - r * 0.96f, cy)
          lineTo(cx - r * 0.72f, cy + chev)
        },
      color = Color.White,
      style = stroke,
    )
    // Right arrow
    drawPath(
      path =
        Path().apply {
          moveTo(cx + r * 0.72f, cy - chev)
          lineTo(cx + r * 0.96f, cy)
          lineTo(cx + r * 0.72f, cy + chev)
        },
      color = Color.White,
      style = stroke,
    )
  } else if (special == SpecialType.COLUMN_BLASTER) {
    val chev = r * 0.22f
    val stroke = Stroke(width = r * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Up arrow
    drawPath(
      path =
        Path().apply {
          moveTo(cx - chev, cy - r * 0.72f)
          lineTo(cx, cy - r * 0.96f)
          lineTo(cx + chev, cy - r * 0.72f)
        },
      color = Color.White,
      style = stroke,
    )
    // Down arrow
    drawPath(
      path =
        Path().apply {
          moveTo(cx - chev, cy + r * 0.72f)
          lineTo(cx, cy + r * 0.96f)
          lineTo(cx + chev, cy + r * 0.72f)
        },
      color = Color.White,
      style = stroke,
    )
  }

  // Orbiting 4-point sparkles
  val sparkleCount = if (special == SpecialType.CROSS_BLASTER) 4 else 2
  for (i in 0 until sparkleCount) {
    val angle = phase + i * (2f * PI.toFloat() / sparkleCount)
    val sx = cx + cos(angle) * r * 1.12f
    val sy = cy + sin(angle) * r * 1.12f
    val spR = r * 0.16f * pulse
    drawLine(
      color = Color.White,
      start = Offset(sx - spR, sy),
      end = Offset(sx + spR, sy),
      strokeWidth = r * 0.08f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White,
      start = Offset(sx, sy - spR),
      end = Offset(sx, sy + spR),
      strokeWidth = r * 0.08f,
      cap = StrokeCap.Round,
    )
  }
}

@Composable
fun BoardEffectsOverlay(
  beams: List<BeamEffect>,
  bursts: List<PopBurst>,
  modifier: Modifier = Modifier,
) {
  if (beams.isEmpty() && bursts.isEmpty()) return

  val burstProgress = remember(bursts, beams) { androidx.compose.animation.core.Animatable(0f) }
  LaunchedEffect(bursts, beams) {
    burstProgress.snapTo(0f)
    burstProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
    )
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val cellW = size.width / BOARD_SIZE
    val cellH = size.height / BOARD_SIZE
    val p = burstProgress.value

    // Row & Column laser beam sweeps
    for (beam in beams) {
      val palette = candyPaletteFor(beam.candyType)
      val alpha = (1f - p * 0.55f).coerceIn(0f, 1f)
      val beamThickness = cellH * (0.62f * (1f - p * 0.45f))

      beam.row?.let { r ->
        val cy = (r + 0.5f) * cellH
        drawRect(
          brush =
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  palette.light.copy(alpha = 0.85f * alpha),
                  Color.White.copy(alpha = alpha),
                  palette.light.copy(alpha = 0.85f * alpha),
                  Color.Transparent,
                ),
              startY = cy - beamThickness,
              endY = cy + beamThickness,
            ),
          topLeft = Offset(0f, cy - beamThickness),
          size = Size(size.width, beamThickness * 2f),
        )
      }

      beam.col?.let { c ->
        val cx = (c + 0.5f) * cellW
        drawRect(
          brush =
            Brush.horizontalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  palette.light.copy(alpha = 0.85f * alpha),
                  Color.White.copy(alpha = alpha),
                  palette.light.copy(alpha = 0.85f * alpha),
                  Color.Transparent,
                ),
              startX = cx - beamThickness,
              endX = cx + beamThickness,
            ),
          topLeft = Offset(cx - beamThickness, 0f),
          size = Size(beamThickness * 2f, size.height),
        )
      }
    }

    // Radial candy pop burst particles
    for (burst in bursts) {
      val palette = candyPaletteFor(burst.candyType)
      val cx = (burst.col + 0.5f) * cellW
      val cy = (burst.row + 0.5f) * cellH
      val alpha = (1f - p).coerceIn(0f, 1f)
      val maxDist = cellW * (if (burst.isPowerUp) 0.95f else 0.62f)
      val count = if (burst.isPowerUp) 10 else 6

      for (i in 0 until count) {
        val angle = (2.0 * PI * i / count) + (burst.id % 5) * 0.3
        val px = cx + (cos(angle) * maxDist * p).toFloat()
        val py = cy + (sin(angle) * maxDist * p).toFloat()
        val radius = cellW * (if (burst.isPowerUp) 0.13f else 0.09f) * (1f - p * 0.6f)
        drawCircle(
          color = if (i % 2 == 0) palette.light.copy(alpha = alpha) else Color.White.copy(alpha = alpha),
          radius = radius,
          center = Offset(px, py),
        )
      }
    }
  }
}
