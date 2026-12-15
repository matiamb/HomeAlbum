package com.example.homealbum.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.homealbum.R
import com.example.homealbum.data.hasMediaLocationPermission
import com.example.homealbum.model.UploadStatus
import com.example.homealbum.ui.components.BaseTooltip

@Composable
fun ImageScreen(
    galleryViewModel: GalleryViewModel,
    initialPageIndex: Int,
    onBackFabClicked: () -> Unit,
    onLastPhotoDeleted: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier
){
    val uiState = galleryViewModel.galleryUiState.collectAsState()
    val openAlertDialog = remember{mutableStateOf(false)}
    val safeInitialPage = minOf(initialPageIndex, uiState.value.photoList.size - 1)
    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = {uiState.value.photoList.size}
    )
    val context = LocalContext.current
    var isZoomed by remember { mutableStateOf(false) }
    var hasLocationPermission by remember {
        mutableStateOf(hasMediaLocationPermission(context))
    }
    val currentMediaItem = uiState.value.photoList.getOrNull(pagerState.settledPage)
    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {result ->
        if (result.resultCode == Activity.RESULT_OK){
            val currentUri = uiState.value.photoList[pagerState.currentPage].uri
            val photoCount = uiState.value.photoList.size
            if (photoCount == 1){
                galleryViewModel.removeThrashedPhotoFromUi(setOf(currentUri))
                galleryViewModel.removeMediaFromServer(setOf(currentUri))
                galleryViewModel.deleteMediaFileFromDb(setOf(currentUri))
                onLastPhotoDeleted()
                galleryViewModel.loadPhotos()
            } else {
                galleryViewModel.removeThrashedPhotoFromUi(setOf(currentUri))
                galleryViewModel.removeMediaFromServer(setOf(currentUri))
                galleryViewModel.deleteMediaFileFromDb(setOf(currentUri))
                galleryViewModel.loadPhotos()
            }
        }
    }
    LaunchedEffect(Unit) {
        galleryViewModel.toastMessage.collect { message ->
            Toast.makeText(context, message.message, Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(currentMediaItem?.uri, hasLocationPermission) {
        if (hasLocationPermission && currentMediaItem != null) {
            galleryViewModel.resolveLocationIfNeeded(currentMediaItem)
        }
    }
    Scaffold(
        bottomBar = { BottomToolbar(
            uiState = uiState.value,
            onDeleteClicked = {
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.R){
                    openAlertDialog.value = true
                }else{
                    val currentUri = uiState.value.photoList[pagerState.currentPage].uri
                    galleryViewModel.requestTrashPhoto(currentUri){ intentSenderRequest ->
                        deleteLauncher.launch(intentSenderRequest)
                    }
                }
                              },
            onSharedClicked = {
                val currentUri = uiState.value.photoList[pagerState.currentPage].uri
                sharePhoto(context =context, uri = currentUri )
                              },
            onBackFabClicked = onBackFabClicked,
            checkPhotoIsUploaded = {
                galleryViewModel.triggerSync()
            },
            onUploadClicked = {
                val currentUri = uiState.value.photoList[pagerState.currentPage].uri
                galleryViewModel.uploadPhoto(currentUri)
            },
            pagerState = pagerState
        ) },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ImageRoll(
                uiState.value,
                pagerState,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                onZoomChanged = { zoomed -> isZoomed = zoomed },
                modifier = Modifier.fillMaxSize()
            )
            ImageTopMetadataOverlay(
                locationLabel = currentMediaItem?.locationLabel?.takeIf { hasLocationPermission },
                serverFolder = currentMediaItem
                    ?.takeIf { it.uploadStatus == UploadStatus.UPLOADED }
                    ?.serverFolder,
                visible = !isZoomed,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
            )
            if (openAlertDialog.value) {
                val currentUri = uiState.value.photoList[pagerState.currentPage]
                ConfirmDeleteDialog(
                    onDismissClicked = {
                        openAlertDialog.value = false
                    },
                    onConfirmClicked = {
                        //TODO This action crashes the app when trying to delete
                        //galleryViewModel.requestTrashPhoto(currentUri){}
                    }
                )
            }
        }
    }
}


@Composable
fun ImageRoll(
    uiState: GalleryUiState,
    pagerState: PagerState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onZoomChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
){
    var scale by remember { mutableFloatStateOf(1f)}
    var offset by remember { mutableStateOf(Offset.Zero) }
    var isZoomed by remember { mutableStateOf(false) }
    with(sharedTransitionScope){
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isZoomed,
            modifier = modifier
                .fillMaxSize()
                .background(color = Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 3f)
                        val maxPanX = (size.width * (scale - 1)) / 2
                        val maxPanY = (size.height * (scale - 1)) / 2
                        offset = Offset(
                            x = (offset.x + pan.x * scale).coerceIn(-maxPanX, maxPanX),
                            y = (offset.y + pan.y * scale).coerceIn(-maxPanY, maxPanY)
                        )
                    }
                }
        ) { page ->
            val mediaItem = uiState.photoList[page]
            val isCurrentPage = pagerState.settledPage == page
            val animatedScale by animateFloatAsState(targetValue = scale, label = "scale")
            val animatedOffset by animateOffsetAsState(targetValue = offset, label = "offset")
            val context = LocalContext.current
            val imageKey = "media-$page-${mediaItem.uri}"
            val fullImageKey = "media-${mediaItem.uri}"
            val imageRequest = remember(mediaItem.uri, imageKey, fullImageKey) {
                ImageRequest.Builder(context)
                    .data(mediaItem.uri)
                    .placeholderMemoryCacheKey(imageKey)
                    .memoryCacheKey(fullImageKey)
                    .build()
            }
            val asyncImageModifier = if (isCurrentPage){
                Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = animatedScale,
                        scaleY = animatedScale,
                        translationX = animatedOffset.x,
                        translationY = animatedOffset.y
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2f
                                    val targetOffsetX = (size.width / 2 - it.x) * scale
                                    val targetOffsetY = (size.height / 2 - it.y) * scale
                                    offset = Offset(targetOffsetX, targetOffsetY)
                                }
                            }
                        )
                    }
                    .sharedElement(
                        sharedContentState = rememberSharedContentState
                            (
                            key = "media-$page"
                        ),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
            } else {
                Modifier
            }
            LaunchedEffect(scale) {
                isZoomed = scale > 1f
                onZoomChanged(isZoomed)
            }
            if (mediaItem.isVideo){
                VideoPlayer(
                    uri = mediaItem.uri,
                    isPlaying = isCurrentPage,
                    modifier = Modifier.sharedElement(sharedContentState = rememberSharedContentState
                        (
                        key = "media-$page"
                    ),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                )
            } else {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "",
                    modifier = asyncImageModifier
                    ,contentScale = ContentScale.Fit
                )
            }
        }
    }

}

@Composable
fun BottomToolbar(
    uiState: GalleryUiState,
    onDeleteClicked: () -> Unit,
    onSharedClicked: () -> Unit,
    onBackFabClicked: () -> Unit,
    onUploadClicked: () -> Unit,
    checkPhotoIsUploaded: () -> Unit,
    pagerState: PagerState,
    modifier: Modifier = Modifier
){
    BottomAppBar(
        actions = {
            IconButton(onClick = onDeleteClicked) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete_file_icon_desc)
                )
            }
            IconButton(onClick = onSharedClicked) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = stringResource(R.string.share_file_icon_desc)
                )
            }
            BaseTooltip(
                tooltipText = stringResource(R.string.upload_file_icon_desc),
                composable = {
                    IconButton(onClick = onUploadClicked) {
                        Icon(
                            painterResource(R.drawable.outline_cloud_upload_24),
                            contentDescription = stringResource(R.string.upload_file_icon_desc)
                        )
                    }
                }
            )
            BaseTooltip(
                tooltipText = stringResource(R.string.check_if_file_is_in_the_server_icon_desc),
                composable = {
                    IconButton(
                        onClick = checkPhotoIsUploaded,
                        enabled = !uiState.syncInProgress
                    ) {
                        if (uiState.syncInProgress){
                            CircularProgressIndicator(modifier = Modifier.width(32.dp))
                        } else {
                            Icon(
                                painterResource(R.drawable.outline_cloud_sync_24),
                                stringResource(R.string.check_if_file_is_in_the_server_icon_desc)
                            )
                        }
                    }
                }
            )
            IconButton(onClick = {}, enabled = false) {
                val currentFile = uiState.photoList.getOrNull(pagerState.currentPage)
                when (currentFile?.uploadStatus) {
                     UploadStatus.UPLOADING-> {
                        CircularProgressIndicator(modifier = Modifier.width(32.dp))
                    }
                    UploadStatus.PENDING -> {
                        Icon(
                            painterResource(R.drawable.outline_schedule_24),
                            contentDescription = ""
                        )
                    }
                    UploadStatus.NOT_UPLOADED -> {
                        Icon(
                            painterResource(R.drawable.outline_cloud_off_24),
                            contentDescription = "",
                            tint = MaterialTheme.colorScheme.primaryContainer
                        )
                    }
                    UploadStatus.FAILED -> {
                        Icon(
                            painterResource(R.drawable.outline_cloud_alert_24),
                            contentDescription = "",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    UploadStatus.UPLOADED -> {
                        Icon(
                            painterResource(R.drawable.outline_cloud_done_24),
                            contentDescription = "",
                            tint = Color(0xff2eef68)
                        )
                    }
                    null -> {}
                }
            }
        },
        floatingActionButton = {
            var isNavigating by remember { mutableStateOf(false) }
            FloatingActionButton(
                onClick = {
                    if (!isNavigating){
                        isNavigating = true
                        onBackFabClicked()
                    }

                }
            ) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = stringResource(R.string.back_icon_string)
                )
            }
        },
        modifier = modifier
    )
}

@Composable
fun ConfirmDeleteDialog(
    modifier: Modifier = Modifier,
    onDismissClicked: () -> Unit,
    onConfirmClicked: () -> Unit
){
    AlertDialog(
        onDismissRequest = onDismissClicked,
        dismissButton = {
           TextButton(
               onClick = onDismissClicked
           ) {
               Text(
                   text = "Return"
               )
           }
                           },
        confirmButton = {
            TextButton(
                onClick = onConfirmClicked
            ) {
                Text(
                    text = "Delete"
                )
            }
        },
        title = {
            Text(
                text = "Confirm delete?"
            )
        },
        text = {
            Text(
                text = "This action cannot be undone"
            )
        },
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = ""
            )
        },
        modifier = modifier
    )
}
@Composable
fun VideoPlayer(
    uri: Uri,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
){
    val context = LocalContext.current
    val exoPlayer = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    val lifeCycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(isPlaying) {
        if (isPlaying){
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }
    DisposableEffect(lifeCycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver{ _, event ->
            when (event){
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    exoPlayer.play()
                }
                else -> {}
            }
        }
        lifeCycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifeCycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
/**
 * Floating translucent pill shown at the top of ImageScreen.
 * Structured as a general metadata overlay so Phase 2 can add a server folder badge here.
 */
@Composable
fun ImageTopMetadataOverlay(
    locationLabel: String?,
    visible: Boolean,
    serverFolder: String?,
    modifier: Modifier = Modifier
) {
    // Both null (unchecked/offline) and "" (checked, no GPS) stay hidden via isNullOrBlank().
    val showLocation = !locationLabel.isNullOrBlank()
    val showServerFolder = serverFolder != null
    AnimatedVisibility(
        visible = visible && (showLocation || showServerFolder),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {

                if (showLocation) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = locationLabel.orEmpty(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (showServerFolder) {
                    val folderText = serverFolder
                        ?.takeIf { it.isNotEmpty() }
                        ?: stringResource(R.string.homealbum_root_folder)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.server_folder_24px),
                            contentDescription = "",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = folderText,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun sharePhoto(context: Context, uri: Uri){
    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_STREAM, uri)
        type = "image/*"
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
    }
    val appChooser = Intent.createChooser(shareIntent, "Share on...")
    context.startActivity(appChooser)
}
@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ImageTopMetadataOverlayPreview() {
    ImageTopMetadataOverlay(
        locationLabel = "Buenos Aires, Argentina",
        serverFolder = "test/folder",
        visible = true,
        modifier = Modifier.padding(16.dp)
    )
}
@Preview
@Composable
private fun BottomToolbarPreview(){
    val fakeUiState = GalleryUiState(
        photoList = listOf(
            com.example.homealbum.model.MediaItem(
                "content://media/external/images/media/74".toUri(),
                false,
                0L,
                null,
                UploadStatus.NOT_UPLOADED))
    )
    BottomToolbar(
        uiState = fakeUiState,
        onDeleteClicked = {},
        onSharedClicked = {},
        onBackFabClicked = {},
        onUploadClicked = {},
        checkPhotoIsUploaded = {},
        pagerState = rememberPagerState(0, 0f, { 3 })
    )
}

@Preview(showSystemUi = true)
@Composable
private fun ConfirmDeleteDialogPreview(){
    ConfirmDeleteDialog(
        onDismissClicked = {},
        onConfirmClicked = {}
    )
}