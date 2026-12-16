package it.dnd.scheda.ui.tabs.character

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import it.dnd.scheda.domain.model.CompendiumClass
import it.dnd.scheda.domain.model.CompendiumFeatureTemplate
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.platform.DesktopLazyVerticalScrollbar
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.touchLazyVerticalDragScroll
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
internal fun ClassPickerDialog(
    classes: List<CompendiumClass>,
    selectedClassName: String,
    isCustomClass: Boolean,
    distanceUnit: DistanceUnit,
    onSelectClass: (CompendiumClass) -> Unit,
    onSelectCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val sortedClasses = remember(classes, strings.language) {
        val order = CharacterRules.sortByLocaleName(classes.map { it.name }, strings.locale)
        order.map { classes[it] }
    }

    var searchQuery by remember { mutableStateOf("") }

    val filteredClasses = remember(sortedClasses, searchQuery, strings.language) {
        val q = searchQuery.trim().lowercase(strings.locale)
        if (q.isEmpty()) {
            sortedClasses
        } else {
            sortedClasses.filter { cls ->
                cls.name.lowercase(strings.locale).contains(q) ||
                    cls.features.any { f ->
                        f.name.lowercase(strings.locale).contains(q) ||
                            f.description.lowercase(strings.locale).contains(q)
                    } ||
                    cls.featurePools.any { p -> p.name.lowercase(strings.locale).contains(q) }
            }
        }
    }

    var previewedClass by remember(sortedClasses, selectedClassName, isCustomClass) {
        val initial = if (!isCustomClass && selectedClassName.isNotBlank()) {
            sortedClasses.firstOrNull { it.name.equals(selectedClassName.trim(), ignoreCase = true) }
        } else {
            null
        }
        mutableStateOf(initial ?: sortedClasses.firstOrNull())
    }

    var compactInspectClass by remember { mutableStateOf<CompendiumClass?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(filteredClasses) {
        if (filteredClasses.isNotEmpty() && filteredClasses.none { it.id == previewedClass?.id }) {
            previewedClass = filteredClasses.first()
        }
        if (filteredClasses.isNotEmpty() && searchQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(sortedClasses, selectedClassName, isCustomClass) {
        if (!isCustomClass && selectedClassName.isNotBlank()) {
            val idx = sortedClasses.indexOfFirst { it.name.equals(selectedClassName.trim(), ignoreCase = true) }
            if (idx >= 0) {
                listState.scrollToItem(idx)
            }
        }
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
                .fillMaxWidth(0.95f)
                .widthIn(max = 940.dp)
                .fillMaxHeight(0.90f)
                .heightIn(max = 780.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                val isWide = maxWidth >= 600.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.classPickerTitle,
                                color = AppColors.Text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.classPickerCount(filteredClasses.size),
                                color = AppColors.Muted,
                                fontSize = 12.sp
                            )
                        }
                        SmallActionButton(
                            label = strings.racePickerCustomUpper,
                            color = AppColors.Gold,
                            onClick = onSelectCustom,
                            height = 38.dp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = strings.classPickerSearchPlaceholder,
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

                    Spacer(Modifier.height(12.dp))

                    if (filteredClasses.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = strings.classPickerNoResults,
                                color = AppColors.Muted,
                                fontSize = 14.sp
                            )
                        }
                    } else if (isWide) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(0.38f)
                                    .fillMaxHeight()
                            ) {
                                LazyColumn(
                                    state = listState,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .touchLazyVerticalDragScroll(listState)
                                        .padding(end = 10.dp)
                                ) {
                                    itemsIndexed(
                                        items = filteredClasses,
                                        key = { idx, c -> "${c.id}_$idx" }
                                    ) { _, cls ->
                                        val isPreviewed = previewedClass?.id == cls.id
                                        val isCurrent = !isCustomClass &&
                                            selectedClassName.isNotBlank() &&
                                            cls.name.equals(selectedClassName.trim(), ignoreCase = true)
                                        WideClassListRow(
                                            compClass = cls,
                                            isPreviewed = isPreviewed,
                                            isCurrent = isCurrent,
                                            strings = strings,
                                            onClick = { previewedClass = cls }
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

                            Box(
                                modifier = Modifier
                                    .weight(0.62f)
                                    .fillMaxHeight()
                                    .background(AppColors.Bg.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                val active = previewedClass
                                if (active != null) {
                                    ClassDetailPanel(
                                        compClass = active,
                                        distanceUnit = distanceUnit,
                                        strings = strings,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .touchLazyVerticalDragScroll(listState)
                                    .padding(end = 6.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredClasses,
                                    key = { idx, c -> "${c.id}_$idx" }
                                ) { _, cls ->
                                    val isCurrent = !isCustomClass &&
                                        selectedClassName.isNotBlank() &&
                                        cls.name.equals(selectedClassName.trim(), ignoreCase = true)
                                    CompactClassListCard(
                                        compClass = cls,
                                        isCurrent = isCurrent,
                                        strings = strings,
                                        onInspect = { compactInspectClass = cls },
                                        onSelect = { onSelectClass(cls) }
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

                    if (isWide) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SmallActionButton(
                                label = strings.closeUpper,
                                color = AppColors.Muted,
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                            val target = previewedClass
                            SmallActionButton(
                                label = strings.racePickerSelectUpper,
                                color = if (target != null) AppColors.Teal else AppColors.Muted,
                                onClick = { if (target != null) onSelectClass(target) },
                                modifier = Modifier.weight(1.4f),
                                height = 44.dp
                            )
                        }
                    } else {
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
        }
    }

    compactInspectClass?.let { cls ->
        Dialog(
            onDismissRequest = { compactInspectClass = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AppColors.Card,
                border = BorderStroke(1.dp, AppColors.CardLight),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.86f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    ClassDetailPanel(
                        compClass = cls,
                        distanceUnit = distanceUnit,
                        strings = strings,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SmallActionButton(
                            label = strings.closeUpper,
                            color = AppColors.Muted,
                            onClick = { compactInspectClass = null },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        SmallActionButton(
                            label = strings.racePickerSelectUpper,
                            color = AppColors.Teal,
                            onClick = {
                                compactInspectClass = null
                                onSelectClass(cls)
                            },
                            modifier = Modifier.weight(1.4f),
                            height = 44.dp
                        )
                    }
                }
            }
        }
    }
}

private fun classQuickSummary(cls: CompendiumClass, strings: AppStrings): String = buildString {
    append("d${cls.hitDie}")
    if (cls.isSpellcaster) {
        append(" · ").append(strings.abilityName(cls.castingAbility))
    }
    append(" · ").append(strings.classPickerSubclassAtLevelShort(cls.subclassLevel))
}

@Composable
private fun WideClassListRow(
    compClass: CompendiumClass,
    isPreviewed: Boolean,
    isCurrent: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (isPreviewed) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = if (isPreviewed) 1.5.dp else 1.dp,
            color = when {
                isPreviewed -> AppColors.Teal
                isCurrent -> AppColors.Gold.copy(alpha = 0.65f)
                else -> Color.Transparent
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = compClass.name,
                    color = if (isPreviewed) AppColors.Teal else AppColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isCurrent) {
                    Text(
                        text = "✓",
                        color = AppColors.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = classQuickSummary(compClass, strings),
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactClassListCard(
    compClass: CompendiumClass,
    isCurrent: Boolean,
    strings: AppStrings,
    onInspect: () -> Unit,
    onSelect: () -> Unit
) {
    val lv1Features = compClass.features.filter { it.minLevel <= 1 }.joinToString(", ") { it.name }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrent) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrent) AppColors.Teal else AppColors.CardLight
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = compClass.name,
                        color = if (isCurrent) AppColors.Teal else AppColors.Text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = classQuickSummary(compClass, strings),
                        color = AppColors.Muted,
                        fontSize = 11.5.sp
                    )
                }
                Surface(
                    onClick = onSelect,
                    shape = RoundedCornerShape(8.dp),
                    color = AppColors.Teal.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = strings.racePickerSelectUpper,
                        color = AppColors.Teal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (lv1Features.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${strings.featureThresholdLevelShort} 1: $lv1Features",
                    color = AppColors.Text.copy(alpha = 0.80f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.classPickerTapForDetails,
                color = AppColors.Teal.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassDetailPanel(
    compClass: CompendiumClass,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(compClass.id) {
        scrollState.scrollTo(0)
    }

    val sortedFeatures = remember(compClass.features) {
        compClass.features.sortedWith(compareBy<CompendiumFeatureTemplate> { it.minLevel }.thenBy { it.name })
    }

    val casterSummary = when {
        !compClass.isSpellcaster -> strings.classPickerNonCaster
        compClass.isHalfCaster -> "${strings.classPickerHalfCaster} (${strings.abilityName(compClass.castingAbility)})"
        compClass.isPreparedCaster -> "${strings.classPickerPreparedCaster} (${strings.abilityName(compClass.castingAbility)})"
        else -> "${strings.classPickerKnownCaster} (${strings.abilityName(compClass.castingAbility)})"
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .touchVerticalScroll(scrollState)
                .padding(end = 10.dp)
        ) {
            Text(
                text = compClass.name,
                color = AppColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ClassStatPill(
                    label = strings.hitDieTypeLabel,
                    value = "d${compClass.hitDie}",
                    accent = AppColors.Gold
                )
                ClassStatPill(
                    label = strings.classPickerSpellcastingLabel,
                    value = casterSummary,
                    accent = if (compClass.isSpellcaster) AppColors.Teal else AppColors.Muted
                )
                ClassStatPill(
                    label = strings.subclassLabel,
                    value = "${strings.featureThresholdLevelShort} ${compClass.subclassLevel} (${compClass.subclasses.size})",
                    accent = AppColors.Gold
                )
            }

            if (compClass.featurePools.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.classPickerChoicesSummary(compClass.featurePools.joinToString(", ") { it.name }),
                    color = AppColors.Teal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            HorizontalDivider(
                color = AppColors.CardLight,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text(
                text = strings.classPickerFeaturesHeader,
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(8.dp))

            if (sortedFeatures.isEmpty()) {
                Text(
                    text = strings.classPickerNoFeatures,
                    color = AppColors.Muted,
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sortedFeatures.forEach { feat ->
                        ClassFeaturePreviewCard(
                            feature = feat,
                            distanceUnit = distanceUnit,
                            strings = strings
                        )
                    }
                }
            }
        }

        DesktopVerticalScrollbar(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun ClassStatPill(
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = AppColors.CardLight,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text(
                text = "$label:",
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ClassFeaturePreviewCard(
    feature: CompendiumFeatureTemplate,
    distanceUnit: DistanceUnit,
    strings: AppStrings
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AppColors.CardLight,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = feature.name,
                    color = AppColors.Teal,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AppColors.Gold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${strings.featureThresholdLevelShort} ${feature.minLevel}",
                        color = AppColors.Gold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (feature.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = distanceUnit.formatTextDistances(feature.description, strings),
                    color = AppColors.Text.copy(alpha = 0.90f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
