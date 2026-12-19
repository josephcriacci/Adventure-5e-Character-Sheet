package it.dnd.scheda.ui.tabs.character

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import it.dnd.scheda.domain.rules.EffectiveInitiative
import it.dnd.scheda.domain.rules.EffectiveSpeeds
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import it.dnd.scheda.ui.theme.ResetIconCanvas
import it.dnd.scheda.ui.theme.SkullIconCanvas
import it.dnd.scheda.ui.theme.drawChamferedBoxTile
import it.dnd.scheda.ui.theme.drawCircleTile
import it.dnd.scheda.ui.theme.drawHeartTile
import it.dnd.scheda.ui.theme.drawShieldTile

@Composable
internal fun CombatStatsSection(
    sheet: CharacterSheet,
    distanceUnit: DistanceUnit,
    effectiveSpeeds: EffectiveSpeeds? = null,
    effectiveInitiative: EffectiveInitiative? = null,
    isCompact: Boolean,
    movementMode: Int,
    onHpClick: () -> Unit,
    onAcClick: () -> Unit,
    onInitClick: () -> Unit,
    onSpeedClick: () -> Unit,
    passiveMode: Int = 0,
    onPassiveClick: () -> Unit = {},
    onConditionsClick: () -> Unit,
    onProfClick: () -> Unit,
    onInspirationClick: () -> Unit,
    onUpdateDeathSaves: (successes: Int, failures: Int) -> Unit,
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
    val heroRowHeight = if (isCompact) 134.dp else 146.dp
    val midStatsRowHeight = if (isCompact) 98.dp else 108.dp
    val middleBarHeight = if (isCompact) 76.dp else 84.dp
    val deathSavesHeight = if (isCompact) 98.dp else 104.dp
    val circleRowHeight = if (isCompact) 124.dp else 138.dp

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
        verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(10.dp),
        modifier = if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
    ) {
        // RIGA 1: Punti Ferita (Cuore) + Classe Armatura (Scudo)
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = containerModifier.height(heroRowHeight)
        ) {
            val effectiveHpMax = CharacterRules.effectiveHpMax(sheet)
            val displayedHpCurrent = minOf(sheet.hpCurrent, effectiveHpMax)
            val hpHalvedByExh = sheet.exhaustionLevel >= 4
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clickable(onClick = onHpClick)
                        .drawBehind { drawHeartTile(AppColors.Card, AppColors.RedAccent) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "$displayedHpCurrent / $effectiveHpMax",
                        color = if (hpHalvedByExh) AppColors.RedAccent else AppColors.Text,
                        fontSize = if (sheet.tempHp > 0 || hpHalvedByExh) {
                            if (isCompact) 17.sp else 19.sp
                        } else {
                            if (isCompact) 19.sp else 21.sp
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
                    } else if (hpHalvedByExh) {
                        Text(
                            text = strings.exhaustionHalfHpShort(sheet.exhaustionLevel),
                            color = AppColors.RedAccent,
                            fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clickable(onClick = onAcClick)
                        .drawBehind { drawShieldTile(AppColors.Card, AppColors.Gold) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = totalAc.toString(),
                        color = acColor,
                        fontSize = if (hasTempMod) {
                            if (isCompact) 21.sp else 24.sp
                        } else {
                            if (isCompact) 24.sp else 27.sp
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
        }

        // RIGA 2: Iniziativa + Velocità
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = containerModifier.height(midStatsRowHeight)
        ) {
            val initTotal = effectiveInitiative?.total ?: CharacterRules.initiativeTotal(sheet)
            val initAutoBonus = effectiveInitiative?.autoBonus ?: 0
            val armorDisadv = CharacterRules.hasArmorProficiencyPenalty(sheet)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(onClick = onInitClick)
                    .drawBehind { drawChamferedBoxTile(AppColors.Card, AppColors.Teal) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = CharacterRules.formatModifier(initTotal),
                    color = if (initAutoBonus != 0) AppColors.Gold else AppColors.Text,
                    fontSize = if (isCompact) 23.sp else 26.sp,
                    fontWeight = FontWeight.Bold
                )
                if (armorDisadv) {
                    Text(
                        text = strings.disadvantageShortBadge,
                        color = AppColors.RedAccent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                } else {
                    Spacer(Modifier.height(4.dp))
                }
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
                2 -> effectiveSpeeds?.climbCells ?: sheet.climbSpeed
                else -> effectiveSpeeds?.flyCells ?: sheet.flySpeed
            }
            val activeSpeedBonus = if (effectiveSpeeds?.isAutoCalculated == true) {
                when (movementMode) {
                    0 -> sheet.speedBonus
                    1 -> sheet.swimSpeedBonus
                    2 -> sheet.climbSpeedBonus
                    else -> sheet.flySpeedBonus
                }
            } else {
                0
            }
            val armorStrPenalty = if (movementMode == 0) {
                effectiveSpeeds?.armorStrengthPenaltyCells ?: CharacterRules.armorStrengthSpeedPenaltyCells(sheet)
            } else {
                0
            }
            val speedPenalizedByExh = effectiveSpeeds?.exhaustionHalved == true || effectiveSpeeds?.exhaustionZeroed == true
            val speedValueColor = when {
                speedPenalizedByExh || armorStrPenalty > 0 -> AppColors.RedAccent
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
                    .fillMaxHeight()
                    .clickable(onClick = onSpeedClick)
                    .drawBehind { drawChamferedBoxTile(AppColors.Card, AppColors.Teal) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = distanceUnit.format(speedCells, strings = strings),
                    color = speedValueColor,
                    fontSize = if (distanceUnit != DistanceUnit.CELLS) {
                        if (isCompact) 17.sp else 19.sp
                    } else {
                        if (isCompact) 19.sp else 21.sp
                    },
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (effectiveSpeeds?.exhaustionZeroed == true) {
                    Text(
                        text = strings.exhaustionZeroSpeedShort,
                        color = AppColors.RedAccent,
                        fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                } else if (effectiveSpeeds?.exhaustionHalved == true) {
                    Text(
                        text = strings.exhaustionHalfSpeedShort,
                        color = AppColors.RedAccent,
                        fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                } else if (armorStrPenalty > 0) {
                    Text(
                        text = strings.armorStrSpeedPenaltyShort(distanceUnit.format(armorStrPenalty, strings = strings)),
                        color = AppColors.RedAccent,
                        fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                } else if (distanceUnit != DistanceUnit.CELLS) {
                    Text(
                        text = DistanceUnit.CELLS.format(speedCells, strings = strings),
                        color = AppColors.Muted,
                        fontSize = if (isCompact) 10.5.sp else 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(2.dp))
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
            val passiveAccent = if (passiveMode == 0) AppColors.Teal else AppColors.Gold
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(middleBarHeight)
                    .clickable(onClick = onPassiveClick)
                    .drawBehind { drawChamferedBoxTile(AppColors.Card, passiveAccent) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = CharacterRules.passiveSenseScore(sheet, passiveMode).toString(),
                    color = AppColors.Text,
                    fontSize = if (isCompact) 20.sp else 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.passiveSenseTwoLines(passiveMode),
                    color = passiveAccent,
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = labelLineHeight,
                    letterSpacing = 0.5.sp
                )
            }

            val nonExhConditions = sheet.conditions.count { it != "Exhaustion" }
            val activeCount = nonExhConditions + if (sheet.exhaustionLevel > 0 || "Exhaustion" in sheet.conditions) 1 else 0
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
                    fontSize = if (isCompact) 20.sp else 22.sp,
                    fontWeight = FontWeight.Bold
                )
                if (sheet.exhaustionLevel > 0) {
                    Text(
                        text = strings.exhaustionShortBadge(sheet.exhaustionLevel),
                        color = AppColors.RedAccent,
                        fontSize = if (isCompact) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Spacer(Modifier.height(2.dp))
                }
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

        // RIGA 4: Tiri Salvezza contro Morte (altezza fissa per evitare salti di layout)
        val deathSuccesses = sheet.deathSaveSuccesses.coerceIn(0, 3)
        val deathFailures = sheet.deathSaveFailures.coerceIn(0, 3)
        val isStabilized = deathSuccesses >= 3 && deathFailures < 3
        val isDead = deathFailures >= 3
        val deathAccent = if (isDead) AppColors.RedAccent else AppColors.Gold

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = containerModifier
                .height(deathSavesHeight)
                .drawBehind { drawChamferedBoxTile(AppColors.Card, deathAccent) }
                .padding(horizontal = 14.dp, vertical = if (isCompact) 8.dp else 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                SkullIconCanvas(
                    color = deathAccent,
                    cutoutColor = AppColors.Card,
                    modifier = Modifier.size(if (isCompact) 16.dp else 17.dp)
                )
                Text(
                    text = strings.deathSavesTitle.uppercase(strings.locale),
                    color = deathAccent,
                    fontSize = if (isCompact) 9.5.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isStabilized || isDead) {
                    val badgeColor = if (isDead) AppColors.RedAccent else AppColors.Teal
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = if (isDead) strings.deathSaveDeadBadge else strings.deathSaveStabilizedBadge,
                            color = badgeColor,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (deathSuccesses > 0 || deathFailures > 0) {
                    Surface(
                        onClick = { onUpdateDeathSaves(0, 0) },
                        shape = CircleShape,
                        color = AppColors.CardLight,
                        border = BorderStroke(1.dp, AppColors.Muted.copy(alpha = 0.55f)),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            ResetIconCanvas(
                                color = AppColors.Text,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 24.dp else 26.dp)
            ) {
                Text(
                    text = strings.deathSaveSuccessesLabel,
                    color = AppColors.Teal,
                    fontSize = if (isCompact) 12.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..3).forEach { pip ->
                        val filled = deathSuccesses >= pip
                        Box(
                            modifier = Modifier
                                .size(if (isCompact) 21.dp else 22.dp)
                                .clip(CircleShape)
                                .background(if (filled) AppColors.Teal else AppColors.CardLight)
                                .border(1.5.dp, AppColors.Teal, CircleShape)
                                .clickable {
                                    val next = if (deathSuccesses == pip) pip - 1 else pip
                                    onUpdateDeathSaves(next.coerceIn(0, 3), deathFailures)
                                }
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 24.dp else 26.dp)
            ) {
                Text(
                    text = strings.deathSaveFailuresLabel,
                    color = AppColors.RedAccent,
                    fontSize = if (isCompact) 12.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..3).forEach { pip ->
                        val filled = deathFailures >= pip
                        Box(
                            modifier = Modifier
                                .size(if (isCompact) 21.dp else 22.dp)
                                .clip(CircleShape)
                                .background(if (filled) AppColors.RedAccent else AppColors.CardLight)
                                .border(1.5.dp, AppColors.RedAccent, CircleShape)
                                .clickable {
                                    val next = if (deathFailures == pip) pip - 1 else pip
                                    onUpdateDeathSaves(deathSuccesses, next.coerceIn(0, 3))
                                }
                        )
                    }
                }
            }
        }

        // RIGA 5: Bonus Competenza (Cerchio) + Ispirazione (Cerchio)
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = containerModifier.height(circleRowHeight)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .clickable(onClick = onProfClick)
                        .drawBehind { drawCircleTile(AppColors.Card, AppColors.Gold) }
                        .padding(8.dp)
                ) {
                    Text(
                        text = CharacterRules.formatModifier(sheet.proficiency),
                        color = AppColors.Text,
                        fontSize = if (isCompact) 22.sp else 25.sp,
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
            }

            val hasInspiration = sheet.inspiration
            val inspAccent = if (hasInspiration) AppColors.Teal else AppColors.Muted
            val inspFill = if (hasInspiration) AppColors.CardEquipped else AppColors.Card
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .clickable(onClick = onInspirationClick)
                        .drawBehind { drawCircleTile(inspFill, inspAccent) }
                        .padding(8.dp)
                ) {
                    Text(
                        text = if (hasInspiration) "✦" else "✧",
                        color = if (hasInspiration) AppColors.Teal else AppColors.Muted,
                        fontSize = if (isCompact) 24.sp else 27.sp,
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
}
