package it.dnd.scheda.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.platform.PlatformBridge
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors

internal val CenteredButtonTextStyle = TextStyle(
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@Composable
fun SectionCard(
    title: String,
    icon: String,
    accent: Color,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionColor: Color = accent,
    onAction: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.Card, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = icon,
                fontSize = 22.sp,
                lineHeight = 22.sp,
                color = accent,
                style = CenteredButtonTextStyle,
                modifier = Modifier.width(34.dp)
            )
            Text(
                text = title,
                fontSize = 14.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                style = CenteredButtonTextStyle,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                SectionActionButton(
                    label = actionLabel,
                    color = actionColor,
                    onClick = onAction
                )
            }
        }
        HorizontalDivider(
            color = AppColors.CardLight,
            thickness = 1.dp,
            modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)
        )
        content()
    }
}

@Composable
fun SmallActionButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 44.dp
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = AppColors.CardLight,
        modifier = modifier.heightIn(min = height)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minHeight = height)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = if (enabled) color else AppColors.Muted.copy(alpha = 0.5f),
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = CenteredButtonTextStyle
            )
        }
    }
}

@Composable
fun SectionActionButton(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = AppColors.CardLight,
        modifier = Modifier.height(36.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                color = color,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = CenteredButtonTextStyle
            )
        }
    }
}

@Composable
fun StepIconButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    size: Dp = 40.dp
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = AppColors.CardLight,
        modifier = Modifier.size(size)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = label,
                color = color,
                fontSize = 15.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = CenteredButtonTextStyle
            )
        }
    }
}

@Composable
fun CharacterPortrait(
    uriOrPath: String,
    bridge: PlatformBridge,
    size: Dp = 64.dp
) {
    val strings = LocalStrings.current
    val bitmap = remember(uriOrPath) { bridge.decodePortrait(uriOrPath) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(AppColors.CardLight)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = strings.portraitContentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "✦",
                color = AppColors.Muted,
                fontSize = (size.value * 0.36f).sp,
                style = CenteredButtonTextStyle
            )
        }
    }
}

@Composable
fun ItemOptionsMenu(
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(40.dp)
        ) {
            Text(
                text = "⋮",
                color = AppColors.Teal,
                fontSize = 18.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                style = CenteredButtonTextStyle
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = AppColors.Card
        ) {
            DropdownMenuItem(
                text = { Text(strings.edit, color = AppColors.Text) },
                onClick = {
                    expanded = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(strings.delete, color = AppColors.RedAccent) },
                onClick = {
                    expanded = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
fun AdaptiveMasonryColumns(
    blocks: List<@Composable () -> Unit>,
    maxDesktopColumns: Int = 2,
    spacing: Dp = 14.dp
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columnCount = when {
            maxWidth >= 1380.dp -> maxDesktopColumns.coerceIn(1, 3)
            maxWidth >= 900.dp -> minOf(2, maxDesktopColumns)
            else -> 1
        }

        if (columnCount == 1) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                blocks.forEach { block -> block() }
            }
        } else {
            val buckets = List(columnCount) { mutableListOf<@Composable () -> Unit>() }
            blocks.forEachIndexed { index, block ->
                buckets[index % columnCount].add(block)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                buckets.forEach { colBlocks ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing),
                        modifier = Modifier.weight(1f)
                    ) {
                        colBlocks.forEach { block -> block() }
                    }
                }
            }
        }
    }
}
