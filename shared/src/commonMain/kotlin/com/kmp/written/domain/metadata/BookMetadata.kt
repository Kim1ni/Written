package com.kmp.written.domain.metadata

import ai.koog.agents.core.tools.annotations.LLMDescription
import androidx.compose.runtime.Immutable
import com.kmp.written.domain.models.BookFormat
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
@SerialName("BookMetadata")
@LLMDescription("Book metadata from a given file")
data class BookMetadata(
    @property:LLMDescription("The title of the book")
    val title: String,
    @property:LLMDescription("The author(s) of the book")
    val authors: List<String>,
    @property:LLMDescription("The tag(s) associated with the book")
    val tags: List<String>,
    @property:LLMDescription("The format of the book (e.g., pdf, epub, mobi)")
    val format: BookFormat,
    @property:LLMDescription("The number of pages in the book")
    val pageCount: Int,
    @property:LLMDescription("The ISO 639-1 language code (e.g., 'en', 'es', 'fr'")
    val language: String,
    @property:LLMDescription("The path to the book's cover image")
    val coverPath: String,
    @property:LLMDescription("The path to the book's file")
    val filePath: String,
)