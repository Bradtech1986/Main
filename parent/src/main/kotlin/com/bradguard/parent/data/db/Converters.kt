package com.bradguard.parent.data.db

import androidx.room.TypeConverter
import com.bradguard.common.AlertSource
import com.bradguard.common.KeywordCategory
import com.bradguard.common.MessageDirection

class Converters {
    @TypeConverter
    fun fromDirection(value: MessageDirection): String = value.name

    @TypeConverter
    fun toDirection(value: String): MessageDirection = MessageDirection.valueOf(value)

    @TypeConverter
    fun fromCategory(value: KeywordCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): KeywordCategory = KeywordCategory.valueOf(value)

    @TypeConverter
    fun fromSource(value: AlertSource): String = value.name

    @TypeConverter
    fun toSource(value: String): AlertSource = AlertSource.valueOf(value)
}
