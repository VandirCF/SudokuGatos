package com.vandircavalheiro.sudokugatos.ui.game

data class GameScreenNavArgs(
    val gameUid: Long,
    val playedBefore: Boolean = false
)
