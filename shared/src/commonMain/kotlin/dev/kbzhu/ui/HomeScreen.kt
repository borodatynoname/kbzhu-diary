package dev.kbzhu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import dev.kbzhu.ui.theme.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import dev.kbzhu.presentation.home.HomeUiState
import dev.kbzhu.presentation.home.NutritionProgress
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatGrams
import dev.kbzhu.resources.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HomeScreen(state: HomeUiState, openProfile: () -> Unit, openDiary: () -> Unit, openAdd: () -> Unit) {
    val total = state.total
    val today = state.today
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenLayoutTokens.FloatingActionContentPadding, verticalArrangement = Arrangement.spacedBy(HomeLayoutTokens.SectionSpacing)) {
        item { ScreenHeading(stringResource(Res.string.today), dateLabel(today)) }
        item { CalorieCard(total.calories, state.target?.calories, state.progress, openProfile) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(HomeLayoutTokens.MacroSpacing), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                MacroTile(stringResource(Res.string.protein), total.protein, state.target?.protein, ProteinColor, state.progress.proteinFraction, Modifier.weight(1f).fillMaxHeight())
                MacroTile(stringResource(Res.string.fat), total.fat, state.target?.fat, FatColor, state.progress.fatFraction, Modifier.weight(1f).fillMaxHeight())
                MacroTile(stringResource(Res.string.carbs), total.carbs, state.target?.carbs, CarbsColor, state.progress.carbsFraction, Modifier.weight(1f).fillMaxHeight())
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(Res.string.entries_today), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = openDiary) { Text(stringResource(Res.string.all_entries)); LineIcon(AppIcon.Next, modifier = Modifier.size(HomeLayoutTokens.TrailingIconSize)) }
            }
        }
        if (state.entries.isEmpty()) item {
            AppCard {
                LineIcon(AppIcon.Food, modifier = Modifier.size(HomeLayoutTokens.EmptyStateIconSize), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(Res.string.start_diary), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.start_diary_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = openAdd) { Text(stringResource(Res.string.add_food)) }
            }
        } else item {
            AppCard {
                state.recentEntries.forEachIndexed { index, entry ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing), verticalAlignment = Alignment.CenterVertically) {
                        FoodEmblem()
                        Column(Modifier.weight(1f)) {
                            Text(entry.foodName, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.grams_amount, formatGrams(entry.grams)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(stringResource(Res.string.calories_amount, formatCalories(entry.nutrition.calories)), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        item { EstimateNote() }
    }
}

@Composable
private fun CalorieCard(calories: Double, goal: Double?, progress: NutritionProgress, openProfile: () -> Unit) {
    AppCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HomeLayoutTokens.CalorieDetailsSpacing)) {
                Text(stringResource(Res.string.calories), style = MaterialTheme.typography.titleMedium)
                Text(formatCalories(calories), style = LocalTextStyle.current.merge(HomeTextStyles.Calories))
                Text(stringResource(Res.string.kcal_per_day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (goal != null) Text(remainingCalories(calories, goal), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(onClick = openProfile, contentPadding = HomeLayoutTokens.GoalButtonPadding) {
                    Text(if (goal == null) stringResource(Res.string.set_goal) else stringResource(Res.string.goal_calories, formatCalories(goal)), style = MaterialTheme.typography.labelMedium)
                }
            }
            val progressDescription = if (goal == null) stringResource(Res.string.goal_not_set) else stringResource(Res.string.calorie_progress_description, progress.caloriesPercent ?: 0)
            Box(Modifier.size(HomeLayoutTokens.CalorieRingSize).semantics { contentDescription = progressDescription }, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { progress.caloriesFraction }, modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.primary, strokeWidth = HomeLayoutTokens.CalorieRingStroke,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest, strokeCap = StrokeCap.Round)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (goal == null) stringResource(Res.string.value_unavailable) else stringResource(Res.string.percent_amount, progress.caloriesPercent ?: 0), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(Res.string.of_target), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MacroTile(label: String, current: Double, goal: Double?, color: Color, fraction: Float, modifier: Modifier) {
    Card(modifier, shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(AppCardTokens.BorderWidth, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(HomeLayoutTokens.MacroContentPadding), verticalArrangement = Arrangement.spacedBy(HomeLayoutTokens.MacroSpacing)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(formatGrams(current), style = LocalTextStyle.current.merge(HomeTextStyles.MacroValue), color = macroColor(color))
            Text(if (goal == null) stringResource(Res.string.grams_per_day) else stringResource(Res.string.target_grams, formatGrams(goal)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(HomeLayoutTokens.MacroBarHeight), color = if (color == CarbsColor) CarbsBarColor else macroColor(color),
                trackColor = macroColor(color).copy(alpha = ProgressIndicatorTokens.TrackAlpha), gapSize = ProgressIndicatorTokens.Gap, drawStopIndicator = {})
        }
    }
}

@Composable
internal fun remainingCalories(current: Double, goal: Double): String =
    if (current <= goal) stringResource(Res.string.remaining_calories, formatCalories(goal - current)) else stringResource(Res.string.excess_calories, formatCalories(current - goal))

@Composable
internal fun FoodEmblem() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
        Box(Modifier.size(FoodEmblemTokens.Size), contentAlignment = Alignment.Center) { LineIcon(AppIcon.Food, tint = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
internal fun EstimateNote() {
    Text(stringResource(Res.string.estimate_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun NutritionPreview(nutrition: Nutrition, title: String? = null) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(NutritionPreviewTokens.ContentPadding), verticalArrangement = Arrangement.spacedBy(NutritionPreviewTokens.ContentSpacing)) {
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

private object HomeLayoutTokens {
    val SectionSpacing = 18.dp
    val MacroSpacing = 10.dp
    val TrailingIconSize = 16.dp
    val EmptyStateIconSize = 32.dp
    val CalorieDetailsSpacing = 7.dp
    val GoalButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
    val CalorieRingSize = 116.dp
    val CalorieRingStroke = 10.dp
    val MacroContentPadding = 12.dp
    val MacroBarHeight = 5.dp
}

private object HomeTextStyles {
    val Calories = TextStyle(fontSize = 42.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold)
    val MacroValue = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
}
