package com.kmp.written.data.metadata

import io.github.yuroyami.kitepdf.core.KiteDocument

/**
 * Renders the first page of [doc] to PNG bytes using each platform's own canvas
 * (no Skia / Skiko). Returns null when the format isn't supported or rendering fails.
 *
 * Location: shared/src/commonMain/kotlin/com/kmp/written/data/metadata/CoverRenderer.kt
 */
expect suspend fun renderCoverPng(doc: KiteDocument): ByteArray?