package com.pocketnews.app.data.feed

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

/**
 * Lenient date parsing for the zoo of formats found in real RSS/Atom feeds:
 * RFC 822 with or without weekday/seconds, 2-digit years, named US/EU zones,
 * ISO 8601 with or without colons in the offset, plain dates, and French/Greek month names.
 */
object DateParser {

    private val zoneReplacements = mapOf(
        "GMT" to "+0000", "UTC" to "+0000", "UT" to "+0000", "Z" to "+0000",
        "EST" to "-0500", "EDT" to "-0400", "CST" to "-0600", "CDT" to "-0500",
        "MST" to "-0700", "MDT" to "-0600", "PST" to "-0800", "PDT" to "-0700",
        "BST" to "+0100", "CET" to "+0100", "CEST" to "+0200", "EET" to "+0200",
        "EEST" to "+0300", "MSK" to "+0300", "IST" to "+0530", "JST" to "+0900",
        "AEST" to "+1000", "AEDT" to "+1100", "HKT" to "+0800", "SGT" to "+0800",
    )

    private val monthAliases = linkedMapOf(
        // French
        "janvier" to "Jan", "janv" to "Jan", "février" to "Feb", "fevrier" to "Feb", "févr" to "Feb",
        "fevr" to "Feb", "mars" to "Mar", "avril" to "Apr", "avr" to "Apr", "mai" to "May",
        "juin" to "Jun", "juillet" to "Jul", "juil" to "Jul", "août" to "Aug", "aout" to "Aug",
        "septembre" to "Sep", "octobre" to "Oct", "novembre" to "Nov", "décembre" to "Dec",
        "decembre" to "Dec", "déc" to "Dec",
        // Greek
        "ιαν" to "Jan", "φεβ" to "Feb", "μαρ" to "Mar", "απρ" to "Apr", "μαΐ" to "May", "μαϊ" to "May",
        "μαι" to "May", "ιουν" to "Jun", "ιουλ" to "Jul", "αυγ" to "Aug", "σεπ" to "Sep",
        "οκτ" to "Oct", "νοε" to "Nov", "νοέ" to "Nov", "δεκ" to "Dec",
        // English oddities
        "sept" to "Sep",
    )

    private fun fmt(pattern: String): DateTimeFormatter =
        DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern).toFormatter(Locale.ENGLISH)

    private val rfcFormats = listOf(
        "d MMM yyyy HH:mm:ss Z",
        "d MMM yyyy HH:mm Z",
        "d MMMM yyyy HH:mm:ss Z",
        "d MMMM yyyy HH:mm Z",
        "d MMM yy HH:mm:ss Z",
        "d MMM yy HH:mm Z",
        "d MMM yyyy HH:mm:ss",
    ).map(::fmt)

    private val isoOffsetNoColon = listOf(
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
        "yyyy-MM-dd'T'HH:mmZ",
        "yyyy-MM-dd HH:mm:ssZ",
        "yyyy-MM-dd HH:mm:ss Z",
    ).map(::fmt)

    private val isoLocal = listOf(
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm",
    ).map(::fmt)

    fun parse(raw: String?): Long? {
        val text = raw?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() } ?: return null
        return if (text.first().isDigit() && text.length >= 10 && text[4] == '-') parseIso(text) else parseRfc(text)
    }

    private fun parseIso(text: String): Long? {
        runCatching { return OffsetDateTime.parse(text).toInstant().toEpochMilli() }
        runCatching { return ZonedDateTime.parse(text).toInstant().toEpochMilli() }
        runCatching { return Instant.parse(text).toEpochMilli() }
        for (f in isoOffsetNoColon) runCatching { return OffsetDateTime.parse(text, f).toInstant().toEpochMilli() }
        for (f in isoLocal) runCatching { return LocalDateTime.parse(text, f).toInstant(ZoneOffset.UTC).toEpochMilli() }
        runCatching { return LocalDate.parse(text.take(10)).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }
        return null
    }

    private fun parseRfc(input: String): Long? {
        // Drop the weekday ("Fri, ", "ven. ", "Παρ, ") — it often disagrees with the date anyway.
        var text = input.replace(Regex("^[^0-9]+"), "")
        if (text.isEmpty()) return null
        // Translate localised month names.
        val parts = text.split(' ').toMutableList()
        if (parts.size >= 2) {
            val month = parts[1].trimEnd('.', ',').lowercase(Locale.ROOT)
            parts[1] = monthAliases.entries.firstOrNull { month.startsWith(it.key) }?.value ?: parts[1].trimEnd('.', ',')
        }
        // Replace named zones with numeric offsets.
        val last = parts.last()
        zoneReplacements[last.uppercase(Locale.ROOT)]?.let { parts[parts.lastIndex] = it }
        if (parts.last().matches(Regex("[+-]\\d{2}:\\d{2}"))) parts[parts.lastIndex] = parts.last().replace(":", "")
        text = parts.joinToString(" ").replace(",", "")
        for (f in rfcFormats) {
            runCatching { return ZonedDateTime.parse(text, f).toInstant().toEpochMilli() }
            runCatching { return LocalDateTime.parse(text, f).toInstant(ZoneOffset.UTC).toEpochMilli() }
        }
        return null
    }
}
