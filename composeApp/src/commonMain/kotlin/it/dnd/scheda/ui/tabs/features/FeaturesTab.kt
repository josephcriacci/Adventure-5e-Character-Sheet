package it.dnd.scheda.ui.tabs.features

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
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompendiumFeaturePool
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.SpellcastingProgression
import it.dnd.scheda.domain.rules.sortedIndicesWhere
import java.util.Locale
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppIntField
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.ItemOptionsMenu
import it.dnd.scheda.ui.components.QuickFilterOption
import it.dnd.scheda.ui.components.SearchAndFilterBar
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.components.StepIconButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.tabs.spells.SpellCompendiumDialog
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
fun FeaturesTabContent(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit = DistanceUnit.FEET,
    characterCompendiums: List<CharacterCompendium> = emptyList(),
    spellCompendiums: List<SpellCompendium> = emptyList(),
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val currentSheet by rememberUpdatedState(sheet)
    val currentOnUpdateSheet by rememberUpdatedState(onUpdateSheet)

    val catalog = remember(characterCompendiums) {
        CharacterCompendiumSync.mergeCatalog(characterCompendiums)
    }

    var selectedCategoryIdx by remember { mutableIntStateOf(0) }
    var editingFeature by remember { mutableStateOf<Pair<Int, FeatureItem>?>(null) }
    var inspectFeature by remember { mutableStateOf<FeatureItem?>(null) }
    var activePoolPicker by remember { mutableStateOf<CompendiumFeaturePool?>(null) }
    var showSubclassPicker by remember { mutableStateOf(false) }
    var showVariantPicker by remember { mutableStateOf(false) }
    var showInnateSpellPicker by remember { mutableStateOf(false) }

    val categories = DnDConstants.FEATURE_CATEGORIES
    val categoryAccents = listOf(AppColors.Gold, AppColors.Teal, AppColors.Muted)
    val safeCatIdx = selectedCategoryIdx.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
    val activeCategory = categories.getOrElse(safeCatIdx) { "Misc" }
    val activeAccent = categoryAccents.getOrElse(safeCatIdx) { AppColors.Muted }
    val isClassFeatureTab = activeCategory == "Class Feature"

    val characterClasses = sheet.effectiveHitDice
    val hasMultipleClasses = characterClasses.size > 1
    var selectedClassId by remember(sheet.id) {
        mutableStateOf(characterClasses.first().id)
    }

    LaunchedEffect(characterClasses) {
        if (characterClasses.none { it.id == selectedClassId }) {
            selectedClassId = characterClasses.first().id
        }
    }

    val activeClassIndex = characterClasses.indexOfFirst { it.id == selectedClassId }.let {
        if (it >= 0) it else 0
    }
    val activeClass = characterClasses[activeClassIndex]
    val activeClassName = CharacterRules.classDisplayName(activeClass, activeClassIndex, strings)
    val activeClassLevel = activeClass.count.coerceIn(1, 20)

    val matchedClass = remember(catalog, activeClass.className, activeClass.isCustomClass, sheet.autoSyncCompendium) {
        if (sheet.autoSyncCompendium && catalog.classes.isNotEmpty() && !activeClass.isCustomClass) {
            catalog.findClassByName(activeClass.className)
        } else {
            null
        }
    }
    val canChooseSubclass = matchedClass != null &&
        matchedClass.subclasses.isNotEmpty() &&
        activeClassLevel >= matchedClass.subclassLevel
    val matchedSub = remember(catalog, matchedClass, activeClass.subclassName) {
        catalog.findSubclass(matchedClass, activeClass.subclassName)
    }
    val canChooseVariant = matchedSub != null &&
        matchedSub.variants.isNotEmpty() &&
        activeClassLevel >= matchedSub.variantLevel

    val activePools = remember(catalog, activeClass.className, activeClass.subclassName, activeClassLevel) {
        val combined = buildList {
            matchedClass?.featurePools?.let(::addAll)
            matchedSub?.featurePools?.let(::addAll)
        }
        combined.filter { it.options.isNotEmpty() && it.maxChoicesForLevel(activeClassLevel) > 0 }
    }

    fun applySubclassSelection(nextSubName: String) {
        val cleanSub = nextSubName.trim()
        val updatedEntries = currentSheet.effectiveHitDice.map { entry ->
            if (entry.id != activeClass.id) {
                entry
            } else {
                val keptVariant = if (entry.subclassName.equals(cleanSub, ignoreCase = true)) {
                    entry.subclassVariant
                } else {
                    ""
                }
                val isThirdCaster = SpellcastingProgression.isThirdCasterSubclass(cleanSub)
                val wasThirdCaster = SpellcastingProgression.isThirdCasterSubclass(entry.subclassName)
                var updated = when {
                    isThirdCaster -> entry.copy(
                        subclassName = cleanSub,
                        subclassVariant = keptVariant,
                        isSpellcaster = true,
                        isPreparedCaster = false,
                        isHalfCaster = false,
                        castingAbility = "int"
                    )
                    wasThirdCaster && matchedClass != null && !matchedClass.isSpellcaster -> entry.copy(
                        subclassName = cleanSub,
                        subclassVariant = keptVariant,
                        isSpellcaster = false,
                        cantripLimit = 0,
                        preparedSpellLimit = 0
                    )
                    else -> entry.copy(subclassName = cleanSub, subclassVariant = keptVariant)
                }
                if (updated.isSpellcaster) {
                    val limits = SpellcastingProgression.computeClassSpellLimits(updated, catalog)
                    if (limits != null) {
                        updated = updated.copy(
                            cantripLimit = limits.cantrips.coerceIn(0, 99),
                            preparedSpellLimit = (limits.knownSpells ?: updated.preparedSpellLimit).coerceIn(0, 99)
                        )
                    }
                }
                updated
            }
        }
        val updatedSlots = if (SpellcastingProgression.hasAutoTrackedSpellSlots(updatedEntries, catalog, currentSheet.autoSyncCompendium)) {
            SpellcastingProgression.computeSpellSlots(
                classEntries = updatedEntries,
                existingSlots = currentSheet.slots,
                catalog = catalog,
                slotMaxBonuses = currentSheet.slotMaxBonuses
            )
        } else {
            currentSheet.slots
        }
        val updatedFeatures = CharacterCompendiumSync.syncFeatures(
            existingFeatures = currentSheet.features,
            raceName = currentSheet.race,
            backgroundName = currentSheet.background,
            classEntries = updatedEntries,
            catalog = catalog,
            language = strings.language
        )
        val updatedSpells = CharacterCompendiumSync.syncSubclassSpells(
            existingSpells = currentSheet.spells,
            classEntries = updatedEntries,
            catalog = catalog,
            spellCompendiums = spellCompendiums
        )
        val firstCaster = updatedEntries.firstOrNull { it.isSpellcaster }
        val baseNext = currentSheet.copy(
            hitDice = updatedEntries,
            isSpellcaster = firstCaster != null,
            castingAbility = firstCaster?.castingAbility ?: currentSheet.castingAbility,
            preparedSpellLimit = firstCaster?.preparedSpellLimit ?: currentSheet.preparedSpellLimit,
            cantripLimit = firstCaster?.cantripLimit ?: currentSheet.cantripLimit,
            slots = updatedSlots,
            spells = updatedSpells,
            features = updatedFeatures
        )
        val finalNext = if (currentSheet.autoSyncCompendium) {
            CharacterCompendiumSync.syncAllClassProficiencies(baseNext, catalog, strings.language)
        } else {
            baseNext
        }
        currentOnUpdateSheet(finalNext)
    }

    fun applySubclassVariantSelection(nextVariantName: String) {
        val cleanVar = nextVariantName.trim()
        val updatedEntries = currentSheet.effectiveHitDice.map { entry ->
            if (entry.id != activeClass.id) entry else entry.copy(subclassVariant = cleanVar)
        }
        val updatedFeatures = CharacterCompendiumSync.syncFeatures(
            existingFeatures = currentSheet.features,
            raceName = currentSheet.race,
            backgroundName = currentSheet.background,
            classEntries = updatedEntries,
            catalog = catalog,
            language = strings.language
        )
        val updatedSpells = CharacterCompendiumSync.syncSubclassSpells(
            existingSpells = currentSheet.spells,
            classEntries = updatedEntries,
            catalog = catalog,
            spellCompendiums = spellCompendiums
        )
        val baseNext = currentSheet.copy(
            hitDice = updatedEntries,
            spells = updatedSpells,
            features = updatedFeatures
        )
        val finalNext = if (currentSheet.autoSyncCompendium) {
            CharacterCompendiumSync.syncAllClassProficiencies(baseNext, catalog, strings.language)
        } else {
            baseNext
        }
        currentOnUpdateSheet(finalNext)
    }

    fun updateFeatureUsed(index: Int, feature: FeatureItem, newUsed: Int) {
        val list = currentSheet.features.toMutableList()
        val targetIdx = if (feature.id.isNotBlank()) {
            list.indexOfFirst { it.id == feature.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list[targetIdx] = list[targetIdx].copy(used = newUsed)
            currentOnUpdateSheet(currentSheet.copy(features = list))
        }
    }

    fun deleteFeature(index: Int, feature: FeatureItem) {
        val list = currentSheet.features.toMutableList()
        val targetIdx = if (feature.id.isNotBlank()) {
            list.indexOfFirst { it.id == feature.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list.removeAt(targetIdx)
            currentOnUpdateSheet(currentSheet.copy(features = list))
        }
    }

    fun saveFeature(index: Int, saved: FeatureItem) {
        val resolvedClassId = if (saved.category == "Class Feature") {
            saved.classId.ifBlank { activeClass.id }
        } else {
            ""
        }
        val normalized = saved.copy(
            id = saved.id.ifBlank { UUID.randomUUID().toString() },
            classId = resolvedClassId
        )
        val list = currentSheet.features.toMutableList()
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
        if (normalized.category == "Class Feature" && normalized.classId.isNotBlank()) {
            selectedClassId = normalized.classId
        }
        currentOnUpdateSheet(currentSheet.copy(features = list))
    }

    var searchQuery by remember(sheet.id) { mutableStateOf("") }
    var filterWithUsesOnly by remember(sheet.id) { mutableStateOf(false) }
    val trimmedQuery = searchQuery.trim().lowercase(strings.locale)
    val hasActiveFilters = trimmedQuery.isNotEmpty() || filterWithUsesOnly

    val sortedIndices = remember(
        sheet.features,
        activeCategory,
        characterClasses,
        activeClass.id,
        trimmedQuery,
        filterWithUsesOnly,
        strings.language
    ) {
        sheet.features.sortedIndicesWhere({ it.name }, strings.locale) { feature ->
            val matchesCategory = if (trimmedQuery.isNotEmpty()) {
                true
            } else {
                val inCat = if (feature.category in categories) {
                    feature.category == activeCategory
                } else {
                    activeCategory == "Misc"
                }
                if (!inCat) {
                    false
                } else if (isClassFeatureTab) {
                    CharacterRules.effectiveFeatureClassId(sheet, feature) == activeClass.id
                } else {
                    true
                }
            }
            val matchesUses = !filterWithUsesOnly || CharacterRules.featureMaxUses(sheet, feature) > 0
            val matchesQuery = trimmedQuery.isEmpty() ||
                feature.name.lowercase(strings.locale).contains(trimmedQuery) ||
                feature.description.lowercase(strings.locale).contains(trimmedQuery)
            matchesCategory && matchesUses && matchesQuery
        }
    }

    SectionCard(
        title = strings.featuresTitle,
        icon = "✦",
        accent = activeAccent
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            categories.forEachIndexed { idx, categoryName ->
                val isSelected = idx == safeCatIdx
                val btnAccent = categoryAccents.getOrElse(idx) { AppColors.Muted }
                val shortLabel = strings.featureCategoryShort(categoryName)

                Surface(
                    onClick = { selectedCategoryIdx = idx },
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
                            text = shortLabel.uppercase(strings.locale),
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

        if (isClassFeatureTab && hasMultipleClasses) {
            FeatureClassSwitcherBar(
                classes = characterClasses,
                selectedClassId = activeClass.id,
                onSelect = { selectedClassId = it },
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (isClassFeatureTab && (canChooseSubclass || canChooseVariant || activePools.isNotEmpty())) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                if (canChooseSubclass) {
                    val hasSubclass = activeClass.subclassName.isNotBlank()
                    val subAccent = if (hasSubclass) AppColors.Teal else AppColors.Gold
                    Surface(
                        onClick = { showSubclassPicker = true },
                        shape = RoundedCornerShape(11.dp),
                        color = AppColors.CardLight,
                        border = BorderStroke(
                            width = 1.dp,
                            color = subAccent.copy(alpha = if (!hasSubclass) 0.65f else 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasSubclass) {
                                        "${strings.subclassLabel}: ${activeClass.subclassName}"
                                    } else {
                                        strings.subclassLabel
                                    },
                                    color = AppColors.Text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!hasSubclass) {
                                    Text(
                                        text = strings.featurePoolRemainingHint(1),
                                        color = AppColors.Gold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = subAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, subAccent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${if (hasSubclass) 1 else 0} / 1",
                                    color = subAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AppColors.Teal.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.60f))
                            ) {
                                Text(
                                    text = if (hasSubclass) strings.subclassBannerChangeUpper else strings.racePickerChangeUpper,
                                    color = AppColors.Teal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                if (canChooseVariant) {
                    val hasVariant = activeClass.subclassVariant.isNotBlank()
                    val varAccent = if (hasVariant) AppColors.Teal else AppColors.Gold
                    val varLabel = matchedSub?.variantLabel?.ifBlank { strings.subclassVariantDefaultLabel }
                        ?: strings.subclassVariantDefaultLabel
                    Surface(
                        onClick = { showVariantPicker = true },
                        shape = RoundedCornerShape(11.dp),
                        color = AppColors.CardLight,
                        border = BorderStroke(
                            width = 1.dp,
                            color = varAccent.copy(alpha = if (!hasVariant) 0.65f else 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasVariant) "$varLabel: ${activeClass.subclassVariant}" else varLabel,
                                    color = AppColors.Text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!hasVariant) {
                                    Text(
                                        text = strings.featurePoolRemainingHint(1),
                                        color = AppColors.Gold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = varAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, varAccent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${if (hasVariant) 1 else 0} / 1",
                                    color = varAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AppColors.Teal.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.60f))
                            ) {
                                Text(
                                    text = if (hasVariant) strings.subclassBannerChangeUpper else strings.racePickerChangeUpper,
                                    color = AppColors.Teal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                activePools.forEach { pool ->
                    val tagPrefix = "opt:${activeClass.id}:${pool.id.lowercase(Locale.ROOT)}:"
                    val chosenCount = sheet.features.count { feat ->
                        feat.sourceTag.trim().lowercase(Locale.ROOT).startsWith(tagPrefix.lowercase(Locale.ROOT))
                    }
                    val maxCount = pool.maxChoicesForLevel(activeClassLevel)
                    val remaining = (maxCount - chosenCount).coerceAtLeast(0)
                    val accentColor = if (chosenCount == maxCount) AppColors.Teal else AppColors.Gold

                    Surface(
                        onClick = { activePoolPicker = pool },
                        shape = RoundedCornerShape(11.dp),
                        color = AppColors.CardLight,
                        border = BorderStroke(
                            width = 1.dp,
                            color = accentColor.copy(alpha = if (remaining > 0) 0.65f else 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pool.name,
                                    color = AppColors.Text,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (remaining > 0) {
                                    Text(
                                        text = strings.featurePoolRemainingHint(remaining),
                                        color = AppColors.Gold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accentColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "$chosenCount / $maxCount",
                                    color = accentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AppColors.Teal.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.60f))
                            ) {
                                Text(
                                    text = strings.racePickerChangeUpper,
                                    color = AppColors.Teal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (sheet.features.isNotEmpty()) {
            SearchAndFilterBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = strings.searchFeaturesPlaceholder,
                filters = listOf(
                    QuickFilterOption(
                        label = strings.filterWithUsesUpper,
                        selected = filterWithUsesOnly,
                        accent = AppColors.Gold,
                        onToggle = { filterWithUsesOnly = !filterWithUsesOnly }
                    )
                ),
                clearFiltersLabel = strings.clearFiltersUpper,
                onClearFilters = {
                    searchQuery = ""
                    filterWithUsesOnly = false
                },
                accent = activeAccent,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        if (sortedIndices.isEmpty()) {
            val emptyMessage = if (hasActiveFilters) {
                strings.noSearchMatches
            } else if (isClassFeatureTab && hasMultipleClasses) {
                strings.emptyFeaturesForClass(activeClassName)
            } else {
                strings.emptyFeatureCategory(strings.featureCategoryName(activeCategory).lowercase(strings.locale))
            }
            Text(
                text = emptyMessage,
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
                val columns = when {
                    maxWidth >= 980.dp -> 3
                    maxWidth >= 560.dp -> 2
                    else -> 1
                }
                val rows = sortedIndices.chunked(columns)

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
                                val feature = sheet.features[idx]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    key(feature.id.ifBlank { "feature_$idx" }) {
                                        FeatureCardRow(
                                            sheet = sheet,
                                            feature = feature,
                                            distanceUnit = distanceUnit,
                                            modifier = Modifier.fillMaxHeight(),
                                            onEdit = {
                                                val resolved = if (feature.category == "Class Feature") {
                                                    feature.copy(classId = CharacterRules.effectiveFeatureClassId(sheet, feature))
                                                } else {
                                                    feature
                                                }
                                                editingFeature = idx to resolved
                                            },
                                            onDelete = { deleteFeature(idx, feature) },
                                            onInspect = { inspectFeature = feature },
                                            onUpdateUsed = { newUsed -> updateFeatureUsed(idx, feature, newUsed) }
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

        val addTargetLabel = if (isClassFeatureTab && hasMultipleClasses) {
            activeClassName.uppercase(strings.locale)
        } else {
            strings.featureCategoryName(activeCategory).uppercase(strings.locale)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (spellCompendiums.isNotEmpty()) {
                SmallActionButton(
                    label = strings.addInnateSpellUpper,
                    color = AppColors.Gold,
                    onClick = { showInnateSpellPicker = true },
                    modifier = Modifier.weight(1f),
                    height = 42.dp
                )
            }
            SmallActionButton(
                label = strings.addCategoryUpper(addTargetLabel),
                color = activeAccent,
                onClick = {
                    editingFeature = -1 to FeatureItem(
                        name = strings.defaultFeatureName,
                        category = activeCategory,
                        classId = if (isClassFeatureTab) activeClass.id else ""
                    )
                },
                modifier = Modifier.weight(1f),
                height = 42.dp
            )
        }
    }

    editingFeature?.let { (index, feature) ->
        FeatureFormDialog(
            initialFeature = feature,
            isNew = index < 0,
            characterClasses = characterClasses,
            defaultClassId = activeClass.id,
            onDismiss = { editingFeature = null },
            onSave = { saved ->
                saveFeature(index, saved)
                val savedCatIdx = categories.indexOf(saved.category)
                if (savedCatIdx >= 0) selectedCategoryIdx = savedCatIdx
                editingFeature = null
            }
        )
    }

    inspectFeature?.let { feature ->
        val maxUses = CharacterRules.featureMaxUses(sheet, feature)
        val isUnlimited = CharacterRules.isFeatureUnlimited(sheet, feature) || maxUses <= 0
        val effectiveRecharge = CharacterRules.effectiveFeatureRecharge(sheet, feature)
        val catLabel = strings.featureCategoryName(feature.category)
        val classLabel = if (feature.category == "Class Feature" && hasMultipleClasses) {
            val effectiveId = CharacterRules.effectiveFeatureClassId(sheet, feature)
            val clsIdx = characterClasses.indexOfFirst { it.id == effectiveId }.coerceAtLeast(0)
            CharacterRules.classDisplayName(characterClasses[clsIdx], clsIdx, strings)
        } else {
            null
        }
        val meta = buildList {
            add(strings.category to catLabel)
            if (!classLabel.isNullOrBlank()) {
                add(strings.classFieldLabel to classLabel)
            }
            val scaledVal = CharacterRules.effectiveFeatureValue(sheet, feature)
            if (scaledVal.isNotBlank()) {
                add(strings.featureCurrentValueMetaLabel to distanceUnit.formatTextDistances(scaledVal, strings))
            }
            if (feature.isPassive) {
                add(strings.type to strings.passiveTypeLabel)
            } else {
                if (!isUnlimited) {
                    add(strings.rechargeLabel to strings.rechargeName(effectiveRecharge))
                }
                add(
                    strings.usesDetailLabel to if (isUnlimited) strings.unlimitedLabel
                    else "${maxUses - feature.used.coerceIn(0, maxUses)} / $maxUses"
                )
            }
        }
        DetailsOverlayDialog(
            title = feature.name,
            subtitle = if (!classLabel.isNullOrBlank()) "$catLabel · $classLabel" else catLabel,
            metadata = meta,
            description = distanceUnit.formatTextDistances(feature.description, strings),
            onDismiss = { inspectFeature = null }
        )
    }

    activePoolPicker?.let { pool ->
        val classLevel = activeClass.count.coerceIn(1, 20)
        val tagPrefixLower = "opt:${activeClass.id}:${pool.id}:".lowercase(Locale.ROOT)
        val selectedOptionIdsLower = remember(sheet.features, tagPrefixLower) {
            sheet.features.mapNotNull { feat ->
                val t = feat.sourceTag.trim().lowercase(Locale.ROOT)
                if (t.startsWith(tagPrefixLower)) t.removePrefix(tagPrefixLower) else null
            }.toSet()
        }
        FeaturePoolPickerDialog(
            pool = pool,
            classLevel = classLevel,
            selectedOptionIdsLower = selectedOptionIdsLower,
            maxChoices = pool.maxChoicesForLevel(classLevel),
            distanceUnit = distanceUnit,
            onToggleOption = { option, shouldAdd ->
                val exactTag = "opt:${activeClass.id}:${pool.id.lowercase(Locale.ROOT)}:${option.id.lowercase(Locale.ROOT)}"
                val list = currentSheet.features.toMutableList()
                if (shouldAdd) {
                    val already = list.any { it.sourceTag.equals(exactTag, ignoreCase = true) }
                    if (!already) {
                        val baseOpt = option.toFeatureItem(classId = activeClass.id, sourceTag = exactTag)
                        val mappedOpt = if (matchedClass != null) {
                            baseOpt.copy(
                                useScaling = CharacterCompendiumSync.remapClassAbility(
                                    baseOpt.useScaling,
                                    matchedClass,
                                    activeClass
                                )
                            )
                        } else {
                            baseOpt
                        }
                        list.add(mappedOpt)
                        currentOnUpdateSheet(currentSheet.copy(features = list))
                    }
                } else {
                    val removed = list.removeAll { it.sourceTag.equals(exactTag, ignoreCase = true) }
                    if (removed) {
                        currentOnUpdateSheet(currentSheet.copy(features = list))
                    }
                }
            },
            onDismiss = { activePoolPicker = null }
        )
    }

    if (showSubclassPicker && matchedClass != null) {
        SubclassPickerDialog(
            compClass = matchedClass,
            classLevel = activeClassLevel,
            selectedSubclassName = activeClass.subclassName,
            distanceUnit = distanceUnit,
            onSelectSubclass = { picked ->
                applySubclassSelection(picked.name)
                showSubclassPicker = false
            },
            onSelectCustomSubclass = { customName ->
                applySubclassSelection(customName)
                showSubclassPicker = false
            },
            onSelectNone = {
                applySubclassSelection("")
                showSubclassPicker = false
            },
            onDismiss = { showSubclassPicker = false }
        )
    }

    if (showVariantPicker && matchedSub != null && matchedSub.variants.isNotEmpty()) {
        SubclassVariantPickerDialog(
            variantLabel = matchedSub.variantLabel,
            variants = matchedSub.variants,
            selectedVariantName = activeClass.subclassVariant,
            distanceUnit = distanceUnit,
            onSelectVariant = { picked ->
                applySubclassVariantSelection(picked.name)
                showVariantPicker = false
            },
            onSelectNone = {
                applySubclassVariantSelection("")
                showVariantPicker = false
            },
            onDismiss = { showVariantPicker = false }
        )
    }

    if (showInnateSpellPicker && spellCompendiums.isNotEmpty()) {
        val existingSpellFeatureNames = remember(sheet.features, strings.language) {
            sheet.features.map { it.name.trim().lowercase(strings.locale) }.toSet()
        }
        SpellCompendiumDialog(
            compendiums = spellCompendiums,
            activeCasterClassName = "",
            existingSpellNamesLower = existingSpellFeatureNames,
            distanceUnit = distanceUnit,
            onAddSpell = { compSpell ->
                val isCantrip = compSpell.level == 0
                editingFeature = -1 to FeatureItem(
                    name = compSpell.name.trim(),
                    category = activeCategory,
                    description = compSpell.description.trim(),
                    isPassive = isCantrip,
                    unlimitedUses = isCantrip,
                    baseUses = if (isCantrip) 0 else 1,
                    useScaling = "none",
                    recharge = if (isCantrip) "Never" else "Long Rest",
                    classId = if (isClassFeatureTab) activeClass.id else ""
                )
                showInnateSpellPicker = false
            },
            onImportCompendium = {},
            onDismiss = { showInnateSpellPicker = false }
        )
    }
}

@Composable
private fun FeatureClassSwitcherBar(
    classes: List<HitDieEntry>,
    selectedClassId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.Bg.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(6.dp)
    ) {
        val useScroll = classes.size > 4 && maxWidth < (classes.size * 130).dp

        if (useScroll) {
            val classScrollState = rememberScrollState()
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .touchHorizontalScroll(classScrollState)
                ) {
                    classes.forEachIndexed { idx, entry ->
                        FeatureClassSwitchButton(
                            entry = entry,
                            index = idx,
                            isSelected = entry.id == selectedClassId,
                            onClick = { onSelect(entry.id) },
                            modifier = Modifier
                                .widthIn(min = 120.dp)
                                .height(36.dp)
                        )
                    }
                }
                DesktopHorizontalScrollbar(
                    scrollState = classScrollState,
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
                classes.forEachIndexed { idx, entry ->
                    FeatureClassSwitchButton(
                        entry = entry,
                        index = idx,
                        isSelected = entry.id == selectedClassId,
                        onClick = { onSelect(entry.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureClassSwitchButton(
    entry: HitDieEntry,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val btnAccent = if (index % 2 == 0) AppColors.Gold else AppColors.Teal
    val displayName = CharacterRules.classDisplayName(entry, index, strings)
    val levelTag = strings.classLevelShort(entry.count.coerceAtLeast(1))

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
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
                text = "${displayName.uppercase(strings.locale)} · $levelTag",
                color = if (isSelected) btnAccent else AppColors.Muted,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeatureCardRow(
    sheet: CharacterSheet,
    feature: FeatureItem,
    distanceUnit: DistanceUnit,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInspect: () -> Unit,
    onUpdateUsed: (Int) -> Unit
) {
    val strings = LocalStrings.current
    val maxUses = CharacterRules.featureMaxUses(sheet, feature)
    val isUnlimited = CharacterRules.isFeatureUnlimited(sheet, feature) || maxUses <= 0
    val effectiveRecharge = CharacterRules.effectiveFeatureRecharge(sheet, feature)
    val scaledValue = CharacterRules.effectiveFeatureValue(sheet, feature)
    val used = feature.used.coerceIn(0, maxUses)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.CardLight, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = feature.name,
                color = AppColors.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (scaledValue.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = AppColors.Gold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = distanceUnit.formatTextDistances(scaledValue, strings),
                        color = AppColors.Gold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            ItemOptionsMenu(onEdit = onEdit, onDelete = onDelete)
        }

        val metaText = when {
            feature.isPassive -> strings.passiveShortLabel
            isUnlimited -> strings.unlimitedUsesLabel
            else -> strings.usesRemainingLabel(maxUses - used, maxUses, strings.rechargeName(effectiveRecharge))
        }
        Text(
            text = metaText,
            color = if (feature.isPassive) AppColors.Muted else AppColors.Teal,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        if (feature.description.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = strings.description,
                    color = AppColors.Teal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(onClick = onInspect)
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                )
            }
        }

        if (!feature.isPassive && !isUnlimited && maxUses > 0) {
            Spacer(Modifier.height(8.dp))
            if (maxUses > 20) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${maxUses - used} / $maxUses",
                        color = AppColors.Gold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    StepIconButton("-5", AppColors.Muted, size = 38.dp, onClick = { onUpdateUsed(minOf(maxUses, used + 5)) })
                    StepIconButton("-", AppColors.Muted, size = 38.dp, onClick = { onUpdateUsed(minOf(maxUses, used + 1)) })
                    StepIconButton("+", AppColors.Teal, size = 38.dp, onClick = { onUpdateUsed(maxOf(0, used - 1)) })
                    StepIconButton("+5", AppColors.Teal, size = 38.dp, onClick = { onUpdateUsed(maxOf(0, used - 5)) })
                }
            } else {
                val dots = buildString {
                    repeat(maxUses) { u -> append(if (u < maxUses - used) "●" else "○") }
                }.trim()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(text = dots, color = AppColors.Gold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    StepIconButton("-", AppColors.Muted, size = 40.dp, onClick = { onUpdateUsed(minOf(maxUses, used + 1)) })
                    Spacer(Modifier.width(6.dp))
                    StepIconButton("+", AppColors.Teal, size = 40.dp, onClick = { onUpdateUsed(maxOf(0, used - 1)) })
                }
            }
        }
    }
}

@Composable
fun FeatureFormDialog(
    initialFeature: FeatureItem,
    isNew: Boolean,
    characterClasses: List<HitDieEntry> = emptyList(),
    defaultClassId: String = "",
    onDismiss: () -> Unit,
    onSave: (FeatureItem) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(initialFeature.name) }
    var catIdx by remember {
        mutableIntStateOf(DnDConstants.FEATURE_CATEGORIES.indexOf(initialFeature.category).coerceAtLeast(0))
    }
    var classIdx by remember {
        val targetId = initialFeature.classId.ifBlank { defaultClassId }
        val found = characterClasses.indexOfFirst { it.id == targetId }
        mutableIntStateOf(if (found >= 0) found else 0)
    }
    var isPassive by remember { mutableStateOf(initialFeature.isPassive) }
    var unlimitedUses by remember { mutableStateOf(initialFeature.unlimitedUses) }
    var baseUses by remember { mutableIntStateOf(maxOf(0, initialFeature.baseUses)) }
    val initialScalingKey = if (initialFeature.usesByLevel.isNotEmpty() && initialFeature.useScaling == "none") {
        "thresholds"
    } else {
        initialFeature.useScaling
    }
    var scalingIdx by remember {
        mutableIntStateOf(DnDConstants.FEATURE_USE_SCALING_KEYS.indexOf(initialScalingKey).coerceAtLeast(0))
    }
    var thresholdRows by remember {
        val initialRows = if (initialFeature.usesByLevel.isNotEmpty()) {
            initialFeature.usesByLevel.entries.sortedBy { it.key }.map { it.key to it.value }
        } else {
            listOf(1 to maxOf(1, initialFeature.baseUses))
        }
        mutableStateOf(initialRows)
    }
    val initialRechargeIdx = DnDConstants.ABILITY_RECHARGES.indexOf(initialFeature.recharge).coerceAtLeast(0)
    var rechargeIdx by remember { mutableIntStateOf(initialRechargeIdx) }
    var description by remember { mutableStateOf(initialFeature.description) }

    val selectedCategory = DnDConstants.FEATURE_CATEGORIES[catIdx]
    val isClassFeature = selectedCategory == "Class Feature"
    val selectedScalingKey = DnDConstants.FEATURE_USE_SCALING_KEYS.getOrElse(scalingIdx) { "none" }
    val isThresholdScaling = selectedScalingKey == "thresholds"

    val categoryLabels = remember(strings.language) {
        DnDConstants.FEATURE_CATEGORIES.map { strings.featureCategoryName(it) }
    }
    val classOptions = remember(characterClasses, strings.language) {
        characterClasses.mapIndexed { idx, entry ->
            val label = CharacterRules.classDisplayName(entry, idx, strings)
            "$label (${strings.levelLabel(entry.count.coerceAtLeast(1))})"
        }
    }
    val scalingLabels = remember(strings.language, isClassFeature, characterClasses.isNotEmpty()) {
        val useClassLevel = isClassFeature && characterClasses.isNotEmpty()
        DnDConstants.FEATURE_USE_SCALING_KEYS.map { strings.featureUseScalingLabel(it, useClassLevel = useClassLevel) }
    }
    val rechargeLabels = remember(strings.language) {
        DnDConstants.ABILITY_RECHARGES.map { strings.rechargeName(it) }
    }

    FormDialog(
        title = if (isNew) strings.newFeatureTitle else strings.editFeatureTitle,
        onDismiss = onDismiss,
        onSave = {
            val chosenClassId = if (isClassFeature) {
                characterClasses.getOrNull(classIdx)?.id ?: defaultClassId
            } else {
                ""
            }
            val trimmedName = name.trim().ifBlank { strings.defaultFeatureName }
            val trimmedDesc = description.trim()
            val textEditedManually = initialFeature.customText || (
                !isNew && initialFeature.sourceTag.isNotBlank() && (
                    trimmedName != initialFeature.name.trim() || trimmedDesc != initialFeature.description.trim()
                )
            )
            val savedThresholds = if (!isPassive && !unlimitedUses && isThresholdScaling) {
                thresholdRows
                    .associate { (lvl, uses) -> lvl.coerceIn(1, 20) to if (uses < 0) -1 else maxOf(1, uses) }
                    .toSortedMap()
            } else {
                emptyMap()
            }
            val savedRechargeByLevel = if (rechargeIdx == initialRechargeIdx && !isPassive && !unlimitedUses) {
                initialFeature.rechargeByLevel
            } else {
                emptyMap()
            }
            onSave(
                initialFeature.copy(
                    id = initialFeature.id.ifBlank { UUID.randomUUID().toString() },
                    name = trimmedName,
                    category = selectedCategory,
                    classId = chosenClassId,
                    isPassive = isPassive,
                    unlimitedUses = isPassive || unlimitedUses,
                    baseUses = maxOf(0, baseUses),
                    useScaling = selectedScalingKey,
                    recharge = if (isPassive || unlimitedUses) "Never" else DnDConstants.ABILITY_RECHARGES[rechargeIdx],
                    usesByLevel = savedThresholds,
                    rechargeByLevel = savedRechargeByLevel,
                    description = trimmedDesc,
                    sourceTag = initialFeature.sourceTag,
                    customText = textEditedManually
                )
            )
        }
    ) {
        AppTextField(strings.featureNameLabel, name, { name = it })
        DropdownSelector(strings.category, categoryLabels, catIdx, { catIdx = it })
        if (isClassFeature && characterClasses.size > 1) {
            DropdownSelector(
                label = strings.classFieldLabel,
                options = classOptions,
                selectedIndex = classIdx.coerceIn(0, classOptions.lastIndex),
                onSelect = { classIdx = it }
            )
        }
        AppCheckRow(strings.passiveCheckLabel, isPassive, { isPassive = it })

        if (!isPassive) {
            AppCheckRow(strings.unlimitedUsesCheckLabel, unlimitedUses, { unlimitedUses = it })
            if (!unlimitedUses) {
                DropdownSelector(
                    label = strings.useScalingLabel,
                    options = scalingLabels,
                    selectedIndex = scalingIdx,
                    onSelect = { scalingIdx = it }
                )
                if (isThresholdScaling) {
                    FeatureThresholdsEditor(
                        rows = thresholdRows,
                        onChange = { thresholdRows = it }
                    )
                } else {
                    AppIntField(strings.baseUsesLabel, baseUses, { baseUses = it })
                }
                DropdownSelector(
                    label = strings.rechargeLabel,
                    options = rechargeLabels,
                    selectedIndex = rechargeIdx,
                    onSelect = { rechargeIdx = it }
                )
            }
        }

        AppTextField(strings.description, description, { description = it }, singleLine = false, minLines = 10)
    }
}

@Composable
private fun FeatureThresholdsEditor(
    rows: List<Pair<Int, Int>>,
    onChange: (List<Pair<Int, Int>>) -> Unit
) {
    val strings = LocalStrings.current
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(AppColors.Bg.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(
            text = strings.featureThresholdsTitle,
            color = AppColors.Gold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = strings.featureThresholdsHint,
            color = AppColors.Muted,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
        rows.forEachIndexed { idx, (lvl, uses) ->
            val isUnlim = uses < 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AppIntField(
                        label = strings.featureThresholdLevelShort,
                        value = lvl,
                        onValueChange = { newLvl ->
                            onChange(rows.toMutableList().apply {
                                this[idx] = newLvl.coerceIn(1, 20) to uses
                            })
                        }
                    )
                }
                Box(modifier = Modifier.weight(1.2f)) {
                    if (isUnlim) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AppColors.CardEquipped,
                            border = BorderStroke(1.dp, AppColors.Teal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "∞ ${strings.unlimitedLabel}",
                                    color = AppColors.Teal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        AppIntField(
                            label = strings.featureThresholdUsesShort,
                            value = maxOf(1, uses),
                            onValueChange = { newUses ->
                                onChange(rows.toMutableList().apply {
                                    this[idx] = lvl to maxOf(1, newUses)
                                })
                            }
                        )
                    }
                }
                SmallActionButton(
                    label = "∞",
                    color = if (isUnlim) AppColors.Teal else AppColors.Muted,
                    onClick = {
                        onChange(rows.toMutableList().apply {
                            this[idx] = lvl to if (isUnlim) 1 else -1
                        })
                    },
                    modifier = Modifier.width(40.dp),
                    height = 42.dp
                )
                if (rows.size > 1) {
                    SmallActionButton(
                        label = "×",
                        color = AppColors.RedAccent,
                        onClick = {
                            onChange(rows.toMutableList().apply { removeAt(idx) })
                        },
                        modifier = Modifier.width(40.dp),
                        height = 42.dp
                    )
                }
            }
        }
        SmallActionButton(
            label = strings.addThresholdUpper,
            color = AppColors.Teal,
            onClick = {
                val maxLvl = rows.maxOfOrNull { it.first } ?: 1
                val maxUses = rows.filter { it.second > 0 }.maxOfOrNull { it.second } ?: 1
                val nextLvl = (maxLvl + 3).coerceAtMost(20)
                onChange(rows + (nextLvl to (maxUses + 1)))
            },
            modifier = Modifier.fillMaxWidth(),
            height = 36.dp
        )
    }
}
