package com.vandircavalheiro.sudokugatos.domain.usecase.board

import com.vandircavalheiro.sudokugatos.domain.repository.BoardRepository
import javax.inject.Inject

class GetBoardUseCase @Inject constructor(
    private val boardRepository: BoardRepository
) {
    suspend operator fun invoke(uid: Long) = boardRepository.get(uid)
}