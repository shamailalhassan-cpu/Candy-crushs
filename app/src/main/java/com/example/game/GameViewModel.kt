package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundSynthesizer
import com.example.data.HighScoreStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameUiState(
  val tiles: List<CandyTile> = emptyList(),
  val selectedPos: GridPos? = null,
  val score: Int = 0,
  val bestScore: Int = 0,
  val isNewRecord: Boolean = false,
  val movesLeft: Int = INITIAL_MOVES,
  val currentCombo: Int = 0,
  val maxCombo: Int = 0,
  val powerUpsTriggered: Int = 0,
  val isAnimating: Boolean = false,
  val isShuffling: Boolean = false,
  val isMuted: Boolean = false,
  val isGameOver: Boolean = false,
  val activeBeams: List<BeamEffect> = emptyList(),
  val popBursts: List<PopBurst> = emptyList(),
  val floatingCallout: FloatingCallout? = null,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

  private val engine = Match3Engine()
  private val sound = SoundSynthesizer()
  private val highScoreStore = HighScoreStore(application.applicationContext)

  private var board: Array<Array<CandyTile?>> = engine.createInitialBoard()
  private var activeTurnJob: Job? = null
  private var calloutIdCounter = 1L

  private val _uiState = MutableStateFlow(GameUiState(tiles = board.flattenTiles()))
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      highScoreStore.bestScoreFlow.collect { storedBest ->
        _uiState.update { current ->
          current.copy(bestScore = maxOf(current.bestScore, storedBest))
        }
      }
    }
    viewModelScope.launch {
      highScoreStore.isMutedFlow.collect { muted ->
        sound.isMuted = muted
        _uiState.update { it.copy(isMuted = muted) }
      }
    }
  }

  fun onCellTapped(pos: GridPos) {
    val state = _uiState.value
    if (state.isAnimating || state.isGameOver || state.isShuffling) return
    if (pos.row !in 0 until BOARD_SIZE || pos.col !in 0 until BOARD_SIZE) return

    val currentlySelected = state.selectedPos
    when {
      currentlySelected == null -> {
        _uiState.update { it.copy(selectedPos = pos) }
      }
      currentlySelected == pos -> {
        _uiState.update { it.copy(selectedPos = null) }
      }
      engine.isAdjacent(currentlySelected, pos) -> {
        _uiState.update { it.copy(selectedPos = null) }
        attemptSwap(currentlySelected, pos)
      }
      else -> {
        _uiState.update { it.copy(selectedPos = pos) }
      }
    }
  }

  fun onCellSwiped(from: GridPos, to: GridPos) {
    val state = _uiState.value
    if (state.isAnimating || state.isGameOver || state.isShuffling) return
    if (from.row !in 0 until BOARD_SIZE || from.col !in 0 until BOARD_SIZE) return
    if (to.row !in 0 until BOARD_SIZE || to.col !in 0 until BOARD_SIZE) return
    if (!engine.isAdjacent(from, to)) return

    _uiState.update { it.copy(selectedPos = null) }
    attemptSwap(from, to)
  }

  fun toggleMute() {
    val nextMuted = !_uiState.value.isMuted
    sound.isMuted = nextMuted
    _uiState.update { it.copy(isMuted = nextMuted) }
    viewModelScope.launch { highScoreStore.setMuted(nextMuted) }
  }

  fun restartGame() {
    activeTurnJob?.cancel()
    board = engine.createInitialBoard()
    _uiState.update { current ->
      GameUiState(
        tiles = board.flattenTiles(),
        bestScore = current.bestScore,
        isMuted = current.isMuted,
      )
    }
  }

  private fun attemptSwap(a: GridPos, b: GridPos) {
    activeTurnJob?.cancel()
    activeTurnJob =
      viewModelScope.launch {
        _uiState.update { it.copy(isAnimating = true, selectedPos = null) }

        val swappedBoard = engine.swapTiles(board, a, b)
        board = swappedBoard
        sound.playSwap()
        _uiState.update { it.copy(tiles = board.flattenTiles()) }
        delay(175L)

        val doubleSpecial = engine.isDoubleSpecialSwap(board, a, b)
        val initialStep =
          if (doubleSpecial) {
            engine.resolveDoubleSpecialSwap(board, a, b)
          } else {
            engine.resolveMatches(board, preferredSwapPositions = setOf(a, b))
          }

        if (initialStep == null) {
          sound.playInvalidSwap()
          board = engine.swapTiles(board, a, b)
          _uiState.update { it.copy(tiles = board.flattenTiles()) }
          delay(175L)
          _uiState.update { it.copy(isAnimating = false) }
          return@launch
        }

        val updatedMoves = (_uiState.value.movesLeft - 1).coerceAtLeast(0)
        _uiState.update { it.copy(movesLeft = updatedMoves) }

        var combo = 1
        var step: MatchStepResult? = initialStep

        while (step != null) {
          sound.playMatch(combo)
          if (step.beamEffects.isNotEmpty()) {
            sound.playBlasterBeam()
          } else if (step.forgedPowerUps > 0) {
            sound.playPowerUpSpawn()
          }

          val stepPoints =
            (step.clearedPositions.size * 30 +
              step.forgedPowerUps * 60 +
              step.powerUpsTriggered * 90) * combo

          val newScore = _uiState.value.score + stepPoints
          val isRecord = newScore > _uiState.value.bestScore
          val newBest = maxOf(newScore, _uiState.value.bestScore)
          val callout = buildCallout(combo, stepPoints, step)

          // Show cleared burst + laser beams + newly spawned special candies immediately
          val previewBoard = engine.copyBoard(board)
          for (pos in step.clearedPositions) {
            previewBoard[pos.row][pos.col] = null
          }
          for (spawn in step.spawnedSpecials) {
            val existingId = previewBoard[spawn.pos.row][spawn.pos.col]?.id ?: System.nanoTime()
            previewBoard[spawn.pos.row][spawn.pos.col] =
              CandyTile(
                id = existingId,
                type = spawn.type,
                special = spawn.special,
                row = spawn.pos.row,
                col = spawn.pos.col,
              )
          }

          _uiState.update { current ->
            current.copy(
              tiles = previewBoard.flattenTiles(),
              score = newScore,
              bestScore = newBest,
              isNewRecord = current.isNewRecord || (isRecord && current.bestScore > 0),
              currentCombo = combo,
              maxCombo = maxOf(current.maxCombo, combo),
              powerUpsTriggered = current.powerUpsTriggered + step.powerUpsTriggered,
              activeBeams = step.beamEffects,
              popBursts = step.popBursts,
              floatingCallout = callout,
            )
          }

          delay(if (step.beamEffects.isNotEmpty()) 310L else 200L)

          board = engine.applyStepAndCollapse(board, step)
          _uiState.update {
            it.copy(
              tiles = board.flattenTiles(),
              activeBeams = emptyList(),
              popBursts = emptyList(),
            )
          }
          delay(270L)

          combo++
          step = engine.resolveMatches(board)
        }

        if (updatedMoves > 0 && !engine.hasValidMoves(board)) {
          _uiState.update { it.copy(isShuffling = true) }
          delay(550L)
          board = engine.reshufflePreservingSpecials(board)
          _uiState.update { it.copy(tiles = board.flattenTiles(), isShuffling = false) }
          delay(280L)
        }

        val finalState = _uiState.value
        val gameOver = finalState.movesLeft <= 0
        if (gameOver) {
          highScoreStore.saveBestScore(finalState.score)
          sound.playGameOver(finalState.isNewRecord)
        }

        _uiState.update {
          it.copy(
            isAnimating = false,
            currentCombo = 0,
            isGameOver = gameOver,
            floatingCallout = if (gameOver) null else it.floatingCallout,
          )
        }
      }
  }

  private fun buildCallout(combo: Int, points: Int, step: MatchStepResult): FloatingCallout {
    val label =
      when {
        step.powerUpsTriggered >= 2 -> "MEGA BLAST!"
        step.powerUpsTriggered == 1 -> "LINE BLASTER!"
        step.forgedPowerUps > 0 -> "POWER CANDY!"
        combo >= 4 -> "${combo}x SUGAR RUSH!"
        combo == 3 -> "3x DELICIOUS!"
        combo == 2 -> "2x SWEET!"
        else -> "+$points"
      }
    val sub = if (label.startsWith("+")) null else "+$points pts"
    return FloatingCallout(
      id = calloutIdCounter++,
      title = label,
      subtitle = sub,
      combo = combo,
    )
  }

  override fun onCleared() {
    super.onCleared()
    sound.release()
  }
}

private fun Array<Array<CandyTile?>>.flattenTiles(): List<CandyTile> {
  val list = ArrayList<CandyTile>(BOARD_SIZE * BOARD_SIZE)
  for (r in 0 until BOARD_SIZE) {
    for (c in 0 until BOARD_SIZE) {
      this[r][c]?.let { list.add(it) }
    }
  }
  return list
}
