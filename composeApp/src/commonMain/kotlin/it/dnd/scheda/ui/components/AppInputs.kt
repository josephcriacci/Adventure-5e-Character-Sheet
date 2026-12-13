package it.dnd.scheda.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.platform.touchDragScrollOnly
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.ui.theme.AppColors

@Composable
fun AppTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isNumber: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = label,
            color = AppColors.Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = if (isNumber) {
                KeyboardOptions(keyboardType = KeyboardType.Number)
            } else {
                KeyboardOptions.Default
            },
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AppColors.CardLight,
                unfocusedContainerColor = AppColors.CardLight,
                focusedTextColor = AppColors.Text,
                unfocusedTextColor = AppColors.Text,
                focusedBorderColor = AppColors.Teal,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = AppColors.Teal
            ),
            modifier = Modifier
                .fillMaxWidth()
                .touchTextInputSupport()
        )
    }
}

@Composable
fun AppIntField(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var textValue by remember(value) { mutableStateOf(value.toString()) }
    AppTextField(
        label = label,
        value = textValue,
        onValueChange = { raw ->
            textValue = raw
            raw.trim().toIntOrNull()?.let(onValueChange)
        },
        modifier = modifier,
        singleLine = true,
        isNumber = true
    )
}

@Composable
fun DropdownSelector(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val safeIndex = selectedIndex.coerceIn(0, maxOf(0, options.lastIndex))

    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = label,
            color = AppColors.Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Box {
            Surface(
                onClick = { expanded = true },
                shape = RoundedCornerShape(10.dp),
                color = AppColors.CardLight,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = options.getOrElse(safeIndex) { "" },
                        color = AppColors.Text,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "▾",
                        color = AppColors.Teal,
                        fontSize = 14.sp
                    )
                }
            }
            val menuScrollState = rememberScrollState()
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                scrollState = menuScrollState,
                containerColor = AppColors.Card,
                modifier = Modifier.touchDragScrollOnly(menuScrollState, vertical = true)
            ) {
                options.forEachIndexed { idx, option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                color = if (idx == safeIndex) AppColors.Teal else AppColors.Text,
                                fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(idx)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = AppColors.Teal,
                uncheckedColor = AppColors.Muted,
                checkmarkColor = AppColors.Bg
            )
        )
        Text(
            text = label,
            color = AppColors.Text,
            fontSize = 14.sp
        )
    }
}
