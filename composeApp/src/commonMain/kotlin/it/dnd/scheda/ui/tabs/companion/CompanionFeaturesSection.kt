package it.dnd.scheda.ui.tabs.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import it.dnd.scheda.domain.model.CompanionSheet
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.rules.CompanionRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.sortedIndicesWhere
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.ItemOptionsMenu
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.components.StepIconButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.tabs.features.FeatureFormDialog
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
internal fun CompanionFeaturesSection(
    companion: CompanionSheet,
    onUpdateCompanion: (CompanionSheet) -> Unit
) {
    val strings = LocalStrings.current
    val currentCompanion by rememberUpdatedState(companion)
    val currentOnUpdateCompanion by rememberUpdatedState(onUpdateCompanion)

    var selectedCategoryIdx by remember(companion.id) { mutableIntStateOf(0) }
    var editingFeature by remember(companion.id) { mutableStateOf<Pair<Int, FeatureItem>?>(null) }
    var inspectFeature by remember(companion.id) { mutableStateOf<FeatureItem?>(null) }

    val categories = DnDConstants.FEATURE_CATEGORIES
    val categoryAccents = listOf(AppColors.Gold, AppColors.Teal, AppColors.Muted)
    val safeCatIdx = selectedCategoryIdx.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
    val activeCategory = categories.getOrElse(safeCatIdx) { "Misc" }
    val activeAccent = categoryAccents.getOrElse(safeCatIdx) { AppColors.Muted }

    fun updateFeatureUsed(index: Int, feature: FeatureItem, newUsed: Int) {
        val list = currentCompanion.features.toMutableList()
        val targetIdx = if (feature.id.isNotBlank()) {
            list.indexOfFirst { it.id == feature.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list[targetIdx] = list[targetIdx].copy(used = newUsed)
            currentOnUpdateCompanion(currentCompanion.copy(features = list))
        }
    }

    fun deleteFeature(index: Int, feature: FeatureItem) {
        val list = currentCompanion.features.toMutableList()
        val targetIdx = if (feature.id.isNotBlank()) {
            list.indexOfFirst { it.id == feature.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list.removeAt(targetIdx)
            currentOnUpdateCompanion(currentCompanion.copy(features = list))
        }
    }

    fun saveFeature(index: Int, saved: FeatureItem) {
        val normalized = saved.copy(id = saved.id.ifBlank { UUID.randomUUID().toString() })
        val list = currentCompanion.features.toMutableList()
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
        currentOnUpdateCompanion(currentCompanion.copy(features = list))
    }

    val sortedIndices = remember(companion.features, activeCategory, strings.language) {
        companion.features.sortedIndicesWhere({ it.name }, strings.locale) { feature ->
            if (feature.category in categories) {
                feature.category == activeCategory
            } else {
                activeCategory == "Misc"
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

        if (sortedIndices.isEmpty()) {
            Text(
                text = strings.emptyFeatureCategory(strings.featureCategoryName(activeCategory).lowercase(strings.locale)),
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
                val columns = if (maxWidth >= 560.dp) 2 else 1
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
                                val feature = companion.features[idx]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    key(feature.id.ifBlank { "comp_feature_$idx" }) {
                                        CompanionFeatureCardRow(
                                            companion = companion,
                                            feature = feature,
                                            modifier = Modifier.fillMaxHeight(),
                                            onEdit = { editingFeature = idx to feature },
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

        SmallActionButton(
            label = strings.addCategoryUpper(strings.featureCategoryName(activeCategory).uppercase(strings.locale)),
            color = activeAccent,
            onClick = { editingFeature = -1 to FeatureItem(name = strings.defaultFeatureName, category = activeCategory) },
            modifier = Modifier.fillMaxWidth(),
            height = 42.dp
        )
    }

    editingFeature?.let { (index, feature) ->
        FeatureFormDialog(
            initialFeature = feature,
            isNew = index < 0,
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
        val maxUses = CompanionRules.featureMaxUses(companion, feature)
        val isUnlimited = feature.unlimitedUses || maxUses <= 0
        val catLabel = strings.featureCategoryName(feature.category)
        val meta = buildList {
            add(strings.category to catLabel)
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
            subtitle = catLabel,
            metadata = meta,
            description = feature.description,
            onDismiss = { inspectFeature = null }
        )
    }
}

@Composable
private fun CompanionFeatureCardRow(
    companion: CompanionSheet,
    feature: FeatureItem,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInspect: () -> Unit,
    onUpdateUsed: (Int) -> Unit
) {
    val strings = LocalStrings.current
    val maxUses = CompanionRules.featureMaxUses(companion, feature)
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
