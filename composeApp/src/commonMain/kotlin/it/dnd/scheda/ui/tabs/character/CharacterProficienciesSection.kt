package it.dnd.scheda.ui.tabs.character

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.ToolProficiency
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.platform.touchDragScrollOnly
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProficienciesAndLanguagesSection(
    sheet: CharacterSheet,
    twoColumns: Boolean,
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    var isEditing by remember(sheet.id) { mutableStateOf(false) }
    var tempWeaponProfs by remember(sheet.id) { mutableStateOf(sheet.weaponProficiencies) }
    var tempArmorProfs by remember(sheet.id) { mutableStateOf(sheet.armorProficiencies) }
    var tempOtherWeapons by remember(sheet.id) { mutableStateOf(sheet.otherWeaponProficiencies) }
    var tempOtherArmors by remember(sheet.id) { mutableStateOf(sheet.otherArmorProficiencies) }
    var tempToolEntries by remember(sheet.id) { mutableStateOf(sheet.effectiveToolProficiencies) }
    var tempLanguages by remember(sheet.id) { mutableStateOf(sheet.languages) }

    var newWeaponInput by remember(sheet.id) { mutableStateOf("") }
    var newArmorInput by remember(sheet.id) { mutableStateOf("") }
    var newToolInput by remember(sheet.id) { mutableStateOf("") }
    var newToolProfLevel by remember(sheet.id) { mutableIntStateOf(2) }
    var newToolAbilityKey by remember(sheet.id) { mutableStateOf("") }
    var newLanguageInput by remember(sheet.id) { mutableStateOf("") }

    fun normalizeSorted(items: List<String>): List<String> =
        CharacterRules.sortStringsByLocale(items.map { it.trim() }.filter { it.isNotBlank() }, strings.locale)

    fun normalizeSortedTools(items: List<ToolProficiency>): List<ToolProficiency> {
        val cleaned = items.mapNotNull { entry ->
            val cleanName = entry.name.trim()
            if (cleanName.isEmpty()) {
                null
            } else {
                entry.copy(
                    name = cleanName,
                    proficiencyLevel = entry.proficiencyLevel.coerceIn(0, 3),
                    abilityKey = entry.abilityKey.trim().lowercase().takeIf { it in DnDConstants.ABILITY_KEYS }.orEmpty()
                )
            }
        }
        if (cleaned.size <= 1) return cleaned
        val order = CharacterRules.sortByLocaleName(cleaned.map { it.name }, strings.locale)
        return order.map { cleaned[it] }
    }

    fun appendItems(existing: List<String>, rawInput: String): List<String> {
        val additions = rawInput.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (additions.isEmpty()) return normalizeSorted(existing)
        val result = existing.map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
        additions.forEach { item ->
            if (result.none { it.equals(item, ignoreCase = true) }) {
                result.add(item)
            }
        }
        return CharacterRules.sortStringsByLocale(result, strings.locale)
    }

    fun appendToolEntries(
        existing: List<ToolProficiency>,
        rawInput: String,
        profLevel: Int,
        abilityKey: String
    ): List<ToolProficiency> {
        val additions = rawInput.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (additions.isEmpty()) return normalizeSortedTools(existing)
        val result = normalizeSortedTools(existing).toMutableList()
        val safeLevel = profLevel.coerceIn(0, 3)
        val safeAbility = abilityKey.trim().lowercase().takeIf { it in DnDConstants.ABILITY_KEYS }.orEmpty()
        additions.forEach { item ->
            if (result.none { it.name.equals(item, ignoreCase = true) }) {
                result.add(
                    ToolProficiency(
                        name = item,
                        proficiencyLevel = safeLevel,
                        abilityKey = safeAbility
                    )
                )
            }
        }
        return normalizeSortedTools(result)
    }

    SectionCard(
        title = strings.languagesAndProficienciesTitle,
        icon = "❖",
        accent = AppColors.Gold,
        actionLabel = if (isEditing) strings.saveUpper else strings.editUpper,
        actionColor = if (isEditing) AppColors.Teal else AppColors.Gold,
        onAction = {
            if (!isEditing) {
                tempWeaponProfs = sheet.weaponProficiencies
                tempArmorProfs = sheet.armorProficiencies
                tempOtherWeapons = normalizeSorted(sheet.otherWeaponProficiencies)
                tempOtherArmors = normalizeSorted(sheet.otherArmorProficiencies)
                tempToolEntries = normalizeSortedTools(sheet.effectiveToolProficiencies)
                tempLanguages = normalizeSorted(sheet.languages)
                newWeaponInput = ""
                newArmorInput = ""
                newToolInput = ""
                newToolProfLevel = 2
                newToolAbilityKey = ""
                newLanguageInput = ""
                isEditing = true
            } else {
                val finalOtherWeapons = appendItems(tempOtherWeapons, newWeaponInput)
                val finalOtherArmors = appendItems(tempOtherArmors, newArmorInput)
                val finalToolEntries = appendToolEntries(
                    tempToolEntries,
                    newToolInput,
                    newToolProfLevel,
                    newToolAbilityKey
                )
                val finalLanguages = appendItems(tempLanguages, newLanguageInput)
                onUpdateSheet(
                    sheet.copy(
                        weaponProficiencies = tempWeaponProfs,
                        armorProficiencies = tempArmorProfs,
                        otherWeaponProficiencies = finalOtherWeapons,
                        otherArmorProficiencies = finalOtherArmors,
                        toolProficiencies = finalToolEntries.map { it.name },
                        toolEntries = finalToolEntries,
                        languages = finalLanguages
                    )
                )
                newWeaponInput = ""
                newArmorInput = ""
                newToolInput = ""
                newToolProfLevel = 2
                newToolAbilityKey = ""
                newLanguageInput = ""
                isEditing = false
            }
        }
    ) {
        if (!isEditing) {
            val languagesList = normalizeSorted(sheet.languages)
            val weaponsList = DnDConstants.WEAPON_CATEGORIES
                .filter { sheet.weaponProficiencies[it] == true }
                .map { strings.weaponCategoryName(it) } +
                normalizeSorted(sheet.otherWeaponProficiencies)
            val armorAndShieldsList = DnDConstants.ARMOR_PROFICIENCY_CATEGORIES
                .filter { sheet.armorProficiencies[it] == true }
                .map { strings.armorProficiencyName(it) } +
                normalizeSorted(sheet.otherArmorProficiencies)
            val toolsList = normalizeSortedTools(sheet.effectiveToolProficiencies)

            val languagesBlock: @Composable () -> Unit = {
                ProficiencyViewGroup(
                    title = strings.languagesUpper,
                    items = languagesList,
                    emptyText = strings.noLanguagesAdded,
                    accent = AppColors.Teal
                )
            }
            val weaponsBlock: @Composable () -> Unit = {
                ProficiencyViewGroup(
                    title = strings.weaponsUpper,
                    items = weaponsList,
                    emptyText = strings.noWeaponProficiencies,
                    accent = AppColors.Gold
                )
            }
            val armorsBlock: @Composable () -> Unit = {
                ProficiencyViewGroup(
                    title = strings.armorsAndShieldsUpper,
                    items = armorAndShieldsList,
                    emptyText = strings.noArmorProficiencies,
                    accent = AppColors.Gold
                )
            }
            val toolsBlock: @Composable () -> Unit = {
                ToolProficienciesViewGroup(
                    sheet = sheet,
                    title = strings.toolsUpper,
                    items = toolsList,
                    emptyText = strings.noToolsAdded,
                    accent = AppColors.Teal
                )
            }

            if (twoColumns) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        languagesBlock()
                        HorizontalDivider(color = AppColors.CardLight)
                        toolsBlock()
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        weaponsBlock()
                        HorizontalDivider(color = AppColors.CardLight)
                        armorsBlock()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    languagesBlock()
                    HorizontalDivider(color = AppColors.CardLight)
                    weaponsBlock()
                    HorizontalDivider(color = AppColors.CardLight)
                    armorsBlock()
                    HorizontalDivider(color = AppColors.CardLight)
                    toolsBlock()
                }
            }
        } else {
            val languagesEditor: @Composable () -> Unit = {
                TagListEditor(
                    title = strings.languagesUpper,
                    placeholder = strings.languagesPlaceholder,
                    items = tempLanguages,
                    input = newLanguageInput,
                    accent = AppColors.Teal,
                    onInputChange = { newLanguageInput = it },
                    onAdd = {
                        tempLanguages = appendItems(tempLanguages, newLanguageInput)
                        newLanguageInput = ""
                    },
                    onRemove = { target -> tempLanguages = tempLanguages.filterNot { it == target } }
                )
            }

            val toolsEditor: @Composable () -> Unit = {
                ToolProficienciesEditor(
                    sheet = sheet,
                    title = strings.toolsUpper,
                    placeholder = strings.toolsPlaceholder,
                    items = tempToolEntries,
                    input = newToolInput,
                    selectedLevel = newToolProfLevel,
                    selectedAbilityKey = newToolAbilityKey,
                    accent = AppColors.Teal,
                    onInputChange = { newToolInput = it },
                    onSelectLevel = { newToolProfLevel = it },
                    onSelectAbilityKey = { newToolAbilityKey = it },
                    onAdd = {
                        tempToolEntries = appendToolEntries(
                            tempToolEntries,
                            newToolInput,
                            newToolProfLevel,
                            newToolAbilityKey
                        )
                        newToolInput = ""
                        newToolProfLevel = 2
                        newToolAbilityKey = ""
                    },
                    onUpdateTool = { updated ->
                        tempToolEntries = normalizeSortedTools(
                            tempToolEntries.map { entry ->
                                if (entry.id == updated.id) updated else entry
                            }
                        )
                    },
                    onRemove = { target ->
                        tempToolEntries = tempToolEntries.filterNot { it.id == target.id }
                    }
                )
            }

            val weaponsEditor: @Composable () -> Unit = {
                Column {
                    Text(
                        text = strings.weaponsUpper,
                        color = AppColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    DnDConstants.WEAPON_CATEGORIES.forEach { cat ->
                        AppCheckRow(
                            label = strings.weaponCategoryName(cat),
                            checked = tempWeaponProfs[cat] == true,
                            onCheckedChange = { checked ->
                                tempWeaponProfs = tempWeaponProfs.toMutableMap().apply { put(cat, checked) }
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    TagListEditor(
                        title = strings.specificWeaponsTitle,
                        placeholder = strings.specificWeaponsPlaceholder,
                        items = tempOtherWeapons,
                        input = newWeaponInput,
                        accent = AppColors.Gold,
                        onInputChange = { newWeaponInput = it },
                        onAdd = {
                            tempOtherWeapons = appendItems(tempOtherWeapons, newWeaponInput)
                            newWeaponInput = ""
                        },
                        onRemove = { target -> tempOtherWeapons = tempOtherWeapons.filterNot { it == target } }
                    )
                }
            }

            val armorsEditor: @Composable () -> Unit = {
                Column {
                    Text(
                        text = strings.armorsAndShieldsUpper,
                        color = AppColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    DnDConstants.ARMOR_PROFICIENCY_CATEGORIES.forEach { cat ->
                        AppCheckRow(
                            label = strings.armorProficiencyName(cat),
                            checked = tempArmorProfs[cat] == true,
                            onCheckedChange = { checked ->
                                tempArmorProfs = tempArmorProfs.toMutableMap().apply { put(cat, checked) }
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    TagListEditor(
                        title = strings.specificArmorsTitle,
                        placeholder = strings.specificArmorsPlaceholder,
                        items = tempOtherArmors,
                        input = newArmorInput,
                        accent = AppColors.Gold,
                        onInputChange = { newArmorInput = it },
                        onAdd = {
                            tempOtherArmors = appendItems(tempOtherArmors, newArmorInput)
                            newArmorInput = ""
                        },
                        onRemove = { target -> tempOtherArmors = tempOtherArmors.filterNot { it == target } }
                    )
                }
            }

            if (twoColumns) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        languagesEditor()
                        HorizontalDivider(color = AppColors.CardLight)
                        toolsEditor()
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        weaponsEditor()
                        HorizontalDivider(color = AppColors.CardLight)
                        armorsEditor()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    languagesEditor()
                    HorizontalDivider(color = AppColors.CardLight)
                    weaponsEditor()
                    HorizontalDivider(color = AppColors.CardLight)
                    armorsEditor()
                    HorizontalDivider(color = AppColors.CardLight)
                    toolsEditor()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProficiencyViewGroup(
    title: String,
    items: List<String>,
    emptyText: String,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        if (items.isEmpty()) {
            Text(
                text = emptyText,
                color = AppColors.Muted,
                fontSize = 13.sp
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AppColors.CardLight,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = item,
                            color = AppColors.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagListEditor(
    title: String,
    placeholder: String,
    items: List<String>,
    input: String,
    accent: Color,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit
) {
    val strings = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        if (items.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AppColors.CardEquipped,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Text(
                                text = item,
                                color = AppColors.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "×",
                                color = AppColors.RedAccent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { onRemove(item) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = placeholder,
                        color = AppColors.Muted.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.CardLight,
                    unfocusedContainerColor = AppColors.CardLight,
                    focusedTextColor = AppColors.Text,
                    unfocusedTextColor = AppColors.Text,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = accent
                ),
                modifier = Modifier
                    .weight(1f)
                    .touchTextInputSupport()
            )
            SmallActionButton(
                label = strings.addUpper,
                color = accent,
                enabled = input.isNotBlank(),
                onClick = onAdd,
                height = 48.dp
            )
        }
    }
}

private fun toolProficiencySymbol(level: Int): String = when (level) {
    1 -> "½"
    2 -> "★"
    3 -> "★★"
    else -> "☆"
}

private fun toolProficiencySymbolColor(level: Int): Color = when (level) {
    1 -> AppColors.Teal
    2, 3 -> AppColors.Gold
    else -> AppColors.Muted
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolProficienciesViewGroup(
    sheet: CharacterSheet,
    title: String,
    items: List<ToolProficiency>,
    emptyText: String,
    accent: Color
) {
    val strings = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        if (items.isEmpty()) {
            Text(
                text = emptyText,
                color = AppColors.Muted,
                fontSize = 13.sp
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { tool ->
                    val level = tool.proficiencyLevel.coerceIn(0, 3)
                    val hasAbility = tool.abilityKey in DnDConstants.ABILITY_KEYS
                    val showBonus = hasAbility || level > 0
                    val bonus = CharacterRules.toolProficiencyBonus(sheet, tool)

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AppColors.CardLight,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = toolProficiencySymbol(level),
                                color = toolProficiencySymbolColor(level),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tool.name,
                                color = AppColors.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (hasAbility) {
                                Text(
                                    text = strings.abilityShort(tool.abilityKey),
                                    color = AppColors.Muted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (showBonus) {
                                Text(
                                    text = CharacterRules.formatModifier(bonus),
                                    color = AppColors.Teal,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolProficienciesEditor(
    sheet: CharacterSheet,
    title: String,
    placeholder: String,
    items: List<ToolProficiency>,
    input: String,
    selectedLevel: Int,
    selectedAbilityKey: String,
    accent: Color,
    onInputChange: (String) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onSelectAbilityKey: (String) -> Unit,
    onAdd: () -> Unit,
    onUpdateTool: (ToolProficiency) -> Unit,
    onRemove: (ToolProficiency) -> Unit
) {
    val strings = LocalStrings.current
    val abilityKeyOptions = remember { listOf("") + DnDConstants.ABILITY_KEYS }
    val abilityLabels = remember(strings.language) {
        listOf(strings.toolAbilityNoneOption) + DnDConstants.ABILITY_KEYS.map { strings.abilityName(it) }
    }
    val levelLabels = remember(strings.language) {
        (0..3).map { strings.toolProficiencyLevelName(it) }
    }
    val selectedAbilityIdx = abilityKeyOptions.indexOf(selectedAbilityKey).coerceAtLeast(0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        if (items.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { tool ->
                    key(tool.id) {
                        ToolProficiencyEditableRow(
                            sheet = sheet,
                            tool = tool,
                            abilityKeyOptions = abilityKeyOptions,
                            abilityLabels = abilityLabels,
                            accent = accent,
                            onCycleLevel = {
                                onUpdateTool(tool.copy(proficiencyLevel = (tool.proficiencyLevel + 1) % 4))
                            },
                            onSelectAbility = { newKey ->
                                onUpdateTool(tool.copy(abilityKey = newKey))
                            },
                            onRemove = { onRemove(tool) }
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = placeholder,
                        color = AppColors.Muted.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.CardLight,
                    unfocusedContainerColor = AppColors.CardLight,
                    focusedTextColor = AppColors.Text,
                    unfocusedTextColor = AppColors.Text,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = accent
                ),
                modifier = Modifier
                    .weight(1f)
                    .touchTextInputSupport()
            )
            SmallActionButton(
                label = strings.addUpper,
                color = accent,
                enabled = input.isNotBlank(),
                onClick = onAdd,
                height = 48.dp
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackSelectors = maxWidth < 360.dp
            if (stackSelectors) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DropdownSelector(
                        label = strings.toolProficiencyLevelLabel,
                        options = levelLabels,
                        selectedIndex = selectedLevel.coerceIn(0, 3),
                        onSelect = onSelectLevel
                    )
                    DropdownSelector(
                        label = strings.toolAbilityLabel,
                        options = abilityLabels,
                        selectedIndex = selectedAbilityIdx,
                        onSelect = { idx -> onSelectAbilityKey(abilityKeyOptions.getOrElse(idx) { "" }) }
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DropdownSelector(
                        label = strings.toolProficiencyLevelLabel,
                        options = levelLabels,
                        selectedIndex = selectedLevel.coerceIn(0, 3),
                        onSelect = onSelectLevel,
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = strings.toolAbilityLabel,
                        options = abilityLabels,
                        selectedIndex = selectedAbilityIdx,
                        onSelect = { idx -> onSelectAbilityKey(abilityKeyOptions.getOrElse(idx) { "" }) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolProficiencyEditableRow(
    sheet: CharacterSheet,
    tool: ToolProficiency,
    abilityKeyOptions: List<String>,
    abilityLabels: List<String>,
    accent: Color,
    onCycleLevel: () -> Unit,
    onSelectAbility: (String) -> Unit,
    onRemove: () -> Unit
) {
    val strings = LocalStrings.current
    var abilityMenuExpanded by remember { mutableStateOf(false) }
    val level = tool.proficiencyLevel.coerceIn(0, 3)
    val hasAbility = tool.abilityKey in DnDConstants.ABILITY_KEYS
    val showBonus = hasAbility || level > 0
    val bonus = CharacterRules.toolProficiencyBonus(sheet, tool)
    val abilityButtonLabel = if (hasAbility) strings.abilityShort(tool.abilityKey) else "—"

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AppColors.CardEquipped,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Surface(
                onClick = onCycleLevel,
                shape = RoundedCornerShape(8.dp),
                color = AppColors.CardLight,
                modifier = Modifier
                    .widthIn(min = 38.dp)
                    .height(34.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = toolProficiencySymbol(level),
                        color = toolProficiencySymbolColor(level),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = tool.name,
                color = AppColors.Text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box {
                Surface(
                    onClick = { abilityMenuExpanded = true },
                    shape = RoundedCornerShape(8.dp),
                    color = AppColors.CardLight,
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = abilityButtonLabel,
                            color = if (hasAbility) AppColors.Text else AppColors.Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "▾",
                            color = accent,
                            fontSize = 11.sp
                        )
                    }
                }
                val menuScrollState = rememberScrollState()
                DropdownMenu(
                    expanded = abilityMenuExpanded,
                    onDismissRequest = { abilityMenuExpanded = false },
                    scrollState = menuScrollState,
                    containerColor = AppColors.Card,
                    modifier = Modifier.touchDragScrollOnly(menuScrollState, vertical = true)
                ) {
                    abilityKeyOptions.forEachIndexed { idx, key ->
                        val isSelected = key == tool.abilityKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = abilityLabels[idx],
                                    color = if (isSelected) AppColors.Teal else AppColors.Text,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                abilityMenuExpanded = false
                                onSelectAbility(key)
                            }
                        )
                    }
                }
            }

            if (showBonus) {
                Text(
                    text = CharacterRules.formatModifier(bonus),
                    color = AppColors.Teal,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 30.dp)
                )
            }

            Text(
                text = "×",
                color = AppColors.RedAccent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable(onClick = onRemove)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
