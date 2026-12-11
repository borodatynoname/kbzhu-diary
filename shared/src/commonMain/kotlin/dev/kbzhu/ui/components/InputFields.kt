package dev.kbzhu.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import dev.kbzhu.ui.theme.InputFieldTokens

@Composable
internal fun DecimalInputField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true, modifier: Modifier = Modifier) {
    AppTextField(value, onChange, label, enabled, modifier, KeyboardType.Decimal)
}

@Composable
internal fun AppTextField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true, modifier: Modifier = Modifier, keyboardType: KeyboardType = KeyboardType.Text) {
    TextField(value, onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType), enabled = enabled,
        modifier = modifier.fillMaxWidth(), shape = InputFieldTokens.Shape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ))
}
