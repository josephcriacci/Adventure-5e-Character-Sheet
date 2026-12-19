package it.dnd.scheda.ui.tabs.equipment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import it.dnd.scheda.domain.model.CompendiumEquipment
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.DesktopLazyVerticalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.platform.touchLazyVerticalDragScroll
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.Locale

private data class CompendiumEquipmentRow(
    val compendiumId: String,
    val compendiumName: String,
    val isBuiltIn: Boolean,
    val item: CompendiumEquipment
)

private val WEAPON_PROPERTY_FILTER_KEYS = listOf(
    "finesse", "light", "heavy", "two_handed", "versatile",
    "thrown", "reach", "ammunition", "loading", "special"
)

private val CONSUMABLE_SUBCATEGORIES = listOf(
    "Potion", "Scroll", "Wand", "Staff", "OtherConsumable"
)

private val WAND_NAME_REGEX = Regex("""\bwand\b|\bbacchetta\b""", RegexOption.IGNORE_CASE)
private val STAFF_NAME_REGEX = Regex("""\bstaff\b|\bbastone\b""", RegexOption.IGNORE_CASE)

private fun isMagicItem(item: CompendiumEquipment): Boolean {
    if (item.requiresAttunement || item.maxCharges > 0 ||
        item.attackBonus != 0 || item.damageBonus != 0 || item.acBonus != 0 ||
        item.unarmoredAcBase > 0 || item.allSavesBonus != 0 || item.allChecksBonus != 0 ||
        item.skillBonuses.isNotEmpty() || item.abilityScoreMinimums.isNotEmpty() ||
        item.abilityScoreBonuses.isNotEmpty() || item.senseGrants.isNotEmpty() ||
        item.defenseGrants.isNotEmpty() || item.speedModifiers.isNotEmpty() ||
        (item.type == "Armor" && item.armorClass != 0) ||
        (item.type == "Shield" && item.armorClass > 2)
    ) {
        return true
    }
    val costLow = item.cost.trim().lowercase(Locale.ROOT)
    if (costLow == "common" || costLow == "comune" ||
        costLow.startsWith("common ") || costLow.startsWith("comune ") ||
        listOf(
            "uncommon", "rare", "very rare", "legendary", "artifact", "attunement",
            "non comune", "raro", "rara", "molto raro", "molto rara",
            "leggendario", "leggendaria", "artefatto", "sintonia"
        ).any { costLow.contains(it) }
    ) {
        return true
    }
    val head = item.description.take(180).lowercase(Locale.ROOT)
    return listOf(
        "wondrous item", "oggetto meraviglioso", "requires attunement", "richiede sintonia",
        "uncommon", "very rare", "legendary", "artifact", ", rare",
        "non comune", "molto raro", "molto rara", "leggendario", "leggendaria", "artefatto", ", raro", ", rara",
        "potion, ", "pozione, ", "scroll, ", "pergamena, ", "wand, ", "bacchetta, ",
        "staff, ", "bastone, ", "rod, ", "verga, "
    ).any { head.contains(it) }
}

private fun matchesWeaponProperty(item: CompendiumEquipment, propKey: String): Boolean {
    val props = item.properties.lowercase(Locale.ROOT)
    return when (propKey) {
        "finesse" -> props.contains("finesse") || props.contains("accurat")
        "light" -> props.contains("light") || props.contains("legger")
        "heavy" -> props.contains("heavy") || props.contains("pesant")
        "two_handed" -> item.twoHanded || props.contains("two-handed") || props.contains("two handed") || props.contains("due mani")
        "versatile" -> props.contains("versatil")
        "thrown" -> props.contains("thrown") || props.contains("lancio")
        "reach" -> props.contains("reach") || props.contains("portata")
        "ammunition" -> props.contains("ammunition") || props.contains("munizion")
        "loading" -> props.contains("loading") || props.contains("ricarica") || props.contains("reload")
        "special" -> props.contains("special")
        else -> false
    }
}

private fun consumableSubcategory(item: CompendiumEquipment): String? {
    val name = item.name.trim().lowercase(Locale.ROOT)
    val head = item.description.take(120).lowercase(Locale.ROOT)
    val cat = item.category.trim().lowercase(Locale.ROOT)
    if (item.type == "Consumable" || item.type == "Other") {
        if (cat == "potion" || head.startsWith("potion") || head.startsWith("pozione") ||
            name.contains("potion") || name.contains("pozione") ||
            name.contains("elixir") || name.contains("elisir") ||
            name.startsWith("oil of ") || name.startsWith("olio di ") ||
            name.contains("philter") || name.contains("filtro ")
        ) {
            return "Potion"
        }
        if (cat == "scroll" || head.startsWith("scroll") || head.startsWith("pergamena") ||
            name.contains("scroll") || name.contains("pergamena")
        ) {
            return "Scroll"
        }
    }
    if (WAND_NAME_REGEX.containsMatchIn(name) ||
        head.startsWith("wand,") || head.startsWith("wand ") ||
        head.startsWith("bacchetta,") || head.startsWith("bacchetta ")
    ) {
        return "Wand"
    }
    val isQuarterstaff = (name == "quarterstaff" || name == "bastone ferrato") && !isMagicItem(item)
    if (!isQuarterstaff && (
            STAFF_NAME_REGEX.containsMatchIn(name) ||
                head.startsWith("staff,") || head.startsWith("staff ") ||
                head.startsWith("bastone,") || head.startsWith("bastone ")
            )
    ) {
        return "Staff"
    }
    return if (item.type == "Consumable") "OtherConsumable" else null
}

// Tab filter index: null = All, 0 = Weapons, 1 = Wearables (Armor+Shield+Wearable), 2 = Consumables, 3 = Misc
private fun matchesTabFilter(
    item: CompendiumEquipment,
    tabFilter: Int?,
    wearableSlot: String? = null,
    consumableKind: String? = null
): Boolean = when (tabFilter) {
    null -> true
    0 -> item.type == "Weapon"
    1 -> CharacterRules.isWearableTabType(item.type) &&
        (wearableSlot == null || CharacterRules.wearableSlotKey(item) == wearableSlot)
    2 -> {
        val kind = consumableSubcategory(item)
        (item.type == "Consumable" || kind != null) &&
            (consumableKind == null || kind == consumableKind)
    }
    else -> item.type != "Weapon" && !CharacterRules.isWearableTabType(item.type) && item.type != "Consumable"
}

@Composable
internal fun EquipmentCompendiumDialog(
    compendiums: List<EquipmentCompendium>,
    initialTabFilter: Int?,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    existingCountByNameLower: Map<String, Int>,
    onAddItem: (CompendiumEquipment, Boolean) -> Unit,
    onImportCompendium: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val allEntries = remember(compendiums, strings.language) {
        compendiums.flatMap { comp ->
            comp.items.map { item ->
                CompendiumEquipmentRow(
                    compendiumId = comp.id,
                    compendiumName = comp.name.ifBlank { strings.equipmentCompendiumDefaultCustomName },
                    isBuiltIn = comp.isBuiltIn,
                    item = item
                )
            }
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCompendiumId by remember { mutableStateOf("") }
    var selectedTabFilter by remember(initialTabFilter) { mutableStateOf(initialTabFilter) }
    var selectedWearableSlot by remember { mutableStateOf<String?>(null) }
    var selectedWeaponCategory by remember { mutableStateOf("") }
    var selectedWeaponAttackType by remember { mutableStateOf("") }
    var selectedMagicFilter by remember { mutableStateOf("") }
    var selectedAttunementFilter by remember { mutableStateOf("") }
    var selectedWeaponProperties by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedConsumableKind by remember { mutableStateOf<String?>(null) }
    var inspectEntry by remember { mutableStateOf<CompendiumEquipmentRow?>(null) }

    val availableWearableSlots = remember(allEntries, selectedCompendiumId) {
        val slots = allEntries
            .filter { (selectedCompendiumId.isBlank() || it.compendiumId == selectedCompendiumId) && CharacterRules.isWearableTabType(it.item.type) }
            .map { CharacterRules.wearableSlotKey(it.item) }
            .toSet()
        DnDConstants.WEARABLE_FILTER_SLOTS.filter { it in slots }
    }

    LaunchedEffect(compendiums) {
        if (selectedCompendiumId.isNotBlank() && compendiums.none { it.id == selectedCompendiumId }) {
            selectedCompendiumId = ""
        }
    }

    val filteredEntries = remember(
        allEntries,
        searchQuery,
        selectedCompendiumId,
        selectedTabFilter,
        selectedWearableSlot,
        selectedWeaponCategory,
        selectedWeaponAttackType,
        selectedMagicFilter,
        selectedAttunementFilter,
        selectedWeaponProperties,
        selectedConsumableKind,
        strings.language
    ) {
        val q = searchQuery.trim().lowercase(strings.locale)
        val matched = allEntries.filter { entry ->
            val item = entry.item
            if (selectedCompendiumId.isNotBlank() && entry.compendiumId != selectedCompendiumId) return@filter false
            if (!matchesTabFilter(
                    item = item,
                    tabFilter = selectedTabFilter,
                    wearableSlot = if (selectedTabFilter == 1) selectedWearableSlot else null,
                    consumableKind = if (selectedTabFilter == 2) selectedConsumableKind else null
                )
            ) return@filter false

            when (selectedMagicFilter) {
                "standard" -> if (isMagicItem(item)) return@filter false
                "magic" -> if (!isMagicItem(item)) return@filter false
            }
            when (selectedAttunementFilter) {
                "required" -> if (!item.requiresAttunement) return@filter false
                "none" -> if (item.requiresAttunement) return@filter false
            }

            if (selectedTabFilter == 0) {
                if (selectedWeaponCategory.isNotBlank() && item.category != selectedWeaponCategory) return@filter false
                if (selectedWeaponAttackType.isNotBlank() && item.attackType != selectedWeaponAttackType) return@filter false
                if (selectedWeaponProperties.isNotEmpty() && selectedWeaponProperties.any { !matchesWeaponProperty(item, it) }) {
                    return@filter false
                }
            }

            if (q.isNotBlank()) {
                val inName = item.name.lowercase(strings.locale).contains(q)
                val inProps = item.properties.lowercase(strings.locale).contains(q)
                val inDesc = item.description.lowercase(strings.locale).contains(q)
                if (!inName && !inProps && !inDesc) return@filter false
            }
            true
        }
        val order = CharacterRules.sortByLocaleName(matched.map { it.item.name }, strings.locale)
        order.map { matched[it] }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(
        searchQuery,
        selectedCompendiumId,
        selectedTabFilter,
        selectedWearableSlot,
        selectedWeaponCategory,
        selectedWeaponAttackType,
        selectedMagicFilter,
        selectedAttunementFilter,
        selectedWeaponProperties,
        selectedConsumableKind
    ) {
        if (filteredEntries.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val sourceKeys = remember(compendiums) { listOf("") + compendiums.map { it.id } }
    val sourceLabels = remember(compendiums, strings.language) {
        listOf(strings.compendiumAllFilter) + compendiums.map {
            it.name.ifBlank { strings.equipmentCompendiumDefaultCustomName }
        }
    }
    val weaponCatKeys = remember { listOf("", "Simple", "Martial") }
    val weaponCatLabels = remember(strings.language) {
        listOf(strings.compendiumAllFilter, strings.weaponCategoryName("Simple"), strings.weaponCategoryName("Martial"))
    }
    val weaponAtkKeys = remember { listOf("", "Melee", "Ranged") }
    val weaponAtkLabels = remember(strings.language) {
        listOf(strings.compendiumAllFilter, strings.weaponTypeName("Melee"), strings.weaponTypeName("Ranged"))
    }
    val magicKeys = remember { listOf("", "standard", "magic") }
    val magicLabels = remember(strings.language) {
        listOf(strings.compendiumAllFilter, strings.equipmentFilterStandardOption, strings.equipmentFilterMagicOption)
    }
    val attunementKeys = remember { listOf("", "required", "none") }
    val attunementLabels = remember(strings.language) {
        listOf(strings.compendiumAllFilter, strings.equipmentFilterRequiresAttunementOption, strings.equipmentFilterNoAttunementOption)
    }

    val filterChips = listOf(
        Triple(null, strings.compendiumAllFilter, AppColors.Gold),
        Triple(0, strings.equipmentTabWeapons, AppColors.Teal),
        Triple(1, strings.equipmentTabDefense, AppColors.Gold),
        Triple(2, strings.equipmentTabConsumables, AppColors.Teal),
        Triple(3, strings.equipmentTabMisc, AppColors.Muted)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AppColors.Card,
            border = BorderStroke(1.dp, AppColors.CardLight),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 860.dp)
                .fillMaxHeight(0.90f)
                .heightIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.equipmentCompendiumTitle,
                            color = AppColors.Text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.equipmentCompendiumCount(filteredEntries.size),
                            color = AppColors.Muted,
                            fontSize = 12.sp
                        )
                    }
                    SmallActionButton(
                        label = strings.compendiumImportJsonUpper,
                        color = AppColors.Gold,
                        onClick = onImportCompendium,
                        height = 38.dp
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = strings.equipmentCompendiumSearchPlaceholder,
                            color = AppColors.Muted.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.CardLight,
                        unfocusedContainerColor = AppColors.CardLight,
                        focusedTextColor = AppColors.Text,
                        unfocusedTextColor = AppColors.Text,
                        focusedBorderColor = AppColors.Teal,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = AppColors.Teal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .touchTextInputSupport()
                )

                Spacer(Modifier.height(8.dp))

                val chipScrollState = rememberScrollState()
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchHorizontalScroll(chipScrollState)
                    ) {
                        filterChips.forEach { (tabIdx, label, accent) ->
                            EquipmentFilterChip(
                                label = label.uppercase(strings.locale),
                                selected = selectedTabFilter == tabIdx,
                                accent = accent,
                                onClick = {
                                    selectedTabFilter = tabIdx
                                    if (tabIdx != 0) {
                                        selectedWeaponCategory = ""
                                        selectedWeaponAttackType = ""
                                        selectedWeaponProperties = emptySet()
                                    }
                                    if (tabIdx != 1) selectedWearableSlot = null
                                    if (tabIdx != 2) selectedConsumableKind = null
                                }
                            )
                        }
                    }
                    DesktopHorizontalScrollbar(
                        scrollState = chipScrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))

                val dropdownSpecs = buildList<@Composable (Modifier) -> Unit> {
                    if (compendiums.size > 1) {
                        add { mod ->
                            DropdownSelector(
                                label = strings.compendiumSourceLabel,
                                options = sourceLabels,
                                selectedIndex = sourceKeys.indexOf(selectedCompendiumId).coerceAtLeast(0),
                                onSelect = { idx -> selectedCompendiumId = sourceKeys.getOrElse(idx) { "" } },
                                modifier = mod
                            )
                        }
                    }
                    if (selectedTabFilter == 0) {
                        add { mod ->
                            DropdownSelector(
                                label = strings.equipmentFilterCategoryLabel,
                                options = weaponCatLabels,
                                selectedIndex = weaponCatKeys.indexOf(selectedWeaponCategory).coerceAtLeast(0),
                                onSelect = { idx -> selectedWeaponCategory = weaponCatKeys.getOrElse(idx) { "" } },
                                modifier = mod
                            )
                        }
                        add { mod ->
                            DropdownSelector(
                                label = strings.equipmentFilterAttackTypeLabel,
                                options = weaponAtkLabels,
                                selectedIndex = weaponAtkKeys.indexOf(selectedWeaponAttackType).coerceAtLeast(0),
                                onSelect = { idx -> selectedWeaponAttackType = weaponAtkKeys.getOrElse(idx) { "" } },
                                modifier = mod
                            )
                        }
                    }
                    add { mod ->
                        DropdownSelector(
                            label = strings.equipmentFilterMagicLabel,
                            options = magicLabels,
                            selectedIndex = magicKeys.indexOf(selectedMagicFilter).coerceAtLeast(0),
                            onSelect = { idx -> selectedMagicFilter = magicKeys.getOrElse(idx) { "" } },
                            modifier = mod
                        )
                    }
                    add { mod ->
                        DropdownSelector(
                            label = strings.equipmentFilterAttunementLabel,
                            options = attunementLabels,
                            selectedIndex = attunementKeys.indexOf(selectedAttunementFilter).coerceAtLeast(0),
                            onSelect = { idx -> selectedAttunementFilter = attunementKeys.getOrElse(idx) { "" } },
                            modifier = mod
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 600.dp
                    if (isWide) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            dropdownSpecs.forEach { render ->
                                render(Modifier.weight(1f))
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            dropdownSpecs.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    pair.forEach { render -> render(Modifier.weight(1f)) }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (selectedTabFilter == 0) {
                    val propScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .touchHorizontalScroll(propScrollState)
                        ) {
                            EquipmentFilterChip(
                                label = strings.compendiumAllFilter.uppercase(strings.locale),
                                selected = selectedWeaponProperties.isEmpty(),
                                accent = AppColors.Gold,
                                onClick = { selectedWeaponProperties = emptySet() }
                            )
                            WEAPON_PROPERTY_FILTER_KEYS.forEach { propKey ->
                                val isSel = propKey in selectedWeaponProperties
                                EquipmentFilterChip(
                                    label = strings.weaponPropertyFilterName(propKey).uppercase(strings.locale),
                                    selected = isSel,
                                    accent = AppColors.Teal,
                                    onClick = {
                                        selectedWeaponProperties = if (isSel) {
                                            selectedWeaponProperties - propKey
                                        } else {
                                            selectedWeaponProperties + propKey
                                        }
                                    }
                                )
                            }
                        }
                        DesktopHorizontalScrollbar(
                            scrollState = propScrollState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }

                if (selectedTabFilter == 1 && availableWearableSlots.size >= 2) {
                    val slotScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .touchHorizontalScroll(slotScrollState)
                        ) {
                            EquipmentFilterChip(
                                label = strings.compendiumAllFilter.uppercase(strings.locale),
                                selected = selectedWearableSlot == null,
                                accent = AppColors.Gold,
                                onClick = { selectedWearableSlot = null }
                            )
                            availableWearableSlots.forEach { slotKey ->
                                EquipmentFilterChip(
                                    label = strings.wearableSlotName(slotKey).uppercase(strings.locale),
                                    selected = selectedWearableSlot == slotKey,
                                    accent = AppColors.Teal,
                                    onClick = { selectedWearableSlot = if (selectedWearableSlot == slotKey) null else slotKey }
                                )
                            }
                        }
                        DesktopHorizontalScrollbar(
                            scrollState = slotScrollState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }

                if (selectedTabFilter == 2) {
                    val consScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .touchHorizontalScroll(consScrollState)
                        ) {
                            EquipmentFilterChip(
                                label = strings.compendiumAllFilter.uppercase(strings.locale),
                                selected = selectedConsumableKind == null,
                                accent = AppColors.Gold,
                                onClick = { selectedConsumableKind = null }
                            )
                            CONSUMABLE_SUBCATEGORIES.forEach { kindKey ->
                                EquipmentFilterChip(
                                    label = strings.consumableSubcategoryName(kindKey).uppercase(strings.locale),
                                    selected = selectedConsumableKind == kindKey,
                                    accent = AppColors.Teal,
                                    onClick = { selectedConsumableKind = if (selectedConsumableKind == kindKey) null else kindKey }
                                )
                            }
                        }
                        DesktopHorizontalScrollbar(
                            scrollState = consScrollState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }

                HorizontalDivider(
                    color = AppColors.CardLight,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (filteredEntries.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = strings.equipmentCompendiumNoMatches,
                                color = AppColors.Muted,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .touchLazyVerticalDragScroll(listState)
                                .padding(end = 10.dp)
                        ) {
                            itemsIndexed(
                                items = filteredEntries,
                                key = { idx, entry -> "${entry.compendiumId}_${idx}_${entry.item.id}" }
                            ) { _, entry ->
                                val ownedCount = existingCountByNameLower[entry.item.name.trim().lowercase(strings.locale)] ?: 0
                                EquipmentCompendiumEntryRow(
                                    entry = entry,
                                    ownedCount = ownedCount,
                                    distanceUnit = distanceUnit,
                                    weightUnit = weightUnit,
                                    onInspect = { inspectEntry = entry },
                                    onAdd = { onAddItem(entry.item, entry.isBuiltIn) }
                                )
                            }
                        }

                        DesktopLazyVerticalScrollbar(
                            lazyListState = listState,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                SmallActionButton(
                    label = strings.closeUpper,
                    color = AppColors.Muted,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp
                )
            }
        }
    }

    inspectEntry?.let { entry ->
        val item = entry.item
        val subtitle = buildEquipmentCompendiumSubtitle(item, weightUnit, strings)
        val meta = buildList {
            add(strings.compendiumSourceLabel to entry.compendiumName)
            add(strings.type to strings.equipmentTypeName(item.type))
            if (item.cost.isNotBlank()) add(strings.equipmentCostLabel to item.cost)
            if (item.weight > 0) add(strings.detailWeight to weightUnit.format(item.weight, strings = strings))
            if (item.type == "Weapon") {
                val dmgText = buildString {
                    append(item.dice.ifBlank { "—" })
                    if (item.damageType != DnDConstants.DAMAGE_TYPE_NONE) {
                        append(' ').append(strings.damageTypeName(item.damageType))
                    }
                }
                add(strings.summaryDamage to dmgText)
                val rangeCells = if (item.attackType == "Ranged") item.range else item.reach
                val rangeFmt = distanceUnit.formatCellRangeString(rangeCells, strings = strings)
                if (rangeFmt.isNotBlank()) {
                    add((if (item.attackType == "Ranged") strings.summaryRange else strings.summaryReach) to rangeFmt)
                }
                val props = buildList {
                    if (item.properties.isNotBlank()) add(item.properties)
                    if (item.twoHanded) add(strings.summaryTwoHanded)
                    add(strings.weaponCategoryName(item.category))
                    add(strings.weaponTypeName(item.attackType))
                }.joinToString(", ")
                add(strings.summaryProperties to props)
            } else if (item.type == "Armor") {
                add(strings.armorCategoryLabel to strings.armorCategoryName(item.category))
                add(strings.summaryBaseAc to item.armorBase.toString())
                add(
                    strings.summaryMaxDex to if (item.maxDexBonus < 0) strings.summaryUnlimited
                    else CharacterRules.formatModifier(item.maxDexBonus)
                )
            } else if (item.type == "Shield") {
                add(strings.summaryAcBonus to CharacterRules.formatModifier(item.armorClass))
            } else if (item.type == "Wearable") {
                add(strings.wearableSlotLabel to strings.wearableSlotName(CharacterRules.wearableSlotKey(item)))
            } else if (item.type == "Consumable" && item.usesPerUnit > 1) {
                add(strings.detailUsesPerInstance to item.usesPerUnit.toString())
            }
            val bonusTags = CharacterRules.passiveBonusTags(item, distanceUnit, strings)
            if (bonusTags.isNotEmpty()) {
                add(strings.passiveBonusesSectionTitle to bonusTags.joinToString(" · "))
            }
        }
        DetailsOverlayDialog(
            title = item.name,
            subtitle = subtitle,
            metadata = meta,
            description = item.description,
            onDismiss = { inspectEntry = null }
        )
    }
}

private fun buildEquipmentCompendiumSubtitle(
    item: CompendiumEquipment,
    weightUnit: WeightUnit,
    strings: AppStrings
): String = buildList {
    when (item.type) {
        "Weapon" -> {
            val dmg = buildString {
                if (item.dice.isNotBlank()) append(item.dice)
                if (item.damageType != DnDConstants.DAMAGE_TYPE_NONE) {
                    if (isNotEmpty()) append(' ')
                    append(strings.damageTypeName(item.damageType))
                }
            }
            if (dmg.isNotBlank()) add(dmg)
            add("${strings.weaponCategoryName(item.category)} · ${strings.weaponTypeName(item.attackType)}")
            if (item.properties.isNotBlank()) add(item.properties)
        }
        "Armor" -> {
            add(strings.armorCategoryName(item.category))
            val dexStr = when {
                item.maxDexBonus < 0 -> "+ ${strings.abilityShort("dex")}"
                item.maxDexBonus == 0 -> ""
                else -> "+ ${strings.abilityShort("dex")} (max ${item.maxDexBonus})"
            }
            add("${strings.summaryAcShort} ${item.armorBase} $dexStr".trim())
        }
        "Shield" -> {
            add("${strings.summaryAcShort} ${CharacterRules.formatModifier(item.armorClass)}")
        }
        "Wearable" -> {
            add(strings.wearableSlotName(CharacterRules.wearableSlotKey(item)))
        }
        "Consumable" -> {
            add(strings.equipmentTypeName("Consumable"))
            if (item.usesPerUnit > 1) add(strings.usesLabel(item.usesPerUnit))
        }
        else -> {
            add(strings.equipmentTypeName("Other"))
        }
    }
    if (item.cost.isNotBlank()) add(item.cost)
    if (item.weight > 0) add(weightUnit.format(item.weight, strings = strings))
}.joinToString(" · ")

@Composable
private fun EquipmentFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else Color.Transparent
        ),
        modifier = Modifier.height(34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                color = if (selected) accent else AppColors.Muted,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EquipmentCompendiumEntryRow(
    entry: CompendiumEquipmentRow,
    ownedCount: Int,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    onInspect: () -> Unit,
    onAdd: () -> Unit
) {
    val strings = LocalStrings.current
    val item = entry.item
    val subtitle = buildEquipmentCompendiumSubtitle(item, weightUnit, strings)
    val bonusTags = CharacterRules.passiveBonusTags(item, distanceUnit, strings)
    val owned = ownedCount > 0

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (owned) AppColors.CardEquipped else AppColors.CardLight,
        border = if (owned) BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        color = if (owned) AppColors.Teal else AppColors.Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (owned) {
                        EquipmentTagPill(strings.equipmentCompendiumOwnedCount(ownedCount), AppColors.Gold)
                    }
                }
                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (bonusTags.isNotEmpty()) {
                    Text(
                        text = bonusTags.joinToString(" · "),
                        color = AppColors.Teal,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            SmallActionButton(
                label = strings.addUpper,
                color = if (owned) AppColors.Gold else AppColors.Teal,
                onClick = onAdd,
                height = 38.dp
            )
        }
    }
}

@Composable
private fun EquipmentTagPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color),
        modifier = Modifier.height(22.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Text(
                text = text,
                color = color,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
