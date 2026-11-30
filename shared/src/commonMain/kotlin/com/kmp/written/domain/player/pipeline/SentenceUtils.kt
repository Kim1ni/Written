package com.kmp.written.domain.player.pipeline

import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Estimates reading/listening duration from text content at standard speaking rate (~150 words/min = 2.5 words/sec).
 */
fun estimateTextDuration(text: String): Duration {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Duration.ZERO
    val wordCount = trimmed.split(Regex("\\s+")).size
    val ms = (wordCount / 2.5 * 1000).toLong().coerceAtLeast(100L)
    return ms.milliseconds
}

class TimelineSentence(val text: String) {
    @Volatile
    var durationMs: Long = estimateDuration(text)

    companion object {
        fun estimateDuration(text: String): Long {
            return estimateTextDuration(text).inWholeMilliseconds
        }
    }
}

interface SentenceSplitter {
    fun split(text: String): List<TimelineSentence>
}

private val COMMON_ABBREVIATIONS = setOf(
    "Mr.", "Mrs.", "Ms.", "Dr.", "St.", "Prof.", "Mt.", "vs.",
    "e.g.", "i.e.", "etc.", "Jr.", "Sr.", "Vol.", "No.", "Jan.", "Feb.", "Mar.", "Apr.", "Aug.", "Sept.", "Oct.", "Nov.", "Dec."
)

fun mergeAbbreviationSplits(rawSentences: List<String>): List<String> {
    if (rawSentences.isEmpty()) return emptyList()
    val result = mutableListOf<String>()
    var current = StringBuilder()

    for (s in rawSentences) {
        if (current.isEmpty()) {
            current.append(s)
        } else {
            val prevText = current.toString().trim()
            val lastWord = prevText.substringAfterLast(' ')
            if (lastWord in COMMON_ABBREVIATIONS || lastWord.matches(Regex("^[A-Z]\\.$"))) {
                current.append(" ").append(s)
            } else {
                result.add(prevText)
                current = StringBuilder(s)
            }
        }
    }
    if (current.isNotEmpty()) {
        result.add(current.toString().trim())
    }
    return result
}

class DefaultSentenceSplitter : SentenceSplitter {
    override fun split(text: String): List<TimelineSentence> {
        val clean = text.replace(Regex("\\s*\\n\\s*"), " ").trim()
        val out = mutableListOf<String>()
        var start = 0
        for (m in SENTENCE_END.findAll(clean)) {
            val end = m.range.last + 1
            val lastWord = clean.substring(start, end).substringAfterLast(' ')
            if (lastWord in COMMON_ABBREVIATIONS) continue
            out += clean.substring(start, end).trim()
            start = end
        }
        if (start < clean.length) out += clean.substring(start).trim()
        return out.filter { it.isNotEmpty() }.map { TimelineSentence(it) }
    }

    companion object {
        private val SENTENCE_END = Regex("[.!?…]+[\"'”’)]*(?=\\s+[\"“‘(]?\\p{Lu})")
    }
}
