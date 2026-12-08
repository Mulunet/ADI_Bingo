package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.BingoGameType
import com.example.data.model.CardSortCriteria
import com.example.data.model.DaubColorOption
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameSettingsDialog(
    gridColumns: Int,
    autoDaub: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    hideUnregisteredCards: Boolean = false,
    selectedDaubColor: DaubColorOption,
    sortCriteria: List<CardSortCriteria>,
    onSelectGridColumns: (Int) -> Unit,
    onToggleAutoDaub: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleHideUnregistered: () -> Unit = {},
    onSelectDaubColor: (DaubColorOption) -> Unit,
    onResetMarked: () -> Unit,
    onOpenSortSheet: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1A1638),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .testTag("game_settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF555CE1),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = Color.White)
                        }
                    }
                    Text(
                        text = strings.gameSettingsTitle,
                        fontFamily = RobotoSlabFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamText,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = CreamText)
                    }
                }

                // Reset / Clear Marked Numbers CTA (from Ethiopian Game Settings)
                Surface(
                    onClick = onResetMarked,
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF3E2233),
                    border = BorderStroke(1.dp, Color(0xFFFF6B6B).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_marked_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFF5252),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.resetMarkedLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = CreamText
                        )
                    }
                }

                // Board Columns (1 | 2 | 3 | 4) + Sort Cards Link
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.GridView, contentDescription = null, tint = Color(0xFF6EC6FF), modifier = Modifier.size(18.dp))
                            Text(
                                text = strings.boardColumnsLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = CreamText
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 2, 3, 4).forEach { cols ->
                                val selected = gridColumns == cols
                                Surface(
                                    onClick = { onSelectGridColumns(cols) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) Color(0xFF282B54) else Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color(0xFF8AA8FF) else Color.White.copy(alpha = 0.14f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("settings_cols_$cols")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$cols",
                                            fontFamily = RobotoSlabFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) Color(0xFF8AA8FF) else CreamText
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenSortSheet)
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = null,
                                    tint = CreamText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.sortCardsLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = CreamText
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF2C315E)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val codeLabel = if (sortCriteria.isEmpty()) {
                                        "#"
                                    } else {
                                        sortCriteria.joinToString("·") { it.code }
                                    }
                                    Text(
                                        text = codeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF8AA8FF),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color(0xFF8AA8FF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // While playing switches (Auto-Mark, Sound, Haptics)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.whilePlayingLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldCoin
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF8AA8FF))
                                Column {
                                    Text(strings.autoDaub, color = CreamText, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = strings.autoMarkDesc,
                                        color = CreamText.copy(alpha = 0.7f),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Switch(checked = autoDaub, onCheckedChange = { onToggleAutoDaub() })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = GoldCoin)
                                Text(strings.sound, color = CreamText, style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(checked = soundEnabled, onCheckedChange = { onToggleSound() })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Vibration, contentDescription = null, tint = GoldCoin)
                                Text(strings.haptics, color = CreamText, style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(checked = hapticsEnabled, onCheckedChange = { onToggleHaptics() })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = Color(0xFF8AA8FF)
                                )
                                Text(
                                    text = strings.hideUnregisteredLabel,
                                    color = CreamText,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Switch(
                                checked = hideUnregisteredCards,
                                onCheckedChange = { onToggleHideUnregistered() },
                                modifier = Modifier.testTag("settings_hide_unregistered_switch")
                            )
                        }
                    }
                }

                // Selection Color Swatches (7 colors + live ball preview)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, tint = Color(0xFF4DD0E1))
                                Text(
                                    text = strings.selectionColorLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CreamText
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(7, 23, 61).forEach { sample ->
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(selectedDaubColor.primaryColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = sample.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DaubColorOption.entries.forEach { option ->
                                val isSelected = option == selectedDaubColor
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(option.primaryColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectDaubColor(option) }
                                        .testTag("daub_color_${option.key.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = option.key,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8AA8FF)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = strings.close,
                        color = DeepRoyalViolet,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SortCardsDialog(
    selectedCriteria: List<CardSortCriteria>,
    nonOverlapping: Boolean = false,
    onToggleCriterion: (CardSortCriteria) -> Unit,
    onToggleNonOverlapping: () -> Unit = {},
    onSelectClosestToBingoPreset: () -> Unit = {},
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1A1638),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .testTag("sort_cards_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF8AA8FF),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Sort,
                                contentDescription = null,
                                tint = DeepRoyalViolet
                            )
                        }
                    }
                    Text(
                        text = strings.sortByTitle,
                        fontFamily = RobotoSlabFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamText
                    )
                }

                Text(
                    text = strings.sortPrioritySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamText.copy(alpha = 0.72f)
                )

                // One-tap Closest to Bingo preset + Non-overlapping shape toggle
                Surface(
                    onClick = onSelectClosestToBingoPreset,
                    shape = RoundedCornerShape(14.dp),
                    color = GoldCoin.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sort_closest_to_bingo_preset")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = GoldCoin,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.closestToBingoLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = GoldCoin
                            )
                        }
                        Text(
                            text = "MC • L",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CreamText.copy(alpha = 0.85f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.nonOverlappingLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamText,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = nonOverlapping,
                            onCheckedChange = { onToggleNonOverlapping() },
                            modifier = Modifier.testTag("sort_non_overlapping_switch")
                        )
                    }
                }

                if (selectedCriteria.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectedCriteria.forEachIndexed { idx, criterion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleCriterion(criterion) }
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF8AA8FF),
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    color = DeepRoyalViolet,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                        Text(
                                            text = strings.sortCriterionLabel(criterion),
                                            color = CreamText,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = null,
                                        tint = CreamText.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onClearAll) {
                                    Text(strings.clearLabel, color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val groups = listOf(
                        strings.linesAndHousesSection to listOf(
                            CardSortCriteria.LINES,
                            CardSortCriteria.HALF_HOUSE,
                            CardSortCriteria.FULL_HOUSE,
                            CardSortCriteria.MOST_CALLED
                        ),
                        strings.otherPatternsSection to listOf(
                            CardSortCriteria.DIAGONAL,
                            CardSortCriteria.CORNER_BALLS,
                            CardSortCriteria.BIG_O,
                            CardSortCriteria.SMALL_X,
                            CardSortCriteria.SMALL_T,
                            CardSortCriteria.SMALL_CROSS
                        ),
                        strings.bigLettersSection to listOf(
                            CardSortCriteria.BIG_T,
                            CardSortCriteria.BIG_Z,
                            CardSortCriteria.BIG_H,
                            CardSortCriteria.BIG_L,
                            CardSortCriteria.BIG_U
                        )
                    )

                    groups.forEach { (sectionTitle, items) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = sectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldCoin,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            items.forEach { item ->
                                val orderIndex = selectedCriteria.indexOf(item)
                                val isChecked = orderIndex >= 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleCriterion(item) }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(
                                                    if (isChecked) Color(0xFF8AA8FF) else Color.Transparent
                                                )
                                                .border(
                                                    width = 1.5.dp,
                                                    color = if (isChecked) Color(0xFF8AA8FF) else CreamText.copy(alpha = 0.45f),
                                                    shape = RoundedCornerShape(7.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isChecked) {
                                                Text(
                                                    text = "${orderIndex + 1}",
                                                    color = DeepRoyalViolet,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                        Text(
                                            text = strings.sortCriterionLabel(item),
                                            color = CreamText,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Text(
                                        text = item.code,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CreamText.copy(alpha = 0.65f),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8AA8FF)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = strings.doneLabel,
                        color = DeepRoyalViolet,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun GameRulesDialog(
    activeGameType: BingoGameType,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedPattern by remember(activeGameType) { mutableStateOf(activeGameType) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF151936),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .testTag("game_rules_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.gameRulesTitle,
                        fontFamily = RobotoSlabFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamText
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = CreamText)
                    }
                }

                // Inline አማ | ትግ | EN toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.09f)
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                AppLanguage.AMHARIC to "አማ",
                                AppLanguage.TIGRINYA to "ትግ",
                                AppLanguage.ENGLISH to "EN"
                            ).forEach { (lang, shortLabel) ->
                                val selected = currentLanguage == lang
                                Surface(
                                    onClick = { onSelectLanguage(lang) },
                                    shape = CircleShape,
                                    color = if (selected) Color(0xFF00C2D1) else Color.Transparent
                                ) {
                                    Text(
                                        text = shortLabel,
                                        color = if (selected) DeepRoyalViolet else CreamText,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Horizontal pattern selector pills across all 7 BingoGameTypes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BingoGameType.entries.forEach { pattern ->
                        val selected = selectedPattern == pattern
                        Surface(
                            onClick = { selectedPattern = pattern },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) pattern.accentColor else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color.White else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("rules_pattern_${pattern.wireValue.lowercase()}")
                        ) {
                            Text(
                                text = strings.gameTypeName(pattern),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Selected pattern preview card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = selectedPattern.accentColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, selectedPattern.accentColor.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WinPatternsPreview(gameType = selectedPattern, compact = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.gameTypeName(selectedPattern),
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldCoin,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.minStakeNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamText.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Visual CORRECT (Green) vs WRONG (Red) 5x5 pattern examples
                WinPatternCorrectWrongComparison(gameType = selectedPattern)

                RuleRow(number = 1, text = strings.gameTypeRule(selectedPattern))
                RuleRow(number = 2, text = strings.falseBingoRule)
                RuleRow(number = 3, text = strings.perfectBingoRule)
                RuleRow(number = 4, text = strings.houseSplitRule)

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C2D1)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = strings.gotIt,
                        color = DeepRoyalViolet,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleRow(number: Int, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF00C2D1).copy(alpha = 0.25f),
            border = BorderStroke(1.dp, Color(0xFF00C2D1)),
            modifier = Modifier.size(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$number",
                    color = Color(0xFF7BE9F2),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        Text(
            text = text,
            color = CreamText.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}
