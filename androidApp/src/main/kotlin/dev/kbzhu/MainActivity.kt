package dev.kbzhu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.kbzhu.ui.App
import dev.kbzhu.data.repository.LocalDiaryRepositoryLoader

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val loader = LocalDiaryRepositoryLoader(AndroidStorage(applicationContext))
        setContent { App(loader) }
    }
}
