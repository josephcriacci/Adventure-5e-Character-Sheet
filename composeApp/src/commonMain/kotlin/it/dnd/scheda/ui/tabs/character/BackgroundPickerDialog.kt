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
import it.dnd.scheda.domain.model.CompendiumBackground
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
internal fun BackgroundPickerDialog(
    backgrounds: List<CompendiumBackground>,
    selectedBackgroundName: String,
    isCustomBackground: Boolean,
    distanceUnit: DistanceUnit,
    onSelectBackground: (CompendiumBackground) -> Unit,
    onSelectNone: () -> Unit,
    onSelectCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val sortedBackgrounds = remember(backgrounds, strings.language) {
        val order = CharacterRules.sortByLocaleName(backgrounds.map { it.name }, strings.locale)
        order.map { backgrounds[it] }
    }

    var searchQuery by remember { mutableStateOf("") }

    val filteredBackgrounds = remember(sortedBackgrounds, searchQuery, strings.language) {
        val q = searchQuery.trim().lowercase(strings.locale)
        if (q.isEmpty()) {
            sortedBackgrounds
        } else {
            sortedBackgrounds.filter { bg ->
                bg.name.lowercase(strings.locale).contains(q) ||
                    bg.description.lowercase(strings.locale).contains(q) ||
                    bg.features.any { f ->
                        f.name.lowercase(strings.locale).contains(q) ||
                            f.description.lowercase(strings.locale).contains(q)
                    }
            }
        }
    }

    var previewedBg by remember(sortedBackgrounds, selectedBackgroundName, isCustomBackground) {
        val initial = if (!isCustomBackground && selectedBackgroundName.isNotBlank()) {
            sortedBackgrounds.firstOrNull { it.name.equals(selectedBackgroundName.trim(), ignoreCase = true) }
        } else {
            null
        }
        mutableStateOf(initial ?: sortedBackgrounds.firstOrNull())
    }

    var compactInspectBg by remember { mutableStateOf<CompendiumBackground?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(filteredBackgrounds) {
        if (filteredBackgrounds.isNotEmpty() && filteredBackgrounds.none { it.id == previewedBg?.id }) {
            previewedBg = filteredBackgrounds.first()
        }
        if (filteredBackgrounds.isNotEmpty() && searchQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(sortedBackgrounds, selectedBackgroundName, isCustomBackground) {
        if (!isCustomBackground && selectedBackgroundName.isNotBlank()) {
            val idx = sortedBackgrounds.indexOfFirst { it.name.equals(selectedBackgroundName.trim(), ignoreCase = true) }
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
                .widthIn(max = 920.dp)
                .fillMaxHeight(0.90f)
                .heightIn(max = 760.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                val isWide = maxWidth >= 600.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.backgroundPickerTitle,
                                color = AppColors.Text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.backgroundPickerCount(filteredBackgrounds.size),
                                color = AppColors.Muted,
                                fontSize = 12.sp
                            )
                        }
                        if (selectedBackgroundName.isNotBlank() || isCustomBackground) {
                            SmallActionButton(
                                label = strings.backgroundPickerNoneUpper,
                                color = AppColors.Muted,
                                onClick = onSelectNone,
                                height = 38.dp
                            )
                        }
                        SmallActionButton(
                            label = strings.backgroundPickerCustomUpper,
                            color = AppColors.Gold,
                            onClick = onSelectCustom,
                            height = 38.dp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = strings.backgroundPickerSearchPlaceholder,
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

                    if (filteredBackgrounds.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = strings.backgroundPickerNoResults,
                                color = AppColors.Muted,
                                fontSize = 14.sp
                            )
                        }
                    } else if (isWide) {
                        // Wide split view: list on left, full details & features on right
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
                                        items = filteredBackgrounds,
                                        key = { idx, bg -> "${bg.id}_$idx" }
                                    ) { _, bg ->
                                        val isPreviewed = previewedBg?.id == bg.id
                                        val isCurrent = !isCustomBackground &&
                                            selectedBackgroundName.isNotBlank() &&
                                            bg.name.equals(selectedBackgroundName.trim(), ignoreCase = true)
                                        WideBackgroundListRow(
                                            background = bg,
                                            isPreviewed = isPreviewed,
                                            isCurrent = isCurrent,
                                            strings = strings,
                                            onClick = { previewedBg = bg }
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
                                val active = previewedBg
                                if (active != null) {
                                    BackgroundDetailPanel(
                                        background = active,
                                        distanceUnit = distanceUnit,
                                        strings = strings,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        // Compact phone view: cards with feature/description preview + direct select + tap for full details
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
                                    items = filteredBackgrounds,
                                    key = { idx, bg -> "${bg.id}_$idx" }
                                ) { _, bg ->
                                    val isCurrent = !isCustomBackground &&
                                        selectedBackgroundName.isNotBlank() &&
                                        bg.name.equals(selectedBackgroundName.trim(), ignoreCase = true)
                                    CompactBackgroundListCard(
                                        background = bg,
                                        isCurrent = isCurrent,
                                        distanceUnit = distanceUnit,
                                        strings = strings,
                                        onInspect = { compactInspectBg = bg },
                                        onSelect = { onSelectBackground(bg) }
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

                    // Bottom actions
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
                            val target = previewedBg
                            SmallActionButton(
                                label = strings.racePickerSelectUpper,
                                color = if (target != null) AppColors.Teal else AppColors.Muted,
                                onClick = { if (target != null) onSelectBackground(target) },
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

    // Compact full-detail dialog when tapping a background on mobile
    compactInspectBg?.let { bg ->
        Dialog(
            onDismissRequest = { compactInspectBg = null },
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
                    BackgroundDetailPanel(
                        background = bg,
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
                            onClick = { compactInspectBg = null },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        SmallActionButton(
                            label = strings.racePickerSelectUpper,
                            color = AppColors.Teal,
                            onClick = {
                                compactInspectBg = null
                                onSelectBackground(bg)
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

private val BOILERPLATE_BG_FEATURE_IDS = setOf(
    "skill_proficiencies",
    "tool_proficiencies",
    "languages",
    "equipment"
)

private fun CompendiumBackground.signatureFeatureSummary(fallback: String): String {
    val sig = features.filter { it.id.lowercase() !in BOILERPLATE_BG_FEATURE_IDS }
    val target = if (sig.isNotEmpty()) sig else features
    return if (target.isNotEmpty()) target.joinToString(", ") { it.name } else fallback
}

@Composable
private fun WideBackgroundListRow(
    background: CompendiumBackground,
    isPreviewed: Boolean,
    isCurrent: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val subtitle = background.signatureFeatureSummary(strings.backgroundPickerNoFeatures)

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
                    text = background.name,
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
private fun CompactBackgroundListCard(
    background: CompendiumBackground,
    isCurrent: Boolean,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    onInspect: () -> Unit,
    onSelect: () -> Unit
) {
    val featureSummary = background.signatureFeatureSummary("")
    val previewBody = background.description.trim().ifBlank {
        background.features.firstOrNull()?.description?.trim().orEmpty()
    }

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
                        text = background.name,
                        color = if (isCurrent) AppColors.Teal else AppColors.Text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (featureSummary.isNotBlank()) {
                        Text(
                            text = featureSummary,
                            color = AppColors.Gold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
            if (previewBody.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = distanceUnit.formatTextDistances(previewBody, strings),
                    color = AppColors.Text.copy(alpha = 0.80f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.backgroundPickerTapForDetails,
                color = AppColors.Teal.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BackgroundDetailPanel(
    background: CompendiumBackground,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(background.id) {
        scrollState.scrollTo(0)
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .touchVerticalScroll(scrollState)
                .padding(end = 10.dp)
        ) {
            Text(
                text = background.name,
                color = AppColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            if (background.description.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = distanceUnit.formatTextDistances(background.description.trim(), strings),
                    color = AppColors.Text.copy(alpha = 0.90f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.5.sp
                )
            }

            HorizontalDivider(
                color = AppColors.CardLight,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text(
                text = strings.backgroundPickerFeaturesHeader,
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(8.dp))

            if (background.features.isEmpty()) {
                Text(
                    text = strings.backgroundPickerNoFeatures,
                    color = AppColors.Muted,
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    background.features.forEach { feature ->
                        BackgroundFeatureCard(
                            feature = feature,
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
private fun BackgroundFeatureCard(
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
            Text(
                text = feature.name,
                color = AppColors.Teal,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            if (feature.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = distanceUnit.formatTextDistances(feature.description.trim(), strings),
                    color = AppColors.Text.copy(alpha = 0.90f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
