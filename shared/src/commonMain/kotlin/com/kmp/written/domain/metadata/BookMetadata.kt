package com.kmp.written.domain.metadata

import com.kmp.written.domain.models.BookFormat

data class BookMetadata(
    val title: String,
    val authors: List<String>,
    val tags: List<String>,
    val format: BookFormat,
    val pageCount: Int,
    val language: String,
    val coverPath: String,
    val filePath: String,
)