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
import it.dnd.scheda.domain.model.CompendiumFeatureOption
import it.dnd.scheda.domain.model.CompendiumFeaturePool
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
import java.util.Locale

@Composable
internal fun FeaturePoolPickerDialog(
    pool: CompendiumFeaturePool,
    classLevel: Int,
    selectedOptionIdsLower: Set<String>,
    maxChoices: Int,
    distanceUnit: DistanceUnit,
    onToggleOption: (CompendiumFeatureOption, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val sortedOptions = remember(pool.options, strings.language) {
        val order = CharacterRules.sortByLocaleName(pool.options.map { it.name }, strings.locale)
        order.map { pool.options[it] }
    }

    var searchQuery by remember { mutableStateOf("") }
    var onlyEligible by remember { mutableStateOf(false) }

    val hasLevelGated = remember(sortedOptions, classLevel) {
        sortedOptions.any { it.minLevel > classLevel }
    }

    val filteredOptions = remember(sortedOptions, searchQuery, onlyEligible, classLevel, strings.language) {
        val q = searchQuery.trim().lowercase(strings.locale)
        sortedOptions.filter { opt ->
            if (onlyEligible && opt.minLevel > classLevel) return@filter false
            if (q.isEmpty()) true
            else opt.name.lowercase(strings.locale).contains(q) ||
                opt.prerequisite.lowercase(strings.locale).contains(q) ||
                opt.description.lowercase(strings.locale).contains(q)
        }
    }

    var previewedOption by remember(sortedOptions) {
        mutableStateOf(sortedOptions.firstOrNull())
    }
    var compactInspectOption by remember { mutableStateOf<CompendiumFeatureOption?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(filteredOptions) {
        if (filteredOptions.isNotEmpty() && filteredOptions.none { it.id == previewedOption?.id }) {
            previewedOption = filteredOptions.first()
        }
        if (filteredOptions.isNotEmpty() && searchQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }

    val chosenCount = selectedOptionIdsLower.size
    val counterColor = when {
        chosenCount == maxChoices -> AppColors.Teal
        chosenCount < maxChoices -> AppColors.Gold
        else -> AppColors.Gold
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pool.name,
                                color = AppColors.Text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.featurePoolOptionsCount(filteredOptions.size),
                                color = AppColors.Muted,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = counterColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, counterColor.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = strings.featurePoolCounterLabel(chosenCount, maxChoices),
                                color = counterColor,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Search bar + optional eligibility chip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = strings.featurePoolSearchPlaceholder,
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
                                .weight(1f)
                                .touchTextInputSupport()
                        )
                        if (hasLevelGated) {
                            Surface(
                                onClick = { onlyEligible = !onlyEligible },
                                shape = RoundedCornerShape(10.dp),
                                color = if (onlyEligible) AppColors.CardEquipped else AppColors.CardLight,
                                border = BorderStroke(
                                    width = if (onlyEligible) 1.5.dp else 1.dp,
                                    color = if (onlyEligible) AppColors.Teal else Color.Transparent
                                ),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = strings.featurePoolEligibleFilter(classLevel),
                                        color = if (onlyEligible) AppColors.Teal else AppColors.Muted,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (filteredOptions.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = strings.featurePoolNoResults,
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
                                    .weight(0.42f)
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
                                        items = filteredOptions,
                                        key = { idx, opt -> "${opt.id}_$idx" }
                                    ) { _, opt ->
                                        val isChosen = opt.id.lowercase(Locale.ROOT) in selectedOptionIdsLower
                                        val isPreviewed = previewedOption?.id == opt.id
                                        val isLocked = opt.minLevel > classLevel
                                        WideOptionRow(
                                            option = opt,
                                            isPreviewed = isPreviewed,
                                            isChosen = isChosen,
                                            isLocked = isLocked,
                                            strings = strings,
                                            onClick = { previewedOption = opt }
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
                                    .weight(0.58f)
                                    .fillMaxHeight()
                                    .background(AppColors.Bg.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                val active = previewedOption
                                if (active != null) {
                                    val isChosen = active.id.lowercase(Locale.ROOT) in selectedOptionIdsLower
                                    val isLocked = active.minLevel > classLevel
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        OptionDetailPanel(
                                            option = active,
                                            isLocked = isLocked,
                                            distanceUnit = distanceUnit,
                                            strings = strings,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        SmallActionButton(
                                            label = if (isChosen) {
                                                strings.featurePoolRemoveUpper
                                            } else {
                                                strings.featurePoolAddUpper
                                            },
                                            color = if (isChosen) AppColors.RedAccent else AppColors.Teal,
                                            onClick = { onToggleOption(active, !isChosen) },
                                            modifier = Modifier.fillMaxWidth(),
                                            height = 42.dp
                                        )
                                    }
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
                                    items = filteredOptions,
                                    key = { idx, opt -> "${opt.id}_$idx" }
                                ) { _, opt ->
                                    val isChosen = opt.id.lowercase(Locale.ROOT) in selectedOptionIdsLower
                                    val isLocked = opt.minLevel > classLevel
                                    CompactOptionCard(
                                        option = opt,
                                        isChosen = isChosen,
                                        isLocked = isLocked,
                                        distanceUnit = distanceUnit,
                                        strings = strings,
                                        onInspect = { compactInspectOption = opt },
                                        onToggle = { onToggleOption(opt, !isChosen) }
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
    }

    compactInspectOption?.let { opt ->
        val isChosen = opt.id.lowercase(Locale.ROOT) in selectedOptionIdsLower
        val isLocked = opt.minLevel > classLevel
        Dialog(
            onDismissRequest = { compactInspectOption = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AppColors.Card,
                border = BorderStroke(1.dp, AppColors.CardLight),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.84f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    OptionDetailPanel(
                        option = opt,
                        isLocked = isLocked,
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
                            onClick = { compactInspectOption = null },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        SmallActionButton(
                            label = if (isChosen) strings.featurePoolRemoveUpper else strings.featurePoolAddUpper,
                            color = if (isChosen) AppColors.RedAccent else AppColors.Teal,
                            onClick = { onToggleOption(opt, !isChosen) },
                            modifier = Modifier.weight(1.4f),
                            height = 44.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WideOptionRow(
    option: CompendiumFeatureOption,
    isPreviewed: Boolean,
    isChosen: Boolean,
    isLocked: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = when {
            isPreviewed -> AppColors.CardEquipped
            else -> AppColors.CardLight
        },
        border = BorderStroke(
            width = if (isPreviewed) 1.5.dp else 1.dp,
            color = when {
                isPreviewed -> AppColors.Teal
                isChosen -> AppColors.Gold.copy(alpha = 0.7f)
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
                    text = option.name,
                    color = when {
                        isPreviewed -> AppColors.Teal
                        isLocked -> AppColors.Muted
                        else -> AppColors.Text
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (option.minLevel > 1) {
                    Text(
                        text = "${strings.featureThresholdLevelShort} ${option.minLevel}",
                        color = if (isLocked) AppColors.RedAccent.copy(alpha = 0.85f) else AppColors.Muted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isChosen) {
                    Text(
                        text = "✓",
                        color = AppColors.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (option.prerequisite.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = option.prerequisite,
                    color = if (isLocked) AppColors.RedAccent.copy(alpha = 0.7f) else AppColors.Muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactOptionCard(
    option: CompendiumFeatureOption,
    isChosen: Boolean,
    isLocked: Boolean,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    onInspect: () -> Unit,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isChosen) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = 1.dp,
            color = if (isChosen) AppColors.Teal else AppColors.CardLight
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
                        text = option.name,
                        color = when {
                            isChosen -> AppColors.Teal
                            isLocked -> AppColors.Muted
                            else -> AppColors.Text
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (option.prerequisite.isNotBlank()) {
                        Text(
                            text = option.prerequisite,
                            color = if (isLocked) AppColors.RedAccent.copy(alpha = 0.8f) else AppColors.Gold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onToggle,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isChosen) AppColors.RedAccent.copy(alpha = 0.16f) else AppColors.Teal.copy(alpha = 0.16f),
                    border = BorderStroke(
                        1.dp,
                        if (isChosen) AppColors.RedAccent.copy(alpha = 0.6f) else AppColors.Teal.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = if (isChosen) strings.featurePoolRemoveShortUpper else strings.featurePoolAddShortUpper,
                        color = if (isChosen) AppColors.RedAccent else AppColors.Teal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (option.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = distanceUnit.formatTextDistances(option.description, strings),
                    color = AppColors.Text.copy(alpha = 0.80f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OptionDetailPanel(
    option: CompendiumFeatureOption,
    isLocked: Boolean,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(option.id) {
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
                text = option.name,
                color = AppColors.Text,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            if (option.prerequisite.isNotBlank() || option.minLevel > 1) {
                Spacer(Modifier.height(6.dp))
                val prereqText = option.prerequisite.ifBlank {
                    "${strings.featureThresholdLevelShort} ${option.minLevel}"
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLocked) AppColors.RedAccent.copy(alpha = 0.14f) else AppColors.Gold.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (isLocked) AppColors.RedAccent.copy(alpha = 0.5f) else AppColors.Gold.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = prereqText,
                        color = if (isLocked) AppColors.RedAccent else AppColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(
                color = AppColors.CardLight,
                modifier = Modifier.padding(vertical = 10.dp)
            )

            Text(
                text = distanceUnit.formatTextDistances(option.description, strings),
                color = AppColors.Text.copy(alpha = 0.92f),
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }

        DesktopVerticalScrollbar(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
        )
    }
}
