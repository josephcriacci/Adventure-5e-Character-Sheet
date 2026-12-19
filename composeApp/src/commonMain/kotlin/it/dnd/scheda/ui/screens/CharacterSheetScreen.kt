package it.dnd.scheda.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.PlatformBridge
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.CharacterPortrait
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.tabs.character.CharacterTabContent
import it.dnd.scheda.ui.tabs.character.EditCharacterProfileDialog
import it.dnd.scheda.ui.tabs.companion.CompanionTabContent
import it.dnd.scheda.ui.tabs.equipment.EquipmentTabContent
import it.dnd.scheda.ui.tabs.features.FeaturesTabContent
import it.dnd.scheda.ui.tabs.notes.NotesTabContent
import it.dnd.scheda.ui.tabs.spells.SpellsTabContent
import it.dnd.scheda.ui.theme.AppColors
import it.dnd.scheda.ui.theme.NavIconCanvas

private enum class SheetTab(val iconPage: Int) {
    CHARACTER(0),
    EQUIPMENT(1),
    FEATURES(2),
    SPELLS(3),
    COMPANIONS(4),
    NOTES(5);

    fun title(strings: AppStrings): String = when (this) {
        CHARACTER -> strings.tabCharacter
        EQUIPMENT -> strings.tabEquipment
        FEATURES -> strings.tabFeatures
        SPELLS -> strings.tabSpells
        COMPANIONS -> strings.tabCompanions
        NOTES -> strings.tabNotes
    }
}

@Composable
fun CharacterSheetScreen(
    sheet: CharacterSheet,
    bridge: PlatformBridge,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    spellCompendiums: List<SpellCompendium> = emptyList(),
    characterCompendiums: List<CharacterCompendium> = emptyList(),
    equipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    onImportCompendium: () -> Unit = {},
    onImportEquipmentCompendium: () -> Unit = {},
    onUpdateSheet: (CharacterSheet) -> Unit,
    onBackToRoster: () -> Unit
) {
    val strings = LocalStrings.current
    val visibleTabs = remember(sheet.hasAnySpellcasting, sheet.effectiveHasCompanions) {
        buildList {
            add(SheetTab.CHARACTER)
            add(SheetTab.EQUIPMENT)
            add(SheetTab.FEATURES)
            if (sheet.hasAnySpellcasting) add(SheetTab.SPELLS)
            if (sheet.effectiveHasCompanions) add(SheetTab.COMPANIONS)
            add(SheetTab.NOTES)
        }
    }

    var selectedTab by remember(sheet.id) { mutableStateOf(SheetTab.CHARACTER) }
    var showEditProfile by remember { mutableStateOf(false) }

    LaunchedEffect(visibleTabs) {
        if (selectedTab !in visibleTabs) {
            selectedTab = SheetTab.CHARACTER
        }
    }

    val activeTab = if (selectedTab in visibleTabs) selectedTab else SheetTab.CHARACTER
    val scrollState = rememberScrollState()

    LaunchedEffect(activeTab, sheet.id) {
        scrollState.scrollTo(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
    ) {
        val isDesktopWide = maxWidth >= 820.dp

        if (isDesktopWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = AppColors.Card,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(16.dp))
                    visibleTabs.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                NavIconCanvas(
                                    page = tab.iconPage,
                                    color = if (selected) AppColors.Teal else AppColors.Muted,
                                    selected = selected
                                )
                            },
                            alwaysShowLabel = false,
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = AppColors.Teal,
                                unselectedIconColor = AppColors.Muted,
                                indicatorColor = AppColors.CardLight
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .touchVerticalScroll(scrollState)
                            .padding(horizontal = 24.dp, vertical = 18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 1560.dp)
                                .align(Alignment.CenterHorizontally)
                                .fillMaxWidth()
                        ) {
                            Column {
                                CharacterHeaderSection(
                                    sheet = sheet,
                                    currentTabTitle = activeTab.title(strings),
                                    bridge = bridge,
                                    onBack = onBackToRoster,
                                    onEdit = { showEditProfile = true }
                                )
                                Spacer(Modifier.height(14.dp))
                                when (activeTab) {
                                    SheetTab.CHARACTER -> CharacterTabContent(
                                        sheet = sheet,
                                        distanceUnit = distanceUnit,
                                        characterCompendiums = characterCompendiums,
                                        onUpdateSheet = onUpdateSheet
                                    )
                                    SheetTab.EQUIPMENT -> EquipmentTabContent(
                                        sheet = sheet,
                                        distanceUnit = distanceUnit,
                                        weightUnit = weightUnit,
                                        equipmentCompendiums = equipmentCompendiums,
                                        onImportEquipmentCompendium = onImportEquipmentCompendium,
                                        onUpdateSheet = onUpdateSheet
                                    )
                                    SheetTab.FEATURES -> FeaturesTabContent(
                                        sheet = sheet,
                                        distanceUnit = distanceUnit,
                                        characterCompendiums = characterCompendiums,
                                        spellCompendiums = spellCompendiums,
                                        onUpdateSheet = onUpdateSheet
                                    )
                                    SheetTab.SPELLS -> SpellsTabContent(
                                        sheet = sheet,
                                        distanceUnit = distanceUnit,
                                        spellCompendiums = spellCompendiums,
                                        characterCompendiums = characterCompendiums,
                                        onImportCompendium = onImportCompendium,
                                        onUpdateSheet = onUpdateSheet
                                    )
                                    SheetTab.COMPANIONS -> CompanionTabContent(
                                sheet = sheet,
                                distanceUnit = distanceUnit,
                                weightUnit = weightUnit,
                                equipmentCompendiums = equipmentCompendiums,
                                onImportEquipmentCompendium = onImportEquipmentCompendium,
                                onUpdateSheet = onUpdateSheet
                            )
                                    SheetTab.NOTES -> NotesTabContent(sheet, onUpdateSheet)
                                }
                            }
                        }
                    }

                    DesktopVerticalScrollbar(
                        scrollState = scrollState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp, horizontal = 3.dp)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = AppColors.Bg,
                bottomBar = {
                    NavigationBar(containerColor = AppColors.Card) {
                        visibleTabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    NavIconCanvas(
                                        page = tab.iconPage,
                                        color = if (selected) AppColors.Teal else AppColors.Muted,
                                        selected = selected
                                    )
                                },
                                alwaysShowLabel = false,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AppColors.Teal,
                                    unselectedIconColor = AppColors.Muted,
                                    indicatorColor = AppColors.CardLight
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .touchVerticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        CharacterHeaderSection(
                            sheet = sheet,
                            currentTabTitle = activeTab.title(strings),
                            bridge = bridge,
                            onBack = onBackToRoster,
                            onEdit = { showEditProfile = true }
                        )
                        Spacer(Modifier.height(12.dp))
                        when (activeTab) {
                            SheetTab.CHARACTER -> CharacterTabContent(
                                sheet = sheet,
                                distanceUnit = distanceUnit,
                                characterCompendiums = characterCompendiums,
                                onUpdateSheet = onUpdateSheet
                            )
                            SheetTab.EQUIPMENT -> EquipmentTabContent(
                                sheet = sheet,
                                distanceUnit = distanceUnit,
                                weightUnit = weightUnit,
                                equipmentCompendiums = equipmentCompendiums,
                                onImportEquipmentCompendium = onImportEquipmentCompendium,
                                onUpdateSheet = onUpdateSheet
                            )
                            SheetTab.FEATURES -> FeaturesTabContent(
                                sheet = sheet,
                                distanceUnit = distanceUnit,
                                characterCompendiums = characterCompendiums,
                                spellCompendiums = spellCompendiums,
                                onUpdateSheet = onUpdateSheet
                            )
                            SheetTab.SPELLS -> SpellsTabContent(
                                sheet = sheet,
                                distanceUnit = distanceUnit,
                                spellCompendiums = spellCompendiums,
                                characterCompendiums = characterCompendiums,
                                onImportCompendium = onImportCompendium,
                                onUpdateSheet = onUpdateSheet
                            )
                            SheetTab.COMPANIONS -> CompanionTabContent(
                                sheet = sheet,
                                distanceUnit = distanceUnit,
                                weightUnit = weightUnit,
                                equipmentCompendiums = equipmentCompendiums,
                                onImportEquipmentCompendium = onImportEquipmentCompendium,
                                onUpdateSheet = onUpdateSheet
                            )
                            SheetTab.NOTES -> NotesTabContent(sheet, onUpdateSheet = onUpdateSheet)
                        }
                    }

                    DesktopVerticalScrollbar(
                        scrollState = scrollState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp, horizontal = 3.dp)
                    )
                }
            }
        }
    }

    if (showEditProfile) {
        EditCharacterProfileDialog(
            sheet = sheet,
            bridge = bridge,
            distanceUnit = distanceUnit,
            characterCompendiums = characterCompendiums,
            spellCompendiums = spellCompendiums,
            equipmentCompendiums = equipmentCompendiums,
            onDismiss = { showEditProfile = false },
            onSave = { updated ->
                onUpdateSheet(updated)
                showEditProfile = false
            }
        )
    }
}

@Composable
private fun CharacterHeaderSection(
    sheet: CharacterSheet,
    currentTabTitle: String,
    bridge: PlatformBridge,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val strings = LocalStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = strings.appBrandSubtitle,
            color = AppColors.Teal,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )

        Spacer(Modifier.height(6.dp))

        SmallActionButton(
            label = strings.backToCharacters,
            color = AppColors.Teal,
            onClick = onBack,
            height = 36.dp
        )

        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            CharacterPortrait(
                uriOrPath = sheet.portraitUri,
                bridge = bridge,
                size = 62.dp
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = sheet.name.ifBlank { strings.defaultCharacterFallbackName },
                color = AppColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            SmallActionButton(
                label = strings.editUpper,
                color = AppColors.Teal,
                onClick = onEdit,
                height = 40.dp
            )
        }

        val entries = sheet.effectiveHitDice
        val classLevels = linkedMapOf<String, Pair<String, Int>>()
        var unnamedCount = 0
        var unnamedTotal = 0

        entries.forEach { entry ->
            val cleanClass = entry.className.trim()
            val lvl = entry.count.coerceAtLeast(1)
            if (cleanClass.isNotBlank()) {
                val key = cleanClass.lowercase()
                val existing = classLevels[key]
                classLevels[key] = if (existing == null) {
                    cleanClass to lvl
                } else {
                    existing.first to (existing.second + lvl)
                }
            } else {
                unnamedCount++
                unnamedTotal += lvl
            }
        }

        val subtitle = buildString {
            val parts = mutableListOf<String>()
            val cleanRace = sheet.race.trim()
            if (cleanRace.isNotBlank()) {
                parts.add(cleanRace)
            }
            val cleanBackground = sheet.background.trim()
            if (cleanBackground.isNotBlank()) {
                parts.add(cleanBackground)
            }
            classLevels.values.forEach { (displayClass, lvl) ->
                val sub = entries.firstOrNull {
                    it.className.trim().equals(displayClass, ignoreCase = true) && it.subclassName.isNotBlank()
                }?.subclassName?.trim().orEmpty()
                if (sub.isNotBlank()) {
                    parts.add("$displayClass ($sub) $lvl")
                } else {
                    parts.add("$displayClass $lvl")
                }
            }
            if (unnamedCount > 0) {
                if (classLevels.isNotEmpty() || unnamedCount > 1) {
                    parts.add(strings.noClassLevel(unnamedTotal))
                } else {
                    parts.add(strings.levelLabel(unnamedTotal))
                }
            }
            if (parts.isNotEmpty()) {
                append(parts.joinToString("  ·  "))
            } else {
                append(strings.levelLabel(sheet.totalLevel))
            }
        }

        Text(
            text = subtitle,
            color = AppColors.Muted,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 6.dp)
        )

        Text(
            text = currentTabTitle,
            color = AppColors.Gold,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}
