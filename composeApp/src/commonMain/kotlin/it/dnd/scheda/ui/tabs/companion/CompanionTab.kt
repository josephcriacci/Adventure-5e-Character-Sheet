package it.dnd.scheda.ui.tabs.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompanionSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.CompanionRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.AbilitiesSection
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppIntField
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.CharacterStatusDialog
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.HpDamageOrHealDialog
import it.dnd.scheda.ui.components.NumberInputDialog
import it.dnd.scheda.ui.components.SavingThrowsSection
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SkillsSection
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.components.TempAbilityDialog
import it.dnd.scheda.ui.components.TempAcDialog
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
fun CompanionTabContent(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    equipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    onImportEquipmentCompendium: () -> Unit = {},
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val companions = sheet.companions
    var selectedCompanionId by remember(sheet.id) {
        mutableStateOf(companions.firstOrNull()?.id.orEmpty())
    }

    LaunchedEffect(companions) {
        if (companions.isEmpty()) {
            selectedCompanionId = ""
        } else if (companions.none { it.id == selectedCompanionId }) {
            selectedCompanionId = companions.first().id
        }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCompanion by remember { mutableStateOf<CompanionSheet?>(null) }
    var deletingCompanion by remember { mutableStateOf<CompanionSheet?>(null) }

    val selectedCompanion = companions.firstOrNull { it.id == selectedCompanionId } ?: companions.firstOrNull()

    fun updateCompanion(updated: CompanionSheet) {
        val nextList = companions.map { if (it.id == updated.id) updated else it }
        onUpdateSheet(sheet.copy(companions = nextList))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompanionSelectorBar(
            companions = companions,
            selectedId = selectedCompanion?.id.orEmpty(),
            onSelect = { selectedCompanionId = it },
            onAddNew = { showCreateDialog = true }
        )

        if (selectedCompanion == null) {
            SectionCard(
                title = strings.noCompanionTitle,
                icon = "🐾",
                accent = AppColors.Teal
            ) {
                Text(
                    text = strings.noCompanionDescription,
                    color = AppColors.Muted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                SmallActionButton(
                    label = strings.addCompanionFullUpper,
                    color = AppColors.Teal,
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )
            }
        } else {
            CompanionDetailBody(
                companion = selectedCompanion,
                distanceUnit = distanceUnit,
                weightUnit = weightUnit,
                equipmentCompendiums = equipmentCompendiums,
                onImportEquipmentCompendium = onImportEquipmentCompendium,
                onUpdateCompanion = ::updateCompanion,
                onEditProfile = { editingCompanion = selectedCompanion },
                onDeleteCompanion = { deletingCompanion = selectedCompanion }
            )
        }
    }

    if (showCreateDialog) {
        EditCompanionProfileDialog(
            initial = CompanionSheet(name = strings.defaultCompanionName),
            distanceUnit = distanceUnit,
            title = strings.newCompanionTitle,
            onDismiss = { showCreateDialog = false },
            onSave = { created ->
                val nextList = companions + created
                onUpdateSheet(sheet.copy(companions = nextList))
                selectedCompanionId = created.id
                showCreateDialog = false
            }
        )
    }

    editingCompanion?.let { target ->
        EditCompanionProfileDialog(
            initial = target,
            distanceUnit = distanceUnit,
            title = strings.editCompanionTitle,
            onDismiss = { editingCompanion = null },
            onSave = { updated ->
                updateCompanion(updated)
                editingCompanion = null
            }
        )
    }

    deletingCompanion?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingCompanion = null },
            containerColor = AppColors.Card,
            title = {
                Text(
                    text = strings.deleteCompanionTitle,
                    color = AppColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.deleteCompanionMessage(target.name),
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val nextList = companions.filterNot { it.id == target.id }
                    onUpdateSheet(sheet.copy(companions = nextList))
                    deletingCompanion = null
                }) {
                    Text(strings.deleteUpper, color = AppColors.RedAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCompanion = null }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }
}

@Composable
private fun CompanionSelectorBar(
    companions: List<CompanionSheet>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onAddNew: () -> Unit
) {
    val strings = LocalStrings.current
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .touchHorizontalScroll(scrollState)
        ) {
        companions.forEach { comp ->
            val isSelected = comp.id == selectedId
            Surface(
                onClick = { onSelect(comp.id) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) AppColors.CardEquipped else AppColors.Card,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) AppColors.Teal else AppColors.CardLight
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Column {
                        Text(
                            text = comp.name.ifBlank { strings.defaultCompanionName },
                            color = if (isSelected) AppColors.Teal else AppColors.Text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = buildString {
                            if (comp.roleOrType.isNotBlank()) {
                                append(comp.roleOrType)
                                append(" · ")
                            }
                            append(strings.companionHpShort(comp.hpCurrent, comp.hpMax))
                        }
                        Text(
                            text = sub,
                            color = AppColors.Muted,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        SmallActionButton(
            label = strings.addCompanionShortUpper,
            color = AppColors.Gold,
            onClick = onAddNew,
            height = 44.dp
        )
        }
        DesktopHorizontalScrollbar(
            scrollState = scrollState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )
    }
}

@Composable
private fun CompanionDetailBody(
    companion: CompanionSheet,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    equipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    onImportEquipmentCompendium: () -> Unit = {},
    onUpdateCompanion: (CompanionSheet) -> Unit,
    onEditProfile: () -> Unit,
    onDeleteCompanion: () -> Unit
) {
    val strings = LocalStrings.current
    var showHpModal by remember(companion.id) { mutableStateOf(false) }
    var showTempAcDialog by remember(companion.id) { mutableStateOf(false) }
    var tempAbilityKey by remember(companion.id) { mutableStateOf<String?>(null) }
    var showConditionsDialog by remember(companion.id) { mutableStateOf(false) }
    var showEditInitDialog by remember(companion.id) { mutableStateOf(false) }
    var showEditProfDialog by remember(companion.id) { mutableStateOf(false) }
    var movementMode by remember(companion.id) { mutableIntStateOf(0) }
    var passiveMode by remember(companion.id) { mutableIntStateOf(0) }

    var isEditingStats by remember(companion.id) { mutableStateOf(false) }
    var tempStats by remember(companion.id) { mutableStateOf(companion.stats) }

    var isEditingSaves by remember(companion.id) { mutableStateOf(false) }
    var tempSaves by remember(companion.id) { mutableStateOf(companion.saves) }

    var isEditingSkills by remember(companion.id) { mutableStateOf(false) }
    var tempSkills by remember(companion.id) {
        mutableStateOf(
            DnDConstants.SKILL_NAMES.indices.associateWith { idx ->
                (companion.skills[idx.toString()] ?: 0).coerceIn(0, 3)
            }
        )
    }

    val companionAsSheet = remember(companion) { companion.toCharacterSheet() }
    val emptyCatalog = remember { MergedCharacterCatalog() }
    val effectiveStatus = remember(companionAsSheet) {
        CharacterCompendiumSync.computeEffectiveStatus(companionAsSheet, emptyCatalog)
    }
    val saveModifiers = remember(companionAsSheet) {
        CharacterCompendiumSync.computeEffectiveSaveModifiers(companionAsSheet, emptyCatalog)
    }
    val effectiveHpMax = remember(companionAsSheet) {
        CharacterRules.effectiveHpMax(companionAsSheet)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AppColors.Card,
        border = BorderStroke(1.dp, AppColors.CardLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = companion.name.ifBlank { strings.defaultCompanionName },
                    color = AppColors.Text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (companion.roleOrType.isNotBlank()) {
                    Text(
                        text = companion.roleOrType,
                        color = AppColors.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallActionButton(
                    label = strings.editUpper,
                    color = AppColors.Teal,
                    onClick = onEditProfile,
                    height = 36.dp
                )
                SmallActionButton(
                    label = strings.deleteUpper,
                    color = AppColors.RedAccent,
                    onClick = onDeleteCompanion,
                    height = 36.dp
                )
            }
        }
    }

    val abilitiesBlock: @Composable () -> Unit = {
        AbilitiesSection(
            sheet = companionAsSheet,
            isEditing = isEditingStats,
            tempStats = tempStats,
            onToggleEdit = {
                if (!isEditingStats) {
                    tempStats = companion.stats
                    isEditingStats = true
                } else {
                    val sanitized = tempStats.mapValues { (_, v) -> v.coerceIn(1, 50) }
                    onUpdateCompanion(companion.copy(stats = sanitized))
                    isEditingStats = false
                }
            },
            onUpdateStat = { key, value ->
                tempStats = tempStats.toMutableMap().apply { put(key, value.coerceIn(1, 50)) }
            },
            onAbilityClick = { key -> tempAbilityKey = key }
        )
    }

    val savesBlock: @Composable (Modifier) -> Unit = { modifier ->
        SavingThrowsSection(
            sheet = companionAsSheet,
            saveModifiers = saveModifiers,
            isEditing = isEditingSaves,
            tempSavingThrows = tempSaves,
            onToggleEdit = {
                if (!isEditingSaves) {
                    tempSaves = companion.saves
                    isEditingSaves = true
                } else {
                    onUpdateCompanion(companion.copy(saves = tempSaves))
                    isEditingSaves = false
                }
            },
            onUpdateTemp = { key, checked ->
                tempSaves = tempSaves.toMutableMap().apply { put(key, checked) }
            },
            modifier = modifier
        )
    }

    fun toggleSkillsEdit() {
        if (!isEditingSkills) {
            tempSkills = DnDConstants.SKILL_NAMES.indices.associateWith { idx ->
                (companion.skills[idx.toString()] ?: 0).coerceIn(0, 3)
            }
            isEditingSkills = true
        } else {
            val savedMap = tempSkills.mapKeys { it.key.toString() }
            onUpdateCompanion(companion.copy(skills = savedMap))
            isEditingSkills = false
        }
    }

    val combatBlock: @Composable (Boolean, Boolean) -> Unit = { compact, fillHeight ->
        CompanionCombatSection(
            companion = companion,
            companionAsSheet = companionAsSheet,
            distanceUnit = distanceUnit,
            isCompact = compact,
            movementMode = movementMode,
            onHpClick = { showHpModal = true },
            onAcClick = { showTempAcDialog = true },
            onInitClick = { showEditInitDialog = true },
            onSpeedClick = { movementMode = (movementMode + 1) % 4 },
            passiveMode = passiveMode,
            onPassiveClick = { passiveMode = (passiveMode + 1) % 3 },
            onConditionsClick = { showConditionsDialog = true },
            onProfClick = { showEditProfDialog = true },
            onUpdateDeathSaves = { s, f ->
                onUpdateCompanion(
                    companion.copy(
                        deathSaveSuccesses = s.coerceIn(0, 3),
                        deathSaveFailures = f.coerceIn(0, 3)
                    )
                )
            },
            fillHeight = fillHeight
        )
    }

    val skillsBlock: @Composable (Boolean, Boolean) -> Unit = { twoColumns, fillHeight ->
        SkillsSection(
            sheet = companionAsSheet,
            twoColumns = twoColumns,
            isEditing = isEditingSkills,
            tempSkills = tempSkills,
            onToggleEdit = ::toggleSkillsEdit,
            onCycleSkill = { skillIdx, nextLevel ->
                tempSkills = tempSkills.toMutableMap().apply { put(skillIdx, nextLevel) }
            },
            fillHeight = fillHeight
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isPhone = maxWidth < 720.dp
        val isWideThreeColumn = maxWidth >= 1280.dp

        if (isPhone) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                combatBlock(true, false)
                abilitiesBlock()
                savesBlock(Modifier)
                skillsBlock(false, false)

                CompanionFeaturesSection(
                    companion = companion,
                    onUpdateCompanion = onUpdateCompanion
                )

                CompanionEquipmentSection(
                    companion = companion,
                    distanceUnit = distanceUnit,
                    weightUnit = weightUnit,
                    equipmentCompendiums = equipmentCompendiums,
                    onImportEquipmentCompendium = onImportEquipmentCompendium,
                    onUpdateCompanion = onUpdateCompanion
                )
            }
        } else if (isWideThreeColumn) {
            val combatColWidth = (maxWidth * 0.24f).coerceIn(316.dp, 356.dp)

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                ) {
                    Box(
                        modifier = Modifier
                            .width(combatColWidth)
                            .fillMaxHeight()
                    ) {
                        combatBlock(false, true)
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                    ) {
                        abilitiesBlock()
                        savesBlock(Modifier.weight(1f))
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                    ) {
                        skillsBlock(true, true)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CompanionFeaturesSection(
                            companion = companion,
                            onUpdateCompanion = onUpdateCompanion
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        CompanionEquipmentSection(
                            companion = companion,
                            distanceUnit = distanceUnit,
                            weightUnit = weightUnit,
                            equipmentCompendiums = equipmentCompendiums,
                            onImportEquipmentCompendium = onImportEquipmentCompendium,
                            onUpdateCompanion = onUpdateCompanion
                        )
                    }
                }
            }
        } else {
            val combatColWidth = (maxWidth * 0.38f).coerceIn(308.dp, 356.dp)

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                ) {
                    Box(
                        modifier = Modifier
                            .width(combatColWidth)
                            .fillMaxHeight()
                    ) {
                        combatBlock(false, true)
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        abilitiesBlock()
                        savesBlock(Modifier.weight(1f))
                    }
                }

                skillsBlock(true, false)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CompanionFeaturesSection(
                            companion = companion,
                            onUpdateCompanion = onUpdateCompanion
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        CompanionEquipmentSection(
                            companion = companion,
                            distanceUnit = distanceUnit,
                            weightUnit = weightUnit,
                            equipmentCompendiums = equipmentCompendiums,
                            onImportEquipmentCompendium = onImportEquipmentCompendium,
                            onUpdateCompanion = onUpdateCompanion
                        )
                    }
                }
            }
        }
    }

    if (showHpModal) {
        val currentHp = minOf(companion.hpCurrent, effectiveHpMax)
        HpDamageOrHealDialog(
            hpCurrent = currentHp,
            hpMax = effectiveHpMax,
            tempHp = companion.tempHp,
            title = strings.companionHpDialogTitle,
            setTempHpLabel = strings.setTempHpButton,
            onDismiss = { showHpModal = false },
            onApplyDamage = { damage ->
                val absorbed = minOf(companion.tempHp, damage)
                val leftover = damage - absorbed
                val nextTemp = companion.tempHp - absorbed
                val nextHp = (currentHp - leftover).coerceIn(0, effectiveHpMax)
                onUpdateCompanion(companion.copy(hpCurrent = nextHp, tempHp = nextTemp))
                showHpModal = false
            },
            onApplyHeal = { heal ->
                val nextHp = (currentHp + heal).coerceIn(0, effectiveHpMax)
                onUpdateCompanion(companion.copy(hpCurrent = nextHp))
                showHpModal = false
            },
            onSetTempHp = { newTemp ->
                onUpdateCompanion(companion.copy(tempHp = maxOf(0, newTemp)))
                showHpModal = false
            }
        )
    }

    if (showTempAcDialog) {
        val baseAc = CompanionRules.armorClassBase(companion)
        TempAcDialog(
            baseAc = baseAc,
            currentBonus = companion.tempAcBonus,
            currentNote = companion.tempAcNote,
            showFullQuickEffects = false,
            onDismiss = { showTempAcDialog = false },
            onSave = { bonus, note ->
                onUpdateCompanion(
                    companion.copy(
                        tempAcBonus = bonus,
                        tempAcNote = if (bonus == 0) "" else note
                    )
                )
                showTempAcDialog = false
            }
        )
    }

    tempAbilityKey?.let { key ->
        TempAbilityDialog(
            abilityName = strings.abilityName(key),
            baseScore = CharacterRules.baseAbilityScore(companionAsSheet, key),
            currentBonus = CharacterRules.tempAbilityBonus(companionAsSheet, key),
            currentNote = companion.tempStatNotes[key].orEmpty(),
            onDismiss = { tempAbilityKey = null },
            onSave = { bonus, note ->
                val nextBonuses = companion.tempStatBonuses.toMutableMap().apply {
                    if (bonus == 0) remove(key) else put(key, bonus)
                }
                val nextNotes = companion.tempStatNotes.toMutableMap().apply {
                    if (bonus == 0 || note.isBlank()) remove(key) else put(key, note)
                }
                onUpdateCompanion(
                    companion.copy(
                        tempStatBonuses = nextBonuses,
                        tempStatNotes = nextNotes
                    )
                )
                tempAbilityKey = null
            }
        )
    }

    if (showConditionsDialog) {
        CharacterStatusDialog(
            sheet = companionAsSheet,
            distanceUnit = distanceUnit,
            effectiveStatus = effectiveStatus,
            onDismiss = { showConditionsDialog = false },
            onSave = { selected, nextExh, nextSenses, nextRes, nextImm, nextVuln, nextCondImm ->
                val nextComp = companion.copy(
                    conditions = selected,
                    exhaustionLevel = nextExh,
                    customSenses = nextSenses,
                    damageResistances = nextRes,
                    damageImmunities = nextImm,
                    damageVulnerabilities = nextVuln,
                    conditionImmunities = nextCondImm
                )
                val clampedHp = minOf(nextComp.hpCurrent, CharacterRules.effectiveHpMax(nextComp.toCharacterSheet()))
                onUpdateCompanion(nextComp.copy(hpCurrent = clampedHp))
                showConditionsDialog = false
            }
        )
    }

    if (showEditInitDialog) {
        NumberInputDialog(
            title = strings.extraInitiativeDialogTitle,
            initialValue = companion.initiativeBonus,
            min = -20,
            max = 20,
            onDismiss = { showEditInitDialog = false },
            onConfirm = { newVal ->
                onUpdateCompanion(companion.copy(initiativeBonus = newVal))
                showEditInitDialog = false
            }
        )
    }

    if (showEditProfDialog) {
        NumberInputDialog(
            title = strings.companionProfDialogTitle,
            initialValue = companion.proficiency,
            min = 0,
            max = 20,
            onDismiss = { showEditProfDialog = false },
            onConfirm = { newVal ->
                onUpdateCompanion(companion.copy(proficiency = newVal))
                showEditProfDialog = false
            }
        )
    }
}

@Composable
private fun EditCompanionProfileDialog(
    initial: CompanionSheet,
    distanceUnit: DistanceUnit,
    title: String,
    onDismiss: () -> Unit,
    onSave: (CompanionSheet) -> Unit
) {
    val strings = LocalStrings.current
    val unitShort = strings.distanceUnitShort(distanceUnit)
    var name by remember { mutableStateOf(initial.name) }
    var roleOrType by remember { mutableStateOf(initial.roleOrType) }
    var hpMax by remember { mutableIntStateOf(initial.hpMax) }
    var baseAc by remember { mutableIntStateOf(initial.baseAc) }
    var proficiency by remember { mutableIntStateOf(initial.proficiency) }
    var speedText by remember { mutableStateOf(distanceUnit.format(initial.speed, includeUnit = false, strings = strings)) }
    var swimSpeedText by remember { mutableStateOf(distanceUnit.format(initial.swimSpeed, includeUnit = false, strings = strings)) }
    var climbSpeedText by remember { mutableStateOf(distanceUnit.format(initial.climbSpeed, includeUnit = false, strings = strings)) }
    var flySpeedText by remember { mutableStateOf(distanceUnit.format(initial.flySpeed, includeUnit = false, strings = strings)) }
    var weaponProfs by remember { mutableStateOf(initial.weaponProficiencies) }
    var armorProfs by remember { mutableStateOf(initial.armorProficiencies) }

    FormDialog(
        title = title,
        onDismiss = onDismiss,
        onSave = {
            val safeHpMax = hpMax.coerceIn(1, 9999)
            val safeHpCurrent = if (initial.hpCurrent >= initial.hpMax) {
                safeHpMax
            } else {
                initial.hpCurrent.coerceIn(0, safeHpMax)
            }
            onSave(
                initial.copy(
                    id = initial.id.ifBlank { UUID.randomUUID().toString() },
                    name = name.trim().ifBlank { strings.defaultCompanionName },
                    roleOrType = roleOrType.trim(),
                    hpMax = safeHpMax,
                    hpCurrent = safeHpCurrent,
                    baseAc = baseAc.coerceIn(1, 40),
                    proficiency = proficiency.coerceIn(0, 20),
                    speed = (distanceUnit.parseToCells(speedText) ?: initial.speed).coerceIn(0, 200),
                    swimSpeed = (distanceUnit.parseToCells(swimSpeedText) ?: initial.swimSpeed).coerceIn(0, 200),
                    climbSpeed = (distanceUnit.parseToCells(climbSpeedText) ?: initial.climbSpeed).coerceIn(0, 200),
                    flySpeed = (distanceUnit.parseToCells(flySpeedText) ?: initial.flySpeed).coerceIn(0, 200),
                    weaponProficiencies = weaponProfs,
                    armorProficiencies = armorProfs
                )
            )
        }
    ) {
        AppTextField(strings.companionNameLabel, name, { name = it })
        AppTextField(strings.companionRoleLabel, roleOrType, { roleOrType = it })
        AppIntField(strings.maxHpLabel, hpMax, { hpMax = it })
        AppIntField(strings.companionBaseAcLabel, baseAc, { baseAc = it })
        AppIntField(strings.proficiencyBonusDialogTitle, proficiency, { proficiency = it })
        AppTextField(strings.groundSpeedLabel(unitShort), speedText, { speedText = it })
        AppTextField(strings.swimSpeedLabel(unitShort), swimSpeedText, { swimSpeedText = it })
        AppTextField(strings.climbSpeedLabel(unitShort), climbSpeedText, { climbSpeedText = it })
        AppTextField(strings.flySpeedLabel(unitShort), flySpeedText, { flySpeedText = it })

        HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 8.dp))
        Text(strings.weaponProficienciesUpper, color = AppColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        DnDConstants.WEAPON_CATEGORIES.forEach { cat ->
            AppCheckRow(
                label = strings.weaponCategoryName(cat),
                checked = weaponProfs[cat] == true,
                onCheckedChange = { checked ->
                    weaponProfs = weaponProfs.toMutableMap().apply { put(cat, checked) }
                }
            )
        }

        HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 8.dp))
        Text(strings.armorProficienciesUpper, color = AppColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        DnDConstants.ARMOR_PROFICIENCY_CATEGORIES.forEach { cat ->
            AppCheckRow(
                label = strings.armorProficiencyName(cat),
                checked = armorProfs[cat] == true,
                onCheckedChange = { checked ->
                    armorProfs = armorProfs.toMutableMap().apply { put(cat, checked) }
                }
            )
        }
    }
}
