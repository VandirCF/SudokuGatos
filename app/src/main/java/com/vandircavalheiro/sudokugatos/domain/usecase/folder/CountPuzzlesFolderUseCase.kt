package com.vandircavalheiro.sudokugatos.domain.usecase.folder

import com.vandircavalheiro.sudokugatos.domain.repository.FolderRepository
import javax.inject.Inject

class CountPuzzlesFolderUseCase @Inject constructor(
    private val folderRepository: FolderRepository
) {
    operator fun invoke(uid: Long) = folderRepository.countPuzzlesFolder(uid)
}