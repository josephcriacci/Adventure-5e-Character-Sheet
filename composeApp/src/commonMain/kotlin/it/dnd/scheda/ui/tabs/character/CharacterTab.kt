package it.dnd.scheda.ui.tabs.character

import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.ui.components.AbilitiesSection
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.ConditionsSelectionDialog
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.HpDamageOrHealDialog
import it.dnd.scheda.ui.components.NumberInputDialog
import it.dnd.scheda.ui.components.SavingThrowsSection
import it.dnd.scheda.ui.components.SkillsSection
import it.dnd.scheda.ui.components.TempAbilityDialog
import it.dnd.scheda.ui.components.TempAcDialog
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
fun CharacterTabContent(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    characterCompendiums: List<CharacterCompendium> = emptyList(),
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val characterCatalog = remember(characterCompendiums) {
        CharacterCompendiumSync.mergeCatalog(characterCompendiums)
    }
    val effectiveSpeeds = remember(sheet, characterCatalog) {
        CharacterCompendiumSync.computeEffectiveSpeeds(sheet, characterCatalog)
    }
    var showHpModal by remember { mutableStateOf(false) }
    var showTempAcDialog by remember { mutableStateOf(false) }
    var tempAbilityKey by remember(sheet.id) { mutableStateOf<String?>(null) }
    var isEditingStats by remember { mutableStateOf(false) }
    var tempStats by remember(sheet.id) { mutableStateOf(sheet.stats) }
    var movementMode by remember { mutableIntStateOf(0) } // 0 = Terra, 1 = Acqua, 2 = Volo
    var showEditSpeedsDialog by remember { mutableStateOf(false) }
    var showEditInitDialog by remember { mutableStateOf(false) }
    var showEditProfDialog by remember { mutableStateOf(false) }
    var showConditionsDialog by remember { mutableStateOf(false) }

    var isEditingSavingThrows by remember { mutableStateOf(false) }
    var tempSavingThrows by remember { mutableStateOf(sheet.saves) }

    var isEditingSkills by remember { mutableStateOf(false) }
    var tempSkills by remember {
        mutableStateOf(
            DnDConstants.SKILL_NAMES.indices.associateWith { idx ->
                CharacterRules.skillProficiencyLevel(sheet, idx)
            }
        )
    }

    var showShortRestDialog by remember { mutableStateOf(false) }
    var showNoShortRestsDialog by remember { mutableStateOf(false) }
    var showLongRestConfirmDialog by remember { mutableStateOf(false) }

    val maxShortRests = sheet.totalLevel.coerceAtLeast(1)
    val shortRestsRemaining = (maxShortRests - sheet.shortRestsUsed.coerceIn(0, maxShortRests)).coerceAtLeast(0)

    val combatBlock: @Composable (Boolean, Boolean) -> Unit = { compact, fillHeight ->
        CombatStatsSection(
            sheet = sheet,
            distanceUnit = distanceUnit,
            effectiveSpeeds = effectiveSpeeds,
            isCompact = compact,
            movementMode = movementMode,
            onHpClick = { showHpModal = true },
            onAcClick = { showTempAcDialog = true },
            onInitClick = { showEditInitDialog = true },
            onSpeedClick = { movementMode = (movementMode + 1) % 3 },
            onConditionsClick = { showConditionsDialog = true },
            onProfClick = { showEditProfDialog = true },
            onInspirationClick = {
                onUpdateSheet(sheet.copy(inspiration = !sheet.inspiration))
            },
            fillHeight = fillHeight
        )
    }

    val abilitiesBlock: @Composable () -> Unit = {
        AbilitiesSection(
            sheet = sheet,
            isEditing = isEditingStats,
            tempStats = tempStats,
            onToggleEdit = {
                if (!isEditingStats) {
                    tempStats = sheet.stats
                    isEditingStats = true
                } else {
                    val sanitized = tempStats.mapValues { (_, v) -> v.coerceIn(1, 50) }
                    onUpdateSheet(sheet.copy(stats = sanitized))
                    isEditingStats = false
                }
            },
            onUpdateStat = { key, newValue ->
                tempStats = tempStats.toMutableMap().apply {
                    put(key, newValue.coerceIn(1, 50))
                }
            },
            onAbilityClick = { key -> tempAbilityKey = key }
        )
    }

    val savesBlock: @Composable (Modifier) -> Unit = { modifier ->
        SavingThrowsSection(
            sheet = sheet,
            isEditing = isEditingSavingThrows,
            tempSavingThrows = tempSavingThrows,
            onToggleEdit = {
                if (!isEditingSavingThrows) {
                    tempSavingThrows = sheet.saves
                    isEditingSavingThrows = true
                } else {
                    onUpdateSheet(sheet.copy(saves = tempSavingThrows))
                    isEditingSavingThrows = false
                }
            },
            onUpdateTemp = { key, checked ->
                tempSavingThrows = tempSavingThrows.toMutableMap().apply { put(key, checked) }
            },
            modifier = modifier
        )
    }

    val skillsBlock: @Composable (Boolean, Boolean) -> Unit = { twoColumns, fillHeight ->
        SkillsSection(
            sheet = sheet,
            twoColumns = twoColumns,
            isEditing = isEditingSkills,
            tempSkills = tempSkills,
            onToggleEdit = {
                if (!isEditingSkills) {
                    tempSkills = DnDConstants.SKILL_NAMES.indices.associateWith { idx ->
                        CharacterRules.skillProficiencyLevel(sheet, idx)
                    }
                    isEditingSkills = true
                } else {
                    val savedMap = tempSkills.mapKeys { it.key.toString() }
                    onUpdateSheet(sheet.copy(skills = savedMap))
                    isEditingSkills = false
                }
            },
            onCycleSkill = { skillIdx, nextLevel ->
                tempSkills = tempSkills.toMutableMap().apply { put(skillIdx, nextLevel) }
            },
            fillHeight = fillHeight
        )
    }

    val proficienciesBlock: @Composable (Boolean) -> Unit = { twoColumns ->
        ProficienciesAndLanguagesSection(
            sheet = sheet,
            twoColumns = twoColumns,
            onUpdateSheet = onUpdateSheet
        )
    }

    val restsBlock: @Composable (Boolean) -> Unit = { horizontalButtons ->
        RestsSection(
            sheet = sheet,
            horizontalButtons = horizontalButtons,
            onShortRest = {
                if (shortRestsRemaining > 0) {
                    showShortRestDialog = true
                } else {
                    showNoShortRestsDialog = true
                }
            },
            onLongRest = { showLongRestConfirmDialog = true }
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
                proficienciesBlock(false)
                restsBlock(false)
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
                        proficienciesBlock(false)
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        restsBlock(true)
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
                        proficienciesBlock(false)
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        restsBlock(true)
                    }
                }
            }
        }
    }

    if (showHpModal) {
        HpDamageOrHealDialog(
            hpCurrent = sheet.hpCurrent,
            hpMax = sheet.hpMax,
            tempHp = sheet.tempHp,
            onDismiss = { showHpModal = false },
            onApplyDamage = { damage ->
                val absorbed = minOf(sheet.tempHp, damage)
                val leftoverDamage = damage - absorbed
                val nextTempHp = sheet.tempHp - absorbed
                val nextHp = (sheet.hpCurrent - leftoverDamage).coerceIn(0, sheet.hpMax)
                onUpdateSheet(sheet.copy(hpCurrent = nextHp, tempHp = nextTempHp))
                showHpModal = false
            },
            onApplyHeal = { heal ->
                val nextHp = (sheet.hpCurrent + heal).coerceIn(0, sheet.hpMax)
                onUpdateSheet(sheet.copy(hpCurrent = nextHp))
                showHpModal = false
            },
            onSetTempHp = { newTemp ->
                onUpdateSheet(sheet.copy(tempHp = maxOf(0, newTemp)))
                showHpModal = false
            }
        )
    }

    if (showTempAcDialog) {
        val baseAc = CharacterRules.armorClassBase(sheet)
        TempAcDialog(
            baseAc = baseAc,
            currentBonus = sheet.tempAcBonus,
            currentNote = sheet.tempAcNote,
            onDismiss = { showTempAcDialog = false },
            onSave = { bonus, note ->
                onUpdateSheet(
                    sheet.copy(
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
            baseScore = CharacterRules.baseAbilityScore(sheet, key),
            currentBonus = CharacterRules.tempAbilityBonus(sheet, key),
            currentNote = sheet.tempStatNotes[key].orEmpty(),
            onDismiss = { tempAbilityKey = null },
            onSave = { bonus, note ->
                val nextBonuses = sheet.tempStatBonuses.toMutableMap().apply {
                    if (bonus == 0) remove(key) else put(key, bonus)
                }
                val nextNotes = sheet.tempStatNotes.toMutableMap().apply {
                    if (bonus == 0 || note.isBlank()) remove(key) else put(key, note)
                }
                onUpdateSheet(
                    sheet.copy(
                        tempStatBonuses = nextBonuses,
                        tempStatNotes = nextNotes
                    )
                )
                tempAbilityKey = null
            }
        )
    }

    if (showConditionsDialog) {
        ConditionsSelectionDialog(
            activeConditions = sheet.conditions,
            onDismiss = { showConditionsDialog = false },
            onSave = { selected ->
                onUpdateSheet(sheet.copy(conditions = selected))
                showConditionsDialog = false
            }
        )
    }

    if (showEditInitDialog) {
        NumberInputDialog(
            title = strings.extraInitiativeDialogTitle,
            initialValue = sheet.initiativeBonus,
            min = -20,
            max = 20,
            onDismiss = { showEditInitDialog = false },
            onConfirm = { newVal ->
                onUpdateSheet(sheet.copy(initiativeBonus = newVal))
                showEditInitDialog = false
            }
        )
    }

    if (showEditProfDialog) {
        NumberInputDialog(
            title = strings.proficiencyBonusDialogTitle,
            initialValue = sheet.proficiency,
            min = 0,
            max = 20,
            onDismiss = { showEditProfDialog = false },
            onConfirm = { newVal ->
                onUpdateSheet(sheet.copy(proficiency = newVal))
                showEditProfDialog = false
            }
        )
    }

    if (showEditSpeedsDialog) {
        var walkText by remember { mutableStateOf(distanceUnit.format(sheet.speed, includeUnit = false, strings = strings)) }
        var swimText by remember { mutableStateOf(distanceUnit.format(sheet.swimSpeed, includeUnit = false, strings = strings)) }
        var flyText by remember { mutableStateOf(distanceUnit.format(sheet.flySpeed, includeUnit = false, strings = strings)) }
        val unitShort = strings.distanceUnitShort(distanceUnit)
        FormDialog(
            title = strings.movementSpeedsDialogTitle(strings.distanceUnitLabel(distanceUnit).lowercase(strings.locale)),
            onDismiss = { showEditSpeedsDialog = false },
            onSave = {
                val walkCells = (distanceUnit.parseToCells(walkText) ?: sheet.speed).coerceIn(0, 200)
                val swimCells = (distanceUnit.parseToCells(swimText) ?: sheet.swimSpeed).coerceIn(0, 200)
                val flyCells = (distanceUnit.parseToCells(flyText) ?: sheet.flySpeed).coerceIn(0, 200)
                onUpdateSheet(
                    sheet.copy(
                        speed = walkCells,
                        swimSpeed = swimCells,
                        flySpeed = flyCells
                    )
                )
                showEditSpeedsDialog = false
            }
        ) {
            AppTextField(strings.groundSpeedLabel(unitShort), walkText, { walkText = it })
            AppTextField(strings.swimSpeedFullLabel(unitShort), swimText, { swimText = it })
            AppTextField(strings.flySpeedLabel(unitShort), flyText, { flyText = it })
        }
    }

    if (showNoShortRestsDialog) {
        AlertDialog(
            onDismissRequest = { showNoShortRestsDialog = false },
            containerColor = AppColors.Card,
            title = {
                Text(
                    text = strings.noShortRestsTitle,
                    color = AppColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.noShortRestsMessage(maxShortRests),
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = { showNoShortRestsDialog = false }) {
                    Text(strings.okUpper, color = AppColors.Teal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showShortRestDialog) {
        val totalsBySize = CharacterRules.hitDiceTotalsBySize(sheet)
        val usedBySize = CharacterRules.hitDiceUsedMap(sheet, totalsBySize)
        ShortRestDialog(
            totalsBySize = totalsBySize,
            usedBySize = usedBySize,
            onDismiss = { showShortRestDialog = false },
            onConfirm = { spentBySize ->
                onUpdateSheet(CharacterRules.applyShortRest(sheet, spentBySize))
                showShortRestDialog = false
            }
        )
    }

    if (showLongRestConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLongRestConfirmDialog = false },
            containerColor = AppColors.Card,
            title = { Text(strings.longRestConfirmTitle, color = AppColors.Text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = strings.longRestConfirmMessage,
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSheet(CharacterRules.completeLongRest(sheet))
                    showLongRestConfirmDialog = false
                }) {
                    Text(strings.restUpper, color = AppColors.Gold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLongRestConfirmDialog = false }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }
}
