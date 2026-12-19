package it.dnd.scheda.ui.tabs.spells

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import it.dnd.scheda.domain.model.SpellSlot
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.domain.rules.SpellcastingProgression
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
internal fun SpellSlotsCard(
    sheet: CharacterSheet,
    characterCatalog: MergedCharacterCatalog,
    onSaveAllSlots: (
        slots: Map<String, SpellSlot>,
        slotMaxBonuses: Map<String, Int>,
        pactSlotMaxBonus: Int,
        pactSlotMaxOverride: Int?
    ) -> Unit,
    onUpdateSlot: (level: Int, updated: SpellSlot) -> Unit,
    onUpdatePactUsed: (Int) -> Unit,
    onToggleArcanum: (level: Int, used: Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val slots = sheet.slots
    val hasAutoTrackedSlots = remember(sheet.effectiveHitDice, sheet.autoSyncCompendium, characterCatalog) {
        SpellcastingProgression.hasAutoTrackedSpellSlots(sheet, characterCatalog)
    }
    val baseSlots = remember(sheet.effectiveHitDice, characterCatalog, hasAutoTrackedSlots) {
        if (hasAutoTrackedSlots) {
            SpellcastingProgression.computeBaseSpellSlots(sheet.effectiveHitDice, characterCatalog)
        } else {
            emptyMap()
        }
    }
    val basePactInfo = remember(sheet.effectiveHitDice, characterCatalog) {
        SpellcastingProgression.pactMagicInfo(sheet.effectiveHitDice, characterCatalog)
    }
    val pactInfo = remember(
        sheet.effectiveHitDice,
        sheet.pactSlotMaxBonus,
        sheet.pactSlotMaxOverride,
        sheet.autoSyncCompendium,
        characterCatalog
    ) {
        SpellcastingProgression.effectivePactMagicInfo(sheet, characterCatalog)
    }
    val arcanumLevels = remember(sheet.effectiveHitDice, characterCatalog) {
        SpellcastingProgression.mysticArcanumLevels(sheet.effectiveHitDice, characterCatalog)
    }
    val hasStandardCaster = remember(sheet.spellcastingClasses, characterCatalog) {
        sheet.spellcastingClasses.any {
            SpellcastingProgression.canonicalClassId(it.className, characterCatalog) != "warlock"
        }
    }
    val showStandardGrid = hasStandardCaster || (pactInfo == null && slots.values.any { it.max > 0 })

    var isEditing by remember { mutableStateOf(false) }
    var tempMaxSlots by remember {
        mutableStateOf((1..9).associateWith { maxOf(0, slots[it.toString()]?.max ?: 0) })
    }
    var tempPactMax by remember { mutableIntStateOf(pactInfo?.maxSlots ?: 0) }

    SectionCard(
        title = strings.spellSlotsTitle,
        icon = "✧",
        accent = AppColors.Gold,
        actionLabel = if (isEditing) strings.saveUpper else strings.editUpper,
        actionColor = if (isEditing) AppColors.Teal else AppColors.Gold,
        onAction = {
            if (!isEditing) {
                tempMaxSlots = (1..9).associateWith { maxOf(0, slots[it.toString()]?.max ?: 0) }
                tempPactMax = pactInfo?.maxSlots ?: 0
                isEditing = true
            } else {
                val nextSlots = (1..9).associate { lvl ->
                    val newMax = (tempMaxSlots[lvl] ?: 0).coerceIn(0, 99)
                    val oldUsed = slots[lvl.toString()]?.used ?: 0
                    lvl.toString() to SpellSlot(max = newMax, used = oldUsed.coerceIn(0, newMax))
                }
                val nextBonuses: Map<String, Int>
                val nextPactBonus: Int
                val nextPactOverride: Int?
                if (hasAutoTrackedSlots) {
                    nextBonuses = (1..9).mapNotNull { lvl ->
                        val delta = (tempMaxSlots[lvl] ?: 0).coerceIn(0, 99) - (baseSlots[lvl] ?: 0)
                        if (delta != 0) lvl.toString() to delta else null
                    }.toMap()
                    nextPactBonus = if (basePactInfo != null) {
                        tempPactMax.coerceIn(0, 99) - basePactInfo.maxSlots
                    } else {
                        0
                    }
                    nextPactOverride = null
                } else {
                    nextBonuses = emptyMap()
                    nextPactBonus = 0
                    nextPactOverride = if (basePactInfo != null) {
                        val clampedPactMax = tempPactMax.coerceIn(0, 99)
                        if (clampedPactMax != basePactInfo.maxSlots) clampedPactMax else null
                    } else {
                        sheet.pactSlotMaxOverride
                    }
                }
                onSaveAllSlots(nextSlots, nextBonuses, nextPactBonus, nextPactOverride)
                isEditing = false
            }
        }
    ) {
        if (pactInfo != null) {
            val pactUsed = sheet.pactSlotUsed.coerceIn(0, pactInfo.maxSlots)
            val pactRemaining = (pactInfo.maxSlots - pactUsed).coerceAtLeast(0)
            val pactDelta = if (hasAutoTrackedSlots && basePactInfo != null) {
                (if (isEditing) tempPactMax else pactInfo.maxSlots) - basePactInfo.maxSlots
            } else {
                0
            }
            val pactBorderColor = when {
                pactDelta > 0 -> AppColors.Gold
                pactDelta < 0 -> AppColors.RedAccent
                isEditing -> AppColors.Gold
                else -> AppColors.Gold.copy(alpha = 0.55f)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppColors.CardEquipped,
                border = BorderStroke(
                    width = if (isEditing || pactDelta != 0) 1.5.dp else 1.dp,
                    color = pactBorderColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.pactMagicTitle,
                            color = AppColors.Gold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = if (isEditing) {
                                strings.spellSlotMaxShort(pactInfo.slotLevel)
                            } else {
                                strings.pactMagicSubtitle(pactInfo.slotLevel, strings.shortRestButton)
                            },
                            color = if (isEditing) AppColors.Gold else AppColors.Muted,
                            fontSize = 11.5.sp
                        )
                        if (pactDelta != 0 && basePactInfo != null) {
                            Text(
                                text = strings.spellSlotBaseDelta(
                                    basePactInfo.maxSlots,
                                    CharacterRules.formatModifier(pactDelta)
                                ),
                                color = if (pactDelta > 0) AppColors.Gold else AppColors.RedAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = if (isEditing) tempPactMax.toString() else "$pactRemaining / ${pactInfo.maxSlots}",
                        color = AppColors.Gold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    SlotStepButton(
                        symbol = "−",
                        color = AppColors.Muted,
                        onClick = {
                            if (isEditing) {
                                if (tempPactMax > 0) tempPactMax -= 1
                            } else if (pactUsed < pactInfo.maxSlots) {
                                onUpdatePactUsed(pactUsed + 1)
                            }
                        },
                        modifier = Modifier.width(34.dp)
                    )
                    SlotStepButton(
                        symbol = "+",
                        color = AppColors.Gold,
                        onClick = {
                            if (isEditing) {
                                if (tempPactMax < 99) tempPactMax += 1
                            } else if (pactUsed > 0) {
                                onUpdatePactUsed(pactUsed - 1)
                            }
                        },
                        modifier = Modifier.width(34.dp)
                    )
                }
            }
        }

        if (arcanumLevels.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppColors.CardLight,
                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.40f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (showStandardGrid || isEditing) 10.dp else 0.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = strings.mysticArcanumTitle,
                        color = AppColors.Teal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = strings.mysticArcanumSubtitle,
                        color = AppColors.Muted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        arcanumLevels.forEach { lvl ->
                            val isUsed = sheet.mysticArcanumUsed[lvl] == true
                            val chipAccent = if (isUsed) AppColors.Muted else AppColors.Teal
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isUsed) AppColors.Card else AppColors.CardEquipped,
                                border = BorderStroke(1.dp, chipAccent.copy(alpha = if (isUsed) 0.35f else 0.75f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onToggleArcanum(lvl, !isUsed) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = "${lvl}°",
                                        color = chipAccent,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isUsed) strings.arcanumUsedShort else strings.arcanumAvailableShort,
                                        color = chipAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showStandardGrid || isEditing) {
            if (pactInfo != null) {
                Text(
                    text = strings.standardSlotsHeader,
                    color = AppColors.Teal,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            val hasAnyBaseDelta = isEditing && hasAutoTrackedSlots && (
                (1..9).any { lvl -> (tempMaxSlots[lvl] ?: 0) != (baseSlots[lvl] ?: 0) } ||
                    (basePactInfo != null && tempPactMax != basePactInfo.maxSlots)
                )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = if (isEditing) strings.spellSlotsEditHint else strings.spellSlotsViewHint,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                if (hasAnyBaseDelta) {
                    Surface(
                        onClick = {
                            tempMaxSlots = (1..9).associateWith { baseSlots[it] ?: 0 }
                            tempPactMax = basePactInfo?.maxSlots ?: 0
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = AppColors.Teal.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = strings.resetSlotsBaseUpper,
                            color = AppColors.Teal,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            for (row in 0 until 3) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .padding(bottom = if (row < 2) 8.dp else 0.dp)
                ) {
                    for (col in 0 until 3) {
                        val lvl = row * 3 + col + 1
                        val slot = slots[lvl.toString()] ?: SpellSlot()
                        val tempMax = tempMaxSlots[lvl] ?: maxOf(0, slot.max)

                        SpellSlotCell(
                            level = lvl,
                            slot = slot,
                            isEditing = isEditing,
                            tempMax = tempMax,
                            baseMax = if (hasAutoTrackedSlots) (baseSlots[lvl] ?: 0) else null,
                            onChangeTempMax = { newMax ->
                                tempMaxSlots = tempMaxSlots.toMutableMap().apply {
                                    put(lvl, newMax.coerceIn(0, 99))
                                }
                            },
                            onUpdate = { onUpdateSlot(lvl, it) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpellSlotCell(
    level: Int,
    slot: SpellSlot,
    isEditing: Boolean,
    tempMax: Int,
    baseMax: Int?,
    onChangeTempMax: (Int) -> Unit,
    onUpdate: (SpellSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val max = maxOf(0, slot.max)
    val used = slot.used.coerceIn(0, max)
    val remaining = max - used
    val delta = if (baseMax != null) (if (isEditing) tempMax else max) - baseMax else 0
    val hasDelta = baseMax != null && delta != 0
    val deltaColor = if (delta > 0) AppColors.Gold else AppColors.RedAccent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .background(
                color = if (isEditing) AppColors.CardEquipped else AppColors.CardLight,
                shape = RoundedCornerShape(12.dp)
            )
            .then(
                if (hasDelta) {
                    Modifier.border(1.dp, deltaColor.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isEditing) tempMax.toString() else remaining.toString(),
                color = if (isEditing) AppColors.Gold else AppColors.Teal,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isEditing) strings.spellSlotMaxShort(level) else strings.spellSlotLevel(level),
                color = AppColors.Muted,
                fontSize = 10.sp
            )
            if (hasDelta) {
                Text(
                    text = strings.spellSlotBaseDelta(baseMax, CharacterRules.formatModifier(delta)),
                    color = deltaColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isEditing) {
                SlotStepButton(
                    symbol = "−",
                    color = AppColors.Muted,
                    onClick = { if (tempMax > 0) onChangeTempMax(tempMax - 1) },
                    modifier = Modifier.weight(1f)
                )
                SlotStepButton(
                    symbol = "+",
                    color = AppColors.Gold,
                    onClick = { if (tempMax < 99) onChangeTempMax(tempMax + 1) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                SlotStepButton(
                    symbol = "−",
                    color = AppColors.Muted,
                    onClick = { if (max > 0 && used < max) onUpdate(SpellSlot(max = max, used = used + 1)) },
                    modifier = Modifier.weight(1f)
                )
                SlotStepButton(
                    symbol = "+",
                    color = AppColors.Teal,
                    onClick = { if (max > 0 && used > 0) onUpdate(SpellSlot(max = max, used = used - 1)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SlotStepButton(
    symbol: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = AppColors.Card,
        modifier = modifier.height(28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = symbol,
                color = color,
                fontSize = 14.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = CenteredTagTextStyle
            )
        }
    }
}
