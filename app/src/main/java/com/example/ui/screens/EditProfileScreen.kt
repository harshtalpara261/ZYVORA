package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.ZyvoraValidators
import com.example.model.GenderOption
import com.example.model.UserAccount
import com.example.ui.components.ZyvoraAvatar
import com.example.ui.components.ZyvoraGradientButton
import com.example.ui.components.ZyvoraSurfaceCard
import com.example.ui.theme.ZyvoraEmerald
import com.example.ui.theme.ZyvoraRose
import com.example.ui.theme.ZyvoraViolet
import com.example.viewmodel.ProfileViewModel
import com.example.viewmodel.UsernameAvailability
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    account: UserAccount,
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val usernameAvailability by viewModel.usernameAvailability.collectAsStateWithLifecycle()

    var fullName by rememberSaveable(account.userId) { mutableStateOf(account.fullName) }
    var username by rememberSaveable(account.userId) { mutableStateOf(account.username) }
    var bio by rememberSaveable(account.userId) { mutableStateOf(account.bio) }
    var website by rememberSaveable(account.userId) { mutableStateOf(account.website) }
    var selectedGender by rememberSaveable(account.userId) { mutableStateOf(account.gender) }
    var dateOfBirth by rememberSaveable(account.userId) { mutableStateOf(account.dateOfBirth) }
    var privateAccount by rememberSaveable(account.userId) { mutableStateOf(account.privateAccount) }
    var showDatePicker by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { viewModel.resetUsernameAvailability() }
    }

    val nameError = ZyvoraValidators.validateFullName(fullName)
    val usernameError = ZyvoraValidators.validateUsername(username)
    val bioError = ZyvoraValidators.validateBio(bio)
    val websiteError = ZyvoraValidators.validateWebsite(website)

    val canSave = nameError == null &&
        usernameError == null &&
        bioError == null &&
        websiteError == null &&
        usernameAvailability !is UsernameAvailability.Taken &&
        usernameAvailability !is UsernameAvailability.Checking

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dateOfBirth = formatter.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("edit_profile_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("edit_profile_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(id = R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(id = R.string.edit_profile_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ZyvoraAvatar(
                photoUrl = account.profileImage,
                displayName = fullName.ifBlank { "Z" },
                size = 86.dp
            )
            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = { if (it.length <= 60) fullName = it },
                label = { Text(stringResource(id = R.string.field_full_name)) },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                isError = nameError != null,
                supportingText = nameError?.let { err -> { Text(err) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_full_name_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { raw ->
                    val cleaned = raw.lowercase().replace(" ", "").take(30)
                    username = cleaned
                    viewModel.checkUsernameDebounced(cleaned, currentSavedUsername = account.username)
                },
                label = { Text(stringResource(id = R.string.field_username)) },
                leadingIcon = { Icon(Icons.Outlined.AlternateEmail, contentDescription = null) },
                trailingIcon = {
                    when (usernameAvailability) {
                        UsernameAvailability.Checking -> CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        UsernameAvailability.Available -> Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = ZyvoraEmerald
                        )
                        UsernameAvailability.Taken,
                        is UsernameAvailability.Invalid -> Icon(
                            Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = ZyvoraRose
                        )
                        UsernameAvailability.Idle -> Unit
                    }
                },
                isError = usernameError != null || usernameAvailability is UsernameAvailability.Taken,
                supportingText = {
                    when (val status = usernameAvailability) {
                        UsernameAvailability.Available -> Text(stringResource(id = R.string.username_available), color = ZyvoraEmerald)
                        UsernameAvailability.Taken -> Text(stringResource(id = R.string.username_taken), color = ZyvoraRose)
                        UsernameAvailability.Checking -> Text(stringResource(id = R.string.username_checking))
                        is UsernameAvailability.Invalid -> Text(status.message, color = ZyvoraRose)
                        UsernameAvailability.Idle -> usernameError?.let { Text(it) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_username_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 200) bio = it },
                label = { Text(stringResource(id = R.string.field_bio)) },
                supportingText = { Text("${bio.length}/200") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_bio_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = website,
                onValueChange = { if (it.length <= 200) website = it },
                label = { Text(stringResource(id = R.string.field_website)) },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                isError = websiteError != null,
                supportingText = websiteError?.let { err -> { Text(err) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_website_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(id = R.string.field_gender),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GenderOption.entries.forEach { option ->
                        FilterChip(
                            selected = selectedGender == option.storageValue,
                            onClick = { selectedGender = option.storageValue },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = dateOfBirth.ifBlank { stringResource(id = R.string.field_dob_hint) },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(id = R.string.field_dob)) },
                    leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                    trailingIcon = {
                        if (dateOfBirth.isNotEmpty()) {
                            IconButton(onClick = { dateOfBirth = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(id = R.string.cd_clear_date))
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(end = if (dateOfBirth.isNotEmpty()) 52.dp else 0.dp)
                        .clickable { showDatePicker = true }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            ZyvoraSurfaceCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = ZyvoraViolet)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.field_private_account),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(id = R.string.field_private_account_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = privateAccount,
                        onCheckedChange = { privateAccount = it }
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            ZyvoraGradientButton(
                text = stringResource(id = R.string.edit_profile_save),
                enabled = canSave,
                isLoading = isSaving,
                onClick = {
                    viewModel.updateProfile(
                        previousUsername = account.username,
                        fullName = fullName,
                        newUsername = username,
                        bio = bio,
                        website = website,
                        gender = selectedGender,
                        dateOfBirth = dateOfBirth,
                        privateAccount = privateAccount,
                        onSuccess = onNavigateBack
                    )
                },
                modifier = Modifier.testTag("edit_profile_save_button")
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
