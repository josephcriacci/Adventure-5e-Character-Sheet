package it.dnd.scheda.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.AppSettings
import it.dnd.scheda.domain.model.DistanceUnit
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
    onUpdateSettings: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val scrollState = rememberScrollState()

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
                    icon = "⌖",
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
