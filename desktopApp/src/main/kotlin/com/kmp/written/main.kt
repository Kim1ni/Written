package com.kmp.written

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.kmp.written.di.initKoin

fun main() {
    initFileKit()
    initKoin()

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Written",
        ) {
            App()
        }
    }
}
