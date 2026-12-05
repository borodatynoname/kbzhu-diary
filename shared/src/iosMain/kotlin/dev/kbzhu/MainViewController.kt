package dev.kbzhu

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import dev.kbzhu.ui.App

fun MainViewController() = ComposeUIViewController { App(remember { IosStorage() }) }
