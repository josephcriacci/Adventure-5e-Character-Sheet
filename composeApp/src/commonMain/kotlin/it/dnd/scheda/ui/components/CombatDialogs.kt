package it.dnd.scheda.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.ConditionInfo
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.EffectiveArmorClass
import it.dnd.scheda.domain.rules.EffectiveCharacterStatus
import it.dnd.scheda.domain.rules.EffectiveDefenseEntry
import it.dnd.scheda.domain.rules.SpellDurationRules
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
fun HpDamageOrHealDialog(
    hpCurrent: Int,
    hpMax: Int,
    tempHp: Int,
    title: String? = null,
    setTempHpLabel: String? = null,
    concentratingSpellName: String? = null,
    onDismiss: () -> Unit,
    onApplyDamage: (Int) -> Unit,
    onApplyHeal: (Int) -> Unit,
    onSetTempHp: (Int) -> Unit
) {
    val strings = LocalStrings.current
    var amountText by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        title = {
            Text(
                text = title ?: strings.hpDialogTitle,
                color = AppColors.Text,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.hpCurrentLabel(hpCurrent, hpMax),
                        color = AppColors.Muted,
                        fontSize = 13.sp
                    )
                    Text(
                        text = strings.hpTempLabel(tempHp),
                        color = if (tempHp > 0) AppColors.Teal else AppColors.Muted,
                        fontSize = 13.sp,
                        fontWeight = if (tempHp > 0) FontWeight.Bold else FontWeight.Normal
                    )
                }

                AppTextField(
                    label = strings.quantity,
                    value = amountText,
                    onValueChange = { amountText = it },
                    isNumber = true
                )

                if (!concentratingSpellName.isNullOrBlank()) {
                    val dmgVal = maxOf(0, amountText.trim().toIntOrNull() ?: 0)
                    val dc = SpellDurationRules.concentrationSaveDc(dmgVal)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AppColors.Gold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚠ ${strings.concentrationDamageBanner(concentratingSpellName, dc)}",
                            color = AppColors.Gold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SmallActionButton(
                        label = strings.damageButton,
                        color = AppColors.RedAccent,
                        onClick = {
                            val amount = maxOf(0, amountText.trim().toIntOrNull() ?: 0)
                            onApplyDamage(amount)
                        },
                        modifier = Modifier.weight(1f),
                        height = 42.dp
                    )
                    SmallActionButton(
                        label = strings.healButton,
                        color = AppColors.Teal,
                        onClick = {
                            val amount = maxOf(0, amountText.trim().toIntOrNull() ?: 0)
                            onApplyHeal(amount)
                        },
                        modifier = Modifier.weight(1f),
                        height = 42.dp
                    )
                }

                SmallActionButton(
                    label = setTempHpLabel ?: strings.addTempHpButton,
                    color = AppColors.Gold,
                    onClick = {
                        val amount = maxOf(0, amountText.trim().toIntOrNull() ?: 0)
                        onSetTempHp(amount)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 42.dp
                )

                if (tempHp > 0) {
                    SmallActionButton(
                        label = strings.clearTempHpButton,
                        color = AppColors.Muted,
                        onClick = { onSetTempHp(0) },
                        modifier = Modifier.fillMaxWidth(),
                        height = 38.dp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeUpper, color = AppColors.Muted)
            }
        }
    )
}

@Composable
fun TempAcDialog(
    baseAc: Int,
    currentBonus: Int,
    currentNote: String,
    effectiveAc: EffectiveArmorClass? = null,
    showFullQuickEffects: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    val strings = LocalStrings.current
    var bonus by remember { mutableIntStateOf(currentBonus) }
    var note by remember { mutableStateOf(currentNote) }

    FormDialog(
        title = strings.tempAcDialogTitle,
        onDismiss = onDismiss,
        onSave = { onSave(bonus.coerceIn(-20, 30), note.trim()) }
    ) {
        Text(
            text = strings.tempAcSummary(baseAc, baseAc + bonus),
            color = AppColors.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (effectiveAc != null && effectiveAc.breakdown.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AppColors.Bg.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = strings.acBreakdownSectionTitle,
                        color = AppColors.Teal,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    effectiveAc.breakdown.forEach { entry ->
                        val label = when {
                            entry.source == "Shield" -> strings.acShieldBonusLabel
                            entry.source.startsWith("FightingStyle:") -> strings.fightingStyleName(entry.source.removePrefix("FightingStyle:"))
                            else -> entry.source
                        }
                        val (lineText, lineColor) = when (entry.blockedReason) {
                            "armor" -> strings.acBlockedByArmor(label) to AppColors.RedAccent
                            "shield" -> strings.acBlockedByShield(label) to AppColors.RedAccent
                            "attunement" -> strings.acBlockedByAttunement(label) to AppColors.Gold
                            "no_armor" -> "$label: ${strings.acBlockedNoArmorHint}" to AppColors.Muted
                            "heavy_or_shield" -> "$label: ${strings.acBlockedHeavyOrShieldHint}" to AppColors.Muted
                            else -> if (entry.formulaText.isNotBlank()) {
                                "$label: ${entry.formulaText} = ${entry.value}" to AppColors.Teal
                            } else {
                                "$label: ${CharacterRules.formatModifier(entry.flatBonus)}" to AppColors.Gold
                            }
                        }
                        Text(
                            text = "• $lineText",
                            color = lineColor,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.CardLight, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = strings.tempAcModifierLabel,
                color = AppColors.Text,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            StepIconButton("−", AppColors.Muted, size = 34.dp, onClick = {
                if (bonus > -20) bonus--
            })
            Text(
                text = CharacterRules.formatModifier(bonus),
                color = when {
                    bonus > 0 -> AppColors.Teal
                    bonus < 0 -> AppColors.RedAccent
                    else -> AppColors.Text
                },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(52.dp)
            )
            StepIconButton("+", AppColors.Gold, size = 34.dp, onClick = {
                if (bonus < 30) bonus++
            })
        }

        Spacer(Modifier.height(10.dp))

        if (showFullQuickEffects) {
            Text(
                text = strings.quickEffectsUpper,
                color = AppColors.Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            ) {
                SmallActionButton(
                    label = strings.quickShieldOfFaithLabel,
                    color = AppColors.Teal,
                    onClick = {
                        bonus = 2
                        note = strings.quickShieldOfFaithNote
                    },
                    modifier = Modifier.weight(1f),
                    height = 38.dp
                )
                SmallActionButton(
                    label = strings.quickHalfCoverLabel,
                    color = AppColors.Teal,
                    onClick = {
                        bonus = 2
                        note = strings.quickHalfCoverNote
                    },
                    modifier = Modifier.weight(1f),
                    height = 38.dp
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                SmallActionButton(
                    label = strings.quickShieldSpellLabel,
                    color = AppColors.Gold,
                    onClick = {
                        bonus = 5
                        note = strings.quickShieldSpellNote
                    },
                    modifier = Modifier.weight(1f),
                    height = 38.dp
                )
                SmallActionButton(
                    label = strings.resetZeroButton,
                    color = AppColors.Muted,
                    onClick = {
                        bonus = 0
                        note = ""
                    },
                    modifier = Modifier.weight(1f),
                    height = 38.dp
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                SmallActionButton(
                    label = strings.quickShieldOfFaithLabel,
                    color = AppColors.Teal,
                    onClick = {
                        bonus = 2
                        note = strings.quickShieldOfFaithNote
                    },
                    modifier = Modifier.weight(1f),
                    height = 38.dp
                )
                SmallActionButton(
                    label = strings.resetZeroButton,
                    color = AppColors.Muted,
                    onClick = {
                        bonus = 0
                        note = ""
                    },
                    modifier = Modifier.weight(1f),
                    height = 38.dp
                )
            }
        }

        AppTextField(
            label = if (showFullQuickEffects) strings.tempAcNoteLabelFull else strings.tempAcNoteLabelSimple,
            value = note,
            onValueChange = { note = it }
        )
    }
}

@Composable
fun TempAbilityDialog(
    abilityName: String,
    baseScore: Int,
    currentBonus: Int,
    currentNote: String,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    val strings = LocalStrings.current
    val minBonus = maxOf(-30, 1 - baseScore)
    val maxBonus = minOf(30, 50 - baseScore)
    var bonus by remember { mutableIntStateOf(currentBonus.coerceIn(minBonus, maxBonus)) }
    var note by remember { mutableStateOf(currentNote) }

    val effectiveScore = (baseScore + bonus).coerceIn(1, 50)
    val effectiveMod = CharacterRules.modifier(effectiveScore)

    FormDialog(
        title = strings.tempAbilityDialogTitle(abilityName),
        onDismiss = onDismiss,
        onSave = { onSave(bonus.coerceIn(minBonus, maxBonus), note.trim()) }
    ) {
        Text(
            text = strings.tempAbilitySummary(baseScore, effectiveScore, CharacterRules.formatModifier(effectiveMod)),
            color = AppColors.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.CardLight, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = strings.tempAcModifierLabel,
                color = AppColors.Text,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            StepIconButton("−", AppColors.Muted, size = 38.dp, onClick = {
                if (bonus > minBonus) bonus--
            })
            Text(
                text = CharacterRules.formatModifier(bonus),
                color = when {
                    bonus > 0 -> AppColors.Teal
                    bonus < 0 -> AppColors.RedAccent
                    else -> AppColors.Text
                },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(52.dp)
            )
            StepIconButton("+", AppColors.Gold, size = 38.dp, onClick = {
                if (bonus < maxBonus) bonus++
            })
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = strings.quickEffectsUpper,
            color = AppColors.Gold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
        ) {
            SmallActionButton(
                label = "−4",
                color = AppColors.RedAccent,
                onClick = { bonus = (bonus - 4).coerceIn(minBonus, maxBonus) },
                modifier = Modifier.weight(1f),
                height = 38.dp
            )
            SmallActionButton(
                label = "−2",
                color = AppColors.RedAccent,
                onClick = { bonus = (bonus - 2).coerceIn(minBonus, maxBonus) },
                modifier = Modifier.weight(1f),
                height = 38.dp
            )
            SmallActionButton(
                label = "+2",
                color = AppColors.Teal,
                onClick = { bonus = (bonus + 2).coerceIn(minBonus, maxBonus) },
                modifier = Modifier.weight(1f),
                height = 38.dp
            )
            SmallActionButton(
                label = "+4",
                color = AppColors.Teal,
                onClick = { bonus = (bonus + 4).coerceIn(minBonus, maxBonus) },
                modifier = Modifier.weight(1f),
                height = 38.dp
            )
        }

        SmallActionButton(
            label = strings.resetZeroButton,
            color = AppColors.Muted,
            onClick = {
                bonus = 0
                note = ""
            },
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            height = 38.dp
        )

        AppTextField(
            label = strings.tempAbilityNoteLabel,
            value = note,
            onValueChange = { note = it }
        )
    }
}

@Composable
fun ConditionsSelectionDialog(
    activeConditions: List<String>,
    exhaustionLevel: Int = 0,
    title: String? = null,
    headerText: ((Int) -> String)? = null,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
    onSaveWithExhaustion: ((List<String>, Int) -> Unit)? = null
) {
    val strings = LocalStrings.current
    var selectedConditions by remember { mutableStateOf(activeConditions.toSet()) }
    var tempExhaustion by remember {
        mutableIntStateOf(
            if (exhaustionLevel > 0) exhaustionLevel.coerceIn(0, 6)
            else if (onSaveWithExhaustion != null && "Exhaustion" in activeConditions) 1
            else 0
        )
    }
    var inspectCondition by remember { mutableStateOf<ConditionInfo?>(null) }

    val sortedConditions = remember(strings, onSaveWithExhaustion != null) {
        val baseList = if (onSaveWithExhaustion != null) {
            strings.conditions.filterNot { it.key == "Exhaustion" }
        } else {
            strings.conditions
        }
        val order = CharacterRules.sortByLocaleName(baseList.map { it.name }, strings.locale)
        order.map { baseList[it] }
    }
    val activeCount = selectedConditions.count { onSaveWithExhaustion == null || it != "Exhaustion" } +
        if (onSaveWithExhaustion != null && tempExhaustion > 0) 1 else 0

    FormDialog(
        title = title ?: strings.conditionsDialogTitle,
        onDismiss = onDismiss,
        onSave = {
            val orderedBase = sortedConditions
                .map { it.key }
                .filter { it in selectedConditions }
            if (onSaveWithExhaustion != null) {
                val withExh = if (tempExhaustion > 0) (orderedBase + "Exhaustion").distinct() else orderedBase
                onSaveWithExhaustion(withExh, tempExhaustion.coerceIn(0, 6))
            } else {
                onSave(orderedBase)
            }
        }
    ) {
        Text(
            text = headerText?.invoke(activeCount)
                ?: strings.conditionsCharacterHeader(activeCount),
            color = AppColors.Muted,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (onSaveWithExhaustion != null) {
            val exhActive = tempExhaustion > 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (exhActive) AppColors.CardEquipped else AppColors.CardLight,
                border = if (exhActive) BorderStroke(1.dp, AppColors.RedAccent) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.exhaustionLevelTitle,
                            color = if (exhActive) AppColors.RedAccent else AppColors.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StepIconButton("−", AppColors.Muted, size = 34.dp, onClick = {
                            if (tempExhaustion > 0) tempExhaustion--
                        })
                        Text(
                            text = "$tempExhaustion / 6",
                            color = if (exhActive) AppColors.RedAccent else AppColors.Muted,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(56.dp)
                        )
                        StepIconButton("+", AppColors.RedAccent, size = 34.dp, onClick = {
                            if (tempExhaustion < 6) tempExhaustion++
                        })
                    }
                    if (tempExhaustion > 0) {
                        Spacer(Modifier.height(6.dp))
                        (1..tempExhaustion).forEach { lvl ->
                            Text(
                                text = "• ${strings.exhaustionEffect(lvl)}",
                                color = if (lvl >= 5) AppColors.RedAccent else AppColors.Muted,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sortedConditions.forEach { condition ->
                val isSelected = condition.key in selectedConditions

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
                    border = if (isSelected) BorderStroke(1.dp, AppColors.RedAccent) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedConditions = if (isSelected) {
                                selectedConditions - condition.key
                            } else {
                                selectedConditions + condition.key
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                selectedConditions = if (checked) {
                                    selectedConditions + condition.key
                                } else {
                                    selectedConditions - condition.key
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = AppColors.RedAccent,
                                uncheckedColor = AppColors.Muted,
                                checkmarkColor = AppColors.Bg
                            )
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = condition.name,
                                color = if (isSelected) AppColors.RedAccent else AppColors.Text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.showAll,
                                color = AppColors.Teal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { inspectCondition = condition }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    inspectCondition?.let { cond ->
        DetailsOverlayDialog(
            title = cond.name,
            subtitle = if (cond.key in selectedConditions) {
                strings.conditionActiveSubtitle
            } else {
                strings.conditionDefaultSubtitle
            },
            metadata = emptyList(),
            description = cond.effect,
            onDismiss = { inspectCondition = null }
        )
    }
}

@Composable
fun CharacterStatusDialog(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    effectiveStatus: EffectiveCharacterStatus,
    onDismiss: () -> Unit,
    onSave: (
        conditions: List<String>,
        exhaustionLevel: Int,
        customSenses: Map<String, Int>,
        resistances: List<String>,
        immunities: List<String>,
        vulnerabilities: List<String>,
        conditionImmunities: List<String>
    ) -> Unit
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedConditions by remember { mutableStateOf(sheet.conditions.toSet()) }
    var tempExhaustion by remember {
        mutableIntStateOf(
            if (sheet.exhaustionLevel > 0) sheet.exhaustionLevel.coerceIn(0, 6)
            else if ("Exhaustion" in sheet.conditions) 1
            else 0
        )
    }
    var tempCustomSenses by remember {
        mutableStateOf(sheet.customSenses.filterValues { it > 0 })
    }
    var tempResistances by remember { mutableStateOf(sheet.damageResistances.toSet()) }
    var tempImmunities by remember { mutableStateOf(sheet.damageImmunities.toSet()) }
    var tempVulnerabilities by remember { mutableStateOf(sheet.damageVulnerabilities.toSet()) }
    var tempCondImmunities by remember { mutableStateOf(sheet.conditionImmunities.toSet()) }
    var inspectCondition by remember { mutableStateOf<ConditionInfo?>(null) }

    val sortedConditions = remember(strings) {
        val baseList = strings.conditions.filterNot { it.key == "Exhaustion" }
        val order = CharacterRules.sortByLocaleName(baseList.map { it.name }, strings.locale)
        order.map { baseList[it] }
    }

    val autoSenseMap = remember(effectiveStatus) {
        effectiveStatus.senses
            .filter { it.sources.isNotEmpty() }
            .associateBy { it.senseKey }
    }
    val autoResMap = remember(effectiveStatus) {
        effectiveStatus.resistances.filter { it.sources.isNotEmpty() }.associateBy { it.value }
    }
    val autoImmMap = remember(effectiveStatus) {
        effectiveStatus.immunities.filter { it.sources.isNotEmpty() }.associateBy { it.value }
    }
    val autoVulnMap = remember(effectiveStatus) {
        effectiveStatus.vulnerabilities.filter { it.sources.isNotEmpty() }.associateBy { it.value }
    }
    val autoCondImmMap = remember(effectiveStatus) {
        effectiveStatus.conditionImmunities.filter { it.sources.isNotEmpty() }.associateBy { it.value }
    }

    val activeCondCount = selectedConditions.count { it != "Exhaustion" } + if (tempExhaustion > 0) 1 else 0
    val activeSenseCount = DnDConstants.SENSE_KEYS.count { key ->
        maxOf(autoSenseMap[key]?.rangeCells ?: 0, tempCustomSenses[key] ?: 0) > 0
    }
    val activeDefCount = (autoResMap.keys + tempResistances).size +
        (autoImmMap.keys + tempImmunities).size +
        (autoVulnMap.keys + tempVulnerabilities).size +
        (autoCondImmMap.keys + tempCondImmunities).size

    FormDialog(
        title = strings.statusDialogTitle,
        onDismiss = onDismiss,
        onSave = {
            val orderedBase = sortedConditions
                .map { it.key }
                .filter { it in selectedConditions }
            val withExh = if (tempExhaustion > 0) (orderedBase + "Exhaustion").distinct() else orderedBase
            onSave(
                withExh,
                tempExhaustion.coerceIn(0, 6),
                tempCustomSenses.filterValues { it > 0 },
                tempResistances.sorted(),
                tempImmunities.sorted(),
                tempVulnerabilities.sorted(),
                tempCondImmunities.sorted()
            )
        }
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            listOf(
                Triple(0, "${strings.statusTabConditions} ($activeCondCount)", if (activeCondCount > 0) AppColors.RedAccent else AppColors.Teal),
                Triple(1, "${strings.statusTabSenses} ($activeSenseCount)", AppColors.Teal),
                Triple(2, "${strings.statusTabDefenses} ($activeDefCount)", AppColors.Gold)
            ).forEach { (idx, label, accent) ->
                val isSelected = selectedTab == idx
                Surface(
                    onClick = { selectedTab = idx },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) accent else AppColors.Muted,
                            fontSize = 10.sp,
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
        }

        when (selectedTab) {
            0 -> {
                val exhActive = tempExhaustion > 0
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (exhActive) AppColors.CardEquipped else AppColors.CardLight,
                    border = if (exhActive) BorderStroke(1.dp, AppColors.RedAccent) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.exhaustionLevelTitle,
                                color = if (exhActive) AppColors.RedAccent else AppColors.Text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            StepIconButton("−", AppColors.Muted, size = 34.dp, onClick = {
                                if (tempExhaustion > 0) tempExhaustion--
                            })
                            Text(
                                text = "$tempExhaustion / 6",
                                color = if (exhActive) AppColors.RedAccent else AppColors.Muted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(52.dp)
                            )
                            StepIconButton("+", AppColors.RedAccent, size = 34.dp, onClick = {
                                if (tempExhaustion < 6) tempExhaustion++
                            })
                        }
                        if (tempExhaustion > 0) {
                            Spacer(Modifier.height(6.dp))
                            (1..tempExhaustion).forEach { lvl ->
                                Text(
                                    text = "• ${strings.exhaustionEffect(lvl)}",
                                    color = if (lvl >= 5) AppColors.RedAccent else AppColors.Muted,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sortedConditions.forEach { condition ->
                        val isSelected = condition.key in selectedConditions
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
                            border = if (isSelected) BorderStroke(1.dp, AppColors.RedAccent) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedConditions = if (isSelected) {
                                        selectedConditions - condition.key
                                    } else {
                                        selectedConditions + condition.key
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedConditions = if (checked) {
                                            selectedConditions + condition.key
                                        } else {
                                            selectedConditions - condition.key
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = AppColors.RedAccent,
                                        uncheckedColor = AppColors.Muted,
                                        checkmarkColor = AppColors.Bg
                                    )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = condition.name,
                                        color = if (isSelected) AppColors.RedAccent else AppColors.Text,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.showAll,
                                        color = AppColors.Teal,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clickable { inspectCondition = condition }
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Text(
                    text = strings.sensesManualHint,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DnDConstants.SENSE_KEYS.forEach { senseKey ->
                        val autoEntry = autoSenseMap[senseKey]
                        val autoCells = autoEntry?.rangeCells ?: 0
                        val manualCells = tempCustomSenses[senseKey] ?: 0
                        val effectiveCells = maxOf(autoCells, manualCells)
                        val isActive = effectiveCells > 0

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActive) AppColors.CardEquipped else AppColors.CardLight,
                            border = if (isActive) {
                                BorderStroke(1.dp, if (manualCells > autoCells) AppColors.Gold else AppColors.Teal)
                            } else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.senseName(senseKey),
                                        color = if (isActive) AppColors.Text else AppColors.Muted,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (autoEntry != null) {
                                        Text(
                                            text = "${strings.autoFromCompendiumTag}: ${autoEntry.sources.joinToString(", ")} (${distanceUnit.format(autoCells, strings = strings)})",
                                            color = AppColors.Teal,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                                StepIconButton("−", AppColors.Muted, size = 32.dp, onClick = {
                                    val next = (manualCells - 2).coerceAtLeast(0)
                                    tempCustomSenses = if (next == 0) {
                                        tempCustomSenses - senseKey
                                    } else {
                                        tempCustomSenses + (senseKey to next)
                                    }
                                })
                                Text(
                                    text = if (effectiveCells > 0) {
                                        distanceUnit.format(effectiveCells, strings = strings)
                                    } else {
                                        "—"
                                    },
                                    color = when {
                                        manualCells > autoCells -> AppColors.Gold
                                        autoCells > 0 -> AppColors.Teal
                                        else -> AppColors.Muted
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(56.dp)
                                )
                                StepIconButton("+", AppColors.Gold, size = 32.dp, onClick = {
                                    val base = maxOf(manualCells, autoCells)
                                    val next = (base + 2).coerceAtMost(120)
                                    tempCustomSenses = tempCustomSenses + (senseKey to next)
                                })
                            }
                        }
                    }
                }
            }

            else -> {
                Text(
                    text = strings.defensesManualHint,
                    color = AppColors.Muted,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                val allAutoRows = buildList {
                    autoResMap.values.forEach { add("${strings.damageTypeName(it.value)} (Res.) · ${it.sources.joinToString(", ")}") }
                    autoImmMap.values.forEach { add("${strings.damageTypeName(it.value)} (Imm.) · ${it.sources.joinToString(", ")}") }
                    autoVulnMap.values.forEach { add("${strings.damageTypeName(it.value)} (Vuln.) · ${it.sources.joinToString(", ")}") }
                    autoCondImmMap.values.forEach { add("${strings.conditionImmunityName(it.value)} (Imm.) · ${it.sources.joinToString(", ")}") }
                }
                if (allAutoRows.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AppColors.CardEquipped,
                        border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            allAutoRows.forEach { line ->
                                Text(
                                    text = "• $line",
                                    color = AppColors.Teal,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                DefenseChipSection(
                    title = strings.damageResistancesTitle,
                    keys = DnDConstants.DAMAGE_TYPES,
                    autoMap = autoResMap,
                    manualSet = tempResistances,
                    manualAccent = AppColors.Gold,
                    labelForKey = { strings.damageTypeName(it) },
                    onToggle = { key ->
                        tempResistances = if (key in tempResistances) tempResistances - key else tempResistances + key
                    }
                )
                Spacer(Modifier.height(10.dp))
                DefenseChipSection(
                    title = strings.damageImmunitiesTitle,
                    keys = DnDConstants.DAMAGE_TYPES,
                    autoMap = autoImmMap,
                    manualSet = tempImmunities,
                    manualAccent = AppColors.Gold,
                    labelForKey = { strings.damageTypeName(it) },
                    onToggle = { key ->
                        tempImmunities = if (key in tempImmunities) tempImmunities - key else tempImmunities + key
                    }
                )
                Spacer(Modifier.height(10.dp))
                DefenseChipSection(
                    title = strings.damageVulnerabilitiesTitle,
                    keys = DnDConstants.DAMAGE_TYPES,
                    autoMap = autoVulnMap,
                    manualSet = tempVulnerabilities,
                    manualAccent = AppColors.RedAccent,
                    labelForKey = { strings.damageTypeName(it) },
                    onToggle = { key ->
                        tempVulnerabilities = if (key in tempVulnerabilities) tempVulnerabilities - key else tempVulnerabilities + key
                    }
                )
                Spacer(Modifier.height(10.dp))
                DefenseChipSection(
                    title = strings.conditionImmunitiesTitle,
                    keys = DnDConstants.CONDITION_IMMUNITY_KEYS,
                    autoMap = autoCondImmMap,
                    manualSet = tempCondImmunities,
                    manualAccent = AppColors.Gold,
                    labelForKey = { strings.conditionImmunityName(it) },
                    onToggle = { key ->
                        tempCondImmunities = if (key in tempCondImmunities) tempCondImmunities - key else tempCondImmunities + key
                    }
                )
            }
        }
    }

    inspectCondition?.let { cond ->
        DetailsOverlayDialog(
            title = cond.name,
            subtitle = if (cond.key in selectedConditions) {
                strings.conditionActiveSubtitle
            } else {
                strings.conditionDefaultSubtitle
            },
            metadata = emptyList(),
            description = cond.effect,
            onDismiss = { inspectCondition = null }
        )
    }
}

@Composable
private fun DefenseChipSection(
    title: String,
    keys: List<String>,
    autoMap: Map<String, EffectiveDefenseEntry>,
    manualSet: Set<String>,
    manualAccent: Color,
    labelForKey: (String) -> String,
    onToggle: (String) -> Unit
) {
    Text(
        text = title,
        color = manualAccent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
    val rows = keys.chunked(3)
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        rows.forEach { rowKeys ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowKeys.forEach { key ->
                    val isAuto = key in autoMap
                    val isManual = key in manualSet
                    val accent = when {
                        isAuto -> AppColors.Teal
                        isManual -> manualAccent
                        else -> AppColors.Muted
                    }
                    Surface(
                        onClick = { if (!isAuto) onToggle(key) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isAuto || isManual) AppColors.CardEquipped else AppColors.CardLight,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isAuto || isManual) accent else AppColors.Muted.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = labelForKey(key),
                                color = accent,
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                fontWeight = if (isAuto || isManual) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = CenteredButtonTextStyle
                            )
                        }
                    }
                }
                repeat(3 - rowKeys.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
