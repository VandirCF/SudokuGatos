package com.vandircavalheiro.sudokugatos.domain.usecase.folder

import com.vandircavalheiro.sudokugatos.data.database.model.Folder
import com.vandircavalheiro.sudokugatos.domain.repository.FolderRepository
import javax.inject.Inject

class DeleteFolderUseCase @Inject constructor(
    private val folderRepository: FolderRepository
) {
    suspend operator fun invoke(folder: Folder) = folderRepository.delete(folder)
}