package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.db.AppMetaDao
import com.habitat.companion.v4.core.data.db.AppMetaEntity
import com.habitat.companion.v4.core.domain.repository.MetaRepository
import kotlinx.coroutines.flow.Flow

class MetaRepositoryImpl(
    private val dao: AppMetaDao,
) : MetaRepository {
    override fun observeValue(key: String): Flow<String?> = dao.observeValue(key)

    override suspend fun setValue(key: String, value: String, updatedAtEpochMs: Long) {
        dao.upsert(AppMetaEntity(key = key, value = value, updatedAtEpochMs = updatedAtEpochMs))
    }
}
