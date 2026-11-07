package com.kmp.written.data.database

import androidx.room3.ColumnTypeConverter
import com.kmp.written.domain.models.BookFormat
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

object RoomTypeConverters {

    @ColumnTypeConverter
    fun fromInstant(instant: Instant?): Long? = instant?.toEpochMilliseconds()

    @ColumnTypeConverter
    fun toInstant(epochMs: Long?): Instant? = epochMs?.let { Instant.fromEpochMilliseconds(it) }

    @ColumnTypeConverter
    fun fromDuration(duration: Duration?): Long? = duration?.inWholeMilliseconds

    @ColumnTypeConverter
    fun toDuration(ms: Long?): Duration? = ms?.milliseconds

    @ColumnTypeConverter
    fun fromBookFormat(format: BookFormat?): String? = format?.value

    @ColumnTypeConverter
    fun toBookFormat(value: String?): BookFormat? = value?.let { valStr ->
        BookFormat.entries.find { it.value == valStr } ?: BookFormat.EPUB
    }
}