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
import it.dnd.scheda.domain.model.CompendiumFeatureTemplate
import it.dnd.scheda.domain.model.CompendiumRace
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
internal fun RacePickerDialog(
    races: List<CompendiumRace>,
    selectedRaceName: String,
    isCustomRace: Boolean,
    distanceUnit: DistanceUnit,
    onSelectRace: (CompendiumRace) -> Unit,
    onSelectCustom: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current

    val sortedRaces = remember(races, strings.language) {
        val order = CharacterRules.sortByLocaleName(races.map { it.name }, strings.locale)
        order.map { races[it] }
    }

    var searchQuery by remember { mutableStateOf("") }

    val filteredRaces = remember(sortedRaces, searchQuery, strings.language) {
        val q = searchQuery.trim().lowercase(strings.locale)
        if (q.isEmpty()) {
            sortedRaces
        } else {
            sortedRaces.filter { race ->
                race.name.lowercase(strings.locale).contains(q) ||
                    race.traits.any { t ->
                        t.name.lowercase(strings.locale).contains(q) ||
                            t.description.lowercase(strings.locale).contains(q)
                    }
            }
        }
    }

    var previewedRace by remember(sortedRaces, selectedRaceName, isCustomRace) {
        val initial = if (!isCustomRace) {
            sortedRaces.firstOrNull { it.name.equals(selectedRaceName.trim(), ignoreCase = true) }
        } else {
            null
        }
        mutableStateOf(initial ?: sortedRaces.firstOrNull())
    }

    // On compact screens, tapping a race opens an inline detail overlay for that race.
    var compactInspectRace by remember { mutableStateOf<CompendiumRace?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(filteredRaces) {
        if (filteredRaces.isNotEmpty() && filteredRaces.none { it.id == previewedRace?.id }) {
            previewedRace = filteredRaces.first()
        }
        if (filteredRaces.isNotEmpty() && searchQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(sortedRaces, selectedRaceName, isCustomRace) {
        if (!isCustomRace && selectedRaceName.isNotBlank()) {
            val idx = sortedRaces.indexOfFirst { it.name.equals(selectedRaceName.trim(), ignoreCase = true) }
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
                                text = strings.racePickerTitle,
                                color = AppColors.Text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.racePickerCount(filteredRaces.size),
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

                    // Search field
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = strings.racePickerSearchPlaceholder,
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

                    if (filteredRaces.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = strings.racePickerNoResults,
                                color = AppColors.Muted,
                                fontSize = 14.sp
                            )
                        }
                    } else if (isWide) {
                        // Wide split view: list on left, full details on right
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
                                        items = filteredRaces,
                                        key = { idx, r -> "${r.id}_$idx" }
                                    ) { _, race ->
                                        val isPreviewed = previewedRace?.id == race.id
                                        val isCurrent = !isCustomRace && race.name.equals(selectedRaceName.trim(), ignoreCase = true)
                                        WideRaceListRow(
                                            race = race,
                                            isPreviewed = isPreviewed,
                                            isCurrent = isCurrent,
                                            distanceUnit = distanceUnit,
                                            strings = strings,
                                            onClick = { previewedRace = race }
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
                                val active = previewedRace
                                if (active != null) {
                                    RaceDetailPanel(
                                        race = active,
                                        distanceUnit = distanceUnit,
                                        strings = strings,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        // Compact phone view: cards with ASI preview + direct select + tap for full details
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
                                    items = filteredRaces,
                                    key = { idx, r -> "${r.id}_$idx" }
                                ) { _, race ->
                                    val isCurrent = !isCustomRace && race.name.equals(selectedRaceName.trim(), ignoreCase = true)
                                    CompactRaceListCard(
                                        race = race,
                                        isCurrent = isCurrent,
                                        distanceUnit = distanceUnit,
                                        strings = strings,
                                        onInspect = { compactInspectRace = race },
                                        onSelect = { onSelectRace(race) }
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
                            val target = previewedRace
                            SmallActionButton(
                                label = strings.racePickerSelectUpper,
                                color = if (target != null) AppColors.Teal else AppColors.Muted,
                                onClick = { if (target != null) onSelectRace(target) },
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

    // Compact full-detail dialog when tapping a race on mobile
    compactInspectRace?.let { race ->
        Dialog(
            onDismissRequest = { compactInspectRace = null },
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
                    RaceDetailPanel(
                        race = race,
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
                            onClick = { compactInspectRace = null },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        SmallActionButton(
                            label = strings.racePickerSelectUpper,
                            color = AppColors.Teal,
                            onClick = {
                                compactInspectRace = null
                                onSelectRace(race)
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

private fun raceSpeedSummary(
    race: CompendiumRace,
    distanceUnit: DistanceUnit,
    strings: AppStrings
): String = buildString {
    append(distanceUnit.format(race.speedCells, includeUnit = true, strings = strings))
    if (race.swimSpeedCells != 0) {
        val swimCells = if (race.swimSpeedCells < 0) race.speedCells else race.swimSpeedCells
        append(" · ").append(strings.speedLabel(1)).append(" ")
        append(distanceUnit.format(swimCells, includeUnit = true, strings = strings))
    }
    if (race.climbSpeedCells != 0) {
        val climbCells = if (race.climbSpeedCells < 0) race.speedCells else race.climbSpeedCells
        append(" · ").append(strings.speedLabel(2)).append(" ")
        append(distanceUnit.format(climbCells, includeUnit = true, strings = strings))
    }
    if (race.flySpeedCells != 0) {
        val flyCells = if (race.flySpeedCells < 0) race.speedCells else race.flySpeedCells
        append(" · ").append(strings.speedLabel(3)).append(" ")
        append(distanceUnit.format(flyCells, includeUnit = true, strings = strings))
    }
}

@Composable
private fun WideRaceListRow(
    race: CompendiumRace,
    isPreviewed: Boolean,
    isCurrent: Boolean,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val speedLabel = raceSpeedSummary(race, distanceUnit, strings)
    val sizeLabel = strings.creatureSizeName(race.size)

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
                    text = race.name,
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
                text = "$sizeLabel · $speedLabel · ${strings.racePickerTraitCountShort(race.traits.size)}",
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactRaceListCard(
    race: CompendiumRace,
    isCurrent: Boolean,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    onInspect: () -> Unit,
    onSelect: () -> Unit
) {
    val speedLabel = raceSpeedSummary(race, distanceUnit, strings)
    val sizeLabel = strings.creatureSizeName(race.size)
    val firstTrait = race.traits.firstOrNull()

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
                        text = race.name,
                        color = if (isCurrent) AppColors.Teal else AppColors.Text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$sizeLabel · $speedLabel · ${strings.racePickerTraitCountShort(race.traits.size)}",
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
            if (firstTrait != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${firstTrait.name}: ${distanceUnit.formatTextDistances(firstTrait.description, strings)}",
                    color = AppColors.Text.copy(alpha = 0.80f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.racePickerTapForDetails,
                color = AppColors.Teal.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceDetailPanel(
    race: CompendiumRace,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(race.id) {
        scrollState.scrollTo(0)
    }

    val speedLabel = distanceUnit.format(race.speedCells, includeUnit = true, strings = strings)
    val sizeLabel = strings.creatureSizeName(race.size)

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .touchVerticalScroll(scrollState)
                .padding(end = 10.dp)
        ) {
            Text(
                text = race.name,
                color = AppColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RaceStatPill(
                    label = strings.sizeLabel,
                    value = sizeLabel,
                    accent = AppColors.Teal
                )
                RaceStatPill(
                    label = strings.speedLabel(0),
                    value = speedLabel,
                    accent = AppColors.Gold
                )
                if (race.swimSpeedCells != 0) {
                    val swimCells = if (race.swimSpeedCells < 0) race.speedCells else race.swimSpeedCells
                    RaceStatPill(
                        label = strings.speedLabel(1),
                        value = distanceUnit.format(swimCells, includeUnit = true, strings = strings),
                        accent = AppColors.Teal
                    )
                }
                if (race.climbSpeedCells != 0) {
                    val climbCells = if (race.climbSpeedCells < 0) race.speedCells else race.climbSpeedCells
                    RaceStatPill(
                        label = strings.speedLabel(2),
                        value = distanceUnit.format(climbCells, includeUnit = true, strings = strings),
                        accent = AppColors.Teal
                    )
                }
                if (race.flySpeedCells != 0) {
                    val flyCells = if (race.flySpeedCells < 0) race.speedCells else race.flySpeedCells
                    RaceStatPill(
                        label = strings.speedLabel(3),
                        value = distanceUnit.format(flyCells, includeUnit = true, strings = strings),
                        accent = AppColors.Gold
                    )
                }
            }

            HorizontalDivider(
                color = AppColors.CardLight,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text(
                text = strings.racePickerTraitsHeader,
                color = AppColors.Muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(8.dp))

            if (race.traits.isEmpty()) {
                Text(
                    text = strings.racePickerNoTraits,
                    color = AppColors.Muted,
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    race.traits.forEach { trait ->
                        RaceTraitCard(
                            trait = trait,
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
private fun RaceStatPill(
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
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "$label:",
                color = AppColors.Muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                color = accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RaceTraitCard(
    trait: CompendiumFeatureTemplate,
    distanceUnit: DistanceUnit,
    strings: AppStrings
) {
    val badgeText = buildString {
        if (trait.minLevel > 1) {
            append("${strings.featureThresholdLevelShort} ${trait.minLevel}")
        }
        if (!trait.isPassive && !trait.unlimitedUses) {
            if (isNotEmpty()) append(" · ")
            val usesStr = when (trait.useScaling) {
                "pb" -> strings.proficiencyShortUpper
                else -> if (trait.baseUses > 0) "${trait.baseUses}" else ""
            }
            if (usesStr.isNotBlank()) {
                append(usesStr)
                if (trait.recharge != "Never") {
                    append("/").append(strings.rechargeName(trait.recharge))
                }
            }
        }
    }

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
                    text = trait.name,
                    color = AppColors.Teal,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (badgeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AppColors.Gold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = badgeText,
                            color = AppColors.Gold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (trait.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = distanceUnit.formatTextDistances(trait.description, strings),
                    color = AppColors.Text.copy(alpha = 0.90f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
