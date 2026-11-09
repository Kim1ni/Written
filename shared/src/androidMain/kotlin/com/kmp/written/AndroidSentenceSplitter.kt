package com.kmp.written

import android.icu.text.BreakIterator
import com.kmp.written.domain.player.pipeline.SentenceSplitter
import com.kmp.written.domain.player.pipeline.TimelineSentence
import com.kmp.written.domain.player.pipeline.mergeAbbreviationSplits
import java.util.Locale

class AndroidSentenceSplitter : SentenceSplitter {

    override fun split(text: String): List<TimelineSentence> {
        val clean = text.replace(Regex("\\s*\\n\\s*"), " ").trim()
        if (clean.isEmpty()) return emptyList()

        val iterator = BreakIterator.getSentenceInstance(Locale.getDefault())
        iterator.setText(clean)

        val rawSentences = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()

        while (end != BreakIterator.DONE) {
            val s = clean.substring(start, end).trim()
            if (s.isNotEmpty()) {
                rawSentences.add(s)
            }
            start = end
            end = iterator.next()
        }

        val merged = mergeAbbreviationSplits(rawSentences)
        return merged.map { TimelineSentence(it) }
    }
}
