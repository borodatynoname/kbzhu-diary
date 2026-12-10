package dev.kbzhu.presentation.operation

import org.jetbrains.compose.resources.StringResource

internal enum class FeatureEffectAction { Saved, DiaryEntryAdded, ShowMessage }
internal data class FeatureEffect(val id: Long, val action: FeatureEffectAction, val message: StringResource? = null)
