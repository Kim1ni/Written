package com.kmp.written.data.metadata

import android.graphics.Bitmap
import android.graphics.Color
import io.github.yuroyami.kitepdf.PdfPage
import io.github.yuroyami.kitepdf.core.KiteDocument
import io.github.yuroyami.kitepdf.nativerenderer.AndroidPdfBitmapRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

actual suspend fun renderCoverPng(doc: KiteDocument): ByteArray? =
    withContext(Dispatchers.Default) {
        val page = (doc.pages.firstOrNull() as? PdfPage) ?: return@withContext null

        val bitmap = AndroidPdfBitmapRenderer.renderToBitmap(
            page = page,
            scale = 1.5,
            background = Color.WHITE,
        )
        try {
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }