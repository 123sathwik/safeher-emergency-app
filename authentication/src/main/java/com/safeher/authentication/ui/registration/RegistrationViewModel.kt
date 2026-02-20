package com.safeher.authentication.ui.registration

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safeher.authentication.data.model.User
import com.safeher.authentication.data.repository.AuthRepository
import kotlinx.coroutines.launch

class RegistrationViewModel(private val repository: AuthRepository = AuthRepository()) : ViewModel() {

    private val _registrationState = MutableLiveData<RegistrationState>(RegistrationState.Idle)
    val registrationState: LiveData<RegistrationState> = _registrationState

    fun register(name: String, phone: String, g1: String, g2: String) {
        if (!validate(name, phone, g1, g2)) return

        _registrationState.value = RegistrationState.Loading
        viewModelScope.launch {
            val user = User(
                name = name,
                phone = phone,
                guardian1 = g1,
                guardian2 = g2
            )
            val result = repository.registerUser(user)
            if (result.isSuccess) {
                _registrationState.value = RegistrationState.Success
            } else {
                _registrationState.value = RegistrationState.Error(result.exceptionOrNull()?.message ?: "Unknown error")
            }
        }
    }

    private fun validate(name: String, phone: String, g1: String, g2: String): Boolean {
        if (name.isBlank()) {
            _registrationState.value = RegistrationState.Error("Name cannot be empty")
            return false
        }
        if (phone.length != 10) {
            _registrationState.value = RegistrationState.Error("Phone number must be 10 digits")
            return false
        }
        if (g1.length != 10 || g2.length != 10) {
            _registrationState.value = RegistrationState.Error("Guardian numbers must be 10 digits")
            return false
        }
        return true
    }

    sealed class RegistrationState {
        object Idle : RegistrationState()
        object Loading : RegistrationState()
        object Success : RegistrationState()
        data class Error(val message: String) : RegistrationState()
    }
}
