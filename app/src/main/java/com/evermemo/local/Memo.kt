package com.evermemo.local

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class Memo(
    val id: Long,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long
)

object MemoTimeFormatter {
    private val fmtTime: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val fmtMonthDayTime: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")
    private val fmtFullDate: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun format(millis: Long): String {
        val zone = ZoneId.systemDefault()
        val dt = Instant.ofEpochMilli(millis).atZone(zone)
        val today = LocalDate.now(zone)
        val date = dt.toLocalDate()
        return when {
            date == today -> dt.format(fmtTime)
            date.year == today.year -> dt.format(fmtMonthDayTime)
            else -> dt.format(fmtFullDate)
        }
    }
}
