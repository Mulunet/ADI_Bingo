package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserProfile
import com.example.ui.components.LanguageToggleChip
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.ColBColor
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.viewmodel.BackOfficeDialogState
import com.example.ui.viewmodel.BackOfficeUiState
import com.example.ui.viewmodel.BackOfficeViewModel
import com.example.ui.viewmodel.SortField

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackOfficeScreen(
    viewModel: BackOfficeViewModel,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current

    BackHandler {
        onBackToLobby()
    }

    Scaffold(
        containerColor = Color(0xFFF3F0F8),
        topBar = {
            Surface(color = RoyalPurple, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBackToLobby,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("back_office_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backToLobby,
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = strings.backOfficeAdmin,
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val count = (uiState as? BackOfficeUiState.Success)?.totalCount ?: 0
                            Text(
                                text = "$count ${strings.registeredPlayersCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CreamText.copy(alpha = 0.85f)
                            )
                        }
                    }

                    LanguageToggleChip(
                        currentLanguage = currentLanguage,
                        onToggle = onToggleLanguage
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            when (val state = uiState) {
                BackOfficeUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RoyalPurple)
                    }
                }

                is BackOfficeUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ErrorRed
                        )
                    }
                }

                is BackOfficeUiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = { Text(strings.searchPlaceholder) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchChange("") }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("back_office_search_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SortField.entries.forEach { field ->
                                val isSelected = state.sortField == field
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.onSortClick(field) },
                                    label = {
                                        Text(
                                            when (field) {
                                                SortField.EMAIL -> strings.sortEmail
                                                SortField.NAME -> strings.sortName
                                                SortField.BALANCE -> strings.sortBalance
                                                SortField.WINS -> strings.sortWins
                                            }
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = if (state.descending) {
                                                    Icons.Filled.ArrowUpward
                                                } else {
                                                    Icons.Filled.ArrowDownward
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalPurple.copy(alpha = 0.16f),
                                        selectedLabelColor = DeepRoyalViolet
                                    ),
                                    modifier = Modifier.testTag("sort_chip_${field.name.lowercase()}")
                                )
                            }
                        }

                        if (state.players.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.noPlayersFound,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                items(state.players, key = { it.userId }) { player ->
                                    PlayerRecordCard(
                                        player = player,
                                        onInfo = { viewModel.openInfoDialog(player) },
                                        onEdit = { viewModel.openEditDialog(player) },
                                        onDelete = { viewModel.openDeleteDialog(player) }
                                    )
                                }
                            }
                        }
                    }

                    when (val dialog = state.dialog) {
                        BackOfficeDialogState.None -> Unit
                        is BackOfficeDialogState.ViewInfo -> {
                            AlertDialog(
                                onDismissRequest = viewModel::dismissDialog,
                                title = { Text(strings.playerInfoTitle) },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        InfoLine(strings.nameLabel, dialog.player.name)
                                        if (!dialog.player.email.isNullOrBlank()) {
                                            InfoLine(strings.emailLabel, dialog.player.email)
                                        }
                                        if (!dialog.player.phone.isNullOrBlank()) {
                                            InfoLine(strings.phoneLabel, dialog.player.phone)
                                        }
                                        InfoLine(strings.balanceLabel, "${dialog.player.balance} ${strings.coinsUnit}")
                                        InfoLine(strings.winsLabel, "${dialog.player.wins}")
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = viewModel::dismissDialog) {
                                        Text(strings.ok)
                                    }
                                }
                            )
                        }
                        is BackOfficeDialogState.EditPlayer -> {
                            EditPlayerDialog(
                                player = dialog.player,
                                onDismiss = viewModel::dismissDialog,
                                onConfirm = { name, balance, wins ->
                                    viewModel.updatePlayer(dialog.player.userId, name, balance, wins)
                                }
                            )
                        }
                        is BackOfficeDialogState.ConfirmDelete -> {
                            AlertDialog(
                                onDismissRequest = viewModel::dismissDialog,
                                title = { Text(strings.deleteConfirmTitle) },
                                text = { Text("${strings.deleteConfirmBody}: \"${dialog.player.name}\"?") },
                                confirmButton = {
                                    Button(
                                        onClick = { viewModel.deletePlayer(dialog.player.userId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                        modifier = Modifier.testTag("confirm_delete_button")
                                    ) {
                                        Text(strings.delete, color = Color.White)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = viewModel::dismissDialog) {
                                        Text(strings.cancel)
                                    }
                                }
                            )
                        }
                    }

                    if (state.errorMessage != null) {
                        AlertDialog(
                            onDismissRequest = viewModel::dismissError,
                            title = { Text(strings.errorTitle) },
                            text = { Text(state.errorMessage) },
                            confirmButton = {
                                TextButton(onClick = viewModel::dismissError) {
                                    Text(strings.ok)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerRecordCard(
    player: UserProfile,
    onInfo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_row_${player.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepRoyalViolet,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val contact = player.email ?: player.phone ?: player.userId
                Text(
                    text = contact,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = strings.balanceLabel,
                            tint = BingoAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${player.balance}",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepRoyalViolet
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = strings.winsLabel,
                            tint = RoyalPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${player.wins} ${strings.winsLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalPurple
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onInfo,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = strings.playerInfoTitle, tint = ColBColor)
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = strings.editPlayerTitle, tint = DeepRoyalViolet)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = ErrorRed)
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = DeepRoyalViolet,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EditPlayerDialog(
    player: UserProfile,
    onDismiss: () -> Unit,
    onConfirm: (name: String, balance: String, wins: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(player.name) }
    var balance by remember { mutableStateOf(player.balance.toString()) }
    var wins by remember { mutableStateOf(player.wins.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editPlayerTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.nameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = balance,
                        onValueChange = { balance = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.balanceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_balance_input")
                    )
                    OutlinedTextField(
                        value = wins,
                        onValueChange = { wins = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.winsLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_wins_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, balance, wins) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                modifier = Modifier.testTag("dialog_confirm_button")
            ) {
                Text(strings.save, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
