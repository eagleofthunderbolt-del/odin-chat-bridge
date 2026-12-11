package org.odin.chatbridge.signal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Small, hand-labelled regression corpus for the deterministic signal classifier.
 *
 * This is a smoke/evaluation set, not a statistically representative sample.
 * Keep examples short, synthetic, and free of personal information.
 */
class SignalNoiseEvaluationTest {
    private data class Example(val expected: SignalCategory, val text: String)

    private val corpus = listOf(
        Example(SignalCategory.ACTION, "TODO: update the onboarding guide."),
        Example(SignalCategory.ACTION, "Please review the latest project changes."),
        Example(SignalCategory.ACTION, "Next step: prepare the release notes."),
        Example(SignalCategory.ACTION, "I will test the tablet workflow."),

        Example(SignalCategory.DECISION, "We decided to keep the local database."),
        Example(SignalCategory.DECISION, "We will use Kotlin for the Android client."),
        Example(SignalCategory.DECISION, "The team agreed to use encrypted storage."),
        Example(SignalCategory.DECISION, "The decision is to keep the existing interface."),

        Example(SignalCategory.DEADLINE, "The report is due by tomorrow."),
        Example(SignalCategory.DEADLINE, "Deadline: Friday"),
        Example(SignalCategory.DEADLINE, "The migration is due on 2026-12-20."),
        Example(SignalCategory.DEADLINE, "The deadline is January 12."),

        Example(SignalCategory.RISK, "The release is blocked by a failing test."),
        Example(SignalCategory.RISK, "Blocker: the required permission is unavailable."),
        Example(SignalCategory.RISK, "Build failed on the latest revision."),
        Example(SignalCategory.RISK, "The team cannot proceed until review completes."),

        Example(SignalCategory.CHANGE, "The configuration changed after the update."),
        Example(SignalCategory.CHANGE, "The setup guide was updated this morning."),
        Example(SignalCategory.CHANGE, "The old storage layer was replaced."),
        Example(SignalCategory.CHANGE, "The client no longer uses the legacy endpoint."),

        Example(SignalCategory.REFERENCE, "The Android application uses Kotlin."),
        Example(SignalCategory.REFERENCE, "The guide explains the project architecture."),
        Example(SignalCategory.REFERENCE, "Local storage keeps information on the device."),
        Example(SignalCategory.REFERENCE, "The interface contains a searchable history view."),

        Example(SignalCategory.NOISE, "Subscribe now for product updates."),
        Example(SignalCategory.NOISE, "Cookie settings"),
        Example(SignalCategory.NOISE, "All rights reserved."),
        Example(SignalCategory.NOISE, "Skip to content"),

        Example(SignalCategory.UNCERTAIN, "Could this explain the unexpected result?"),
        Example(SignalCategory.UNCERTAIN, "Is the new workflow reliable?"),
        Example(SignalCategory.UNCERTAIN, "Maybe later"),
        Example(SignalCategory.UNCERTAIN, "Which option should we choose?")
    )

    @Test fun labelledCorpusReportsConfusionMatrixAndPerCategoryMetrics() {
        val categories = SignalCategory.values().toList()
        val matrix = categories.associateWith { expected ->
            categories.associateWith { 0 }.toMutableMap()
        }.toMutableMap()

        corpus.forEachIndexed { index, example ->
            val predicted = SignalNoiseEngine()
                .analyze(example.text, "evaluation-$index", index.toLong())
                .items.single().category
            val row = matrix.getValue(example.expected)
            row[predicted] = row.getValue(predicted) + 1
        }

        val correct = categories.sumOf { matrix.getValue(it).getValue(it) }
        val accuracy = correct.toDouble() / corpus.size
        val report = categories.joinToString(separator = "\\n") { category ->
            val tp = matrix.getValue(category).getValue(category)
            val actual = matrix.getValue(category).values.sum()
            val predicted = categories.sumOf { matrix.getValue(it).getValue(category) }
            val precision = if (predicted == 0) 0.0 else tp.toDouble() / predicted
            val recall = if (actual == 0) 0.0 else tp.toDouble() / actual
            val f1 = if (precision + recall == 0.0) 0.0 else
                2.0 * precision * recall / (precision + recall)
            "$category: precision=%.2f recall=%.2f f1=%.2f".format(
                java.util.Locale.ROOT, precision, recall, f1
            )
        }

        println("ODIN_SIGNAL_EVAL examples=${corpus.size} accuracy=%.3f".format(
            java.util.Locale.ROOT, accuracy
        ))
        println("ODIN_SIGNAL_EVAL confusion matrix (rows=expected, columns=predicted):")
        categories.forEach { expected ->
            println("$expected: " + categories.joinToString { predicted ->
                "${predicted.name}=${matrix.getValue(expected).getValue(predicted)}"
            })
        }
        println("ODIN_SIGNAL_EVAL per-category metrics:\\n$report")

        assertEquals("Every labelled example must be counted", corpus.size,
            matrix.values.sumOf { it.values.sum() })
        assertTrue("Baseline accuracy fell below the 75% regression floor: $accuracy", accuracy >= 0.75)
    }
}
