package dev.kbzhu

import androidx.compose.ui.window.ComposeUIViewController
import dev.kbzhu.ui.App
import dev.kbzhu.di.ApplicationGraph

fun MainViewController(): platform.UIKit.UIViewController {
    val graph = IosApplication.graph
    return ComposeUIViewController { App(graph) }
}

/** Kotlin object initialization is process-wide; new controllers reuse the same storage session. */
internal object IosApplication {
    val graph = ApplicationGraph(IosStorage())
}
