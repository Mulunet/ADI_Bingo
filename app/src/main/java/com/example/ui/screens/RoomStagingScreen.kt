package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BingoGameType
import com.example.data.model.RoomStatus
import com.example.ui.components.DarkSkeletonView
import com.example.ui.components.GameRulesDialog
import com.example.ui.components.WinPatternsPreview
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.VibrantPurple
import com.example.ui.viewmodel.RoomStagingUiState
import com.example.ui.viewmodel.RoomStagingViewModel
import kotlinx.coroutines.launch

@Composable
fun RoomStagingScreen(
    viewModel: RoomStagingViewModel,
    currentUserId: String,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onMatchStarted: (roomCode: String, cardCount: Int, gameType: BingoGameType, stakePerCard: Int) -> Unit,
    onLeaveRoom: () -> Unit
) {
    val state by viewModel.roomState.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val isStarting by viewModel.isStarting.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showRulesDialog by remember { mutableStateOf(false) }

    BackHandler {
        viewModel.leaveOrCancelRoom(onLeaveRoom)
    }

    val readyRoom = (state as? RoomStagingUiState.Ready)?.room
    LaunchedEffect(readyRoom?.status) {
        val status = readyRoom?.parsedStatus()
        if (readyRoom != null && (status == RoomStatus.COUNTDOWN || status == RoomStatus.PLAYING)) {
            onMatchStarted(
                viewModel.roomCode,
                viewModel.cardCount,
                readyRoom.parsedGameType(),
                readyRoom.cardPrice.toInt()
            )
        }
    }

    Scaffold(
        containerColor = DeepRoyalViolet,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = DeepRoyalViolet, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.leaveOrCancelRoom(onLeaveRoom) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("leave_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.leaveRoom,
                            tint = CreamText
                        )
                    }
                    Text(
                        text = strings.roomStagingTitle,
                        fontFamily = RobotoSlabFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = CreamText,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showRulesDialog = true },
                        border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = strings.rulesButton,
                            tint = GoldCoin,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.rulesButton, color = GoldCoin, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        bottomBar = {
            if (readyRoom != null) {
                Surface(color = DeepRoyalViolet, tonalElevation = 8.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (readyRoom.hostId == currentUserId) {
                            Button(
                                onClick = viewModel::startMatch,
                                enabled = !isStarting && readyRoom.parsedStatus() == RoomStatus.WAITING,
                                colors = ButtonDefaults.buttonColors(containerColor = BingoAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("start_multiplayer_match_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.startMatch,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = GoldCoin,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = strings.waitingForHost,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CreamText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(VibrantPurple, RoyalPurple, DeepRoyalViolet)
                    )
                )
                .padding(innerPadding)
        ) {
            when (val current = state) {
                RoomStagingUiState.Loading -> {
                    DarkSkeletonView()
                }

                is RoomStagingUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CreamText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(onClick = onLeaveRoom) {
                            Text(strings.backToLobby, color = GoldCoin)
                        }
                    }
                }

                is RoomStagingUiState.Ready -> {
                    val room = current.room
                    val roomGameType = room.parsedGameType()
                    val roster = room.rosterEntries()

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.5.dp, GoldCoin.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = roomGameType.accentColor
                                    ) {
                                        Text(
                                            text = "${strings.gameTypeName(roomGameType)} • ${room.cardPrice} ${strings.etbUnit}/${strings.cardSingular}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }

                                    Text(
                                        text = strings.shareCodeHint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CreamText.copy(alpha = 0.85f),
                                        textAlign = TextAlign.Center
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = room.roomCode,
                                            fontFamily = RobotoSlabFontFamily,
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 4.sp,
                                            color = GoldCoin,
                                            modifier = Modifier.testTag("staging_room_code")
                                        )
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Room Code", room.roomCode))
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Copied ${room.roomCode}")
                                                }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("copy_room_code_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "Copy room code",
                                                tint = CreamText
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = BingoAmber
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.MonetizationOn,
                                                    contentDescription = strings.potLabel,
                                                    tint = GoldCoin,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "${strings.potLabel}: ${room.potAmount} ${strings.etbUnit}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.testTag("staging_pot_text")
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White.copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Groups,
                                                    contentDescription = strings.playersLabel,
                                                    tint = CreamText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "${room.playerCount}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = CreamText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            WinPatternsPreview(gameType = roomGameType)
                        }

                        item {
                            Text(
                                text = "${strings.playersLabel} (${roster.size})",
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamText
                            )
                        }

                        items(roster, key = { it.uid }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = GoldCoin.copy(alpha = 0.2f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Person,
                                                    contentDescription = null,
                                                    tint = GoldCoin,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = entry.name + if (entry.uid == room.hostId) " (${strings.hostLabel})" else "",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = CreamText
                                            )
                                            Text(
                                                text = "${entry.cardCount} ${if (entry.cardCount == 1) strings.cardSingular else strings.cardPlural}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CreamText.copy(alpha = 0.75f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRulesDialog && readyRoom != null) {
        GameRulesDialog(
            activeGameType = readyRoom.parsedGameType(),
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showRulesDialog = false }
        )
    }

    if (actionError != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissError,
            title = { Text(strings.errorTitle) },
            text = { Text(actionError.orEmpty()) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissError) {
                    Text(strings.ok)
                }
            }
        )
    }
}
