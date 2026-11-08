package com.kmp.written.data.metadata

import io.github.yuroyami.kitepdf.PdfPage
import io.github.yuroyami.kitepdf.core.KiteDocument
import io.github.yuroyami.kitepdf.nativerenderer.AwtPdfRasterizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Location: shared/src/jvmMain/kotlin/com/kmp/written/data/metadata/CoverRenderer.jvm.kt
 *
 * AwtPdfRasterizer uses AWT + ImageIO from the JDK: no native library needed.
 * Only PDFs are supported here; EPUB pages return null.
 */
actual suspend fun renderCoverPng(doc: KiteDocument): ByteArray? =
    withContext(Dispatchers.Default) {
        val page = (doc.pages.firstOrNull() as? PdfPage) ?: return@withContext null
        AwtPdfRasterizer.encodeToPng(page, scale = 1.5)
    }