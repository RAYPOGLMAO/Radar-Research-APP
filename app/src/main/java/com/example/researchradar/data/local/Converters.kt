package com.example.researchradar.data.local

import androidx.room.TypeConverter
import com.example.researchradar.domain.model.PaperSource

class Converters {
    @TypeConverter fun fromEpochMillis(v: Long?): java.time.Instant? =
        v?.let { java.time.Instant.ofEpochMilli(it) }
    @TypeConverter fun toEpochMillis(v: java.time.Instant?): Long? = v?.toEpochMilli()
    @TypeConverter fun fromLocalDate(v: String?): java.time.LocalDate? =
        v?.let { java.time.LocalDate.parse(it) }
    @TypeConverter fun toLocalDate(v: java.time.LocalDate?): String? = v?.toString()
    @TypeConverter fun fromSource(v: String?): PaperSource? =
        v?.let { runCatching { PaperSource.valueOf(it) }.getOrNull() }
    @TypeConverter fun toSource(v: PaperSource?): String? = v?.name
}
