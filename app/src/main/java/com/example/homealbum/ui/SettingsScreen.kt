package com.example.homealbum.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.homealbum.R
import com.example.homealbum.model.DiskSpace
import com.example.homealbum.model.ServerConnectionStatus
import com.example.homealbum.model.UserSettings

@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    onBackFabPressed: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
){
    var isNavigating by remember { mutableStateOf(false) }
    val settingsState = settingsViewModel.userSettings.collectAsState()
    val settingsUiState = settingsViewModel.settingsUiState.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        settingsViewModel.toastMessage.collect { message ->
            Toast.makeText(
                context,
                message.message,
                Toast.LENGTH_LONG
            ).show()
        }
    }
    with(sharedTransitionScope){
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        if (!isNavigating){
                            isNavigating = true
                            onBackFabPressed()
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        ) {innerPadding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(
                            key = "settings-screen"
                        ),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingItemCard(
                        settingsState = settingsState.value,
                        settingsUiState = settingsUiState.value,
                        onBackupSwitched = { value ->
                            settingsViewModel.saveBackupEnabled(value)
                        },
                        onMobileDataSwitched = { value ->
                            settingsViewModel.saveMobileDataUpload(value)
                        },
                        onSaveClicked = { textIp, textFolderName ->
                            settingsViewModel.saveServerSettings(textIp, textFolderName)
                        },
                        onAutoUploadSwitched = { value ->
                            settingsViewModel.saveAutomaticBackup(value)
                        },
                        modifier = Modifier.weight(3f)
                    )
                    DevInfoCard(
                        modifier = Modifier
                    )
                }
            }

        }
    }

}
@Composable
fun SettingItemCard(
    settingsState: UserSettings,
    settingsUiState: SettingsUiState,
    onBackupSwitched: (Boolean) -> Unit,
    onMobileDataSwitched: (Boolean) -> Unit,
    onSaveClicked: (String, String) -> Unit,
    onAutoUploadSwitched: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var textIp by remember(settingsState.serverIp) { mutableStateOf(settingsState.serverIp) }
    var textFolderName by remember(settingsState.serverFolderName) { mutableStateOf(settingsState.serverFolderName) }
    val haptic = LocalHapticFeedback.current
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        elevation = CardDefaults.cardElevation(16.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = ""
            )
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.displayLarge
            )
            OptionSwitch(
                optionText = R.string.enable_local_server_backup,
                checked = settingsState.isBackupEnabled,
                onCheckedChange = {value ->
                    haptic.performHapticFeedback(
                        hapticFeedbackType = HapticFeedbackType.ToggleOn
                    )
                    onBackupSwitched(value)
                }
            )
            if (settingsState.isBackupEnabled){
                OptionSwitch(
                    optionText = R.string.switch_enable_automatic_uploads,
                    checked = settingsState.isAutomaticBackupEnabled,
                    onCheckedChange = { value ->
                        haptic.performHapticFeedback(
                            hapticFeedbackType = HapticFeedbackType.ToggleOn
                        )
                        onAutoUploadSwitched(value)
                    }
                )
            }
            OptionSwitch(
                optionText = R.string.allow_upload_using_mobile_data,
                checked = settingsState.allowUploadMobileData,
                onCheckedChange = {value ->
                    haptic.performHapticFeedback(
                        hapticFeedbackType = HapticFeedbackType.ToggleOn
                    )
                    onMobileDataSwitched(value)
                }
            )
            TextField(
                value = textIp,
                onValueChange = { newText -> textIp = newText},
                label = {
                    Text(
                        text = stringResource(R.string.please_enter_the_server_ip)
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.example_ip_msg)
                    )
                },
                trailingIcon = {
                    if (!settingsState.isBackupEnabled){

                    } else {
                        when(settingsUiState.serverConnectionStatus){
                            ServerConnectionStatus.CHECKING ->{
                                CircularProgressIndicator()
                            }
                            ServerConnectionStatus.CONNECTED -> {
                                Icon(
                                    painter = painterResource(R.drawable.outline_computer_24),
                                    contentDescription = "",
                                    tint = Color(0xff2eef68)
                                )
                            }
                            ServerConnectionStatus.FAILED -> {
                                Icon(
                                    painter = painterResource(R.drawable.outline_mimo_disconnect_24),
                                    contentDescription = "",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                },
                enabled = settingsState.isBackupEnabled,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )
            TextField(
                value = textFolderName,
                onValueChange = { newText -> textFolderName = newText},
                label = {
                    Text(
                        text = stringResource(R.string.please_enter_the_folder_name)
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.example_folder_msg)
                    )
                },
                enabled = settingsState.isBackupEnabled,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            when{
                !settingsState.isBackupEnabled -> {

                }
                settingsUiState.isChecking -> {
                    CircularProgressIndicator()
                }
                settingsUiState.serverConnectionStatus == ServerConnectionStatus.CONNECTED && !settingsUiState.isChecking -> {
                    if (settingsUiState.serverDiskSpace.totalSpaceBytes == 0.0){
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = ""
                        )
                    } else {
                        ServerStorageItem(settingsUiState)
                    }
                }
                else -> {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = ""
                    )
                }
            }

            Button(
                onClick = {
                    onSaveClicked(textIp, textFolderName)
                },
                enabled = settingsState.isBackupEnabled && !settingsUiState.isChecking
            ) {
                if (settingsUiState.isChecking){
                    Text(
                        text = stringResource(R.string.checking_btn)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.save_btn)
                    )
                }
            }
        }
    }
}
@Composable
fun OptionSwitch(
    optionText: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
)
{
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(optionText)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = {
                if (checked) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = ""
                    )
                }
            }
        )
    }
}
@Composable
fun ServerStorageItem(
    settingsUiState: SettingsUiState,
    modifier: Modifier = Modifier
    ){
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.settings_storage_title),
            fontWeight = FontWeight.Bold
        )
        val diskSpacePercentage = (settingsUiState.serverDiskSpace.usedSpaceBytes/settingsUiState.serverDiskSpace.totalSpaceBytes).toFloat()
        if (diskSpacePercentage >= 0.9f){
            LinearProgressIndicator(
                progress = { diskSpacePercentage },
                modifier = Modifier
                    .height(12.dp)
                    .fillMaxWidth(),
                color = MaterialTheme.colorScheme.error
            )
        } else {
            LinearProgressIndicator(
                progress = { diskSpacePercentage },
                modifier = Modifier
                    .height(12.dp)
                    .fillMaxWidth()
            )
        }
        Text(
            text = "${settingsUiState.serverDiskSpace.availableSpaceBytes}GB "+ stringResource(R.string.storage_text_free_of) + "${settingsUiState.serverDiskSpace.totalSpaceBytes}GB"
        )
    }
}
@Composable
fun DevInfoCard(
    modifier: Modifier = Modifier
){
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        elevation = CardDefaults.cardElevation(16.dp)
    ) {
        val annotatedStringGh = buildAnnotatedString {
            withLink(
                LinkAnnotation.Url(
                    url = stringResource(R.string.github_link)
                ),
                { append(stringResource(R.string.github_string)) }
            )
        }
        val annotatedStringLi = buildAnnotatedString {
            withLink(
                LinkAnnotation.Url(
                    url = stringResource(R.string.linkedin_link)
                ),
                { append(stringResource(R.string.linkedin_string)) }
            )
        }
        val context = LocalContext.current
        val appVersion = remember(context) { context.getAppVersionName() ?: "" }
        Row(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = stringResource(R.string.app_name)
            )
            Column() {
                Text(
                    text = stringResource(R.string.developed_by_mati_ambrosi),
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.github_invertocat_black),
                        contentDescription = "",
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = annotatedStringGh,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        painterResource(R.drawable.outline_link_2_24),
                        contentDescription = "",
                        modifier = Modifier.size(16.dp)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.linkedin_svgrepo_com),
                        contentDescription = "",
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = annotatedStringLi,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        painterResource(R.drawable.outline_link_2_24),
                        contentDescription = "",
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "HomeAlbum version: $appVersion",
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

    }
}
fun Context.getAppVersionName(): String? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(0)
            ).versionName
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName
        }
    } catch (e: Exception) {
        "Unknown"
    }
}
@Preview(showSystemUi = true)
@Composable
private fun SettingsScreenPreview(){
    val settingsState = UserSettings("","", false, false, false)
    val settingsUiState = SettingsUiState(
        serverConnectionStatus = ServerConnectionStatus.CONNECTED,
        serverDiskSpace = DiskSpace(1.0, availableSpaceBytes = 0.1, usedSpaceBytes = 0.9))
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        SettingItemCard(
            settingsState = settingsState,
            settingsUiState = settingsUiState,
            onBackupSwitched = {},
            onMobileDataSwitched = {},
            onAutoUploadSwitched = {},
            onSaveClicked = {textIp, folderName ->},
            modifier = Modifier.weight(3f)
        )
        DevInfoCard()
    }

}
@Preview
@Composable
private fun DevInfoCardPreview(){
    DevInfoCard()
}
