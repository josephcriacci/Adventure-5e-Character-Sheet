package it.dnd.scheda.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.EffectiveSaveModifiers
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import it.dnd.scheda.ui.theme.drawAbilityCardTile

@Composable
fun AbilitiesSection(
    sheet: CharacterSheet,
    isEditing: Boolean,
    tempStats: Map<String, Int>,
    onToggleEdit: () -> Unit,
    onUpdateStat: (String, Int) -> Unit,
    onAbilityClick: (String) -> Unit = {}
) {
    val strings = LocalStrings.current
    val focusManager = LocalFocusManager.current

    SectionCard(
        title = strings.abilitiesTitle,
        icon = "✦",
        accent = AppColors.Gold,
        actionLabel = if (isEditing) strings.saveUpper else strings.editUpper,
        actionColor = if (isEditing) AppColors.Teal else AppColors.Gold,
        onAction = {
            if (isEditing) focusManager.clearFocus()
            onToggleEdit()
        }
    ) {
        for (row in 0 until 2) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (row == 0) 10.dp else 0.dp)
            ) {
                for (col in 0 until 3) {
                    val idx = row * 3 + col
                    val key = DnDConstants.ABILITY_KEYS[idx]
                    val baseScore = if (isEditing) {
                        tempStats[key] ?: CharacterRules.baseAbilityScore(sheet, key)
                    } else {
                        CharacterRules.baseAbilityScore(sheet, key)
                    }
                    val tempBonus = if (isEditing) 0 else CharacterRules.tempAbilityBonus(sheet, key)
                    val equipBonus = if (isEditing) 0 else CharacterRules.equipmentAbilityBonus(sheet, key)
                    val equipMin = if (isEditing) 0 else CharacterRules.equipmentAbilityMinimum(sheet, key)
                    val basePlusTemp = (baseScore + tempBonus).coerceAtLeast(1)
                    val score = if (isEditing) baseScore else CharacterRules.effectiveAbilityScore(sheet, key)
                    val boostedByEquip = !isEditing && (equipBonus != 0 || equipMin > basePlusTemp)
                    val hasTempMod = tempBonus != 0
                    val mod = CharacterRules.modifier(score)
                    val scoreColor = when {
                        tempBonus > 0 -> AppColors.Green
                        tempBonus < 0 -> AppColors.RedAccent
                        boostedByEquip -> AppColors.Gold
                        else -> AppColors.Text
                    }
                    val modAccent = when {
                        tempBonus > 0 -> AppColors.Green
                        tempBonus < 0 -> AppColors.RedAccent
                        boostedByEquip -> AppColors.Gold
                        else -> AppColors.Teal
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = !isEditing) { onAbilityClick(key) }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                                .heightIn(min = 98.dp)
                                .drawBehind {
                                    drawAbilityCardTile(
                                        fillColor = AppColors.CardLight,
                                        strokeColor = AppColors.Gold
                                    )
                                }
                                .padding(top = 10.dp, bottom = 22.dp, start = 6.dp, end = 6.dp)
                        ) {
                            Text(
                                text = strings.abilityName(key).uppercase(strings.locale),
                                color = AppColors.Gold,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(6.dp))

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.heightIn(min = 38.dp)
                            ) {
                                if (isEditing) {
                                    var textValue by remember(key, isEditing) {
                                        mutableStateOf(score.toString())
                                    }

                                    LaunchedEffect(score) {
                                        if (textValue != score.toString() && textValue.isNotEmpty()) {
                                            textValue = score.toString()
                                        }
                                    }

                                    BasicTextField(
                                        value = textValue,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }.take(2)
                                            textValue = digits
                                            digits.toIntOrNull()?.let { parsed ->
                                                onUpdateStat(key, parsed.coerceIn(1, 50))
                                            }
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = AppColors.Text,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        ),
                                        cursorBrush = SolidColor(AppColors.Teal),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { focusManager.clearFocus() }
                                        ),
                                        decorationBox = { innerTextField ->
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .widthIn(min = 52.dp)
                                                    .background(AppColors.Card, RoundedCornerShape(8.dp))
                                                    .border(
                                                        width = 1.dp,
                                                        color = AppColors.Gold.copy(alpha = 0.5f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                innerTextField()
                                            }
                                        },
                                        modifier = Modifier
                                            .touchTextInputSupport()
                                            .onFocusChanged { focusState ->
                                                if (!focusState.isFocused && textValue.isEmpty()) {
                                                    textValue = score.toString()
                                                }
                                            }
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = score.toString(),
                                            color = scoreColor,
                                            fontSize = if (hasTempMod) 26.sp else 30.sp,
                                            lineHeight = if (hasTempMod) 28.sp else 32.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        if (hasTempMod) {
                                            Text(
                                                text = strings.baseStatShort(baseScore),
                                                color = AppColors.Muted,
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isEditing) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AppColors.Card,
                                border = BorderStroke(1.5.dp, AppColors.Gold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .height(30.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    StepIconButton(
                                        label = "−",
                                        color = AppColors.Muted,
                                        size = 24.dp,
                                        onClick = {
                                            focusManager.clearFocus()
                                            if (score > 1) onUpdateStat(key, score - 1)
                                        }
                                    )
                                    StepIconButton(
                                        label = "+",
                                        color = AppColors.Teal,
                                        size = 24.dp,
                                        onClick = {
                                            focusManager.clearFocus()
                                            if (score < 50) onUpdateStat(key, score + 1)
                                        }
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AppColors.Card,
                                border = BorderStroke(1.5.dp, modAccent),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .widthIn(min = 58.dp)
                                    .height(30.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = CharacterRules.formatModifier(mod),
                                        color = modAccent,
                                        fontSize = 15.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        style = CenteredButtonTextStyle
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavingThrowsSection(
    sheet: CharacterSheet,
    isEditing: Boolean,
    tempSavingThrows: Map<String, Boolean>,
    onToggleEdit: () -> Unit,
    onUpdateTemp: (String, Boolean) -> Unit,
    saveModifiers: EffectiveSaveModifiers = EffectiveSaveModifiers(),
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    SectionCard(
        title = strings.savingThrowsTitle,
        icon = "⬡",
        accent = AppColors.Gold,
        modifier = modifier,
        actionLabel = if (isEditing) strings.saveUpper else strings.editUpper,
        actionColor = if (isEditing) AppColors.Teal else AppColors.Gold,
        onAction = onToggleEdit
    ) {
        if (saveModifiers.sources.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AppColors.CardEquipped,
                border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "★ ${saveModifiers.sources.joinToString(" · ")}",
                    color = AppColors.Gold,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = CenteredButtonTextStyle,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
        if (sheet.exhaustionLevel >= 3) {
            Text(
                text = "⚠ ${strings.exhaustionDisadvAttacksSavesHint}",
                color = AppColors.RedAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        if (CharacterRules.hasArmorProficiencyPenalty(sheet)) {
            Text(
                text = "⚠ ${strings.armorPenaltySavesHint}",
                color = AppColors.RedAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        DnDConstants.ABILITY_KEYS.forEachIndexed { idx, key ->
            val manualProficient = if (isEditing) {
                tempSavingThrows[key] == true
            } else {
                sheet.saves[key] == true
            }
            val proficient = manualProficient || (!isEditing && saveModifiers.grantAllProficiencies)
            val baseMod = CharacterRules.abilityModifier(sheet, key)
            val bonus = baseMod + (if (proficient) sheet.proficiency else 0) +
                (if (!isEditing) saveModifiers.allSavesBonus else 0)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clickable(enabled = isEditing) {
                        onUpdateTemp(key, !manualProficient)
                    }
            ) {
                if (isEditing) {
                    Checkbox(
                        checked = manualProficient,
                        onCheckedChange = { checked -> onUpdateTemp(key, checked) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = AppColors.Teal,
                            uncheckedColor = AppColors.Muted,
                            checkmarkColor = AppColors.Bg
                        )
                    )
                }
                Text(
                    text = strings.abilityName(key),
                    color = if (proficient) AppColors.Gold else AppColors.Text,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                if (!isEditing) {
                    Text(
                        text = if (proficient) "★" else "☆",
                        color = if (proficient) AppColors.Gold else AppColors.Muted,
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(32.dp)
                    )
                }
                Text(
                    text = CharacterRules.formatModifier(bonus),
                    color = AppColors.Teal,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(48.dp)
                )
            }
        }
    }
}

@Composable
fun SkillsSection(
    sheet: CharacterSheet,
    twoColumns: Boolean,
    isEditing: Boolean,
    tempSkills: Map<Int, Int>,
    onToggleEdit: () -> Unit,
    onCycleSkill: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false
) {
    val strings = LocalStrings.current
    val skillRowHeight = if (fillHeight) 46.dp else 40.dp
    val groupSpacing = if (fillHeight) 10.dp else 0.dp

    SectionCard(
        title = strings.skillsTitle,
        icon = "☷",
        accent = AppColors.Teal,
        modifier = if (fillHeight) modifier.fillMaxHeight() else modifier,
        actionLabel = if (isEditing) strings.saveUpper else strings.editUpper,
        actionColor = if (isEditing) AppColors.Gold else AppColors.Teal,
        onAction = onToggleEdit
    ) {
        if (!isEditing && CharacterRules.hasJackOfAllTrades(sheet)) {
            val joatBonus = sheet.proficiency / 2
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AppColors.CardEquipped,
                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "★ ${strings.jackOfAllTradesBanner(joatBonus)}",
                    color = AppColors.Teal,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = CenteredButtonTextStyle,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
        if (sheet.exhaustionLevel >= 1) {
            Text(
                text = "⚠ ${strings.exhaustionDisadvChecksHint}",
                color = AppColors.RedAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        if (CharacterRules.hasArmorProficiencyPenalty(sheet)) {
            Text(
                text = "⚠ ${strings.armorPenaltySkillsHint}",
                color = AppColors.RedAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else {
            val stealthArmors = CharacterRules.stealthDisadvantageEquippedArmor(sheet)
            if (stealthArmors.isNotEmpty()) {
                Text(
                    text = "⚠ ${strings.armorStealthSkillsHint(stealthArmors.joinToString(", ") { it.name })}",
                    color = AppColors.Gold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
        if (isEditing) {
            Text(
                text = strings.skillsEditHint,
                color = AppColors.Muted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (twoColumns) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(groupSpacing),
                    modifier = Modifier.weight(1f)
                ) {
                    listOf(0, 1, 3).forEach { abilityIdx ->
                        Column {
                            SkillAbilityGroup(
                                sheet = sheet,
                                abilityIdx = abilityIdx,
                                isEditing = isEditing,
                                tempSkills = tempSkills,
                                onCycleSkill = onCycleSkill,
                                rowHeight = skillRowHeight
                            )
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(groupSpacing),
                    modifier = Modifier.weight(1f)
                ) {
                    listOf(4, 5).forEach { abilityIdx ->
                        Column {
                            SkillAbilityGroup(
                                sheet = sheet,
                                abilityIdx = abilityIdx,
                                isEditing = isEditing,
                                tempSkills = tempSkills,
                                onCycleSkill = onCycleSkill,
                                rowHeight = skillRowHeight
                            )
                        }
                    }
                }
            }
        } else {
            listOf(0, 1, 3, 4, 5).forEach { abilityIdx ->
                SkillAbilityGroup(
                    sheet = sheet,
                    abilityIdx = abilityIdx,
                    isEditing = isEditing,
                    tempSkills = tempSkills,
                    onCycleSkill = onCycleSkill,
                    rowHeight = skillRowHeight
                )
            }
        }
    }
}

@Composable
private fun SkillAbilityGroup(
    sheet: CharacterSheet,
    abilityIdx: Int,
    isEditing: Boolean,
    tempSkills: Map<Int, Int>,
    onCycleSkill: (Int, Int) -> Unit,
    rowHeight: androidx.compose.ui.unit.Dp = 40.dp
) {
    val strings = LocalStrings.current
    val abilityKey = DnDConstants.ABILITY_KEYS[abilityIdx]
    val groupIndices = remember(abilityKey, strings.language) {
        CharacterRules.skillsForAbilitySorted(abilityKey, strings)
    }

    Text(
        text = strings.abilityName(abilityKey).uppercase(strings.locale),
        color = AppColors.Gold,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )

    groupIndices.forEach { skillIdx ->
        val level = if (isEditing) {
            tempSkills[skillIdx] ?: 0
        } else {
            CharacterRules.effectiveSkillProficiencyLevel(sheet, skillIdx)
        }
        val baseMod = CharacterRules.abilityModifier(sheet, abilityKey)
        val profBonus = CharacterRules.skillProficiencyBonus(level, sheet.proficiency)
        val equipBonus = CharacterRules.equipmentAllChecksBonus(sheet) + CharacterRules.equipmentSkillBonus(sheet, skillIdx)
        val totalBonus = baseMod + profBonus + equipBonus
        val symbol = when (level) {
            1 -> "½"
            2 -> "★"
            3 -> "★★"
            else -> "☆"
        }
        val symbolColor = when (level) {
            1 -> AppColors.Teal
            2, 3 -> AppColors.Gold
            else -> AppColors.Muted
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .clickable(enabled = isEditing) {
                    onCycleSkill(skillIdx, (level + 1) % 4)
                }
        ) {
            if (isEditing) {
                Surface(
                    onClick = { onCycleSkill(skillIdx, (level + 1) % 4) },
                    shape = RoundedCornerShape(8.dp),
                    color = AppColors.CardLight,
                    border = BorderStroke(1.dp, if (level > 0) symbolColor else AppColors.Muted),
                    modifier = Modifier.width(44.dp).height(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = symbol,
                            color = symbolColor,
                            fontSize = if (level == 3) 13.sp else 16.sp,
                            fontWeight = if (level > 0) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
            }

            Text(
                text = strings.skillName(skillIdx),
                color = if (level > 0) AppColors.Teal else AppColors.Text,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            val hasNonProfPenalty = CharacterRules.hasArmorProficiencyPenalty(sheet) &&
                (abilityKey == "str" || abilityKey == "dex")
            val hasStealthPenalty = skillIdx == 4 && CharacterRules.hasArmorStealthDisadvantage(sheet)
            if (hasNonProfPenalty || hasStealthPenalty) {
                val badgeAccent = if (hasNonProfPenalty) AppColors.RedAccent else AppColors.Gold
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = badgeAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Text(
                        text = strings.disadvantageShortBadge,
                        color = badgeAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }

            if (!isEditing) {
                Text(
                    text = symbol,
                    color = symbolColor,
                    fontSize = if (level == 3) 13.sp else 16.sp,
                    fontWeight = if (level > 0) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(36.dp)
                )
            }

            Text(
                text = CharacterRules.formatModifier(totalBonus),
                color = if (equipBonus != 0) AppColors.Gold else AppColors.Teal,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier.width(44.dp)
            )
        }
    }
}
