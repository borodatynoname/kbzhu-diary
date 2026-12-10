package dev.kbzhu.presentation.operation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Session-wide UI navigation guard, not a repository lock or a job owner. */
internal class OperationStatus {
    private val mutableBusy = MutableStateFlow(false)
    val busy = mutableBusy.asStateFlow()
    fun tryStart(): Boolean = mutableBusy.compareAndSet(false, true)
    fun finish() { mutableBusy.value = false }
}
