package com.tosssms.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ForwardRuleDao {
    @Query("SELECT * FROM forward_rules ORDER BY enabled DESC, updatedAt DESC")
    fun observeAllRules(): Flow<List<ForwardRuleEntity>>

    @Query("SELECT * FROM forward_rules WHERE enabled = 1 ORDER BY id ASC")
    suspend fun getEnabledRules(): List<ForwardRuleEntity>

    @Query("SELECT * FROM forward_rules WHERE id = :id")
    suspend fun getRuleById(id: Long): ForwardRuleEntity?

    @Query("SELECT COUNT(*) FROM forward_rules WHERE enabled = 1")
    fun observeEnabledRuleCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: ForwardRuleEntity): Long

    @Update
    suspend fun updateRule(rule: ForwardRuleEntity)

    @Query("UPDATE forward_rules SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteRule(rule: ForwardRuleEntity)
}
