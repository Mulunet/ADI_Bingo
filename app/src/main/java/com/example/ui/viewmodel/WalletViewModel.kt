package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.GameConfig
import com.example.data.model.PaymentMethod
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WalletTxType
import com.example.data.repository.FirestoreBingoRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletFormState(
    val selectedTab: WalletTxType = WalletTxType.DEPOSIT,
    val selectedMethod: PaymentMethod = PaymentMethod.TELEBIRR,
    val amountInput: String = "100",
    val accountNumberInput: String = "+251",
    val accountHolderInput: String = "",
    val referenceCodeInput: String = "",
    val isSubmitting: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val prefilledFromProfile: Boolean = false
)

sealed interface WalletDataState {
    data object Loading : WalletDataState
    data class Success(
        val profile: UserProfile?,
        val transactions: List<WalletTransaction>
    ) : WalletDataState

    data class Error(val message: String) : WalletDataState
}

class WalletViewModel(
    private val repository: FirestoreBingoRepository,
    private val currentUserId: String,
    initialTab: WalletTxType = WalletTxType.DEPOSIT
) : ViewModel() {

    private val _formState = MutableStateFlow(WalletFormState(selectedTab = initialTab))
    val formState: StateFlow<WalletFormState> = _formState

    val dataState: StateFlow<WalletDataState> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeUserWalletTransactions(currentUserId)
    ) { profile, transactions ->
        if (profile != null && !_formState.value.prefilledFromProfile) {
            _formState.update { current ->
                current.copy(
                    accountHolderInput = current.accountHolderInput.ifBlank { profile.name },
                    accountNumberInput = if (current.accountNumberInput == "+251" && !profile.phone.isNullOrBlank()) {
                        profile.phone
                    } else {
                        current.accountNumberInput
                    },
                    prefilledFromProfile = true
                )
            }
        }
        WalletDataState.Success(
            profile = profile,
            transactions = transactions
        ) as WalletDataState
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing wallet streams", root)
        emit(WalletDataState.Error(root.localizedMessage ?: "Failed to load wallet."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = WalletDataState.Loading
    )

    fun selectTab(tab: WalletTxType) {
        _formState.update {
            it.copy(selectedTab = tab, errorMessage = null, successMessage = null)
        }
    }

    fun selectMethod(method: PaymentMethod) {
        _formState.update { state ->
            val profile = (dataState.value as? WalletDataState.Success)?.profile
            val updatedAccount = if (method.isMobileWallet && state.accountNumberInput.isBlank()) {
                profile?.phone?.takeIf { it.isNotBlank() } ?: "+251"
            } else if (!method.isMobileWallet && state.accountNumberInput == "+251") {
                ""
            } else {
                state.accountNumberInput
            }
            state.copy(
                selectedMethod = method,
                accountNumberInput = updatedAccount,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun selectPresetAmount(amount: Long) {
        _formState.update {
            it.copy(amountInput = amount.toString(), errorMessage = null, successMessage = null)
        }
    }

    fun onAmountChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(5)
        _formState.update { it.copy(amountInput = digits, errorMessage = null, successMessage = null) }
    }

    fun onAccountNumberChange(value: String) {
        _formState.update {
            it.copy(accountNumberInput = value.take(40), errorMessage = null, successMessage = null)
        }
    }

    fun onAccountHolderChange(value: String) {
        _formState.update {
            it.copy(accountHolderInput = value.take(60), errorMessage = null, successMessage = null)
        }
    }

    fun onReferenceCodeChange(value: String) {
        _formState.update {
            it.copy(referenceCodeInput = value.take(64), errorMessage = null, successMessage = null)
        }
    }

    fun dismissMessages() {
        _formState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun submitDeposit(successNotice: String) {
        val form = _formState.value
        val profile = (dataState.value as? WalletDataState.Success)?.profile ?: return
        val amount = form.amountInput.toLongOrNull()
        if (amount == null || amount < GameConfig.MIN_DEPOSIT_AMOUNT || amount > GameConfig.MAX_WALLET_AMOUNT) {
            _formState.update {
                it.copy(
                    errorMessage = "Enter a deposit amount between ${GameConfig.MIN_DEPOSIT_AMOUNT} and ${GameConfig.MAX_WALLET_AMOUNT} ETB."
                )
            }
            return
        }
        val cleanAccount = form.accountNumberInput.trim()
        if (cleanAccount.length < 4) {
            _formState.update {
                it.copy(errorMessage = "Enter your sender phone or bank account number.")
            }
            return
        }
        val cleanHolder = form.accountHolderInput.trim()
        if (cleanHolder.length < 2) {
            _formState.update {
                it.copy(errorMessage = "Enter the sender account holder name.")
            }
            return
        }
        val cleanRef = form.referenceCodeInput.trim()
        if (cleanRef.length < 3) {
            _formState.update {
                it.copy(errorMessage = "Enter the payment reference / transaction ID from Telebirr or your bank SMS.")
            }
            return
        }

        _formState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            val result = repository.submitDepositRequest(
                userName = profile.name,
                method = form.selectedMethod,
                amount = amount,
                accountNumber = cleanAccount,
                accountHolderName = cleanHolder,
                referenceCode = cleanRef
            )
            result.onSuccess {
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        referenceCodeInput = "",
                        successMessage = successNotice
                    )
                }
            }.onFailure { err ->
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Failed to submit deposit request."
                    )
                }
            }
        }
    }

    fun submitWithdraw(successNotice: String) {
        val form = _formState.value
        val profile = (dataState.value as? WalletDataState.Success)?.profile ?: return
        val amount = form.amountInput.toLongOrNull()
        if (amount == null || amount < GameConfig.MIN_WITHDRAW_AMOUNT || amount > GameConfig.MAX_WALLET_AMOUNT) {
            _formState.update {
                it.copy(
                    errorMessage = "Enter a withdrawal amount between ${GameConfig.MIN_WITHDRAW_AMOUNT} and ${GameConfig.MAX_WALLET_AMOUNT} ETB."
                )
            }
            return
        }
        if (amount > profile.withdrawableBalance) {
            _formState.update {
                it.copy(
                    errorMessage = "Insufficient withdrawable winnings (${profile.withdrawableBalance} ETB withdrawable)."
                )
            }
            return
        }
        val cleanAccount = form.accountNumberInput.trim()
        if (cleanAccount.length < 4) {
            _formState.update {
                it.copy(errorMessage = "Enter the recipient phone or bank account number.")
            }
            return
        }
        val cleanHolder = form.accountHolderInput.trim()
        if (cleanHolder.length < 2) {
            _formState.update {
                it.copy(errorMessage = "Enter the recipient account holder name.")
            }
            return
        }

        _formState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            val result = repository.submitWithdrawRequest(
                userName = profile.name,
                method = form.selectedMethod,
                amount = amount,
                accountNumber = cleanAccount,
                accountHolderName = cleanHolder
            )
            result.onSuccess {
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        successMessage = successNotice
                    )
                }
            }.onFailure { err ->
                _formState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Failed to submit withdrawal request."
                    )
                }
            }
        }
    }

    class Factory(
        private val repository: FirestoreBingoRepository,
        private val currentUserId: String,
        private val initialTab: WalletTxType
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WalletViewModel(repository, currentUserId, initialTab) as T
        }
    }

    private companion object {
        const val TAG = "WalletVM"
    }
}
