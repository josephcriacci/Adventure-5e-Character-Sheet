package it.dnd.scheda.ui.tabs.spells

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import it.dnd.scheda.domain.model.CompendiumSpell
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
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
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.Locale

private data class CompendiumEntryRow(
    val compendiumId: String,
    val compendiumName: String,
    val isBuiltIn: Boolean,
    val spell: CompendiumSpell,
    val expandedBySubclass: Boolean = false
)

private val CASTER_NAME_TO_STANDARD_CLASS = mapOf(
    "bard" to "Bard",
    "bardo" to "Bard",
    "cleric" to "Cleric",
    "chierico" to "Cleric",
    "druid" to "Druid",
    "druido" to "Druid",
    "paladin" to "Paladin",
    "paladino" to "Paladin",
    "ranger" to "Ranger",
    "sorcerer" to "Sorcerer",
    "stregone" to "Sorcerer",
    "warlock" to "Warlock",
    "wizard" to "Wizard",
    "mago" to "Wizard",
    "artificer" to "Artificer",
    "artefice" to "Artificer"
)

private fun inferInitialClassFilter(casterClassName: String, availableClasses: List<String>): String {
    val normalized = casterClassName.trim().lowercase(Locale.ROOT)
    if (normalized.isEmpty()) return ""
    CASTER_NAME_TO_STANDARD_CLASS[normalized]?.let { mapped ->
        if (mapped in availableClasses) return mapped
    }
    for ((alias, canonical) in CASTER_NAME_TO_STANDARD_CLASS) {
        if (normalized.contains(alias) && canonical in availableClasses) {
            return canonical
        }
    }
    return availableClasses.firstOrNull { it.equals(casterClassName.trim(), ignoreCase = true) }.orEmpty()
}

@Composable
internal fun SpellCompendiumDialog(
    compendiums: List<SpellCompendium>,
    activeCasterClassName: String,
    activeCasterSubclassName: String = "",
    expandedSpellList: List<String> = emptyList(),
    expandedSpellClasses: List<String> = emptyList(),
    existingSpellNamesLower: Set<String>,
    distanceUnit: DistanceUnit = DistanceUnit.FEET,
    onAddSpell: (CompendiumSpell) -> Unit,
    onImportCompendium: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val allEntries = remember(compendiums) {
        compendiums.flatMap { comp ->
            comp.spells.map { spell ->
                CompendiumEntryRow(
                    compendiumId = comp.id,
                    compendiumName = comp.name.ifBlank { strings.compendiumDefaultCustomName },
                    isBuiltIn = comp.isBuiltIn,
                    spell = spell
                )
            }
        }
    }

    val availableClasses = remember(allEntries) {
        allEntries.flatMap { it.spell.classes }.distinct().sorted()
    }
    val expandedSpellKeys = remember(expandedSpellList) {
        CharacterCompendiumSync.expandSpellKeySet(expandedSpellList)
    }
    val expandedClassesLower = remember(expandedSpellClasses) {
        expandedSpellClasses.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
    }
    val inferredBaseClass = remember(activeCasterClassName, availableClasses, expandedClassesLower) {
        inferInitialClassFilter(activeCasterClassName, availableClasses).ifBlank {
            expandedClassesLower.firstNotNullOfOrNull { ec ->
                availableClasses.firstOrNull { it.equals(ec, ignoreCase = true) }
            }.orEmpty()
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCompendiumId by remember { mutableStateOf("") }
    var selectedClass by remember(inferredBaseClass) {
        mutableStateOf(inferredBaseClass)
    }
    var selectedLevel by remember { mutableStateOf<Int?>(null) }
    var selectedSchool by remember { mutableStateOf("") }
    var inspectEntry by remember { mutableStateOf<CompendiumEntryRow?>(null) }

    LaunchedEffect(compendiums) {
        if (selectedCompendiumId.isNotBlank() && compendiums.none { it.id == selectedCompendiumId }) {
            selectedCompendiumId = ""
        }
    }

    val filteredEntries = remember(
        allEntries,
        searchQuery,
        selectedCompendiumId,
        selectedClass,
        selectedLevel,
        selectedSchool,
        inferredBaseClass,
        expandedSpellKeys,
        expandedClassesLower,
        strings.language
    ) {
        val q = searchQuery.trim().lowercase(strings.locale)
        val matched = allEntries.mapNotNull { entry ->
            if (selectedCompendiumId.isNotBlank() && entry.compendiumId != selectedCompendiumId) return@mapNotNull null
            if (selectedLevel != null && entry.spell.level != selectedLevel) return@mapNotNull null
            if (selectedSchool.isNotBlank() && !entry.spell.school.equals(selectedSchool, ignoreCase = true)) return@mapNotNull null
            val isNativeClassMatch = selectedClass.isBlank() ||
                entry.spell.classes.any { it.equals(selectedClass, ignoreCase = true) }
            val isFilteringActiveCaster = selectedClass.isNotBlank() &&
                selectedClass.equals(inferredBaseClass, ignoreCase = true)
            val isSubclassExpandedMatch = isFilteringActiveCaster && (
                CharacterCompendiumSync.matchesExpandedSpell(entry.spell, expandedSpellKeys) ||
                    entry.spell.classes.any { it.trim().lowercase(Locale.ROOT) in expandedClassesLower }
                )
            if (!isNativeClassMatch && !isSubclassExpandedMatch) return@mapNotNull null
            if (q.isNotBlank()) {
                val inName = entry.spell.name.lowercase(strings.locale).contains(q)
                val inDesc = entry.spell.description.lowercase(strings.locale).contains(q)
                if (!inName && !inDesc) return@mapNotNull null
            }
            if (!isNativeClassMatch && isSubclassExpandedMatch) {
                entry.copy(expandedBySubclass = true)
            } else {
                entry
            }
        }
        val order = CharacterRules.sortByLocaleName(matched.map { it.spell.name }, strings.locale)
        order.map { matched[it] }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(searchQuery, selectedCompendiumId, selectedClass, selectedLevel, selectedSchool) {
        if (filteredEntries.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val classKeys = remember(availableClasses) { listOf("") + availableClasses }
    val classLabels = remember(availableClasses, strings.language) {
        listOf(strings.compendiumAllFilter) + availableClasses.map { strings.spellClassDisplayName(it) }
    }
    val schoolKeys = remember { listOf("") + DnDConstants.SPELL_SCHOOLS }
    val schoolLabels = remember(strings.language) {
        listOf(strings.compendiumAllFilter) + DnDConstants.SPELL_SCHOOLS.map { strings.spellSchoolName(it) }
    }
    val sourceKeys = remember(compendiums) { listOf("") + compendiums.map { it.id } }
    val sourceLabels = remember(compendiums, strings.language) {
        listOf(strings.compendiumAllFilter) + compendiums.map { it.name.ifBlank { strings.compendiumDefaultCustomName } }
    }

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
                .widthIn(max = 760.dp)
                .fillMaxHeight(0.88f)
                .heightIn(max = 720.dp)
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
                            text = strings.spellCompendiumTitle,
                            color = AppColors.Text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.compendiumSpellCount(filteredEntries.size),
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
                            text = strings.compendiumSearchPlaceholder,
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

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (compendiums.size > 1) {
                        DropdownSelector(
                            label = strings.compendiumSourceLabel,
                            options = sourceLabels,
                            selectedIndex = sourceKeys.indexOf(selectedCompendiumId).coerceAtLeast(0),
                            onSelect = { idx -> selectedCompendiumId = sourceKeys.getOrElse(idx) { "" } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (availableClasses.isNotEmpty()) {
                        DropdownSelector(
                            label = strings.compendiumClassFilterLabel,
                            options = classLabels,
                            selectedIndex = classKeys.indexOf(selectedClass).coerceAtLeast(0),
                            onSelect = { idx -> selectedClass = classKeys.getOrElse(idx) { "" } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DropdownSelector(
                        label = strings.compendiumSchoolFilterLabel,
                        options = schoolLabels,
                        selectedIndex = schoolKeys.indexOf(selectedSchool).coerceAtLeast(0),
                        onSelect = { idx -> selectedSchool = schoolKeys.getOrElse(idx) { "" } },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(8.dp))

                val levelScrollState = rememberScrollState()
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchHorizontalScroll(levelScrollState)
                    ) {
                        LevelFilterChip(
                            label = strings.compendiumAllFilter.uppercase(strings.locale),
                            selected = selectedLevel == null,
                            accent = AppColors.Gold,
                            onClick = { selectedLevel = null }
                        )
                        (0..9).forEach { lvl ->
                            LevelFilterChip(
                                label = strings.spellLevelLabel(lvl).uppercase(strings.locale),
                                selected = selectedLevel == lvl,
                                accent = if (lvl == 0) AppColors.Gold else AppColors.Teal,
                                onClick = { selectedLevel = if (selectedLevel == lvl) null else lvl }
                            )
                        }
                    }
                    DesktopHorizontalScrollbar(
                        scrollState = levelScrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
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
                                text = strings.compendiumNoMatches,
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
                                key = { idx, item -> "${item.compendiumId}_${idx}_${item.spell.name}" }
                            ) { _, entry ->
                                val alreadyAdded = entry.spell.name.trim().lowercase(strings.locale) in existingSpellNamesLower
                                CompendiumSpellRow(
                                    entry = entry,
                                    alreadyAdded = alreadyAdded,
                                    subclassLabel = if (entry.expandedBySubclass) activeCasterSubclassName else "",
                                    onInspect = { inspectEntry = entry },
                                    onAdd = { onAddSpell(entry.spell) }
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
        val spell = entry.spell
        val lvlLabel = strings.spellLevelLabel(spell.level)
        val subtitle = buildString {
            append(lvlLabel)
            if (spell.school.isNotBlank()) append(" · ").append(strings.spellSchoolName(spell.school))
            if (spell.ritual) append(" (${strings.ritualSuffix})")
        }
        val meta = buildList {
            add(strings.compendiumSourceLabel to entry.compendiumName)
            if (entry.expandedBySubclass && activeCasterSubclassName.isNotBlank()) {
                add(strings.subclassLabel to activeCasterSubclassName)
            }
            if (spell.classes.isNotEmpty()) {
                add(
                    strings.compendiumClassFilterLabel to spell.classes.joinToString(", ") {
                        strings.spellClassDisplayName(it)
                    }
                )
            }
            if (spell.concentration) {
                add(strings.concentrationMetaLabel to strings.yes)
            }
        }
        DetailsOverlayDialog(
            title = spell.name,
            subtitle = subtitle,
            metadata = meta,
            description = distanceUnit.formatTextDistances(spell.description, strings),
            onDismiss = { inspectEntry = null }
        )
    }
}

@Composable
private fun LevelFilterChip(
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
private fun CompendiumSpellRow(
    entry: CompendiumEntryRow,
    alreadyAdded: Boolean,
    subclassLabel: String = "",
    onInspect: () -> Unit,
    onAdd: () -> Unit
) {
    val strings = LocalStrings.current
    val spell = entry.spell
    val subtitle = buildString {
        append(strings.spellLevelLabel(spell.level))
        if (spell.school.isNotBlank()) append(" · ").append(strings.spellSchoolName(spell.school))
        if (spell.classes.isNotEmpty()) {
            append(" · ")
            append(spell.classes.joinToString(", ") { strings.spellClassDisplayName(it) })
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (alreadyAdded) AppColors.CardEquipped else AppColors.CardLight,
        border = if (alreadyAdded) BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.55f)) else null,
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
                        text = spell.name,
                        color = if (alreadyAdded) AppColors.Teal else AppColors.Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (spell.concentration) {
                        SpellTagBadge("C", AppColors.Gold)
                    }
                    if (spell.ritual) {
                        SpellTagBadge("R", AppColors.Teal)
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
                if (subclassLabel.isNotBlank()) {
                    Text(
                        text = "★ $subclassLabel",
                        color = AppColors.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            SmallActionButton(
                label = if (alreadyAdded) strings.compendiumAddedUpper else strings.addUpper,
                color = if (alreadyAdded) AppColors.Gold else AppColors.Teal,
                onClick = onAdd,
                height = 38.dp
            )
        }
    }
}
