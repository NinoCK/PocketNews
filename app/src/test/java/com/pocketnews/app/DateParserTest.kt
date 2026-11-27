package com.pocketnews.app

import com.pocketnews.app.data.feed.DateParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class DateParserTest {

    private fun iso(s: String) = Instant.parse(s).toEpochMilli()

    @Test fun rfc822Variants() {
        assertEquals(iso("2026-11-27T18:00:40Z"), DateParser.parse("Fri, 27 Nov 2026 18:00:40 GMT"))
        assertEquals(iso("2026-11-27T16:50:20Z"), DateParser.parse("Fri, 27 Nov 2026 19:50:20 +0300"))
        assertEquals(iso("2026-11-27T09:00:00Z"), DateParser.parse("Fri, 27 Nov 2026 04:00:00 EST"))
        assertEquals(iso("2026-11-27T12:32:13Z"), DateParser.parse("Fri, 27 Nov 2026 12:32:13 Z"))
        assertEquals(iso("2026-11-27T09:36:38Z"), DateParser.parse("Fri, 27 Nov 26 14:36:38 +0500"))
        assertEquals(iso("2026-11-27T17:08:00Z"), DateParser.parse("  Fri, 27 Nov 2026 17:08:00 GMT "))
        // Wrong weekday must not break parsing
        assertEquals(iso("2026-11-27T18:00:40Z"), DateParser.parse("Mon, 27 Nov 2026 18:00:40 GMT"))
        assertNotNull(DateParser.parse("27 Nov 2026 18:00 +0100"))
    }

    @Test fun iso8601Variants() {
        assertEquals(iso("2026-11-27T20:11:51Z"), DateParser.parse("2026-11-27T20:11:51Z"))
        assertEquals(iso("2026-11-27T18:46:30Z"), DateParser.parse("2026-11-27T13:46:30-0500"))
        assertEquals(iso("2026-11-27T18:16:59Z"), DateParser.parse("2026-11-27T18:16:59.000Z"))
        assertEquals(iso("2026-11-27T18:41:14Z"), DateParser.parse("2026-11-28T00:11:14+05:30"))
        assertEquals(iso("2026-11-27T18:10:31Z"), DateParser.parse("2026-11-27T18:10:31+00:00"))
        assertEquals(iso("2018-01-03T00:00:00Z"), DateParser.parse("2018-01-03"))
    }

    @Test fun localisedMonths() {
        assertEquals(iso("2026-11-27T18:00:00Z"), DateParser.parse("ven., 27 nov. 2026 18:00:00 +0000"))
        assertEquals(iso("2026-12-01T10:00:00Z"), DateParser.parse("1 déc. 2026 10:00:00 GMT"))
        assertEquals(iso("2026-11-27T18:00:00Z"), DateParser.parse("Παρ, 27 Νοε 2026 18:00:00 +0000"))
    }

    @Test fun garbage() {
        assertNull(DateParser.parse(null))
        assertNull(DateParser.parse(""))
        assertNull(DateParser.parse("yesterday"))
    }
}
