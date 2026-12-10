package dev.kbzhu

import android.app.Application
import dev.kbzhu.di.ApplicationGraph

class DiaryApplication : Application() {
    lateinit var graph: ApplicationGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = ApplicationGraph(AndroidStorage(this))
    }
}
