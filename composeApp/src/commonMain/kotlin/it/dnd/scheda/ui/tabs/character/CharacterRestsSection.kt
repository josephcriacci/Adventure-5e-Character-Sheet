package it.dnd.scheda.ui.tabs.character

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.components.StepIconButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
internal fun RestsSection(
    sheet: CharacterSheet,
    horizontalButtons: Boolean,
    onShortRest: () -> Unit,
    onLongRest: () -> Unit
) {
    val strings = LocalStrings.current
    SectionCard(title = strings.restsTitle, icon = "☾", accent = AppColors.Gold) {
        val maxShortRests = sheet.totalLevel.coerceAtLeast(1)
        val shortRestsUsed = sheet.shortRestsUsed.coerceIn(0, maxShortRests)
        val shortRestsRemaining = (maxShortRests - shortRestsUsed).coerceAtLeast(0)
        val hasShortRestsLeft = shortRestsRemaining > 0

        val totalsBySize = CharacterRules.hitDiceTotalsBySize(sheet)
        val usedBySize = CharacterRules.hitDiceUsedMap(sheet, totalsBySize)
        val pooledDiceSummary = totalsBySize.entries.joinToString("  ·  ") { (dieSize, total) ->
            val avail = (total - (usedBySize[dieSize] ?: 0)).coerceIn(0, total)
            if (avail == total) {
                "${avail}d${dieSize}"
            } else {
                "${avail}/${total}d${dieSize}"
            }
        }.ifEmpty {
            "0d${sheet.hitDie}"
        }

        Text(
            text = strings.shortRestsAvailable(shortRestsRemaining, maxShortRests),
            color = if (hasShortRestsLeft) AppColors.Teal else AppColors.RedAccent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        Text(
            text = strings.hitDiceAvailable(pooledDiceSummary),
            color = AppColors.Text,
            fontSize = 16.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        val shortRestBtnColor = if (hasShortRestsLeft) AppColors.Teal else AppColors.Muted

        if (horizontalButtons) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SmallActionButton(
                    label = strings.shortRestButton,
                    color = shortRestBtnColor,
                    onClick = onShortRest,
                    modifier = Modifier.weight(1f),
                    height = 48.dp
                )
                SmallActionButton(
                    label = strings.longRestButton,
                    color = AppColors.Gold,
                    onClick = onLongRest,
                    modifier = Modifier.weight(1f),
                    height = 48.dp
                )
            }
        } else {
            SmallActionButton(
                label = strings.shortRestButton,
                color = shortRestBtnColor,
                onClick = onShortRest,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
            Spacer(Modifier.height(8.dp))
            SmallActionButton(
                label = strings.longRestButton,
                color = AppColors.Gold,
                onClick = onLongRest,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }

        Text(
            text = strings.restsHelpText(maxShortRests),
            color = AppColors.Muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

@Composable
internal fun ShortRestDialog(
    totalsBySize: Map<Int, Int>,
    usedBySize: Map<Int, Int>,
    onDismiss: () -> Unit,
    onConfirm: (Map<Int, Int>) -> Unit
) {
    val strings = LocalStrings.current
    var spentBySize by remember(totalsBySize, usedBySize) {
        mutableStateOf(totalsBySize.keys.associateWith { 0 })
    }
    val totalSelected = spentBySize.values.sum()
    val totalAvailable = totalsBySize.entries.sumOf { (dieSize, total) ->
        (total - (usedBySize[dieSize] ?: 0)).coerceAtLeast(0)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        title = {
            Text(
                text = strings.shortRestDialogTitle,
                color = AppColors.Text,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.touchVerticalScroll(rememberScrollState())
            ) {
                Text(
                    text = strings.shortRestDialogDescription,
                    color = AppColors.Muted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                if (totalAvailable > 0) {
                    Text(
                        text = strings.hitDiceToSpend(totalSelected),
                        color = AppColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    totalsBySize.forEach { (dieSize, total) ->
                        val used = (usedBySize[dieSize] ?: 0).coerceIn(0, total)
                        val available = (total - used).coerceAtLeast(0)
                        val selected = (spentBySize[dieSize] ?: 0).coerceIn(0, available)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.CardLight, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "d$dieSize",
                                    color = AppColors.Gold,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.hitDiceAvailableDetail(available, dieSize, total),
                                    color = AppColors.Muted,
                                    fontSize = 12.sp
                                )
                            }

                            StepIconButton(
                                label = "−",
                                color = AppColors.Muted,
                                size = 34.dp,
                                onClick = {
                                    if (selected > 0) {
                                        spentBySize = spentBySize.toMutableMap().apply {
                                            put(dieSize, selected - 1)
                                        }
                                    }
                                }
                            )

                            Text(
                                text = "${selected}d${dieSize}",
                                color = if (selected > 0) AppColors.Teal else AppColors.Text,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(64.dp)
                            )

                            StepIconButton(
                                label = "+",
                                color = AppColors.Gold,
                                size = 34.dp,
                                onClick = {
                                    if (selected < available) {
                                        spentBySize = spentBySize.toMutableMap().apply {
                                            put(dieSize, selected + 1)
                                        }
                                    }
                                }
                            )
                        }
                    }
                } else {
                    Text(
                        text = strings.noHitDiceAvailable,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(spentBySize) }) {
                Text(strings.restUpper, color = AppColors.Teal, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelUpper, color = AppColors.Muted)
            }
        }
    )
}
