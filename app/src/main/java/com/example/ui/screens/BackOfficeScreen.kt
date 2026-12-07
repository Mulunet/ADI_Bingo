package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.PlayerEntity
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.ColBColor
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.viewmodel.BackOfficeDialogState
import com.example.ui.viewmodel.BackOfficeViewModel
import com.example.ui.viewmodel.SortField

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackOfficeScreen(
    viewModel: BackOfficeViewModel,
    onLoggedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Color(0xFFF3F0F8),
        topBar = {
            Surface(color = RoyalPurple, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.back_office_title),
                            fontFamily = RobotoSlabFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.totalCount} registered players",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamText.copy(alpha = 0.85f)
                        )
                    }

                    TextButton(
                        onClick = { viewModel.logout(onLoggedOut) },
                        modifier = Modifier.testTag("back_office_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout Admin",
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Logout", color = Color.White)
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openAddDialog,
                containerColor = RoyalPurple,
                contentColor = Color.White,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("back_office_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_player))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                placeholder = {
                    Text(
                        if (state.totalCount == 1) "Search 1 record..." else "Search ${state.totalCount} records..."
                    )
                },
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

            // Sort chips mirroring Table.js sortable headers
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
                                text = when (field) {
                                    SortField.EMAIL -> "Email"
                                    SortField.NAME -> "Name"
                                    SortField.BALANCE -> "Balance"
                                    SortField.WINS -> "Wins"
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
                                    contentDescription = if (state.descending) "Descending" else "Ascending",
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
                        text = if (state.searchQuery.isBlank()) {
                            "No players registered yet. Tap + to add a player."
                        } else {
                            "No players match \"${state.searchQuery}\"."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(state.players, key = { it.email }) { player ->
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
    }

    when (val dialog = state.dialog) {
        BackOfficeDialogState.None -> Unit
        BackOfficeDialogState.AddPlayer -> {
            AddEditPlayerDialog(
                title = "Add New Player",
                confirmLabel = "Add",
                initialPlayer = null,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { name, email, password, balance, wins ->
                    viewModel.addPlayer(name, email, password, balance, wins)
                }
            )
        }
        is BackOfficeDialogState.ViewInfo -> {
            PlayerInfoDialog(
                player = dialog.player,
                onDismiss = viewModel::dismissDialog
            )
        }
        is BackOfficeDialogState.EditPlayer -> {
            AddEditPlayerDialog(
                title = "Edit Player Data",
                confirmLabel = "Save",
                initialPlayer = dialog.player,
                onDismiss = viewModel::dismissDialog,
                onConfirm = { name, email, password, balance, wins ->
                    viewModel.updatePlayer(email, name, balance, wins, password)
                }
            )
        }
        is BackOfficeDialogState.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                title = { Text("Confirm") },
                text = { Text("Are you sure you want to delete \"${dialog.player.name}\"?") },
                confirmButton = {
                    Button(
                        onClick = { viewModel.deletePlayer(dialog.player.email) },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        modifier = Modifier.testTag("confirm_delete_button")
                    ) {
                        Text("Delete", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDialog) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    if (state.errorMessage != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            title = { Text("Error") },
            text = { Text(state.errorMessage.orEmpty()) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissError) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun PlayerRecordCard(
    player: PlayerEntity,
    onInfo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_row_${player.email}")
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
                Text(
                    text = player.email,
                    style = MaterialTheme.typography.bodyMedium,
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
                            contentDescription = "Balance",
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
                            contentDescription = "Wins",
                            tint = RoyalPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${player.wins} wins",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalPurple
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onInfo,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("info_player_${player.email}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "View player info",
                        tint = ColBColor
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("edit_player_${player.email}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit player",
                        tint = DeepRoyalViolet
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_player_${player.email}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete player",
                        tint = ErrorRed
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerInfoDialog(
    player: PlayerEntity,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Player Info") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoLine(label = "Email", value = player.email)
                InfoLine(label = "Name", value = player.name)
                InfoLine(label = "Balance", value = "${player.balance} coins")
                InfoLine(label = "Wins", value = "${player.wins}")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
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
private fun AddEditPlayerDialog(
    title: String,
    confirmLabel: String,
    initialPlayer: PlayerEntity?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, email: String, password: String, balance: String, wins: String) -> Unit
) {
    var name by remember { mutableStateOf(initialPlayer?.name ?: "") }
    var email by remember { mutableStateOf(initialPlayer?.email ?: "") }
    var password by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf(initialPlayer?.balance?.toString() ?: "50") }
    var wins by remember { mutableStateOf(initialPlayer?.wins?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    enabled = initialPlayer == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_email_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_name_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = {
                        Text(if (initialPlayer == null) "Password" else "New Password (optional)")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_password_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = balance,
                        onValueChange = { balance = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Balance") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_balance_input")
                    )
                    OutlinedTextField(
                        value = wins,
                        onValueChange = { wins = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Wins") },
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
                onClick = { onConfirm(name, email, password, balance, wins) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                modifier = Modifier.testTag("dialog_confirm_button")
            ) {
                Text(confirmLabel, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
