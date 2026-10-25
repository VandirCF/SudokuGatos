package com.vandircavalheiro.sudokugatos.domain.usecase.board

import com.vandircavalheiro.sudokugatos.domain.repository.BoardRepository
import javax.inject.Inject

class GetGamesInFolderUseCase @Inject constructor(
    private val boardRepository: BoardRepository
) {
    operator fun invoke(folderUid: Long) = boardRepository.getAllInFolderList(folderUid)
}