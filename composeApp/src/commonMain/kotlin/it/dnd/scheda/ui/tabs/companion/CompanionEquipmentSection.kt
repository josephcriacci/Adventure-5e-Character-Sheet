package it.dnd.scheda.ui.tabs.companion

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
import it.dnd.scheda.domain.model.CompanionSheet
import it.dnd.scheda.domain.model.CompendiumEquipment
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.EquipmentItem
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.CompanionRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.sortedEquipmentIndicesWhere
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.ItemOptionsMenu
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.tabs.equipment.AttunementTrackerCard
import it.dnd.scheda.ui.tabs.equipment.EquipmentCompendiumDialog
import it.dnd.scheda.ui.tabs.equipment.EquipmentFormDialog
import it.dnd.scheda.ui.tabs.equipment.ItemChargesRow
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
internal fun CompanionEquipmentSection(
    companion: CompanionSheet,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    equipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    onImportEquipmentCompendium: () -> Unit = {},
    onUpdateCompanion: (CompanionSheet) -> Unit
) {
    val strings = LocalStrings.current
    val currentCompanion by rememberUpdatedState(companion)
    val currentOnUpdateCompanion by rememberUpdatedState(onUpdateCompanion)

    var selectedTabIdx by remember(companion.id) { mutableIntStateOf(0) }
    var selectedWearableSlot by remember(companion.id) { mutableStateOf<String?>(null) }
    var editingEquipment by remember(companion.id) { mutableStateOf<Pair<Int, EquipmentItem>?>(null) }
    var inspectEquipment by remember(companion.id) { mutableStateOf<EquipmentItem?>(null) }
    var showCompendiumDialog by remember(companion.id) { mutableStateOf(false) }

    val tabLabels = listOf(
        strings.equipmentTabWeapons,
        strings.equipmentTabDefense,
        strings.equipmentTabConsumables,
        strings.equipmentTabMisc
    )
    val tabAccents = listOf(AppColors.Teal, AppColors.Gold, AppColors.Teal, AppColors.Muted)
    val activeAccent = tabAccents[selectedTabIdx]

    val presentWearableSlots = remember(companion.equipment) {
        val slots = companion.equipment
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

    val filteredIndices = remember(companion.equipment, selectedTabIdx, selectedWearableSlot, strings.language) {
        companion.equipment.sortedEquipmentIndicesWhere(strings.locale) { item ->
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
    }

    fun updateItem(index: Int, item: EquipmentItem, transform: (EquipmentItem) -> EquipmentItem) {
        val list = currentCompanion.equipment.toMutableList()
        val targetIdx = if (item.id.isNotBlank()) {
            list.indexOfFirst { it.id == item.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list[targetIdx] = transform(list[targetIdx])
            currentOnUpdateCompanion(currentCompanion.copy(equipment = list))
        }
    }

    fun deleteItem(index: Int, item: EquipmentItem) {
        val list = currentCompanion.equipment.toMutableList()
        val targetIdx = if (item.id.isNotBlank()) {
            list.indexOfFirst { it.id == item.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list.removeAt(targetIdx)
            currentOnUpdateCompanion(currentCompanion.copy(equipment = list))
        }
    }

    fun saveEquipment(index: Int, savedItem: EquipmentItem) {
        val normalized = savedItem.copy(id = savedItem.id.ifBlank { UUID.randomUUID().toString() })
        val list = currentCompanion.equipment.toMutableList()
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
        currentOnUpdateCompanion(currentCompanion.copy(equipment = list))
    }

    fun addFromCompendium(compItem: CompendiumEquipment, isBuiltIn: Boolean) {
        val created = compItem.toEquipmentItem(isBuiltIn = isBuiltIn)
        val list = currentCompanion.equipment.toMutableList()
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
        currentOnUpdateCompanion(currentCompanion.copy(equipment = list))
        selectedTabIdx = when {
            created.type == "Weapon" -> 0
            CharacterRules.isWearableTabType(created.type) -> 1
            created.type == "Consumable" -> 2
            else -> 3
        }
    }

    val companionAsSheet = remember(companion) { companion.toCharacterSheet() }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
    AttunementTrackerCard(
        sheet = companionAsSheet,
        onToggleAttuned = { target ->
            val list = currentCompanion.equipment.toMutableList()
            val idx = list.indexOfFirst { it.id == target.id }
            if (idx >= 0) {
                list[idx] = list[idx].copy(attuned = !list[idx].attuned)
                currentOnUpdateCompanion(currentCompanion.copy(equipment = list))
            }
        }
    )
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
                weightUnit.format(CompanionRules.totalEquipmentWeight(companion), strings = strings)
            ),
            color = AppColors.Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        if (selectedTabIdx == 1 && presentWearableSlots.size >= 2) {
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

        if (filteredIndices.isEmpty()) {
            val emptyLabel = when (selectedTabIdx) {
                0 -> strings.emptyWeapons
                1 -> strings.emptyDefense
                2 -> strings.emptyConsumables
                else -> strings.emptyMisc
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
                                val item = companion.equipment[idx]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    key(item.id.ifBlank { "comp_equip_$idx" }) {
                                        CompanionEquipmentCardRow(
                                            companion = companion,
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

    editingEquipment?.let { (index, item) ->
        EquipmentFormDialog(
            initialItem = item,
            distanceUnit = distanceUnit,
            weightUnit = weightUnit,
            isNew = index < 0,
            onDismiss = { editingEquipment = null },
            onSave = { savedItem ->
                saveEquipment(index, savedItem)
                selectedTabIdx = when {
                    savedItem.type == "Weapon" -> 0
                    CharacterRules.isWearableTabType(savedItem.type) -> 1
                    savedItem.type == "Consumable" -> 2
                    else -> 3
                }
                editingEquipment = null
            }
        )
    }

    inspectEquipment?.let { item ->
        val typeLabel = strings.equipmentTypeName(item.type)
        val meta = buildList {
            add(strings.type to typeLabel)
            if (item.weight > 0) add(strings.detailWeight to weightUnit.format(item.weight, strings = strings))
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
            onDismiss = { inspectEquipment = null }
        )
    }

    if (showCompendiumDialog) {
        val existingCounts = remember(companion.equipment, strings.language) {
            val counts = mutableMapOf<String, Int>()
            companion.equipment.forEach { eq ->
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
private fun CompanionEquipmentCardRow(
    companion: CompanionSheet,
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
    val isNonProficientEquipped = isArmorOrShield && item.equipped && !CompanionRules.isArmorProficient(companion, item)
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

        CompanionEquipmentCardMetadata(companion, item, distanceUnit, weightUnit, isArmorOrShield, isConsumable)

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
private fun CompanionEquipmentCardMetadata(
    companion: CompanionSheet,
    item: EquipmentItem,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    isArmorOrShield: Boolean,
    isConsumable: Boolean
) {
    val strings = LocalStrings.current
    val asSheet = remember(companion) { companion.toCharacterSheet() }
    val formattedWeight = weightUnit.format(maxOf(0, item.weight), strings = strings)
    when {
        item.type == "Weapon" || isArmorOrShield -> {
            Text(
                text = CompanionRules.equipmentSummary(companion, item, distanceUnit, strings),
                color = AppColors.Muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            val prof = if (item.type == "Weapon") {
                CompanionRules.isWeaponProficient(companion, item)
            } else {
                CompanionRules.isArmorProficient(companion, item)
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
            } else if (CharacterRules.isWeaponPenalizedByArmor(asSheet, item)) {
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
                    val strScore = CharacterRules.effectiveAbilityScore(asSheet, "str")
                    if (item.equipped && strScore < minStr) {
                        val speedDelta = distanceUnit.format(2, strings = strings)
                        Text(
                            text = "⚠ ${strings.armorMinStrengthPenalty(minStr, speedDelta)}",
                            color = AppColors.RedAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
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
