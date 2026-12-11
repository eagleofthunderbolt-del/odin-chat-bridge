package org.odin.chatbridge.signal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SignalChangeDetectorTest {
    private fun item(text: String, source: String, time: Long, offset: Int = 0): SignalCandidate =
        SignalNoiseEngine().analyze(text, source, time).items.single().copy(
            id = "$source:$offset",
            evidence = SignalEvidence(source, time, text, offset, offset + text.length)
        )

    @Test fun recognizesExactRepeatAcrossCaptures() {
        val old = item("The app uses local storage.", "capture-a", 1)
        val new = item("The app uses local storage.", "capture-b", 2)
        assertEquals(SignalChangeType.UNCHANGED, SignalChangeDetector.analyze(listOf(old, new))[new.id]?.type)
    }

    @Test fun flagsDirectNegationDespiteAuxiliaryVerb() {
        val old = item("Use cloud storage.", "capture-a", 1)
        val new = item("Do not use cloud storage.", "capture-b", 2)
        assertEquals(SignalChangeType.CONFLICT, SignalChangeDetector.analyze(listOf(old, new))[new.id]?.type)
    }

    @Test fun recognizesCommonNegativeContractions() {
        val old = item("The app is supported.", "capture-a", 1)
        val new = item("The app isn't supported.", "capture-b", 2)
        assertEquals(SignalChangeType.CONFLICT, SignalChangeDetector.analyze(listOf(old, new))[new.id]?.type)
    }

    @Test fun doesNotTreatLeadingNoReplyMarkerAsNegation() {
        val old = item("The tablet can connect.", "capture-a", 1)
        val new = item("No, the tablet can connect.", "capture-b", 2)
        assertNull(SignalChangeDetector.analyze(listOf(old, new))[new.id]
            ?.takeIf { it.type == SignalChangeType.CONFLICT })
    }

    @Test fun recognizesCannotAsNegation() {
        val old = item("The tablet can connect.", "capture-a", 1)
        val new = item("The tablet cannot connect.", "capture-b", 2)
        assertEquals(SignalChangeType.CONFLICT, SignalChangeDetector.analyze(listOf(old, new))[new.id]?.type)
    }

    @Test fun flagsSimilarUpdatedStatementAsChange() {
        val old = item("The project deadline is Friday.", "capture-a", 1)
        val new = item("The project deadline is Monday.", "capture-b", 2)
        assertEquals(SignalChangeType.CHANGED, SignalChangeDetector.analyze(listOf(old, new))[new.id]?.type)
    }

    @Test fun relatesFactFramesWhenValuesChangeAndWordOverlapIsLow() {
        val old = item("The primary database cluster is eu central zone one.", "capture-a", 1)
        val new = item("The primary database cluster is us eastern region two.", "capture-b", 2)
        val change = SignalChangeDetector.analyze(listOf(old, new))[new.id]
        assertEquals(SignalChangeType.CHANGED, change?.type)
        assertEquals(old.id, change?.relatedCandidateId)
    }

    @Test fun relatesSubjectPredicateAndValueForTechnologyChanges() {
        val old = item("The mobile app uses local database storage.", "capture-a", 1)
        val new = item("The mobile app uses encrypted cloud storage.", "capture-b", 2)
        val change = SignalChangeDetector.analyze(listOf(old, new))[new.id]
        assertEquals(SignalChangeType.CHANGED, change?.type)
        assertEquals(old.id, change?.relatedCandidateId)
    }

    @Test fun doesNotCompareSentencesFromSameCapture() {
        val first = item("Use local storage.", "capture-a", 1)
        val second = item("Use cloud storage.", "capture-a", 1, 50)
        assertEquals(SignalChangeType.NEW, SignalChangeDetector.analyze(listOf(first, second))[second.id]?.type)
    }

    @Test fun doesNotInventConflictWithoutExplicitNegation() {
        val old = item("The project uses cloud storage.", "capture-a", 1)
        val new = item("The project uses local storage.", "capture-b", 2)
        assertNull(SignalChangeDetector.analyze(listOf(old, new))[new.id]?.takeIf { it.type == SignalChangeType.CONFLICT })
    }
}
