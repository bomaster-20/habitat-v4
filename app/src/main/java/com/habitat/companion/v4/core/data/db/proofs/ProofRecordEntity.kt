package com.habitat.companion.v4.core.data.db.proofs

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.proof.ProofTier

@Entity(tableName = "proof_records")
data class ProofRecordEntity(
    @PrimaryKey val id: String,
    val taskTitle: String,
    val tier: String,
    val status: String,
    val category: String,
    val tagsCsv: String,
    val verdictNote: String,
    val awardedMinutes: Int,
    val photoPath: String,
    val errorMessage: String? = null,
    val createdAtEpochMs: Long,
    val gradedAtEpochMs: Long? = null,
) {
    fun toDomain(): ProofRecord = ProofRecord(
        id = id,
        taskTitle = taskTitle,
        tier = ProofTier.entries.firstOrNull { it.name == tier } ?: ProofTier.QUICK,
        status = ProofStatus.entries.firstOrNull { it.name == status } ?: ProofStatus.PENDING_RETRY,
        category = category,
        tags = tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        verdictNote = verdictNote,
        awardedMinutes = awardedMinutes,
        photoPath = photoPath,
        errorMessage = errorMessage,
        createdAtEpochMs = createdAtEpochMs,
        gradedAtEpochMs = gradedAtEpochMs,
    )

    companion object {
        fun fromDomain(record: ProofRecord): ProofRecordEntity = ProofRecordEntity(
            id = record.id,
            taskTitle = record.taskTitle,
            tier = record.tier.name,
            status = record.status.name,
            category = record.category,
            tagsCsv = record.tags.joinToString(","),
            verdictNote = record.verdictNote,
            awardedMinutes = record.awardedMinutes,
            photoPath = record.photoPath,
            errorMessage = record.errorMessage,
            createdAtEpochMs = record.createdAtEpochMs,
            gradedAtEpochMs = record.gradedAtEpochMs,
        )
    }
}
