package com.kmp.written.domain.player.pipeline

class TimelineSentence(val text: String) {
    @Volatile
    var durationMs: Long = estimateDuration(text)

    companion object {
        fun estimateDuration(text: String): Long {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return 0L
            val wordCount = trimmed.split(Regex("\\s+")).size
            return (wordCount / 2.5 * 1000).toLong().coerceAtLeast(100L)
        }
    }
}

private val SENTENCE_END = Regex("[.!?…]+[\"'”’)]*(?=\\s+[\"“‘(]?\\p{Lu})")
private val ABBREVIATIONS = setOf("Mr.", "Mrs.", "Ms.", "Dr.", "St.", "Prof.", "Mt.", "vs.")

fun String.splitIntoTimelineSentences(): List<TimelineSentence> {
    val clean = this.replace(Regex("\\s*\\n\\s*"), " ").trim()   // join hard-wrapped lines
    val out = mutableListOf<String>()
    var start = 0
    for (m in SENTENCE_END.findAll(clean)) {
        val end = m.range.last + 1
        val lastWord = clean.substring(start, end).substringAfterLast(' ')
        if (lastWord in ABBREVIATIONS) continue   // "Mr. Bennet" isn't a boundary
        out += clean.substring(start, end).trim()
        start = end
    }
    if (start < clean.length) out += clean.substring(start).trim()
    return out.filter { it.isNotEmpty() }.map { TimelineSentence(it) }
}

