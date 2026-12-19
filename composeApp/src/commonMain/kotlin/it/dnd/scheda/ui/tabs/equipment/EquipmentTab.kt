package it.dnd.scheda.ui.tabs.equipment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import it.dnd.scheda.domain.model.CompendiumEquipment
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.EquipmentItem
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.sortedEquipmentIndicesWhere
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.ItemOptionsMenu
import it.dnd.scheda.ui.components.QuickFilterOption
import it.dnd.scheda.ui.components.SearchAndFilterBar
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import it.dnd.scheda.ui.theme.CloseIconCanvas
import java.util.UUID

@Composable
fun EquipmentTabContent(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    equipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    onImportEquipmentCompendium: () -> Unit = {},
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val currentSheet by rememberUpdatedState(sheet)
    val currentOnUpdateSheet by rememberUpdatedState(onUpdateSheet)

    var selectedTabIdx by remember { mutableIntStateOf(0) }
    var selectedWearableSlot by remember(sheet.id) { mutableStateOf<String?>(null) }
    var searchQuery by remember(sheet.id) { mutableStateOf("") }
    var filterEquippedOnly by remember(sheet.id) { mutableStateOf(false) }
    var filterAttunementOnly by remember(sheet.id) { mutableStateOf(false) }
    var editingEquipment by remember { mutableStateOf<Pair<Int, EquipmentItem>?>(null) }
    var inspectEquipment by remember { mutableStateOf<EquipmentItem?>(null) }
    var editingCoinKey by remember { mutableStateOf<String?>(null) }
    var showCompendiumDialog by remember { mutableStateOf(false) }

    val tabLabels = listOf(
        strings.equipmentTabWeapons,
        strings.equipmentTabDefense,
        strings.equipmentTabConsumables,
        strings.equipmentTabMisc
    )
    val tabAccents = listOf(AppColors.Teal, AppColors.Gold, AppColors.Teal, AppColors.Muted)
    val activeAccent = tabAccents[selectedTabIdx]

    val trimmedQuery = searchQuery.trim().lowercase(strings.locale)
    val effectiveFilterEquipped = filterEquippedOnly && (trimmedQuery.isNotEmpty() || selectedTabIdx == 0 || selectedTabIdx == 1)
    val hasActiveFilters = trimmedQuery.isNotEmpty() || effectiveFilterEquipped || filterAttunementOnly

    val presentWearableSlots = remember(sheet.equipment) {
        val slots = sheet.equipment
            .filter { CharacterRules.isWearableTabType(it.type) }
            .map { CharacterRules.wearableSlotKey(it) }
            .toSet()
        DnDConstants.WEARABLE_FILTER_SLOTS.filter { it in slots }
    }
    LaunchedEffect(presentWearableSlots) {
        if (selectedWearableSlot != null && selectedWearableSlot !in presentWearableSlots) {
            selectedWearableSlot = null
        }
    }

    val filteredIndices = remember(
        sheet.equipment,
        selectedTabIdx,
        selectedWearableSlot,
        trimmedQuery,
        effectiveFilterEquipped,
        filterAttunementOnly,
        strings.language
    ) {
        sheet.equipment.sortedEquipmentIndicesWhere(strings.locale) { item ->
            val matchesCategory = if (trimmedQuery.isNotEmpty()) {
                true
            } else {
                when (selectedTabIdx) {
                    0 -> item.type == "Weapon"
                    1 -> CharacterRules.isWearableTabType(item.type) &&
                        (selectedWearableSlot == null || CharacterRules.wearableSlotKey(item) == selectedWearableSlot)
                    2 -> item.type == "Consumable"
                    else -> item.type != "Weapon" &&
                        !CharacterRules.isWearableTabType(item.type) &&
                        item.type != "Consumable"
                }
            }
            val matchesEquipped = !effectiveFilterEquipped || item.equipped
            val matchesAttune = !filterAttunementOnly || item.requiresAttunement || item.attuned
            val matchesQuery = trimmedQuery.isEmpty() ||
                item.name.lowercase(strings.locale).contains(trimmedQuery) ||
                item.description.lowercase(strings.locale).contains(trimmedQuery) ||
                item.properties.lowercase(strings.locale).contains(trimmedQuery) ||
                item.category.lowercase(strings.locale).contains(trimmedQuery) ||
                strings.equipmentTypeName(item.type).lowercase(strings.locale).contains(trimmedQuery) ||
                (CharacterRules.isWearableTabType(item.type) &&
                    strings.wearableSlotName(CharacterRules.wearableSlotKey(item)).lowercase(strings.locale).contains(trimmedQuery))
            matchesCategory && matchesEquipped && matchesAttune && matchesQuery
        }
    }

    fun updateItem(index: Int, item: EquipmentItem, transform: (EquipmentItem) -> EquipmentItem) {
        val list = currentSheet.equipment.toMutableList()
        val targetIdx = if (item.id.isNotBlank()) {
            list.indexOfFirst { it.id == item.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list[targetIdx] = transform(list[targetIdx])
            currentOnUpdateSheet(currentSheet.copy(equipment = list))
        }
    }

    fun deleteItem(index: Int, item: EquipmentItem) {
        val list = currentSheet.equipment.toMutableList()
        val targetIdx = if (item.id.isNotBlank()) {
            list.indexOfFirst { it.id == item.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list.removeAt(targetIdx)
            currentOnUpdateSheet(currentSheet.copy(equipment = list))
        }
    }

    fun saveEquipment(index: Int, savedItem: EquipmentItem) {
        val normalized = savedItem.copy(id = savedItem.id.ifBlank { UUID.randomUUID().toString() })
        val list = currentSheet.equipment.toMutableList()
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
        currentOnUpdateSheet(currentSheet.copy(equipment = list))
    }

    fun addFromCompendium(compItem: CompendiumEquipment, isBuiltIn: Boolean) {
        val created = compItem.toEquipmentItem(isBuiltIn = isBuiltIn)
        val list = currentSheet.equipment.toMutableList()
        val isStackable = created.type == "Consumable" || created.type == "Other"
        if (isStackable) {
            val matchIdx = list.indexOfFirst { existing ->
                existing.type == created.type &&
                    existing.name.trim().equals(created.name.trim(), ignoreCase = true) &&
                    existing.usesPerUnit == created.usesPerUnit
            }
            if (matchIdx >= 0) {
                val existing = list[matchIdx]
                list[matchIdx] = existing.copy(quantity = maxOf(0, existing.quantity) + maxOf(1, created.quantity))
            } else {
                list.add(created)
            }
        } else {
            list.add(created)
        }
        currentOnUpdateSheet(currentSheet.copy(equipment = list))
        selectedTabIdx = when {
            created.type == "Weapon" -> 0
            CharacterRules.isWearableTabType(created.type) -> 1
            created.type == "Consumable" -> 2
            else -> 3
        }
    }

    val equipmentSectionBlock: @Composable () -> Unit = {
        SectionCard(
            title = strings.equipmentTitle,
            icon = "⚔",
            accent = activeAccent
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                tabLabels.forEachIndexed { idx, label ->
                    val isSelected = idx == selectedTabIdx
                    val btnAccent = tabAccents[idx]

                    Surface(
                        onClick = { selectedTabIdx = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) btnAccent else Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = label.uppercase(strings.locale),
                                color = if (isSelected) btnAccent else AppColors.Muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Text(
                text = strings.totalEquipmentWeight(
                    weightUnit.format(CharacterRules.totalEquipmentWeight(sheet), strings = strings)
                ),
                color = AppColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            if (sheet.equipment.isNotEmpty()) {
                val equipFilters = buildList {
                    if (selectedTabIdx <= 1 || trimmedQuery.isNotEmpty()) {
                        add(
                            QuickFilterOption(
                                label = strings.filterEquippedUpper,
                                selected = filterEquippedOnly,
                                accent = AppColors.Teal,
                                onToggle = { filterEquippedOnly = !filterEquippedOnly }
                            )
                        )
                    }
                    add(
                        QuickFilterOption(
                            label = strings.filterAttunementUpper,
                            selected = filterAttunementOnly,
                            accent = AppColors.Gold,
                            onToggle = { filterAttunementOnly = !filterAttunementOnly }
                        )
                    )
                }
                SearchAndFilterBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = strings.searchEquipmentPlaceholder,
                    filters = equipFilters,
                    clearFiltersLabel = strings.clearFiltersUpper,
                    onClearFilters = {
                        searchQuery = ""
                        filterEquippedOnly = false
                        filterAttunementOnly = false
                    },
                    accent = activeAccent,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            if (selectedTabIdx == 1 && trimmedQuery.isEmpty() && presentWearableSlots.size >= 2) {
                val slotScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchHorizontalScroll(slotScroll)
                    ) {
                        val allSelected = selectedWearableSlot == null
                        Surface(
                            onClick = { selectedWearableSlot = null },
                            shape = RoundedCornerShape(9.dp),
                            color = if (allSelected) AppColors.CardEquipped else AppColors.CardLight,
                            border = BorderStroke(
                                width = if (allSelected) 1.5.dp else 1.dp,
                                color = if (allSelected) AppColors.Gold else Color.Transparent
                            ),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxHeight().padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = strings.compendiumAllFilter.uppercase(strings.locale),
                                    color = if (allSelected) AppColors.Gold else AppColors.Muted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        presentWearableSlots.forEach { slotKey ->
                            val isSel = selectedWearableSlot == slotKey
                            Surface(
                                onClick = { selectedWearableSlot = if (isSel) null else slotKey },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSel) AppColors.CardEquipped else AppColors.CardLight,
                                border = BorderStroke(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) AppColors.Teal else Color.Transparent
                                ),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxHeight().padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = strings.wearableSlotName(slotKey).uppercase(strings.locale),
                                        color = if (isSel) AppColors.Teal else AppColors.Muted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    DesktopHorizontalScrollbar(
                        scrollState = slotScroll,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    )
                }
            }

            if (selectedTabIdx == 0 || selectedTabIdx == 1) {
                val fightingStyles = remember(sheet.features, sheet.equipment) {
                    CharacterRules.evaluateFightingStyles(sheet)
                }
                if (fightingStyles.isNotEmpty()) {
                    FightingStylesStatusStrip(
                        styles = fightingStyles,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }

            val nonProficientArmor = CharacterRules.nonProficientEquippedArmor(sheet)
            if (nonProficientArmor.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AppColors.RedAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AppColors.RedAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = "⚠ ${strings.armorPenaltyBanner(nonProficientArmor.joinToString(", ") { it.name })}",
                        color = AppColors.RedAccent,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (filteredIndices.isEmpty()) {
                val emptyLabel = if (hasActiveFilters) {
                    strings.noSearchMatches
                } else {
                    when (selectedTabIdx) {
                        0 -> strings.emptyWeapons
                        1 -> strings.emptyDefense
                        2 -> strings.emptyConsumables
                        else -> strings.emptyMisc
                    }
                }
                Text(
                    text = emptyLabel,
                    color = AppColors.Muted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    val columns = if (maxWidth >= 560.dp) 2 else 1
                    val rows = filteredIndices.chunked(columns)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rows.forEach { rowIndices ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max)
                            ) {
                                rowIndices.forEach { idx ->
                                    val item = sheet.equipment[idx]
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        key(item.id.ifBlank { "equip_$idx" }) {
                                            EquipmentCardRow(
                                                sheet = sheet,
                                                item = item,
                                                distanceUnit = distanceUnit,
                                                weightUnit = weightUnit,
                                                modifier = Modifier.fillMaxHeight(),
                                                onToggleEquip = {
                                                    updateItem(idx, item) { it.copy(equipped = !it.equipped) }
                                                },
                                                onToggleAttuned = {
                                                    updateItem(idx, item) {
                                                        it.copy(
                                                            requiresAttunement = true,
                                                            attuned = !it.attuned
                                                        )
                                                    }
                                                },
                                                onUseConsumable = {
                                                    updateItem(idx, item) { CharacterRules.useConsumable(it) }
                                                },
                                                onSpendCharge = {
                                                    updateItem(idx, item) { CharacterRules.spendCharge(it) }
                                                },
                                                onRegainCharge = {
                                                    updateItem(idx, item) { CharacterRules.regainCharges(it) }
                                                },
                                                onRechargeFull = {
                                                    updateItem(idx, item) { CharacterRules.rechargeItemFull(it) }
                                                },
                                                onEdit = { editingEquipment = idx to item },
                                                onDelete = { deleteItem(idx, item) },
                                                onInspect = { inspectEquipment = item }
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

            val addLabel = when (selectedTabIdx) {
                0 -> strings.addWeaponUpper
                1 -> strings.addDefenseUpper
                2 -> strings.addConsumableUpper
                else -> strings.addMiscUpper
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (equipmentCompendiums.isNotEmpty()) {
                    SmallActionButton(
                        label = strings.addFromCompendiumUpper,
                        color = AppColors.Gold,
                        onClick = { showCompendiumDialog = true },
                        modifier = Modifier.weight(1f),
                        height = 42.dp
                    )
                }
                SmallActionButton(
                    label = addLabel,
                    color = activeAccent,
                    onClick = {
                        editingEquipment = -1 to when (selectedTabIdx) {
                            0 -> EquipmentItem(name = strings.equipmentTypeName("Weapon"), type = "Weapon", category = "Simple")
                            1 -> when (selectedWearableSlot) {
                                "Armor" -> EquipmentItem(
                                    name = strings.equipmentTypeName("Armor"),
                                    type = "Armor",
                                    category = "Light",
                                    armorBase = 11,
                                    maxDexBonus = -1
                                )
                                "Shield" -> EquipmentItem(
                                    name = strings.equipmentTypeName("Shield"),
                                    type = "Shield",
                                    category = "Shield",
                                    armorClass = 2
                                )
                                else -> EquipmentItem(
                                    name = strings.equipmentTypeName("Wearable"),
                                    type = "Wearable",
                                    category = selectedWearableSlot ?: "Ring"
                                )
                            }
                            2 -> EquipmentItem(name = strings.equipmentTypeName("Consumable"), type = "Consumable", quantity = 1, usesPerUnit = 1)
                            else -> EquipmentItem(name = strings.equipmentTypeName("Other"), type = "Other", quantity = 1)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    height = 42.dp
                )
            }
        }
    }

    val coinsSectionBlock: @Composable () -> Unit = {
        CoinsSectionCard(
            sheet = sheet,
            onUpdateCoin = { key, value ->
                currentOnUpdateSheet(currentSheet.withCoin(key, value))
            },
            onEditCoin = { editingCoinKey = it }
        )
    }

    val carryingCapacityBlock: @Composable () -> Unit = {
        CarryingCapacitySectionCard(
            sheet = sheet,
            distanceUnit = distanceUnit,
            weightUnit = weightUnit
        )
    }

    val attunementBlock: @Composable () -> Unit = {
        AttunementTrackerCard(
            sheet = sheet,
            onToggleAttuned = { item ->
                val list = currentSheet.equipment.toMutableList()
                val idx = list.indexOfFirst { it.id == item.id }
                if (idx >= 0) {
                    list[idx] = list[idx].copy(attuned = !list[idx].attuned)
                    currentOnUpdateSheet(currentSheet.copy(equipment = list))
                }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isPhone = maxWidth < 720.dp

        if (isPhone) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                coinsSectionBlock()
                carryingCapacityBlock()
                attunementBlock()
                equipmentSectionBlock()
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.weight(0.68f)) {
                    equipmentSectionBlock()
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(0.32f)
                ) {
                    coinsSectionBlock()
                    carryingCapacityBlock()
                    attunementBlock()
                }
            }
        }
    }

    EquipmentTabDialogs(
        sheet = sheet,
        distanceUnit = distanceUnit,
        weightUnit = weightUnit,
        editingCoinKey = editingCoinKey,
        editingEquipment = editingEquipment,
        inspectEquipment = inspectEquipment,
        onDismissCoin = { editingCoinKey = null },
        onConfirmCoin = { key, value ->
            currentOnUpdateSheet(currentSheet.withCoin(key, value))
            editingCoinKey = null
        },
        onDismissEquipment = { editingEquipment = null },
        onSaveEquipment = { index, savedItem ->
            saveEquipment(index, savedItem)
            selectedTabIdx = when {
                savedItem.type == "Weapon" -> 0
                CharacterRules.isWearableTabType(savedItem.type) -> 1
                savedItem.type == "Consumable" -> 2
                else -> 3
            }
            editingEquipment = null
        },
        onDismissInspect = { inspectEquipment = null }
    )

    if (showCompendiumDialog) {
        val existingCounts = remember(sheet.equipment, strings.language) {
            val counts = mutableMapOf<String, Int>()
            sheet.equipment.forEach { eq ->
                val key = eq.name.trim().lowercase(strings.locale)
                val addQty = if (eq.type == "Consumable" || eq.type == "Other") maxOf(0, eq.quantity) else 1
                counts[key] = (counts[key] ?: 0) + addQty
            }
            counts
        }
        EquipmentCompendiumDialog(
            compendiums = equipmentCompendiums,
            initialTabFilter = selectedTabIdx,
            distanceUnit = distanceUnit,
            weightUnit = weightUnit,
            existingCountByNameLower = existingCounts,
            onAddItem = { item, isBuiltIn -> addFromCompendium(item, isBuiltIn) },
            onImportCompendium = onImportEquipmentCompendium,
            onDismiss = { showCompendiumDialog = false }
        )
    }
}

@Composable
internal fun AttunementTrackerCard(
    sheet: CharacterSheet,
    onToggleAttuned: (EquipmentItem) -> Unit
) {
    val strings = LocalStrings.current
    val maxSlots = CharacterRules.maxAttunementSlots(sheet)
    val attunedItems = CharacterRules.attunedItems(sheet)
    val usedCount = attunedItems.size
    val overLimit = (usedCount - maxSlots).coerceAtLeast(0)
    val accentColor = when {
        overLimit > 0 -> AppColors.RedAccent
        usedCount > 0 -> AppColors.Gold
        else -> AppColors.Teal
    }

    SectionCard(
        title = strings.attunementTitle,
        icon = "✦",
        accent = accentColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = strings.attunementSlotsLabel(usedCount, maxSlots),
                color = if (overLimit > 0) AppColors.RedAccent else AppColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(maxSlots) { idx ->
                    val filled = idx < usedCount
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (filled) accentColor else AppColors.CardLight,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = if (filled) 1f else 0.45f)),
                        modifier = Modifier.size(12.dp)
                    ) {}
                }
            }
        }

        if (maxSlots > 3) {
            Text(
                text = strings.attunementArtificerNote(maxSlots),
                color = AppColors.Teal,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (overLimit > 0) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AppColors.RedAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AppColors.RedAccent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text(
                    text = "⚠ ${strings.attunementOverLimitWarning(overLimit)}",
                    color = AppColors.RedAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        if (attunedItems.isEmpty()) {
            Text(
                text = strings.attunementEmptyHint,
                color = AppColors.Muted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                attunedItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = AppColors.CardLight,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = item.name,
                                color = AppColors.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { onToggleAttuned(item) },
                                shape = RoundedCornerShape(6.dp),
                                color = AppColors.Card,
                                border = BorderStroke(1.dp, AppColors.Muted.copy(alpha = 0.45f)),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    CloseIconCanvas(
                                        color = AppColors.Muted,
                                        modifier = Modifier.size(10.dp)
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
private fun EquipmentCardRow(
    sheet: CharacterSheet,
    item: EquipmentItem,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier,
    onToggleEquip: () -> Unit,
    onToggleAttuned: () -> Unit,
    onUseConsumable: () -> Unit,
    onSpendCharge: () -> Unit,
    onRegainCharge: () -> Unit,
    onRechargeFull: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInspect: () -> Unit
) {
    val strings = LocalStrings.current
    val isWeapon = item.type == "Weapon"
    val isArmorOrShield = CharacterRules.isDefensiveType(item.type)
    val isWearable = item.type == "Wearable"
    val isEquippable = isWeapon || isArmorOrShield || isWearable
    val isConsumable = item.type == "Consumable"
    val isNonProficientEquipped = isArmorOrShield && item.equipped && !CharacterRules.isArmorProficient(sheet, item)
    val cardBg = if (isEquippable && item.equipped) AppColors.CardEquipped else AppColors.CardLight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(cardBg, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.name,
                color = if (isNonProficientEquipped) AppColors.RedAccent else AppColors.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (isConsumable) {
                val totalUses = CharacterRules.consumableTotalUses(item)
                Text(
                    text = strings.usesLabel(totalUses),
                    color = AppColors.Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 8.dp)
                )
                SmallActionButton(
                    label = strings.useUpper,
                    color = AppColors.Teal,
                    enabled = totalUses > 0,
                    onClick = onUseConsumable,
                    height = 38.dp
                )
                Spacer(Modifier.width(4.dp))
            }
            if (isEquippable) {
                Surface(
                    onClick = onToggleEquip,
                    shape = RoundedCornerShape(10.dp),
                    color = if (item.equipped) AppColors.Teal else AppColors.Card,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) { Text("✓", fontSize = 15.sp) }
                }
                Spacer(Modifier.width(4.dp))
            }
            ItemOptionsMenu(onEdit = onEdit, onDelete = onDelete)
        }

        EquipmentCardMetadata(sheet, item, distanceUnit, weightUnit, isArmorOrShield, isConsumable)

        if (!isConsumable && item.maxCharges > 0) {
            ItemChargesRow(
                item = item,
                onSpendCharge = onSpendCharge,
                onRegainCharge = onRegainCharge,
                onRechargeFull = onRechargeFull,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (item.requiresAttunement || item.attuned || item.description.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                if (item.requiresAttunement || item.attuned) {
                    val attAccent = if (item.attuned) AppColors.Gold else AppColors.Muted
                    Surface(
                        onClick = onToggleAttuned,
                        shape = RoundedCornerShape(7.dp),
                        color = if (item.attuned) AppColors.Gold.copy(alpha = 0.16f) else AppColors.Card,
                        border = BorderStroke(1.dp, attAccent.copy(alpha = if (item.attuned) 0.75f else 0.45f)),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = if (item.attuned) strings.attunedUpper else strings.attuneUpper,
                                color = attAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (item.description.isNotBlank()) {
                    Text(
                        text = strings.showAll,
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

@Composable
private fun EquipmentCardMetadata(
    sheet: CharacterSheet,
    item: EquipmentItem,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    isArmorOrShield: Boolean,
    isConsumable: Boolean
) {
    val strings = LocalStrings.current
    val formattedWeight = weightUnit.format(maxOf(0, item.weight), strings = strings)
    when {
        item.type == "Weapon" || isArmorOrShield -> {
            Text(
                text = CharacterRules.equipmentSummary(sheet, item, distanceUnit, strings),
                color = AppColors.Muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            val prof = if (item.type == "Weapon") {
                CharacterRules.isWeaponProficient(sheet, item)
            } else {
                CharacterRules.isArmorProficient(sheet, item)
            }
            Text(
                text = strings.proficiencyLabel(prof),
                color = if (prof) AppColors.Gold else AppColors.Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (isArmorOrShield && item.equipped && !prof) {
                Text(
                    text = "⚠ ${strings.armorPenaltyNotProficient}",
                    color = AppColors.RedAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 3.dp)
                )
            } else if (CharacterRules.isWeaponPenalizedByArmor(sheet, item)) {
                Text(
                    text = "⚠ ${strings.armorPenaltyWeaponDisadv}",
                    color = AppColors.RedAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            if (item.type == "Armor" && item.category != "Special") {
                if (CharacterRules.effectiveArmorStealthDisadvantage(item)) {
                    Text(
                        text = if (item.equipped) "⚠ ${strings.armorStealthDisadvShort}" else strings.armorStealthDisadvShort,
                        color = if (item.equipped) AppColors.Gold else AppColors.Muted,
                        fontSize = 11.5.sp,
                        fontWeight = if (item.equipped) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                val minStr = CharacterRules.effectiveArmorMinStrength(item)
                if (minStr > 0) {
                    val strScore = CharacterRules.effectiveAbilityScore(sheet, "str")
                    if (item.equipped && strScore < minStr) {
                        val dwarfExempt = CharacterRules.isDwarfHeavyArmorSpeedExempt(sheet)
                        val speedDelta = distanceUnit.format(2, strings = strings)
                        Text(
                            text = if (dwarfExempt) {
                                strings.armorMinStrengthDwarfExempt(minStr)
                            } else {
                                "⚠ ${strings.armorMinStrengthPenalty(minStr, speedDelta)}"
                            },
                            color = if (dwarfExempt) AppColors.Muted else AppColors.RedAccent,
                            fontSize = 11.5.sp,
                            fontWeight = if (dwarfExempt) FontWeight.Normal else FontWeight.Bold,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    } else {
                        Text(
                            text = strings.armorMinStrengthMeta(minStr),
                            color = AppColors.Muted,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
            Text(
                text = strings.weightUpperLabel(formattedWeight),
                color = AppColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        isConsumable -> {
            Text(
                text = strings.consumableMeta(maxOf(0, item.quantity), maxOf(1, item.usesPerUnit), formattedWeight),
                color = AppColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item.type == "Wearable" -> {
            val slotLabel = strings.wearableSlotName(CharacterRules.wearableSlotKey(item))
            Text(
                text = "$slotLabel  ·  ${strings.weightUpperLabel(formattedWeight)}",
                color = AppColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        else -> {
            Text(
                text = strings.otherMeta(formattedWeight, maxOf(0, item.quantity)),
                color = AppColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
    val bonusTags = CharacterRules.passiveBonusTags(item, distanceUnit, strings)
    val magicActive = CharacterRules.areItemMagicBonusesActive(item)
    if (bonusTags.isNotEmpty()) {
        Text(
            text = bonusTags.joinToString(" · "),
            color = if (magicActive) AppColors.Teal else AppColors.Muted,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            fontWeight = if (magicActive) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
    val hasMagicBonusToGate = bonusTags.isNotEmpty() ||
        item.attackBonus != 0 ||
        item.damageBonus != 0 ||
        item.extraDamage.isNotEmpty() ||
        (item.type == "Armor" && item.armorClass != 0) ||
        (item.type == "Shield" && item.armorClass > 2)
    if (item.requiresAttunement && !item.attuned && hasMagicBonusToGate) {
        Text(
            text = "⚠ ${strings.attunementRequiredForMagicHint}",
            color = if (item.equipped) AppColors.Gold else AppColors.Muted,
            fontSize = 11.sp,
            fontWeight = if (item.equipped) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun EquipmentTabDialogs(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    editingCoinKey: String?,
    editingEquipment: Pair<Int, EquipmentItem>?,
    inspectEquipment: EquipmentItem?,
    onDismissCoin: () -> Unit,
    onConfirmCoin: (String, Int) -> Unit,
    onDismissEquipment: () -> Unit,
    onSaveEquipment: (Int, EquipmentItem) -> Unit,
    onDismissInspect: () -> Unit
) {
    val strings = LocalStrings.current
    editingCoinKey?.let { key ->
        CoinTransactionDialog(
            title = strings.coinName(key),
            currentAmount = sheet.coinAmount(key),
            max = 1_000_000,
            onDismiss = onDismissCoin,
            onConfirm = { newValue -> onConfirmCoin(key, newValue) }
        )
    }

    editingEquipment?.let { (index, item) ->
        EquipmentFormDialog(
            initialItem = item,
            distanceUnit = distanceUnit,
            weightUnit = weightUnit,
            isNew = index < 0,
            onDismiss = onDismissEquipment,
            onSave = { onSaveEquipment(index, it) }
        )
    }

    inspectEquipment?.let { item ->
        val typeLabel = strings.equipmentTypeName(item.type)
        val meta = buildList {
            add(strings.type to typeLabel)
            if (item.requiresAttunement || item.attuned) {
                add(strings.attunementMetaLabel to if (item.attuned) strings.attunedCheckLabel else strings.requiresAttunementCheckLabel)
            }
            if (item.weight > 0) add(strings.detailWeight to weightUnit.format(item.weight, strings = strings))
            if (item.type == "Armor" && item.category != "Special") {
                val minStr = CharacterRules.effectiveArmorMinStrength(item)
                if (minStr > 0) {
                    add(strings.armorMinStrengthMeta(minStr).substringBefore(":").trim() to minStr.toString())
                }
                if (CharacterRules.effectiveArmorStealthDisadvantage(item)) {
                    add(strings.skillName(4) to strings.disadvantageShortBadge)
                }
            }
            if (item.type == "Wearable") {
                add(strings.wearableSlotLabel to strings.wearableSlotName(CharacterRules.wearableSlotKey(item)))
            }
            val bonusTags = CharacterRules.passiveBonusTags(item, distanceUnit, strings)
            if (bonusTags.isNotEmpty()) {
                add(strings.passiveBonusesSectionTitle to bonusTags.joinToString(" · "))
            }
            if (item.type == "Consumable") {
                add(strings.detailInstances to maxOf(0, item.quantity).toString())
                add(strings.detailUsesPerInstance to maxOf(1, item.usesPerUnit).toString())
                add(strings.detailUsesRemaining to CharacterRules.consumableTotalUses(item).toString())
            } else if (item.type == "Other") {
                add(strings.quantity to maxOf(0, item.quantity).toString())
            }
            if (item.type != "Consumable" && item.maxCharges > 0) {
                val rem = CharacterRules.remainingCharges(item)
                val rec = strings.chargeRechargeName(item.chargeRecharge)
                val formulaSuffix = if (item.chargeRechargeFormula.isNotBlank()) " · ${item.chargeRechargeFormula}" else ""
                add(strings.chargesSectionTitle to "$rem / ${item.maxCharges} ($rec$formulaSuffix)")
            }
        }
        DetailsOverlayDialog(
            title = item.name,
            subtitle = typeLabel,
            metadata = meta,
            description = item.description,
            onDismiss = onDismissInspect
        )
    }
}

@Composable
internal fun ItemChargesRow(
    item: EquipmentItem,
    onSpendCharge: () -> Unit,
    onRegainCharge: () -> Unit,
    onRechargeFull: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val remaining = CharacterRules.remainingCharges(item)
    val max = maxOf(0, item.maxCharges)
    val counterColor = if (remaining > 0) AppColors.Gold else AppColors.RedAccent
    val rechargeLabel = buildString {
        append(strings.chargeRechargeName(item.chargeRecharge))
        if (item.chargeRechargeFormula.isNotBlank()) {
            append(" · ").append(item.chargeRechargeFormula)
        }
    }

    Surface(
        shape = RoundedCornerShape(9.dp),
        color = AppColors.Card,
        border = BorderStroke(1.dp, counterColor.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.chargesCounterLabel(remaining, max),
                    color = counterColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = rechargeLabel,
                    color = AppColors.Muted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onSpendCharge,
                enabled = remaining > 0,
                shape = RoundedCornerShape(6.dp),
                color = AppColors.CardLight,
                border = BorderStroke(1.dp, if (remaining > 0) AppColors.RedAccent.copy(alpha = 0.6f) else AppColors.Muted.copy(alpha = 0.25f)),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "−",
                        color = if (remaining > 0) AppColors.RedAccent else AppColors.Muted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                onClick = onRegainCharge,
                enabled = remaining < max,
                shape = RoundedCornerShape(6.dp),
                color = AppColors.CardLight,
                border = BorderStroke(1.dp, if (remaining < max) AppColors.Teal.copy(alpha = 0.6f) else AppColors.Muted.copy(alpha = 0.25f)),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "+",
                        color = if (remaining < max) AppColors.Teal else AppColors.Muted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (remaining < max) {
                Surface(
                    onClick = onRechargeFull,
                    shape = RoundedCornerShape(6.dp),
                    color = AppColors.CardEquipped,
                    border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.6f)),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "↻",
                            color = AppColors.Gold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FightingStylesStatusStrip(
    styles: List<it.dnd.scheda.domain.rules.FightingStyleStatus>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AppColors.CardLight,
        border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                text = strings.fightingStylesActiveTitle.uppercase(strings.locale),
                color = AppColors.Gold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            styles.forEach { status ->
                val styleName = strings.fightingStyleName(status.styleId)
                val (line, color) = if (status.active) {
                    val detail = when {
                        status.styleId == "unarmed_fighting" -> {
                            " · ${strings.fightingStyleUnarmedDetail(status.activeDetail, status.activeDetail == "1d8")}"
                        }
                        status.activeDetail.isNotBlank() -> " (${status.activeDetail})"
                        else -> ""
                    }
                    "✦ $styleName$detail" to AppColors.Teal
                } else {
                    "○ $styleName · ${strings.fightingStyleInactiveReason(status.inactiveReasonKey)}" to AppColors.Muted
                }
                Text(
                    text = line,
                    color = color,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (status.active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}
