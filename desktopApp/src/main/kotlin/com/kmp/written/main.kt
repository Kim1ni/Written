package com.kmp.written

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.kmp.written.di.initKoin

fun main() {
    initFileKit()
    initKoin()

    application {
        val icon = painterResource("app_icon.xml")
        val title = "Loudly Written"
        Tray(
            icon = icon,
            tooltip = title,
            menu = { Item("Exit", onClick = ::exitApplication) }
        )

        Window(
            onCloseRequest = ::exitApplication,
            title = title,
            icon = icon
        ) {
            App()
        }
    }
}
