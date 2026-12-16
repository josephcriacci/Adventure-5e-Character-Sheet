package it.dnd.scheda.ui.tabs.character

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.EffectiveSpeeds
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import it.dnd.scheda.ui.theme.drawChamferedBoxTile
import it.dnd.scheda.ui.theme.drawCircleTile
import it.dnd.scheda.ui.theme.drawHeartTile
import it.dnd.scheda.ui.theme.drawShieldTile

@Composable
internal fun CombatStatsSection(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    effectiveSpeeds: EffectiveSpeeds? = null,
    isCompact: Boolean,
    movementMode: Int,
    onHpClick: () -> Unit,
    onAcClick: () -> Unit,
    onInitClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onConditionsClick: () -> Unit,
    onProfClick: () -> Unit,
    onInspirationClick: () -> Unit,
    fillHeight: Boolean = false
) {
    val strings = LocalStrings.current
    val containerModifier = if (isCompact) {
        Modifier.widthIn(max = 360.dp).fillMaxWidth()
    } else {
        Modifier.widthIn(max = 356.dp).fillMaxWidth()
    }
    val labelFontSize = if (isCompact) 9.5.sp else 10.5.sp
    val labelLineHeight = if (isCompact) 12.sp else 13.sp
    val middleBarHeight = if (isCompact) 76.dp else 92.dp

    val baseAc = CharacterRules.armorClassBase(sheet)
    val tempAcBonus = sheet.tempAcBonus
    val totalAc = CharacterRules.armorClassTotal(sheet)
    val hasTempMod = tempAcBonus != 0

    val acColor = when {
        tempAcBonus > 0 -> AppColors.Green
        tempAcBonus < 0 -> AppColors.RedAccent
        else -> AppColors.Text
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
        modifier = if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
    ) {
        // RIGA 1: Punti Ferita (Cuore) + Classe Armatura (Scudo)
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = containerModifier
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clickable(onClick = onHpClick)
                    .drawBehind { drawHeartTile(AppColors.Card, AppColors.RedAccent) }
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "${sheet.hpCurrent} / ${sheet.hpMax}",
                    color = AppColors.Text,
                    fontSize = if (sheet.tempHp > 0) {
                        if (isCompact) 18.sp else 21.sp
                    } else {
                        if (isCompact) 20.sp else 23.sp
                    },
                    fontWeight = FontWeight.Bold
                )
                if (sheet.tempHp > 0) {
                    Text(
                        text = "+${sheet.tempHp} ${strings.tempSuffix}",
                        color = AppColors.Teal,
                        fontSize = if (isCompact) 10.sp else 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = strings.hitPointsUpper,
                    color = AppColors.RedAccent,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clickable(onClick = onAcClick)
                    .drawBehind { drawShieldTile(AppColors.Card, AppColors.Gold) }
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Text(
                    text = totalAc.toString(),
                    color = acColor,
                    fontSize = if (hasTempMod) {
                        if (isCompact) 23.sp else 27.sp
                    } else {
                        if (isCompact) 26.sp else 30.sp
                    },
                    fontWeight = FontWeight.Bold
                )
                if (hasTempMod) {
                    Text(
                        text = strings.baseAcShort(baseAc),
                        color = AppColors.Muted,
                        fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = strings.armorClassTwoLines,
                    color = AppColors.Gold,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = labelLineHeight,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // RIGA 2: Iniziativa + Velocità
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = containerModifier
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clickable(onClick = onInitClick)
                    .drawBehind { drawChamferedBoxTile(AppColors.Card, AppColors.Teal) }
                    .padding(8.dp)
            ) {
                Text(
                    text = CharacterRules.formatModifier(CharacterRules.initiativeTotal(sheet)),
                    color = AppColors.Text,
                    fontSize = if (isCompact) 25.sp else 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.initiativeUpper,
                    color = AppColors.Teal,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            val speedCells = when (movementMode) {
                0 -> effectiveSpeeds?.walkCells ?: sheet.speed
                1 -> effectiveSpeeds?.swimCells ?: sheet.swimSpeed
                else -> effectiveSpeeds?.flyCells ?: sheet.flySpeed
            }
            val activeSpeedBonus = if (effectiveSpeeds?.isAutoCalculated == true) {
                when (movementMode) {
                    0 -> sheet.speedBonus
                    1 -> sheet.swimSpeedBonus
                    else -> sheet.flySpeedBonus
                }
            } else {
                0
            }
            val speedValueColor = when {
                activeSpeedBonus > 0 -> AppColors.Green
                activeSpeedBonus < 0 -> AppColors.RedAccent
                else -> AppColors.Text
            }
            val speedAccent = if (movementMode == 0) AppColors.Teal else AppColors.Gold
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clickable(onClick = onSpeedClick)
                    .drawBehind { drawChamferedBoxTile(AppColors.Card, AppColors.Teal) }
                    .padding(8.dp)
            ) {
                Text(
                    text = distanceUnit.format(speedCells, strings = strings),
                    color = speedValueColor,
                    fontSize = if (distanceUnit != DistanceUnit.CELLS) {
                        if (isCompact) 18.sp else 21.sp
                    } else {
                        if (isCompact) 20.sp else 23.sp
                    },
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (distanceUnit != DistanceUnit.CELLS) {
                    Text(
                        text = DistanceUnit.CELLS.format(speedCells, strings = strings),
                        color = AppColors.Muted,
                        fontSize = if (isCompact) 10.5.sp else 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.speedLabel(movementMode),
                    color = speedAccent,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // RIGA 3: Percezione Passiva + Condizioni
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = containerModifier
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(middleBarHeight)
                    .drawBehind { drawChamferedBoxTile(AppColors.Card, AppColors.Teal) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = CharacterRules.passivePerception(sheet).toString(),
                    color = AppColors.Text,
                    fontSize = if (isCompact) 21.sp else 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.passivePerceptionTwoLines,
                    color = AppColors.Teal,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = labelLineHeight,
                    letterSpacing = 0.5.sp
                )
            }

            val activeCount = sheet.conditions.size
            val condAccent = if (activeCount > 0) AppColors.RedAccent else AppColors.Gold
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(middleBarHeight)
                    .clickable(onClick = onConditionsClick)
                    .drawBehind { drawChamferedBoxTile(AppColors.Card, condAccent) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = activeCount.toString(),
                    color = if (activeCount > 0) AppColors.RedAccent else AppColors.Text,
                    fontSize = if (isCompact) 21.sp else 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.conditionsUpper,
                    color = condAccent,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // RIGA 4: Bonus Competenza (Cerchio) + Ispirazione (Cerchio)
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = containerModifier
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .clickable(onClick = onProfClick)
                    .drawBehind { drawCircleTile(AppColors.Card, AppColors.Gold) }
                    .padding(10.dp)
            ) {
                Text(
                    text = CharacterRules.formatModifier(sheet.proficiency),
                    color = AppColors.Text,
                    fontSize = if (isCompact) 24.sp else 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.proficiencyBonusTwoLines,
                    color = AppColors.Gold,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = labelLineHeight,
                    letterSpacing = 0.5.sp
                )
            }

            val hasInspiration = sheet.inspiration
            val inspAccent = if (hasInspiration) AppColors.Teal else AppColors.Muted
            val inspFill = if (hasInspiration) AppColors.CardEquipped else AppColors.Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .clickable(onClick = onInspirationClick)
                    .drawBehind { drawCircleTile(inspFill, inspAccent) }
                    .padding(10.dp)
            ) {
                Text(
                    text = if (hasInspiration) "✦" else "✧",
                    color = if (hasInspiration) AppColors.Teal else AppColors.Muted,
                    fontSize = if (isCompact) 26.sp else 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.inspirationUpper,
                    color = inspAccent,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
