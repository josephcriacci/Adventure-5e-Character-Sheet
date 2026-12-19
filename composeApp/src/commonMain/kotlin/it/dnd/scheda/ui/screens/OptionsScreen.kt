package it.dnd.scheda.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.AppSettings
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

@Composable
fun OptionsScreen(
    settings: AppSettings,
    builtInCompendium: SpellCompendium? = null,
    customCompendiums: List<SpellCompendium> = emptyList(),
    builtInCharacterCompendium: CharacterCompendium? = null,
    customCharacterCompendiums: List<CharacterCompendium> = emptyList(),
    builtInEquipmentCompendium: EquipmentCompendium? = null,
    customEquipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    onUpdateSettings: (AppSettings) -> Unit,
    onImportCompendium: () -> Unit = {},
    onDeleteCompendium: (SpellCompendium) -> Unit = {},
    onExportCompendiumTemplate: () -> Unit = {},
    onImportCharacterCompendium: () -> Unit = {},
    onDeleteCharacterCompendium: (CharacterCompendium) -> Unit = {},
    onExportCharacterCompendiumTemplate: () -> Unit = {},
    onImportEquipmentCompendium: () -> Unit = {},
    onDeleteEquipmentCompendium: (EquipmentCompendium) -> Unit = {},
    onExportEquipmentCompendiumTemplate: () -> Unit = {},
    characterCount: Int = 0,
    customCompendiumsCount: Int = 0,
    onExportFullBackup: () -> Unit = {},
    onImportFullBackup: () -> Unit = {},
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val scrollState = rememberScrollState()
    var compendiumToDelete by remember { mutableStateOf<SpellCompendium?>(null) }
    var charCompendiumToDelete by remember { mutableStateOf<CharacterCompendium?>(null) }
    var equipCompendiumToDelete by remember { mutableStateOf<EquipmentCompendium?>(null) }
    var showRestoreBackupConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .touchVerticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
        Box(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
        ) {
            Column {
                Text(
                    text = strings.appBrandSubtitle,
                    color = AppColors.Teal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )

                Spacer(Modifier.height(8.dp))

                SmallActionButton(
                    label = strings.backToCharacters,
                    color = AppColors.Teal,
                    onClick = onBack,
                    height = 36.dp
                )

                Text(
                    text = strings.optionsTitle,
                    color = AppColors.Text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    text = strings.optionsSubtitle,
                    color = AppColors.Muted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                SectionCard(
                    title = strings.languageSectionTitle,
                    icon = "🌐",
                    accent = AppColors.Teal
                ) {
                    Text(
                        text = strings.languageSectionDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val isSelected = settings.language == lang
                            OptionRadioRow(
                                title = lang.nativeName,
                                subtitle = lang.code.uppercase(),
                                isSelected = isSelected,
                                onSelect = { onUpdateSettings(settings.copy(language = lang)) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.distanceUnitSectionTitle,
                    icon = "↔",
                    accent = AppColors.Gold
                ) {
                    Text(
                        text = strings.distanceUnitSectionDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DistanceUnit.entries.forEach { unit ->
                            val isSelected = settings.distanceUnit == unit
                            OptionRadioRow(
                                title = strings.distanceUnitLabel(unit),
                                subtitle = strings.distanceUnitExample(unit),
                                isSelected = isSelected,
                                onSelect = { onUpdateSettings(settings.copy(distanceUnit = unit)) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.weightUnitSectionTitle,
                    icon = "⚖",
                    accent = AppColors.Teal
                ) {
                    Text(
                        text = strings.weightUnitSectionDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeightUnit.entries.forEach { unit ->
                            val isSelected = settings.weightUnit == unit
                            OptionRadioRow(
                                title = strings.weightUnitLabel(unit),
                                subtitle = strings.weightUnitExample(unit),
                                isSelected = isSelected,
                                onSelect = { onUpdateSettings(settings.copy(weightUnit = unit)) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.compendiumsMasterSectionTitle,
                    icon = "▤",
                    accent = if (settings.compendiumsEnabled) AppColors.Teal else AppColors.Muted
                ) {
                    Text(
                        text = strings.compendiumsMasterDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.compendiumsEnabled) AppColors.CardEquipped else AppColors.CardLight,
                        border = if (settings.compendiumsEnabled) BorderStroke(1.dp, AppColors.Teal) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSettings(settings.copy(compendiumsEnabled = !settings.compendiumsEnabled))
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.compendiumsMasterToggleTitle,
                                    color = if (settings.compendiumsEnabled) AppColors.Teal else AppColors.Text,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (settings.compendiumsEnabled) {
                                        strings.compendiumsMasterEnabledSubtitle
                                    } else {
                                        strings.compendiumsMasterDisabledSubtitle
                                    },
                                    color = AppColors.Muted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Switch(
                                checked = settings.compendiumsEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings(settings.copy(compendiumsEnabled = enabled))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AppColors.Bg,
                                    checkedTrackColor = AppColors.Teal,
                                    uncheckedThumbColor = AppColors.Muted,
                                    uncheckedTrackColor = AppColors.Card,
                                    uncheckedBorderColor = AppColors.Muted
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.backupSectionTitle,
                    icon = "⇵",
                    accent = AppColors.Teal
                ) {
                    Text(
                        text = strings.backupSectionDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Text(
                        text = strings.backupSummaryCounts(characterCount, customCompendiumsCount),
                        color = AppColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SmallActionButton(
                            label = strings.backupExportUpper,
                            color = AppColors.Teal,
                            onClick = onExportFullBackup,
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                        SmallActionButton(
                            label = strings.backupRestoreUpper,
                            color = AppColors.Gold,
                            onClick = { showRestoreBackupConfirm = true },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                    }
                }

                if (settings.compendiumsEnabled) {
                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.compendiumSectionTitle,
                    icon = "✧",
                    accent = AppColors.Gold
                ) {
                    Text(
                        text = strings.compendiumSectionDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        builtInCompendium?.let { comp ->
                            CompendiumInfoRow(
                                title = comp.name.ifBlank { "SRD 5.1" },
                                subtitle = buildString {
                                    append(strings.compendiumSpellCount(comp.spells.size))
                                    if (comp.source.isNotBlank()) append("  ·  ").append(comp.source)
                                },
                                badge = strings.compendiumBuiltInBadge,
                                badgeColor = AppColors.Teal,
                                onDelete = null
                            )
                        }

                        if (customCompendiums.isEmpty()) {
                            Text(
                                text = strings.compendiumEmptyCustomNote,
                                color = AppColors.Muted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            customCompendiums.forEach { comp ->
                                CompendiumInfoRow(
                                    title = comp.name.ifBlank { strings.compendiumDefaultCustomName },
                                    subtitle = buildString {
                                        append(strings.compendiumSpellCount(comp.spells.size))
                                        if (comp.source.isNotBlank()) append("  ·  ").append(comp.source)
                                    },
                                    badge = strings.compendiumCustomBadge,
                                    badgeColor = AppColors.Gold,
                                    onDelete = { compendiumToDelete = comp }
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SmallActionButton(
                                label = strings.compendiumImportJsonUpper,
                                color = AppColors.Teal,
                                onClick = onImportCompendium,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                            SmallActionButton(
                                label = strings.compendiumExportTemplateUpper,
                                color = AppColors.Gold,
                                onClick = onExportCompendiumTemplate,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.characterCompendiumSectionTitle,
                    icon = "✦",
                    accent = AppColors.Teal
                ) {
                    Text(
                        text = strings.characterCompendiumSectionDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        builtInCharacterCompendium?.let { comp ->
                            CompendiumInfoRow(
                                title = comp.name.ifBlank { "SRD 5.1" },
                                subtitle = strings.characterCompendiumCounts(
                                    comp.races.size,
                                    comp.backgrounds.size,
                                    comp.classes.size
                                ),
                                badge = strings.compendiumBuiltInBadge,
                                badgeColor = AppColors.Teal,
                                onDelete = null
                            )
                        }

                        if (customCharacterCompendiums.isEmpty()) {
                            Text(
                                text = strings.characterCompendiumEmptyCustomNote,
                                color = AppColors.Muted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            customCharacterCompendiums.forEach { comp ->
                                CompendiumInfoRow(
                                    title = comp.name.ifBlank { strings.characterCompendiumDefaultCustomName },
                                    subtitle = strings.characterCompendiumCounts(
                                        comp.races.size,
                                        comp.backgrounds.size,
                                        comp.classes.size
                                    ),
                                    badge = strings.compendiumCustomBadge,
                                    badgeColor = AppColors.Gold,
                                    onDelete = { charCompendiumToDelete = comp }
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SmallActionButton(
                                label = strings.compendiumImportJsonUpper,
                                color = AppColors.Teal,
                                onClick = onImportCharacterCompendium,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                            SmallActionButton(
                                label = strings.compendiumExportTemplateUpper,
                                color = AppColors.Gold,
                                onClick = onExportCharacterCompendiumTemplate,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.equipmentCompendiumSectionTitle,
                    icon = "⚔",
                    accent = AppColors.Gold
                ) {
                    Text(
                        text = strings.equipmentCompendiumSectionDescription,
                        color = AppColors.Muted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        builtInEquipmentCompendium?.let { comp ->
                            CompendiumInfoRow(
                                title = comp.name.ifBlank { "SRD 5.1" },
                                subtitle = buildString {
                                    append(strings.equipmentCompendiumCount(comp.items.size))
                                    if (comp.source.isNotBlank()) append("  ·  ").append(comp.source)
                                },
                                badge = strings.compendiumBuiltInBadge,
                                badgeColor = AppColors.Teal,
                                onDelete = null
                            )
                        }

                        if (customEquipmentCompendiums.isEmpty()) {
                            Text(
                                text = strings.equipmentCompendiumEmptyCustomNote,
                                color = AppColors.Muted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            customEquipmentCompendiums.forEach { comp ->
                                CompendiumInfoRow(
                                    title = comp.name.ifBlank { strings.equipmentCompendiumDefaultCustomName },
                                    subtitle = buildString {
                                        append(strings.equipmentCompendiumCount(comp.items.size))
                                        if (comp.source.isNotBlank()) append("  ·  ").append(comp.source)
                                    },
                                    badge = strings.compendiumCustomBadge,
                                    badgeColor = AppColors.Gold,
                                    onDelete = { equipCompendiumToDelete = comp }
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SmallActionButton(
                                label = strings.compendiumImportJsonUpper,
                                color = AppColors.Teal,
                                onClick = onImportEquipmentCompendium,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                            SmallActionButton(
                                label = strings.compendiumExportTemplateUpper,
                                color = AppColors.Gold,
                                onClick = onExportEquipmentCompendiumTemplate,
                                modifier = Modifier.weight(1f),
                                height = 44.dp
                            )
                        }
                    }
                }
                }

                Spacer(Modifier.height(14.dp))

                SectionCard(
                    title = strings.legalAttributionSectionTitle,
                    icon = "§",
                    accent = AppColors.Muted
                ) {
                    Text(
                        text = strings.legalAttributionSubtitle,
                        color = AppColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Text(
                        text = strings.legalAttributionText,
                        color = AppColors.Muted,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp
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
                .padding(vertical = 8.dp, horizontal = 3.dp)
        )
    }

    compendiumToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { compendiumToDelete = null },
            containerColor = AppColors.Card,
            title = {
                Text(
                    text = strings.compendiumDeleteTitle,
                    color = AppColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.compendiumDeleteMessage(target.name),
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCompendium(target)
                    compendiumToDelete = null
                }) {
                    Text(strings.deleteUpper, color = AppColors.RedAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { compendiumToDelete = null }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }

    charCompendiumToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { charCompendiumToDelete = null },
            containerColor = AppColors.Card,
            title = {
                Text(
                    text = strings.compendiumDeleteTitle,
                    color = AppColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.compendiumDeleteMessage(target.name),
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCharacterCompendium(target)
                    charCompendiumToDelete = null
                }) {
                    Text(strings.deleteUpper, color = AppColors.RedAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { charCompendiumToDelete = null }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }

    equipCompendiumToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { equipCompendiumToDelete = null },
            containerColor = AppColors.Card,
            title = {
                Text(
                    text = strings.compendiumDeleteTitle,
                    color = AppColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.compendiumDeleteMessage(target.name),
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEquipmentCompendium(target)
                    equipCompendiumToDelete = null
                }) {
                    Text(strings.deleteUpper, color = AppColors.RedAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { equipCompendiumToDelete = null }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }

    if (showRestoreBackupConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreBackupConfirm = false },
            containerColor = AppColors.Card,
            title = {
                Text(
                    text = strings.backupRestoreConfirmTitle,
                    color = AppColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.backupRestoreConfirmMessage,
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreBackupConfirm = false
                    onImportFullBackup()
                }) {
                    Text(strings.backupRestoreUpper, color = AppColors.Gold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreBackupConfirm = false }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }
}

@Composable
private fun CompendiumInfoRow(
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: androidx.compose.ui.graphics.Color,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppColors.CardLight,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        color = AppColors.Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = badge,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (onDelete != null) {
                SmallActionButton(
                    label = "×",
                    color = AppColors.RedAccent,
                    onClick = onDelete,
                    modifier = Modifier.width(42.dp),
                    height = 38.dp
                )
            }
        }
    }
}

@Composable
private fun OptionRadioRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
        border = if (isSelected) BorderStroke(1.dp, AppColors.Teal) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onSelect,
                colors = RadioButtonDefaults.colors(
                    selectedColor = AppColors.Teal,
                    unselectedColor = AppColors.Muted
                )
            )
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (isSelected) AppColors.Teal else AppColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
