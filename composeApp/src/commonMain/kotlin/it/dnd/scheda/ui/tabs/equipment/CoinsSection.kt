package it.dnd.scheda.ui.tabs.equipment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.components.StepIconButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

internal fun CharacterSheet.coinAmount(key: String): Int = when (key) {
    "bronze" -> bronze
    "silver" -> silver
    "electrum" -> electrum
    "gold" -> gold
    else -> platinum
}

internal fun CharacterSheet.withCoin(key: String, amount: Int): CharacterSheet {
    val clamped = maxOf(0, amount)
    return when (key) {
        "bronze" -> copy(bronze = clamped)
        "silver" -> copy(silver = clamped)
        "electrum" -> copy(electrum = clamped)
        "gold" -> copy(gold = clamped)
        else -> copy(platinum = clamped)
    }
}

@Composable
internal fun CoinsSectionCard(
    sheet: CharacterSheet,
    onUpdateCoin: (String, Int) -> Unit,
    onEditCoin: (String) -> Unit
) {
    val strings = LocalStrings.current
    SectionCard(title = strings.coinsTitle, icon = "◉", accent = AppColors.Gold) {
        DnDConstants.COIN_KEYS.forEachIndexed { idx, key ->
            val currentAmount = sheet.coinAmount(key)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Text(
                    text = strings.coinName(key),
                    color = AppColors.Text,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                StepIconButton("−", AppColors.Muted, onClick = { onUpdateCoin(key, currentAmount - 1) })
                Text(
                    text = currentAmount.toString(),
                    color = AppColors.Teal,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(min = 56.dp)
                        .clickable { onEditCoin(key) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                StepIconButton("+", AppColors.Teal, onClick = { onUpdateCoin(key, currentAmount + 1) })
            }
            if (idx < DnDConstants.COIN_KEYS.lastIndex) {
                HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

@Composable
internal fun CoinTransactionDialog(
    title: String,
    currentAmount: Int,
    max: Int = 1_000_000,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val strings = LocalStrings.current
    var quantityText by remember(title, currentAmount) { mutableStateOf("1") }
    val parsedAmount = quantityText.toIntOrNull()?.coerceIn(0, max)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                color = AppColors.Text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.coinsCurrentLabel(currentAmount),
                    color = AppColors.Muted,
                    fontSize = 14.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.quantity,
                        color = AppColors.Muted,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { raw ->
                            quantityText = raw.filter { it.isDigit() }.take(7)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AppColors.CardLight,
                            unfocusedContainerColor = AppColors.CardLight,
                            focusedBorderColor = AppColors.Teal,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = AppColors.Text,
                            unfocusedTextColor = AppColors.Text,
                            cursorColor = AppColors.Teal
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchTextInputSupport()
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SmallActionButton(
                        label = strings.spendButton,
                        color = AppColors.RedAccent,
                        enabled = (parsedAmount ?: 0) > 0,
                        onClick = {
                            val delta = parsedAmount ?: return@SmallActionButton
                            onConfirm((currentAmount - delta).coerceIn(0, max))
                        },
                        modifier = Modifier.weight(1f),
                        height = 42.dp
                    )
                    SmallActionButton(
                        label = strings.earnButton,
                        color = AppColors.Teal,
                        enabled = (parsedAmount ?: 0) > 0,
                        onClick = {
                            val delta = parsedAmount ?: return@SmallActionButton
                            onConfirm((currentAmount + delta).coerceIn(0, max))
                        },
                        modifier = Modifier.weight(1f),
                        height = 42.dp
                    )
                }

                SmallActionButton(
                    label = strings.setUpper,
                    color = AppColors.Gold,
                    enabled = parsedAmount != null,
                    onClick = {
                        val target = parsedAmount ?: return@SmallActionButton
                        onConfirm(target.coerceIn(0, max))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 42.dp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = strings.closeUpper,
                    color = AppColors.Muted,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}
