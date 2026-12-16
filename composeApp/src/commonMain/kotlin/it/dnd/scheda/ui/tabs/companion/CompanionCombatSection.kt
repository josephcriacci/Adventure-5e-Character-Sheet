package it.dnd.scheda.ui.tabs.companion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompanionSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.CompanionRules
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import it.dnd.scheda.ui.theme.drawChamferedBoxTile
import it.dnd.scheda.ui.theme.drawCircleTile
import it.dnd.scheda.ui.theme.drawHeartTile
import it.dnd.scheda.ui.theme.drawShieldTile

@Composable
internal fun CompanionCombatSection(
    companion: CompanionSheet,
    companionAsSheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    isCompact: Boolean,
    movementMode: Int,
    onHpClick: () -> Unit,
    onAcClick: () -> Unit,
    onInitClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onConditionsClick: () -> Unit,
    onProfClick: () -> Unit,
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

    val baseAc = CompanionRules.armorClassBase(companion)
    val tempAcBonus = companion.tempAcBonus
    val totalAc = CompanionRules.armorClassTotal(companion)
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
        // RIGA 1: Punti Ferita + Classe Armatura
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
                    text = "${companion.hpCurrent} / ${companion.hpMax}",
                    color = AppColors.Text,
                    fontSize = if (companion.tempHp > 0) {
                        if (isCompact) 18.sp else 21.sp
                    } else {
                        if (isCompact) 20.sp else 23.sp
                    },
                    fontWeight = FontWeight.Bold
                )
                if (companion.tempHp > 0) {
                    Text(
                        text = "+${companion.tempHp} ${strings.tempSuffix}",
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
                    text = CharacterRules.formatModifier(CharacterRules.initiativeTotal(companionAsSheet)),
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
                0 -> companion.speed
                1 -> companion.swimSpeed
                2 -> companion.climbSpeed
                else -> companion.flySpeed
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
                    color = AppColors.Text,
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

        if (isCompact) {
            // RIGA 3 compatta (mobile): Percezione Passiva + Condizioni + Bonus Competenza
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = containerModifier
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(middleBarHeight)
                        .drawBehind { drawChamferedBoxTile(AppColors.Card, AppColors.Teal) }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = CharacterRules.passivePerception(companionAsSheet).toString(),
                        color = AppColors.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.passivePerceptionShortTwoLines,
                        color = AppColors.Teal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 11.sp
                    )
                }

                val activeCount = companion.conditions.size
                val condAccent = if (activeCount > 0) AppColors.RedAccent else AppColors.Gold
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(middleBarHeight)
                        .clickable(onClick = onConditionsClick)
                        .drawBehind { drawChamferedBoxTile(AppColors.Card, condAccent) }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = activeCount.toString(),
                        color = if (activeCount > 0) AppColors.RedAccent else AppColors.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.conditionsUpper,
                        color = condAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .size(middleBarHeight)
                        .clip(CircleShape)
                        .clickable(onClick = onProfClick)
                        .drawBehind {
                            val radius = size.minDimension / 2f
                            drawCircle(color = AppColors.Card, radius = radius)
                            drawCircle(
                                color = AppColors.Gold,
                                radius = radius - 1.dp.toPx(),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                        .padding(6.dp)
                ) {
                    Text(
                        text = CharacterRules.formatModifier(companion.proficiency),
                        color = AppColors.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.proficiencyShortUpper,
                        color = AppColors.Gold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // RIGA 3 (desktop/tablet): Percezione Passiva + Condizioni (come scheda personaggio)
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
                        text = CharacterRules.passivePerception(companionAsSheet).toString(),
                        color = AppColors.Text,
                        fontSize = 24.sp,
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

                val activeCount = companion.conditions.size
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
                        fontSize = 24.sp,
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

            // RIGA 4 (desktop/tablet): Bonus Competenza (Cerchio centrato della stessa dimensione degli altri riquadri)
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = containerModifier
            ) {
                Spacer(Modifier.weight(0.5f))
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
                        text = CharacterRules.formatModifier(companion.proficiency),
                        color = AppColors.Text,
                        fontSize = 28.sp,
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
                Spacer(Modifier.weight(0.5f))
            }
        }
    }
}
