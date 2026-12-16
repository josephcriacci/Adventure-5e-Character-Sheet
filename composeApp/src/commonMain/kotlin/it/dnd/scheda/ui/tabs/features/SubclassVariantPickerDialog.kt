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
import it.dnd.scheda.domain.model.CompendiumSubclassVariant
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.platform.DesktopLazyVerticalScrollbar
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.touchLazyVerticalDragScroll
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
internal fun SubclassVariantPickerDialog(
    variantLabel: String,
    variants: List<CompendiumSubclassVariant>,
    selectedVariantName: String,
    distanceUnit: DistanceUnit,
    onSelectVariant: (CompendiumSubclassVariant) -> Unit,
    onSelectNone: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val resolvedLabel = variantLabel.ifBlank { strings.subclassVariantDefaultLabel }

    val sortedVariants = remember(variants, strings.language) {
        val order = CharacterRules.sortByLocaleName(variants.map { it.name }, strings.locale)
        order.map { variants[it] }
    }

    var previewed by remember(sortedVariants, selectedVariantName) {
        val initial = if (selectedVariantName.isNotBlank()) {
            sortedVariants.firstOrNull { it.name.equals(selectedVariantName.trim(), ignoreCase = true) }
        } else {
            null
        }
        mutableStateOf(initial ?: sortedVariants.firstOrNull())
    }
    var compactInspect by remember { mutableStateOf<CompendiumSubclassVariant?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(sortedVariants, selectedVariantName) {
        if (selectedVariantName.isNotBlank()) {
            val idx = sortedVariants.indexOfFirst { it.name.equals(selectedVariantName.trim(), ignoreCase = true) }
            if (idx >= 0) listState.scrollToItem(idx)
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
                .fillMaxWidth(0.94f)
                .widthIn(max = 880.dp)
                .fillMaxHeight(0.86f)
                .heightIn(max = 720.dp)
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
                                text = strings.subclassVariantPickerTitle(resolvedLabel),
                                color = AppColors.Text,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.subclassVariantPickerCount(sortedVariants.size),
                                color = AppColors.Muted,
                                fontSize = 12.sp
                            )
                        }
                        if (selectedVariantName.isNotBlank()) {
                            SmallActionButton(
                                label = strings.subclassPickerNoneUpper,
                                color = AppColors.Muted,
                                onClick = onSelectNone,
                                height = 38.dp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (isWide) {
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
                                        items = sortedVariants,
                                        key = { idx, v -> "${v.id}_$idx" }
                                    ) { _, variant ->
                                        val isPreviewed = previewed?.id == variant.id
                                        val isCurrent = selectedVariantName.isNotBlank() &&
                                            variant.name.equals(selectedVariantName.trim(), ignoreCase = true)
                                        Surface(
                                            onClick = { previewed = variant },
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
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = variant.name,
                                                    color = if (isPreviewed) AppColors.Teal else AppColors.Text,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isCurrent) {
                                                    Text("✓", color = AppColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                                DesktopLazyVerticalScrollbar(
                                    lazyListState = listState,
                                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(0.60f)
                                    .fillMaxHeight()
                                    .background(AppColors.Bg.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                previewed?.let { active ->
                                    VariantDetailPanel(
                                        variant = active,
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
                                    items = sortedVariants,
                                    key = { idx, v -> "${v.id}_$idx" }
                                ) { _, variant ->
                                    val isCurrent = selectedVariantName.isNotBlank() &&
                                        variant.name.equals(selectedVariantName.trim(), ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isCurrent) AppColors.CardEquipped else AppColors.CardLight,
                                        border = BorderStroke(1.dp, if (isCurrent) AppColors.Teal else AppColors.CardLight),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { compactInspect = variant }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = variant.name,
                                                    color = if (isCurrent) AppColors.Teal else AppColors.Text,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (variant.description.isNotBlank()) {
                                                    Text(
                                                        text = variant.description,
                                                        color = AppColors.Muted,
                                                        fontSize = 12.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = { onSelectVariant(variant) },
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
                                    }
                                }
                            }
                            DesktopLazyVerticalScrollbar(
                                lazyListState = listState,
                                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (isWide && previewed != null) {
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
                            SmallActionButton(
                                label = strings.racePickerSelectUpper,
                                color = AppColors.Teal,
                                onClick = { previewed?.let(onSelectVariant) },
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

    compactInspect?.let { variant ->
        Dialog(
            onDismissRequest = { compactInspect = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AppColors.Card,
                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.80f)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        VariantDetailPanel(
                            variant = variant,
                            distanceUnit = distanceUnit,
                            strings = strings,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SmallActionButton(
                            label = strings.closeUpper,
                            color = AppColors.Muted,
                            onClick = { compactInspect = null },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        SmallActionButton(
                            label = strings.racePickerSelectUpper,
                            color = AppColors.Teal,
                            onClick = {
                                compactInspect = null
                                onSelectVariant(variant)
                            },
                            modifier = Modifier.weight(1.3f),
                            height = 44.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VariantDetailPanel(
    variant: CompendiumSubclassVariant,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(variant.id) { scrollState.scrollTo(0) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .touchVerticalScroll(scrollState)
                .padding(end = 10.dp)
        ) {
            Text(
                text = variant.name,
                color = AppColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            if (variant.description.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = distanceUnit.formatTextDistances(variant.description, strings),
                    color = AppColors.Text.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            if (variant.alwaysPreparedSpells.isNotEmpty()) {
                HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = strings.subclassVariantSpellsHeader,
                    color = AppColors.Gold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Spacer(Modifier.height(6.dp))
                variant.alwaysPreparedSpells.groupBy { it.minLevel }.toSortedMap().forEach { (lvl, grants) ->
                    Text(
                        text = "• ${strings.levelLabel(lvl)}: ${grants.joinToString(", ") { it.spellName.ifBlank { it.spellId } }}",
                        color = AppColors.Text.copy(alpha = 0.90f),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            if (variant.expandedSpellList.isNotEmpty()) {
                HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = strings.subclassVariantExpandedHeader,
                    color = AppColors.Gold,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = variant.expandedSpellList.joinToString(", ") {
                        it.replace('_', ' ').split(' ').joinToString(" ") { w ->
                            w.replaceFirstChar { ch -> ch.uppercase() }
                        }
                    },
                    color = AppColors.Text.copy(alpha = 0.88f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }

            if (variant.features.isNotEmpty()) {
                HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = strings.subclassPickerFeaturesHeader,
                    color = AppColors.Muted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    variant.features.sortedBy { it.minLevel }.forEach { feat ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AppColors.Card,
                            border = BorderStroke(1.dp, AppColors.CardLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = feat.name,
                                        color = AppColors.Teal,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = strings.classLevelShort(feat.minLevel),
                                        color = AppColors.Gold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (feat.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = distanceUnit.formatTextDistances(feat.description, strings),
                                        color = AppColors.Text.copy(alpha = 0.86f),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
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
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        )
    }
}
