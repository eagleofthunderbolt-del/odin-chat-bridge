package org.odin.chatbridge.signal

import org.junit.Assert.*
import org.junit.Test

class SignalNoiseEngineTest {
    private val engine = SignalNoiseEngine()

    @Test fun detectsActionAndPreservesOriginalEvidence() {
        val input = "Please update the project README."
        val item = engine.analyze(input, "capture-1", 123L).items.single()
        assertEquals(SignalCategory.ACTION, item.category)
        assertEquals(input, item.evidence.originalText)
        assertEquals(0, item.evidence.startOffset)
        assertEquals(input.length, item.evidence.endOffset)
        assertEquals("capture-1", item.evidence.sourceId)
    }

    @Test fun detectsDeadlineAndRanksItAboveReference() {
        val result = engine.analyze(
            "The architecture uses Kotlin for the Android app. The report is due by tomorrow.",
            "capture-2", 456L
        )
        assertEquals(SignalCategory.DEADLINE, result.items.first().category)
        assertTrue(result.items.first().score > result.items.last().score)
    }

    @Test fun groupsExactDuplicatesWithoutLosingCount() {
        val result = engine.analyze(
            "Decision: use local storage.\\nDecision: use local storage.", "capture-3", 789L
        )
        assertEquals(1, result.items.size)
        assertEquals(2, result.items.single().duplicateCount)
        assertTrue(result.items.single().explanation.contains("Repeated"))
    }

    @Test fun marksIncidentalBoilerplateAsNoise() {
        val item = engine.analyze("Subscribe now for updates.", "capture-4", 1L).items.single()
        assertEquals(SignalCategory.NOISE, item.category)
    }

    @Test fun pinnedTopicReceivesHigherRelevance() {
        val plain = engine.analyze("The tablet workflow uses local storage.", "a", 1L).items.single()
        val pinned = engine.analyze("The tablet workflow uses local storage.", "a", 1L, setOf("tablet")).items.single()
        assertTrue(pinned.relevance > plain.relevance)
        assertTrue(pinned.explanation.contains("pinned"))
    }

    @Test fun blankInputProducesNoItems() {
        assertTrue(engine.analyze("  \\n ", "empty", 1L).items.isEmpty())
    }

    @Test fun uncertainQuestionIsNotPromotedAsFact() {
        val item = engine.analyze("Could this be the cause?", "q", 1L).items.single()
        assertEquals(SignalCategory.UNCERTAIN, item.category)
        assertTrue(item.confidence < 0.6)
    }
}
