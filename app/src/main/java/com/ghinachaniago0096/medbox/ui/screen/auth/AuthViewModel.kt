package com.ghinachaniago0096.medbox.ui.screen.auth

import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthUiState(
    val email        : String  = "",
    val password     : String  = "",
    val isLoading    : Boolean = false,
    val errorMessage : String  = ""
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val auth = Firebase.auth

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = "") }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = "") }
    }

    fun setError(msg: String) {
        _uiState.update { it.copy(errorMessage = msg, isLoading = false) }
    }

    fun loginWithEmail(onSuccess: () -> Unit) {
        val email    = _uiState.value.email.trim()
        val password = _uiState.value.password
        if (email.isEmpty() || password.isEmpty()) {
            setError("Email dan kata sandi tidak boleh kosong.")
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = "") }
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                _uiState.update { s -> s.copy(isLoading = false) }
                onSuccess()
            }
            .addOnFailureListener { e ->
                setError("Login gagal. Periksa kembali email dan kata sandi.")
            }
    }
}