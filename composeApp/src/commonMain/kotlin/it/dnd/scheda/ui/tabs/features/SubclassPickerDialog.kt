package it.dnd.scheda.ui.tabs.features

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
import it.dnd.scheda.domain.model.CompendiumSubclass
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.platform.DesktopLazyVerticalScrollbar
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.touchLazyVerticalDragScroll
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
internal fun SubclassPickerDialog(
    compClass: CompendiumClass,
    classLevel: Int,
    selectedSubclassName: String,
    distanceUnit: DistanceUnit,
    onSelectSubclass: (CompendiumSubclass) -> Unit,
    onSelectCustomSubclass: (String) -> Unit,
    onSelectNone: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val sortedSubclasses = remember(compClass.subclasses, strings.language) {
        val order = CharacterRules.sortByLocaleName(compClass.subclasses.map { it.name }, strings.locale)
        order.map { compClass.subclasses[it] }
    }

    var searchQuery by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }

    val filteredSubclasses = remember(sortedSubclasses, searchQuery, strings.language) {
        val q = searchQuery.trim().lowercase(strings.locale)
        if (q.isEmpty()) {
            sortedSubclasses
        } else {
            sortedSubclasses.filter { sub ->
                sub.name.lowercase(strings.locale).contains(q) ||
                    sub.features.any { f ->
                        f.name.lowercase(strings.locale).contains(q) ||
                            f.description.lowercase(strings.locale).contains(q)
                    } ||
                    sub.featurePools.any { p -> p.name.lowercase(strings.locale).contains(q) }
            }
        }
    }

    var previewedSub by remember(sortedSubclasses, selectedSubclassName) {
        val initial = if (selectedSubclassName.isNotBlank()) {
            sortedSubclasses.firstOrNull { it.name.equals(selectedSubclassName.trim(), ignoreCase = true) }
        } else {
            null
        }
        mutableStateOf(initial ?: sortedSubclasses.firstOrNull())
    }

    var compactInspectSub by remember { mutableStateOf<CompendiumSubclass?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(filteredSubclasses) {
        if (filteredSubclasses.isNotEmpty() && filteredSubclasses.none { it.id == previewedSub?.id }) {
            previewedSub = filteredSubclasses.first()
        }
        if (filteredSubclasses.isNotEmpty() && searchQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(sortedSubclasses, selectedSubclassName) {
        if (selectedSubclassName.isNotBlank()) {
            val idx = sortedSubclasses.indexOfFirst { it.name.equals(selectedSubclassName.trim(), ignoreCase = true) }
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
                                text = strings.subclassPickerTitle(compClass.name),
                                color = AppColors.Text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.subclassPickerCount(filteredSubclasses.size),
                                color = AppColors.Muted,
                                fontSize = 12.sp
                            )
                        }
                        if (selectedSubclassName.isNotBlank()) {
                            SmallActionButton(
                                label = strings.subclassPickerNoneUpper,
                                color = AppColors.Muted,
                                onClick = onSelectNone,
                                height = 38.dp
                            )
                        }
                        SmallActionButton(
                            label = strings.racePickerCustomUpper,
                            color = AppColors.Gold,
                            onClick = { showCustomInput = true },
                            height = 38.dp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = strings.subclassPickerSearchPlaceholder,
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

                    if (filteredSubclasses.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = strings.subclassPickerNoResults,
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
                                    .weight(0.40f)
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
                                        items = filteredSubclasses,
                                        key = { idx, s -> "${s.id}_$idx" }
                                    ) { _, sub ->
                                        val isPreviewed = previewedSub?.id == sub.id
                                        val isCurrent = selectedSubclassName.isNotBlank() &&
                                            sub.name.equals(selectedSubclassName.trim(), ignoreCase = true)
                                        WideSubclassRow(
                                            subclass = sub,
                                            isPreviewed = isPreviewed,
                                            isCurrent = isCurrent,
                                            strings = strings,
                                            onClick = { previewedSub = sub }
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
                                    .weight(0.60f)
                                    .fillMaxHeight()
                                    .background(AppColors.Bg.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                val active = previewedSub
                                if (active != null) {
                                    SubclassDetailPanel(
                                        subclass = active,
                                        classLevel = classLevel,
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
                                    items = filteredSubclasses,
                                    key = { idx, s -> "${s.id}_$idx" }
                                ) { _, sub ->
                                    val isCurrent = selectedSubclassName.isNotBlank() &&
                                        sub.name.equals(selectedSubclassName.trim(), ignoreCase = true)
                                    CompactSubclassCard(
                                        subclass = sub,
                                        isCurrent = isCurrent,
                                        strings = strings,
                                        onInspect = { compactInspectSub = sub },
                                        onSelect = { onSelectSubclass(sub) }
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
                            val target = previewedSub
                            SmallActionButton(
                                label = strings.racePickerSelectUpper,
                                color = if (target != null) AppColors.Teal else AppColors.Muted,
                                onClick = { if (target != null) onSelectSubclass(target) },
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

    compactInspectSub?.let { sub ->
        Dialog(
            onDismissRequest = { compactInspectSub = null },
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
                    SubclassDetailPanel(
                        subclass = sub,
                        classLevel = classLevel,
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
                            onClick = { compactInspectSub = null },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        SmallActionButton(
                            label = strings.racePickerSelectUpper,
                            color = AppColors.Teal,
                            onClick = {
                                compactInspectSub = null
                                onSelectSubclass(sub)
                            },
                            modifier = Modifier.weight(1.4f),
                            height = 44.dp
                        )
                    }
                }
            }
        }
    }

    if (showCustomInput) {
        var customName by remember { mutableStateOf(selectedSubclassName) }
        FormDialog(
            title = strings.subclassPickerCustomTitle,
            onDismiss = { showCustomInput = false },
            onSave = {
                val trimmed = customName.trim()
                if (trimmed.isNotEmpty()) {
                    onSelectCustomSubclass(trimmed)
                }
                showCustomInput = false
            }
        ) {
            AppTextField(
                label = strings.subclassPlaceholderLabel,
                value = customName,
                onValueChange = { customName = it }
            )
        }
    }
}

@Composable
private fun WideSubclassRow(
    subclass: CompendiumSubclass,
    isPreviewed: Boolean,
    isCurrent: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val subtitle = buildString {
        append(strings.subclassPickerFeatureCountShort(subclass.features.size))
        if (subclass.featurePools.isNotEmpty()) {
            append(" · ").append(subclass.featurePools.joinToString(", ") { it.name })
        }
    }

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
                    text = subclass.name,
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
                text = subtitle,
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactSubclassCard(
    subclass: CompendiumSubclass,
    isCurrent: Boolean,
    strings: AppStrings,
    onInspect: () -> Unit,
    onSelect: () -> Unit
) {
    val firstFeature = subclass.features.minByOrNull { it.minLevel }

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
                        text = subclass.name,
                        color = if (isCurrent) AppColors.Teal else AppColors.Text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.subclassPickerFeatureCountShort(subclass.features.size),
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
            if (firstFeature != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${firstFeature.name}: ${firstFeature.description}",
                    color = AppColors.Text.copy(alpha = 0.80f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.subclassPickerTapForDetails,
                color = AppColors.Teal.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SubclassDetailPanel(
    subclass: CompendiumSubclass,
    classLevel: Int,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(subclass.id) {
        scrollState.scrollTo(0)
    }

    val sortedFeatures = remember(subclass.features) {
        subclass.features.sortedWith(compareBy<CompendiumFeatureTemplate> { it.minLevel }.thenBy { it.name })
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .touchVerticalScroll(scrollState)
                .padding(end = 10.dp)
        ) {
            Text(
                text = subclass.name,
                color = AppColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            if (subclass.featurePools.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.classPickerChoicesSummary(subclass.featurePools.joinToString(", ") { it.name }),
                    color = AppColors.Gold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            HorizontalDivider(
                color = AppColors.CardLight,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text(
                text = strings.subclassPickerFeaturesHeader,
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(8.dp))

            if (sortedFeatures.isEmpty()) {
                Text(
                    text = strings.subclassPickerNoFeatures,
                    color = AppColors.Muted,
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sortedFeatures.forEach { feat ->
                        val unlocked = feat.minLevel <= classLevel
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
                                        text = feat.name,
                                        color = if (unlocked) AppColors.Teal else AppColors.Text.copy(alpha = 0.78f),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val badgeAccent = if (unlocked) AppColors.Teal else AppColors.Muted
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeAccent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "${strings.featureThresholdLevelShort} ${feat.minLevel}",
                                            color = badgeAccent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (feat.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = distanceUnit.formatTextDistances(feat.description, strings),
                                        color = AppColors.Text.copy(alpha = if (unlocked) 0.92f else 0.72f),
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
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
