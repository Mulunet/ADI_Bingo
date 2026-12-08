package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RoundRecord
import com.example.data.model.UserProfile
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import java.text.SimpleDateFormat
import java.util.Locale

private enum class SideDrawerPage {
    MENU,
    GAME_HISTORY
}

@Composable
fun RightSideAccountDrawer(
    visible: Boolean,
    profile: UserProfile?,
    recentRounds: List<RoundRecord>,
    currentLanguage: AppLanguage,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    autoDaubEnabled: Boolean,
    showAutoDaubToggle: Boolean = true,
    showAdminOption: Boolean = false,
    onDismiss: () -> Unit,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onTransactions: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleAutoDaub: () -> Unit,
    onOpenRules: () -> Unit,
    onReturnToLobby: (() -> Unit)? = null,
    onOpenBackOffice: (() -> Unit)? = null,
    onLogout: () -> Unit
) {
    var activePage by remember(visible) { mutableStateOf(SideDrawerPage.MENU) }

    BackHandler(enabled = visible) {
        if (activePage == SideDrawerPage.GAME_HISTORY) {
            activePage = SideDrawerPage.MENU
        } else {
            onDismiss()
        }
    }

    val drawerFlipAngle by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = tween(durationMillis = 260),
        label = "drawer_hinge_flip"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260)
                ) + fadeIn(tween(220)),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(200)
                ) + fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                    color = Color(0xFF0E1324),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.85f)
                        .widthIn(max = 340.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(1f, 0.5f)
                            rotationY = drawerFlipAngle
                            cameraDistance = 12f * density
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("right_side_drawer")
                ) {
                    AnimatedContent(
                        targetState = activePage,
                        transitionSpec = {
                            (slideInHorizontally(initialOffsetX = { it / 2 }, animationSpec = tween(220)) + fadeIn(tween(220)))
                                .togetherWith(
                                    slideOutHorizontally(targetOffsetX = { -it / 2 }, animationSpec = tween(180)) + fadeOut(tween(160))
                                )
                        },
                        label = "drawer_page_flip",
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) { page ->
                        when (page) {
                            SideDrawerPage.MENU -> {
                                DrawerMenuContent(
                                    profile = profile,
                                    currentLanguage = currentLanguage,
                                    soundEnabled = soundEnabled,
                                    hapticsEnabled = hapticsEnabled,
                                    autoDaubEnabled = autoDaubEnabled,
                                    showAutoDaubToggle = showAutoDaubToggle,
                                    showAdminOption = showAdminOption,
                                    onDismiss = onDismiss,
                                    onDeposit = {
                                        onDismiss()
                                        onDeposit()
                                    },
                                    onWithdraw = {
                                        onDismiss()
                                        onWithdraw()
                                    },
                                    onTransactions = {
                                        onDismiss()
                                        onTransactions()
                                    },
                                    onOpenGameHistory = { activePage = SideDrawerPage.GAME_HISTORY },
                                    onSelectLanguage = onSelectLanguage,
                                    onToggleSound = onToggleSound,
                                    onToggleHaptics = onToggleHaptics,
                                    onToggleAutoDaub = onToggleAutoDaub,
                                    onOpenRules = {
                                        onDismiss()
                                        onOpenRules()
                                    },
                                    onReturnToLobby = onReturnToLobby?.let { cb ->
                                        {
                                            onDismiss()
                                            cb()
                                        }
                                    },
                                    onOpenBackOffice = onOpenBackOffice?.let { cb ->
                                        {
                                            onDismiss()
                                            cb()
                                        }
                                    },
                                    onLogout = {
                                        onDismiss()
                                        onLogout()
                                    }
                                )
                            }

                            SideDrawerPage.GAME_HISTORY -> {
                                DrawerGameHistoryContent(
                                    rounds = recentRounds,
                                    onBack = { activePage = SideDrawerPage.MENU },
                                    onClose = onDismiss
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuContent(
    profile: UserProfile?,
    currentLanguage: AppLanguage,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    autoDaubEnabled: Boolean,
    showAutoDaubToggle: Boolean,
    showAdminOption: Boolean,
    onDismiss: () -> Unit,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onTransactions: () -> Unit,
    onOpenGameHistory: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleAutoDaub: () -> Unit,
    onOpenRules: () -> Unit,
    onReturnToLobby: (() -> Unit)?,
    onOpenBackOffice: (() -> Unit)?,
    onLogout: () -> Unit
) {
    val strings = LocalAppStrings.current
    val accountLabelValue = profile?.phone?.takeIf { it.isNotBlank() }
        ?: profile?.email?.takeIf { it.isNotBlank() }
        ?: profile?.name?.takeIf { it.isNotBlank() }
        ?: strings.appTitle
    val initials = remember(profile?.name, profile?.phone) {
        val src = profile?.name?.trim().orEmpty()
        if (src.isNotBlank()) {
            src.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
        } else {
            profile?.phone?.takeLast(2) ?: "AB"
        }
    }
    var refreshSpin by remember { mutableFloatStateOf(0f) }
    val spinAnim by animateFloatAsState(targetValue = refreshSpin, animationSpec = tween(420), label = "refresh_spin")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Account Hero Gradient Card (10:20 style)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF154E63),
                            Color(0xFF1E2448),
                            Color(0xFF521B46)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF28B5F4), Color(0xFF7B61FF))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = strings.accountLabel,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = accountLabelValue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            onClick = { refreshSpin += 360f },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer { rotationZ = spinAnim }
                                )
                            }
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("close_side_drawer")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.close,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "${profile?.balance ?: 0} ${strings.etbUnit}",
                            fontFamily = RobotoSlabFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = Color.White
                        )
                        Text(
                            text = strings.totalLabel,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "${profile?.withdrawableBalance ?: 0L} ${strings.etbUnit}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF2FE6B6)
                            )
                            Text(
                                text = strings.withdrawableLabel,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
                Text(
                    text = strings.withdrawableHelperText,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2x2 Quick Action Grid (Deposit, Withdraw, Transactions, Game History)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerActionTile(
                    icon = Icons.Filled.ArrowDownward,
                    label = strings.depositAction,
                    tileColor = Color(0xFF6D8CFF),
                    onClick = onDeposit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_deposit_action")
                )
                DrawerActionTile(
                    icon = Icons.Filled.ArrowUpward,
                    label = strings.withdrawAction,
                    tileColor = Color(0xFFFF4D88),
                    onClick = onWithdraw,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_withdraw_action")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerActionTile(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    label = strings.txHistoryShort,
                    tileColor = Color(0xFF26D0CE),
                    onClick = onTransactions,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_transactions_action")
                )
                DrawerActionTile(
                    icon = Icons.Filled.SportsEsports,
                    label = strings.gameHistoryLabel,
                    tileColor = Color(0xFFFFA726),
                    onClick = onOpenGameHistory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_game_history_action")
                )
            }
        }

        // Settings Section Card
        Text(
            text = strings.settingsLabel,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = CreamText,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF151B2E),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DrawerSwitchRow(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    label = strings.sound,
                    checked = soundEnabled,
                    onToggle = onToggleSound
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                DrawerSwitchRow(
                    icon = Icons.Filled.Vibration,
                    label = strings.haptics,
                    checked = hapticsEnabled,
                    onToggle = onToggleHaptics
                )
                if (showAutoDaubToggle) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    DrawerSwitchRow(
                        icon = Icons.Filled.AutoAwesome,
                        label = strings.autoDaub,
                        checked = autoDaubEnabled,
                        onToggle = onToggleAutoDaub
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                // Language selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = strings.languageLabel,
                                tint = Color(0xFF8AA8FF),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = strings.languageLabel,
                            fontSize = 13.sp,
                            color = CreamText,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = currentLanguage == lang
                            Surface(
                                onClick = { onSelectLanguage(lang) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) GoldCoin else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = lang.badgeLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) DeepRoyalViolet else CreamText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Info & Navigation Links Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF151B2E),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                DrawerLinkRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    iconTint = GoldCoin,
                    label = strings.gameRulesTitle,
                    onClick = onOpenRules
                )
                if (onReturnToLobby != null) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    DrawerLinkRow(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        iconTint = Color(0xFF8AA8FF),
                        label = strings.backToLobby,
                        onClick = onReturnToLobby
                    )
                }
                if (showAdminOption && onOpenBackOffice != null) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    DrawerLinkRow(
                        icon = Icons.Filled.AdminPanelSettings,
                        iconTint = GoldCoin,
                        label = strings.backOfficeAdmin,
                        onClick = onOpenBackOffice
                    )
                }
            }
        }

        // Logout Pill Button
        Surface(
            onClick = onLogout,
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF2B1522),
            border = BorderStroke(1.dp, Color(0xFFE53935).copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("drawer_logout_button")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = strings.logout,
                    tint = Color(0xFFFF6B6B),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.logout,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF6B6B)
                )
            }
        }
    }
}

@Composable
private fun DrawerGameHistoryContent(
    rounds: List<RoundRecord>,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("drawer_history_back")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backLabel,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = strings.recentRoundsTitle,
                    fontFamily = RobotoSlabFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = CreamText
                )
            }

            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.1f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.close,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (rounds.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF151B2E),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = GoldCoin.copy(alpha = 0.7f),
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = strings.noRoundsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreamText.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val dateFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                rounds.forEach { round ->
                    val gt = round.parsedGameType()
                    val timeLabel = round.createdAt?.toDate()?.let { dateFormatter.format(it) }.orEmpty()
                    val ballsSuffix = if (round.calledBallsCount > 0L) " • ${round.calledBallsCount}/75" else ""
                    val dateSuffix = if (timeLabel.isNotBlank()) " • $timeLabel" else ""
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF151B2E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.gameTypeName(gt)} • ${round.cardCount} ${strings.cardPlural}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = CreamText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${round.mode}${round.roomCode?.let { " • #$it" } ?: ""} • ${strings.priceLabel}: ${round.cost} ${strings.etbUnit}$ballsSuffix$dateSuffix",
                                    fontSize = 11.sp,
                                    color = CreamText.copy(alpha = 0.65f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (round.prize > 0L) Color(0xFF103E3A) else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = if (round.prize > 0L) "+${round.prize} ${strings.etbUnit}" else "0 ${strings.etbUnit}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (round.prize > 0L) Color(0xFF2FE6B6) else CreamText.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerActionTile(
    icon: ImageVector,
    label: String,
    tileColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF151B2E),
        border = BorderStroke(1.dp, tileColor.copy(alpha = 0.28f)),
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tileColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color(0xFF0E1324),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = CreamText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DrawerSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color(0xFF8AA8FF),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                fontSize = 13.sp,
                color = CreamText,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF2FE6B6),
                uncheckedThumbColor = Color(0xFF9BA4C2),
                uncheckedTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
private fun DrawerLinkRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                fontSize = 13.sp,
                color = CreamText,
                fontWeight = FontWeight.Medium
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = CreamText.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp)
        )
    }
}
