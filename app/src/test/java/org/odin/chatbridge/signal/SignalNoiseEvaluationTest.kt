package org.odin.chatbridge.signal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Evaluates the deterministic classifier against a small, hand-labelled corpus.
 * This is a regression smoke set, not a statistically representative benchmark.
 */
class SignalNoiseEvaluationTest {
    @Test fun labeledCorpusReportsPerCategoryPrecisionRecallAndMacroF1() {
        val stream = javaClass.getResourceAsStream("/signal-evaluation-corpus.tsv")
            ?: error("Missing signal-evaluation-corpus.tsv test resource")
        val samples = stream.bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
                val fields = line.split('\t', limit = 2)
                require(fields.size == 2) { "Invalid corpus row: " + line }
                Sample(SignalCategory.valueOf(fields[0]), fields[1])
            }.toList()
        }

        assertEquals("Expected 40 labeled examples", 40, samples.size)
        SignalCategory.values().forEach { category ->
            assertEquals("Expected five examples for " + category, 5,
                samples.count { it.expected == category })
        }

        val categories = SignalCategory.values().toList()
        val matrix = categories.associateWith { expected ->
            categories.associateWith { 0 }.toMutableMap()
        }.toMutableMap()

        samples.forEachIndexed { index, sample ->
            val predicted = SignalNoiseEngine()
                .analyze(sample.text, "evaluation-" + index, index.toLong())
                .items.single().category
            val row = matrix.getValue(sample.expected)
            row[predicted] = row.getValue(predicted) + 1
        }

        val correct = categories.sumOf { matrix.getValue(it).getValue(it) }
        val accuracy = correct.toDouble() / samples.size
        val f1Scores = mutableListOf<Double>()

        println("ODIN_SIGNAL_EVAL examples=" + samples.size +
            " accuracy=" + String.format(Locale.ROOT, "%.3f", accuracy))
        println("ODIN_SIGNAL_EVAL confusion matrix (rows=expected, columns=predicted):")
        categories.forEach { expected ->
            println(expected.toString() + ": " + categories.joinToString { predicted ->
                predicted.name + "=" + matrix.getValue(expected).getValue(predicted)
            })
        }

        println("ODIN_SIGNAL_EVAL per-category metrics:")
        categories.forEach { category ->
            val tp = matrix.getValue(category).getValue(category)
            val actual = matrix.getValue(category).values.sum()
            val predicted = categories.sumOf { matrix.getValue(it).getValue(category) }
            val precision = if (predicted == 0) 0.0 else tp.toDouble() / predicted
            val recall = if (actual == 0) 0.0 else tp.toDouble() / actual
            val f1 = if (precision + recall == 0.0) 0.0 else
                2.0 * precision * recall / (precision + recall)
            f1Scores += f1
            println(category.toString() + ": precision=" +
                String.format(Locale.ROOT, "%.2f", precision) + " recall=" +
                String.format(Locale.ROOT, "%.2f", recall) + " f1=" +
                String.format(Locale.ROOT, "%.2f", f1) + " TP=" + tp +
                " FP=" + (predicted - tp) + " FN=" + (actual - tp))
            assertTrue(category.toString() + " recall below 0.80: " + recall + " matrix=" + matrix, recall >= 0.80)
            assertTrue(category.toString() + " precision below 0.80: " + precision + " matrix=" + matrix, precision >= 0.80)
        }

        val macroF1 = f1Scores.average()
        println("ODIN_SIGNAL_EVAL macroF1=" + String.format(Locale.ROOT, "%.3f", macroF1))
        assertTrue("Synthetic corpus accuracy below 0.75: " + accuracy, accuracy >= 0.75)
    }

    private data class Sample(val expected: SignalCategory, val text: String)
}
