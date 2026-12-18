package it.dnd.scheda.ui.tabs.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.NoteItem
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.sortedIndicesWhere
import it.dnd.scheda.platform.DesktopHorizontalScrollbar
import it.dnd.scheda.platform.touchHorizontalScroll
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.CompactSearchBar
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.ItemOptionsMenu
import it.dnd.scheda.ui.components.SectionCard
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
fun NotesTabContent(
    sheet: CharacterSheet,
    onUpdateSheet: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val currentSheet by rememberUpdatedState(sheet)
    val currentOnUpdateSheet by rememberUpdatedState(onUpdateSheet)

    var selectedCategory by remember(sheet.id) { mutableStateOf("") }
    var searchQuery by remember(sheet.id) { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<Pair<Int, NoteItem>?>(null) }
    var inspectNote by remember { mutableStateOf<NoteItem?>(null) }

    val availableCategories = remember(sheet.notes, strings.language) {
        val custom = sheet.notes
            .map { it.category.trim() }
            .filter { it.isNotBlank() && it !in DnDConstants.DEFAULT_NOTE_CATEGORIES }
            .distinct()
        val sortedCustom = CharacterRules.sortStringsByLocale(custom, strings.locale)
        DnDConstants.DEFAULT_NOTE_CATEGORIES + sortedCustom
    }

    val activeCategory = remember(availableCategories, selectedCategory) {
        if (selectedCategory in availableCategories) {
            selectedCategory
        } else {
            availableCategories.firstOrNull() ?: "General"
        }
    }

    val activeAccent = if (availableCategories.indexOf(activeCategory) == 0) {
        AppColors.Gold
    } else {
        AppColors.Teal
    }

    val trimmedQuery = searchQuery.trim().lowercase(strings.locale)

    val sortedIndices = remember(sheet.notes, activeCategory, trimmedQuery, strings.language) {
        sheet.notes.sortedIndicesWhere({ it.title }, strings.locale) { note ->
            val catKey = note.category.trim().ifBlank { "General" }
            if (trimmedQuery.isNotEmpty()) {
                note.title.lowercase(strings.locale).contains(trimmedQuery) ||
                    note.description.lowercase(strings.locale).contains(trimmedQuery) ||
                    strings.noteCategoryName(catKey).lowercase(strings.locale).contains(trimmedQuery)
            } else {
                catKey == activeCategory
            }
        }
    }

    fun deleteNote(index: Int, note: NoteItem) {
        val list = currentSheet.notes.toMutableList()
        val targetIdx = if (note.id.isNotBlank()) {
            list.indexOfFirst { it.id == note.id }
        } else {
            index
        }
        if (targetIdx in list.indices) {
            list.removeAt(targetIdx)
            currentOnUpdateSheet(currentSheet.copy(notes = list))
        }
    }

    fun saveNote(index: Int, saved: NoteItem) {
        val cleanCategory = saved.category.trim().ifBlank { "General" }
        val normalized = saved.copy(
            id = saved.id.ifBlank { UUID.randomUUID().toString() },
            title = saved.title.trim().ifBlank { strings.defaultNoteTitle },
            category = cleanCategory,
            description = saved.description.trim()
        )
        val list = currentSheet.notes.toMutableList()
        if (index < 0) {
            list.add(normalized)
        } else {
            val targetIdx = if (normalized.id.isNotBlank()) {
                list.indexOfFirst { it.id == normalized.id }.takeIf { it >= 0 } ?: index
            } else {
                index
            }
            if (targetIdx in list.indices) {
                list[targetIdx] = normalized
            }
        }
        selectedCategory = cleanCategory
        currentOnUpdateSheet(currentSheet.copy(notes = list))
    }

    SectionCard(
        title = strings.campaignNotesTitle,
        icon = "✎",
        accent = activeAccent
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            val useScroll = availableCategories.size > 4 && maxWidth < (availableCategories.size * 120).dp

            if (useScroll) {
                val categoryScrollState = rememberScrollState()
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchHorizontalScroll(categoryScrollState)
                    ) {
                        availableCategories.forEachIndexed { idx, categoryKey ->
                            val isSelected = categoryKey == activeCategory
                            val btnAccent = if (idx == 0) AppColors.Gold else AppColors.Teal
                            NoteCategoryTabButton(
                                label = strings.noteCategoryName(categoryKey),
                                isSelected = isSelected,
                                accent = btnAccent,
                                onClick = { selectedCategory = categoryKey },
                                modifier = Modifier
                                    .widthIn(min = 104.dp)
                                    .height(38.dp)
                            )
                        }
                    }
                    DesktopHorizontalScrollbar(
                        scrollState = categoryScrollState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableCategories.forEachIndexed { idx, categoryKey ->
                        val isSelected = categoryKey == activeCategory
                        val btnAccent = if (idx == 0) AppColors.Gold else AppColors.Teal
                        NoteCategoryTabButton(
                            label = strings.noteCategoryName(categoryKey),
                            isSelected = isSelected,
                            accent = btnAccent,
                            onClick = { selectedCategory = categoryKey },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        )
                    }
                }
            }
        }

        val activeCategoryLabel = strings.noteCategoryName(activeCategory)

        if (sheet.notes.isNotEmpty()) {
            CompactSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = strings.searchNotesPlaceholder,
                accent = activeAccent,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        if (sortedIndices.isEmpty()) {
            Text(
                text = if (trimmedQuery.isNotEmpty()) {
                    strings.noSearchMatches
                } else {
                    strings.emptyNotesCategory(activeCategoryLabel.lowercase(strings.locale))
                },
                color = AppColors.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                val columns = when {
                    maxWidth >= 980.dp -> 3
                    maxWidth >= 560.dp -> 2
                    else -> 1
                }
                val rows = sortedIndices.chunked(columns)

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rows.forEach { rowIndices ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            rowIndices.forEach { idx ->
                                val note = sheet.notes[idx]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    key(note.id.ifBlank { "note_$idx" }) {
                                        NoteCardItem(
                                            note = note,
                                            categoryBadge = if (trimmedQuery.isNotEmpty()) {
                                                strings.noteCategoryName(note.category.ifBlank { "General" })
                                            } else {
                                                null
                                            },
                                            modifier = Modifier.fillMaxHeight(),
                                            onEdit = { editingNote = idx to note },
                                            onDelete = { deleteNote(idx, note) },
                                            onInspect = { inspectNote = note }
                                        )
                                    }
                                }
                            }
                            repeat(columns - rowIndices.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        SmallActionButton(
            label = strings.addCategoryUpper(activeCategoryLabel.uppercase(strings.locale)),
            color = activeAccent,
            onClick = { editingNote = -1 to NoteItem(title = strings.defaultNoteTitle, category = activeCategory) },
            modifier = Modifier.fillMaxWidth(),
            height = 42.dp
        )
    }

    editingNote?.let { (index, note) ->
        NoteFormDialog(
            initialNote = note,
            existingCategories = availableCategories,
            isNew = index < 0,
            onDismiss = { editingNote = null },
            onSave = { saved ->
                saveNote(index, saved)
                editingNote = null
            }
        )
    }

    inspectNote?.let { note ->
        DetailsOverlayDialog(
            title = note.title,
            subtitle = strings.noteCategoryName(note.category),
            metadata = emptyList(),
            description = note.description,
            onDismiss = { inspectNote = null }
        )
    }
}

@Composable
private fun NoteCategoryTabButton(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) AppColors.CardEquipped else AppColors.CardLight,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accent else Color.Transparent
        ),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = label.uppercase(strings.locale),
                color = if (isSelected) accent else AppColors.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NoteCardItem(
    note: NoteItem,
    categoryBadge: String? = null,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInspect: () -> Unit
) {
    val strings = LocalStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppColors.CardLight,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.title,
                    color = AppColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                ItemOptionsMenu(onEdit = onEdit, onDelete = onDelete)
            }

            if (!categoryBadge.isNullOrBlank()) {
                Text(
                    text = categoryBadge.uppercase(strings.locale),
                    color = AppColors.Gold,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                )
            }

            if (note.description.isNotBlank()) {
                Text(
                    text = strings.description,
                    color = AppColors.Teal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clickable(onClick = onInspect)
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun NoteFormDialog(
    initialNote: NoteItem,
    existingCategories: List<String>,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (NoteItem) -> Unit
) {
    val strings = LocalStrings.current
    val dropdownLabels = remember(existingCategories, strings.language) {
        existingCategories.map { strings.noteCategoryName(it) } + strings.newCategoryOption
    }

    val initialCatClean = initialNote.category.trim().ifBlank { "General" }
    val initialDropdownIdx = remember(initialCatClean, existingCategories) {
        val found = existingCategories.indexOf(initialCatClean)
        if (found >= 0) found else existingCategories.size
    }

    var title by remember { mutableStateOf(initialNote.title) }
    var selectedCategoryIdx by remember { mutableIntStateOf(initialDropdownIdx) }
    var customCategoryName by remember {
        mutableStateOf(if (initialDropdownIdx == existingCategories.size) initialCatClean else "")
    }
    var description by remember { mutableStateOf(initialNote.description) }

    val isCustomCategory = selectedCategoryIdx == existingCategories.size

    FormDialog(
        title = if (isNew) strings.newNoteTitle else strings.editNoteTitle,
        onDismiss = onDismiss,
        onSave = {
            val resolvedCategory = if (isCustomCategory) {
                customCategoryName.trim().ifBlank { "General" }
            } else {
                existingCategories[selectedCategoryIdx]
            }
            onSave(
                initialNote.copy(
                    id = initialNote.id.ifBlank { UUID.randomUUID().toString() },
                    title = title.trim().ifBlank { strings.defaultNoteTitle },
                    category = resolvedCategory,
                    description = description.trim()
                )
            )
        }
    ) {
        AppTextField(strings.title, title, { title = it })
        DropdownSelector(
            label = strings.category,
            options = dropdownLabels,
            selectedIndex = selectedCategoryIdx,
            onSelect = { selectedCategoryIdx = it }
        )
        if (isCustomCategory) {
            AppTextField(strings.newCategoryNameLabel, customCategoryName, { customCategoryName = it })
        }
        AppTextField(
            label = strings.description,
            value = description,
            onValueChange = { description = it },
            singleLine = false,
            minLines = 4
        )
    }
}
