package com.example.game

const val BOARD_SIZE = 8
const val INITIAL_MOVES = 25

enum class CandyType {
  STRAWBERRY,
  LEMON,
  MINT,
  BLUEBERRY,
  TANGERINE,
  GRAPE,
}

enum class SpecialType {
  NONE,
  ROW_BLASTER,
  COLUMN_BLASTER,
  CROSS_BLASTER,
}

data class GridPos(val row: Int, val col: Int)

data class CandyTile(
  val id: Long,
  val type: CandyType,
  val special: SpecialType = SpecialType.NONE,
  val row: Int,
  val col: Int,
  val enterFromRow: Int = row,
)

data class BeamEffect(
  val id: Long,
  val row: Int?,
  val col: Int?,
  val candyType: CandyType,
)

data class PopBurst(
  val id: Long,
  val row: Int,
  val col: Int,
  val candyType: CandyType,
  val isPowerUp: Boolean = false,
)

data class FloatingCallout(
  val id: Long,
  val title: String,
  val subtitle: String? = null,
  val combo: Int = 1,
)
