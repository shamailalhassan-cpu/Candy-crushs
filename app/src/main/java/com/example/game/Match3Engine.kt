package com.example.game

import kotlin.math.abs
import kotlin.random.Random

data class SpawnedSpecial(
  val pos: GridPos,
  val type: CandyType,
  val special: SpecialType,
)

data class MatchStepResult(
  val clearedPositions: Set<GridPos>,
  val spawnedSpecials: List<SpawnedSpecial>,
  val beamEffects: List<BeamEffect>,
  val popBursts: List<PopBurst>,
  val powerUpsTriggered: Int,
  val forgedPowerUps: Int,
)

class Match3Engine(private val random: Random = Random.Default) {

  private var nextTileId = 1L
  private var nextEffectId = 1L

  private fun allocateTileId(): Long = nextTileId++
  private fun allocateEffectId(): Long = nextEffectId++

  fun isAdjacent(a: GridPos, b: GridPos): Boolean {
    return abs(a.row - b.row) + abs(a.col - b.col) == 1
  }

  fun createInitialBoard(): Array<Array<CandyTile?>> {
    val types = CandyType.entries
    repeat(50) {
      val board = Array(BOARD_SIZE) { arrayOfNulls<CandyTile>(BOARD_SIZE) }
      for (r in 0 until BOARD_SIZE) {
        for (c in 0 until BOARD_SIZE) {
          val forbidden = mutableSetOf<CandyType>()
          if (c >= 2) {
            val t1 = board[r][c - 1]?.type
            val t2 = board[r][c - 2]?.type
            if (t1 != null && t1 == t2) forbidden.add(t1)
          }
          if (r >= 2) {
            val t1 = board[r - 1][c]?.type
            val t2 = board[r - 2][c]?.type
            if (t1 != null && t1 == t2) forbidden.add(t1)
          }
          val candidates = types.filterNot { it in forbidden }
          val chosen = candidates[random.nextInt(candidates.size)]
          board[r][c] =
            CandyTile(
              id = allocateTileId(),
              type = chosen,
              special = SpecialType.NONE,
              row = r,
              col = c,
              enterFromRow = r - BOARD_SIZE,
            )
        }
      }
      if (hasValidMoves(board)) {
        return board
      }
    }
    return createGuaranteedPlayableBoard()
  }

  private fun createGuaranteedPlayableBoard(): Array<Array<CandyTile?>> {
    val board = Array(BOARD_SIZE) { arrayOfNulls<CandyTile>(BOARD_SIZE) }
    val types = CandyType.entries
    for (r in 0 until BOARD_SIZE) {
      for (c in 0 until BOARD_SIZE) {
        val chosen = types[(r * 2 + c) % types.size]
        board[r][c] =
          CandyTile(
            id = allocateTileId(),
            type = chosen,
            row = r,
            col = c,
            enterFromRow = r - BOARD_SIZE,
          )
      }
    }
    // Guarantee an easy match via swap at (0,0) <-> (0,1)
    board[0][0] = board[0][0]!!.copy(type = CandyType.STRAWBERRY)
    board[0][1] = board[0][1]!!.copy(type = CandyType.LEMON)
    board[0][2] = board[0][2]!!.copy(type = CandyType.STRAWBERRY)
    board[0][3] = board[0][3]!!.copy(type = CandyType.STRAWBERRY)
    return board
  }

  fun copyBoard(board: Array<Array<CandyTile?>>): Array<Array<CandyTile?>> {
    return Array(BOARD_SIZE) { r -> Array(BOARD_SIZE) { c -> board[r][c] } }
  }

  fun swapTiles(
    board: Array<Array<CandyTile?>>,
    a: GridPos,
    b: GridPos,
  ): Array<Array<CandyTile?>> {
    val next = copyBoard(board)
    val tileA = next[a.row][a.col]
    val tileB = next[b.row][b.col]
    next[a.row][a.col] = tileB?.copy(row = a.row, col = a.col, enterFromRow = a.row)
    next[b.row][b.col] = tileA?.copy(row = b.row, col = b.col, enterFromRow = b.row)
    return next
  }

  fun hasAnyMatch(board: Array<Array<CandyTile?>>): Boolean {
    for (r in 0 until BOARD_SIZE) {
      var c = 0
      while (c < BOARD_SIZE) {
        val t = board[r][c]?.type
        if (t != null) {
          var end = c + 1
          while (end < BOARD_SIZE && board[r][end]?.type == t) end++
          if (end - c >= 3) return true
          c = end
        } else {
          c++
        }
      }
    }
    for (c in 0 until BOARD_SIZE) {
      var r = 0
      while (r < BOARD_SIZE) {
        val t = board[r][c]?.type
        if (t != null) {
          var end = r + 1
          while (end < BOARD_SIZE && board[end][c]?.type == t) end++
          if (end - r >= 3) return true
          r = end
        } else {
          r++
        }
      }
    }
    return false
  }

  fun isDoubleSpecialSwap(board: Array<Array<CandyTile?>>, a: GridPos, b: GridPos): Boolean {
    val tileA = board[a.row][a.col] ?: return false
    val tileB = board[b.row][b.col] ?: return false
    return tileA.special != SpecialType.NONE && tileB.special != SpecialType.NONE
  }

  fun resolveDoubleSpecialSwap(
    board: Array<Array<CandyTile?>>,
    a: GridPos,
    b: GridPos,
  ): MatchStepResult {
    val seeds = setOf(a, b)
    return expandSpecialsAndBuildResult(
      board = board,
      matchedCells = seeds,
      spawnedSpecials = emptyList(),
    )
  }

  fun resolveMatches(
    board: Array<Array<CandyTile?>>,
    preferredSwapPositions: Set<GridPos> = emptySet(),
  ): MatchStepResult? {
    val horizontalRuns = mutableListOf<List<GridPos>>()
    val verticalRuns = mutableListOf<List<GridPos>>()

    for (r in 0 until BOARD_SIZE) {
      var c = 0
      while (c < BOARD_SIZE) {
        val type = board[r][c]?.type
        if (type == null) {
          c++
          continue
        }
        var end = c + 1
        while (end < BOARD_SIZE && board[r][end]?.type == type) end++
        if (end - c >= 3) {
          horizontalRuns.add((c until end).map { GridPos(r, it) })
        }
        c = end
      }
    }

    for (c in 0 until BOARD_SIZE) {
      var r = 0
      while (r < BOARD_SIZE) {
        val type = board[r][c]?.type
        if (type == null) {
          r++
          continue
        }
        var end = r + 1
        while (end < BOARD_SIZE && board[end][c]?.type == type) end++
        if (end - r >= 3) {
          verticalRuns.add((r until end).map { GridPos(it, c) })
        }
        r = end
      }
    }

    if (horizontalRuns.isEmpty() && verticalRuns.isEmpty()) {
      return null
    }

    // Group connected runs of the same CandyType to detect L/T intersections and 4/5+ matches
    val cellToHorizLen = mutableMapOf<GridPos, Int>()
    val cellToVertLen = mutableMapOf<GridPos, Int>()
    val allMatched = linkedSetOf<GridPos>()

    for (run in horizontalRuns) {
      for (pos in run) {
        cellToHorizLen[pos] = maxOf(cellToHorizLen[pos] ?: 0, run.size)
        allMatched.add(pos)
      }
    }
    for (run in verticalRuns) {
      for (pos in run) {
        cellToVertLen[pos] = maxOf(cellToVertLen[pos] ?: 0, run.size)
        allMatched.add(pos)
      }
    }

    val visited = mutableSetOf<GridPos>()
    val spawnedSpecials = mutableListOf<SpawnedSpecial>()

    for (start in allMatched) {
      if (start in visited) continue
      val clusterType = board[start.row][start.col]?.type ?: continue
      val cluster = mutableListOf<GridPos>()
      val queue = ArrayDeque<GridPos>()
      queue.add(start)
      visited.add(start)

      while (queue.isNotEmpty()) {
        val cur = queue.removeFirst()
        cluster.add(cur)
        val neighbors =
          listOf(
            GridPos(cur.row - 1, cur.col),
            GridPos(cur.row + 1, cur.col),
            GridPos(cur.row, cur.col - 1),
            GridPos(cur.row, cur.col + 1),
          )
        for (n in neighbors) {
          if (n in allMatched && n !in visited && board[n.row][n.col]?.type == clusterType) {
            visited.add(n)
            queue.add(n)
          }
        }
      }

      val maxH = cluster.maxOf { cellToHorizLen[it] ?: 0 }
      val maxV = cluster.maxOf { cellToVertLen[it] ?: 0 }

      val specialToSpawn: SpecialType? =
        when {
          maxH >= 5 || maxV >= 5 || (maxH >= 3 && maxV >= 3) -> SpecialType.CROSS_BLASTER
          maxH == 4 -> SpecialType.COLUMN_BLASTER
          maxV == 4 -> SpecialType.ROW_BLASTER
          else -> null
        }

      if (specialToSpawn != null) {
        val spawnPos =
          cluster.firstOrNull { it in preferredSwapPositions }
            ?: cluster.firstOrNull {
              (cellToHorizLen[it] ?: 0) >= 3 && (cellToVertLen[it] ?: 0) >= 3
            }
            ?: cluster[cluster.size / 2]

        spawnedSpecials.add(
          SpawnedSpecial(pos = spawnPos, type = clusterType, special = specialToSpawn)
        )
      }
    }

    return expandSpecialsAndBuildResult(
      board = board,
      matchedCells = allMatched,
      spawnedSpecials = spawnedSpecials,
    )
  }

  private fun expandSpecialsAndBuildResult(
    board: Array<Array<CandyTile?>>,
    matchedCells: Set<GridPos>,
    spawnedSpecials: List<SpawnedSpecial>,
  ): MatchStepResult {
    val cleared = linkedSetOf<GridPos>()
    val triggeredSpecials = mutableSetOf<GridPos>()
    val inspectionQueue = ArrayDeque<GridPos>()
    val beams = mutableListOf<BeamEffect>()

    fun enqueueIfNeeded(pos: GridPos) {
      if (pos.row !in 0 until BOARD_SIZE || pos.col !in 0 until BOARD_SIZE) return
      if (board[pos.row][pos.col] == null) return
      if (cleared.add(pos)) {
        inspectionQueue.add(pos)
      }
    }

    for (pos in matchedCells) {
      enqueueIfNeeded(pos)
    }

    while (inspectionQueue.isNotEmpty()) {
      val pos = inspectionQueue.removeFirst()
      val tile = board[pos.row][pos.col] ?: continue
      if (tile.special != SpecialType.NONE && pos !in triggeredSpecials) {
        triggeredSpecials.add(pos)
        when (tile.special) {
          SpecialType.ROW_BLASTER -> {
            beams.add(
              BeamEffect(
                id = allocateEffectId(),
                row = pos.row,
                col = null,
                candyType = tile.type,
              )
            )
            for (c in 0 until BOARD_SIZE) {
              enqueueIfNeeded(GridPos(pos.row, c))
            }
          }
          SpecialType.COLUMN_BLASTER -> {
            beams.add(
              BeamEffect(
                id = allocateEffectId(),
                row = null,
                col = pos.col,
                candyType = tile.type,
              )
            )
            for (r in 0 until BOARD_SIZE) {
              enqueueIfNeeded(GridPos(r, pos.col))
            }
          }
          SpecialType.CROSS_BLASTER -> {
            beams.add(
              BeamEffect(
                id = allocateEffectId(),
                row = pos.row,
                col = null,
                candyType = tile.type,
              )
            )
            beams.add(
              BeamEffect(
                id = allocateEffectId(),
                row = null,
                col = pos.col,
                candyType = tile.type,
              )
            )
            for (c in 0 until BOARD_SIZE) {
              enqueueIfNeeded(GridPos(pos.row, c))
            }
            for (r in 0 until BOARD_SIZE) {
              enqueueIfNeeded(GridPos(r, pos.col))
            }
          }
          SpecialType.NONE -> Unit
        }
      }
    }

    val protectedSpawnPositions = spawnedSpecials.map { it.pos }.toSet()
    val finalCleared = cleared - protectedSpawnPositions

    val bursts =
      finalCleared.mapNotNull { pos ->
        val tile = board[pos.row][pos.col] ?: return@mapNotNull null
        PopBurst(
          id = allocateEffectId(),
          row = pos.row,
          col = pos.col,
          candyType = tile.type,
          isPowerUp = pos in triggeredSpecials,
        )
      }

    return MatchStepResult(
      clearedPositions = finalCleared,
      spawnedSpecials = spawnedSpecials,
      beamEffects = beams,
      popBursts = bursts,
      powerUpsTriggered = triggeredSpecials.size,
      forgedPowerUps = spawnedSpecials.size,
    )
  }

  fun applyStepAndCollapse(
    board: Array<Array<CandyTile?>>,
    stepResult: MatchStepResult,
  ): Array<Array<CandyTile?>> {
    val working = copyBoard(board)

    for (pos in stepResult.clearedPositions) {
      working[pos.row][pos.col] = null
    }

    for (spawn in stepResult.spawnedSpecials) {
      working[spawn.pos.row][spawn.pos.col] =
        CandyTile(
          id = allocateTileId(),
          type = spawn.type,
          special = spawn.special,
          row = spawn.pos.row,
          col = spawn.pos.col,
          enterFromRow = spawn.pos.row,
        )
    }

    val collapsed = Array(BOARD_SIZE) { arrayOfNulls<CandyTile>(BOARD_SIZE) }
    val types = CandyType.entries

    for (c in 0 until BOARD_SIZE) {
      var writeRow = BOARD_SIZE - 1
      for (r in BOARD_SIZE - 1 downTo 0) {
        val existing = working[r][c]
        if (existing != null) {
          collapsed[writeRow][c] = existing.copy(row = writeRow, col = c, enterFromRow = r)
          writeRow--
        }
      }
      val missingCount = writeRow + 1
      for (r in writeRow downTo 0) {
        val newType = types[random.nextInt(types.size)]
        collapsed[r][c] =
          CandyTile(
            id = allocateTileId(),
            type = newType,
            special = SpecialType.NONE,
            row = r,
            col = c,
            enterFromRow = r - missingCount,
          )
      }
    }

    return collapsed
  }

  fun hasValidMoves(board: Array<Array<CandyTile?>>): Boolean {
    for (r in 0 until BOARD_SIZE) {
      for (c in 0 until BOARD_SIZE) {
        val pos = GridPos(r, c)
        if (c + 1 < BOARD_SIZE) {
          val right = GridPos(r, c + 1)
          if (isDoubleSpecialSwap(board, pos, right)) return true
          val swapped = swapTiles(board, pos, right)
          if (hasAnyMatch(swapped)) return true
        }
        if (r + 1 < BOARD_SIZE) {
          val down = GridPos(r + 1, c)
          if (isDoubleSpecialSwap(board, pos, down)) return true
          val swapped = swapTiles(board, pos, down)
          if (hasAnyMatch(swapped)) return true
        }
      }
    }
    return false
  }

  fun reshufflePreservingSpecials(board: Array<Array<CandyTile?>>): Array<Array<CandyTile?>> {
    val specials = mutableListOf<Pair<CandyType, SpecialType>>()
    for (r in 0 until BOARD_SIZE) {
      for (c in 0 until BOARD_SIZE) {
        val tile = board[r][c]
        if (tile != null && tile.special != SpecialType.NONE) {
          specials.add(tile.type to tile.special)
        }
      }
    }
    val fresh = createInitialBoard()
    val positions =
      (0 until BOARD_SIZE).flatMap { r -> (0 until BOARD_SIZE).map { c -> GridPos(r, c) } }
        .shuffled(random)
    for ((idx, pair) in specials.withIndex()) {
      if (idx >= positions.size) break
      val p = positions[idx]
      fresh[p.row][p.col] =
        fresh[p.row][p.col]!!.copy(type = pair.first, special = pair.second)
    }
    return if (!hasAnyMatch(fresh) && hasValidMoves(fresh)) {
      fresh
    } else {
      createInitialBoard()
    }
  }
}
