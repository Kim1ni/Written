package com.kmp.written.data.metadata.curator

import ai.koog.agents.core.tools.annotations.LLMDescription
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What the curator is allowed to *decide*. Everything that is a measurable fact
 * (page count, format, file path, cover, ids, chapter text, end pages, durations)
 * is deliberately absent: code owns facts, the agent owns judgement.
 *
 * This type is the schema of the agent's `finalize_task_result` tool, so the
 * descriptions below are part of the prompt.
 */
@Serializable
@SerialName("Curation")
@LLMDescription("Your final verdict on one book: how it appears on the shelf and where its listenable chapters start.")
internal data class Curation(
    @property:LLMDescription(
        "The printed title in Title Case. No file extension, edition, volume or publisher noise."
    )
    val title: String,

    @property:LLMDescription(
        "People who wrote the book, each as 'First Last'. Reuse the library's stored spelling when the person " +
                "already exists. Empty list when no author can be established. Never publishers, translators or editors."
    )
    val authors: List<String>,

    @property:LLMDescription(
        "3 to 6 broad genre or topic tags in Title Case, no duplicates, no spoilers. Reuse stored tags whenever one fits."
    )
    val tags: List<String>,

    @property:LLMDescription(
        "ISO 639-1 lowercase code of the language the book is written in, judged from the text, e.g. 'en'."
    )
    val language: String,

    @property:LLMDescription(
        "Where each listenable chapter STARTS, in reading order. Empty when the book has no real chapters " +
                "(a short story, an essay) or has no text layer."
    )
    val chapters: List<CuratedChapter>,

    @property:LLMDescription(
        "0-based pageIndex of the last page of real content in the whole book, i.e. the last page that still " +
                "belongs to the final chapter, before index, notes, about-the-author or advertisements. " +
                "Use the file's last page index when there is no back matter. Ignored when chapters is empty."
    )
    val lastContentPage: Int,

    @property:LLMDescription(
        "At most five short lines: the evidence that decided the title, authors and chapters, and anything " +
                "you were unsure about. Written for the developer's log, never shown to the listener."
    )
    val notes: String,
)

@Serializable
@SerialName("CuratedChapter")
@LLMDescription("One chapter-like section of the book.")
internal data class CuratedChapter(
    @property:LLMDescription("The heading as printed, e.g. 'Chapter 7', 'Level Two' or 'The Boy Who Lived'.")
    val title: String,

    @property:LLMDescription("0 for a Part / Book / Level / Series, 1 for a chapter, 2 for a sub-chapter. A flat book uses only 1.")
    val depth: Int,

    @property:LLMDescription(
        "0-based pageIndex where this section starts (the page that carries its heading), NOT the printed page number."
    )
    val startPage: Int,

    @property:LLMDescription("A concise 1-3 sentence summary of the chapter's content or events.")
    val summary: String = "",
)