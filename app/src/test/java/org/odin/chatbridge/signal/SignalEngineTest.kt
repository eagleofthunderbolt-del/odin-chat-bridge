package org.odin.chatbridge.signal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalEngineTest {
    @Test fun classifiesRiskAndDeadlineAheadOfReference() {
        val items = SignalEngine.analyze("The build failed and is blocked.\nPlease review this by tomorrow.\nThis paragraph contains useful background information about the project architecture.")
        assertTrue(items.take(2).any { it.category == SignalCategory.RISK })
        assertTrue(items.take(2).any { it.category == SignalCategory.DEADLINE })
        assertTrue(items.any { it.category == SignalCategory.REFERENCE })
    }

    @Test fun removesExactDuplicatesButKeepsEvidence() {
        val items = SignalEngine.analyze("Please fix the build.\nPlease fix the build.")
        assertEquals(1, items.size)
        assertEquals("Please fix the build.", items[0].evidence)
    }

    @Test fun flagsAmbiguousShortTextAsUncertain() {
        val item = SignalEngine.analyze("Maybe later")[0]
        assertEquals(SignalCategory.UNCERTAIN, item.category)
        assertTrue(item.confidence < 50)
    }

    @Test fun doesNotTreatSendButtonAsSignal() {
        val item = SignalEngine.analyze("Send")[0]
        assertEquals(SignalCategory.NOISE, item.category)
    }
}
