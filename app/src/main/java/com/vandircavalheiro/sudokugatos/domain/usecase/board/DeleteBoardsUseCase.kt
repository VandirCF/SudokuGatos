package com.vandircavalheiro.sudokugatos.domain.usecase.board

import com.vandircavalheiro.sudokugatos.data.database.model.SudokuBoard
import com.vandircavalheiro.sudokugatos.domain.repository.BoardRepository
import javax.inject.Inject

class DeleteBoardsUseCase @Inject constructor(
    private val boardRepository: BoardRepository
) {
    suspend operator fun invoke(boards: List<SudokuBoard>) = boardRepository.delete(boards)
}