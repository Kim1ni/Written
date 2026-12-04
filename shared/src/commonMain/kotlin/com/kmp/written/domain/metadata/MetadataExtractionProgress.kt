package com.kmp.written.domain.metadata

sealed interface MetadataExtractionProgress {
    val progress: Float
    val message: String
}

sealed interface ManualMetadataExtractionProgress : MetadataExtractionProgress {
    data object OpeningDocument : ManualMetadataExtractionProgress {
        override val message: String = "Opening document..."
        override val progress: Float = 0.0f
    }
    data object ExtractingMetadata: ManualMetadataExtractionProgress {
        override val message: String = "Extracting metadata..."
        override val progress: Float = 0.1f
    }
    data class ExtractedMetadata(
        val title: String,
        val docPageCount: String
    ): ManualMetadataExtractionProgress {
        override val message: String = "Extracted metadata: $title ($docPageCount pages)"
        override val progress: Float = 0.2f
    }
    data object ExtractingCover: ManualMetadataExtractionProgress {
        override val message: String = "Extracting cover..."
        override val progress: Float = 0.3f
    }
    data class ExtractedCover(
        val coverFilePath: String? = null
    ): ManualMetadataExtractionProgress {
        override val message: String = "Cover extracted to: $coverFilePath"
        override val progress: Float = 0.4f
    }
    data object FetchingOutline : ManualMetadataExtractionProgress {
        override val message: String = "Fetching outline..."
        override val progress: Float = 0.5f
    }
    data class FetchedOutline(
        val outlineCount: Int
    ) : ManualMetadataExtractionProgress {
        override val message: String = "Outline fetched: $outlineCount entries"
        override val progress: Float = 0.6f
    }
    data class ResolvingOutlineItemStartPage(
        val itemIndex: Int
    ): ManualMetadataExtractionProgress {
        override val message: String = "Resolving pages for outline item ${itemIndex + 1}..."
        override val progress: Float = 0.7f
    }
    data class ResolvedOutlineItemPages(
        val index: Int,
        val startPage: Int,
        val endPage: Int
    ): ManualMetadataExtractionProgress {
        override val message: String = "Resolved pages for outline item ${index + 1}: $startPage..$endPage"
        override val progress: Float = 0.8f
    }
    data class ExtractingText(
        val startPage: Int,
        val endPage: Int
    ) : ManualMetadataExtractionProgress {
        override val message: String = "Extracting text from pages $startPage through $endPage..."
        override val progress: Float = 0.9f
    }
    data class ExtractionComplete(
        val chapterCount: Int
    ) : ManualMetadataExtractionProgress {
        override val message: String = "Extraction complete: $chapterCount chapters extracted"
        override val progress: Float = 1.0f
    }
    data object FallingBackToFullText : ManualMetadataExtractionProgress {
        override val message: String = "Falling back to full text..."
        override val progress: Float = 0.9f
    }

    data class FallbackComplete(
        val chapterCount: Int
    ) : ManualMetadataExtractionProgress {
        override val message: String = "Fallback complete with $chapterCount chapters"
        override val progress: Float = 1.0f
    }
}

sealed interface CuratorMetadataExtractionProgress : MetadataExtractionProgress {
    data object StartingUp : CuratorMetadataExtractionProgress {
        override val message: String = "Starting extraction..."
        override val progress: Float = 0.0f
    }

    data class Reasoning(
        val reasoningText: String
    ) : CuratorMetadataExtractionProgress {
        override val message: String = reasoningText.ifBlank { "Curating chapters..." }
        override val progress: Float = 0.7f
    }

    data object Completed : CuratorMetadataExtractionProgress {
        override val message: String = "Metadata extraction complete"
        override val progress: Float = 1.0f
    }
}

sealed interface FallbackMetadataExtractionProgress : MetadataExtractionProgress {
    data object FellbackToManual : FallbackMetadataExtractionProgress {
        override val message: String = "AI curation unavailable; switching to manual extraction..."
        override val progress: Float = 0.05f
    }
}
