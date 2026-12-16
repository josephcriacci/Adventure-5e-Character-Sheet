package it.dnd.scheda.ui.tabs.spells

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.sortedIndicesWhere
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

internal val CenteredTagTextStyle = TextStyle(
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@Composable
fun SpellsTabContent(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit = DistanceUnit.FEET,
    spellCompendiums: List<SpellCompendium> = emptyList(),
    characterCompendiums: List<CharacterCompendium> = emptyList(),
    onImportCompendium: () -> Unit = {},
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val characterCatalog = remember(characterCompendiums) {
        CharacterCompendiumSync.mergeCatalog(characterCompendiums)
    }
    val spellcastingClasses = sheet.spellcastingClasses
    if (spellcastingClasses.isEmpty()) {
        NotASpellcasterCard()
        return
    }

    val currentSheet by rememberUpdatedState(sheet)
    val currentOnUpdateSheet by rememberUpdatedState(onUpdateSheet)

    var selectedCasterId by remember(sheet.id) {
        mutableStateOf(spellcastingClasses.first().id)
    }

    LaunchedEffect(spellcastingClasses) {
        if (spellcastingClasses.none { it.id == selectedCasterId }) {
            selectedCasterId = spellcastingClasses.first().id
        }
    }

    val activeCasterIndex = spellcastingClasses.indexOfFirst { it.id == selectedCasterId }.let {
        if (it >= 0) it else 0
    }
    val activeCaster = spellcastingClasses[activeCasterIndex]
    val activeCasterName = CharacterRules.casterClassDisplayName(activeCaster, activeCasterIndex, strings)
    val hasMultipleCasters = spellcastingClasses.size > 1

    var editingSpell by remember { mutableStateOf<Pair<Int, SpellItem>?>(null) }
    var inspectSpell by remember { mutableStateOf<SpellItem?>(null) }
    var showCompendiumDialog by remember { mutableStateOf(false) }

    val sortedIndicesByLevel = remember(
        sheet.spells,
        spellcastingClasses,
        activeCaster.id,
        activeCaster.isPreparedCaster,
        strings.language
    ) {
        (0..9).associateWith { lvl ->
            val baseSorted = sheet.spells.sortedIndicesWhere({ it.name }, strings.locale) { spell ->
                spell.level == lvl &&
                    CharacterRules.effectiveSpellCasterClassId(sheet, spell) == activeCaster.id
            }
            val (preparedOrKnown, unprepared) = baseSorted.partition { idx ->
                if (!activeCaster.isPreparedCaster) {
                    false
                } else {
                    val spell = sheet.spells[idx]
                    if (spell.level == 0) {
                        spell.alwaysPrepared || spell.cantripKnown
                    } else {
                        spell.alwaysPrepared || spell.prepared
                    }
                }
            }
            preparedOrKnown + unprepared
        }.filterValues { it.isNotEmpty() }
    }

    fun deleteSpell(index: Int, spell: SpellItem) {
        val list = currentSheet.spells.toMutableList()
        val targetIdx = if (spell.id.isNotBlank()) {
            list.indexOfFirst { it.id == spell.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list.removeAt(targetIdx)
            currentOnUpdateSheet(currentSheet.copy(spells = list))
        }
    }

    fun saveSpell(index: Int, saved: SpellItem) {
        val normalized = saved.copy(
            id = saved.id.ifBlank { UUID.randomUUID().toString() },
            casterClassId = saved.casterClassId.ifBlank { activeCaster.id }
        )
        val list = currentSheet.spells.toMutableList()
        if (index < 0) {
            list.add(normalized)
        } else {
            val targetIdx = if (normalized.id.isNotBlank()) {
                list.indexOfFirst { it.id == normalized.id }.takeIf { it >= 0 } ?: index
            } else {
                index
            }
            if (targetIdx in list.indices) {
                list[targetIdx] = normalized
            }
        }
        selectedCasterId = normalized.casterClassId
        currentOnUpdateSheet(currentSheet.copy(spells = list))
    }

    val statsBlock: @Composable () -> Unit = {
        SpellStatsCard(
            sheet = sheet,
            caster = activeCaster,
            casterDisplayName = activeCasterName,
            showClassName = hasMultipleCasters || activeCaster.className.isNotBlank()
        )
    }

    val slotsBlock: @Composable () -> Unit = {
        SpellSlotsCard(
            sheet = sheet,
            characterCatalog = characterCatalog,
            onSaveAllSlots = { nextSlots ->
                currentOnUpdateSheet(currentSheet.copy(slots = nextSlots))
            },
            onUpdateSlot = { level, updatedSlot ->
                val next = currentSheet.slots.toMutableMap().apply {
                    put(level.toString(), updatedSlot)
                }
                currentOnUpdateSheet(currentSheet.copy(slots = next))
            },
            onUpdatePactUsed = { nextUsed ->
                currentOnUpdateSheet(currentSheet.copy(pactSlotUsed = maxOf(0, nextUsed)))
            },
            onToggleArcanum = { lvl, used ->
                val nextArc = currentSheet.mysticArcanumUsed.toMutableMap().apply {
                    if (used) put(lvl, true) else remove(lvl)
                }
                currentOnUpdateSheet(currentSheet.copy(mysticArcanumUsed = nextArc))
            }
        )
    }

    val spellbookBlock: @Composable () -> Unit = {
        SpellbookCard(
            sheet = sheet,
            activeCaster = activeCaster,
            casterDisplayName = activeCasterName,
            hasMultipleCasters = hasMultipleCasters,
            showCompendiumButton = spellCompendiums.isNotEmpty(),
            sortedIndicesByLevel = sortedIndicesByLevel,
            onUpdateSheet = { currentOnUpdateSheet(it) },
            onAddSpell = { editingSpell = -1 to SpellItem(name = strings.defaultSpellName, casterClassId = activeCaster.id) },
            onAddFromCompendium = { showCompendiumDialog = true },
            onEditSpell = { idx, spell ->
                val resolvedSpell = spell.copy(
                    casterClassId = CharacterRules.effectiveSpellCasterClassId(sheet, spell)
                )
                editingSpell = idx to resolvedSpell
            },
            onDeleteSpell = ::deleteSpell,
            onInspectSpell = { inspectSpell = it }
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (hasMultipleCasters) {
            CasterClassSwitcherBar(
                casters = spellcastingClasses,
                selectedCasterId = activeCaster.id,
                onSelect = { selectedCasterId = it }
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isPhone = maxWidth < 720.dp

            if (isPhone) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    statsBlock()
                    slotsBlock()
                    spellbookBlock()
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(0.38f)
                    ) {
                        statsBlock()
                        slotsBlock()
                    }
                    Box(modifier = Modifier.weight(0.62f)) {
                        spellbookBlock()
                    }
                }
            }
        }
    }

    editingSpell?.let { (index, spell) ->
        SpellFormDialog(
            initialSpell = spell,
            spellcastingClasses = spellcastingClasses,
            defaultCasterClassId = activeCaster.id,
            isNew = index < 0,
            onDismiss = { editingSpell = null },
            onSave = { saved ->
                saveSpell(index, saved)
                editingSpell = null
            }
        )
    }

    if (showCompendiumDialog) {
        val existingSpellNamesLower = remember(sheet.spells, activeCaster.id, strings.language) {
            sheet.spells
                .filter { CharacterRules.effectiveSpellCasterClassId(sheet, it) == activeCaster.id }
                .map { it.name.trim().lowercase(strings.locale) }
                .toSet()
        }
        val matchedClass = remember(characterCatalog, activeCaster.className) {
            characterCatalog.findClassByName(activeCaster.className)
        }
        val matchedSub = remember(characterCatalog, matchedClass, activeCaster.subclassName) {
            characterCatalog.findSubclass(matchedClass, activeCaster.subclassName)
        }
        val matchedVariant = remember(characterCatalog, matchedSub, activeCaster.subclassVariant) {
            characterCatalog.findSubclassVariant(matchedSub, activeCaster.subclassVariant)
        }
        val combinedExpandedSpells = remember(matchedSub, matchedVariant) {
            (matchedSub?.expandedSpellList.orEmpty() + matchedVariant?.expandedSpellList.orEmpty()).distinct()
        }
        SpellCompendiumDialog(
            compendiums = spellCompendiums,
            activeCasterClassName = activeCaster.className,
            activeCasterSubclassName = matchedSub?.name ?: activeCaster.subclassName,
            expandedSpellList = combinedExpandedSpells,
            expandedSpellClasses = matchedSub?.expandedSpellClasses.orEmpty(),
            existingSpellNamesLower = existingSpellNamesLower,
            distanceUnit = distanceUnit,
            onAddSpell = { compendiumSpell ->
                saveSpell(-1, compendiumSpell.toSpellItem(casterClassId = activeCaster.id))
            },
            onImportCompendium = onImportCompendium,
            onDismiss = { showCompendiumDialog = false }
        )
    }

    inspectSpell?.let { spell ->
        val effectiveId = CharacterRules.effectiveSpellCasterClassId(sheet, spell)
        val idx = spellcastingClasses.indexOfFirst { it.id == effectiveId }.coerceAtLeast(0)
        val spellCaster = spellcastingClasses[idx]
        val casterLabel = if (hasMultipleCasters) {
            CharacterRules.casterClassDisplayName(spellCaster, idx, strings)
        } else {
            null
        }
        SpellDetailsDialog(
            spell = spell,
            casterClassName = casterLabel,
            isPreparedCaster = spellCaster.isPreparedCaster,
            distanceUnit = distanceUnit,
            onDismiss = { inspectSpell = null }
        )
    }
}

@Composable
private fun CasterClassSwitcherBar(
    casters: List<HitDieEntry>,
    selectedCasterId: String,
    onSelect: (String) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Card, RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        val useScroll = casters.size > 4 && maxWidth < (casters.size * 130).dp

        if (useScroll) {
            val casterScrollState = rememberScrollState()
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .touchHorizontalScroll(casterScrollState)
                ) {
                    casters.forEachIndexed { idx, caster ->
                        CasterClassSwitchButton(
                            caster = caster,
                            index = idx,
                            isSelected = caster.id == selectedCasterId,
                            onClick = { onSelect(caster.id) },
                            modifier = Modifier
                                .widthIn(min = 120.dp)
                                .height(40.dp)
                        )
                    }
                }
                DesktopHorizontalScrollbar(
                    scrollState = casterScrollState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                casters.forEachIndexed { idx, caster ->
                    CasterClassSwitchButton(
                        caster = caster,
                        index = idx,
                        isSelected = caster.id == selectedCasterId,
                        onClick = { onSelect(caster.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CasterClassSwitchButton(
    caster: HitDieEntry,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val btnAccent = if (index % 2 == 0) AppColors.Teal else AppColors.Gold
    val displayName = CharacterRules.casterClassDisplayName(caster, index, strings)
    val abilityShort = strings.abilityShort(caster.castingAbility.ifBlank { "int" })

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) btnAccent else Color.Transparent
        ),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = "${displayName.uppercase(strings.locale)} · $abilityShort",
                color = if (isSelected) btnAccent else AppColors.Muted,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = CenteredTagTextStyle
            )
        }
    }
}

@Composable
private fun NotASpellcasterCard() {
    val strings = LocalStrings.current
    SectionCard(title = strings.spellsTitle, icon = "✧", accent = AppColors.Teal) {
        Text(
            text = strings.notASpellcasterMessage,
            color = AppColors.Muted,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun SpellStatsCard(
    sheet: CharacterSheet,
    caster: HitDieEntry,
    casterDisplayName: String,
    showClassName: Boolean
) {
    val strings = LocalStrings.current
    val abilityKey = caster.castingAbility.ifBlank { "int" }
    val abilityMod = CharacterRules.abilityModifier(sheet, abilityKey)
    val spellDc = 8 + sheet.proficiency + abilityMod
    val spellAtk = sheet.proficiency + abilityMod
    val casterTypeLabel = if (caster.isPreparedCaster) {
        if (caster.isHalfCaster) strings.casterTypePreparedHalf else strings.casterTypePreparedFull
    } else {
        strings.casterTypeInnate
    }

    SectionCard(title = strings.spellStatsTitle, icon = "✧", accent = AppColors.Teal) {
        Text(
            text = buildString {
                if (showClassName) {
                    append(strings.classFieldLabel).append(": ").append(casterDisplayName).append('\n')
                }
                append(strings.casterTypeFieldLabel).append(": ").append(casterTypeLabel).append('\n')
                append(strings.abilityFieldLabel).append(": ").append(strings.abilityName(abilityKey)).append('\n')
                append(strings.spellAttackFieldLabel).append(": ").append(CharacterRules.formatModifier(spellAtk)).append('\n')
                append(strings.spellDcFieldLabel).append(": ").append(spellDc)
            },
            color = AppColors.Text,
            fontSize = 14.sp,
            lineHeight = 22.sp
        )
    }
}
