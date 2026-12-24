package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ThemePreferences
import com.example.core.authStateFlow
import com.example.core.signOutWithCleanup
import com.example.data.UserRepository
import com.example.model.UiState
import com.example.ui.components.ZyvoraBrandMark
import com.example.ui.components.ZyvoraSurfaceCard
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainShellScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ZyvoraTheme
import com.example.ui.theme.ZyvoraViolet
import com.example.viewmodel.ProfileViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZyvoraApp()
        }
    }
}

@Composable
private fun ZyvoraApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePreferences = remember(context) { ThemePreferences(context.applicationContext) }
    val isDarkMode by themePreferences.isDarkMode.collectAsStateWithLifecycle(initialValue = true)
    var showSplash by rememberSaveable { mutableStateOf(true) }

    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    ZyvoraTheme(
        darkTheme = isDarkMode,
        forceDarkStatusBarIcons = showSplash
    ) {
        if (showSplash) {
            SplashScreen(onFinished = { showSplash = false })
        } else {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    isDarkMode = isDarkMode,
                    onToggleTheme = {
                        scope.launch { themePreferences.setDarkMode(!isDarkMode) }
                    },
                    onAuthSuccess = {
                        // AuthStateListener automatically transitions to AuthenticatedRoot
                    }
                )
            } else {
                key(user.uid) {
                    AuthenticatedRoot(
                        user = user,
                        isDarkMode = isDarkMode,
                        onToggleTheme = {
                            scope.launch { themePreferences.setDarkMode(!isDarkMode) }
                        },
                        onSignOut = {
                            signOutWithCleanup(context, scope)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    user: FirebaseUser,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit
) {
    val profileViewModel: ProfileViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ProfileViewModel(
                    repository = UserRepository(db),
                    currentUserId = user.uid
                )
            }
        }
    )

    val accountState by profileViewModel.accountState.collectAsStateWithLifecycle()

    when (val state = accountState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ZyvoraBrandMark(size = 68.dp)
                    Spacer(modifier = Modifier.height(20.dp))
                    CircularProgressIndicator(color = ZyvoraViolet)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ZyvoraSurfaceCard(modifier = Modifier.widthIn(max = 420.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.error_generic_load),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = onSignOut) {
                            Text(stringResource(id = R.string.action_sign_out))
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            val account = state.data
            if (account == null || !account.onboardingDone) {
                OnboardingScreen(
                    googleDisplayName = user.displayName,
                    googleEmail = user.email,
                    googlePhotoUrl = user.photoUrl?.toString(),
                    viewModel = profileViewModel,
                    onSignOutClick = onSignOut
                )
            } else {
                MainShellScreen(
                    account = account,
                    viewModel = profileViewModel,
                    isDarkMode = isDarkMode,
                    onToggleTheme = onToggleTheme,
                    onSignOut = onSignOut
                )
            }
        }
    }
}
