package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.repository.FirestoreBingoRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

enum class AuthMethodTab {
    PHONE_OTP,
    GOOGLE
}

data class AuthUiState(
    val selectedTab: AuthMethodTab = AuthMethodTab.PHONE_OTP,
    val displayName: String = "",
    val phoneNumber: String = AuthViewModel.DEFAULT_ETHIOPIA_COUNTRY_CODE,
    val otpCode: String = "",
    val verificationId: String? = null,
    val isLoading: Boolean = false,
    val isAutoSigningIn: Boolean = true,
    val infoMessage: String? = null,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val repository: FirestoreBingoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var autoSignInAttempted = false

    fun selectTab(tab: AuthMethodTab) {
        _uiState.update { it.copy(selectedTab = tab, errorMessage = null, infoMessage = null) }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayName = value.take(50), errorMessage = null) }
    }

    fun onPhoneNumberChange(value: String) {
        _uiState.update { it.copy(phoneNumber = value.take(24), errorMessage = null) }
    }

    fun onOtpCodeChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = digits, errorMessage = null) }
    }

    fun resetPhoneStep() {
        _uiState.update {
            it.copy(
                verificationId = null,
                otpCode = "",
                infoMessage = null,
                errorMessage = null
            )
        }
    }

    fun attemptAutoSignIn(context: Context, onAuthSuccess: () -> Unit) {
        if (autoSignInAttempted) return
        autoSignInAttempted = true

        if (Firebase.auth.currentUser != null) {
            viewModelScope.launch {
                repository.ensureUserProfile()
                _uiState.update { it.copy(isAutoSigningIn = false) }
                onAuthSuccess()
            }
            return
        }

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _uiState.update { it.copy(isAutoSigningIn = false) }
            return
        }

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        viewModelScope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    repository.ensureUserProfile()
                    _uiState.update { it.copy(isAutoSigningIn = false) }
                    onAuthSuccess()
                } else {
                    _uiState.update { it.copy(isAutoSigningIn = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isAutoSigningIn = false) }
            }
        }
    }

    fun onGoogleSignInClicked(context: Context, onAuthSuccess: () -> Unit) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Google Sign-In configuration missing: default_web_client_id not found"
                )
            }
            return
        }

        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }

        viewModelScope.launch {
            try {
                val activityContext = (context as? Activity) ?: context
                val cred = credentialManager.getCredential(activityContext, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    val profileResult = repository.ensureUserProfile()
                    _uiState.update { it.copy(isLoading = false) }
                    if (profileResult.isSuccess) {
                        onAuthSuccess()
                    } else {
                        _uiState.update {
                            it.copy(errorMessage = profileResult.exceptionOrNull()?.localizedMessage ?: "Failed to initialize player profile")
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "Unexpected credential type returned.")
                    }
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: androidx.credentials.exceptions.NoCredentialException) {
                Log.w(TAG, "No Google credentials on device: ${e.message}", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No Google account is signed in on this device/emulator yet. Add a Google account in device Settings or use Phone + OTP."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Google Sign-In failed."
                    )
                }
            }
        }
    }

    fun sendPhoneOtp(activity: Activity, onAuthSuccess: () -> Unit) {
        val normalizedPhone = normalizeEthiopianPhoneNumber(_uiState.value.phoneNumber)
        if (normalizedPhone == null) {
            _uiState.update {
                it.copy(
                    errorMessage = "Enter a valid Ethiopian phone number (e.g. +251911234567 or 0911234567) or include +country code."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                phoneNumber = normalizedPhone,
                isLoading = true,
                errorMessage = null,
                infoMessage = null
            )
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithPhoneCredential(credential, onAuthSuccess)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e(TAG, "Phone verification failed", e)
                val msg = e.message.orEmpty()
                val friendlyMessage = when {
                    (e is FirebaseAuthException && e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") ||
                        msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ->
                        "Phone OTP sign-in is not enabled yet in Firebase Console (Project: gen-lang-client-0401667105 → Authentication → Sign-in method → Phone). Enable Phone there or use Google Sign-In."
                    msg.contains("BILLING_NOT_ENABLED", ignoreCase = true) ->
                        "Real SMS OTP requires upgrading Firebase project gen-lang-client-0401667105 to the Blaze plan, or add +251955005400 under Authentication → Sign-in method → Phone → Phone numbers for testing (free). You can also use Google Sign-In."
                    else -> e.localizedMessage ?: "Phone verification failed."
                }
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = friendlyMessage)
                }
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        verificationId = verificationId,
                        infoMessage = "Verification code sent to $normalizedPhone."
                    )
                }
            }
        }

        val options = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(normalizedPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyPhoneOtp(onAuthSuccess: () -> Unit) {
        val verificationId = _uiState.value.verificationId
        val code = _uiState.value.otpCode.trim()
        if (verificationId.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Request an OTP code first.") }
            return
        }
        if (code.length != 6) {
            _uiState.update { it.copy(errorMessage = "Enter the 6-digit verification code.") }
            return
        }
        val credential = PhoneAuthProvider.getCredential(verificationId, code)
        signInWithPhoneCredential(credential, onAuthSuccess)
    }

    private fun signInWithPhoneCredential(
        credential: PhoneAuthCredential,
        onAuthSuccess: () -> Unit
    ) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        val customName = _uiState.value.displayName.trim().takeIf { it.isNotBlank() }

        viewModelScope.launch {
            try {
                Firebase.auth.signInWithCredential(credential).await()
                val profileResult = repository.ensureUserProfile(displayNameOverride = customName)
                _uiState.update { it.copy(isLoading = false) }
                if (profileResult.isSuccess) {
                    onAuthSuccess()
                } else {
                    _uiState.update {
                        it.copy(errorMessage = profileResult.exceptionOrNull()?.localizedMessage ?: "Failed to create profile.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Phone OTP sign-in failed", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Invalid or expired OTP code."
                    )
                }
            }
        }
    }

    class Factory(
        private val repository: FirestoreBingoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repository) as T
        }
    }

    companion object {
        private const val TAG = "Auth"
        const val DEFAULT_ETHIOPIA_COUNTRY_CODE = "+251"
        private val E164_REGEX = Regex("^\\+[1-9]\\d{7,14}$")
        private val ETH_PLUS_ZERO_LOCAL_REGEX = Regex("^\\+2510([79]\\d{8})$")
        private val ETH_251_LOCAL_REGEX = Regex("^2510?([79]\\d{8})$")
        private val ETH_ZERO_LOCAL_REGEX = Regex("^0([79]\\d{8})$")
        private val ETH_BARE_LOCAL_REGEX = Regex("^([79]\\d{8})$")

        fun normalizeEthiopianPhoneNumber(rawInput: String): String? {
            val cleaned = rawInput.trim().replace(Regex("[\\s\\-()]"), "")
            if (cleaned.isBlank() || cleaned == "+" || cleaned == DEFAULT_ETHIOPIA_COUNTRY_CODE) {
                return null
            }
            val withPlus = if (cleaned.startsWith("00")) {
                "+" + cleaned.drop(2)
            } else {
                cleaned
            }
            val candidate = when {
                ETH_PLUS_ZERO_LOCAL_REGEX.matches(withPlus) ->
                    DEFAULT_ETHIOPIA_COUNTRY_CODE + ETH_PLUS_ZERO_LOCAL_REGEX.matchEntire(withPlus)!!.groupValues[1]
                withPlus.startsWith("+") -> withPlus
                ETH_251_LOCAL_REGEX.matches(withPlus) ->
                    DEFAULT_ETHIOPIA_COUNTRY_CODE + ETH_251_LOCAL_REGEX.matchEntire(withPlus)!!.groupValues[1]
                ETH_ZERO_LOCAL_REGEX.matches(withPlus) ->
                    DEFAULT_ETHIOPIA_COUNTRY_CODE + ETH_ZERO_LOCAL_REGEX.matchEntire(withPlus)!!.groupValues[1]
                ETH_BARE_LOCAL_REGEX.matches(withPlus) ->
                    DEFAULT_ETHIOPIA_COUNTRY_CODE + ETH_BARE_LOCAL_REGEX.matchEntire(withPlus)!!.groupValues[1]
                else -> return null
            }
            return candidate.takeIf { E164_REGEX.matches(it) }
        }
    }
}
