package com.mh.surprisebox.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateTimeFormatterHelper {
    private val arabicLocale: Locale = Locale.forLanguageTag("ar")

    fun formatHistoryTimestamp(epochMillis: Long): String {
        val formatter = SimpleDateFormat("d MMMM yyyy • hh:mm a", arabicLocale)
        return formatter.format(Date(epochMillis))
    }
}
