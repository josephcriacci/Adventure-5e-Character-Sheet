package it.dnd.scheda.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.touchTextInputSupport
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
fun NumberInputDialog(
    title: String,
    initialValue: Int,
    min: Int,
    max: Int,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val strings = LocalStrings.current
    var rawText by remember { mutableStateOf(initialValue.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        title = { Text(title, color = AppColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = AppColors.Gold,
                        fontSize = 12.sp
                    )
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.CardLight,
                        unfocusedContainerColor = AppColors.CardLight,
                        focusedTextColor = AppColors.Text,
                        unfocusedTextColor = AppColors.Text,
                        focusedBorderColor = AppColors.Teal,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .touchTextInputSupport()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = rawText.trim().toIntOrNull() ?: initialValue
                onConfirm(parsed.coerceIn(min, max))
            }) {
                Text(strings.saveUpper, color = AppColors.Teal, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelUpper, color = AppColors.Muted)
            }
        }
    )
}

@Composable
fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val strings = LocalStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AppColors.Card,
            border = BorderStroke(1.dp, AppColors.CardLight),
            modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = title,
                    color = AppColors.Text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                val dialogScrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchVerticalScroll(dialogScrollState)
                            .padding(end = 6.dp)
                    ) {
                        content()
                    }
                    DesktopVerticalScrollbar(
                        scrollState = dialogScrollState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .matchParentSize()
                            .wrapContentWidth(Alignment.End)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Text(strings.deleteUpper, color = AppColors.RedAccent, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancelUpper, color = AppColors.Muted)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Teal,
                            contentColor = AppColors.Bg
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(strings.saveUpper, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsOverlayDialog(
    title: String,
    subtitle: String,
    metadata: List<Pair<String, String>>,
    description: String,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AppColors.Card,
            border = BorderStroke(1.dp, AppColors.CardLight),
            modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(AppColors.Muted)
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    color = AppColors.Text,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = AppColors.Teal,
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                HorizontalDivider(
                    color = AppColors.CardLight,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                val detailsScrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchVerticalScroll(detailsScrollState)
                            .padding(end = 6.dp)
                    ) {
                        metadata.filter { it.second.isNotBlank() }.forEach { (label, value) ->
                            Row(modifier = Modifier.padding(bottom = 6.dp)) {
                                Text(
                                    text = "$label: ",
                                    color = AppColors.Text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = value,
                                    color = AppColors.Muted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        if (description.isNotBlank()) {
                            if (metadata.isNotEmpty()) Spacer(Modifier.height(8.dp))
                            Text(
                                text = description.trim(),
                                color = AppColors.Text,
                                fontSize = 15.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }
                    DesktopVerticalScrollbar(
                        scrollState = detailsScrollState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .matchParentSize()
                            .wrapContentWidth(Alignment.End)
                    )
                }
                Spacer(Modifier.height(16.dp))
                SmallActionButton(
                    label = strings.closeUpper,
                    color = AppColors.Teal,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )
            }
        }
    }
}
