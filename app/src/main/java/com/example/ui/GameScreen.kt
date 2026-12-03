package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.BOARD_SIZE
import com.example.game.CandyTile
import com.example.game.FloatingCallout
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.GridPos
import com.example.game.SpecialType
import com.example.ui.theme.BoardBorderGlow
import com.example.ui.theme.BoardCellAltBg
import com.example.ui.theme.BoardCellBg
import com.example.ui.theme.BoardTrayBg
import com.example.ui.theme.CandyCoralDanger
import com.example.ui.theme.CandyCyanAccent
import com.example.ui.theme.CandyGoldAccent
import com.example.ui.theme.CandyPinkPrimary
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumMid
import com.example.ui.theme.PlumVoid
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameScreen(viewModel: GameViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  Box(
    modifier =
      Modifier.fillMaxSize()
        .drawBehind {
          drawRect(
            brush = Brush.verticalGradient(colors = listOf(PlumVoid, PlumDeep, PlumMid))
          )
          // Soft candy arcade atmosphere orbs
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(CandyPinkPrimary.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.16f),
                radius = size.minDimension * 0.45f,
              ),
            radius = size.minDimension * 0.45f,
            center = Offset(size.width * 0.15f, size.height * 0.16f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(CandyCyanAccent.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.82f),
                radius = size.minDimension * 0.5f,
              ),
            radius = size.minDimension * 0.5f,
            center = Offset(size.width * 0.88f, size.height * 0.82f),
          )
        }
        .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      val outerMaxWidth = maxWidth
      val outerMaxHeight = maxHeight
      val isWideLandscape = outerMaxWidth > outerMaxHeight && outerMaxWidth > 620.dp

      if (isWideLandscape) {
        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        ) {
          Column(
            modifier = Modifier.widthIn(max = 300.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            TopBarRow(
              isMuted = uiState.isMuted,
              onToggleMute = viewModel::toggleMute,
              onRestart = viewModel::restartGame,
            )
            HudStatsRow(
              score = uiState.score,
              bestScore = uiState.bestScore,
              movesLeft = uiState.movesLeft,
            )
            PowerUpLegendPill()
          }
          val boardDim = minOf(outerMaxHeight - 12.dp, outerMaxWidth * 0.56f)
          CandyBoardContainer(
            uiState = uiState,
            boardSizeDp = boardDim,
            onCellTapped = viewModel::onCellTapped,
            onCellSwiped = viewModel::onCellSwiped,
          )
        }
      } else {
        Column(
          modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TopBarRow(
              isMuted = uiState.isMuted,
              onToggleMute = viewModel::toggleMute,
              onRestart = viewModel::restartGame,
            )
            HudStatsRow(
              score = uiState.score,
              bestScore = uiState.bestScore,
              movesLeft = uiState.movesLeft,
            )
          }

          val reservedVertical = 190.dp
          val availableForBoard = (outerMaxHeight - reservedVertical).coerceAtLeast(220.dp)
          val boardDim = minOf(outerMaxWidth, availableForBoard)

          CandyBoardContainer(
            uiState = uiState,
            boardSizeDp = boardDim,
            onCellTapped = viewModel::onCellTapped,
            onCellSwiped = viewModel::onCellSwiped,
          )

          PowerUpLegendPill()
        }
      }
    }

    if (uiState.isGameOver) {
      GameOverDialog(
        score = uiState.score,
        bestScore = uiState.bestScore,
        isNewRecord = uiState.isNewRecord,
        maxCombo = uiState.maxCombo,
        powerUpsTriggered = uiState.powerUpsTriggered,
        onRestart = viewModel::restartGame,
      )
    }
  }
}

@Composable
private fun TopBarRow(
  isMuted: Boolean,
  onToggleMute: () -> Unit,
  onRestart: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(CandyPinkPrimary, CandyGoldAccent))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = PlumVoid,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Surface(
        shape = CircleShape,
        color = SurfaceCard.copy(alpha = 0.85f),
        modifier = Modifier.border(1.dp, BoardBorderGlow.copy(alpha = 0.4f), CircleShape),
      ) {
        IconButton(
          onClick = onToggleMute,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("mute_button"),
        ) {
          Icon(
            imageVector =
              if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription =
              stringResource(if (isMuted) R.string.cd_sound_off else R.string.cd_sound_on),
            tint = if (isMuted) TextSecondary else CandyCyanAccent,
          )
        }
      }

      Surface(
        shape = CircleShape,
        color = SurfaceCard.copy(alpha = 0.85f),
        modifier = Modifier.border(1.dp, BoardBorderGlow.copy(alpha = 0.4f), CircleShape),
      ) {
        IconButton(
          onClick = onRestart,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("top_restart_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_restart_game),
            tint = Color.White,
          )
        }
      }
    }
  }
}

@Composable
private fun HudStatsRow(
  score: Int,
  bestScore: Int,
  movesLeft: Int,
) {
  val animatedScore by
    animateIntAsState(
      targetValue = score,
      animationSpec = tween(durationMillis = 240),
      label = "score_anim",
    )

  val lowMoves = movesLeft in 1..5
  val pulseInf = rememberInfiniteTransition(label = "moves_pulse")
  val pulseAlpha by
    pulseInf.animateFloat(
      initialValue = 0.55f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 520),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "moves_alpha",
    )

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    HudStatPill(
      label = stringResource(R.string.label_score),
      value = animatedScore.toString(),
      valueColor = CandyGoldAccent,
      borderColor = CandyGoldAccent.copy(alpha = 0.45f),
      modifier = Modifier.weight(1.15f).testTag("hud_score_pill"),
    )
    HudStatPill(
      label = stringResource(R.string.label_moves),
      value = movesLeft.toString(),
      valueColor = if (lowMoves) CandyCoralDanger else Color.White,
      borderColor =
        if (lowMoves) CandyCoralDanger.copy(alpha = pulseAlpha)
        else CandyPinkPrimary.copy(alpha = 0.55f),
      modifier = Modifier.weight(0.85f).testTag("hud_moves_pill"),
    )
    HudStatPill(
      label = stringResource(R.string.label_best),
      value = bestScore.toString(),
      valueColor = CandyCyanAccent,
      borderColor = CandyCyanAccent.copy(alpha = 0.35f),
      modifier = Modifier.weight(1f).testTag("hud_best_pill"),
    )
  }
}

@Composable
private fun HudStatPill(
  label: String,
  value: String,
  valueColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.border(1.5.dp, borderColor, RoundedCornerShape(18.dp)),
    shape = RoundedCornerShape(18.dp),
    color = SurfaceCard.copy(alpha = 0.88f),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = valueColor,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun CandyBoardContainer(
  uiState: GameUiState,
  boardSizeDp: androidx.compose.ui.unit.Dp,
  onCellTapped: (GridPos) -> Unit,
  onCellSwiped: (GridPos, GridPos) -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val density = LocalDensity.current
  val innerPadding = 8.dp
  val gridSizeDp = boardSizeDp - innerPadding * 2
  val cellSizeDp = gridSizeDp / BOARD_SIZE
  val cellSizePx = with(density) { cellSizeDp.toPx() }

  LaunchedEffect(uiState.activeBeams) {
    if (uiState.activeBeams.isNotEmpty()) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
  }

  Box(
    modifier =
      Modifier.size(boardSizeDp)
        .clip(RoundedCornerShape(24.dp))
        .background(BoardTrayBg.copy(alpha = 0.92f))
        .border(
          width = 2.dp,
          brush =
            Brush.linearGradient(
              listOf(
                BoardBorderGlow.copy(alpha = 0.75f),
                CandyPinkPrimary.copy(alpha = 0.55f),
                CandyCyanAccent.copy(alpha = 0.55f),
              )
            ),
          shape = RoundedCornerShape(24.dp),
        )
        .padding(innerPadding)
        .testTag("candy_board_grid"),
    contentAlignment = Alignment.Center,
  ) {
    // 8x8 Grid recessed checkerboard + interactive touch layer
    Box(
      modifier =
        Modifier.size(gridSizeDp)
          .clip(RoundedCornerShape(16.dp))
          .clipToBounds()
          .pointerInput(cellSizePx) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              val startCol = (down.position.x / cellSizePx).toInt().coerceIn(0, BOARD_SIZE - 1)
              val startRow = (down.position.y / cellSizePx).toInt().coerceIn(0, BOARD_SIZE - 1)
              val startCell = GridPos(startRow, startCol)
              var swiped = false
              val threshold = cellSizePx * 0.28f

              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  if (!swiped) {
                    onCellTapped(startCell)
                  }
                  break
                }
                if (!swiped) {
                  val dx = change.position.x - down.position.x
                  val dy = change.position.y - down.position.y
                  if (abs(dx) > threshold || abs(dy) > threshold) {
                    swiped = true
                    val target =
                      if (abs(dx) > abs(dy)) {
                        GridPos(startRow, startCol + if (dx > 0) 1 else -1)
                      } else {
                        GridPos(startRow + if (dy > 0) 1 else -1, startCol)
                      }
                    if (target.row in 0 until BOARD_SIZE && target.col in 0 until BOARD_SIZE) {
                      onCellSwiped(startCell, target)
                    }
                  }
                }
              }
            }
          }
    ) {
      // Static checkerboard cells + selection background
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cw = size.width / BOARD_SIZE
        val ch = size.height / BOARD_SIZE
        val gap = cw * 0.05f
        for (r in 0 until BOARD_SIZE) {
          for (c in 0 until BOARD_SIZE) {
            val isSelected = uiState.selectedPos == GridPos(r, c)
            val cellColor =
              when {
                isSelected -> CandyPinkPrimary.copy(alpha = 0.35f)
                (r + c) % 2 == 0 -> BoardCellBg
                else -> BoardCellAltBg
              }
            drawRoundRect(
              color = cellColor,
              topLeft = Offset(c * cw + gap, r * ch + gap),
              size = Size(cw - gap * 2, ch - gap * 2),
              cornerRadius = CornerRadius(cw * 0.22f, cw * 0.22f),
            )
          }
        }
      }

      // Animated falling/swapping candies
      for (tile in uiState.tiles) {
        key(tile.id) {
          AnimatedCandyTileItem(
            tile = tile,
            cellSizeDp = cellSizeDp,
            cellSizePx = cellSizePx,
            isSelected = uiState.selectedPos == GridPos(tile.row, tile.col),
          )
        }
      }

      // Laser beam sweeps & radial pop bursts
      BoardEffectsOverlay(beams = uiState.activeBeams, bursts = uiState.popBursts)
    }

    // Floating Combo / Power-up callout
    FloatingCalloutOverlay(callout = uiState.floatingCallout)

    // Shuffling overlay
    AnimatedVisibility(
      visible = uiState.isShuffling,
      enter = fadeIn() + scaleIn(),
      exit = fadeOut() + scaleOut(),
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = PlumVoid.copy(alpha = 0.92f),
        modifier = Modifier.border(1.5.dp, CandyGoldAccent, RoundedCornerShape(20.dp)),
      ) {
        Text(
          text = stringResource(R.string.shuffling_banner),
          style = MaterialTheme.typography.titleMedium,
          color = CandyGoldAccent,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
      }
    }
  }
}

@Composable
private fun AnimatedCandyTileItem(
  tile: CandyTile,
  cellSizeDp: androidx.compose.ui.unit.Dp,
  cellSizePx: Float,
  isSelected: Boolean,
) {
  val animRow = remember(tile.id) { Animatable(tile.enterFromRow.toFloat()) }
  val animCol = remember(tile.id) { Animatable(tile.col.toFloat()) }

  LaunchedEffect(tile.row, tile.col) {
    launch {
      animRow.animateTo(
        targetValue = tile.row.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
      )
    }
    launch {
      animCol.animateTo(
        targetValue = tile.col.toFloat(),
        animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing),
      )
    }
  }

  val specialLabel =
    when (tile.special) {
      SpecialType.ROW_BLASTER -> " row blaster"
      SpecialType.COLUMN_BLASTER -> " column blaster"
      SpecialType.CROSS_BLASTER -> " cross blaster"
      SpecialType.NONE -> ""
    }

  Box(
    modifier =
      Modifier.offset {
          IntOffset(
            x = (animCol.value * cellSizePx).roundToInt(),
            y = (animRow.value * cellSizePx).roundToInt(),
          )
        }
        .size(cellSizeDp)
        .semantics {
          contentDescription = "${tile.type.name.lowercase()}$specialLabel at ${tile.row},${tile.col}"
        }
        .testTag("candy_${tile.row}_${tile.col}")
  ) {
    GlossyCandyCanvas(type = tile.type, special = tile.special, isSelected = isSelected)
  }
}

@Composable
private fun FloatingCalloutOverlay(callout: FloatingCallout?) {
  val visibleCallout = remember { androidx.compose.runtime.mutableStateOf<FloatingCallout?>(null) }
  LaunchedEffect(callout?.id) {
    if (callout != null) {
      visibleCallout.value = callout
      delay(850L)
      visibleCallout.value = null
    } else {
      visibleCallout.value = null
    }
  }

  AnimatedVisibility(
    visible = visibleCallout.value != null,
    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.75f),
    exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.12f),
  ) {
    val active = visibleCallout.value ?: return@AnimatedVisibility
    Surface(
      shape = RoundedCornerShape(50),
      color = PlumVoid.copy(alpha = 0.88f),
      modifier =
        Modifier.border(
          width = 1.5.dp,
          color = if (active.combo >= 2) CandyGoldAccent else CandyPinkPrimary,
          shape = RoundedCornerShape(50),
        ),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = active.title,
          style = MaterialTheme.typography.titleLarge,
          color = if (active.combo >= 2) CandyGoldAccent else Color.White,
          textAlign = TextAlign.Center,
        )
        if (active.subtitle != null) {
          Text(
            text = active.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = CandyCyanAccent,
          )
        }
      }
    }
  }
}

@Composable
private fun PowerUpLegendPill() {
  Surface(
    shape = RoundedCornerShape(50),
    color = SurfaceCard.copy(alpha = 0.78f),
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, BoardBorderGlow.copy(alpha = 0.35f), RoundedCornerShape(50)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Bolt,
        contentDescription = null,
        tint = CandyGoldAccent,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.power_up_hint),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
        color = TextSecondary,
        maxLines = 1,
      )
    }
  }
}
