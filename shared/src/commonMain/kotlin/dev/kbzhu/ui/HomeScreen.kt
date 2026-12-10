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
import dev.kbzhu.ui.theme.FoodEmblemTokens
import dev.kbzhu.ui.theme.NutritionPreviewTokens
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { ScreenHeading(stringResource(Res.string.today), dateLabel(today)) }
        item { CalorieCard(total.calories, state.target?.calories, state.progress, openProfile) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                MacroTile(stringResource(Res.string.protein), total.protein, state.target?.protein, ProteinColor, state.progress.proteinFraction, Modifier.weight(1f).fillMaxHeight())
                MacroTile(stringResource(Res.string.fat), total.fat, state.target?.fat, FatColor, state.progress.fatFraction, Modifier.weight(1f).fillMaxHeight())
                MacroTile(stringResource(Res.string.carbs), total.carbs, state.target?.carbs, CarbsColor, state.progress.carbsFraction, Modifier.weight(1f).fillMaxHeight())
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(Res.string.entries_today), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = openDiary) { Text(stringResource(Res.string.all_entries)); LineIcon(AppIcon.Next, modifier = Modifier.size(16.dp)) }
            }
        }
        if (state.entries.isEmpty()) item {
            AppCard {
                LineIcon(AppIcon.Food, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(Res.string.start_diary), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.start_diary_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = openAdd) { Text(stringResource(Res.string.add_food)) }
            }
        } else item {
            AppCard {
                state.recentEntries.forEachIndexed { index, entry ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(stringResource(Res.string.calories), style = MaterialTheme.typography.titleMedium)
                Text(formatCalories(calories), fontSize = 42.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(Res.string.kcal_per_day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (goal != null) Text(remainingCalories(calories, goal), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(onClick = openProfile, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(if (goal == null) stringResource(Res.string.set_goal) else stringResource(Res.string.goal_calories, formatCalories(goal)), style = MaterialTheme.typography.labelMedium)
                }
            }
            val progressDescription = if (goal == null) stringResource(Res.string.goal_not_set) else stringResource(Res.string.calorie_progress_description, progress.caloriesPercent ?: 0)
            Box(Modifier.size(116.dp).semantics { contentDescription = progressDescription }, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { progress.caloriesFraction }, modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.primary, strokeWidth = 10.dp,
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
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(formatGrams(current), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = macroColor(color))
            Text(if (goal == null) stringResource(Res.string.grams_per_day) else stringResource(Res.string.target_grams, formatGrams(goal)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(5.dp), color = if (color == CarbsColor) CarbsBarColor else macroColor(color),
                trackColor = macroColor(color).copy(alpha = 0.12f), gapSize = 0.dp, drawStopIndicator = {})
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
