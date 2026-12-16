package com.tosssms.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tosssms.app.data.model.KeywordMatchMode
import com.tosssms.app.data.model.SenderMatchType

/**
 * SMS 자동 전달 필터 규칙 엔티티.
 */
@Entity(tableName = "forward_rules")
data class ForwardRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val enabled: Boolean = true,
    val targetNumbers: String,
    val senderMatchType: SenderMatchType = SenderMatchType.ALL,
    val senderPattern: String = "",
    val includeKeywords: String = "",
    val keywordMatchMode: KeywordMatchMode = KeywordMatchMode.OR,
    val excludeKeywords: String = "",
    val regexPattern: String = "",
    val ignoreCase: Boolean = true,
    val messageTemplate: String = DEFAULT_TEMPLATE,
    val preventLoop: Boolean = true,
    val incomingSubscriptionId: Int = SUBSCRIPTION_AUTO,
    val subscriptionId: Int = SUBSCRIPTION_AUTO,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val DEFAULT_TEMPLATE = "[SMS전달] 발신: {sender}\n{body}"
        const val SUBSCRIPTION_AUTO = -1
    }
}
