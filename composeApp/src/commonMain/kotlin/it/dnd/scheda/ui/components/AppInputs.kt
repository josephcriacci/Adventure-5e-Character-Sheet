package it.dnd.scheda.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.platform.touchDragScrollOnly
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.ui.theme.AppColors
import it.dnd.scheda.ui.theme.CloseIconCanvas
import it.dnd.scheda.ui.theme.FilterIconCanvas
import it.dnd.scheda.ui.theme.SearchIconCanvas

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

@Composable
fun CompactSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    accent: Color = AppColors.Teal,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AppColors.CardLight,
        border = BorderStroke(
            width = 1.dp,
            color = if (query.isNotBlank()) accent.copy(alpha = 0.55f) else AppColors.Muted.copy(alpha = 0.22f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            SearchIconCanvas(
                color = if (query.isNotBlank()) accent else AppColors.Muted,
                modifier = Modifier.size(14.dp)
            )
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = AppColors.Muted.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = AppColors.Text,
                        fontSize = 13.5.sp
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .touchTextInputSupport()
                )
            }
            if (query.isNotEmpty()) {
                Surface(
                    onClick = { onQueryChange("") },
                    shape = RoundedCornerShape(6.dp),
                    color = AppColors.Card,
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        CloseIconCanvas(
                            color = AppColors.Muted,
                            modifier = Modifier.size(9.dp)
                        )
                    }
                }
            }
        }
    }
}

data class QuickFilterOption(
    val label: String,
    val selected: Boolean,
    val accent: Color,
    val onToggle: () -> Unit
)

@Composable
fun QuickFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else AppColors.Muted.copy(alpha = 0.28f)
        ),
        modifier = modifier.height(height)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                color = if (selected) accent else AppColors.Muted,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = CenteredButtonTextStyle
            )
        }
    }
}

@Composable
fun SearchAndFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    filters: List<QuickFilterOption> = emptyList(),
    clearFiltersLabel: String = "",
    onClearFilters: (() -> Unit)? = null,
    accent: Color = AppColors.Teal,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeCount = filters.count { it.selected }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val estimatedChipsWidth = filters.sumOf { it.label.length * 7 + 28 }.dp + (filters.size * 6).dp
        val showInlineChips = filters.isEmpty() || (maxWidth - estimatedChipsWidth) >= 185.dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CompactSearchBar(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = placeholder,
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            if (filters.isNotEmpty() && showInlineChips) {
                filters.forEach { option ->
                    QuickFilterChip(
                        label = option.label,
                        selected = option.selected,
                        accent = option.accent,
                        onClick = option.onToggle,
                        height = 40.dp
                    )
                }
            } else if (filters.isNotEmpty()) {
                val filterAccent = if (activeCount > 0) accent else AppColors.Muted
                Box {
                    Surface(
                        onClick = { menuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeCount > 0) AppColors.CardEquipped else AppColors.CardLight,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (activeCount > 0) accent else AppColors.Muted.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 11.dp)
                        ) {
                            FilterIconCanvas(
                                color = filterAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            if (activeCount > 0) {
                                Text(
                                    text = activeCount.toString(),
                                    color = filterAccent,
                                    fontSize = 11.5.sp,
                                    lineHeight = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = CenteredButtonTextStyle
                                )
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = AppColors.Card
                    ) {
                        filters.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (option.selected) "✓" else " ",
                                            color = option.accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = option.label,
                                            color = if (option.selected) option.accent else AppColors.Text,
                                            fontSize = 12.sp,
                                            fontWeight = if (option.selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                },
                                onClick = { option.onToggle() }
                            )
                        }
                        if (activeCount > 0 && onClearFilters != null && clearFiltersLabel.isNotBlank()) {
                            HorizontalDivider(color = AppColors.CardLight)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = clearFiltersLabel,
                                        color = AppColors.RedAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onClearFilters()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
