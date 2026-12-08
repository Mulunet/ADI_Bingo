package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PaymentMethod
import com.example.data.model.WalletTransaction
import com.example.data.model.WalletTxStatus
import com.example.data.model.WalletTxType
import com.example.ui.components.DarkSkeletonView
import com.example.ui.components.LanguageToggleChip
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BingoAmber
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.RobotoSlabFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VibrantPurple
import com.example.ui.viewmodel.WalletDataState
import com.example.ui.viewmodel.WalletViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletScreen(
    viewModel: WalletViewModel,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val form by viewModel.formState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val profile = (dataState as? WalletDataState.Success)?.profile
    val presetAmounts = listOf(25L, 50L, 100L, 250L, 500L, 1000L)

    Scaffold(
        containerColor = DeepRoyalViolet,
        topBar = {
            Surface(color = DeepRoyalViolet, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("wallet_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backToLobby,
                                tint = CreamText
                            )
                        }
                        Column {
                            Text(
                                text = strings.walletTitle,
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${strings.totalLabel}: ${profile?.balance ?: 0} • ${strings.withdrawableLabel}: ${profile?.withdrawableBalance ?: 0} ${strings.etbUnit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldCoin,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    LanguageToggleChip(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage
                    )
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
                .navigationBarsPadding()
                .imePadding()
        ) {
            when (val state = dataState) {
                WalletDataState.Loading -> {
                    DarkSkeletonView()
                }

                is WalletDataState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                }

                is WalletDataState.Success -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = form.selectedTab == WalletTxType.DEPOSIT,
                                    onClick = { viewModel.selectTab(WalletTxType.DEPOSIT) },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                                    modifier = Modifier.testTag("wallet_tab_deposit")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(strings.depositAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                SegmentedButton(
                                    selected = form.selectedTab == WalletTxType.WITHDRAW,
                                    onClick = { viewModel.selectTab(WalletTxType.WITHDRAW) },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                                    modifier = Modifier.testTag("wallet_tab_withdraw")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(strings.withdrawAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = strings.paymentMethodLabel,
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(PaymentMethod.entries) { method ->
                                    PaymentMethodCard(
                                        method = method,
                                        isSelected = form.selectedMethod == method,
                                        onClick = { viewModel.selectMethod(method) }
                                    )
                                }
                            }
                        }

                        if (form.selectedTab == WalletTxType.DEPOSIT) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = form.selectedMethod.accentColor.copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = strings.depositInstructionsTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CreamText.copy(alpha = 0.9f)
                                            )
                                            Text(
                                                text = "${form.selectedMethod.displayName}: ${form.selectedMethod.receivingAccount}",
                                                fontFamily = RobotoSlabFontFamily,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = GoldCoin
                                            )
                                            Text(
                                                text = "${strings.sendToAccountLabel}: Addi Bingo Ethiopia",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CreamText.copy(alpha = 0.8f)
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(
                                                    context = context,
                                                    label = form.selectedMethod.displayName,
                                                    text = form.selectedMethod.receivingAccount.replace(" ", "")
                                                )
                                                Toast.makeText(context, strings.copiedNotice, Toast.LENGTH_SHORT).show()
                                            },
                                            border = BorderStroke(1.dp, GoldCoin),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = strings.copyAccount,
                                                tint = GoldCoin,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.copyAccount, color = GoldCoin)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (form.errorMessage != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = form.errorMessage.orEmpty(),
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    if (form.successMessage != null) {
                                        Surface(
                                            color = SuccessGreen.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = SuccessGreen
                                                )
                                                Text(
                                                    text = form.successMessage.orEmpty(),
                                                    color = SuccessGreen,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        presetAmounts.forEach { preset ->
                                            val selected = form.amountInput == preset.toString()
                                            FilterChip(
                                                selected = selected,
                                                onClick = { viewModel.selectPresetAmount(preset) },
                                                label = { Text("$preset ETB", fontWeight = FontWeight.SemiBold) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = BingoAmber.copy(alpha = 0.2f),
                                                    selectedLabelColor = DeepRoyalViolet
                                                )
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = form.amountInput,
                                        onValueChange = viewModel::onAmountChange,
                                        label = { Text(strings.amountEtbLabel) },
                                        leadingIcon = { Icon(Icons.Filled.MonetizationOn, contentDescription = null) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wallet_amount_input")
                                    )

                                    OutlinedTextField(
                                        value = form.accountNumberInput,
                                        onValueChange = viewModel::onAccountNumberChange,
                                        label = { Text(strings.accountNumberLabel) },
                                        placeholder = {
                                            Text(
                                                if (form.selectedMethod.isMobileWallet) "+251 911 234 567"
                                                else "1000..."
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (form.selectedMethod.isMobileWallet) {
                                                    Icons.Filled.PhoneAndroid
                                                } else {
                                                    Icons.Filled.AccountBalance
                                                },
                                                contentDescription = null
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wallet_account_input")
                                    )

                                    OutlinedTextField(
                                        value = form.accountHolderInput,
                                        onValueChange = viewModel::onAccountHolderChange,
                                        label = { Text(strings.accountHolderLabel) },
                                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wallet_holder_input")
                                    )

                                    if (form.selectedTab == WalletTxType.DEPOSIT) {
                                        OutlinedTextField(
                                            value = form.referenceCodeInput,
                                            onValueChange = viewModel::onReferenceCodeChange,
                                            label = { Text(strings.referenceCodeLabel) },
                                            placeholder = { Text("e.g. FT24... or BGC...") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("wallet_ref_input")
                                        )

                                        Button(
                                            onClick = { viewModel.submitDeposit(strings.depositSubmittedMsg) },
                                            enabled = !form.isSubmitting,
                                            colors = ButtonDefaults.buttonColors(containerColor = BingoAmber),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("wallet_submit_deposit_button")
                                        ) {
                                            if (form.isSubmitting) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(22.dp),
                                                    color = Color.White,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Text(strings.submitDepositBtn, color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = RoyalPurple.copy(alpha = 0.08f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = "${strings.withdrawableLabel}: ${state.profile?.withdrawableBalance ?: 0L} ${strings.etbUnit}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RoyalPurple
                                                )
                                                Text(
                                                    text = strings.withdrawableHelperText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = strings.withdrawEscrowNote,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = { viewModel.submitWithdraw(strings.withdrawSubmittedMsg) },
                                            enabled = !form.isSubmitting,
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("wallet_submit_withdraw_button")
                                        ) {
                                            if (form.isSubmitting) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(22.dp),
                                                    color = Color.White,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Text(strings.submitWithdrawBtn, color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = strings.walletHistoryTitle,
                                fontFamily = RobotoSlabFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamText
                            )
                        }

                        if (state.transactions.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.noWalletTxYet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CreamText.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(state.transactions, key = { it.id }) { tx ->
                                WalletTransactionRow(tx = tx)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodCard(
    method: PaymentMethod,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) method.accentColor else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) GoldCoin else Color.White.copy(alpha = 0.3f)
        ),
        modifier = Modifier
            .width(122.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("payment_method_${method.wireValue.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (method.isMobileWallet) {
                    Icons.Filled.PhoneAndroid
                } else {
                    Icons.Filled.AccountBalance
                },
                contentDescription = method.displayName,
                tint = if (isSelected) GoldCoin else CreamText,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = method.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletTransactionRow(tx: WalletTransaction) {
    val strings = LocalAppStrings.current
    val method = tx.parsedMethod()
    val status = tx.parsedStatus()
    val isDeposit = tx.parsedType() == WalletTxType.DEPOSIT

    val (statusLabel, statusColor) = when (status) {
        WalletTxStatus.PENDING -> strings.statusPending to BingoAmber
        WalletTxStatus.APPROVED -> strings.statusApproved to SuccessGreen
        WalletTxStatus.REJECTED -> strings.statusRejected to ErrorRed
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = method.accentColor.copy(alpha = 0.35f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = GoldCoin,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${if (isDeposit) strings.depositAction else strings.withdrawAction} • ${method.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CreamText
                    )
                    val timeStr = tx.createdAt?.toDate()?.let {
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(it)
                    }.orEmpty()
                    val refSuffix = tx.referenceCode?.let { " • Ref: $it" } ?: ""
                    val dateSuffix = if (timeStr.isNotBlank()) " • $timeStr" else ""
                    Text(
                        text = "${tx.accountNumber}$refSuffix$dateSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = CreamText.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!tx.adminNote.isNullOrBlank()) {
                        Text(
                            text = tx.adminNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCoin
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${if (isDeposit) "+" else "-"}${tx.amount} ETB",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDeposit) GoldCoin else CreamText
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
