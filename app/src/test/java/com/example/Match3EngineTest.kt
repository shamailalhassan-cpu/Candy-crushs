package com.example

import com.example.game.BOARD_SIZE
import com.example.game.CandyTile
import com.example.game.CandyType
import com.example.game.GridPos
import com.example.game.Match3Engine
import com.example.game.SpecialType
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Match3EngineTest {

  private fun noMatchBoard(): Array<Array<CandyTile?>> {
    // 2x2 repeating block of 4 distinct types guarantees zero horizontal or vertical 3-matches
    val block =
      arrayOf(
        arrayOf(CandyType.MINT, CandyType.BLUEBERRY, CandyType.TANGERINE, CandyType.GRAPE),
        arrayOf(CandyType.TANGERINE, CandyType.GRAPE, CandyType.MINT, CandyType.BLUEBERRY),
      )
    var id = 1L
    return Array(BOARD_SIZE) { r ->
      Array(BOARD_SIZE) { c ->
        CandyTile(
          id = id++,
          type = block[r % 2][c % 4],
          special = SpecialType.NONE,
          row = r,
          col = c,
        )
      }
    }
  }

  @Test
  fun initialBoard_hasNoPreMatches_andHasValidMoves() {
    val engine = Match3Engine(Random(42))
    val board = engine.createInitialBoard()
    for (r in 0 until BOARD_SIZE) {
      for (c in 0 until BOARD_SIZE) {
        assertNotNull(board[r][c])
      }
    }
    assertFalse(engine.hasAnyMatch(board))
    assertTrue(engine.hasValidMoves(board))
  }

  @Test
  fun horizontalFourMatch_spawnsColumnBlaster_atPreferredSwapPos() {
    val engine = Match3Engine(Random(1))
    val board = noMatchBoard()
    for (c in 1..4) {
      board[3][c] = board[3][c]!!.copy(type = CandyType.STRAWBERRY)
    }

    val result = engine.resolveMatches(board, preferredSwapPositions = setOf(GridPos(3, 2)))
    assertNotNull(result)
    assertEquals(1, result!!.spawnedSpecials.size)
    val spawned = result.spawnedSpecials.first()
    assertEquals(GridPos(3, 2), spawned.pos)
    assertEquals(SpecialType.COLUMN_BLASTER, spawned.special)
    assertFalse(GridPos(3, 2) in result.clearedPositions)
    assertEquals(3, result.clearedPositions.size)
  }

  @Test
  fun verticalFourMatch_spawnsRowBlaster() {
    val engine = Match3Engine(Random(2))
    val board = noMatchBoard()
    for (r in 2..5) {
      board[r][5] = board[r][5]!!.copy(type = CandyType.LEMON)
    }

    val result = engine.resolveMatches(board, preferredSwapPositions = setOf(GridPos(4, 5)))
    assertNotNull(result)
    assertEquals(1, result!!.spawnedSpecials.size)
    assertEquals(SpecialType.ROW_BLASTER, result.spawnedSpecials.first().special)
    assertEquals(GridPos(4, 5), result.spawnedSpecials.first().pos)
  }

  @Test
  fun fiveMatch_spawnsCrossBlaster() {
    val engine = Match3Engine(Random(5))
    val board = noMatchBoard()
    for (c in 1..5) {
      board[4][c] = board[4][c]!!.copy(type = CandyType.STRAWBERRY)
    }

    val result = engine.resolveMatches(board, preferredSwapPositions = setOf(GridPos(4, 3)))
    assertNotNull(result)
    assertEquals(1, result!!.spawnedSpecials.size)
    assertEquals(SpecialType.CROSS_BLASTER, result.spawnedSpecials.first().special)
    assertEquals(GridPos(4, 3), result.spawnedSpecials.first().pos)
  }

  @Test
  fun triggeringRowBlaster_clearsEntireRow_andChainsIntoColumnBlaster() {
    val engine = Match3Engine(Random(3))
    val board = noMatchBoard()
    board[2][1] = board[2][1]!!.copy(type = CandyType.STRAWBERRY, special = SpecialType.ROW_BLASTER)
    board[2][2] = board[2][2]!!.copy(type = CandyType.STRAWBERRY)
    board[2][3] = board[2][3]!!.copy(type = CandyType.STRAWBERRY)
    board[2][6] = board[2][6]!!.copy(type = CandyType.LEMON, special = SpecialType.COLUMN_BLASTER)

    val result = engine.resolveMatches(board)
    assertNotNull(result)
    // Entire row 2 (8 cells) + entire col 6 (8 cells) - 1 overlap = 15 cells
    assertEquals(15, result!!.clearedPositions.size)
    assertEquals(2, result.powerUpsTriggered)
    assertEquals(2, result.beamEffects.size)
    for (c in 0 until BOARD_SIZE) {
      assertTrue(GridPos(2, c) in result.clearedPositions)
    }
    for (r in 0 until BOARD_SIZE) {
      assertTrue(GridPos(r, 6) in result.clearedPositions)
    }
  }

  @Test
  fun collapseAndRefill_dropsExistingTilesAndFillsAll64Cells() {
    val engine = Match3Engine(Random(4))
    val board = noMatchBoard()
    board[5][0] = board[5][0]!!.copy(type = CandyType.STRAWBERRY)
    board[6][0] = board[6][0]!!.copy(type = CandyType.STRAWBERRY)
    board[7][0] = board[7][0]!!.copy(type = CandyType.STRAWBERRY)
    val topTileId = board[0][0]!!.id

    val result = engine.resolveMatches(board)!!
    val collapsed = engine.applyStepAndCollapse(board, result)

    assertEquals(topTileId, collapsed[3][0]!!.id)
    for (r in 0 until BOARD_SIZE) {
      for (c in 0 until BOARD_SIZE) {
        assertNotNull(collapsed[r][c])
      }
    }
  }
}
