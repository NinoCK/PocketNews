package com.pocketnews.app

import com.pocketnews.app.data.model.NewsLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDefaultsTest {

    @Test fun deviceLanguagesPlusEnglish() {
        assertEquals(listOf(NewsLanguage.DE, NewsLanguage.EN), NewsLanguage.forDevice(listOf("de")).toList())
        assertEquals(
            listOf(NewsLanguage.EL, NewsLanguage.FR, NewsLanguage.EN),
            NewsLanguage.forDevice(listOf("el", "fr")).toList(),
        )
    }

    @Test fun englishDeviceFollowsEnglishOnly() {
        assertEquals(setOf(NewsLanguage.EN), NewsLanguage.forDevice(listOf("en")))
    }

    @Test fun unsupportedLanguagesFallBackToEnglish() {
        assertEquals(setOf(NewsLanguage.EN), NewsLanguage.forDevice(listOf("sw", "th")))
        assertEquals(setOf(NewsLanguage.EN), NewsLanguage.forDevice(emptyList()))
    }

    @Test fun legacyHebrewCode() {
        assertEquals(listOf(NewsLanguage.HE, NewsLanguage.EN), NewsLanguage.forDevice(listOf("iw")).toList())
    }
}
