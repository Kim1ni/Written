package com.kmp.written.domain.models

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

private fun newId(): String = Uuid.random().toString()

@Serializable
@JvmInline
value class AuthorInfoId(val value: String) {
    companion object {
        fun generate() = AuthorInfoId(newId())
    }
}

@Serializable
@JvmInline
value class BookInfoId(val value: String) {
    companion object {
        fun generate() = BookInfoId(newId())
    }
}

@Serializable
@JvmInline
value class ChapterInfoId(val value: String) {
    companion object {
        fun generate() = ChapterInfoId(newId())
    }
}

@Serializable
@JvmInline
value class TagInfoId(val value: String) {
    companion object {
        fun generate() = TagInfoId(newId())
    }
}

@Serializable
@JvmInline
value class VoiceInfoId(val value: String) {
    companion object {
        fun generate() = VoiceInfoId(newId())
    }
}

@Serializable
@JvmInline
value class CollectionInfoId(val value: String) {
    companion object {
        fun generate() = CollectionInfoId(newId())
    }
}