package com.habitat.companion.v4.core.domain.repository

import kotlinx.coroutines.flow.Flow

interface MetaRepository {
    fun observeValue(key: String): Flow<String?>
    suspend fun setValue(key: String, value: String, updatedAtEpochMs: Long)
}
