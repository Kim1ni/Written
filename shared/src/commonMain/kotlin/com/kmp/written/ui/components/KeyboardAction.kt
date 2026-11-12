package com.kmp.written.ui.components

/**
 * An action performed by a user on the keyboard
 */
interface KeyboardAction {

    val label: String

    fun execute()

}