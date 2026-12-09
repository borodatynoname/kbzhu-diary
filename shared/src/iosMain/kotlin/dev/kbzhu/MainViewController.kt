package dev.kbzhu

import androidx.compose.ui.window.ComposeUIViewController
import dev.kbzhu.ui.App
import dev.kbzhu.data.repository.LocalDiaryRepositoryLoader

fun MainViewController(): platform.UIKit.UIViewController {
    val loader = LocalDiaryRepositoryLoader(IosStorage())
    return ComposeUIViewController { App(loader) }
}
