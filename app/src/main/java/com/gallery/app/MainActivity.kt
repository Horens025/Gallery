package com.gallery.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import com.gallery.app.core.designsystem.GalleryTheme
import com.gallery.app.core.designsystem.GlassMaterial
import com.gallery.app.core.designsystem.LocalIsDarkTheme
import com.gallery.app.core.designsystem.LocalRefractiveBackdrop
import com.gallery.app.core.designsystem.LocalSurface
import com.gallery.app.core.designsystem.RefractiveBackdropState
import com.gallery.app.core.designsystem.RustGlassBackdrop
import com.gallery.app.core.designsystem.RustGlassSettings
import com.gallery.app.core.designsystem.RustGlassSettingsStore
import com.gallery.app.core.designsystem.RustGlassSurface
import com.gallery.app.core.designsystem.rememberIsDarkTheme
import com.gallery.app.core.designsystem.rustGlass
import com.gallery.app.core.icons.GalleryIcons
import com.gallery.app.core.motion.GallerySprings
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.RustTuning
import com.gallery.app.core.ui.BlurSourceContainer
import com.gallery.app.core.ui.FloatingDock
import com.gallery.app.core.ui.GlassSettingsSheet
import com.gallery.app.core.ui.InstallPermissionDialog
import com.gallery.app.core.ui.ProgressiveHeaderBackdrop
import com.gallery.app.core.ui.RustGlassToast
import com.gallery.app.core.ui.TimelineTopHeader
import com.gallery.app.core.ui.UpdateAvailableDialog
import com.gallery.app.core.update.AppUpdater
import com.gallery.app.core.update.UpdateCheckResult
import com.gallery.app.core.update.UpdatePrefs
import com.gallery.app.core.update.UpdateReleaseInfo
import com.gallery.app.data.db.RecentSearchEntity
import com.gallery.app.data.mediastore.MediaPermissions
import com.gallery.app.data.mediastore.MediaStoreOps
import com.gallery.app.data.repository.CollectionId
import com.gallery.app.data.repository.CollectionRepository
import com.gallery.app.data.repository.CollectionSummary
import com.gallery.app.data.repository.CollectionsSnapshot
import com.gallery.app.domain.model.GalleryDestination
import com.gallery.app.domain.model.MediaAccessState
import com.gallery.app.domain.model.MediaItem
import com.gallery.app.domain.model.ThemeMode
import com.gallery.app.domain.model.TimelineEntry
import com.gallery.app.domain.model.TimelineLayoutMode
import com.gallery.app.feature.collections.CollectionsScreen
import com.gallery.app.feature.collections.TrashScreen
import com.gallery.app.feature.editor.EditorScreen
import com.gallery.app.feature.search.SearchScreen
import com.gallery.app.feature.studio.StudioScreen
import com.gallery.app.feature.studio.StudioTool
import com.gallery.app.feature.timeline.TimelineMediaSurface
import com.gallery.app.feature.timeline.TimelineScreen
import com.gallery.app.feature.timeline.TimelineUiState
import com.gallery.app.feature.timeline.TimelineViewModel
import com.gallery.app.feature.viewer.ViewerScreen
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        preferHighestRefreshRate()

        val app = application as GalleryApp
        val viewModelFactory = TimelineViewModel.Factory(app.mediaRepository)

        setContent {
            var glassSettings by remember { mutableStateOf(app.cachedSettings) }
            val updateSettings: (RustGlassSettings) -> Unit = { updated ->
                glassSettings = updated
                app.updateCachedSettings(updated)
            }

            GalleryTheme(settings = glassSettings) {
                val timelineViewModel: TimelineViewModel = viewModel(factory = viewModelFactory)
                GalleryRoot(
                    app = app,
                    timelineViewModel = timelineViewModel,
                    glassSettings = glassSettings,
                    onGlassSettingsChange = updateSettings,
                    onCycleTheme = {
                        val next = when (glassSettings.themeMode) {
                            ThemeMode.SYSTEM -> ThemeMode.LIGHT
                            ThemeMode.LIGHT -> ThemeMode.DARK
                            ThemeMode.DARK -> ThemeMode.SYSTEM
                        }
                        updateSettings(glassSettings.copy(themeMode = next))
                    },
                )
            }
        }
    }

    /**
     * Requests the highest supported display refresh rate (e.g., 120Hz) matching the active
     * display resolution so LTPO/multi-res phones accept the mode without switching resolution.
     */
    private fun preferHighestRefreshRate() {
        try {
            val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val activeMode = currentDisplay?.mode
            val modes = currentDisplay?.supportedModes.orEmpty()
            val matchingResModes = if (activeMode != null) {
                modes.filter {
                    it.physicalWidth == activeMode.physicalWidth &&
                        it.physicalHeight == activeMode.physicalHeight
                }
            } else {
                modes.toList()
            }
            val bestMode = (if (matchingResModes.isNotEmpty()) matchingResModes else modes.toList())
                .maxByOrNull { it.refreshRate }
            if (bestMode != null) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        preferredRefreshRate = bestMode.refreshRate
                    }
                }
            }
        } catch (_: Throwable) {
            // Device manages refresh rate automatically.
        }
    }
}

private data class ActiveViewerState(
    val items: List<MediaItem>,
    val initialIndex: Int,
)

private enum class AlbumActionMode {
    COPY,
    MOVE,
}

@Composable
private fun GalleryRoot(
    app: GalleryApp,
    timelineViewModel: TimelineViewModel,
    glassSettings: RustGlassSettings,
    onGlassSettingsChange: (RustGlassSettings) -> Unit,
    onCycleTheme: () -> Unit,
) {
    val themeMode = glassSettings.themeMode
    var showSettingsSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by timelineViewModel.uiState.collectAsState()
    val hasMediaAccess = uiState.accessState == MediaAccessState.GRANTED_FULL ||
        uiState.accessState == MediaAccessState.GRANTED_PARTIAL
    // Re-subscribe whenever media access is granted/changed so ContentObserver is always registered
    // (fixes Collections staying empty on fresh install until a favourite triggers a refresh!).
    val collectionsSnapshot by remember(hasMediaAccess) {
        app.collectionRepository.observeCollections(
            activeMedia = timelineViewModel.uiState.map { it.sortedItems },
        )
    }.collectAsState(initial = CollectionsSnapshot(isLoading = hasMediaAccess))
    val recentSearches by remember {
        app.database.metaDao().observeRecentSearches().map { list -> list.map { it.query } }
    }.collectAsState(initial = emptyList())

    var activeDestination by remember { mutableStateOf(GalleryDestination.TIMELINE) }
    var activeCollection by remember { mutableStateOf<CollectionSummary?>(null) }
    var albumSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var dragSelectActive by remember { mutableStateOf(false) }
    var lastDragSelectEndMs by remember { mutableStateOf(0L) }
    var viewerState by remember { mutableStateOf<ActiveViewerState?>(null) }
    var editingItem by remember { mutableStateOf<MediaItem?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var albumActionMode by remember { mutableStateOf<AlbumActionMode?>(null) }
    var detailsDialogItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var dockVisible by remember { mutableStateOf(true) }
    var pendingManageMediaItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var undoTrashItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var undoTrashToken by remember { mutableIntStateOf(0) }
    var availableUpdate by remember { mutableStateOf<UpdateReleaseInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateDownloadProgress by remember { mutableStateOf(0f) }
    var updateErrorMsg by remember { mutableStateOf<String?>(null) }
    var showInstallPermissionDialog by remember { mutableStateOf(false) }

    fun triggerUpdateCheck(manual: Boolean) {
        val repo = BuildConfig.UPDATE_REPO
        if (repo.isBlank()) {
            if (manual) {
                scope.launch {
                    snackbarHostState.showSnackbar("Set your GitHub repo URL to enable auto-updates.")
                }
            }
            return
        }
        scope.launch {
            when (val res = AppUpdater.checkLatestRelease(repo, BuildConfig.VERSION_CODE)) {
                is UpdateCheckResult.Available -> {
                    UpdatePrefs.markCheckedNow(context)
                    updateErrorMsg = null
                    availableUpdate = res.release
                }
                UpdateCheckResult.UpToDate -> {
                    UpdatePrefs.markCheckedNow(context)
                    if (manual) snackbarHostState.showSnackbar("You're up to date (v${BuildConfig.VERSION_NAME})")
                }
                UpdateCheckResult.RateLimited -> {
                    if (manual) snackbarHostState.showSnackbar("GitHub rate limit reached. Try again later.")
                }
                UpdateCheckResult.NotConfigured -> {
                    if (manual) snackbarHostState.showSnackbar("Update repository not configured.")
                }
                is UpdateCheckResult.Error -> {
                    if (manual) snackbarHostState.showSnackbar(res.message)
                }
            }
        }
    }

    // Throttled startup update check (at most once every 4 hours, no-op until UPDATE_REPO is set)
    LaunchedEffect(Unit) {
        if (BuildConfig.UPDATE_REPO.isNotBlank() && UpdatePrefs.shouldCheckOnStartup(context)) {
            triggerUpdateCheck(manual = false)
        }
    }

    // Live filtered items for the currently open album (recomputes automatically after any change)
    val activeAlbumItems = remember(activeCollection, uiState.sortedItems, collectionsSnapshot.albumMediaMap) {
        val currentCol = activeCollection ?: return@remember emptyList()
        when (val cid = currentCol.id) {
            CollectionId.Favorites -> uiState.sortedItems.filter { it.isFavorite }
            CollectionId.Videos -> uiState.sortedItems.filter { it.isVideo }
            CollectionId.Camera -> uiState.sortedItems.filter { CollectionRepository.isCamera(it) }
            CollectionId.Screenshots -> uiState.sortedItems.filter { CollectionRepository.isScreenshot(it) }
            CollectionId.WhatsApp -> uiState.sortedItems.filter { CollectionRepository.isWhatsApp(it) }
            is CollectionId.Folder -> uiState.sortedItems.filter { it.bucketId == cid.bucketId }
            is CollectionId.CustomAlbum -> {
                val ids = collectionsSnapshot.albumMediaMap[cid.albumId].orEmpty()
                uiState.sortedItems.filter { it.id in ids }
            }
            CollectionId.Trash -> emptyList()
        }
    }

    // Clear album selection when leaving/switching albums, and prune deleted/moved IDs
    LaunchedEffect(activeCollection?.id) {
        albumSelectedIds = emptySet()
    }
    LaunchedEffect(activeAlbumItems) {
        if (albumSelectedIds.isNotEmpty()) {
            val validIds = activeAlbumItems.mapTo(HashSet(activeAlbumItems.size)) { it.id }
            val pruned = albumSelectedIds.filterTo(HashSet()) { it in validIds }
            if (pruned.size != albumSelectedIds.size) albumSelectedIds = pruned
        }
    }

    val isInAlbumGrid = activeCollection != null && activeCollection?.id != CollectionId.Trash
    val albumInSelection = isInAlbumGrid && albumSelectedIds.isNotEmpty()
    val effectiveSelectionMode = albumInSelection || (uiState.isSelectionMode && activeDestination == GalleryDestination.TIMELINE && activeCollection == null)

    fun currentSelectedItems(): List<MediaItem> {
        return if (isInAlbumGrid) {
            activeAlbumItems.filter { it.id in albumSelectedIds }
        } else {
            timelineViewModel.getSelectedItems()
        }
    }

    fun clearActiveSelection() {
        if (isInAlbumGrid) {
            albumSelectedIds = emptySet()
        } else {
            timelineViewModel.clearSelection()
        }
    }

    // Auto-dismiss the 5-second Undo bar after one-tap delete
    LaunchedEffect(undoTrashToken) {
        if (undoTrashItems.isNotEmpty()) {
            kotlinx.coroutines.delay(5000L)
            undoTrashItems = emptyList()
        }
    }

    // Hoisted scroll states so Timeline, Collections, and Studio preserve scroll positions across swipes
    val timelineGridState = rememberLazyGridState()
    val timelineListState = rememberLazyListState()
    val collectionsListState = rememberLazyListState()
    val studioListState = rememberLazyListState()
    var studioToolActive by remember { mutableStateOf(false) }

    // Tab order: 0 = Timeline, 1 = Collections, 2 = Studio.
    // Swiping finger right -> left advances to next tab; left -> right returns to previous tab.
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    // Keep FloatingDock selected tab synced when user finishes swiping between tabs
    LaunchedEffect(pagerState) {
        androidx.compose.runtime.snapshotFlow { pagerState.settledPage }
            .collect { settled ->
                val swipedDest = when (settled) {
                    0 -> GalleryDestination.TIMELINE
                    1 -> GalleryDestination.COLLECTIONS
                    else -> GalleryDestination.STUDIO
                }
                if (activeDestination != swipedDest) {
                    activeDestination = swipedDest
                    activeCollection = null
                    dockVisible = true
                }
            }
    }

    // Live root LayoutCoordinates of visible thumbnails; bounds computed lazily only on Viewer open/close
    val thumbnailCoords = remember { HashMap<Long, LayoutCoordinates>(128) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        timelineViewModel.onAccessStateChanged(MediaPermissions.checkAccessState(context))
    }

    var pendingFavoriteToggleIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val favoriteIntentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val toggledIds = pendingFavoriteToggleIds
            pendingFavoriteToggleIds = emptySet()
            viewerState?.let { vs ->
                if (toggledIds.isNotEmpty()) {
                    viewerState = vs.copy(
                        items = vs.items.map { item ->
                            if (item.id in toggledIds) item.copy(isFavorite = !item.isFavorite) else item
                        },
                    )
                }
            }
            timelineViewModel.refreshMedia()
            if (viewerState == null) {
                clearActiveSelection()
            }
        } else {
            pendingFavoriteToggleIds = emptySet()
        }
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            timelineViewModel.refreshMedia()
            timelineViewModel.clearSelection()
            viewerState = null
        }
    }

    LaunchedEffect(Unit) {
        timelineViewModel.onAccessStateChanged(MediaPermissions.checkAccessState(context))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                timelineViewModel.onAccessStateChanged(MediaPermissions.checkAccessState(context))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = albumInSelection && viewerState == null && editingItem == null && !searchOpen) {
        albumSelectedIds = emptySet()
    }
    BackHandler(enabled = uiState.isSelectionMode && activeCollection == null && viewerState == null && editingItem == null && !searchOpen) {
        timelineViewModel.clearSelection()
    }
    BackHandler(enabled = activeCollection != null && !albumInSelection && viewerState == null && editingItem == null && !searchOpen) {
        activeCollection = null
    }

    fun requestFavorite(item: MediaItem) {
        val nextFav = !item.isFavorite
        val sender = MediaStoreOps.createFavoriteIntentSender(context, listOf(item), nextFav)
        if (sender != null) {
            pendingFavoriteToggleIds = setOf(item.id)
            favoriteIntentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            scope.launch {
                app.collectionRepository.setFallbackFavorite(item.id, nextFav)
                viewerState?.let { vs ->
                    viewerState = vs.copy(
                        items = vs.items.map { if (it.id == item.id) it.copy(isFavorite = nextFav) else it },
                    )
                }
            }
        }
    }

    fun requestFavoriteBatch(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val targetFav = items.any { !it.isFavorite }
        val sender = MediaStoreOps.createFavoriteIntentSender(context, items, targetFav)
        if (sender != null) {
            pendingFavoriteToggleIds = items.mapTo(HashSet(items.size)) { it.id }
            favoriteIntentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            scope.launch {
                items.forEach { app.collectionRepository.setFallbackFavorite(it.id, targetFav) }
                clearActiveSelection()
                snackbarHostState.showSnackbar(
                    if (targetFav) "Added ${items.size} item(s) to Favorites" else "Removed ${items.size} item(s) from Favorites",
                )
            }
        }
    }

    fun launchSystemTrashConfirmation(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val sender = MediaStoreOps.createTrashIntentSender(context, items, trashed = true)
        if (sender != null) {
            intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            scope.launch {
                items.forEach { app.collectionRepository.moveToFallbackTrash(it) }
                clearActiveSelection()
                viewerState = null
                undoTrashItems = items
                undoTrashToken++
            }
        }
    }

    fun requestTrash(items: List<MediaItem>) {
        if (items.isEmpty()) return
        // Android 12+ with MANAGE_MEDIA granted: move directly to system Trash with no dialog + 5s Undo bar
        if (MediaPermissions.canManageMedia(context)) {
            scope.launch {
                val moved = MediaStoreOps.trashWithoutDialog(context, items, trashed = true)
                if (moved.isNotEmpty()) {
                    timelineViewModel.refreshMedia()
                    clearActiveSelection()
                    viewerState = null
                    undoTrashItems = moved
                    undoTrashToken++
                }
                val remaining = if (moved.size == items.size) emptyList() else items.filterNot { it in moved }
                if (remaining.isNotEmpty()) {
                    launchSystemTrashConfirmation(remaining)
                }
            }
            return
        }
        // Ask once on Android 12+ to explain why MANAGE_MEDIA enables one-tap delete
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !RustGlassSettingsStore.hasShownManageMediaPrompt(context)) {
            RustGlassSettingsStore.markManageMediaPromptShown(context)
            pendingManageMediaItems = items
            return
        }
        launchSystemTrashConfirmation(items)
    }

    fun undoLastTrash() {
        val toRestore = undoTrashItems
        if (toRestore.isEmpty()) return
        undoTrashItems = emptyList()
        scope.launch {
            if (MediaPermissions.canManageMedia(context)) {
                MediaStoreOps.trashWithoutDialog(context, toRestore, trashed = false)
                timelineViewModel.refreshMedia()
            } else {
                val sender = MediaStoreOps.createTrashIntentSender(context, toRestore, trashed = false)
                if (sender != null) {
                    intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
                } else {
                    toRestore.forEach { app.collectionRepository.restoreFromFallbackTrash(it.id) }
                }
            }
        }
    }

    fun requestRestore(item: MediaItem) {
        val sender = MediaStoreOps.createTrashIntentSender(context, listOf(item), trashed = false)
        if (sender != null) {
            intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            scope.launch { app.collectionRepository.restoreFromFallbackTrash(item.id) }
        }
    }

    fun requestPermanentDelete(items: List<MediaItem>) {
        if (items.isEmpty()) return
        val sender = MediaStoreOps.createDeleteIntentSender(context, items)
        if (sender != null) {
            intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            scope.launch {
                if (items.size == collectionsSnapshot.trashedItems.size) {
                    app.collectionRepository.emptyFallbackTrash()
                } else {
                    items.forEach { app.collectionRepository.deleteFallbackTrashItem(it.id) }
                }
            }
        }
    }

    val dockScrollConnection = remember {
        var accumulated = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < -4f) {
                    accumulated = (accumulated + dy).coerceAtLeast(-96f)
                    if (accumulated < -48f && dockVisible) dockVisible = false
                } else if (dy > 4f) {
                    accumulated = (accumulated + dy).coerceAtMost(96f)
                    if (accumulated > 28f && !dockVisible) dockVisible = true
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(timelineGridState, timelineListState) {
        androidx.compose.runtime.snapshotFlow {
            timelineGridState.isScrollInProgress || timelineListState.isScrollInProgress
        }.collect { scrolling ->
            timelineViewModel.setScrollInProgress(scrolling)
        }
    }

    val albumNamesByMediaId = remember(collectionsSnapshot.albums, collectionsSnapshot.albumMediaMap) {
        val map = HashMap<Long, MutableList<String>>()
        collectionsSnapshot.albums.forEach { summary ->
            val albumId = (summary.id as? CollectionId.CustomAlbum)?.albumId ?: return@forEach
            collectionsSnapshot.albumMediaMap[albumId].orEmpty().forEach { mediaId ->
                map.getOrPut(mediaId) { mutableListOf() }.add(summary.title)
            }
        }
        map
    }

    val effectiveDockVisible = (dockVisible || effectiveSelectionMode) &&
        (activeCollection == null || albumInSelection) &&
        viewerState == null &&
        editingItem == null &&
        !searchOpen

    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerContentHeight = statusBarHeight + 68.dp
    // Extend progressive blur + tint slightly past header so the fade hits 0% with zero visible edge
    val progressiveBlurHeight = headerContentHeight + 36.dp
    val headerBlurLayer = rememberGraphicsLayer()
    val useGpuHeaderBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !glassSettings.reduceTransparency

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(dockScrollConnection),
    ) {
        // Record backdrop + scrolling content into a GPU GraphicsLayer so only the header strip blurs
        BlurSourceContainer(
            graphicsLayer = headerBlurLayer,
            enabled = useGpuHeaderBlur,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Wallpaper behind all glass layers (Petals / Dunes / Aurora / Default OLED black)
            RustGlassBackdrop()

            val pagerEnabled = !uiState.isSelectionMode &&
                activeCollection == null &&
                !studioToolActive &&
                viewerState == null &&
                editingItem == null &&
                !searchOpen &&
                !showSettingsSheet
            val flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapAnimationSpec = GallerySprings.resolve(reducedMotion, RustTuning.SMOOTH.spec()),
            )
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 2,
                userScrollEnabled = pagerEnabled,
                flingBehavior = flingBehavior,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    0 -> {
                        TimelineScreen(
                            uiState = uiState,
                            onRequestPermissions = {
                                permissionLauncher.launch(MediaPermissions.requiredPermissions())
                            },
                            onSetColumns = timelineViewModel::setColumnCount,
                            onItemClick = { _, flatIndex ->
                                viewerState = ActiveViewerState(
                                    items = uiState.sortedItems,
                                    initialIndex = flatIndex,
                                )
                            },
                            onToggleSelection = timelineViewModel::toggleSelection,
                            onRangeSelection = timelineViewModel::setRangeSelection,
                            onToggleGroupSelection = timelineViewModel::toggleGroupSelection,
                            onTileCoordsUpdated = { id, coords ->
                                if (thumbnailCoords.size > 120) {
                                    thumbnailCoords.entries.removeAll { !it.value.isAttached }
                                }
                                thumbnailCoords[id] = coords
                            },
                            onDragSelectActiveChange = { active ->
                                dragSelectActive = active
                                if (!active) {
                                    lastDragSelectEndMs = android.os.SystemClock.uptimeMillis()
                                }
                            },
                            videoAutoplayEnabled = activeDestination == GalleryDestination.TIMELINE &&
                                pagerState.settledPage == 0 &&
                                !pagerState.isScrollInProgress &&
                                viewerState == null &&
                                editingItem == null &&
                                !searchOpen &&
                                !showSettingsSheet &&
                                !uiState.isSelectionMode,
                            gridState = timelineGridState,
                            listState = timelineListState,
                            topContentPadding = headerContentHeight,
                        )
                    }
                    1 -> {
                        val currentCol = activeCollection
                        if (currentCol == null) {
                            CollectionsScreen(
                                snapshot = collectionsSnapshot,
                                onOpenCollection = { activeCollection = it },
                                onCreateAlbum = { name ->
                                    scope.launch {
                                        app.collectionRepository.createAlbum(name)
                                        snackbarHostState.showSnackbar("Created album \"$name\"")
                                    }
                                },
                                listState = collectionsListState,
                                topContentPadding = headerContentHeight,
                            )
                        } else if (currentCol.id == CollectionId.Trash) {
                            TrashScreen(
                                items = collectionsSnapshot.trashedItems,
                                onBack = { activeCollection = null },
                                onRestore = ::requestRestore,
                                onDeletePermanently = { requestPermanentDelete(listOf(it)) },
                                onEmptyTrash = { requestPermanentDelete(collectionsSnapshot.trashedItems) },
                                topContentPadding = headerContentHeight,
                            )
                        } else {
                            // Reuse the exact same TimelineMediaSurface grid component inside open albums
                            val albumGridState = remember(currentCol.id) { androidx.compose.foundation.lazy.grid.LazyGridState() }
                            val albumListState = remember(currentCol.id) { androidx.compose.foundation.lazy.LazyListState() }
                            val albumEntries = remember(activeAlbumItems) {
                                activeAlbumItems.mapIndexed { idx, item ->
                                    TimelineEntry.GridMedia(
                                        item = item,
                                        flatIndex = idx,
                                        pillLabel = item.bucketName,
                                    )
                                }
                            }
                            val albumUiState = remember(activeAlbumItems, albumEntries, uiState.columnCount, albumSelectedIds) {
                                TimelineUiState(
                                    accessState = MediaAccessState.GRANTED_FULL,
                                    sortedItems = activeAlbumItems,
                                    entries = albumEntries,
                                    columnCount = uiState.columnCount,
                                    layoutMode = TimelineLayoutMode.GRID,
                                    selectedIds = albumSelectedIds,
                                )
                            }
                            Column(modifier = Modifier.fillMaxSize().padding(top = headerContentHeight)) {
                                // Keep fixed vertical space so entering selection inside an album never jumps the grid
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .graphicsLayer { alpha = if (albumInSelection) 0f else 1f },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val isDarkAlbum = rememberIsDarkTheme()
                                    val albumGlassSurface = RustGlassSurface.glass(if (isDarkAlbum) 1f else 0f)
                                    CompositionLocalProvider(LocalSurface provides albumGlassSurface) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .rustGlass(
                                                    shape = CircleShape,
                                                    material = GlassMaterial.REGULAR,
                                                    isDark = isDarkAlbum,
                                                )
                                                .clickable(enabled = !albumInSelection) { activeCollection = null },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                GalleryIcons.ArrowBack,
                                                contentDescription = "Back",
                                                tint = albumGlassSurface.textColor,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "${activeAlbumItems.size} items",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TimelineMediaSurface(
                                    uiState = albumUiState,
                                    onSetColumns = timelineViewModel::setColumnCount,
                                    onItemClick = { _, flatIndex ->
                                        viewerState = ActiveViewerState(
                                            items = activeAlbumItems,
                                            initialIndex = flatIndex,
                                        )
                                    },
                                    onToggleSelection = { id ->
                                        val updated = albumSelectedIds.toMutableSet()
                                        if (!updated.add(id)) updated.remove(id)
                                        albumSelectedIds = updated
                                    },
                                    onRangeSelection = { anchorIdx, currentIdx, baseSelection, select ->
                                        if (activeAlbumItems.isNotEmpty()) {
                                            val start = minOf(anchorIdx, currentIdx).coerceIn(0, activeAlbumItems.lastIndex)
                                            val end = maxOf(anchorIdx, currentIdx).coerceIn(0, activeAlbumItems.lastIndex)
                                            val updated = baseSelection.toMutableSet()
                                            for (i in start..end) {
                                                val id = activeAlbumItems[i].id
                                                if (select) updated.add(id) else updated.remove(id)
                                            }
                                            if (updated != albumSelectedIds) albumSelectedIds = updated
                                        }
                                    },
                                    onTileCoordsUpdated = { id, coords ->
                                if (thumbnailCoords.size > 120) {
                                    thumbnailCoords.entries.removeAll { !it.value.isAttached }
                                }
                                thumbnailCoords[id] = coords
                            },
                                    onDragSelectActiveChange = { active ->
                                        dragSelectActive = active
                                        if (!active) {
                                            lastDragSelectEndMs = android.os.SystemClock.uptimeMillis()
                                        }
                                    },
                                    videoAutoplayEnabled = activeCollection != null &&
                                        viewerState == null &&
                                        editingItem == null &&
                                        !searchOpen &&
                                        !showSettingsSheet &&
                                        albumSelectedIds.isEmpty(),
                                    gridState = albumGridState,
                                    listState = albumListState,
                                    bottomContentPadding = 128.dp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    else -> {
                        StudioScreen(
                            availablePhotos = remember(uiState.sortedItems) {
                                uiState.sortedItems.filterNot { it.isVideo }
                            },
                            onExported = { _, msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            listState = studioListState,
                            onActiveToolChanged = { tool -> studioToolActive = tool != StudioTool.NONE },
                            topContentPadding = headerContentHeight,
                        )
                    }
                }
            }
        }

        // Progressive GPU blur + wallpaper top-color gradient tint covering only the header strip
        ProgressiveHeaderBackdrop(
            headerHeight = progressiveBlurHeight,
            contentLayer = headerBlurLayer,
            blurEnabled = useGpuHeaderBlur,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Sharp title, item count, and toolbar pill floating cleanly above the progressive blur
        TimelineTopHeader(
            title = when {
                activeCollection != null -> activeCollection!!.title
                activeDestination == GalleryDestination.TIMELINE -> "Gallery"
                activeDestination == GalleryDestination.COLLECTIONS -> "Collections"
                else -> "Studio"
            },
            itemCount = when {
                isInAlbumGrid -> activeAlbumItems.size
                activeCollection != null -> activeCollection!!.count
                activeDestination == GalleryDestination.TIMELINE -> uiState.sortedItems.size
                else -> 0
            },
            layoutMode = uiState.layoutMode,
            sortSpec = uiState.sortSpec,
            themeMode = themeMode,
            selectionMode = effectiveSelectionMode,
            selectedCount = if (isInAlbumGrid) albumSelectedIds.size else uiState.selectedCount,
            allSelected = if (isInAlbumGrid) {
                activeAlbumItems.isNotEmpty() && albumSelectedIds.size >= activeAlbumItems.size
            } else {
                uiState.sortedItems.isNotEmpty() && uiState.selectedCount >= uiState.sortedItems.size
            },
            showTimelineControls = activeDestination == GalleryDestination.TIMELINE && activeCollection == null,
            onToggleLayout = timelineViewModel::toggleLayoutMode,
            onSelectSortField = timelineViewModel::selectSortField,
            onToggleSortDirection = timelineViewModel::toggleSortDirection,
            onCycleTheme = onCycleTheme,
            onSearchClick = { searchOpen = true },
            onClearSelection = ::clearActiveSelection,
            onSelectAll = {
                if (isInAlbumGrid) {
                    albumSelectedIds = activeAlbumItems.mapTo(HashSet(activeAlbumItems.size)) { it.id }
                } else {
                    timelineViewModel.selectAll()
                }
            },
            onFavoriteSelected = {
                requestFavoriteBatch(currentSelectedItems())
            },
            onShareSelected = {
                val items = currentSelectedItems()
                if (items.isNotEmpty()) shareMediaItems(context, items)
            },
            onMoveSelected = {
                albumActionMode = AlbumActionMode.MOVE
            },
            onCopySelected = {
                albumActionMode = AlbumActionMode.COPY
            },
            onDetailsSelected = {
                val items = currentSelectedItems()
                if (items.isNotEmpty()) detailsDialogItems = items
            },
            onDeleteSelected = {
                requestTrash(currentSelectedItems())
            },
            onOpenSettings = { showSettingsSheet = true },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer(),
        )

        // Soft ambient bottom gradient behind floating liquid-glass dock & Search circle
        if (effectiveDockVisible) {
            val scrimColor = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(126.dp)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.45f to scrimColor.copy(alpha = 0.58f),
                                1.00f to scrimColor.copy(alpha = 0.92f),
                            ),
                        ),
                    ),
            )
        }

        // Show floating bottom capsule in normal nav mode OR selection action mode (Timeline & Albums).
        // Keep FloatingDock mounted and fade/translate via graphicsLayer so Viewer open/close triggers ZERO layout pass!
        val showDock = (activeCollection == null || albumInSelection) &&
            viewerState == null &&
            editingItem == null &&
            !searchOpen
        val totalSelectableCount = if (isInAlbumGrid) activeAlbumItems.size else uiState.sortedItems.size
        val currentSelectedCount = if (isInAlbumGrid) albumSelectedIds.size else uiState.selectedCount
        val allSelected = totalSelectableCount > 0 && currentSelectedCount >= totalSelectableCount

        val isTimelineFastScrolling = timelineGridState.isScrollInProgress || timelineListState.isScrollInProgress
        val refractiveBackdropState = remember(useGpuHeaderBlur, headerBlurLayer, isTimelineFastScrolling) {
            RefractiveBackdropState(
                layer = if (useGpuHeaderBlur) headerBlurLayer else null,
                isFastScrolling = isTimelineFastScrolling,
            )
        }
        CompositionLocalProvider(LocalRefractiveBackdrop provides refractiveBackdropState) {
        FloatingDock(
            selected = activeDestination,
            visible = dockVisible || effectiveSelectionMode,
            selectionMode = effectiveSelectionMode,
            allSelected = allSelected,
            onClearSelection = ::clearActiveSelection,
            onShareSelected = {
                val items = currentSelectedItems()
                if (items.isNotEmpty()) shareMediaItems(context, items)
            },
            onFavoriteSelected = {
                requestFavoriteBatch(currentSelectedItems())
            },
            onDeleteSelected = {
                requestTrash(currentSelectedItems())
            },
            onSelectAllOrClear = {
                if (allSelected) {
                    clearActiveSelection()
                } else if (isInAlbumGrid) {
                    albumSelectedIds = activeAlbumItems.mapTo(HashSet(activeAlbumItems.size)) { it.id }
                } else {
                    timelineViewModel.selectAll()
                }
            },
            onMoveSelected = {
                albumActionMode = AlbumActionMode.MOVE
            },
            onCopySelected = {
                albumActionMode = AlbumActionMode.COPY
            },
            onDetailsSelected = {
                val items = currentSelectedItems()
                if (items.isNotEmpty()) detailsDialogItems = items
            },
            canTriggerDelete = {
                !dragSelectActive && (android.os.SystemClock.uptimeMillis() - lastDragSelectEndMs) > 450L
            },
            onSelect = { dest ->
                if (!showDock || effectiveSelectionMode) return@FloatingDock
                activeDestination = dest
                activeCollection = null
                dockVisible = true
                val targetPage = when (dest) {
                    GalleryDestination.TIMELINE -> 0
                    GalleryDestination.COLLECTIONS -> 1
                    GalleryDestination.STUDIO -> 2
                }
                scope.launch {
                    if (reducedMotion) {
                        pagerState.scrollToPage(targetPage)
                    } else {
                        pagerState.animateScrollToPage(
                            page = targetPage,
                            animationSpec = RustTuning.SMOOTH.spec(),
                        )
                    }
                }
            },
            pagerPositionProvider = {
                (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
            },
            onSearchClick = { if (showDock && !effectiveSelectionMode) searchOpen = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .graphicsLayer {
                    alpha = if (showDock) 1f else 0f
                    translationY = if (showDock) 0f else 96.dp.toPx()
                },
        )
        }

        // 5-second spring-animated floating Undo capsule after one-tap move to Trash
        AnimatedVisibility(
            visible = undoTrashItems.isNotEmpty(),
            enter = if (reducedMotion) {
                fadeIn(GallerySprings.resolve(true, RustTuning.SNAP.spec()))
            } else {
                fadeIn(RustTuning.SNAP.spec()) +
                    slideInVertically(RustTuning.SMOOTH.spec()) { it / 2 } +
                    scaleIn(initialScale = 0.92f, animationSpec = RustTuning.BOUNCY.spec())
            },
            exit = if (reducedMotion) {
                fadeOut(GallerySprings.resolve(true, RustTuning.SNAP.spec()))
            } else {
                fadeOut(RustTuning.SNAP.spec()) +
                    slideOutVertically(RustTuning.SNAP.spec()) { it / 2 } +
                    scaleOut(targetScale = 0.92f, animationSpec = RustTuning.SNAP.spec())
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (effectiveDockVisible) 90.dp else 18.dp, start = 16.dp, end = 16.dp),
        ) {
            if (undoTrashItems.isNotEmpty()) {
                RustGlassToast(
                    message = "Moved ${undoTrashItems.size} item(s) to Trash",
                    actionLabel = "Undo",
                    onAction = ::undoLastTrash,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            snackbar = { data ->
                RustGlassToast(message = data.visuals.message)
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (effectiveDockVisible) 90.dp else 18.dp, start = 16.dp, end = 16.dp),
        )

        if (showSettingsSheet) {
            GlassSettingsSheet(
                settings = glassSettings,
                onSettingsChange = onGlassSettingsChange,
                onCheckForUpdates = { triggerUpdateCheck(manual = true) },
                onDismiss = { showSettingsSheet = false },
            )
        }

        // Full-screen Search overlay
        if (searchOpen) {
            SearchScreen(
                allItems = uiState.sortedItems,
                recentQueries = recentSearches,
                albumNamesByMediaId = albumNamesByMediaId,
                onBack = { searchOpen = false },
                onSubmitQuery = { q ->
                    scope.launch {
                        app.database.metaDao().upsertRecentSearch(
                            RecentSearchEntity(query = q, lastUsedMs = System.currentTimeMillis()),
                        )
                    }
                },
                onResultClick = { results, idx ->
                    viewerState = ActiveViewerState(items = results, initialIndex = idx)
                },
            )
        }

        // Shared-element Viewer overlay (uses cached thumbnail key & defers full-res decode until settled)
        val density = LocalDensity.current
        val configuration = LocalConfiguration.current
        val viewerThumbPx = remember(uiState.columnCount, configuration.screenWidthDp) {
            val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
            val gapPx = with(density) { 2.dp.toPx() }
            ((screenWidthPx - gapPx * (uiState.columnCount - 1)) / uiState.columnCount)
                .toInt()
                .coerceIn(96, 512)
        }
        viewerState?.let { vs ->
            ViewerScreen(
                items = vs.items,
                initialIndex = vs.initialIndex,
                sourceBoundsProvider = { id ->
                    thumbnailCoords[id]?.takeIf { it.isAttached }?.boundsInRoot()
                },
                onActiveItemChanged = { _, _ -> },
                onDismissFinished = { viewerState = null },
                onToggleFavorite = ::requestFavorite,
                onShare = { item -> shareMediaItems(context, listOf(item)) },
                onDelete = { item -> requestTrash(listOf(item)) },
                onEdit = { item -> editingItem = item },
                thumbnailPxHint = viewerThumbPx,
            )
        }

        // Non-destructive Editor overlay
        editingItem?.let { target ->
            EditorScreen(
                item = target,
                onClose = { editingItem = null },
                onSavedCopy = {
                    editingItem = null
                    scope.launch { snackbarHostState.showSnackbar("Saved edited copy to Pictures/Gallery") }
                },
            )
        }
    }

    val isDarkDialog = rememberIsDarkTheme()
    val dialogContainer = if (isDarkDialog) com.gallery.app.core.designsystem.GalleryPalette.DarkOpaqueSheet else Color.White
    val dialogShape = com.gallery.app.core.designsystem.squircle(30.dp)

    // In-app update dialog with live progress bar + SHA-256 verification + PackageInstaller
    availableUpdate?.let { release ->
        UpdateAvailableDialog(
            release = release,
            isDownloading = isDownloadingUpdate,
            downloadProgress = updateDownloadProgress,
            errorMessage = updateErrorMsg,
            onUpdateClick = {
                if (!AppUpdater.canRequestPackageInstalls(context)) {
                    showInstallPermissionDialog = true
                    return@UpdateAvailableDialog
                }
                isDownloadingUpdate = true
                updateDownloadProgress = 0f
                updateErrorMsg = null
                scope.launch {
                    val download = AppUpdater.downloadAndVerifyApk(
                        context = context,
                        release = release,
                        onProgress = { p -> updateDownloadProgress = p },
                    )
                    isDownloadingUpdate = false
                    download.onSuccess { apkFile ->
                        val install = AppUpdater.installWithPackageInstaller(context, apkFile)
                        install.onSuccess {
                            availableUpdate = null
                        }.onFailure { err ->
                            updateErrorMsg = err.localizedMessage ?: "Install failed."
                        }
                    }.onFailure { err ->
                        updateErrorMsg = err.localizedMessage ?: "Download failed."
                    }
                }
            },
            onDismiss = { availableUpdate = null },
        )
    }

    if (showInstallPermissionDialog) {
        InstallPermissionDialog(
            onOpenSettings = {
                showInstallPermissionDialog = false
                try {
                    context.startActivity(AppUpdater.createUnknownAppsSettingsIntent(context))
                } catch (_: Throwable) {
                }
            },
            onDismiss = { showInstallPermissionDialog = false },
        )
    }

    // One-time explanation dialog for Android 12+ Media Management (no Device Admin)
    pendingManageMediaItems?.let { itemsToTrash ->
        AlertDialog(
            onDismissRequest = { pendingManageMediaItems = null },
            containerColor = dialogContainer,
            shape = dialogShape,
            title = { Text("Enable one-tap delete?") },
            text = {
                Text(
                    "With Media management permission in Android settings, Gallery can move photos and videos directly to the system Trash with no popup every time, and shows a 5-second Undo bar. Permanent delete from Trash will still ask for confirmation.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingManageMediaItems = null
                        val intent = MediaPermissions.createManageMediaSettingsIntent(context)
                        if (intent != null) {
                            try {
                                context.startActivity(intent)
                            } catch (_: Throwable) {
                                launchSystemTrashConfirmation(itemsToTrash)
                            }
                        } else {
                            launchSystemTrashConfirmation(itemsToTrash)
                        }
                    },
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingManageMediaItems = null
                        launchSystemTrashConfirmation(itemsToTrash)
                    },
                ) {
                    Text("Keep confirmation")
                }
            },
        )
    }

    albumActionMode?.let { mode ->
        val isMove = mode == AlbumActionMode.MOVE
        val sourceCustomAlbumId = (activeCollection?.id as? CollectionId.CustomAlbum)?.albumId
        val sourceFolderPath = activeCollection?.relativePath?.replace('\\', '/')?.trim()?.trim('/')
        var newFolderName by remember(mode) { mutableStateOf("") }
        var showNewFolderInput by remember(mode) { mutableStateOf(false) }

        val customTargets = collectionsSnapshot.albums.filter {
            val cid = it.id as? CollectionId.CustomAlbum
            cid != null && (!isMove || cid.albumId != sourceCustomAlbumId)
        }
        val folderTargets = collectionsSnapshot.folders.filter { folder ->
            val path = folder.relativePath?.replace('\\', '/')?.trim()?.trim('/')
            !path.isNullOrEmpty() && (!isMove || !path.equals(sourceFolderPath, ignoreCase = true))
        }

        fun executeFolderTransfer(targetTitle: String, targetRelPath: String) {
            val selectedItems = currentSelectedItems()
            albumActionMode = null
            scope.launch {
                if (isMove) {
                    val result = MediaStoreOps.moveMediaToFolder(context, selectedItems, targetRelPath)
                    clearActiveSelection()
                    timelineViewModel.refreshMedia()
                    when {
                        result.failedItems.isEmpty() ->
                            snackbarHostState.showSnackbar("Moved ${result.movedItems.size} item(s) to $targetTitle")
                        result.movedItems.isEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                            val res = snackbarHostState.showSnackbar(
                                message = "Grant Media management to move files directly",
                                actionLabel = "Settings",
                            )
                            if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                MediaPermissions.createManageMediaSettingsIntent(context)?.let { intent ->
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: Throwable) {
                                    }
                                }
                            }
                        }
                        result.movedItems.isEmpty() ->
                            snackbarHostState.showSnackbar("Couldn't move items to $targetTitle")
                        else ->
                            snackbarHostState.showSnackbar("Moved ${result.movedItems.size}; ${result.failedItems.size} skipped")
                    }
                } else {
                    val copiedCount = MediaStoreOps.copyMediaToFolder(context, selectedItems, targetRelPath)
                    clearActiveSelection()
                    timelineViewModel.refreshMedia()
                    snackbarHostState.showSnackbar(
                        if (copiedCount > 0) "Copied $copiedCount item(s) to $targetTitle"
                        else "Couldn't copy items to $targetTitle",
                    )
                }
            }
        }

        AlertDialog(
            onDismissRequest = { albumActionMode = null },
            containerColor = dialogContainer,
            shape = dialogShape,
            title = { Text(if (isMove) "Move to folder" else "Copy to folder") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.height(340.dp).fillMaxWidth(),
                ) {
                    // Create a brand-new real Pictures/<name>/ folder directly inside Copy/Move
                    item(key = "new_folder_action") {
                        if (showNewFolderInput) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            ) {
                                androidx.compose.material3.OutlinedTextField(
                                    value = newFolderName,
                                    onValueChange = { newFolderName = it },
                                    label = { Text("New folder name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = {
                                            val clean = newFolderName.trim()
                                            if (clean.isNotEmpty()) {
                                                executeFolderTransfer(clean, "Pictures/$clean/")
                                            }
                                        },
                                    ) {
                                        Text(if (isMove) "Create & Move" else "Create & Copy")
                                    }
                                    TextButton(onClick = { showNewFolderInput = false }) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showNewFolderInput = true }
                                    .padding(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = GalleryIcons.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "New folder / album…",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    if (folderTargets.isNotEmpty()) {
                        item(key = "hdr_folders") {
                            Text(
                                text = "Device folders",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                            )
                        }
                        items(count = folderTargets.size, key = { "folder_${folderTargets[it].title}_$it" }) { idx ->
                            val folder = folderTargets[idx]
                            val relPath = folder.relativePath ?: return@items
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { executeFolderTransfer(folder.title, relPath) }
                                    .padding(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = GalleryIcons.Collections,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = folder.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${folder.count}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (customTargets.isNotEmpty()) {
                        item(key = "hdr_custom") {
                            Text(
                                text = "Custom albums",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                            )
                        }
                        items(count = customTargets.size, key = { "custom_${customTargets[it].title}_$it" }) { idx ->
                            val album = customTargets[idx]
                            val targetAlbumId = (album.id as? CollectionId.CustomAlbum)?.albumId ?: return@items
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val selectedItems = currentSelectedItems()
                                        val selectedIds = selectedItems.map { it.id }.toSet()
                                        albumActionMode = null
                                        scope.launch {
                                            app.collectionRepository.addItemsToAlbum(targetAlbumId, selectedIds)
                                            if (isMove && sourceCustomAlbumId != null) {
                                                selectedIds.forEach { id ->
                                                    app.collectionRepository.removeItemFromAlbum(sourceCustomAlbumId, id)
                                                }
                                            }
                                            clearActiveSelection()
                                            val verb = if (isMove && sourceCustomAlbumId != null) "Moved" else "Copied"
                                            snackbarHostState.showSnackbar("$verb ${selectedIds.size} item(s) to ${album.title}")
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = GalleryIcons.Timeline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${album.count}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { albumActionMode = null }) { Text("Close") }
            },
        )
    }

    detailsDialogItems?.let { selectedList ->
        val totalBytes = selectedList.sumOf { it.sizeBytes }
        val videoCount = selectedList.count { it.isVideo }
        val imageCount = selectedList.size - videoCount
        val folders = selectedList.map { it.bucketName }.distinct().joinToString(", ")
        AlertDialog(
            onDismissRequest = { detailsDialogItems = null },
            containerColor = dialogContainer,
            shape = dialogShape,
            title = {
                Text(if (selectedList.size == 1) selectedList.first().displayName else "${selectedList.size} items")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (selectedList.size == 1) {
                        val one = selectedList.first()
                        if (one.width > 0 && one.height > 0) {
                            Text("Resolution: ${one.width} × ${one.height}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("Type: ${one.mimeType}", style = MaterialTheme.typography.bodyMedium)
                        Text("Path: ${one.relativePath.ifBlank { one.bucketName }}", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("Photos: $imageCount  •  Videos: $videoCount", style = MaterialTheme.typography.bodyMedium)
                        Text("Folders: $folders", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Total size: ${MediaStoreOps.formatBytes(totalBytes)}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsDialogItems = null }) { Text("Done") }
            },
        )
    }
}

private fun shareMediaItems(context: android.content.Context, items: List<MediaItem>) {
    val uris = ArrayList<Uri>(items.size)
    var hasVideo = false
    var hasImage = false
    for (item in items) {
        uris.add(Uri.parse(item.contentUri))
        if (item.isVideo) hasVideo = true else hasImage = true
    }
    val mimeType = when {
        hasImage && hasVideo -> "*/*"
        hasVideo -> "video/*"
        else -> "image/*"
    }
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = items.first().mimeType.ifBlank { mimeType }
            putExtra(Intent.EXTRA_STREAM, uris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    context.startActivity(Intent.createChooser(intent, "Share media"))
}
