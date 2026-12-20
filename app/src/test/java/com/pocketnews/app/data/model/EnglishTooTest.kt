package com.pocketnews.app.data.model

import com.pocketnews.app.data.model.Category.ANDROID
import com.pocketnews.app.data.model.Category.DIY
import com.pocketnews.app.data.model.Category.GAMING
import com.pocketnews.app.data.model.Category.HARDWARE
import com.pocketnews.app.data.model.Category.SMART_HOME
import com.pocketnews.app.data.model.Category.TECH
import com.pocketnews.app.data.model.Category.TOP
import com.pocketnews.app.data.model.NewsLanguage.EL
import com.pocketnews.app.data.model.NewsLanguage.EN
import com.pocketnews.app.data.model.NewsLanguage.FR
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Smartphones, Computers, DIY, Smart home and Gaming show English sources whatever languages you follow. */
class EnglishTooTest {

    private fun src(language: NewsLanguage, category: Category) =
        NewsSource("x", "X", "https://x.test/feed", language, Region.WORLD, "", category)

    private val enthusiast = listOf(ANDROID, HARDWARE, DIY, SMART_HOME, GAMING)

    @Test fun englishShowsInTheFiveTopicsWhateverYouFollow() {
        for (c in enthusiast) {
            assertTrue("$c", c.alsoInEnglish)
            assertTrue("$c", src(EN, c).shownFor(setOf(EL)))
            assertTrue("$c", src(EN, c).shownFor(setOf(FR)))
        }
    }

    @Test fun otherTopicsKeepToYourLanguages() {
        for (c in Category.entries - enthusiast.toSet()) {
            assertFalse("$c", c.alsoInEnglish)
            assertFalse("$c", src(EN, c).shownFor(setOf(EL)))
        }
    }

    @Test fun otherLanguagesDoNotComeIn() {
        assertFalse(src(FR, GAMING).shownFor(setOf(EL)))
        assertFalse(src(EL, ANDROID).shownFor(setOf(FR)))
    }

    @Test fun yourOwnLanguagesAlwaysShow() {
        assertTrue(src(EL, TOP).shownFor(setOf(EL)))
        assertTrue(src(FR, GAMING).shownFor(setOf(FR)))
        assertTrue(src(EN, TECH).shownFor(setOf(EN, EL)))
    }
}
