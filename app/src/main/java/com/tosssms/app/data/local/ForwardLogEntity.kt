package com.tosssms.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tosssms.app.data.model.ForwardStatus

/**
 * SMS 전달 내역 및 실패 추적 로그 엔티티.
 */
@Entity(
    tableName = "forward_logs",
    indices = [
        Index(value = ["status"]),
        Index(value = ["receivedAt"]),
        Index(value = ["acknowledgedFailure"])
    ]
)
data class ForwardLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ruleId: Long?,
    val ruleName: String,
    val senderNumber: String,
    val targetNumber: String,
    val originalMessage: String,
    val forwardedMessage: String,
    val status: ForwardStatus = ForwardStatus.PENDING,
    val errorCode: Int? = null,
    val errorMessage: String? = null,
    val subscriptionId: Int = ForwardRuleEntity.SUBSCRIPTION_AUTO,
    val totalParts: Int = 1,
    val sentPartsSuccess: Int = 0,
    val sentPartsFailed: Int = 0,
    val retryCount: Int = 0,
    val receivedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val acknowledgedFailure: Boolean = false
)
