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
            "Decision: use local storage.\nDecision: use local storage.", "capture-3", 789L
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
        assertTrue(engine.analyze("  \n ", "empty", 1L).items.isEmpty())
    }

    @Test fun pinnedTopicDoesNotPromoteBoilerplateNoise() {
        val item = engine.analyze("Subscribe now for ODIN updates.", "pinned-noise", 1L, setOf("ODIN")).items.single()
        assertEquals(SignalCategory.NOISE, item.category)
        assertFalse(item.pinned)
        assertEquals(0, item.relevance)
    }

    @Test fun uncertainQuestionIsNotPromotedAsFact() {
        val item = engine.analyze("Could this be the cause?", "q", 1L).items.single()
        assertEquals(SignalCategory.UNCERTAIN, item.category)
        assertTrue(item.confidence < 0.6)
    }

    @Test fun doesNotPromoteGeneralDiscussionOfDeadlines() {
        val item = engine.analyze("The article reviews deadlines in software projects.", "fp-deadline", 1L).items.single()
        assertEquals(SignalCategory.REFERENCE, item.category)
        assertEquals(0, item.urgency)
    }

    @Test fun doesNotTreatEveryUseOfMustAsAnAction() {
        val item = engine.analyze("The report explains what users must consider.", "fp-action", 1L).items.single()
        assertEquals(SignalCategory.REFERENCE, item.category)
    }

    @Test fun doesNotTreatHistoricalFailureAsCurrentRisk() {
        val item = engine.analyze("Historical systems failed in several different ways.", "fp-risk", 1L).items.single()
        assertEquals(SignalCategory.REFERENCE, item.category)
    }

    @Test fun ordinaryDateMentionDoesNotCreateUrgency() {
        val item = engine.analyze("The overview of today's interface is ready.", "fp-urgency", 1L).items.single()
        assertEquals(0, item.urgency)
    }

    @Test fun explicitDueDateStillCountsAsDeadline() {
        val item = engine.analyze("The report is due by tomorrow.", "tp-deadline", 1L).items.single()
        assertEquals(SignalCategory.DEADLINE, item.category)
        assertEquals(5, item.urgency)
    }

    @Test fun deadlineDiscussionWithoutDateIsNotAnObligation() {
        val item = engine.analyze("The deadline is an important project concept.", "fp-deadline-concept", 1L).items.single()
        assertEquals(SignalCategory.REFERENCE, item.category)
        assertEquals(0, item.urgency)
    }

    @Test fun namedWeekdayDeadlineIsRecognized() {
        val item = engine.analyze("The report deadline is Friday.", "tp-weekday", 1L).items.single()
        assertEquals(SignalCategory.DEADLINE, item.category)
    }

    @Test fun colonStyleWeekdayDeadlineIsRecognized() {
        val item = engine.analyze("Deadline: Friday", "tp-colon", 1L).items.single()
        assertEquals(SignalCategory.DEADLINE, item.category)
    }

    @Test fun explicitBuildFailureStillCountsAsRisk() {
        val item = engine.analyze("Build failed on the latest commit.", "tp-risk", 1L).items.single()
        assertEquals(SignalCategory.RISK, item.category)
    }


    @Test fun directImperativeIsRecognizedAsAction() {
        val item = engine.analyze("Run unit tests before merge.", "tp-imperative", 1L).items.single()
        assertEquals(SignalCategory.ACTION, item.category)
    }

    @Test fun explanatorySentenceAboutAnActionIsNotMisclassified() {
        val item = engine.analyze("The guide explains how to run unit tests.", "fp-imperative", 1L).items.single()
        assertEquals(SignalCategory.REFERENCE, item.category)
    }

    @Test fun politeInstructionIsRecognizedAsAction() {
        val item = engine.analyze("Please update the project README.", "tp-please-action", 1L).items.single()
        assertEquals(SignalCategory.ACTION, item.category)
    }

    @Test fun politeExplanatoryPhraseIsNotMisclassifiedAsAction() {
        val item = engine.analyze("Please note that this section describes the project architecture.", "fp-please-note", 1L).items.single()
        assertEquals(SignalCategory.REFERENCE, item.category)
    }
}
