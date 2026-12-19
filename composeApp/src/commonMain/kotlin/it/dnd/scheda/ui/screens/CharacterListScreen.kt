package it.dnd.scheda.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.data.serialization.SheetSerializer
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.PlatformBridge
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.AdaptiveMasonryColumns
import it.dnd.scheda.ui.components.CharacterPortrait
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
fun CharacterListScreen(
    characters: List<CharacterSheet>,
    bridge: PlatformBridge,
    characterCatalog: MergedCharacterCatalog = MergedCharacterCatalog(),
    distanceUnit: DistanceUnit = DistanceUnit.FEET,
    onCreateCharacter: () -> Unit,
    onOpenCharacter: (CharacterSheet) -> Unit,
    onOpenOptions: () -> Unit,
    onImportCharacter: (CharacterSheet) -> Unit,
    onDuplicateCharacter: (CharacterSheet) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalStrings.current
    var characterToDelete by remember { mutableStateOf<CharacterSheet?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
    ) {
        val isCompactPhone = maxWidth < 420.dp
        val scrollState = rememberScrollState()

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
                    .widthIn(max = 1400.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appBrandSubtitle,
                                color = AppColors.Teal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = strings.yourCharactersTitle,
                                color = AppColors.Text,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        SmallActionButton(
                            label = strings.optionsButton,
                            color = AppColors.Gold,
                            onClick = onOpenOptions,
                            height = 40.dp
                        )
                    }

                    Text(
                        text = strings.savedOnDeviceSubtitle,
                        color = AppColors.Muted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        SmallActionButton(
                            label = if (isCompactPhone) strings.newCharacterShort else strings.newCharacterFull,
                            color = AppColors.Teal,
                            onClick = onCreateCharacter,
                            modifier = Modifier.weight(1f),
                            height = 46.dp
                        )
                        SmallActionButton(
                            label = strings.importJsonButton,
                            color = AppColors.Muted,
                            onClick = {
                                bridge.importJsonFile(
                                    onLoaded = { rawJson ->
                                        val decoded = SheetSerializer.decodeSingle(rawJson)
                                        if (decoded == null) {
                                            onShowMessage(strings.invalidJsonMessage)
                                        } else {
                                            val savedPortrait = if (decoded.portraitBase64.isNotBlank()) {
                                                bridge.saveBase64Portrait(decoded.portraitBase64).orEmpty()
                                            } else {
                                                decoded.portraitUri
                                            }
                                            val imported = decoded.copy(
                                                id = UUID.randomUUID().toString(),
                                                portraitUri = savedPortrait,
                                                portraitBase64 = ""
                                            )
                                            onImportCharacter(imported)
                                            onShowMessage(strings.characterImportedMessage)
                                        }
                                    },
                                    onError = onShowMessage
                                )
                            },
                            modifier = Modifier.weight(1f),
                            height = 46.dp
                        )
                    }

                    if (characters.isEmpty()) {
                        SectionCard(title = strings.noSheetTitle, icon = "✦", accent = AppColors.Gold) {
                            Text(
                                text = strings.noSheetEmptyText,
                                color = AppColors.Muted,
                                fontSize = 15.sp
                            )
                        }
                    } else {
                        val sortedCharacters = remember(characters, strings.language) {
                            val order = CharacterRules.sortByLocaleName(
                                characters.map { it.name.trim().ifBlank { strings.defaultCharacterFallbackName } },
                                strings.locale
                            )
                            order.map { characters[it] }
                        }
                        val characterBlocks = sortedCharacters.map { character ->
                            val block: @Composable () -> Unit = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AppColors.Card, RoundedCornerShape(16.dp))
                                        .clickable { onOpenCharacter(character) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CharacterPortrait(
                                            uriOrPath = character.portraitUri,
                                            bridge = bridge,
                                            size = 54.dp
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = character.name.ifBlank { strings.defaultCharacterFallbackName },
                                                color = AppColors.Text,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val summary = buildString {
                                                if (character.race.isNotBlank()) {
                                                    append(character.race.trim()).append("  ·  ")
                                                }
                                                if (character.className.isNotBlank()) {
                                                    append(character.className.trim()).append("  ·  ")
                                                }
                                                append(strings.levelLabel(character.level))
                                            }
                                            Text(
                                                text = summary,
                                                color = AppColors.Muted,
                                                fontSize = 13.sp
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            onClick = { onDuplicateCharacter(character) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = AppColors.CardLight,
                                            border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.45f)),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .padding(horizontal = 9.dp)
                                            ) {
                                                Text(
                                                    text = strings.duplicateUpper,
                                                    color = AppColors.Teal,
                                                    fontSize = 10.sp,
                                                    lineHeight = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        SmallActionButton(
                                            label = strings.openUpper,
                                            color = AppColors.Teal,
                                            onClick = { onOpenCharacter(character) },
                                            modifier = Modifier.weight(1f),
                                            height = 40.dp
                                        )
                                        SmallActionButton(
                                            label = if (isCompactPhone) strings.exportJsonShort else strings.exportJsonFull,
                                            color = AppColors.Muted,
                                            onClick = {
                                                val b64 = if (character.portraitUri.isNotBlank()) {
                                                    bridge.encodePortraitToBase64(character.portraitUri).orEmpty()
                                                } else {
                                                    ""
                                                }
                                                val exportObj = character.copy(
                                                    portraitUri = "",
                                                    portraitBase64 = b64
                                                )
                                                val safeName = character.name.trim()
                                                    .replace(Regex("[^A-Za-z0-9_-]"), "_")
                                                    .ifBlank { "character" }
                                                bridge.exportJsonFile(
                                                    suggestedFileName = "$safeName.json",
                                                    jsonContent = SheetSerializer.encodeSingle(exportObj),
                                                    onResult = onShowMessage
                                                )
                                            },
                                            modifier = Modifier.weight(1f),
                                            height = 40.dp
                                        )
                                        SmallActionButton(
                                            label = if (isCompactPhone) strings.exportPdfShort else strings.exportPdfFull,
                                            color = AppColors.Gold,
                                            onClick = {
                                                val safeName = character.name.trim()
                                                    .replace(Regex("[^A-Za-z0-9_-]"), "_")
                                                    .ifBlank { "character" }
                                                bridge.exportPdfFile(
                                                    suggestedFileName = "$safeName.pdf",
                                                    sheet = character,
                                                    characterCatalog = characterCatalog,
                                                    distanceUnit = distanceUnit,
                                                    onResult = onShowMessage
                                                )
                                            },
                                            modifier = Modifier.weight(1f),
                                            height = 40.dp
                                        )
                                        SmallActionButton(
                                            label = "×",
                                            color = AppColors.Muted,
                                            onClick = { characterToDelete = character },
                                            modifier = Modifier.width(42.dp),
                                            height = 40.dp
                                        )
                                    }
                                }
                            }
                            block
                        }

                        AdaptiveMasonryColumns(
                            maxDesktopColumns = 3,
                            blocks = characterBlocks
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

    characterToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { characterToDelete = null },
            containerColor = AppColors.Card,
            title = { Text(strings.deleteCharacterTitle, color = AppColors.Text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = strings.deleteCharacterMessage(target.name),
                    color = AppColors.Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCharacter(target.id)
                    characterToDelete = null
                }) {
                    Text(strings.deleteUpper, color = AppColors.RedAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { characterToDelete = null }) {
                    Text(strings.cancelUpper, color = AppColors.Muted)
                }
            }
        )
    }
}
