package it.dnd.scheda.ui.tabs.spells

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.domain.rules.SpellDurationRules
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.ItemOptionsMenu
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
internal fun SpellbookCard(
    sheet: CharacterSheet,
    activeCaster: HitDieEntry,
    casterDisplayName: String,
    hasMultipleCasters: Boolean,
    characterCatalog: MergedCharacterCatalog = MergedCharacterCatalog(),
    showCompendiumButton: Boolean = true,
    sortedIndicesByLevel: Map<Int, List<Int>>,
    onUpdateSheet: (CharacterSheet) -> Unit,
    onAddSpell: () -> Unit,
    onAddFromCompendium: () -> Unit,
    onEditSpell: (Int, SpellItem) -> Unit,
    onDeleteSpell: (Int, SpellItem) -> Unit,
    onInspectSpell: (SpellItem) -> Unit
) {
    val strings = LocalStrings.current
    val activeClassSpellIndices = remember(sheet.spells, sheet.spellcastingClasses, activeCaster.id) {
        sheet.spells.indices.filter { idx ->
            CharacterRules.effectiveSpellCasterClassId(sheet, sheet.spells[idx]) == activeCaster.id
        }
    }
    var pendingConcentrationSpell by remember { mutableStateOf<SpellItem?>(null) }
    var castingSpell by remember { mutableStateOf<Pair<SpellItem, Boolean>?>(null) }

    val availableLevels = remember(sortedIndicesByLevel) {
        sortedIndicesByLevel.keys.sorted()
    }

    var selectedLevels by remember(sheet.id, activeCaster.id) { mutableStateOf(availableLevels.toSet()) }
    var knownLevelsSnapshot by remember(sheet.id, activeCaster.id) { mutableStateOf(availableLevels.toSet()) }

    LaunchedEffect(activeCaster.id, availableLevels) {
        val currentSet = availableLevels.toSet()
        val newlyAdded = currentSet - knownLevelsSnapshot
        selectedLevels = (selectedLevels intersect currentSet) + newlyAdded
        knownLevelsSnapshot = currentSet
    }

    var isEditingPrepared by remember(sheet.id, activeCaster.id) { mutableStateOf(false) }
    var tempCantripLimit by remember(sheet.id, activeCaster.id) {
        mutableIntStateOf(activeCaster.cantripLimit.coerceIn(0, 99))
    }
    var tempPreparedLimit by remember(sheet.id, activeCaster.id) {
        mutableIntStateOf(activeCaster.preparedSpellLimit.coerceIn(0, 99))
    }
    var tempPreparedBonus by remember(sheet.id, activeCaster.id) {
        mutableIntStateOf(activeCaster.preparedSpellBonus)
    }
    var tempSelectedIndices by remember(sheet.id, activeCaster.id) { mutableStateOf(setOf<Int>()) }

    val isPreparedCaster = activeCaster.isPreparedCaster
    val basePreparedLimit = CharacterRules.preparedSpellBaseLimit(sheet, activeCaster)
    val activePreparedBonus = if (isEditingPrepared) tempPreparedBonus else activeCaster.preparedSpellBonus

    val alwaysCantripsCount = remember(sheet.spells, activeClassSpellIndices) {
        activeClassSpellIndices.count { idx ->
            val sp = sheet.spells[idx]
            sp.level == 0 && sp.alwaysPrepared
        }
    }
    val currentCantripsCount = if (isEditingPrepared) {
        tempSelectedIndices.count { idx ->
            val sp = sheet.spells.getOrNull(idx)
            sp != null && sp.level == 0 && !sp.alwaysPrepared
        }
    } else {
        activeClassSpellIndices.count { idx ->
            val sp = sheet.spells[idx]
            sp.level == 0 && sp.cantripKnown && !sp.alwaysPrepared
        }
    }
    val alwaysPreparedCount = remember(sheet.spells, activeClassSpellIndices) {
        activeClassSpellIndices.count { idx ->
            val sp = sheet.spells[idx]
            sp.level > 0 && sp.alwaysPrepared
        }
    }
    val currentPreparedCount = if (isEditingPrepared) {
        tempSelectedIndices.count { idx ->
            val sp = sheet.spells.getOrNull(idx)
            sp != null && sp.level > 0 && !sp.alwaysPrepared
        }
    } else {
        activeClassSpellIndices.count { idx ->
            val sp = sheet.spells[idx]
            sp.level > 0 && sp.prepared && !sp.alwaysPrepared
        }
    }

    val knownCantripsCount = remember(sheet.spells, activeClassSpellIndices) {
        activeClassSpellIndices.count { idx ->
            val sp = sheet.spells[idx]
            sp.level == 0 && !sp.alwaysPrepared
        }
    }
    val knownLeveledSpellsCount = remember(sheet.spells, activeClassSpellIndices) {
        activeClassSpellIndices.count { idx ->
            val sp = sheet.spells[idx]
            sp.level > 0 && !sp.alwaysPrepared
        }
    }

    val cantripCardCount = if (isPreparedCaster) currentCantripsCount else knownCantripsCount
    val leveledCardCount = if (isPreparedCaster) currentPreparedCount else knownLeveledSpellsCount

    val displayCantripLimit = if (isEditingPrepared) tempCantripLimit else activeCaster.cantripLimit
    val displayPreparedLimit = if (isPreparedCaster) {
        maxOf(0, basePreparedLimit + activePreparedBonus)
    } else {
        if (isEditingPrepared) tempPreparedLimit else activeCaster.preparedSpellLimit
    }
    val cantripSubtitle = if (alwaysCantripsCount > 0) {
        strings.alwaysKnownSubtitle(alwaysCantripsCount)
    } else {
        null
    }
    val preparedSubtitle = if (isPreparedCaster) {
        strings.preparedBaseSubtitle(
            base = basePreparedLimit,
            bonusFormatted = if (activePreparedBonus != 0) CharacterRules.formatModifier(activePreparedBonus) else null,
            alwaysPreparedCount = alwaysPreparedCount
        )
    } else if (alwaysPreparedCount > 0) {
        strings.alwaysKnownSubtitle(alwaysPreparedCount)
    } else {
        null
    }

    val visibleLevels = remember(availableLevels, selectedLevels) {
        availableLevels.filter { it in selectedLevels }
    }

    val cardTitle = if (hasMultipleCasters) {
        strings.classSpellsTitle(casterDisplayName.uppercase(strings.locale))
    } else {
        strings.knownSpellsTitle
    }

    SectionCard(
        title = cardTitle,
        icon = "✧",
        accent = AppColors.Teal,
        actionLabel = if (isEditingPrepared) strings.saveUpper else strings.editUpper,
        actionColor = if (isEditingPrepared) AppColors.Gold else AppColors.Teal,
        onAction = {
            if (!isEditingPrepared) {
                tempCantripLimit = activeCaster.cantripLimit.coerceIn(0, 99)
                tempPreparedLimit = activeCaster.preparedSpellLimit.coerceIn(0, 99)
                tempPreparedBonus = activeCaster.preparedSpellBonus
                tempSelectedIndices = if (isPreparedCaster) {
                    activeClassSpellIndices.filter { idx ->
                        val sp = sheet.spells[idx]
                        if (sp.level == 0) (sp.cantripKnown && !sp.alwaysPrepared) else (sp.prepared && !sp.alwaysPrepared)
                    }.toSet()
                } else {
                    emptySet()
                }
                isEditingPrepared = true
            } else {
                val updatedSpells = if (isPreparedCaster) {
                    sheet.spells.mapIndexed { idx, sp ->
                        if (CharacterRules.effectiveSpellCasterClassId(sheet, sp) != activeCaster.id) {
                            sp
                        } else if (sp.alwaysPrepared) {
                            sp.copy(prepared = false, cantripKnown = false)
                        } else if (sp.level == 0) {
                            sp.copy(cantripKnown = idx in tempSelectedIndices, prepared = false)
                        } else {
                            sp.copy(prepared = idx in tempSelectedIndices, cantripKnown = false)
                        }
                    }
                } else {
                    sheet.spells
                }
                val sheetWithUpdatedLimits = if (isPreparedCaster) {
                    CharacterRules.updateCasterSpellLimits(
                        sheet = sheet,
                        casterClassId = activeCaster.id,
                        cantripLimit = tempCantripLimit,
                        preparedSpellBonus = tempPreparedBonus
                    )
                } else {
                    CharacterRules.updateCasterSpellLimits(
                        sheet = sheet,
                        casterClassId = activeCaster.id,
                        cantripLimit = tempCantripLimit,
                        preparedSpellLimit = tempPreparedLimit
                    )
                }
                onUpdateSheet(sheetWithUpdatedLimits.copy(spells = updatedSpells))
                isEditingPrepared = false
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            val isCompact = maxWidth < 360.dp
            val leveledTitle = if (isPreparedCaster) {
                if (isCompact) strings.preparedShortUpper else strings.preparedSpellsUpper
            } else {
                if (isCompact) strings.knownShortUpper else strings.knownSpellsUpper
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
            ) {
                SpellLimitCard(
                    title = strings.cantripsUpper,
                    currentCount = cantripCardCount,
                    maxLimit = displayCantripLimit,
                    accent = AppColors.Teal,
                    isEditing = isEditingPrepared,
                    overLimitMessage = { excess -> strings.overLimitMessage(excess) },
                    showOverLimitOnlyWhenEditing = false,
                    onMaxLimitChange = { tempCantripLimit = it },
                    subtitle = cantripSubtitle,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                SpellLimitCard(
                    title = leveledTitle,
                    currentCount = leveledCardCount,
                    maxLimit = displayPreparedLimit,
                    accent = AppColors.Gold,
                    isEditing = isEditingPrepared,
                    overLimitMessage = { excess -> strings.overLimitMessage(excess) },
                    showOverLimitOnlyWhenEditing = false,
                    onMaxLimitChange = { newLimit ->
                        if (isPreparedCaster) {
                            tempPreparedBonus = newLimit - basePreparedLimit
                        } else {
                            tempPreparedLimit = newLimit
                        }
                    },
                    subtitle = preparedSubtitle,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        if (activeClassSpellIndices.isEmpty()) {
            Text(
                text = if (hasMultipleCasters) {
                    strings.noSpellsForClass(casterDisplayName)
                } else {
                    strings.noSpellsAdded
                },
                color = AppColors.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else {
            val levelScrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .touchHorizontalScroll(levelScrollState)
                ) {
                availableLevels.forEach { lvl ->
                    val isSelected = lvl in selectedLevels
                    val count = sortedIndicesByLevel[lvl]?.size ?: 0
                    val btnAccent = if (lvl == 0) AppColors.Gold else AppColors.Teal
                    val shortLabel = strings.spellLevelLabel(lvl).uppercase(strings.locale)

                    Surface(
                        onClick = {
                            selectedLevels = if (isSelected) {
                                selectedLevels - lvl
                            } else {
                                selectedLevels + lvl
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) btnAccent else Color.Transparent
                        ),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "$shortLabel ($count)",
                                color = if (isSelected) btnAccent else AppColors.Muted,
                                fontSize = 11.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = CenteredTagTextStyle
                            )
                        }
                    }
                }
                }
                DesktopHorizontalScrollbar(
                    scrollState = levelScrollState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }

            if (visibleLevels.isEmpty()) {
                Text(
                    text = strings.noLevelSelectedMessage,
                    color = AppColors.Muted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            } else {
                val showLevelHeaders = visibleLevels.size > 1

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    val columns = when {
                        maxWidth >= 980.dp -> 3
                        maxWidth >= 560.dp -> 2
                        else -> 1
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        visibleLevels.forEach { lvl ->
                            val indices = sortedIndicesByLevel[lvl].orEmpty()
                            val rows = indices.chunked(columns)

                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (showLevelHeaders) {
                                    Text(
                                        text = "${strings.spellLevelLabel(lvl).uppercase(strings.locale)} (${indices.size})",
                                        color = if (lvl == 0) AppColors.Gold else AppColors.Teal,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                }

                                rows.forEach { rowIndices ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max)
                                    ) {
                                        rowIndices.forEach { idx ->
                                            val spell = sheet.spells[idx]
                                            val isCantrip = spell.level == 0
                                            val isAlwaysPrepared = spell.alwaysPrepared
                                            val canTogglePrepared = isPreparedCaster && !isAlwaysPrepared
                                            val isSelected = if (!canTogglePrepared) {
                                                false
                                            } else if (isEditingPrepared) {
                                                idx in tempSelectedIndices
                                            } else {
                                                if (isCantrip) spell.cantripKnown else spell.prepared
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            ) {
                                                val isTrackedActive = SpellDurationRules.isSpellActive(sheet, spell)
                                                key(spell.id.ifBlank { "spell_$idx" }) {
                                                    SpellCardItem(
                                                        spell = spell,
                                                        isSelected = isSelected,
                                                        isAlwaysPrepared = isAlwaysPrepared,
                                                        isPreparedCaster = isPreparedCaster,
                                                        isEditingPrepared = isEditingPrepared,
                                                        canTogglePrepared = canTogglePrepared,
                                                        isTrackedActive = isTrackedActive,
                                                        modifier = Modifier.fillMaxHeight(),
                                                        onToggleChecked = { checked ->
                                                            if (!canTogglePrepared) return@SpellCardItem
                                                            tempSelectedIndices = if (!checked) {
                                                                tempSelectedIndices - idx
                                                            } else {
                                                                tempSelectedIndices + idx
                                                            }
                                                        },
                                                        onToggleActive = {
                                                            if (isTrackedActive) {
                                                                onUpdateSheet(SpellDurationRules.stopTrackingSpell(sheet, spell))
                                                            } else {
                                                                val existingConc = sheet.activeConcentration
                                                                if (spell.concentration && existingConc != null &&
                                                                    !existingConc.spellName.equals(spell.name.trim(), ignoreCase = true)
                                                                ) {
                                                                    pendingConcentrationSpell = spell
                                                                } else {
                                                                    onUpdateSheet(
                                                                        SpellDurationRules.startTrackingSpell(
                                                                            sheet = sheet,
                                                                            spell = spell,
                                                                            asConcentration = spell.concentration
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                        },
                                                        onCastSpell = { ritualOnly -> castingSpell = spell to ritualOnly },
                                                        onEdit = { onEditSpell(idx, spell) },
                                                        onDelete = { onDeleteSpell(idx, spell) },
                                                        onInspect = { onInspectSpell(spell) }
                                                    )
                                                }
                                            }
                                        }
                                        repeat(columns - rowIndices.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!isEditingPrepared) {
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (showCompendiumButton) {
                    SmallActionButton(
                        label = strings.addFromCompendiumUpper,
                        color = AppColors.Gold,
                        onClick = onAddFromCompendium,
                        modifier = Modifier.weight(1f),
                        height = 48.dp
                    )
                }
                SmallActionButton(
                    label = if (hasMultipleCasters) {
                        strings.addSpellForClassUpper(casterDisplayName.uppercase(strings.locale))
                    } else {
                        strings.addSpellUpper
                    },
                    color = AppColors.Teal,
                    onClick = onAddSpell,
                    modifier = Modifier.weight(1f),
                    height = 48.dp
                )
            }
        }
    }

    pendingConcentrationSpell?.let { nextSpell ->
        val oldName = sheet.activeConcentration?.spellName.orEmpty()
        AlertDialog(
            onDismissRequest = { pendingConcentrationSpell = null },
            containerColor = AppColors.Card,
            title = {
                Text(
                    text = strings.replaceConcentrationTitle,
                    color = AppColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.replaceConcentrationMessage(oldName, nextSpell.name),
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSheet(
                        SpellDurationRules.startTrackingSpell(
                            sheet = sheet,
                            spell = nextSpell,
                            asConcentration = true
                        )
                    )
                    pendingConcentrationSpell = null
                }) {
                    Text(strings.replaceUpper, color = AppColors.Gold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConcentrationSpell = null }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }

    castingSpell?.let { (sp, ritualOnly) ->
        CastSpellDialog(
            sheet = sheet,
            spell = sp,
            characterCatalog = characterCatalog,
            ritualOnly = ritualOnly,
            onCast = { method ->
                onUpdateSheet(SpellDurationRules.castSpell(sheet, sp, method, characterCatalog))
                castingSpell = null
            },
            onDismiss = { castingSpell = null }
        )
    }
}

@Composable
private fun SpellLimitCard(
    title: String,
    currentCount: Int,
    maxLimit: Int,
    accent: Color,
    isEditing: Boolean,
    overLimitMessage: (Int) -> String,
    showOverLimitOnlyWhenEditing: Boolean,
    onMaxLimitChange: (Int) -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val isOverLimit = currentCount > maxLimit
    val effectiveAccent = if (isOverLimit) AppColors.RedAccent else accent
    val progress = when {
        maxLimit > 0 -> (currentCount.toFloat() / maxLimit.toFloat()).coerceIn(0f, 1f)
        currentCount > 0 -> 1f
        else -> 0f
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isEditing) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = if (isEditing || isOverLimit) 1.5.dp else 1.dp,
            color = when {
                isOverLimit -> AppColors.RedAccent
                isEditing -> accent.copy(alpha = 0.7f)
                else -> accent.copy(alpha = 0.25f)
            }
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = title,
                color = effectiveAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = currentCount.toString(),
                    color = effectiveAccent,
                    fontSize = 26.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = " / $maxLimit",
                    color = if (isEditing) AppColors.Text else AppColors.Muted,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AppColors.Card)
            ) {
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(50))
                            .background(effectiveAccent)
                    )
                }
            }

            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (isEditing) {
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LimitStepButton(
                        symbol = "−",
                        color = AppColors.Muted,
                        onClick = { if (maxLimit > 0) onMaxLimitChange(maxLimit - 1) },
                        modifier = Modifier.weight(1f)
                    )
                    LimitStepButton(
                        symbol = "+",
                        color = accent,
                        onClick = { if (maxLimit < 99) onMaxLimitChange(maxLimit + 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isOverLimit && (!showOverLimitOnlyWhenEditing || isEditing)) {
                Text(
                    text = overLimitMessage(currentCount - maxLimit),
                    color = AppColors.RedAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun LimitStepButton(
    symbol: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = AppColors.Card,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier.height(32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = symbol,
                color = color,
                fontSize = 16.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = CenteredTagTextStyle
            )
        }
    }
}

@Composable
private fun SpellCardItem(
    spell: SpellItem,
    isSelected: Boolean,
    isAlwaysPrepared: Boolean,
    isPreparedCaster: Boolean,
    isEditingPrepared: Boolean,
    canTogglePrepared: Boolean,
    isTrackedActive: Boolean,
    modifier: Modifier = Modifier,
    onToggleChecked: (Boolean) -> Unit,
    onToggleActive: () -> Unit,
    onCastSpell: (ritualOnly: Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInspect: () -> Unit
) {
    val strings = LocalStrings.current
    val isCantrip = spell.level == 0
    val highlighted = isAlwaysPrepared || (canTogglePrepared && !isEditingPrepared && isSelected)
    val highlightColor = if (isAlwaysPrepared) AppColors.Gold else AppColors.Teal
    val parsedDuration = remember(spell.duration, spell.description) {
        SpellDurationRules.parseDuration(spell.duration, spell.description)
    }
    val canTrack = spell.concentration || (parsedDuration.label.isNotBlank() && !parsedDuration.isInstantaneous)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) AppColors.CardEquipped else AppColors.CardLight,
        border = when {
            isTrackedActive && spell.concentration -> BorderStroke(1.5.dp, AppColors.Gold)
            isTrackedActive -> BorderStroke(1.5.dp, AppColors.Teal)
            highlighted -> BorderStroke(1.dp, highlightColor)
            else -> null
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isEditingPrepared && canTogglePrepared) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = onToggleChecked,
                        colors = CheckboxDefaults.colors(
                            checkedColor = AppColors.Teal,
                            uncheckedColor = AppColors.Muted,
                            checkmarkColor = AppColors.Bg
                        )
                    )
                }

                Text(
                    text = spell.name,
                    color = if (highlighted) highlightColor else AppColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                if (spell.concentration) {
                    SpellTagBadge("C", AppColors.Gold)
                    Spacer(Modifier.width(6.dp))
                }
                if (spell.ritual) {
                    SpellTagBadge("R", AppColors.Teal)
                    Spacer(Modifier.width(6.dp))
                }

                if (!isEditingPrepared) {
                    ItemOptionsMenu(onEdit = onEdit, onDelete = onDelete)
                }
            }

            val schoolAndDuration = buildString {
                if (spell.school.isNotBlank()) append(strings.spellSchoolName(spell.school))
                if (parsedDuration.label.isNotBlank() && !parsedDuration.isInstantaneous) {
                    if (isNotEmpty()) append(" · ")
                    append(parsedDuration.label)
                }
            }
            if (schoolAndDuration.isNotBlank()) {
                Text(
                    text = schoolAndDuration,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            if (highlighted) {
                Text(
                    text = when {
                        isAlwaysPrepared -> if (isPreparedCaster && !isCantrip) strings.tagAlwaysPrepared else strings.tagAlwaysKnown
                        isCantrip -> strings.tagKnown
                        else -> strings.tagPrepared
                    },
                    color = highlightColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            val canCastNormal = !isPreparedCaster || isSelected || isAlwaysPrepared
            val ritualOnlyCast = !canCastNormal && spell.ritual
            val showCastButton = !isEditingPrepared && !isCantrip && (canCastNormal || ritualOnlyCast)
            val showCantripTrackButton = !isEditingPrepared && isCantrip && canTrack
            val showStopActiveForLeveled = !isEditingPrepared && !isCantrip && isTrackedActive

            if (showCastButton || showCantripTrackButton || showStopActiveForLeveled || spell.description.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    if (showCastButton) {
                        val castAccent = if (ritualOnlyCast) AppColors.Teal else if (spell.concentration) AppColors.Gold else AppColors.Teal
                        Surface(
                            onClick = { onCastSpell(ritualOnlyCast) },
                            shape = RoundedCornerShape(7.dp),
                            color = castAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, castAccent.copy(alpha = 0.70f)),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxHeight().padding(horizontal = 9.dp)
                            ) {
                                Text(
                                    text = if (ritualOnlyCast) strings.castRitualUpper else strings.castSpellUpper,
                                    color = castAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = CenteredTagTextStyle
                                )
                            }
                        }
                    }
                    if (showStopActiveForLeveled || showCantripTrackButton) {
                        val activeAccent = if (spell.concentration) AppColors.Gold else AppColors.Teal
                        val pillColor = if (isTrackedActive) activeAccent else AppColors.Muted
                        Surface(
                            onClick = onToggleActive,
                            shape = RoundedCornerShape(7.dp),
                            color = if (isTrackedActive) activeAccent.copy(alpha = 0.16f) else AppColors.Card,
                            border = BorderStroke(1.dp, pillColor.copy(alpha = if (isTrackedActive) 0.75f else 0.45f)),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = when {
                                        isTrackedActive -> strings.activeSpellUpper
                                        spell.concentration -> strings.concentrateUpper
                                        else -> strings.trackSpellUpper
                                    },
                                    color = pillColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = CenteredTagTextStyle
                                )
                            }
                        }
                    }
                    if (spell.description.isNotBlank()) {
                        Text(
                            text = strings.description,
                            color = AppColors.Teal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(onClick = onInspect)
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SpellTagBadge(letter: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent),
        modifier = Modifier.size(24.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = letter,
                color = accent,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = CenteredTagTextStyle
            )
        }
    }
}
