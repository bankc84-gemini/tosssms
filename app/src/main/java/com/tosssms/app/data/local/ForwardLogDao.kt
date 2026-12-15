package com.tosssms.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.tosssms.app.data.model.ForwardStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ForwardLogDao {
    @Query("SELECT * FROM forward_logs ORDER BY receivedAt DESC, id DESC")
    fun observeAllLogs(): Flow<List<ForwardLogEntity>>

    @Query("SELECT * FROM forward_logs WHERE status = :status ORDER BY receivedAt DESC, id DESC")
    fun observeLogsByStatus(status: ForwardStatus): Flow<List<ForwardLogEntity>>

    @Query("SELECT COUNT(*) FROM forward_logs WHERE status = 'FAILED'")
    fun observeTotalFailureCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM forward_logs WHERE status = 'FAILED' AND acknowledgedFailure = 0")
    fun observeUnacknowledgedFailureCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM forward_logs WHERE status = 'SUCCESS' AND receivedAt >= :sinceMillis")
    fun observeSuccessCountSince(sinceMillis: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM forward_logs WHERE status = 'FAILED' AND receivedAt >= :sinceMillis")
    fun observeFailureCountSince(sinceMillis: Long): Flow<Int>

    @Query("SELECT * FROM forward_logs WHERE id = :id")
    suspend fun getLogById(id: Long): ForwardLogEntity?

    @Query("SELECT * FROM forward_logs WHERE status = 'FAILED' ORDER BY receivedAt ASC")
    suspend fun getAllFailedLogs(): List<ForwardLogEntity>

    @Query("SELECT * FROM forward_logs ORDER BY receivedAt DESC")
    suspend fun getAllLogsSnapshot(): List<ForwardLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ForwardLogEntity): Long

    @Update
    suspend fun updateLog(log: ForwardLogEntity)

    @Query("UPDATE forward_logs SET acknowledgedFailure = 1 WHERE status = 'FAILED' AND acknowledgedFailure = 0")
    suspend fun acknowledgeAllFailures()

    @Query("DELETE FROM forward_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM forward_logs WHERE status = :status")
    suspend fun deleteLogsByStatus(status: ForwardStatus)

    @Query("DELETE FROM forward_logs")
    suspend fun deleteAllLogs()

    /**
     * 멀티파트 SMS의 개별 파트 발송 결과를 원자적으로 반영하고 최종 상태(SUCCESS/FAILED)를 반환한다.
     */
    @Transaction
    suspend fun recordPartResult(
        logId: Long,
        succeeded: Boolean,
        errorCode: Int?,
        errorMessage: String?
    ): ForwardLogEntity? {
        val current = getLogById(logId) ?: return null
        val now = System.currentTimeMillis()
        val newSuccess = current.sentPartsSuccess + if (succeeded) 1 else 0
        val newFailed = current.sentPartsFailed + if (succeeded) 0 else 1
        val completedParts = newSuccess + newFailed

        val newStatus = when {
            newFailed > 0 && completedParts >= current.totalParts -> ForwardStatus.FAILED
            newFailed > 0 -> ForwardStatus.FAILED
            completedParts >= current.totalParts -> ForwardStatus.SUCCESS
            else -> ForwardStatus.PENDING
        }

        val resolvedErrorCode = if (!succeeded) errorCode else current.errorCode
        val resolvedErrorMessage = if (!succeeded) errorMessage else current.errorMessage

        val updated = current.copy(
            sentPartsSuccess = newSuccess,
            sentPartsFailed = newFailed,
            status = newStatus,
            errorCode = resolvedErrorCode,
            errorMessage = resolvedErrorMessage,
            updatedAt = now,
            acknowledgedFailure = if (newStatus == ForwardStatus.FAILED) false else current.acknowledgedFailure
        )
        updateLog(updated)
        return updated
    }
}
