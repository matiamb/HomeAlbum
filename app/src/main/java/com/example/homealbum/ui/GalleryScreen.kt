package com.example.homealbum.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.homealbum.R
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.homealbum.model.GALLERY_GRID_COLUMNS
import com.example.homealbum.model.GalleryItem
import com.example.homealbum.model.MediaItem
import com.example.homealbum.model.ServerConnectionStatus
import com.example.homealbum.model.UploadStatus
import com.example.homealbum.model.WorkState
import com.example.homealbum.ui.components.BaseTooltip
import com.example.homealbum.ui.components.GalleryFastScrollbar
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.Q)
@Composable
fun GalleryScreen(
    galleryViewModel: GalleryViewModel,
    onSettingsFabClicked: () -> Unit,
    onImageClicked: (Int) -> Unit,
    onSmallFabClicked: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier
){
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState() )
    val galleryUiState = galleryViewModel.galleryUiState.collectAsState()
    val context = LocalContext.current
    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {result ->
        if (result.resultCode == Activity.RESULT_OK){
            galleryViewModel.removeThrashedPhotoFromUi(galleryUiState.value.multipleSelectionSet)
            galleryViewModel.removeMediaFromServer(galleryUiState.value.multipleSelectionSet)
            galleryViewModel.deleteMediaFileFromDb(galleryUiState.value.multipleSelectionSet)
            galleryViewModel.loadPhotos()
            galleryViewModel.clearMultipleSelectionSet()
        }
    }
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GalleryTopBar(
                scrollBehavior,
                galleryUiState.value,
                onServerCheckClick = {galleryViewModel.checkServerConnection()}
            )
                 },
        floatingActionButton = {
            if (galleryUiState.value.multipleSelectionSet.isNotEmpty()){
                FabButtonsColumn(
                    onDeleteClicked = {
                        galleryViewModel.requestTrashPhoto(){ intentSenderRequest ->
                            deleteLauncher.launch(intentSenderRequest)
                        }
                    },
                    onUploadClicked = {
                        galleryViewModel.startMultipleUpload()
                    },
                    onShareClicked = {
                        sharePhoto(context, galleryUiState.value.multipleSelectionSet)
                        galleryViewModel.clearMultipleSelectionSet()
                    },
                    onClearSelectionClicked = {
                        galleryViewModel.clearMultipleSelectionSet()
                    }
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q){
                        with(sharedTransitionScope){
                            BaseTooltip(
                                tooltipText = stringResource(R.string.tooltip_open_trash_can),
                                composable = {
                                    SmallFloatingActionButton(
                                        onClick = onSmallFabClicked,
                                        modifier = Modifier
                                            .padding(bottom = 4.dp)
                                            .sharedBounds(
                                                sharedContentState = rememberSharedContentState(
                                                    key = "trash-screen"
                                                ),
                                                animatedVisibilityScope = animatedVisibilityScope
                                            )
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.outline_recycling_24),
                                            contentDescription = stringResource(R.string.trash_can_icon_string)
                                        )
                                    }
                                }
                            )
                        }
                    }
                    SettingsFab(
                        onSettingsFabClicked,
                        sharedTransitionScope,
                        animatedVisibilityScope
                    )
                }

            }
        },
    ) { innerPadding ->
        val context = LocalContext.current

        val requiredPermissions = if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }
        val permissionToRequest =
            requiredPermissions + Manifest.permission.ACCESS_MEDIA_LOCATION

        var hasRequestedOptionalLocation by remember { mutableStateOf(false) }

        var hasRequiredPermission by remember {
            mutableStateOf(
                requiredPermissions.all { permission ->
                    ContextCompat.checkSelfPermission(
                        context,
                        permission
                    ) == PackageManager.PERMISSION_GRANTED
                }
            )
        }
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions(),
        ){
            hasRequiredPermission = requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }
            if (hasRequiredPermission) {
                galleryViewModel.loadPhotos()
            }
        }

        LaunchedEffect(hasRequiredPermission) {
            if (!hasRequiredPermission){
                permissionLauncher.launch(permissionToRequest)
            } else if (
                !hasRequestedOptionalLocation &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_MEDIA_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                hasRequestedOptionalLocation = true
                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_MEDIA_LOCATION))
            }
        }
        LaunchedEffect(Unit) {
            galleryViewModel.toastMessage.collect { message ->
                Toast.makeText(context, message.message, Toast.LENGTH_LONG).show()
            }
        }
        if(hasRequiredPermission) {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                if (galleryUiState.value.hasActiveWork) {
                    WorkInProgressCard(
                        syncState = galleryUiState.value.syncState,
                        uploadState = galleryUiState.value.uploadState,
                        onCancelClicked = { galleryViewModel.cancelActiveWork() }
                    )
                }
                GalleryGrid(
                    galleryUiState = galleryUiState.value,
                    onImageClicked = { index, uri ->
                        if (galleryUiState.value.multipleSelectionSet.isEmpty()) {
                            onImageClicked(index)
                        } else {
                            galleryViewModel.multipleSelection(uri)
                        }
                    },
                    onImageLongClick = { uri ->
                        galleryViewModel.multipleSelection(uri)
                    },
                    onRefresh = { galleryViewModel.loadPhotos() },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                RequestPermissionFab(
                    onRequestPermissionClicked = {
                        openPermissionSettings(context)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.Q)
@Composable
private fun GalleryGrid(
    galleryUiState: GalleryUiState,
    onImageClicked: (Int, Uri) -> Unit,
    onImageLongClick: (Uri) -> Unit,
    onRefresh: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier
){
    val gridState = rememberLazyGridState()
    val scrollbarBottomPadding by animateDpAsState(
        targetValue = when {
            galleryUiState.multipleSelectionSet.isNotEmpty() -> 220.dp
            Build.VERSION.SDK_INT > Build.VERSION_CODES.Q -> 132.dp
            else -> 88.dp
        },
        label = "scrollbarBottomPadding"
    )
    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = galleryUiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(GALLERY_GRID_COLUMNS),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(
                    items = galleryUiState.galleryItems,
                    key = { item ->
                        when(item){
                            is GalleryItem.DateHeader -> "header-${item.date}"
                            is GalleryItem.Photo -> item.mediaItem.uri
                        }
                    },
                    span = { item ->
                        when (item) {
                            is GalleryItem.DateHeader -> GridItemSpan(maxLineSpan)
                            is GalleryItem.Photo -> GridItemSpan(1)
                        }
                    },
                    contentType = { item ->
                        when (item) {
                            is GalleryItem.DateHeader -> "date_header"
                            is GalleryItem.Photo -> "photo"
                        }
                    }
                )
                { item ->
                    when (item) {
                        is GalleryItem.DateHeader -> {
                            Text(
                                text = item.date.format(
                                    DateTimeFormatter.ofPattern("dd MMMM yyyy")
                                ),
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }

                        is GalleryItem.Photo -> {
                            ImageThumbnail(
                                mediaItem = item.mediaItem,
                                isSelected = item.mediaItem.uri in galleryUiState.multipleSelectionSet,
                                index = item.originalIndex,
                                onImageClicked = onImageClicked,
                                onImageLongClick = onImageLongClick,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        }
                    }
                }
            }
        }
        GalleryFastScrollbar(
            gridState = gridState,
            rowAnchors = galleryUiState.rowAnchors,
            bottomPadding = scrollbarBottomPadding,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
fun SettingsFab(
    onSettingsFabClicked: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier
){
    with(sharedTransitionScope){
        FloatingActionButton(
            onClick = onSettingsFabClicked,
            modifier = modifier
                .padding(top = 4.dp)
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(
                        key = "settings-screen"
                    ),
                    animatedVisibilityScope = animatedVisibilityScope
                )
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = stringResource(R.string.settings_fab_string)
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun GalleryTopBar(
    scrollBehavior: TopAppBarScrollBehavior,
    uiState: GalleryUiState,
    onServerCheckClick: () -> Unit,
    modifier: Modifier = Modifier
){
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium
            )
        },
        navigationIcon = {
            Image(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = ""
            )
        },
        actions = {
            if (uiState.multipleSelectionSet.isNotEmpty()){
                Text(
                    text = uiState.multipleSelectionSet.size.toString(),
                    modifier = Modifier.padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            } else {
                BaseTooltip(
                    tooltipText = stringResource(R.string.tooltip_check_server_connection),
                    composable = {
                        IconButton(
                            onClick = onServerCheckClick
                        ) {
                            when(uiState.serverConnectionStatus){
                                ServerConnectionStatus.CHECKING -> {
                                    CircularProgressIndicator()
                                }
                                ServerConnectionStatus.CONNECTED -> {
                                    Icon(
                                        painterResource(R.drawable.outline_computer_24),
                                        contentDescription = "",
                                        tint = Color(0xff2eef68)
                                    )
                                }
                                ServerConnectionStatus.FAILED -> {
                                    Icon(
                                        painterResource(R.drawable.outline_mimo_disconnect_24),
                                        contentDescription = "",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                )
            }
        },
        scrollBehavior = scrollBehavior,
        modifier = modifier
    )
}

@Composable
fun RequestPermissionFab(
    onRequestPermissionClicked: () -> Unit,
    modifier: Modifier = Modifier
){
    FloatingActionButton(
        onRequestPermissionClicked,
        modifier = modifier.padding(8.dp)
    ) {
        Text(
            text = stringResource(R.string.request_permission_fab),
            modifier = Modifier.padding(8.dp)
        )
    }
}
@RequiresApi(Build.VERSION_CODES.Q)
@Composable
fun ImageThumbnail(
    mediaItem: MediaItem,
    isSelected: Boolean,
    index: Int,
    onImageClicked: (Int, Uri) -> Unit,
    onImageLongClick: (Uri) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier
){
    val thumbnail = if (mediaItem.isVideo){
        mediaItem.thumbnail
    } else {
        mediaItem.uri
    }
    val context = LocalContext.current
    val imageKey = "media-$index-${mediaItem.uri}"
    val imageRequest = remember(thumbnail,imageKey ){
        ImageRequest.Builder(context)
            .data(thumbnail)
            .size(300, 300)
            .memoryCacheKey(imageKey)
            .build()
    }
    val haptic = LocalHapticFeedback.current
    val selectedPadding by animateDpAsState(
        targetValue = if (isSelected){
            8.dp
        } else {
            0.dp
        }
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        with(sharedTransitionScope) {
            AsyncImage(
                model = imageRequest,
                contentDescription = "",
                modifier = Modifier
                    .height(150.dp)
                    .combinedClickable(
                        enabled = true,
                        onClick = { onImageClicked(index, mediaItem.uri) },
                        onLongClick = {
                            haptic.performHapticFeedback(
                                hapticFeedbackType = HapticFeedbackType.LongPress
                            )
                            onImageLongClick(mediaItem.uri)
                        }
                    )
                    .padding(selectedPadding)
                    .sharedElement(
                        sharedContentState = rememberSharedContentState(
                            key = "media-$index"
                        ),
                        animatedVisibilityScope = animatedVisibilityScope
                    ),
                contentScale = ContentScale.Crop
            )
            when(mediaItem.uploadStatus){
                UploadStatus.PENDING -> {
                    Icon(
                        painterResource(R.drawable.outline_schedule_24),
                        contentDescription = "",
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
                UploadStatus.UPLOADING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
                UploadStatus.UPLOADED -> {

                }
                UploadStatus.FAILED -> {
                    Icon(
                        painterResource(R.drawable.outline_cloud_alert_24),
                        contentDescription = "",
                        modifier = Modifier.align(Alignment.TopEnd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                UploadStatus.NOT_UPLOADED -> {
                    Icon(
                        painterResource(R.drawable.outline_cloud_off_24),
                        contentDescription = "",
                        modifier = Modifier.align(Alignment.TopEnd),
                        tint = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
            if (mediaItem.isVideo) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = ""
                )
            }
            if (isSelected) {
                Icon(
                    painterResource(R.drawable.baseline_check_circle_24),
                    contentDescription = "",
                    modifier = Modifier.align(Alignment.BottomEnd),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
@Composable
fun FabButtonsColumn(
    onDeleteClicked: () -> Unit,
    onUploadClicked: () -> Unit,
    onShareClicked: () -> Unit,
    onClearSelectionClicked: () -> Unit,
    modifier: Modifier = Modifier
){
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        SmallFloatingActionButton(
            onClick = onDeleteClicked
        ) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = stringResource(R.string.delete_icon_string)
            )
        }
        SmallFloatingActionButton(
            onClick = onShareClicked
        ) {
            Icon(
                Icons.Filled.Share,
                contentDescription = stringResource(R.string.share_icon_string)
            )
        }
        BaseTooltip(
            tooltipText = stringResource(R.string.tooltip_upload_to_server),
            composable = {
                SmallFloatingActionButton(
                    onClick = onUploadClicked
                ) {
                    Icon(
                        painterResource(R.drawable.outline_cloud_upload_24),
                        contentDescription = stringResource(R.string.upload_icon_string)
                    )
                }
            }
        )

        FloatingActionButton(
            onClick = onClearSelectionClicked,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Clear,
                contentDescription = stringResource(R.string.clear_selection_icon_string)
            )
        }
    }
}
@Composable
fun WorkInProgressCard(
    syncState: WorkState,
    uploadState: WorkState,
    onCancelClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSyncActive = syncState != WorkState.IDLE
    val isUploadActive = uploadState != WorkState.IDLE
    val isAnyRunning = syncState == WorkState.RUNNING || uploadState == WorkState.RUNNING
    val messageRes = when {
        isSyncActive && isUploadActive -> {
            if (isAnyRunning) R.string.sync_and_upload_in_progress_card_msg
            else R.string.sync_and_upload_queued_card_msg
        }
        isSyncActive -> {
            if (syncState == WorkState.RUNNING) R.string.sync_in_progress_card_msg
            else R.string.sync_queued_card_msg
        }
        else -> {
            if (uploadState == WorkState.RUNNING) R.string.upload_in_progress_card_msg
            else R.string.upload_queued_card_msg
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            if (isAnyRunning) {
                CircularProgressIndicator()
            } else {
                Icon(
                    painter = painterResource(R.drawable.outline_schedule_24),
                    contentDescription = null
                )
            }
            Text(
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCancelClicked) {
                Text(text = stringResource(R.string.cancel_btn))
            }
        }
    }
}

private fun openPermissionSettings(context: Context){
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    context.startActivity(intent)
}
private fun sharePhoto(context: Context, uriSet: Set<Uri>){
    val uriArray = ArrayList(uriSet)
    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND_MULTIPLE
        putExtra(Intent.EXTRA_STREAM, uriArray)
        type = "*/*"
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
    }
    val appChooser = Intent.createChooser(shareIntent, "Share on...")
    context.startActivity(appChooser)
}

@Preview(showSystemUi = false)
@Composable
private fun RequestPermissionPreview(){
    RequestPermissionFab(
        onRequestPermissionClicked = {}
    )
}
@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun GalleryTopBarPreview(){
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState() )
    GalleryTopBar(
        scrollBehavior = scrollBehavior,
        uiState = GalleryUiState(serverConnectionStatus = ServerConnectionStatus.CONNECTED),
        onServerCheckClick = {}
    )
}

@Preview
@Composable
private fun WorkInProgressCardSyncPreview() {
    WorkInProgressCard(
        syncState = WorkState.RUNNING,
        uploadState = WorkState.IDLE,
        onCancelClicked = {}
    )
}

@Preview
@Composable
private fun WorkInProgressCardUploadPreview() {
    WorkInProgressCard(
        syncState = WorkState.IDLE,
        uploadState = WorkState.RUNNING,
        onCancelClicked = {}
    )
}

@Preview
@Composable
private fun WorkInProgressCardQueuedPreview() {
    WorkInProgressCard(
        syncState = WorkState.IDLE,
        uploadState = WorkState.QUEUED,
        onCancelClicked = {}
    )
}
