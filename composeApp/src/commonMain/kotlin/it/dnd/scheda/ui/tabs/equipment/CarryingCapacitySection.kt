package it.dnd.scheda.ui.tabs.equipment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import kotlin.math.roundToInt

@Composable
internal fun CarryingCapacitySectionCard(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit
) {
    val strings = LocalStrings.current
    val carriedLb = CharacterRules.totalEquipmentWeight(sheet).toDouble()
    val capacityLb = CharacterRules.carryingCapacityPounds(sheet)
    val pushDragLiftLb = CharacterRules.pushDragLiftPounds(sheet)
    val strScore = CharacterRules.effectiveAbilityScore(sheet, "str")
    val sizeKey = sheet.size.ifBlank { "Medium" }
    val sizeLabel = strings.creatureSizeName(sizeKey)
    val hasPowerfulBuild = CharacterRules.hasPowerfulBuild(sheet)
    val sizeMultiplier = CharacterRules.sizeCarryMultiplier(sizeKey) * (if (hasPowerfulBuild) 2.0 else 1.0)
    val multiplierText = when (sizeMultiplier) {
        0.5 -> String.format(strings.locale, "×%.1f", 0.5)
        1.0 -> "×1"
        else -> "×${sizeMultiplier.toInt()}"
    }

    val rawRatio = if (capacityLb > 0.0) (carriedLb / capacityLb).toFloat() else 0f
    val progress = rawRatio.coerceIn(0f, 1f)
    val percentage = (rawRatio * 100f).roundToInt()

    val isOverCapacity = carriedLb > capacityLb
    val isOverPushDragLift = carriedLb > pushDragLiftLb
    val isNearCapacity = !isOverCapacity && rawRatio >= 0.8f

    val statusColor = when {
        isOverCapacity -> AppColors.RedAccent
        isNearCapacity -> AppColors.Gold
        else -> AppColors.Teal
    }

    val reducedSpeedText = distanceUnit.format(1, strings = strings)

    SectionCard(
        title = strings.carryingCapacityTitle,
        icon = "⚖",
        accent = statusColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${weightUnit.format(carriedLb, strings = strings)} / ${weightUnit.format(capacityLb, strings = strings)}",
                color = AppColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$percentage%",
                color = statusColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(AppColors.CardLight)
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .clip(RoundedCornerShape(50))
                        .background(statusColor)
                )
            }
        }

        if (isOverCapacity) {
            Spacer(Modifier.height(10.dp))
            val warningText = if (isOverPushDragLift) {
                strings.overPushDragLiftWarning
            } else {
                strings.overCapacityWarning(reducedSpeedText)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AppColors.RedAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AppColors.RedAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = warningText,
                    color = AppColors.RedAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        HorizontalDivider(
            color = AppColors.CardLight,
            modifier = Modifier.padding(vertical = 10.dp)
        )

        CarryingCapacityRow(
            label = strings.carryingCapacityRowLabel,
            value = weightUnit.format(capacityLb, strings = strings),
            valueColor = AppColors.Teal
        )
        CarryingCapacityRow(
            label = strings.pushDragLiftRowLabel,
            value = weightUnit.format(pushDragLiftLb, strings = strings),
            valueColor = AppColors.Gold
        )
        CarryingCapacityRow(
            label = strings.strengthSizeRowLabel,
            value = "${strings.abilityShort("str")} $strScore · $sizeLabel ($multiplierText)",
            valueColor = AppColors.Text
        )

        if (hasPowerfulBuild) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AppColors.CardEquipped,
                border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "✦ ${strings.powerfulBuildBadge}",
                    color = AppColors.Teal,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Text(
            text = strings.carryingCapacityRulesNote(reducedSpeedText),
            color = AppColors.Muted,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun CarryingCapacityRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = AppColors.Muted,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
