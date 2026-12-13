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
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.sortedIndicesWhere
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppIntField
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.ItemOptionsMenu
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.components.StepIconButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
fun FeaturesTabContent(
    sheet: CharacterSheet,
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val currentSheet by rememberUpdatedState(sheet)
    val currentOnUpdateSheet by rememberUpdatedState(onUpdateSheet)

    var selectedCategoryIdx by remember { mutableIntStateOf(0) }
    var editingFeature by remember { mutableStateOf<Pair<Int, FeatureItem>?>(null) }
    var inspectFeature by remember { mutableStateOf<FeatureItem?>(null) }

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

    val sortedIndices = remember(sheet.features, activeCategory, characterClasses, activeClass.id, strings.language) {
        sheet.features.sortedIndicesWhere({ it.name }, strings.locale) { feature ->
            val matchesCategory = if (feature.category in categories) {
                feature.category == activeCategory
            } else {
                activeCategory == "Misc"
            }
            if (!matchesCategory) {
                false
            } else if (isClassFeatureTab) {
                CharacterRules.effectiveFeatureClassId(sheet, feature) == activeClass.id
            } else {
                true
            }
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

        if (sortedIndices.isEmpty()) {
            val emptyMessage = if (isClassFeatureTab && hasMultipleClasses) {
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
            modifier = Modifier.fillMaxWidth(),
            height = 42.dp
        )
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
        val isUnlimited = feature.unlimitedUses || maxUses <= 0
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
            if (feature.isPassive) {
                add(strings.type to strings.passiveTypeLabel)
            } else {
                if (!isUnlimited) {
                    add(strings.rechargeLabel to strings.rechargeName(feature.recharge))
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
            description = feature.description,
            onDismiss = { inspectFeature = null }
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
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInspect: () -> Unit,
    onUpdateUsed: (Int) -> Unit
) {
    val strings = LocalStrings.current
    val maxUses = CharacterRules.featureMaxUses(sheet, feature)
    val used = feature.used.coerceIn(0, maxUses)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.CardLight, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = feature.name,
                color = AppColors.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            ItemOptionsMenu(onEdit = onEdit, onDelete = onDelete)
        }

        val metaText = when {
            feature.isPassive -> strings.passiveShortLabel
            feature.unlimitedUses || maxUses <= 0 -> strings.unlimitedUsesLabel
            else -> strings.usesRemainingLabel(maxUses - used, maxUses, strings.rechargeName(feature.recharge))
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

        if (!feature.isPassive && maxUses > 0) {
            Spacer(Modifier.height(8.dp))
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
    var scalingIdx by remember {
        mutableIntStateOf(DnDConstants.FEATURE_USE_SCALING_KEYS.indexOf(initialFeature.useScaling).coerceAtLeast(0))
    }
    var rechargeIdx by remember {
        mutableIntStateOf(DnDConstants.ABILITY_RECHARGES.indexOf(initialFeature.recharge).coerceAtLeast(0))
    }
    var description by remember { mutableStateOf(initialFeature.description) }

    val selectedCategory = DnDConstants.FEATURE_CATEGORIES[catIdx]
    val isClassFeature = selectedCategory == "Class Feature"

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
            onSave(
                initialFeature.copy(
                    id = initialFeature.id.ifBlank { UUID.randomUUID().toString() },
                    name = name.trim().ifBlank { strings.defaultFeatureName },
                    category = selectedCategory,
                    classId = chosenClassId,
                    isPassive = isPassive,
                    unlimitedUses = isPassive || unlimitedUses,
                    baseUses = maxOf(0, baseUses),
                    useScaling = DnDConstants.FEATURE_USE_SCALING_KEYS[scalingIdx],
                    recharge = if (isPassive || unlimitedUses) "Never" else DnDConstants.ABILITY_RECHARGES[rechargeIdx],
                    description = description.trim()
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
                AppIntField(strings.baseUsesLabel, baseUses, { baseUses = it })
                DropdownSelector(
                    label = strings.useScalingLabel,
                    options = scalingLabels,
                    selectedIndex = scalingIdx,
                    onSelect = { scalingIdx = it }
                )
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
