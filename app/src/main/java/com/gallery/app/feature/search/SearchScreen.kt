package com.gallery.app.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import com.gallery.app.core.designsystem.CapsuleSquircle
import com.gallery.app.core.designsystem.GlassMaterial
import com.gallery.app.core.designsystem.LocalIsDarkTheme
import com.gallery.app.core.designsystem.LocalSurface
import com.gallery.app.core.designsystem.RustGlassBackdrop
import com.gallery.app.core.designsystem.RustGlassSurface
import com.gallery.app.core.designsystem.rustGlass
import com.gallery.app.core.icons.GalleryIcons
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.dampedRubberBandOverscroll
import com.gallery.app.core.ui.RustGlassSegmented
import com.gallery.app.domain.model.MediaItem

@Composable
fun SearchScreen(
    allItems: List<MediaItem>,
    recentQueries: List<String>,
    albumNamesByMediaId: Map<Long, List<String>>,
    onBack: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onResultClick: (List<MediaItem>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val surface = RustGlassSurface.content(dark = isDark)
    var query by remember { mutableStateOf("") }
    var activeChip by remember { mutableStateOf(SearchFilterChip.ALL) }

    BackHandler { onBack() }

    val results = remember(allItems, query, activeChip, albumNamesByMediaId) {
        SearchEngine.search(
            items = allItems,
            query = query,
            chip = activeChip,
            albumNamesByMediaId = albumNamesByMediaId,
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        RustGlassBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // `REGULAR` glass capsule search field unrolling smoothly from pill into full width
            val reducedMotion = LocalReducedMotion.current
            var searchUnrolled by remember { mutableStateOf(reducedMotion) }
            androidx.compose.runtime.LaunchedEffect(Unit) { searchUnrolled = true }
            val fieldFraction by animateFloatAsState(
                targetValue = if (searchUnrolled) 1f else 0.18f,
                animationSpec = com.gallery.app.core.motion.GallerySprings.resolve(
                    reducedMotion,
                    spring(dampingRatio = 0.82f, stiffness = 380f),
                ),
                label = "search_unroll",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth(fieldFraction)
                    .align(Alignment.End)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(48.dp) // FIELD = 48
                    .rustGlass(CapsuleSquircle, GlassMaterial.REGULAR, isDark = isDark, elevationOverride = 10.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(GalleryIcons.ArrowBack, contentDescription = "Back", tint = surface.textColor, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search photos, folders, dates…",
                            style = MaterialTheme.typography.titleMedium,
                            color = surface.tertiaryColor,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = surface.textColor),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { query = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(GalleryIcons.Close, contentDescription = "Clear", tint = surface.secondaryColor, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Segmented quick filter control
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                RustGlassSegmented(
                    labels = listOf("All", "Photos", "Videos", "Favourites"),
                    selectedIndex = when (activeChip) {
                        SearchFilterChip.ALL -> 0
                        SearchFilterChip.PHOTOS -> 1
                        SearchFilterChip.VIDEOS -> 2
                        SearchFilterChip.FAVORITES -> 3
                        else -> 0
                    },
                    onSelect = { idx ->
                        activeChip = when (idx) {
                            0 -> SearchFilterChip.ALL
                            1 -> SearchFilterChip.PHOTOS
                            2 -> SearchFilterChip.VIDEOS
                            else -> SearchFilterChip.FAVORITES
                        }
                    },
                )
            }

        // Recent searches
        if (query.isEmpty() && recentQueries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    GalleryIcons.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                recentQueries.forEach { recent ->
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CapsuleSquircle)
                            .background(if (isDark) Color(0xFF111216) else Color.White.copy(alpha = 0.88f))
                            .border(
                                BorderStroke(
                                    0.8.dp,
                                    if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f),
                                ),
                                CapsuleSquircle,
                            )
                            .clickable { query = recent }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = recent,
                            style = MaterialTheme.typography.labelLarge,
                            color = surface.textColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No matching media",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val context = LocalContext.current
            val density = LocalDensity.current
            val configuration = LocalConfiguration.current
            val thumbPx = remember(configuration.screenWidthDp) {
                val widthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
                ((widthPx - with(density) { 4.dp.toPx() }) / 3f).toInt().coerceIn(96, 480)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
                modifier = Modifier
                    .weight(1f)
                    .dampedRubberBandOverscroll(),
            ) {
                itemsIndexed(
                    items = results,
                    key = { _, item -> item.id },
                    contentType = { _, item -> if (item.isVideo) "video" else "image" },
                ) { idx, item ->
                    val request = remember(item.id, thumbPx) {
                        ImageRequest.Builder(context)
                            .data(item.contentUri)
                            .size(Size(thumbPx, thumbPx))
                            .precision(Precision.INEXACT)
                            .allowHardware(true)
                            .crossfade(false)
                            .memoryCacheKey("thumb_${item.id}_$thumbPx")
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .aspectRatio(1f)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable {
                                if (query.isNotBlank()) onSubmitQuery(query.trim())
                                onResultClick(results, idx)
                            },
                    )
                }
            }
        }
    }
}
}
