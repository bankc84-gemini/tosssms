package com.tosssms.app.data.local

import androidx.room.TypeConverter
import com.tosssms.app.data.model.ForwardStatus
import com.tosssms.app.data.model.KeywordMatchMode
import com.tosssms.app.data.model.SenderMatchType

class Converters {
    @TypeConverter
    fun fromSenderMatchType(value: SenderMatchType): String = value.name

    @TypeConverter
    fun toSenderMatchType(value: String): SenderMatchType =
        runCatching { SenderMatchType.valueOf(value) }.getOrDefault(SenderMatchType.ALL)

    @TypeConverter
    fun fromKeywordMatchMode(value: KeywordMatchMode): String = value.name

    @TypeConverter
    fun toKeywordMatchMode(value: String): KeywordMatchMode =
        runCatching { KeywordMatchMode.valueOf(value) }.getOrDefault(KeywordMatchMode.OR)

    @TypeConverter
    fun fromForwardStatus(value: ForwardStatus): String = value.name

    @TypeConverter
    fun toForwardStatus(value: String): ForwardStatus =
        runCatching { ForwardStatus.valueOf(value) }.getOrDefault(ForwardStatus.PENDING)
}
