package com.vandircavalheiro.sudokugatos.domain.usecase.folder

import com.vandircavalheiro.sudokugatos.data.database.model.Folder
import com.vandircavalheiro.sudokugatos.domain.repository.FolderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetFoldersUseCase @Inject constructor(
    private val folderRepository: FolderRepository
) {
    operator fun invoke(): Flow<List<Folder>> = folderRepository.getAll()
}