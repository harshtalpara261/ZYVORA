package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ZyvoraValidators
import com.example.data.UserRepository
import com.example.model.UiState
import com.example.model.UserAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UsernameAvailability {
    data object Idle : UsernameAvailability
    data object Checking : UsernameAvailability
    data object Available : UsernameAvailability
    data object Taken : UsernameAvailability
    data class Invalid(val message: String) : UsernameAvailability
}

class ProfileViewModel(
    private val repository: UserRepository,
    val currentUserId: String
) : ViewModel() {

    val accountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId)
            .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing user account", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _usernameAvailability = MutableStateFlow<UsernameAvailability>(UsernameAvailability.Idle)
    val usernameAvailability: StateFlow<UsernameAvailability> = _usernameAvailability.asStateFlow()

    private var usernameCheckJob: Job? = null

    fun checkUsernameDebounced(rawUsername: String, currentSavedUsername: String = "") {
        usernameCheckJob?.cancel()
        val normalized = ZyvoraValidators.normalizeUsername(rawUsername)
        if (normalized.isEmpty()) {
            _usernameAvailability.value = UsernameAvailability.Idle
            return
        }
        val validationError = ZyvoraValidators.validateUsername(normalized)
        if (validationError != null) {
            _usernameAvailability.value = UsernameAvailability.Invalid(validationError)
            return
        }
        if (normalized == ZyvoraValidators.normalizeUsername(currentSavedUsername)) {
            _usernameAvailability.value = UsernameAvailability.Available
            return
        }
        _usernameAvailability.value = UsernameAvailability.Checking
        usernameCheckJob = viewModelScope.launch {
            delay(380L)
            repository.isUsernameAvailable(normalized, currentUserId)
                .onSuccess { available ->
                    _usernameAvailability.value =
                        if (available) UsernameAvailability.Available else UsernameAvailability.Taken
                }
                .onFailure {
                    _usernameAvailability.value = UsernameAvailability.Idle
                }
        }
    }

    fun resetUsernameAvailability() {
        usernameCheckJob?.cancel()
        _usernameAvailability.value = UsernameAvailability.Idle
    }

    fun clearMessages() {
        _actionMessage.value = null
        _errorMessage.value = null
    }

    fun createInitialProfile(
        fullName: String,
        username: String,
        email: String?,
        profileImage: String?,
        bio: String,
        gender: String,
        dateOfBirth: String,
        privateAccount: Boolean
    ) {
        if (_isSaving.value) return
        _isSaving.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            repository.createInitialProfile(
                fullName = fullName,
                rawUsername = username,
                email = email,
                profileImage = profileImage,
                bio = bio,
                gender = gender,
                dateOfBirth = dateOfBirth,
                privateAccount = privateAccount
            ).onSuccess {
                _actionMessage.value = "Welcome to ZYVORA!"
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Unable to create your profile. Please try again."
            }
            _isSaving.value = false
        }
    }

    fun updateProfile(
        previousUsername: String,
        fullName: String,
        newUsername: String,
        bio: String,
        website: String,
        gender: String,
        dateOfBirth: String,
        privateAccount: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (_isSaving.value) return
        _isSaving.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            repository.updateProfile(
                previousUsername = previousUsername,
                fullName = fullName,
                rawNewUsername = newUsername,
                bio = bio,
                website = website,
                gender = gender,
                dateOfBirth = dateOfBirth,
                privateAccount = privateAccount
            ).onSuccess {
                _actionMessage.value = "Profile updated"
                onSuccess()
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Unable to update profile right now."
            }
            _isSaving.value = false
        }
    }

    fun togglePrivateAccount(isPrivate: Boolean) {
        viewModelScope.launch {
            repository.updatePrivateAccount(isPrivate)
                .onFailure { err ->
                    _errorMessage.value = err.message ?: "Couldn't update privacy setting."
                }
        }
    }

    private companion object {
        const val TAG = "ProfileVM"
    }
}
