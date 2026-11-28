package com.pocketnews.app.provider

import org.junit.Assert.assertEquals
import org.junit.Test

class FeedChangeNotifierTest {

    @Test fun restartsBackOffUpToAMinute() {
        assertEquals(
            listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 32_000L, 60_000L, 60_000L),
            (0L..7L).map(::noticeRetryDelayMs),
        )
        assertEquals(60_000L, noticeRetryDelayMs(Long.MAX_VALUE))
        assertEquals(1_000L, noticeRetryDelayMs(-1))
    }
}
