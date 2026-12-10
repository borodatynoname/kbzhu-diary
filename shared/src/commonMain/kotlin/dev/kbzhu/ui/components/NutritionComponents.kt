package dev.kbzhu.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatGrams
import dev.kbzhu.resources.*
import dev.kbzhu.ui.theme.FoodPlaceholderIconTokens
import dev.kbzhu.ui.theme.NutritionPreviewCardTokens
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FoodPlaceholderIcon() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
        Box(Modifier.size(FoodPlaceholderIconTokens.Size), contentAlignment = Alignment.Center) { LineIcon(AppIcon.Food, tint = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
internal fun NutritionEstimateNote() {
    Text(stringResource(Res.string.estimate_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun NutritionPreviewCard(nutrition: Nutrition, title: String? = null) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(NutritionPreviewCardTokens.ContentPadding), verticalArrangement = Arrangement.spacedBy(NutritionPreviewCardTokens.ContentSpacing)) {
            Text(title ?: stringResource(Res.string.your_portion), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(Res.string.calories_amount, formatCalories(nutrition.calories)), style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(Res.string.protein_amount, formatGrams(nutrition.protein)), style = MaterialTheme.typography.labelLarge)
                Text(stringResource(Res.string.fat_amount, formatGrams(nutrition.fat)), style = MaterialTheme.typography.labelLarge)
                Text(stringResource(Res.string.carbs_amount, formatGrams(nutrition.carbs)), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
