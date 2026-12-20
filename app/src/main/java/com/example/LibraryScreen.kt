package com.example

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowBackIos
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SystemTabItem(
    val tab: LibraryTab,
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val count: Int,
    val sysTag: String = "GB"
)

private data class SortedRomsState(
    val cacheKey: String = "",
    val roms: List<RomItem> = emptyList(),
    val letterIndexMap: Map<String, Int> = emptyMap(),
    val isComputing: Boolean = false
)

internal object LibraryPreloadCache {
    private val cache = object : LruCache<String, Pair<List<RomItem>, Map<String, Int>>>(96) {}

    fun buildSortCacheKey(
        tab: LibraryTab,
        activeRomList: List<RomItem>,
        searchQuery: String,
        cleanRomTitles: Boolean,
        librarySortAscending: Boolean
    ): String {
        return "${tab.name}|${System.identityHashCode(activeRomList)}|${activeRomList.size}|$searchQuery|$cleanRomTitles|$librarySortAscending"
    }

    fun get(key: String): Pair<List<RomItem>, Map<String, Int>>? {
        if (key.isBlank()) return null
        return cache.get(key)
    }

    fun put(key: String, value: Pair<List<RomItem>, Map<String, Int>>) {
        if (key.isBlank()) return
        cache.put(key, value)
    }

    fun computeSortedRomsAndIndex(
        activeRomList: List<RomItem>,
        searchQuery: String,
        cleanRomTitles: Boolean,
        librarySortAscending: Boolean,
        isRecentsTab: Boolean
    ): Pair<List<RomItem>, Map<String, Int>> {
        val list = if (searchQuery.isBlank()) {
            activeRomList
        } else {
            activeRomList.filter { rom ->
                matchesSearchQuery(rom, searchQuery, cleanRomTitles)
            }
        }
        val sortedPairs: List<Pair<RomItem, String>> = if (isRecentsTab && searchQuery.isBlank()) {
            list.map { rom ->
                rom to BoxartManager.cleanTitle(rom.internalTitle.ifBlank { rom.fileName }, cleanRomTitles)
            }
        } else {
            val withClean = list.map { rom ->
                rom to BoxartManager.cleanTitle(rom.internalTitle.ifBlank { rom.fileName }, cleanRomTitles)
            }
            if (librarySortAscending) {
                withClean.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.second })
            } else {
                withClean.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.second })
            }
        }
        val sortedList = ArrayList<RomItem>(sortedPairs.size)
        val letterMap = HashMap<String, Int>(28)
        for (index in sortedPairs.indices) {
            val (rom, cleanTitle) = sortedPairs[index]
            sortedList.add(rom)
            val firstChar = cleanTitle.trim().firstOrNull()?.uppercaseChar() ?: '#'
            val key = if (firstChar in 'A'..'Z') firstChar.toString() else "#"
            if (!letterMap.containsKey(key)) {
                letterMap[key] = index
            }
        }
        return sortedList to letterMap
    }

    fun precomputeAndPut(
        tab: LibraryTab,
        activeRomList: List<RomItem>,
        cleanRomTitles: Boolean,
        librarySortAscending: Boolean
    ) {
        if (activeRomList.isEmpty()) return
        val key = buildSortCacheKey(tab, activeRomList, "", cleanRomTitles, librarySortAscending)
        if (cache.get(key) != null) return
        val computed = computeSortedRomsAndIndex(
            activeRomList = activeRomList,
            searchQuery = "",
            cleanRomTitles = cleanRomTitles,
            librarySortAscending = librarySortAscending,
            isRecentsTab = (tab == LibraryTab.RECENTS)
        )
        cache.put(key, computed)
    }
}

@Composable
private fun CircularSystemWheel(
    systemTabs: List<SystemTabItem>,
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    isVertical: Boolean,
    boxartRefreshTick: Long = 0L,
    modifier: Modifier = Modifier
) {
    if (systemTabs.isEmpty()) return
    val context = LocalContext.current
    val tabCount = systemTabs.size
    val enableInfiniteWheel = tabCount > 1
    val loopMultiplier = if (enableInfiniteWheel) 2000 else 1
    val totalVirtualItems = tabCount * loopMultiplier
    val initialBase = if (enableInfiniteWheel) (loopMultiplier / 2) * tabCount else 0

    val wheelTags = remember(systemTabs) { systemTabs.map { it.sysTag } }
    val wheelLogoMap by produceState(
        initialValue = remember(wheelTags, boxartRefreshTick) {
            wheelTags.associateWith { tag -> BoxartManager.peekCachedSystemWheelLogo(tag).second }
        },
        key1 = wheelTags,
        key2 = boxartRefreshTick
    ) {
        val uncached = wheelTags.filter { !BoxartManager.peekCachedSystemWheelLogo(it).first }
        if (uncached.isNotEmpty()) {
            val resolved = withContext(Dispatchers.IO) {
                wheelTags.associateWith { tag -> BoxartManager.findSystemWheelLogo(context, tag) }
            }
            value = resolved
        } else {
            value = wheelTags.associateWith { tag -> BoxartManager.peekCachedSystemWheelLogo(tag).second }
        }
    }

    val currentSelectedIdx = systemTabs.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialBase + currentSelectedIdx)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    fun getCenteredVirtualIndex(): Int {
        val layoutInfo = listState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        if (visibleItems.isEmpty()) return listState.firstVisibleItemIndex
        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
        val centeredItem = visibleItems.minByOrNull { item ->
            kotlin.math.abs((item.offset + item.size / 2f) - viewportCenter)
        }
        return centeredItem?.index ?: listState.firstVisibleItemIndex
    }

    LaunchedEffect(selectedTab) {
        if (!listState.isScrollInProgress && tabCount > 0) {
            val currentCenteredIdx = getCenteredVirtualIndex()
            val currentMod = currentCenteredIdx % tabCount
            var diff = currentSelectedIdx - currentMod
            if (diff > tabCount / 2) diff -= tabCount
            if (diff < -tabCount / 2) diff += tabCount
            val targetIdx = (currentCenteredIdx + diff).coerceIn(0, totalVirtualItems - 1)
            if (targetIdx != currentCenteredIdx) {
                try {
                    listState.animateScrollToItem(targetIdx)
                } catch (_: Exception) {}
            }
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress && tabCount > 0) {
            val centerIndex = getCenteredVirtualIndex()
            val item = systemTabs[centerIndex % tabCount]
            if (item.tab != selectedTab) {
                onSelectTab(item.tab)
            }
        }
    }

    if (isVertical) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxHeight()
                .width(160.dp)
        ) {
            val slotHeight = 64.dp
            val verticalPadding = ((maxHeight - slotHeight) / 2).coerceAtLeast(0.dp)

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                contentPadding = PaddingValues(vertical = verticalPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(totalVirtualItems, key = { it }) { virtualIndex ->
                    val item = systemTabs[virtualIndex % tabCount]
                    val isSelected = item.tab == selectedTab
                    val wheelLogo = wheelLogoMap[item.sysTag]

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(slotHeight)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onSelectTab(item.tab)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val isValidLogo = wheelLogo != null && wheelLogo.exists() && wheelLogo.isFile && wheelLogo.length() > 50L &&
                            wheelLogo.extension.lowercase() in listOf("png", "webp", "jpg", "jpeg")
                        var isLogoLoadError by remember(wheelLogo?.absolutePath) { mutableStateOf(false) }

                        if (isValidLogo && !isLogoLoadError) {
                            AsyncImage(
                                model = wheelLogo,
                                contentDescription = "${item.title} Wheel Logo",
                                onError = { isLogoLoadError = true },
                                modifier = Modifier
                                    .height(if (isSelected) 56.dp else 32.dp)
                                    .fillMaxWidth(if (isSelected) 0.94f else 0.70f)
                                    .graphicsLayer {
                                        alpha = if (isSelected) 1.0f else 0.40f
                                    },
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = if (isSelected) 1.0f else 0.40f
                                    }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) item.color else Color.White,
                                    modifier = Modifier.size(if (isSelected) 22.dp else 16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.title,
                                    fontSize = if (isSelected) 14.sp else 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) item.color else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Horizontal Wheel in Portrait & Landscape
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(72.dp)
        ) {
            val slotWidth = 145.dp
            val horizontalPadding = ((maxWidth - slotWidth) / 2).coerceAtLeast(0.dp)

            LazyRow(
                state = listState,
                flingBehavior = flingBehavior,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 1.dp),
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(totalVirtualItems, key = { it }) { virtualIndex ->
                    val item = systemTabs[virtualIndex % tabCount]
                    val isSelected = item.tab == selectedTab
                    val wheelLogo = wheelLogoMap[item.sysTag]

                    Box(
                        modifier = Modifier
                            .width(slotWidth)
                            .height(64.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onSelectTab(item.tab)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val isValidLogo = wheelLogo != null && wheelLogo.exists() && wheelLogo.isFile && wheelLogo.length() > 50L &&
                            wheelLogo.extension.lowercase() in listOf("png", "webp", "jpg", "jpeg")
                        var isLogoLoadError by remember(wheelLogo?.absolutePath) { mutableStateOf(false) }

                        if (isValidLogo && !isLogoLoadError) {
                            AsyncImage(
                                model = wheelLogo,
                                contentDescription = "${item.title} Wheel Logo",
                                onError = { isLogoLoadError = true },
                                modifier = Modifier
                                    .height(if (isSelected) 48.dp else 28.dp)
                                    .fillMaxWidth(if (isSelected) 0.96f else 0.76f)
                                    .graphicsLayer {
                                        alpha = if (isSelected) 1.0f else 0.45f
                                        scaleX = if (isSelected) 1.10f else 0.90f
                                        scaleY = if (isSelected) 1.10f else 0.90f
                                    },
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = if (isSelected) 1.0f else 0.45f
                                        scaleX = if (isSelected) 1.08f else 0.92f
                                        scaleY = if (isSelected) 1.08f else 0.92f
                                    }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) item.color else Color.White,
                                    modifier = Modifier.size(if (isSelected) 22.dp else 16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.title,
                                    fontSize = if (isSelected) 14.sp else 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) item.color else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaThumbnailBox(
    imageUrl: String,
    title: String,
    isWheel: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 6.dp
) {
    val cleanUrl = remember(imageUrl) {
        var u = imageUrl.trim()
        if (u.startsWith("//")) u = "https:$u"
        if (u.startsWith("http://")) u = "https://" + u.removePrefix("http://")
        if (u.contains("?utm_source=")) u = u.substringBefore("?utm_source=")
        u
    }

    // For transparent wheels: Neutral slate background so black, white and colored logos are clearly visible
    val bgColor = if (isWheel) Color(0xFF2C323E) else Color(0xFF242933)
    val borderColor = if (isWheel) Color(0xFF88C0D0).copy(alpha = 0.6f) else Color(0xFF4C566A).copy(alpha = 0.6f)
    val context = LocalContext.current
    val imageRequest = remember(cleanUrl) {
        val reqBuilder = coil.request.ImageRequest.Builder(context)
            .data(cleanUrl)
            .setHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .setHeader("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
        if (cleanUrl.contains("wikimedia.org") || cleanUrl.contains("wikipedia.org")) {
            reqBuilder.setHeader("Referer", "https://en.wikipedia.org/")
        }
        reqBuilder.crossfade(true).build()
    }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        SubcomposeAsyncImage(
            model = imageRequest,
            contentDescription = title,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isWheel) 4.dp else 2.dp),
            loading = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF88C0D0)
                    )
                }
            },
            error = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = "Sin imagen",
                        tint = Color(0xFF4C566A),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        )
    }
}

private fun resolveRomBadgeSystem(rom: RomItem, currentSystemTag: String?, romSystemTagMap: Map<String, String>): String {
    val cleanRel = rom.fileName.replace('\\', '/').lowercase(Locale.ROOT)
    val curTagLower = currentSystemTag?.lowercase(Locale.ROOT)?.trim() ?: ""
    val romTagLower = rom.systemTag?.lowercase(Locale.ROOT)?.trim() ?: ""
    val uriLower = rom.uri.toString().lowercase(Locale.ROOT)
    val mdMsuAliases = listOf("megadrive_msu", "megadrive-msu", "megadrivemsu", "megadrive msu", "mega drive msu", "md_msu", "md-msu", "mdmsu", "msu-md", "msumd", "msu_md", "genesis_msu", "genesis-msu", "mdplus", "md+")
    val isMdMsu = curTagLower in mdMsuAliases ||
        romTagLower in mdMsuAliases ||
        cleanRel.contains("megadrive_msu") || cleanRel.contains("megadrive-msu") || cleanRel.contains("megadrivemsu") || cleanRel.contains("md_msu") || cleanRel.contains("msu-md") || cleanRel.contains("msumd") || cleanRel.contains("(md+)") || cleanRel.contains("mdplus") ||
        uriLower.contains("megadrive_msu") || uriLower.contains("megadrive-msu") || uriLower.contains("md_msu") || uriLower.contains("msu-md") || uriLower.contains("msumd")
    if (isMdMsu) {
        return "MEGADRIVE_MSU"
    }
    val isMsu = curTagLower in listOf("snes_msu1", "snes-msu1", "msu1", "msu-1", "snes msu-1") ||
        rom.extension.equals("msu", ignoreCase = true) ||
        cleanRel.contains("msu") ||
        romTagLower.contains("msu") ||
        uriLower.contains("msu")
    if (isMsu) {
        return "SNES_MSU1"
    }

    val extLower = rom.extension.lowercase().trimStart('.').ifBlank { rom.fileName.substringAfterLast('.', "").lowercase() }
    val isNeoCdExt = extLower in setOf("chd", "cue", "ccd", "iso")
    val isNeoGeoExt = extLower in setOf("zip", "7z", "neo")
    val curUpper = currentSystemTag?.uppercase()?.trim()
    val romUpper = rom.systemTag?.uppercase()?.trim()
    if (curUpper == "GCHD" || curUpper == "GC" || curUpper == "TRIFORCE") {
        return curUpper
    }
    if (romUpper in setOf("GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD", "NINTENDO GAMECUBE HD")) {
        return "GCHD"
    }
    if (romUpper in setOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE")) {
        return "TRIFORCE"
    }
    if (romUpper in setOf("GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE", "NINTENDO_GAMECUBE")) {
        return "GC"
    }
    val neoCdTags = setOf("NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO-GEO-CD", "NEOGEO_CD", "NEOGEO-CD", "NEO GEO CD", "NEOGEO CD", "SNK_NEOGEOCD", "SNK-NEOGEOCD", "SNKNEOGEOCD", "SNK NEO GEO CD", "SNK - NEO GEO CD", "NGCD", "NEOCDZ")
    val neoGeoTags = setOf("NEOGEO", "NEO_GEO", "NEO-GEO", "NEO GEO", "SNK_NEOGEO", "SNK-NEOGEO", "SNKNEOGEO", "SNK NEO GEO", "SNK - NEO GEO", "AES", "MVS", "NG")
    if (curUpper != null && (curUpper in neoCdTags || curUpper in neoGeoTags)) {
        return when {
            isNeoCdExt -> "NEOCD"
            isNeoGeoExt -> "NEOGEO"
            curUpper in neoCdTags -> "NEOCD"
            else -> "NEOGEO"
        }
    }
    if (romUpper != null && (romUpper in neoCdTags || romUpper in neoGeoTags)) {
        return when {
            isNeoCdExt -> "NEOCD"
            isNeoGeoExt -> "NEOGEO"
            romUpper in neoCdTags -> "NEOCD"
            else -> "NEOGEO"
        }
    }
    val mapped = romSystemTagMap["${rom.uri}"] ?: romSystemTagMap[rom.fileName.lowercase()]
    if (mapped == "NEOCD" || mapped == "NEOGEO") {
        return when {
            isNeoCdExt -> "NEOCD"
            isNeoGeoExt -> "NEOGEO"
            else -> mapped
        }
    }

    val fallback = currentSystemTag ?: rom.systemTag ?: mapped ?: BoxartManager.getSystemFolderTag(rom, null)
    val fallbackUpper = fallback.uppercase().trim()
    if (fallbackUpper in neoCdTags || fallbackUpper in neoGeoTags) {
        return when {
            isNeoCdExt -> "NEOCD"
            isNeoGeoExt -> "NEOGEO"
            fallbackUpper in neoCdTags -> "NEOCD"
            else -> "NEOGEO"
        }
    }
    return fallback
}

@Composable
fun LibraryScreen(
    state: EmulatorState = EmulatorState(),
    selectedLibraryTab: LibraryTab,
    isInSystemDetailView: Boolean = false,
    onSetInSystemDetailView: (Boolean) -> Unit = {},
    onSelectActiveBios: (String, String) -> Unit = { _, _ -> },
    onRefreshBiosStatus: () -> Unit = {},
    onImportBiosFiles: (List<Uri>) -> Unit = {},
    onSelectLibraryTab: (LibraryTab) -> Unit,
    onSelectBiosFolder: (Uri) -> Unit = {},
    onPlayRom: (RomItem) -> Unit,
    onPlayRomWithMode: (RomItem, StartGameMode, Int?) -> Unit = { rom, mode, slot -> onPlayRom(rom) },
    getRomSavesStatus: (RomItem) -> RomSavesStatus = { RomSavesStatus(it, false, null, null, emptyList()) },
    onToggleFavorite: (RomItem) -> Unit = {},
    onBackToGame: () -> Unit,
    onOpenSettings: () -> Unit = {},
    skipBiosBySystem: Map<String, Boolean> = emptyMap(),
    onSetSkipBiosForSystem: (String, Boolean) -> Unit = { _, _ -> },
    systemTag: String = "",
    onClearIndividualLibrary: (LibraryTab) -> Unit = {},
    onClearAllLibraries: () -> Unit = {},
    isGameLoaded: Boolean,
    cleanRomTitles: Boolean = true,
    librarySortAscending: Boolean = true,
    showRecentsTab: Boolean = true,
    showMarqueeInsteadOfName: Boolean = false,
    librarySystemSortMode: String = "DEFAULT",
    boxartRefreshTick: Long = 0L,
    onScrapeSingleRom: (RomItem, String, String?, (String) -> Unit, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onCancelScraping: () -> Unit = {},
    onSkipScrapingStep: () -> Unit = {},
    onDeleteSingleBoxart: (RomItem, String) -> Unit = { _, _ -> },
    onDeleteAllMediasForRom: (RomItem, String) -> Unit = { _, _ -> },
    onSearchSimilarBoxarts: (RomItem, String, String?, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDownloadSpecificBoxartUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarWheels: (RomItem, String, String?, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDownloadSpecificWheelUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarVideos: (RomItem, String, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _ -> },
    onDownloadSpecificVideoUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarDescriptions: (RomItem, String, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _ -> },
    onApplySpecificDescription: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarBezels: (RomItem, String, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _ -> },
    onDownloadSpecificBezelUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onNotifyBoxartsChanged: () -> Unit = {},
    isScanningLibrary: Boolean = false,
    lastPlayedRomFileName: String? = null,
    systemGameCounts: Map<String, Int> = emptyMap(),
    isLoadingSystemRoms: Boolean = false,
    customBackgroundFileName: String = "AUTO",
    onStopBackgroundPreload: () -> Unit = {},
    onInspectRomRetroAchievements: suspend (RomItem, String, Boolean) -> RaRomInspectionResult = { romItem, sys, _ ->
        RaRomInspectionResult(romFileName = romItem.fileName, systemTag = sys)
    },
    libraryNavEvents: Flow<LibraryNavAction>? = null,
    modifier: Modifier = Modifier
) {
    val activeSystems = state.activeSystems
    val sega32xRomList = state.sega32xRomList
    val segacdRomList = state.segacdRomList
    val nesRomList = state.nesRomList
    val gbaRomList = state.gbaRomList
    val gbRomList = state.gbRomList
    val gbcRomList = state.gbcRomList
    val snesRomList = state.snesRomList
    val snesMsu1RomList = state.snesMsu1RomList
    val satellaviewRomList = state.satellaviewRomList
    val sufamiRomList = state.sufamiRomList
    val megadriveMsuRomList = state.megadriveMsuRomList
    val segaGenesisRomList = state.segaGenesisRomList
    val segaMasterSystemRomList = state.segaMasterSystemRomList
    val segaSg1000RomList = state.segaSg1000RomList
    val segaGameGearRomList = state.segaGameGearRomList
    val pceRomList = state.pceRomList
    val pceCdRomList = state.pceCdRomList
    val sgxRomList = state.sgxRomList
    val ngpRomList = state.ngpRomList
    val ngpcRomList = state.ngpcRomList
    val wsRomList = state.wsRomList
    val wscRomList = state.wscRomList
    val atari2600RomList = state.atari2600RomList
    val atari5200RomList = state.atari5200RomList
    val atari7800RomList = state.atari7800RomList
    val atariLynxRomList = state.atariLynxRomList
    val cps1RomList = state.cps1RomList
    val cps2RomList = state.cps2RomList
    val cps3RomList = state.cps3RomList
    val n64RomList = state.n64RomList
    val psxRomList = state.psxRomList
    val dreamcastRomList = state.dreamcastRomList
    val saturnRomList = state.saturnRomList
    val ndsRomList = state.ndsRomList
    val neoGeoRomList = state.neoGeoRomList
    val neoGeoCdRomList = state.neoGeoCdRomList
    val naomiRomList = state.naomiRomList
    val naomi2RomList = state.naomi2RomList
    val atomiswaveRomList = state.atomiswaveRomList
    val gcRomList = state.gcRomList
    val gchdRomList = state.gchdRomList
    val triforceRomList = state.triforceRomList
    val wiiRomList = state.wiiRomList
    val n3dsRomList = state.n3dsRomList
    val pspRomList = state.pspRomList
    val favoriteRoms = state.favoriteRoms
    val recentRomsList = state.recentRomsList
    val coreInfo = state.coreInfo
    val selectedSega32xFolderUri = state.selectedSega32xFolderUri
    val selectedSegacdFolderUri = state.selectedSegacdFolderUri
    val selectedNesFolderUri = state.selectedNesFolderUri
    val selectedGbaFolderUri = state.selectedGbaFolderUri
    val selectedGbFolderUri = state.selectedGbFolderUri
    val selectedGbcFolderUri = state.selectedGbcFolderUri
    val selectedSnesFolderUri = state.selectedSnesFolderUri
    val selectedSnesMsu1FolderUri = state.selectedSnesMsu1FolderUri
    val selectedSatellaviewFolderUri = state.selectedSatellaviewFolderUri
    val selectedSufamiFolderUri = state.selectedSufamiFolderUri
    val selectedMegadriveMsuFolderUri = state.selectedMegadriveMsuFolderUri
    val selectedSegaGenesisFolderUri = state.selectedSegaGenesisFolderUri
    val selectedSegaMasterSystemFolderUri = state.selectedSegaMasterSystemFolderUri
    val selectedSegaSg1000FolderUri = state.selectedSegaSg1000FolderUri
    val selectedSegaGameGearFolderUri = state.selectedSegaGameGearFolderUri
    val selectedPceFolderUri = state.selectedPceFolderUri
    val selectedPceCdFolderUri = state.selectedPceCdFolderUri
    val selectedSgxFolderUri = state.selectedSgxFolderUri
    val selectedNgpFolderUri = state.selectedNgpFolderUri
    val selectedNgpcFolderUri = state.selectedNgpcFolderUri
    val selectedWsFolderUri = state.selectedWsFolderUri
    val selectedWscFolderUri = state.selectedWscFolderUri
    val selectedAtari2600FolderUri = state.selectedAtari2600FolderUri
    val selectedAtari5200FolderUri = state.selectedAtari5200FolderUri
    val selectedAtari7800FolderUri = state.selectedAtari7800FolderUri
    val selectedAtariLynxFolderUri = state.selectedAtariLynxFolderUri
    val selectedCps1FolderUri = state.selectedCps1FolderUri
    val selectedCps2FolderUri = state.selectedCps2FolderUri
    val selectedCps3FolderUri = state.selectedCps3FolderUri
    val selectedN64FolderUri = state.selectedN64FolderUri
    val selectedPsxFolderUri = state.selectedPsxFolderUri
    val selectedDreamcastFolderUri = state.selectedDreamcastFolderUri
    val selectedSaturnFolderUri = state.selectedSaturnFolderUri
    val selectedNdsFolderUri = state.selectedNdsFolderUri
    val selectedNeoGeoFolderUri = state.selectedNeoGeoFolderUri
    val selectedNeoGeoCdFolderUri = state.selectedNeoGeoCdFolderUri
    val selectedNaomiFolderUri = state.selectedNaomiFolderUri
    val selectedNaomi2FolderUri = state.selectedNaomi2FolderUri
    val selectedAtomiswaveFolderUri = state.selectedAtomiswaveFolderUri
    val selectedGcFolderUri = state.selectedGcFolderUri
    val selectedGchdFolderUri = state.selectedGchdFolderUri
    val selectedTriforceFolderUri = state.selectedTriforceFolderUri
    val selectedWiiFolderUri = state.selectedWiiFolderUri
    val selectedN3dsFolderUri = state.selectedN3dsFolderUri
    val selectedPspFolderUri = state.selectedPspFolderUri
    val selectedRomsRootPathUri = state.selectedRomsRootPathUri
    val selectedCoresFolderUri = state.selectedCoresFolderUri
    val availableLocalCores = state.availableLocalCores
    val availableOnlineCores = state.availableOnlineCores
    val biosStatus = state.biosStatus

    val context = LocalContext.current
    val libraryViewModel: GameBoyViewModel = viewModel()
    var searchQuery by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showBiosDialog by remember { mutableStateOf(false) }
    var pendingResumeRomStatus by remember { mutableStateOf<RomSavesStatus?>(null) }
    var showDeleteLibraryDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteIndividualDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteGeneralDialog by remember { mutableStateOf(false) }
    var quickRaModalTarget by remember { mutableStateOf<Pair<RomItem, String>?>(null) }

    // Intercept physical Back button so user returns to Game/Home screen
    BackHandler {
        if (quickRaModalTarget != null) {
            quickRaModalTarget = null
        } else if (showSearchDialog) {
            showSearchDialog = false
        } else if (showBiosDialog) {
            showBiosDialog = false
        } else if (pendingResumeRomStatus != null) {
            pendingResumeRomStatus = null
        } else {
            onBackToGame()
        }
    }

    var selectedGameInfoRomFileName by rememberSaveable { mutableStateOf<String?>(null) }

    val allFavoriteRoms = remember(selectedLibraryTab, isInSystemDetailView, selectedGameInfoRomFileName != null, favoriteRoms, sega32xRomList, segacdRomList, nesRomList, gbaRomList, gbRomList, gbcRomList, snesRomList, snesMsu1RomList, satellaviewRomList, sufamiRomList, megadriveMsuRomList, segaGenesisRomList, segaMasterSystemRomList, segaSg1000RomList, segaGameGearRomList, pceRomList, pceCdRomList, sgxRomList, ngpRomList, ngpcRomList, wsRomList, wscRomList, atari2600RomList, atari5200RomList, atari7800RomList, atariLynxRomList, cps1RomList, cps2RomList, cps3RomList, n64RomList, psxRomList, dreamcastRomList, saturnRomList, ndsRomList, neoGeoRomList, neoGeoCdRomList, naomiRomList, naomi2RomList, atomiswaveRomList, gcRomList, gchdRomList, triforceRomList, wiiRomList, n3dsRomList, pspRomList) {
        if (selectedLibraryTab != LibraryTab.FAVORITES || (!isInSystemDetailView && selectedGameInfoRomFileName == null) || favoriteRoms.isEmpty()) {
            emptyList()
        } else {
            val result = ArrayList<RomItem>(favoriteRoms.size)
            val seen = HashSet<String>(favoriteRoms.size * 2)
            val allLists = listOf(
                sega32xRomList, segacdRomList, nesRomList, gbaRomList, gbRomList, gbcRomList,
                snesRomList, snesMsu1RomList, satellaviewRomList, sufamiRomList, megadriveMsuRomList,
                segaGenesisRomList, segaMasterSystemRomList, segaSg1000RomList, segaGameGearRomList,
                pceRomList, pceCdRomList, sgxRomList, ngpRomList, ngpcRomList, wsRomList, wscRomList,
                atari2600RomList, atari5200RomList, atari7800RomList, atariLynxRomList,
                cps1RomList, cps2RomList, cps3RomList, n64RomList, psxRomList, dreamcastRomList,
                saturnRomList, ndsRomList, neoGeoRomList, neoGeoCdRomList, naomiRomList, naomi2RomList,
                atomiswaveRomList, gcRomList, gchdRomList, triforceRomList, wiiRomList, n3dsRomList, pspRomList
            )
            for (roms in allLists) {
                for (rom in roms) {
                    if (rom.isFavorite(favoriteRoms)) {
                        val key = "${rom.systemTag}:${rom.fileName}"
                        if (seen.add(key)) {
                            result.add(rom)
                        }
                    }
                }
            }
            result
        }
    }

    val activeRomList = when (selectedLibraryTab) {
        LibraryTab.SEGA_32X -> sega32xRomList
        LibraryTab.SEGA_CD -> segacdRomList
        LibraryTab.NES -> nesRomList
        LibraryTab.GAME_BOY_ADVANCE -> gbaRomList
        LibraryTab.RECENTS -> recentRomsList
        LibraryTab.GAME_BOY -> gbRomList
        LibraryTab.GAME_BOY_COLOR -> gbcRomList
        LibraryTab.SNES -> snesRomList
        LibraryTab.SNES_MSU1 -> snesMsu1RomList
        LibraryTab.SATELLAVIEW -> satellaviewRomList
        LibraryTab.SUFAMI_TURBO -> sufamiRomList
        LibraryTab.MEGADRIVE_MSU -> megadriveMsuRomList
        LibraryTab.SEGA_GENESIS -> segaGenesisRomList
        LibraryTab.SEGA_MASTER_SYSTEM -> segaMasterSystemRomList
        LibraryTab.SEGA_SG1000 -> segaSg1000RomList
        LibraryTab.SEGA_GAME_GEAR -> segaGameGearRomList
        LibraryTab.PC_ENGINE -> pceRomList
        LibraryTab.PC_ENGINE_CD -> pceCdRomList
        LibraryTab.SUPERGRAFX -> sgxRomList
        LibraryTab.NEO_GEO_POCKET -> ngpRomList
        LibraryTab.NEO_GEO_POCKET_COLOR -> ngpcRomList
        LibraryTab.WONDERSWAN -> wsRomList
        LibraryTab.WONDERSWAN_COLOR -> wscRomList
        LibraryTab.ATARI_2600 -> atari2600RomList
        LibraryTab.ATARI_5200 -> atari5200RomList
        LibraryTab.ATARI_7800 -> atari7800RomList
        LibraryTab.ATARI_LYNX -> atariLynxRomList
        LibraryTab.CPS1 -> cps1RomList
        LibraryTab.CPS2 -> cps2RomList
        LibraryTab.CPS3 -> cps3RomList
        LibraryTab.NINTENDO_64 -> n64RomList
        LibraryTab.PLAYSTATION -> psxRomList
        LibraryTab.DREAMCAST -> dreamcastRomList
        LibraryTab.SATURN -> saturnRomList
        LibraryTab.NINTENDO_DS -> ndsRomList
        LibraryTab.NINTENDO_3DS -> n3dsRomList
        LibraryTab.SONY_PSP -> pspRomList
        LibraryTab.NEO_GEO -> neoGeoRomList
        LibraryTab.NEO_GEO_CD -> neoGeoCdRomList
        LibraryTab.NAOMI -> naomiRomList
        LibraryTab.NAOMI_2 -> naomi2RomList
        LibraryTab.ATOMISWAVE -> atomiswaveRomList
        LibraryTab.GAMECUBE -> gcRomList
        LibraryTab.GAMECUBE_HD -> gchdRomList
        LibraryTab.TRIFORCE -> triforceRomList
        LibraryTab.WII -> wiiRomList
        LibraryTab.FAVORITES -> allFavoriteRoms
    }

    // Only filter, sort, and build the A-Z index when actually viewing the game list (never while spinning the System Wheel!)
    val needsRomListComputation = isInSystemDetailView || searchQuery.isNotBlank() || selectedGameInfoRomFileName != null
    val sortCacheKey = remember(needsRomListComputation, activeRomList, searchQuery, cleanRomTitles, selectedLibraryTab, librarySortAscending) {
        if (!needsRomListComputation) ""
        else LibraryPreloadCache.buildSortCacheKey(selectedLibraryTab, activeRomList, searchQuery, cleanRomTitles, librarySortAscending)
    }
    val sortedRomsState by produceState(
        initialValue = remember(needsRomListComputation, sortCacheKey, activeRomList.size) {
            val cached = if (needsRomListComputation && activeRomList.isNotEmpty()) LibraryPreloadCache.get(sortCacheKey) else null
            if (cached != null) SortedRomsState(cacheKey = sortCacheKey, roms = cached.first, letterIndexMap = cached.second, isComputing = false)
            else SortedRomsState(cacheKey = sortCacheKey)
        },
        key1 = needsRomListComputation,
        key2 = sortCacheKey
    ) {
        if (!needsRomListComputation || activeRomList.isEmpty()) {
            value = SortedRomsState(cacheKey = sortCacheKey)
            return@produceState
        }
        val cached = LibraryPreloadCache.get(sortCacheKey)
        if (cached != null) {
            value = SortedRomsState(cacheKey = sortCacheKey, roms = cached.first, letterIndexMap = cached.second, isComputing = false)
            return@produceState
        }
        value = SortedRomsState(cacheKey = sortCacheKey, isComputing = true)
        val computed = withContext(Dispatchers.Default) {
            LibraryPreloadCache.computeSortedRomsAndIndex(
                activeRomList = activeRomList,
                searchQuery = searchQuery,
                cleanRomTitles = cleanRomTitles,
                librarySortAscending = librarySortAscending,
                isRecentsTab = (selectedLibraryTab == LibraryTab.RECENTS)
            )
        }
        LibraryPreloadCache.put(sortCacheKey, computed)
        value = SortedRomsState(cacheKey = sortCacheKey, roms = computed.first, letterIndexMap = computed.second, isComputing = false)
    }
    val effectiveSortedState = remember(needsRomListComputation, sortCacheKey, activeRomList.size, sortedRomsState) {
        when {
            !needsRomListComputation || activeRomList.isEmpty() -> SortedRomsState(cacheKey = sortCacheKey)
            sortedRomsState.cacheKey == sortCacheKey -> sortedRomsState
            else -> {
                val cached = LibraryPreloadCache.get(sortCacheKey)
                if (cached != null) {
                    SortedRomsState(cacheKey = sortCacheKey, roms = cached.first, letterIndexMap = cached.second, isComputing = false)
                } else {
                    SortedRomsState(cacheKey = sortCacheKey, isComputing = true)
                }
            }
        }
    }
    val sortedFilteredRoms = effectiveSortedState.roms
    val letterIndexMap = effectiveSortedState.letterIndexMap
    val isSortingSystemRoms = effectiveSortedState.isComputing

    val currentSystemTag = remember(selectedLibraryTab) {
        when (selectedLibraryTab) {
            LibraryTab.NES -> "NES"
            LibraryTab.GAME_BOY_ADVANCE -> "GBA"
            LibraryTab.SEGA_32X -> "32X"
            LibraryTab.SEGA_CD -> "SEGACD"
            LibraryTab.GAME_BOY -> "GB"
            LibraryTab.GAME_BOY_COLOR -> "GBC"
            LibraryTab.SNES -> "SNES"
            LibraryTab.SNES_MSU1 -> "MSU1"
            LibraryTab.SATELLAVIEW -> "SATELLAVIEW"
            LibraryTab.SUFAMI_TURBO -> "SUFAMI"
            LibraryTab.MEGADRIVE_MSU -> "MEGADRIVE_MSU"
            LibraryTab.SEGA_GENESIS -> "MD"
            LibraryTab.SEGA_MASTER_SYSTEM -> "SMS"
            LibraryTab.SEGA_SG1000 -> "SG1000"
            LibraryTab.SEGA_GAME_GEAR -> "GG"
            LibraryTab.PC_ENGINE -> "PCE"
            LibraryTab.PC_ENGINE_CD -> "PCECD"
            LibraryTab.SUPERGRAFX -> "SGX"
            LibraryTab.NEO_GEO_POCKET -> "NGP"
            LibraryTab.NEO_GEO_POCKET_COLOR -> "NGPC"
            LibraryTab.WONDERSWAN -> "WS"
            LibraryTab.WONDERSWAN_COLOR -> "WSC"
            LibraryTab.ATARI_2600 -> "ATARI2600"
            LibraryTab.ATARI_5200 -> "ATARI5200"
            LibraryTab.ATARI_7800 -> "ATARI7800"
            LibraryTab.ATARI_LYNX -> "LYNX"
            LibraryTab.CPS1 -> "CPS1"
            LibraryTab.CPS2 -> "CPS2"
            LibraryTab.CPS3 -> "CPS3"
            LibraryTab.NINTENDO_64 -> "N64"
            LibraryTab.PLAYSTATION -> "PSX"
            LibraryTab.DREAMCAST -> "DREAMCAST"
            LibraryTab.SATURN -> "SATURN"
            LibraryTab.NINTENDO_DS -> "NDS"
            LibraryTab.NINTENDO_3DS -> "3DS"
            LibraryTab.SONY_PSP -> "PSP"
            LibraryTab.NEO_GEO -> "NEOGEO"
            LibraryTab.NEO_GEO_CD -> "NEOGEOCD"
            LibraryTab.NAOMI -> "NAOMI"
            LibraryTab.NAOMI_2 -> "NAOMI2"
            LibraryTab.ATOMISWAVE -> "ATOMISWAVE"
            LibraryTab.GAMECUBE -> "GC"
            LibraryTab.GAMECUBE_HD -> "GCHD"
            LibraryTab.TRIFORCE -> "TRIFORCE"
            LibraryTab.WII -> "WII"
            else -> null
        }
    }

    val needsRomTagMap = isInSystemDetailView || selectedGameInfoRomFileName != null
    val romSystemTagMap = remember(
        needsRomTagMap,
        nesRomList, gbaRomList, sega32xRomList, segacdRomList, gbRomList, gbcRomList, snesRomList, snesMsu1RomList, satellaviewRomList, sufamiRomList,
        megadriveMsuRomList, segaGenesisRomList, segaMasterSystemRomList, segaSg1000RomList, segaGameGearRomList, pceRomList, pceCdRomList,
        sgxRomList, ngpRomList, ngpcRomList, wsRomList, wscRomList,
        atari2600RomList, atari5200RomList, atari7800RomList, atariLynxRomList,
        cps1RomList, cps2RomList, cps3RomList, n64RomList, psxRomList, dreamcastRomList, saturnRomList, ndsRomList,
        neoGeoRomList, neoGeoCdRomList, naomiRomList, naomi2RomList, atomiswaveRomList, gcRomList, gchdRomList, triforceRomList, wiiRomList, n3dsRomList, pspRomList
    ) {
        if (!needsRomTagMap) return@remember emptyMap<String, String>()
        val map = HashMap<String, String>()
        nesRomList.forEach { map[it.fileName.lowercase()] = "NES" }
        gbaRomList.forEach { map[it.fileName.lowercase()] = "GBA" }
        sega32xRomList.forEach { map[it.fileName.lowercase()] = "32X" }
        segacdRomList.forEach { map[it.fileName.lowercase()] = "SEGACD" }
        gbRomList.forEach { map[it.fileName.lowercase()] = "GB" }
        gbcRomList.forEach { map[it.fileName.lowercase()] = "GBC" }
        snesRomList.forEach { map[it.fileName.lowercase()] = "SNES" }
        snesMsu1RomList.forEach { map[it.fileName.lowercase()] = "MSU1" }
        satellaviewRomList.forEach { map[it.fileName.lowercase()] = "SATELLAVIEW" }
        sufamiRomList.forEach { map[it.fileName.lowercase()] = "SUFAMI" }
        megadriveMsuRomList.forEach { map[it.fileName.lowercase()] = "MEGADRIVE_MSU" }
        segaGenesisRomList.forEach { map[it.fileName.lowercase()] = "MD" }
        segaMasterSystemRomList.forEach { map[it.fileName.lowercase()] = "SMS" }
        segaSg1000RomList.forEach { map[it.fileName.lowercase()] = "SG1000" }
        segaGameGearRomList.forEach { map[it.fileName.lowercase()] = "GG" }
        pceRomList.forEach { map[it.fileName.lowercase()] = "PCE" }
        pceCdRomList.forEach { map[it.fileName.lowercase()] = "PCECD" }
        sgxRomList.forEach { map[it.fileName.lowercase()] = "SGX" }
        ngpRomList.forEach { map[it.fileName.lowercase()] = "NGP" }
        ngpcRomList.forEach { map[it.fileName.lowercase()] = "NGPC" }
        wsRomList.forEach { map[it.fileName.lowercase()] = "WS" }
        wscRomList.forEach { map[it.fileName.lowercase()] = "WSC" }
        atari2600RomList.forEach { map[it.fileName.lowercase()] = "ATARI2600" }
        atari5200RomList.forEach { map[it.fileName.lowercase()] = "ATARI5200" }
        atari7800RomList.forEach { map[it.fileName.lowercase()] = "ATARI7800" }
        atariLynxRomList.forEach { map[it.fileName.lowercase()] = "LYNX" }
        cps1RomList.forEach { map[it.fileName.lowercase()] = "CPS1" }
        cps2RomList.forEach { map[it.fileName.lowercase()] = "CPS2" }
        cps3RomList.forEach { map[it.fileName.lowercase()] = "CPS3" }
        n64RomList.forEach { map[it.fileName.lowercase()] = "N64" }
        psxRomList.forEach { map[it.fileName.lowercase()] = "PSX" }
        dreamcastRomList.forEach { map[it.fileName.lowercase()] = "DREAMCAST" }
        saturnRomList.forEach { map[it.fileName.lowercase()] = "SATURN" }
        ndsRomList.forEach { map[it.fileName.lowercase()] = "NDS" }
        n3dsRomList.forEach { map[it.fileName.lowercase()] = "3DS" }
        pspRomList.forEach {
            map[it.fileName.lowercase()] = "PSP"
            map["${it.uri}"] = "PSP"
        }
        neoGeoRomList.forEach {
            map[it.fileName.lowercase()] = "NEOGEO"
            map["${it.uri}"] = "NEOGEO"
        }
        neoGeoCdRomList.forEach {
            map[it.fileName.lowercase()] = "NEOCD"
            map["${it.uri}"] = "NEOCD"
        }
        naomiRomList.forEach {
            map[it.fileName.lowercase()] = "NAOMI"
            map["${it.uri}"] = "NAOMI"
        }
        naomi2RomList.forEach {
            map[it.fileName.lowercase()] = "NAOMI2"
            map["${it.uri}"] = "NAOMI2"
        }
        atomiswaveRomList.forEach {
            map[it.fileName.lowercase()] = "ATOMISWAVE"
            map["${it.uri}"] = "ATOMISWAVE"
        }
        gcRomList.forEach {
            map[it.fileName.lowercase()] = "GC"
            map["${it.uri}"] = "GC"
        }
        gchdRomList.forEach {
            if (!map.containsKey(it.fileName.lowercase())) {
                map[it.fileName.lowercase()] = "GCHD"
            }
            if (!map.containsKey("${it.uri}")) {
                map["${it.uri}"] = "GCHD"
            }
        }
        triforceRomList.forEach {
            map[it.fileName.lowercase()] = "TRIFORCE"
            map["${it.uri}"] = "TRIFORCE"
        }
        wiiRomList.forEach {
            map[it.fileName.lowercase()] = "WII"
            map["${it.uri}"] = "WII"
        }

        map.keys.toList().forEach { fn ->
            val currentVal = map[fn]
            val fnExt = fn.substringAfterLast('.', "").lowercase()
            if (currentVal == "NEOCD" || currentVal == "NEOGEO") {
                if (fnExt in setOf("chd", "cue", "ccd", "iso")) {
                    map[fn] = "NEOCD"
                } else if (fnExt in setOf("zip", "7z", "neo")) {
                    map[fn] = "NEOGEO"
                }
            }
        }
        map
    }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp

    androidx.activity.compose.BackHandler(enabled = isInSystemDetailView) {
        onSetInSystemDetailView(false)
    }

    var previousLibraryTab by rememberSaveable { mutableStateOf(selectedLibraryTab.name) }
    var lastScrolledRomName by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedRomIndex by rememberSaveable { mutableStateOf(0) }

    // Reset focusedRomIndex when searching or switching system
    LaunchedEffect(searchQuery) {
        focusedRomIndex = 0
    }

    // Scroll to the very top ONLY when switching to a different system tab inside the game list
    LaunchedEffect(isInSystemDetailView, selectedLibraryTab, sortedFilteredRoms.size) {
        if (isInSystemDetailView && previousLibraryTab != selectedLibraryTab.name) {
            previousLibraryTab = selectedLibraryTab.name
            lastScrolledRomName = null
            focusedRomIndex = 0
            val size = sortedFilteredRoms.size
            val initialIndex = if (size > 0) 50000 - (50000 % size) else 0
            listState.scrollToItem(initialIndex, 0)
            gridState.scrollToItem(initialIndex, 0)
        }
    }

    // Restore scroll position and focus to the last played game when returning from game or entering system
    LaunchedEffect(sortedFilteredRoms, lastPlayedRomFileName, isInSystemDetailView) {
        if (isInSystemDetailView && !lastPlayedRomFileName.isNullOrBlank() && sortedFilteredRoms.isNotEmpty()) {
            val targetIndex = sortedFilteredRoms.indexOfFirst { it.fileName.equals(lastPlayedRomFileName, ignoreCase = true) }
            if (targetIndex >= 0) {
                focusedRomIndex = targetIndex
                if (lastScrolledRomName != lastPlayedRomFileName) {
                    lastScrolledRomName = lastPlayedRomFileName
                    val size = sortedFilteredRoms.size
                    val initialIndex = if (size > 0) (50000 - (50000 % size)) + targetIndex else 0
                    try {
                        listState.scrollToItem(initialIndex, 0)
                        gridState.scrollToItem(initialIndex, 0)
                    } catch (_: Exception) {}
                }
            }
        }
    }

    // Complete fixed alphabet A-Z (26 constant slots for precise distance calculation)
    val FULL_ALPHABET = remember { ('A'..'Z').map { it.toString() } }

    fun findTargetIndex(letter: String): Int {
        if (sortedFilteredRoms.isEmpty()) return 0
        if (letterIndexMap.containsKey(letter)) return letterIndexMap[letter]!!
        val char = letter.firstOrNull() ?: return 0
        if (char in 'A'..'Z') {
            // Find preceding group so pressing 'M' when no 'M' exist doesn't skip forward to 'P'
            for (c in char downTo 'A') {
                val k = c.toString()
                if (letterIndexMap.containsKey(k)) return letterIndexMap[k]!!
            }
            return 0
        }
        return 0
    }

    var activeScrubLetter by remember { mutableStateOf<String?>(null) }

    val handleRomClick: (RomItem) -> Unit = { rom ->
        android.util.Log.i("ROM_LAUNCH", "Clic detectado en juego: ${rom.internalTitle.ifBlank { rom.fileName }}, ruta: ${rom.uri}")
        TelemetryLogger.log("ROM_LAUNCH", "Clic detectado en juego: ${rom.internalTitle.ifBlank { rom.fileName }} (${rom.fileName})")
        val targetIndex = sortedFilteredRoms.indexOfFirst { it.fileName.equals(rom.fileName, ignoreCase = true) }
        if (targetIndex >= 0) {
            focusedRomIndex = targetIndex
            lastScrolledRomName = rom.fileName
        }
        val savesStatus = getRomSavesStatus(rom)
        if (savesStatus.availableSlots.isNotEmpty()) {
            pendingResumeRomStatus = savesStatus
        } else {
            onPlayRom(rom)
        }
    }

    val activeSystemIds = remember(activeSystems) {
        activeSystems.map { SystemPathResolver.normalizeSystemId(it.id) }.toSet()
    }

    val systemTabs = remember(
        sega32xRomList.size,
        segacdRomList.size,
        nesRomList.size,
        gbaRomList.size,
        recentRomsList.size,
        gbRomList.size,
        gbcRomList.size,
        snesRomList.size,
        snesMsu1RomList.size,
        satellaviewRomList.size,
        sufamiRomList.size,
        megadriveMsuRomList.size,
        segaGenesisRomList.size,
        segaMasterSystemRomList.size,
        segaSg1000RomList.size,
        segaGameGearRomList.size,
        pceRomList.size,
        pceCdRomList.size,
        sgxRomList.size,
        ngpRomList.size,
        ngpcRomList.size,
        wsRomList.size,
        wscRomList.size,
        atari2600RomList.size,
        atari5200RomList.size,
        atari7800RomList.size,
        atariLynxRomList.size,
        cps1RomList.size,
        cps2RomList.size,
        cps3RomList.size,
        n64RomList.size,
        psxRomList.size,
        dreamcastRomList.size,
        saturnRomList.size,
        ndsRomList.size,
        neoGeoRomList.size,
        neoGeoCdRomList.size,
        naomiRomList.size,
        naomi2RomList.size,
        atomiswaveRomList.size,
        gcRomList.size,
        gchdRomList.size,
        triforceRomList.size,
        wiiRomList.size,
        n3dsRomList.size,
        pspRomList.size,
        favoriteRoms.size,
        showRecentsTab,
        librarySystemSortMode,
        activeSystems,
        systemGameCounts
    ) {
        fun countFor(roms: List<RomItem>, vararg sysKeys: String): Int {
            if (roms.isNotEmpty()) return roms.size
            for (k in sysKeys) {
                val c = systemGameCounts[k] ?: systemGameCounts[k.lowercase()] ?: systemGameCounts[k.uppercase()]
                if (c != null && c > 0) return c
            }
            return 0
        }

        val list = mutableListOf<SystemTabItem>()

        if (showRecentsTab && recentRomsList.isNotEmpty()) {
            list.add(SystemTabItem(LibraryTab.RECENTS, "Recientes", Icons.Default.Schedule, Color(0xFF88C0D0), recentRomsList.size, "RECENTS"))
        }

        val nesCount = countFor(nesRomList, "nes", "NES")
        val smsCount = countFor(segaMasterSystemRomList, "sms", "mastersystem", "MASTERSYSTEM", "Sega Master System")
        val sg1000Count = countFor(segaSg1000RomList, "sg1000", "SG1000", "Sega SG-1000")
        val pceCount = countFor(pceRomList, "pce", "pcengine", "PCE", "PC Engine")
        val pceCdCount = countFor(pceCdRomList, "pcenginecd", "pcecd", "PCECD", "PC Engine CD")
        val mdCount = countFor(segaGenesisRomList, "genesis", "megadrive", "MEGADRIVE", "Sega Genesis")
        val sgxCount = countFor(sgxRomList, "supergrafx", "sgx", "SUPERGRAFX", "SuperGrafx")
        val gbCount = countFor(gbRomList, "gb", "gameboy", "GB", "Game Boy")
        val snesCount = countFor(snesRomList, "snes", "SNES", "Super Nintendo")
        val snesMsu1Count = countFor(snesMsu1RomList, "snes_msu1", "msu1", "MSU1", "SNES MSU-1")
        val satellaviewCount = countFor(satellaviewRomList, "satellaview", "SATELLAVIEW", "BS-X", "Nintendo Satellaview")
        val sufamiCount = countFor(sufamiRomList, "sufami", "SUFAMI", "Sufami Turbo")
        val mdMsuCount = countFor(megadriveMsuRomList, "megadrive_msu", "MEGADRIVE_MSU", "md_msu", "msumd", "Mega Drive MSU", "Mega Drive MSU (CD Audio)", "Sega Mega Drive MSU")
        val ggCount = countFor(segaGameGearRomList, "gamegear", "GAMEGEAR", "Sega Game Gear")
        val segacdCount = countFor(segacdRomList, "segacd", "sega_cd", "megacd", "mega_cd", "SEGACD", "MEGACD", "scd", "Sega CD", "Mega CD")
        val s32xCount = countFor(sega32xRomList, "sega32x", "32X", "Sega 32X")
        val gbcCount = countFor(gbcRomList, "gbc", "gameboycolor", "GBC", "Game Boy Color")
        val ngpCount = countFor(ngpRomList, "ngp", "neogeopocket", "NGP", "Neo Geo Pocket")
        val ngpcCount = countFor(ngpcRomList, "ngpc", "neogeopocketcolor", "NGPC", "Neo Geo Pocket Color")
        val wsCount = countFor(wsRomList, "wonderswan", "ws", "WSWAN", "WonderSwan")
        val wscCount = countFor(wscRomList, "wonderswancolor", "wsc", "WSWANC", "WonderSwan Color")
        val gbaCount = countFor(gbaRomList, "gba", "gameboyadvance", "GBA", "Game Boy Advance")
        val atari2600Count = countFor(atari2600RomList, "atari2600", "a2600", "ATARI2600", "Atari 2600")
        val atari5200Count = countFor(atari5200RomList, "atari5200", "a5200", "ATARI5200", "Atari 5200")
        val atari7800Count = countFor(atari7800RomList, "atari7800", "a7800", "ATARI7800", "Atari 7800")
        val atariLynxCount = countFor(atariLynxRomList, "lynx", "atarilynx", "LYNX", "Atari Lynx")
        val cps1Count = countFor(cps1RomList, "cps1", "CPS1", "cps1")
        val cps2Count = countFor(cps2RomList, "cps2", "CPS2", "cps2")
        val cps3Count = countFor(cps3RomList, "cps3", "CPS3", "cps3")
        val n64Count = countFor(n64RomList, "n64", "nintendo64", "N64", "Nintendo 64")
        val psxCount = countFor(psxRomList, "psx", "playstation", "PSX", "Sony PlayStation")
        val dreamcastCount = countFor(dreamcastRomList, "dreamcast", "dc", "DREAMCAST", "DC", "Sega Dreamcast")
        val saturnCount = countFor(saturnRomList, "saturn", "sega_saturn", "SATURN", "Sega Saturn")
        val ndsCount = countFor(ndsRomList, "nds", "ds", "NDS", "Nintendo DS")
        val n3dsCount = countFor(n3dsRomList, "3ds", "n3ds", "3DS", "Nintendo 3DS")
        val neoGeoCount = countFor(neoGeoRomList, "neogeo", "ng", "NEOGEO", "NG", "SNK Neo Geo")
        val neoGeoCdCount = countFor(neoGeoCdRomList, "neogeocd", "neocd", "NEOGEOCD", "NEOCD", "SNK Neo Geo CD")
        val naomiCount = countFor(naomiRomList, "naomi", "NAOMI", "Sega NAOMI")
        val naomi2Count = countFor(naomi2RomList, "naomi2", "NAOMI2", "Sega NAOMI 2")
        val atomiswaveCount = countFor(atomiswaveRomList, "atomiswave", "ATOMISWAVE", "Sammy Atomiswave")
        val gcCount = countFor(gcRomList, "gc", "gamecube", "ngc", "GC", "GAMECUBE", "Nintendo GameCube")
        val gchdCount = countFor(gchdRomList, "gchd", "gamecubehd", "gamecube_hd", "GCHD", "GAMECUBEHD", "Nintendo GameCube HD")
        val triforceCount = countFor(triforceRomList, "triforce", "sega_triforce", "segatriforce", "TRIFORCE", "Sega Triforce")
        val wiiCount = countFor(wiiRomList, "wii", "nintendowii", "WII", "Nintendo Wii")
        val pspCount = countFor(pspRomList, "psp", "sony_psp", "PSP", "Sony PSP")

        if (librarySystemSortMode == "RELEASE_YEAR") {
            list.add(SystemTabItem(LibraryTab.ATARI_2600, "A2600", Icons.Default.VideogameAsset, Color(0xFFE65100), atari2600Count, "ATARI2600"))
            list.add(SystemTabItem(LibraryTab.ATARI_5200, "A5200", Icons.Default.VideogameAsset, Color(0xFFEF6C00), atari5200Count, "ATARI5200"))
            list.add(SystemTabItem(LibraryTab.SEGA_SG1000, "SG-1000", Icons.Default.VideogameAsset, Color(0xFFE06C75), sg1000Count, "SG1000"))
            list.add(SystemTabItem(LibraryTab.NES, "NES", Icons.Default.VideogameAsset, Color(0xFFE57373), nesCount, "NES"))
            list.add(SystemTabItem(LibraryTab.SEGA_MASTER_SYSTEM, "SMS", Icons.Default.VideogameAsset, Color(0xFFD08770), smsCount, "MASTERSYSTEM"))
            list.add(SystemTabItem(LibraryTab.ATARI_7800, "A7800", Icons.Default.VideogameAsset, Color(0xFFF57C00), atari7800Count, "ATARI7800"))
            list.add(SystemTabItem(LibraryTab.PC_ENGINE, "PCE", Icons.Default.VideogameAsset, Color(0xFFFF7043), pceCount, "PCE"))
            list.add(SystemTabItem(LibraryTab.PC_ENGINE_CD, "PCE CD", Icons.Default.VideogameAsset, Color(0xFFFF7043), pceCdCount, "PCECD"))
            list.add(SystemTabItem(LibraryTab.SEGA_GENESIS, "MD", Icons.Default.VideogameAsset, Color(0xFFEBCB8B), mdCount, "MEGADRIVE"))
            list.add(SystemTabItem(LibraryTab.MEGADRIVE_MSU, "MD MSU", Icons.Default.VideogameAsset, Color(0xFF38BDF8), mdMsuCount, "MEGADRIVE_MSU"))
            list.add(SystemTabItem(LibraryTab.SUPERGRAFX, "SGX", Icons.Default.VideogameAsset, Color(0xFF26A69A), sgxCount, "SUPERGRAFX"))
            list.add(SystemTabItem(LibraryTab.GAME_BOY, "GB", Icons.Default.SportsEsports, Color(0xFFA3BE8C), gbCount, "GB"))
            list.add(SystemTabItem(LibraryTab.ATARI_LYNX, "LYNX", Icons.Default.SportsEsports, Color(0xFF4E342E), atariLynxCount, "LYNX"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO, "NEOGEO", Icons.Default.VideogameAsset, Color(0xFFD32F2F), neoGeoCount, "NEOGEO"))
            list.add(SystemTabItem(LibraryTab.SNES, "SNES", Icons.Default.VideogameAsset, Color(0xFF81A1C1), snesCount, "SNES"))
            list.add(SystemTabItem(LibraryTab.SNES_MSU1, "MSU-1", Icons.Default.VideogameAsset, Color(0xFF88C0D0), snesMsu1Count, "MSU1"))
            list.add(SystemTabItem(LibraryTab.SEGA_GAME_GEAR, "GG", Icons.Default.SportsEsports, Color(0xFF88C0D0), ggCount, "GAMEGEAR"))
            list.add(SystemTabItem(LibraryTab.SEGA_CD, "SCD", Icons.Default.VideogameAsset, Color(0xFFFFD54F), segacdCount, "SEGACD"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO_CD, "NEOCD", Icons.Default.VideogameAsset, Color(0xFFC2185B), neoGeoCdCount, "NEOGEOCD"))
            list.add(SystemTabItem(LibraryTab.SEGA_32X, "32X", Icons.Default.VideogameAsset, Color(0xFFE5A93C), s32xCount, "32X"))
            list.add(SystemTabItem(LibraryTab.SATELLAVIEW, "BS-X", Icons.Default.VideogameAsset, Color(0xFF7C4DFF), satellaviewCount, "SATELLAVIEW"))
            list.add(SystemTabItem(LibraryTab.SUFAMI_TURBO, "SUFAMI", Icons.Default.VideogameAsset, Color(0xFFFF4081), sufamiCount, "SUFAMI"))
            list.add(SystemTabItem(LibraryTab.GAME_BOY_COLOR, "GBC", Icons.Default.SportsEsports, Color(0xFFB48EAD), gbcCount, "GBC"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO_POCKET, "NGP", Icons.Default.SportsEsports, Color(0xFF42A5F5), ngpCount, "NGP"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO_POCKET_COLOR, "NGPC", Icons.Default.SportsEsports, Color(0xFF00E5FF), ngpcCount, "NGPC"))
            list.add(SystemTabItem(LibraryTab.WONDERSWAN, "WS", Icons.Default.SportsEsports, Color(0xFF78909C), wsCount, "wonderswan"))
            list.add(SystemTabItem(LibraryTab.WONDERSWAN_COLOR, "WSC", Icons.Default.SportsEsports, Color(0xFFAB47BC), wscCount, "wonderswancolor"))
            list.add(SystemTabItem(LibraryTab.GAME_BOY_ADVANCE, "GBA", Icons.Default.SportsEsports, Color(0xFF9575CD), gbaCount, "GBA"))
            list.add(SystemTabItem(LibraryTab.PLAYSTATION, "PSX", Icons.Default.VideogameAsset, Color(0xFF003791), psxCount, "PSX"))
            list.add(SystemTabItem(LibraryTab.SATURN, "SATURN", Icons.Default.VideogameAsset, Color(0xFF673AB7), saturnCount, "SATURN"))
            list.add(SystemTabItem(LibraryTab.NINTENDO_64, "N64", Icons.Default.VideogameAsset, Color(0xFF43A047), n64Count, "N64"))
            list.add(SystemTabItem(LibraryTab.CPS1, "CPS1", Icons.Default.VideogameAsset, Color(0xFFE53935), cps1Count, "CPS1"))
            list.add(SystemTabItem(LibraryTab.CPS2, "CPS2", Icons.Default.VideogameAsset, Color(0xFF1E88E5), cps2Count, "CPS2"))
            list.add(SystemTabItem(LibraryTab.CPS3, "CPS3", Icons.Default.VideogameAsset, Color(0xFF8E24AA), cps3Count, "CPS3"))
            list.add(SystemTabItem(LibraryTab.NAOMI, "NAOMI", Icons.Default.VideogameAsset, Color(0xFF00ACC1), naomiCount, "NAOMI"))
            list.add(SystemTabItem(LibraryTab.DREAMCAST, "DC", Icons.Default.VideogameAsset, Color(0xFF1C3B87), dreamcastCount, "DREAMCAST"))
            list.add(SystemTabItem(LibraryTab.NAOMI_2, "NAOMI 2", Icons.Default.VideogameAsset, Color(0xFFFF8F00), naomi2Count, "NAOMI2"))
            list.add(SystemTabItem(LibraryTab.GAMECUBE, "GAMECUBE", Icons.Default.VideogameAsset, Color(0xFF5E35B1), gcCount, "GC"))
            list.add(SystemTabItem(LibraryTab.GAMECUBE_HD, "GAMECUBE HD", Icons.Default.VideogameAsset, Color(0xFFAB47BC), gchdCount, "GCHD"))
            list.add(SystemTabItem(LibraryTab.TRIFORCE, "TRIFORCE", Icons.Default.VideogameAsset, Color(0xFF1E88E5), triforceCount, "TRIFORCE"))
            list.add(SystemTabItem(LibraryTab.ATOMISWAVE, "ATOMISWAVE", Icons.Default.VideogameAsset, Color(0xFF00897B), atomiswaveCount, "ATOMISWAVE"))
            list.add(SystemTabItem(LibraryTab.NINTENDO_DS, "NDS", Icons.Default.SportsEsports, Color(0xFF0288D1), ndsCount, "NDS"))
            list.add(SystemTabItem(LibraryTab.SONY_PSP, "PSP", Icons.Default.SportsEsports, Color(0xFF1565C0), pspCount, "PSP"))
            list.add(SystemTabItem(LibraryTab.WII, "WII", Icons.Default.VideogameAsset, Color(0xFF29B6F6), wiiCount, "WII"))
            list.add(SystemTabItem(LibraryTab.NINTENDO_3DS, "3DS", Icons.Default.SportsEsports, Color(0xFFD32F2F), n3dsCount, "3DS"))
        } else {
            list.add(SystemTabItem(LibraryTab.NES, "NES", Icons.Default.VideogameAsset, Color(0xFFE57373), nesCount, "NES"))
            list.add(SystemTabItem(LibraryTab.SEGA_32X, "32X", Icons.Default.VideogameAsset, Color(0xFFE5A93C), s32xCount, "32X"))
            list.add(SystemTabItem(LibraryTab.SEGA_CD, "SCD", Icons.Default.VideogameAsset, Color(0xFFFFD54F), segacdCount, "SEGACD"))
            list.add(SystemTabItem(LibraryTab.GAME_BOY, "GB", Icons.Default.SportsEsports, Color(0xFFA3BE8C), gbCount, "GB"))
            list.add(SystemTabItem(LibraryTab.GAME_BOY_COLOR, "GBC", Icons.Default.SportsEsports, Color(0xFFB48EAD), gbcCount, "GBC"))
            list.add(SystemTabItem(LibraryTab.GAME_BOY_ADVANCE, "GBA", Icons.Default.SportsEsports, Color(0xFF9575CD), gbaCount, "GBA"))
            list.add(SystemTabItem(LibraryTab.SNES, "SNES", Icons.Default.VideogameAsset, Color(0xFF81A1C1), snesCount, "SNES"))
            list.add(SystemTabItem(LibraryTab.SNES_MSU1, "MSU-1", Icons.Default.VideogameAsset, Color(0xFF88C0D0), snesMsu1Count, "MSU1"))
            list.add(SystemTabItem(LibraryTab.SATELLAVIEW, "BS-X", Icons.Default.VideogameAsset, Color(0xFF7C4DFF), satellaviewCount, "SATELLAVIEW"))
            list.add(SystemTabItem(LibraryTab.SUFAMI_TURBO, "SUFAMI", Icons.Default.VideogameAsset, Color(0xFFFF4081), sufamiCount, "SUFAMI"))
            list.add(SystemTabItem(LibraryTab.SEGA_GENESIS, "MD", Icons.Default.VideogameAsset, Color(0xFFEBCB8B), mdCount, "MEGADRIVE"))
            list.add(SystemTabItem(LibraryTab.MEGADRIVE_MSU, "MD MSU", Icons.Default.VideogameAsset, Color(0xFF38BDF8), mdMsuCount, "MEGADRIVE_MSU"))
            list.add(SystemTabItem(LibraryTab.SEGA_MASTER_SYSTEM, "SMS", Icons.Default.VideogameAsset, Color(0xFFD08770), smsCount, "MASTERSYSTEM"))
            list.add(SystemTabItem(LibraryTab.SEGA_SG1000, "SG-1000", Icons.Default.VideogameAsset, Color(0xFFE06C75), sg1000Count, "SG1000"))
            list.add(SystemTabItem(LibraryTab.SEGA_GAME_GEAR, "GG", Icons.Default.SportsEsports, Color(0xFF88C0D0), ggCount, "GAMEGEAR"))
            list.add(SystemTabItem(LibraryTab.PC_ENGINE, "PCE", Icons.Default.VideogameAsset, Color(0xFFFF7043), pceCount, "PCE"))
            list.add(SystemTabItem(LibraryTab.PC_ENGINE_CD, "PCE CD", Icons.Default.VideogameAsset, Color(0xFFFF7043), pceCdCount, "PCECD"))
            list.add(SystemTabItem(LibraryTab.SUPERGRAFX, "SGX", Icons.Default.VideogameAsset, Color(0xFF26A69A), sgxCount, "SUPERGRAFX"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO_POCKET, "NGP", Icons.Default.SportsEsports, Color(0xFF42A5F5), ngpCount, "NGP"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO_POCKET_COLOR, "NGPC", Icons.Default.SportsEsports, Color(0xFF00E5FF), ngpcCount, "NGPC"))
            list.add(SystemTabItem(LibraryTab.WONDERSWAN, "WS", Icons.Default.SportsEsports, Color(0xFF78909C), wsCount, "wonderswan"))
            list.add(SystemTabItem(LibraryTab.WONDERSWAN_COLOR, "WSC", Icons.Default.SportsEsports, Color(0xFFAB47BC), wscCount, "wonderswancolor"))
            list.add(SystemTabItem(LibraryTab.ATARI_2600, "A2600", Icons.Default.VideogameAsset, Color(0xFFE65100), atari2600Count, "ATARI2600"))
            list.add(SystemTabItem(LibraryTab.ATARI_5200, "A5200", Icons.Default.VideogameAsset, Color(0xFFEF6C00), atari5200Count, "ATARI5200"))
            list.add(SystemTabItem(LibraryTab.ATARI_7800, "A7800", Icons.Default.VideogameAsset, Color(0xFFF57C00), atari7800Count, "ATARI7800"))
            list.add(SystemTabItem(LibraryTab.ATARI_LYNX, "LYNX", Icons.Default.SportsEsports, Color(0xFF4E342E), atariLynxCount, "LYNX"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO, "NEOGEO", Icons.Default.VideogameAsset, Color(0xFFD32F2F), neoGeoCount, "NEOGEO"))
            list.add(SystemTabItem(LibraryTab.NEO_GEO_CD, "NEOCD", Icons.Default.VideogameAsset, Color(0xFFC2185B), neoGeoCdCount, "NEOGEOCD"))
            list.add(SystemTabItem(LibraryTab.CPS1, "CPS1", Icons.Default.VideogameAsset, Color(0xFFE53935), cps1Count, "CPS1"))
            list.add(SystemTabItem(LibraryTab.CPS2, "CPS2", Icons.Default.VideogameAsset, Color(0xFF1E88E5), cps2Count, "CPS2"))
            list.add(SystemTabItem(LibraryTab.CPS3, "CPS3", Icons.Default.VideogameAsset, Color(0xFF8E24AA), cps3Count, "CPS3"))
            list.add(SystemTabItem(LibraryTab.NAOMI, "NAOMI", Icons.Default.VideogameAsset, Color(0xFF00ACC1), naomiCount, "NAOMI"))
            list.add(SystemTabItem(LibraryTab.NAOMI_2, "NAOMI 2", Icons.Default.VideogameAsset, Color(0xFFFF8F00), naomi2Count, "NAOMI2"))
            list.add(SystemTabItem(LibraryTab.ATOMISWAVE, "ATOMISWAVE", Icons.Default.VideogameAsset, Color(0xFF00897B), atomiswaveCount, "ATOMISWAVE"))
            list.add(SystemTabItem(LibraryTab.TRIFORCE, "TRIFORCE", Icons.Default.VideogameAsset, Color(0xFF1E88E5), triforceCount, "TRIFORCE"))
            list.add(SystemTabItem(LibraryTab.NINTENDO_64, "N64", Icons.Default.VideogameAsset, Color(0xFF43A047), n64Count, "N64"))
            list.add(SystemTabItem(LibraryTab.PLAYSTATION, "PSX", Icons.Default.VideogameAsset, Color(0xFF003791), psxCount, "PSX"))
            list.add(SystemTabItem(LibraryTab.SONY_PSP, "PSP", Icons.Default.SportsEsports, Color(0xFF1565C0), pspCount, "PSP"))
            list.add(SystemTabItem(LibraryTab.SATURN, "SATURN", Icons.Default.VideogameAsset, Color(0xFF673AB7), saturnCount, "SATURN"))
            list.add(SystemTabItem(LibraryTab.DREAMCAST, "DC", Icons.Default.VideogameAsset, Color(0xFF1C3B87), dreamcastCount, "DREAMCAST"))
            list.add(SystemTabItem(LibraryTab.GAMECUBE, "GAMECUBE", Icons.Default.VideogameAsset, Color(0xFF5E35B1), gcCount, "GC"))
            list.add(SystemTabItem(LibraryTab.GAMECUBE_HD, "GAMECUBE HD", Icons.Default.VideogameAsset, Color(0xFFAB47BC), gchdCount, "GCHD"))
            list.add(SystemTabItem(LibraryTab.WII, "WII", Icons.Default.VideogameAsset, Color(0xFF29B6F6), wiiCount, "WII"))
            list.add(SystemTabItem(LibraryTab.NINTENDO_DS, "NDS", Icons.Default.SportsEsports, Color(0xFF0288D1), ndsCount, "NDS"))
            list.add(SystemTabItem(LibraryTab.NINTENDO_3DS, "3DS", Icons.Default.SportsEsports, Color(0xFFD32F2F), n3dsCount, "3DS"))
        }

        // Siempre añadir la pestaña de favoritos, incluso si está vacía
        list.add(SystemTabItem(LibraryTab.FAVORITES, "Favoritos", Icons.Default.Favorite, Color(0xFFBF616A), favoriteRoms.size, "FAVORITES"))

        val totalRomsAcrossSystems = nesCount + s32xCount + segacdCount + gbCount + gbcCount + gbaCount + snesCount + snesMsu1Count + satellaviewCount + sufamiCount + mdMsuCount + mdCount + smsCount + sg1000Count + ggCount + pceCount + pceCdCount + sgxCount + ngpCount + ngpcCount + wsCount + wscCount + atari2600Count + atari5200Count + atari7800Count + atariLynxCount + cps1Count + cps2Count + cps3Count + n64Count + psxCount + dreamcastCount + saturnCount + ndsCount + n3dsCount + pspCount + neoGeoCount + neoGeoCdCount + naomiCount + naomi2Count + atomiswaveCount + gcCount + gchdCount + triforceCount + wiiCount

        val filteredList = list.filter { item ->
            if (item.tab == LibraryTab.RECENTS) {
                item.count > 0
            } else if (item.tab == LibraryTab.FAVORITES) {
                true
            } else if (totalRomsAcrossSystems == 0) {
                true
            } else {
                item.count > 0 || item.tab == selectedLibraryTab
            }
        }

        filteredList
    }

    // D-Pad and physical Gamepad Navigation Event Handler for Anbernic / Gamepads
    LaunchedEffect(libraryNavEvents, isInSystemDetailView, sortedFilteredRoms.size, systemTabs) {
        libraryNavEvents?.collect { action ->
            when (action) {
                LibraryNavAction.NAV_LEFT -> {
                    if (!isInSystemDetailView || sortedFilteredRoms.isEmpty()) {
                        val currentIdx = systemTabs.indexOfFirst { it.tab == selectedLibraryTab }.coerceAtLeast(0)
                        val prevIdx = if (currentIdx > 0) currentIdx - 1 else (systemTabs.size - 1).coerceAtLeast(0)
                        if (systemTabs.isNotEmpty()) {
                            onSelectLibraryTab(systemTabs[prevIdx].tab)
                        }
                    } else {
                        focusedRomIndex = (focusedRomIndex - 1 + sortedFilteredRoms.size) % sortedFilteredRoms.size
                    }
                }
                LibraryNavAction.NAV_RIGHT -> {
                    if (!isInSystemDetailView || sortedFilteredRoms.isEmpty()) {
                        val currentIdx = systemTabs.indexOfFirst { it.tab == selectedLibraryTab }.coerceAtLeast(0)
                        val nextIdx = if (currentIdx < systemTabs.lastIndex) currentIdx + 1 else 0
                        if (systemTabs.isNotEmpty()) {
                            onSelectLibraryTab(systemTabs[nextIdx].tab)
                        }
                    } else {
                        focusedRomIndex = (focusedRomIndex + 1) % sortedFilteredRoms.size
                    }
                }
                LibraryNavAction.NAV_UP -> {
                    if (!isInSystemDetailView) {
                        // In wheel view, UP does nothing
                    } else {
                        if (sortedFilteredRoms.isNotEmpty()) {
                            val step = 1
                            focusedRomIndex = (focusedRomIndex - step + sortedFilteredRoms.size) % sortedFilteredRoms.size
                        }
                    }
                }
                LibraryNavAction.NAV_DOWN -> {
                    if (!isInSystemDetailView) {
                        // In wheel view, DOWN does nothing (only button A enters the game list)
                    } else {
                        if (sortedFilteredRoms.isNotEmpty()) {
                            val step = 1
                            focusedRomIndex = (focusedRomIndex + step) % sortedFilteredRoms.size
                        }
                    }
                }
                LibraryNavAction.NAV_CONFIRM_A -> {
                    if (!isInSystemDetailView) {
                        onSetInSystemDetailView(true)
                        if (!lastPlayedRomFileName.isNullOrBlank() && sortedFilteredRoms.isNotEmpty()) {
                            val targetIndex = sortedFilteredRoms.indexOfFirst { it.fileName.equals(lastPlayedRomFileName, ignoreCase = true) }
                            if (targetIndex >= 0) {
                                focusedRomIndex = targetIndex
                            }
                        }
                    } else {
                        if (sortedFilteredRoms.isNotEmpty() && focusedRomIndex in sortedFilteredRoms.indices) {
                            val targetRom = sortedFilteredRoms[focusedRomIndex]
                            handleRomClick(targetRom)
                        }
                    }
                }
                LibraryNavAction.NAV_BACK_B -> {
                    if (showSearchDialog) {
                        showSearchDialog = false
                    } else if (isInSystemDetailView) {
                        onSetInSystemDetailView(false)
                    } else if (isGameLoaded) {
                        onBackToGame()
                    }
                }
                LibraryNavAction.NAV_FAVORITE_X -> {
                    if (isInSystemDetailView && sortedFilteredRoms.isNotEmpty() && focusedRomIndex in sortedFilteredRoms.indices) {
                        val targetRom = sortedFilteredRoms[focusedRomIndex]
                        onToggleFavorite(targetRom)
                    }
                }
                LibraryNavAction.NAV_SEARCH_Y -> {
                    showSearchDialog = true
                }
                LibraryNavAction.NAV_PAGE_PREV_L -> {
                    if (isInSystemDetailView && sortedFilteredRoms.isNotEmpty()) {
                        focusedRomIndex = (focusedRomIndex - 10 + sortedFilteredRoms.size) % sortedFilteredRoms.size
                    }
                }
                LibraryNavAction.NAV_PAGE_NEXT_R -> {
                    if (isInSystemDetailView && sortedFilteredRoms.isNotEmpty()) {
                        focusedRomIndex = (focusedRomIndex + 10) % sortedFilteredRoms.size
                    }
                }
            }
        }
    }

    // Auto-scroll list / grid to focused item when navigating with Gamepad/Dpad in portrait mode
    // (In landscape mode, EsDeArcWheelLandscapeView manages its own centered wheel listState)
    LaunchedEffect(focusedRomIndex, isInSystemDetailView, isLandscape) {
        if (!isLandscape && isInSystemDetailView && sortedFilteredRoms.isNotEmpty() && focusedRomIndex in sortedFilteredRoms.indices) {
            try {
                val currentFirstVisible = listState.firstVisibleItemIndex
                val currentBase = currentFirstVisible - (currentFirstVisible % sortedFilteredRoms.size)
                listState.animateScrollToItem(currentBase + focusedRomIndex)
            } catch (_: Exception) {}
        }
    }

    val selectedItem = systemTabs.firstOrNull { it.tab == selectedLibraryTab } ?: systemTabs.firstOrNull()
    val selectedSysTag = selectedItem?.sysTag ?: "NES"
    val wallpaperFile by produceState<File?>(
        initialValue = remember(selectedSysTag, isInSystemDetailView, boxartRefreshTick) {
            val isSpecialTab = selectedSysTag.equals("FAVORITES", ignoreCase = true) || selectedSysTag.equals("RECENTS", ignoreCase = true)
            if (isSpecialTab) {
                BoxartManager.peekCachedSystemWallpaper(selectedSysTag).second
                    ?: BoxartManager.peekCachedSystemDetailWallpaper(selectedSysTag).second
            } else if (isInSystemDetailView) {
                BoxartManager.peekCachedSystemDetailWallpaper(selectedSysTag).second
                    ?: BoxartManager.peekCachedSystemWallpaper(selectedSysTag).second
            } else {
                BoxartManager.peekCachedSystemWallpaper(selectedSysTag).second
            }
        },
        key1 = selectedSysTag,
        key2 = customBackgroundFileName,
        key3 = isInSystemDetailView to boxartRefreshTick
    ) {
        val isSpecialTab = selectedSysTag.equals("FAVORITES", ignoreCase = true) || selectedSysTag.equals("RECENTS", ignoreCase = true)
        val hasCustomBg = !customBackgroundFileName.isNullOrBlank() && !customBackgroundFileName.equals("AUTO", ignoreCase = true)
        if (!isSpecialTab && !hasCustomBg) {
            if (!isInSystemDetailView) {
                val (cached, file) = BoxartManager.peekCachedSystemWallpaper(selectedSysTag)
                if (cached) {
                    value = file
                    return@produceState
                }
            } else {
                val (cachedDet, detFile) = BoxartManager.peekCachedSystemDetailWallpaper(selectedSysTag)
                if (cachedDet && detFile != null) {
                    value = detFile
                    return@produceState
                }
            }
        }
        value = withContext(Dispatchers.IO) {
            if (isSpecialTab) {
                val specialBg = BoxartManager.findSystemWallpaper(context, selectedSysTag)
                    ?: BoxartManager.findSystemDetailWallpaper(context, selectedSysTag)
                if (specialBg != null) {
                    return@withContext specialBg
                }
            }
            if (isInSystemDetailView) {
                val systemBg = BoxartManager.findSystemDetailWallpaper(context, selectedSysTag)
                if (systemBg != null) {
                    systemBg
                } else if (hasCustomBg) {
                    BoxartManager.findCustomBackgroundFile(context, customBackgroundFileName)
                        ?: BoxartManager.getAvailableBackgroundFiles(context).find { it.name.equals(customBackgroundFileName, ignoreCase = true) }
                        ?: File(context.filesDir, "fondos/$customBackgroundFileName")
                } else {
                    BoxartManager.findSystemWallpaper(context, selectedSysTag)
                }
            } else {
                val sysBg = BoxartManager.findSystemWallpaper(context, selectedSysTag)
                if (sysBg != null) {
                    sysBg
                } else if (hasCustomBg) {
                    BoxartManager.findCustomBackgroundFile(context, customBackgroundFileName)
                        ?: BoxartManager.getAvailableBackgroundFiles(context).find { it.name.equals(customBackgroundFileName, ignoreCase = true) }
                        ?: File(context.filesDir, "fondos/$customBackgroundFileName")
                } else {
                    null
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Render background wallpaper across both views with smooth crossfade to eliminate flicker
        Crossfade(
            targetState = wallpaperFile,
            animationSpec = tween(durationMillis = 200),
            modifier = Modifier.fillMaxSize(),
            label = "WallpaperCrossfade"
        ) { targetWallpaper ->
            if (targetWallpaper != null && targetWallpaper.exists() && targetWallpaper.length() > 50L) {
                if (BoxartManager.isVideoFile(targetWallpaper)) {
                    LoopingVideoBackground(
                        videoFile = targetWallpaper,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(targetWallpaper)
                            .crossfade(200)
                            .build(),
                        contentDescription = "Fondo de ${selectedItem?.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                RetroAppBackground(
                    primaryColor = selectedItem?.color ?: Color(0xFF00E5FF),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.15f)
                        )
                    )
                )
        )

        // Capa de oscurecimiento muy sutil para mejorar contraste sin apagar el brillo vivo de las fotos
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.10f))
        )

        val currentSystemTag = when (selectedLibraryTab) {
            LibraryTab.GAME_BOY -> "GB"
            LibraryTab.GAME_BOY_COLOR -> "GBC"
            LibraryTab.GAME_BOY_ADVANCE -> "GBA"
            LibraryTab.NES -> "NES"
            LibraryTab.SNES -> "SNES"
            LibraryTab.SNES_MSU1 -> "MSU1"
            LibraryTab.SATELLAVIEW -> "SATELLAVIEW"
            LibraryTab.SUFAMI_TURBO -> "SUFAMI"
            LibraryTab.MEGADRIVE_MSU -> "MEGADRIVE_MSU"
            LibraryTab.SEGA_GENESIS -> "MEGADRIVE"
            LibraryTab.SEGA_32X -> "32X"
            LibraryTab.SEGA_MASTER_SYSTEM -> "MASTERSYSTEM"
            LibraryTab.SEGA_SG1000 -> "SG1000"
            LibraryTab.SEGA_GAME_GEAR -> "GAMEGEAR"
            LibraryTab.PC_ENGINE -> "PCE"
            LibraryTab.PC_ENGINE_CD -> "PCECD"
            LibraryTab.SUPERGRAFX -> "SUPERGRAFX"
            LibraryTab.NEO_GEO_POCKET -> "NGP"
            LibraryTab.NEO_GEO_POCKET_COLOR -> "NGPC"
            LibraryTab.WONDERSWAN -> "wonderswan"
            LibraryTab.WONDERSWAN_COLOR -> "wonderswancolor"
            LibraryTab.ATARI_2600 -> "ATARI2600"
            LibraryTab.ATARI_5200 -> "ATARI5200"
            LibraryTab.ATARI_7800 -> "ATARI7800"
            LibraryTab.ATARI_LYNX -> "ATARILYNX"
            LibraryTab.CPS1 -> "CPS1"
            LibraryTab.CPS2 -> "CPS2"
            LibraryTab.CPS3 -> "CPS3"
            LibraryTab.NINTENDO_64 -> "N64"
            LibraryTab.PLAYSTATION -> "PSX"
            LibraryTab.DREAMCAST -> "DREAMCAST"
            LibraryTab.SATURN -> "SATURN"
            LibraryTab.SEGA_CD -> "SEGACD"
            LibraryTab.NINTENDO_DS -> "NDS"
            LibraryTab.NEO_GEO -> "NEOGEO"
            LibraryTab.NEO_GEO_CD -> "NEOGEOCD"
            LibraryTab.NAOMI -> "NAOMI"
            LibraryTab.NAOMI_2 -> "NAOMI2"
            LibraryTab.ATOMISWAVE -> "ATOMISWAVE"
            LibraryTab.GAMECUBE -> "GC"
            LibraryTab.GAMECUBE_HD -> "GCHD"
            LibraryTab.TRIFORCE -> "TRIFORCE"
            LibraryTab.WII -> "WII"
            LibraryTab.NINTENDO_3DS -> "3DS"
            LibraryTab.SONY_PSP -> "PSP"
            else -> null
        }
        val currentSystemLabel = when (selectedLibraryTab) {
            LibraryTab.SEGA_32X -> "Sega 32X"
            LibraryTab.SEGA_CD -> "Sega CD / Mega CD"
            LibraryTab.SEGA_GENESIS -> "Sega Mega Drive"
            LibraryTab.MEGADRIVE_MSU -> "Mega Drive MSU"
            LibraryTab.SEGA_MASTER_SYSTEM -> "Master System"
            LibraryTab.SEGA_SG1000 -> "Sega SG-1000"
            LibraryTab.SEGA_GAME_GEAR -> "Game Gear"
            LibraryTab.SNES -> "Super Nintendo"
            LibraryTab.SATELLAVIEW -> "Nintendo Satellaview"
            LibraryTab.SUFAMI_TURBO -> "Sufami Turbo"
            LibraryTab.GAME_BOY_COLOR -> "Game Boy Color"
            LibraryTab.GAME_BOY_ADVANCE -> "Game Boy Advance"
            LibraryTab.NES -> "Nintendo NES"
            LibraryTab.PC_ENGINE -> "PC Engine"
            LibraryTab.PC_ENGINE_CD -> "PC Engine CD"
            LibraryTab.SUPERGRAFX -> "SuperGrafx"
            LibraryTab.NEO_GEO_POCKET -> "Neo Geo Pocket"
            LibraryTab.NEO_GEO_POCKET_COLOR -> "Neo Geo Pocket Color"
            LibraryTab.WONDERSWAN -> "WonderSwan"
            LibraryTab.WONDERSWAN_COLOR -> "WonderSwan Color"
            LibraryTab.ATARI_2600 -> "Atari 2600"
            LibraryTab.ATARI_5200 -> "Atari 5200"
            LibraryTab.ATARI_7800 -> "Atari 7800"
            LibraryTab.ATARI_LYNX -> "Atari Lynx"
            LibraryTab.GAME_BOY -> "Game Boy"
            LibraryTab.SNES_MSU1 -> "SNES MSU-1"
            LibraryTab.RECENTS -> "Recientes"
            LibraryTab.FAVORITES -> "Favoritos"
            LibraryTab.CPS1 -> "Capcom CPS1"
            LibraryTab.CPS2 -> "Capcom CPS2"
            LibraryTab.CPS3 -> "Capcom CPS3"
            LibraryTab.NINTENDO_64 -> "Nintendo 64"
            LibraryTab.PLAYSTATION -> "Sony PlayStation"
            LibraryTab.DREAMCAST -> "Sega Dreamcast"
            LibraryTab.SATURN -> "Sega Saturn"
            LibraryTab.NINTENDO_DS -> "Nintendo DS"
            LibraryTab.NINTENDO_3DS -> "Nintendo 3DS"
            LibraryTab.SONY_PSP -> "Sony PSP"
            LibraryTab.NEO_GEO -> "SNK Neo Geo"
            LibraryTab.NEO_GEO_CD -> "SNK Neo Geo CD"
            LibraryTab.NAOMI -> "Sega NAOMI"
            LibraryTab.NAOMI_2 -> "Sega NAOMI 2"
            LibraryTab.ATOMISWAVE -> "Sammy Atomiswave"
            LibraryTab.GAMECUBE -> "Nintendo GameCube"
            LibraryTab.GAMECUBE_HD -> "Nintendo GameCube HD"
            LibraryTab.TRIFORCE -> "Sega Triforce"
            LibraryTab.WII -> "Nintendo Wii"
        }

        val selectedTabItem = systemTabs.find { it.tab == selectedLibraryTab }
        val realSystemCount = remember(systemTabs) {
            systemTabs.count { it.tab != LibraryTab.RECENTS && it.tab != LibraryTab.FAVORITES }
        }
        val currentSystemCount = when {
            selectedLibraryTab == LibraryTab.FAVORITES -> if (allFavoriteRoms.isNotEmpty()) allFavoriteRoms.size else favoriteRoms.size
            activeRomList.isNotEmpty() -> activeRomList.size
            else -> selectedTabItem?.count ?: 0
        }

        val activeLogoTag = selectedTabItem?.sysTag ?: currentSystemTag
        val currentSystemWheelLogo by produceState<File?>(
            initialValue = remember(activeLogoTag, boxartRefreshTick) {
                if (activeLogoTag != null) BoxartManager.peekCachedSystemWheelLogo(activeLogoTag).second else null
            },
            key1 = activeLogoTag,
            key2 = boxartRefreshTick
        ) {
            if (activeLogoTag == null) {
                value = null
            } else {
                val (cached, file) = BoxartManager.peekCachedSystemWheelLogo(activeLogoTag)
                value = if (cached) file else withContext(Dispatchers.IO) { BoxartManager.findSystemWheelLogo(context, activeLogoTag) }
            }
        }

        val selectPreviousSystem = {
            if (systemTabs.isNotEmpty()) {
                val currentIdx = systemTabs.indexOfFirst { it.tab == selectedLibraryTab }.coerceAtLeast(0)
                val prevIdx = if (currentIdx > 0) currentIdx - 1 else systemTabs.lastIndex
                onSelectLibraryTab(systemTabs[prevIdx].tab)
            }
        }

        val selectNextSystem = {
            if (systemTabs.isNotEmpty()) {
                val currentIdx = systemTabs.indexOfFirst { it.tab == selectedLibraryTab }.coerceAtLeast(0)
                val nextIdx = if (currentIdx < systemTabs.lastIndex) currentIdx + 1 else 0
                onSelectLibraryTab(systemTabs[nextIdx].tab)
            }
        }

        LaunchedEffect(systemTabs, state.isAppInitializing, isScanningLibrary) {
            if (!state.isAppInitializing && !isScanningLibrary && systemTabs.isNotEmpty() && systemTabs.none { it.tab == selectedLibraryTab }) {
                onSelectLibraryTab(systemTabs.first().tab)
            }
        }

        val tabIndicatorColor = when (selectedLibraryTab) {
            LibraryTab.NES -> Color(0xFFE57373)
            LibraryTab.GAME_BOY_ADVANCE -> Color(0xFF9575CD)
            LibraryTab.SEGA_32X -> Color(0xFFE5A93C)
            LibraryTab.SEGA_CD -> Color(0xFFFFD54F)
            LibraryTab.RECENTS -> Color(0xFF88C0D0)
            LibraryTab.GAME_BOY -> Color(0xFFA3BE8C)
            LibraryTab.GAME_BOY_COLOR -> Color(0xFFB48EAD)
            LibraryTab.SNES -> Color(0xFF81A1C1)
            LibraryTab.SNES_MSU1 -> Color(0xFF88C0D0)
            LibraryTab.SATELLAVIEW -> Color(0xFF7C4DFF)
            LibraryTab.SUFAMI_TURBO -> Color(0xFFFF4081)
            LibraryTab.MEGADRIVE_MSU -> Color(0xFF38BDF8)
            LibraryTab.SEGA_GENESIS -> Color(0xFFEBCB8B)
            LibraryTab.SEGA_MASTER_SYSTEM -> Color(0xFFD08770)
            LibraryTab.SEGA_SG1000 -> Color(0xFFE06C75)
            LibraryTab.SEGA_GAME_GEAR -> Color(0xFF88C0D0)
            LibraryTab.PC_ENGINE -> Color(0xFFFF7043)
            LibraryTab.PC_ENGINE_CD -> Color(0xFFFF7043)
            LibraryTab.SUPERGRAFX -> Color(0xFF26A69A)
            LibraryTab.NEO_GEO_POCKET -> Color(0xFF42A5F5)
            LibraryTab.NEO_GEO_POCKET_COLOR -> Color(0xFF00E5FF)
            LibraryTab.WONDERSWAN -> Color(0xFF78909C)
            LibraryTab.WONDERSWAN_COLOR -> Color(0xFFAB47BC)
            LibraryTab.ATARI_2600 -> Color(0xFFD84315)
            LibraryTab.ATARI_5200 -> Color(0xFFBF360C)
            LibraryTab.ATARI_7800 -> Color(0xFFE64A19)
            LibraryTab.ATARI_LYNX -> Color(0xFFFF8F00)
            LibraryTab.NEO_GEO -> Color(0xFFD32F2F)
            LibraryTab.NEO_GEO_CD -> Color(0xFFC2185B)
            LibraryTab.NAOMI -> Color(0xFF00ACC1)
            LibraryTab.NAOMI_2 -> Color(0xFFFF8F00)
            LibraryTab.ATOMISWAVE -> Color(0xFF00897B)
            LibraryTab.GAMECUBE -> Color(0xFF5E35B1)
            LibraryTab.GAMECUBE_HD -> Color(0xFFAB47BC)
            LibraryTab.TRIFORCE -> Color(0xFF1E88E5)
            LibraryTab.WII -> Color(0xFF29B6F6)
            LibraryTab.CPS1 -> Color(0xFFE53935)
            LibraryTab.CPS2 -> Color(0xFF1E88E5)
            LibraryTab.CPS3 -> Color(0xFF8E24AA)
            LibraryTab.NINTENDO_64 -> Color(0xFF43A047)
            LibraryTab.PLAYSTATION -> Color(0xFF003791)
            LibraryTab.DREAMCAST -> Color(0xFF1C3B87)
            LibraryTab.SATURN -> Color(0xFF673AB7)
            LibraryTab.NINTENDO_DS -> Color(0xFF0288D1)
            LibraryTab.NINTENDO_3DS -> Color(0xFFD32F2F)
            LibraryTab.SONY_PSP -> Color(0xFF1565C0)
            LibraryTab.FAVORITES -> Color(0xFFBF616A)
        }

        @Composable
        fun SystemWheelContent(modifier: Modifier = Modifier) {
            Box(modifier = modifier) {
                // Position wheel at the bottom of the screen in both landscape and portrait
                val wheelAlignment = Alignment.BottomCenter
                val bottomPadding = if (isLandscape) 2.dp else 12.dp
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.35f),
                        Color.Black.copy(alpha = 0.70f)
                    )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(wheelAlignment)
                        .background(bgBrush)
                        .padding(bottom = bottomPadding, top = 2.dp)
                ) {
                    CircularSystemWheel(
                        systemTabs = systemTabs,
                        selectedTab = selectedLibraryTab,
                        onSelectTab = { tab ->
                            if (tab == selectedLibraryTab) {
                                onSetInSystemDetailView(true)
                                if (!lastPlayedRomFileName.isNullOrBlank() && sortedFilteredRoms.isNotEmpty()) {
                                    val targetIndex = sortedFilteredRoms.indexOfFirst { it.fileName.equals(lastPlayedRomFileName, ignoreCase = true) }
                                    if (targetIndex >= 0) {
                                        focusedRomIndex = targetIndex
                                    }
                                }
                            } else {
                                onSelectLibraryTab(tab)
                            }
                        },
                        isVertical = false,
                        boxartRefreshTick = boxartRefreshTick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        @Composable
        fun GameRomListContent() {
            val isBusyLoadingRoms = isLoadingSystemRoms || isSortingSystemRoms
            var showLoadingIndicator by remember(selectedLibraryTab) { mutableStateOf(false) }
            LaunchedEffect(isBusyLoadingRoms, selectedLibraryTab) {
                if (isBusyLoadingRoms && sortedFilteredRoms.isEmpty()) {
                    delay(200)
                    showLoadingIndicator = true
                } else {
                    showLoadingIndicator = false
                }
            }

            if (showLoadingIndicator && sortedFilteredRoms.isEmpty()) {
                // Loading spinner only when slow load (>200ms) to eliminate flickering on rapid tab switching
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF88C0D0),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Cargando juegos...",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFD8DEE9)
                        )
                    }
                }
            } else if (sortedFilteredRoms.isEmpty() && !isBusyLoadingRoms) {
                // Empty state card
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val emptyIcon = when (selectedLibraryTab) {
                                LibraryTab.RECENTS -> Icons.Default.Schedule
                                LibraryTab.FAVORITES -> Icons.Filled.FavoriteBorder
                                LibraryTab.CPS1 -> Icons.Default.FolderOpen
                                LibraryTab.CPS2 -> Icons.Default.FolderOpen
                                LibraryTab.CPS3 -> Icons.Default.FolderOpen
                                else -> Icons.Default.FolderOpen
                            }
                            val emptyTint = when (selectedLibraryTab) {
                                LibraryTab.NES -> Color(0xFFE57373)
                                LibraryTab.GAME_BOY_ADVANCE -> Color(0xFF9575CD)
                                LibraryTab.SEGA_32X -> Color(0xFFE5A93C)
                                LibraryTab.SEGA_CD -> Color(0xFFFFD54F)
                                LibraryTab.RECENTS -> Color(0xFF88C0D0)
                                LibraryTab.GAME_BOY -> Color(0xFFA3BE8C)
                                LibraryTab.GAME_BOY_COLOR -> Color(0xFFB48EAD)
                                LibraryTab.SNES -> Color(0xFF81A1C1)
                                LibraryTab.SATELLAVIEW -> Color(0xFF7C4DFF)
                                LibraryTab.SUFAMI_TURBO -> Color(0xFFFF4081)
                                LibraryTab.SEGA_GENESIS -> Color(0xFFEBCB8B)
                                LibraryTab.MEGADRIVE_MSU -> Color(0xFF38BDF8)
                                LibraryTab.SEGA_MASTER_SYSTEM -> Color(0xFFD08770)
                                LibraryTab.SEGA_SG1000 -> Color(0xFFE06C75)
                                LibraryTab.SEGA_GAME_GEAR -> Color(0xFF88C0D0)
                                LibraryTab.PC_ENGINE -> Color(0xFFFF7043)
                                LibraryTab.PC_ENGINE_CD -> Color(0xFFFF7043)
                                LibraryTab.SUPERGRAFX -> Color(0xFF26A69A)
                                LibraryTab.NEO_GEO_POCKET -> Color(0xFF42A5F5)
                                LibraryTab.NEO_GEO_POCKET_COLOR -> Color(0xFF00E5FF)
                                LibraryTab.WONDERSWAN -> Color(0xFF78909C)
                                LibraryTab.WONDERSWAN_COLOR -> Color(0xFFAB47BC)
                                LibraryTab.ATARI_2600 -> Color(0xFFD84315)
                                LibraryTab.ATARI_5200 -> Color(0xFFBF360C)
                                LibraryTab.ATARI_7800 -> Color(0xFFE64A19)
                                LibraryTab.ATARI_LYNX -> Color(0xFFFF8F00)
                                LibraryTab.SNES_MSU1 -> Color(0xFF88C0D0)
                                LibraryTab.FAVORITES -> Color(0xFFBF616A)
                                LibraryTab.CPS1 -> Color(0xFFE53935)
                                LibraryTab.CPS2 -> Color(0xFF1E88E5)
                                LibraryTab.CPS3 -> Color(0xFF8E24AA)
                                LibraryTab.NINTENDO_64 -> Color(0xFF43A047)
                                LibraryTab.PLAYSTATION -> Color(0xFF003791)
                                LibraryTab.DREAMCAST -> Color(0xFF1C3B87)
                                LibraryTab.SATURN -> Color(0xFF673AB7)
                                LibraryTab.NINTENDO_DS -> Color(0xFF0288D1)
                                LibraryTab.NINTENDO_3DS -> Color(0xFFD32F2F)
                                LibraryTab.SONY_PSP -> Color(0xFF1565C0)
                                LibraryTab.NEO_GEO -> Color(0xFFD32F2F)
                                LibraryTab.NEO_GEO_CD -> Color(0xFFC2185B)
                                LibraryTab.NAOMI -> Color(0xFF00ACC1)
                                LibraryTab.NAOMI_2 -> Color(0xFFFF8F00)
                                LibraryTab.ATOMISWAVE -> Color(0xFF00897B)
                                LibraryTab.GAMECUBE -> Color(0xFF5E35B1)
                                LibraryTab.GAMECUBE_HD -> Color(0xFFAB47BC)
                                LibraryTab.TRIFORCE -> Color(0xFF1E88E5)
                                LibraryTab.WII -> Color(0xFF29B6F6)
                            }

                            Icon(
                                emptyIcon,
                                contentDescription = null,
                                tint = emptyTint,
                                modifier = Modifier.size(48.dp)
                            )

                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "No se encontraron juegos para \"$searchQuery\""
                                } else if (selectedLibraryTab == LibraryTab.RECENTS) {
                                    "Sin juegos recientes"
                                } else if (selectedLibraryTab == LibraryTab.FAVORITES) {
                                    "No tienes juegos favoritos todavía"
                                } else if (selectedLibraryTab == LibraryTab.GAMECUBE_HD) {
                                    "Sin packs de texturas en GameCube HD"
                                } else {
                                    "No se encontraron juegos en esta carpeta"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFFECEFF4),
                                textAlign = TextAlign.Center
                            )

                            if (searchQuery.isBlank()) {
                                if (selectedLibraryTab == LibraryTab.RECENTS) {
                                    Text(
                                        text = "Los últimos 20 juegos a los que juegues aparecerán aquí automáticamente para que puedas continuar tus partidas sin buscar en la biblioteca.",
                                        fontSize = 12.sp,
                                        color = Color(0xFFD8DEE9),
                                        textAlign = TextAlign.Center
                                    )
                                } else if (selectedLibraryTab == LibraryTab.FAVORITES) {
                                    Text(
                                        text = "Toca el corazón en cualquier juego de la lista para añadirlo a favoritos y tenerlo siempre a mano.",
                                        fontSize = 12.sp,
                                        color = Color(0xFFD8DEE9),
                                        textAlign = TextAlign.Center
                                    )
                                } else if (selectedLibraryTab == LibraryTab.GAMECUBE_HD) {
                                    Text(
                                        text = "Coloca la carpeta de texturas (ej. GZL o el nombre del juego) o un .zip dentro de roms/gchd/. ¡No necesitas duplicar la ROM! La app tomará la ISO/RVZ automáticamente desde roms/gc/.",
                                        fontSize = 12.sp,
                                        color = Color(0xFFD8DEE9),
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = "No se encontraron juegos en esta carpeta o biblioteca.",
                                        fontSize = 12.sp,
                                        color = Color(0xFFD8DEE9),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { searchQuery = "" },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Limpiar Búsqueda", color = Color(0xFF88C0D0))
                                }
                            }
                        }
                    }
                }
            } else {
                // Game ROMs: ES-DE / RetroBat Wheel View in Landscape when Wheel mode enabled / Grid or List
                val enableInfiniteLoop = sortedFilteredRoms.size >= 10
                val gameItemCount = if (sortedFilteredRoms.isEmpty()) 0 else if (enableInfiniteLoop) 100000 else sortedFilteredRoms.size

                if (isLandscape) {
                    // ES-DE & RETROBAT STYLE HORIZONTAL WHEEL VIEW WITH RIGHT-SIDE C-SHAPE ARC WHEEL
                    EsDeArcWheelLandscapeView(
                        sortedFilteredRoms = sortedFilteredRoms,
                        focusedRomIndex = focusedRomIndex,
                        onFocusRom = { focusedRomIndex = it },
                        onPlayRom = handleRomClick,
                        onToggleFavorite = { onToggleFavorite(it) },
                        onOpenGameInfo = { selectedGameInfoRomFileName = it.fileName },
                        favoriteRoms = favoriteRoms,
                        cleanRomTitles = cleanRomTitles,
                        showMarqueeInsteadOfName = showMarqueeInsteadOfName,
                        boxartRefreshTick = boxartRefreshTick,
                        currentSystemTag = currentSystemTag,
                        selectedLibraryTab = selectedLibraryTab,
                        romSystemTagMap = romSystemTagMap,
                        getRomSavesStatus = getRomSavesStatus,
                        onOpenAchievements = { r, sys -> quickRaModalTarget = r to sys }
                    )
                } else {
                    // Portrait mode: Single-column list with vertical right-side alphabet scrubber
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 8.dp, end = 36.dp),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(
                                count = gameItemCount,
                                key = { virtualIndex ->
                                    val realIndex = virtualIndex % sortedFilteredRoms.size
                                    val rom = sortedFilteredRoms[realIndex]
                                    "${rom.uri}_${rom.fileName}_$virtualIndex"
                                }
                            ) { virtualIndex ->
                                val index = virtualIndex % sortedFilteredRoms.size
                                val rom = sortedFilteredRoms[index]
                                val sysTag = resolveRomBadgeSystem(rom, currentSystemTag, romSystemTagMap)
                                RomCardItem(
                                    rom = rom,
                                    systemTag = sysTag,
                                    isFavorite = rom.isFavorite(favoriteRoms),
                                    isFocusedItem = (index == focusedRomIndex),
                                    cleanRomTitles = cleanRomTitles,
                                    boxartRefreshTick = boxartRefreshTick,
                                    showMarqueeInsteadOfName = showMarqueeInsteadOfName,
                                    onPlayRom = handleRomClick,
                                    onToggleFavorite = { onToggleFavorite(rom) },
                                    onOpenGameInfo = { selectedGameInfoRomFileName = it.fileName }
                                )
                            }
                        }

                        // Alphabetical Fast Scrubber on the Right Side (Full A-Z with 26 exact equidistant slots)
                        var alphabetBarHeightPx by remember { mutableStateOf(1f) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(30.dp)
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                                .onGloballyPositioned { coordinates ->
                                    alphabetBarHeightPx = coordinates.size.height.toFloat().coerceAtLeast(1f)
                                }
                                .pointerInput(sortedFilteredRoms) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val updateLetterAt: (Float) -> Unit = { y ->
                                                if (sortedFilteredRoms.isNotEmpty() && alphabetBarHeightPx > 0f) {
                                                    val fraction = (y / alphabetBarHeightPx).coerceIn(0f, 0.999f)
                                                    val index = (fraction * FULL_ALPHABET.size).toInt().coerceIn(0, FULL_ALPHABET.size - 1)
                                                    val letter = FULL_ALPHABET[index]
                                                    if (activeScrubLetter != letter) {
                                                        activeScrubLetter = letter
                                                        val targetIdx = findTargetIndex(letter).coerceIn(0, sortedFilteredRoms.lastIndex.coerceAtLeast(0))
                                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                        coroutineScope.launch {
                                                            try {
                                                                listState.scrollToItem(targetIdx, 0)
                                                            } catch (_: Exception) {}
                                                        }
                                                    }
                                                }
                                            }
                                            updateLetterAt(down.position.y)

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull() ?: break
                                                if (change.pressed) {
                                                    updateLetterAt(change.position.y)
                                                    change.consume()
                                                } else {
                                                    break
                                                }
                                            }
                                            activeScrubLetter = null
                                        }
                                    }
                                }
                                .background(Color(0x221E222A), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.fillMaxHeight().fillMaxWidth(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                FULL_ALPHABET.forEach { letter ->
                                    val hasGames = letterIndexMap.containsKey(letter)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = letter,
                                            fontSize = 8.5.sp,
                                            fontWeight = if (hasGames) FontWeight.Black else FontWeight.Normal,
                                            color = if (hasGames) Color(0xFF88C0D0) else Color(0x22D8DEE9),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        // Active Letter Popup Indicator Bubble when scrubbing
                        if (activeScrubLetter != null) {
                            val scrubChar = activeScrubLetter ?: ""
                            val hasGamesForLetter = letterIndexMap.containsKey(scrubChar)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(72.dp)
                                    .background(if (hasGamesForLetter) Color(0xEE5E81AC) else Color(0xEE3B4252), CircleShape)
                                    .border(2.dp, if (hasGamesForLetter) Color(0xFF88C0D0) else Color(0xFF4C566A), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = scrubChar,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Box(modifier = Modifier.fillMaxSize()) {
                // 1. FULL SCREEN CONTENT (ES-DE & RETROBAT)
                if (!isInSystemDetailView) {
                    SystemWheelContent(modifier = Modifier.fillMaxSize())
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        GameRomListContent()
                    }
                }

                // 2. FLOATING TOP HEADER OVERLAY (POR ENCIMA PARA PULSAR)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left group: Back button + Prev/Next system switcher
                    // Left group: Back button + Prev/Next system switcher
                    if (isInSystemDetailView || isGameLoaded) {
                        Surface(
                            color = Color(0xDD1E222A),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0x4488C0D0))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                if (isInSystemDetailView) {
                                    IconButton(
                                        onClick = { onSetInSystemDetailView(false) },
                                        modifier = Modifier.size(36.dp).testTag("btn_back_to_wheel")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Volver a los sistemas",
                                            tint = Color(0xFF00E5FF),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (systemTabs.size > 1) {
                                        IconButton(
                                            onClick = { selectPreviousSystem() },
                                            modifier = Modifier.size(32.dp).testTag("btn_prev_system_top")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "Sistema Anterior",
                                                tint = Color(0xFF88C0D0),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { selectNextSystem() },
                                            modifier = Modifier.size(32.dp).testTag("btn_next_system_top")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Siguiente Sistema",
                                                tint = Color(0xFF88C0D0),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else if (isGameLoaded) {
                                    IconButton(
                                        onClick = onBackToGame,
                                        modifier = Modifier.size(36.dp).testTag("btn_library_back")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Volver al juego",
                                            tint = Color(0xFF88C0D0),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(36.dp))
                    }

                    // Center pill: System Logo / Name + Count (only in system detail view)
                    if (isInSystemDetailView) {
                        Surface(
                            color = Color(0xDD1E222A),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0x4488C0D0))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                val systemLogoToDisplay = currentSystemWheelLogo
                                val isSystemLogoValid = systemLogoToDisplay != null && systemLogoToDisplay.exists() && systemLogoToDisplay.isFile &&
                                    systemLogoToDisplay.length() > 50L && systemLogoToDisplay.extension.lowercase() in listOf("png", "webp", "jpg", "jpeg")
                                var isDetailLogoError by remember(systemLogoToDisplay?.absolutePath) { mutableStateOf(false) }
                                if (isSystemLogoValid && !isDetailLogoError) {
                                    AsyncImage(
                                        model = systemLogoToDisplay,
                                        contentDescription = currentSystemLabel,
                                        onError = { isDetailLogoError = true },
                                        modifier = Modifier.height(22.dp).widthIn(max = 120.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                } else {
                                    Text(
                                        text = currentSystemLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = if (searchQuery.isNotBlank()) "${sortedFilteredRoms.size} de $currentSystemCount" else "$currentSystemCount juegos",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00E5FF)
                                )
                            }
                        }
                    }

                    // Right group: Action bar
                    Surface(
                        color = Color(0xDD1E222A),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color(0x4488C0D0))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            // 1. Buscador
                            IconButton(
                                onClick = { showSearchDialog = true },
                                modifier = Modifier.size(36.dp).testTag("btn_library_search")
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Buscar juego",
                                    tint = Color(0xFF88C0D0),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // 1b. Comprobar logros RetroAchievements de esta lista
                            if (isInSystemDetailView && sortedFilteredRoms.isNotEmpty()) {
                                val isScanningRa = state.retroAchievements.isScanningLibraryBadges
                                IconButton(
                                    onClick = {
                                        if (isScanningRa) {
                                            libraryViewModel.cancelSystemRetroAchievementsScan()
                                        } else {
                                            libraryViewModel.scanSystemRetroAchievements(sortedFilteredRoms) { romItem ->
                                                resolveRomBadgeSystem(romItem, currentSystemTag, romSystemTagMap)
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(36.dp).testTag("btn_library_scan_ra")
                                ) {
                                    Icon(
                                        Icons.Default.EmojiEvents,
                                        contentDescription = if (isScanningRa) "Detener comprobación de logros" else "Comprobar logros de esta lista",
                                        tint = if (isScanningRa) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // 2. Icono Rayo FastBoot / Skip BIOS
                            val currentTag = if (selectedSysTag !in listOf("FAVORITES", "RECENTS", "ALL") && selectedSysTag.isNotBlank()) {
                                selectedSysTag
                            } else {
                                state.systemTag.ifBlank { "PSX" }
                            }
                            val isFastBootActive = state.skipBiosBySystem[currentTag] == true || state.skipBiosBySystem[currentTag.lowercase()] == true || state.skipBiosBySystem[currentTag.uppercase()] == true
                            IconButton(
                                onClick = { onSetSkipBiosForSystem(currentTag, !isFastBootActive) },
                                modifier = Modifier.size(36.dp).testTag("btn_library_fastboot")
                            ) {
                                Icon(
                                    if (isFastBootActive) Icons.Default.Bolt else Icons.Default.PlayArrow,
                                    contentDescription = if (isFastBootActive) "Fast Boot Activado" else "Fast Boot Desactivado",
                                    tint = if (isFastBootActive) Color(0xFF00E5FF) else Color(0xFF88C0D0),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // 3. Ajustes ⚙️
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.size(36.dp).testTag("btn_library_settings")
                            ) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Ajustes",
                                    tint = Color(0xFFD8DEE9),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Search query filter chip (if query is present)
                if (searchQuery.isNotBlank()) {
                    Surface(
                        color = Color(0xEE3B4252),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFA3BE8C)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Filtro: \"$searchQuery\" (${sortedFilteredRoms.size} juegos)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA3BE8C)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Limpiar filtro",
                                    tint = Color(0xFFBF616A),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Non-blocking background library preload indicator (Phase 2)
                if (state.isBackgroundLibraryPreloadActive) {
                    val preloadPct = (state.startupProgress * 100f).toInt().coerceIn(0, 100)
                    Surface(
                        color = Color(0xE61E222A),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0x6688C0D0)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (searchQuery.isNotBlank()) 84.dp else 52.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF88C0D0),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Precargando biblioteca ($preloadPct%)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFD8DEE9)
                            )
                            TextButton(
                                onClick = onStopBackgroundPreload,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("library_stop_bg_preload_btn")
                            ) {
                                Text(
                                    text = "Detener",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFBF616A)
                                )
                            }
                        }
                    }
                }
                if (state.retroAchievements.isScanningLibraryBadges) {
                    RaLibraryScanProgressPill(
                        current = state.retroAchievements.scanProgressCurrent,
                        total = state.retroAchievements.scanProgressTotal,
                        onCancel = { libraryViewModel.cancelSystemRetroAchievementsScan() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = 360.dp)
                            .padding(
                                top = when {
                                    state.isBackgroundLibraryPreloadActive -> 98.dp
                                    searchQuery.isNotBlank() -> 84.dp
                                    else -> 52.dp
                                }
                            )
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header Bar
                Surface(
                    color = Color.Transparent,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isInSystemDetailView) {
                                Surface(
                                    color = Color(0xDD1E222A),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, Color(0x4488C0D0))
                                ) {
                                    IconButton(
                                        onClick = { onSetInSystemDetailView(false) },
                                        modifier = Modifier.size(36.dp).testTag("btn_back_to_wheel")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Volver a los sistemas",
                                            tint = Color(0xFF00E5FF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            } else if (isGameLoaded) {
                                Surface(
                                    color = Color(0xDD1E222A),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, Color(0x4488C0D0))
                                ) {
                                    IconButton(
                                        onClick = onBackToGame,
                                        modifier = Modifier.size(36.dp).testTag("btn_library_back")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Volver al juego",
                                            tint = Color(0xFF88C0D0),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = Color(0xDD1E222A),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color(0x4488C0D0))
                                ) {
                                    Text(
                                        text = if (isInSystemDetailView) {
                                            if (searchQuery.isNotBlank()) "${sortedFilteredRoms.size} de $currentSystemCount juegos" else "$currentSystemCount juegos"
                                        } else {
                                            "$realSystemCount sistemas • $currentSystemCount juegos"
                                        },
                                        fontSize = if (isInSystemDetailView) 14.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00E5FF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            color = Color(0xDD1E222A),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0x4488C0D0))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                // 1. Buscador
                                IconButton(
                                    onClick = { showSearchDialog = true },
                                    modifier = Modifier.size(36.dp).testTag("btn_library_search_detail")
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = "Buscar juego",
                                        tint = Color(0xFF88C0D0),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // 1b. Comprobar logros RetroAchievements de esta lista
                                if (isInSystemDetailView && sortedFilteredRoms.isNotEmpty()) {
                                    val isScanningRa = state.retroAchievements.isScanningLibraryBadges
                                    IconButton(
                                        onClick = {
                                            if (isScanningRa) {
                                                libraryViewModel.cancelSystemRetroAchievementsScan()
                                            } else {
                                                libraryViewModel.scanSystemRetroAchievements(sortedFilteredRoms) { romItem ->
                                                    resolveRomBadgeSystem(romItem, currentSystemTag, romSystemTagMap)
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(36.dp).testTag("btn_library_scan_ra_portrait")
                                    ) {
                                        Icon(
                                            Icons.Default.EmojiEvents,
                                            contentDescription = if (isScanningRa) "Detener comprobación de logros" else "Comprobar logros de esta lista",
                                            tint = if (isScanningRa) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // 2. Icono Rayo FastBoot / Skip BIOS
                                val currentTag = if (selectedSysTag !in listOf("FAVORITES", "RECENTS", "ALL") && selectedSysTag.isNotBlank()) {
                                    selectedSysTag
                                } else {
                                    state.systemTag.ifBlank { "PSX" }
                                }
                                val isFastBootActive = state.skipBiosBySystem[currentTag] == true || state.skipBiosBySystem[currentTag.lowercase()] == true || state.skipBiosBySystem[currentTag.uppercase()] == true
                                IconButton(
                                    onClick = { onSetSkipBiosForSystem(currentTag, !isFastBootActive) },
                                    modifier = Modifier.size(36.dp).testTag("btn_library_fastboot")
                                ) {
                                    Icon(
                                        if (isFastBootActive) Icons.Default.Bolt else Icons.Default.PlayArrow,
                                        contentDescription = if (isFastBootActive) "Fast Boot Activado" else "Fast Boot Desactivado",
                                        tint = if (isFastBootActive) Color(0xFF00E5FF) else Color(0xFF88C0D0),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // 3. Ajustes ⚙️
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.size(36.dp).testTag("btn_library_settings")
                                ) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Ajustes",
                                        tint = Color(0xFFD8DEE9),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.isBackgroundLibraryPreloadActive) {
                    val preloadPct = (state.startupProgress * 100f).toInt().coerceIn(0, 100)
                    Surface(
                        color = Color(0xDD2E3440),
                        border = BorderStroke(1.dp, Color(0x4488C0D0)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                CircularProgressIndicator(
                                    color = Color(0xFF88C0D0),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Precargando biblioteca en 2.º plano ($preloadPct%)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFD8DEE9),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = onStopBackgroundPreload,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("library_stop_bg_preload_btn")
                            ) {
                                Text(
                                    text = "Detener",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFBF616A)
                                )
                            }
                        }
                    }
                }
                if (state.retroAchievements.isScanningLibraryBadges) {
                    RaLibraryScanProgressPill(
                        current = state.retroAchievements.scanProgressCurrent,
                        total = state.retroAchievements.scanProgressTotal,
                        onCancel = { libraryViewModel.cancelSystemRetroAchievementsScan() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                if (searchQuery.isNotBlank()) {
                    Surface(
                        color = Color(0xFF3B4252),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Filtro en $currentSystemLabel: ",
                                    fontSize = 12.sp,
                                    color = Color(0xFFD8DEE9)
                                )
                                Text(
                                    text = "\"$searchQuery\" (${sortedFilteredRoms.size} de $currentSystemCount juegos)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFA3BE8C)
                                )
                            }
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Limpiar filtro",
                                    tint = Color(0xFFBF616A),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (!isInSystemDetailView) {
                    SystemWheelContent(modifier = Modifier.fillMaxSize().weight(1f))
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clipToBounds()
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            GameRomListContent()
                        }
                    }
                }

                // DEDICATED RESERVED BOTTOM SYSTEM BAR (PORTRAIT) - Only displayed inside game list
                if (isInSystemDetailView) {
                    Surface(
                        color = Color(0x331E222A),
                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSetInSystemDetailView(false) },
                                modifier = Modifier.size(32.dp).testTag("btn_back_to_wheel_bottom")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver a los sistemas",
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (systemTabs.size > 1) {
                                    IconButton(
                                        onClick = { selectPreviousSystem() },
                                        modifier = Modifier.size(32.dp).testTag("btn_prev_system_bottom")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Sistema Anterior",
                                            tint = Color(0xFF00E5FF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                val systemLogoToDisplay = currentSystemWheelLogo
                                Crossfade(
                                    targetState = systemLogoToDisplay,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "SystemLogoCrossfade"
                                 ) { targetLogo ->
                                    val isTargetLogoValid = targetLogo != null && targetLogo.exists() && targetLogo.isFile &&
                                        targetLogo.length() > 50L && targetLogo.extension.lowercase() in listOf("png", "webp", "jpg", "jpeg")
                                    var isTargetLogoError by remember(targetLogo?.absolutePath) { mutableStateOf(false) }
                                    if (isTargetLogoValid && !isTargetLogoError) {
                                        key(targetLogo.absolutePath, targetLogo.lastModified(), boxartRefreshTick) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(targetLogo)
                                                    .crossfade(150)
                                                    .build(),
                                                contentDescription = currentSystemLabel,
                                                onError = { isTargetLogoError = true },
                                                modifier = Modifier
                                                    .height(26.dp)
                                                    .widthIn(max = 160.dp),
                                                contentScale = ContentScale.Fit,
                                                alignment = Alignment.Center
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = currentSystemLabel,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                if (systemTabs.size > 1) {
                                    IconButton(
                                        onClick = { selectNextSystem() },
                                        modifier = Modifier.size(32.dp).testTag("btn_next_system_bottom")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Siguiente Sistema",
                                            tint = Color(0xFF00E5FF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }
        }
    }

    // RESUME GAME DIALOG (Savestate / Battery Save / Fresh Start)
    if (pendingResumeRomStatus != null) {
        val currentStatus = pendingResumeRomStatus!!
        ResumeGameDialog(
            status = currentStatus,
            onDismiss = { pendingResumeRomStatus = null },
            onResumeSavestate = { slotInfo ->
                val rom = currentStatus.rom
                pendingResumeRomStatus = null
                onPlayRomWithMode(rom, StartGameMode.LOAD_SAVESTATE, slotInfo.slot)
            },
            onResumeSram = {
                val rom = currentStatus.rom
                pendingResumeRomStatus = null
                onPlayRomWithMode(rom, StartGameMode.CONFIRMED_NORMAL, null)
            },
            onFreshStart = {
                val rom = currentStatus.rom
                pendingResumeRomStatus = null
                onPlayRomWithMode(rom, StartGameMode.FRESH_START, null)
            }
        )
    }

    // SEARCH ROM DIALOG (Popup Modal)
    if (showSearchDialog) {
        SearchRomDialog(
            initialQuery = searchQuery,
            onDismiss = { showSearchDialog = false },
            onApplySearch = { query ->
                searchQuery = query
                showSearchDialog = false
            }
        )
    }

    if (showBiosDialog) {
        BiosDialog(
            state = state,
            onDismiss = { showBiosDialog = false },
            onSetSkipBiosForSystem = onSetSkipBiosForSystem,
            onSelectActiveBios = onSelectActiveBios,
            onRefreshBiosStatus = onRefreshBiosStatus,
            onImportBiosFiles = onImportBiosFiles,
            onSelectBiosFolder = onSelectBiosFolder
        )
    }

    if (showDeleteLibraryDialog) {
        val currentSystemName = when (selectedLibraryTab) {
            LibraryTab.NES -> "NES"
            LibraryTab.GAME_BOY_ADVANCE -> "Game Boy Advance"
            LibraryTab.SEGA_32X -> "Sega 32X"
            LibraryTab.SEGA_CD -> "Sega CD"
            LibraryTab.GAME_BOY -> "Game Boy"
            LibraryTab.GAME_BOY_COLOR -> "Game Boy Color"
            LibraryTab.SNES -> "Super Nintendo"
            LibraryTab.SNES_MSU1 -> "SNES MSU-1"
            LibraryTab.SATELLAVIEW -> "Nintendo Satellaview"
            LibraryTab.SUFAMI_TURBO -> "Sufami Turbo"
            LibraryTab.MEGADRIVE_MSU -> "Mega Drive MSU"
            LibraryTab.SEGA_GENESIS -> "Sega Genesis"
            LibraryTab.SEGA_MASTER_SYSTEM -> "Sega Master System"
            LibraryTab.SEGA_SG1000 -> "Sega SG-1000"
            LibraryTab.SEGA_GAME_GEAR -> "Sega Game Gear"
            LibraryTab.PC_ENGINE -> "PC Engine"
            LibraryTab.PC_ENGINE_CD -> "PC Engine CD"
            LibraryTab.SUPERGRAFX -> "SuperGrafx"
            LibraryTab.NEO_GEO_POCKET -> "Neo Geo Pocket"
            LibraryTab.NEO_GEO_POCKET_COLOR -> "Neo Geo Pocket Color"
            LibraryTab.WONDERSWAN -> "WonderSwan"
            LibraryTab.WONDERSWAN_COLOR -> "WonderSwan Color"
            LibraryTab.ATARI_2600 -> "Atari 2600"
            LibraryTab.ATARI_5200 -> "Atari 5200"
            LibraryTab.ATARI_7800 -> "Atari 7800"
            LibraryTab.ATARI_LYNX -> "Atari Lynx"
            LibraryTab.CPS1 -> "Capcom CPS1"
            LibraryTab.CPS2 -> "Capcom CPS2"
            LibraryTab.CPS3 -> "Capcom CPS3"
            LibraryTab.NINTENDO_64 -> "Nintendo 64"
            LibraryTab.PLAYSTATION -> "Sony PlayStation"
            LibraryTab.DREAMCAST -> "Sega Dreamcast"
            LibraryTab.SATURN -> "Sega Saturn"
            LibraryTab.NINTENDO_DS -> "Nintendo DS"
            LibraryTab.NINTENDO_3DS -> "Nintendo 3DS"
            LibraryTab.SONY_PSP -> "Sony PSP"
            LibraryTab.NEO_GEO -> "SNK Neo Geo"
            LibraryTab.NEO_GEO_CD -> "SNK Neo Geo CD"
            LibraryTab.NAOMI -> "Sega NAOMI"
            LibraryTab.NAOMI_2 -> "Sega NAOMI 2"
            LibraryTab.ATOMISWAVE -> "Sammy Atomiswave"
            LibraryTab.GAMECUBE -> "Nintendo GameCube"
            LibraryTab.GAMECUBE_HD -> "Nintendo GameCube HD"
            LibraryTab.TRIFORCE -> "Sega Triforce"
            LibraryTab.WII -> "Nintendo Wii"
            else -> ""
        }
        val isDynamicTab = selectedLibraryTab == LibraryTab.RECENTS || selectedLibraryTab == LibraryTab.FAVORITES

        AlertDialog(
            onDismissRequest = { showDeleteLibraryDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color(0xFFBF616A))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Borrar Biblioteca", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 18.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "¿Qué biblioteca deseas borrar?",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFECEFF4),
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Borrar la biblioteca desconectará la carpeta de juegos y eliminará su caché. Tus archivos de juegos (ROMs) NO serán borrados de tu dispositivo.",
                        color = Color(0xFFD8DEE9),
                        fontSize = 13.sp
                    )
                    if (isDynamicTab) {
                        Text(
                            text = "Nota: Te encuentras en una pestaña dinámica. Solo puedes realizar un borrado general de la biblioteca.",
                            color = Color(0xFFEBCB8B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isDynamicTab && currentSystemName.isNotEmpty()) {
                        Button(
                            onClick = {
                                showDeleteLibraryDialog = false
                                showConfirmDeleteIndividualDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD08770)),
                            modifier = Modifier.fillMaxWidth().testTag("btn_clear_individual_library")
                        ) {
                            Text("Borrar Biblioteca de $currentSystemName", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = {
                            showDeleteLibraryDialog = false
                            showConfirmDeleteGeneralDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                        modifier = Modifier.fillMaxWidth().testTag("btn_clear_general_library")
                    ) {
                        Text("Borrar Biblioteca General (Todos)", color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { showDeleteLibraryDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancelar", color = Color(0xFF88C0D0))
                    }
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    if (showConfirmDeleteIndividualDialog) {
        val currentSystemName = when (selectedLibraryTab) {
            LibraryTab.NES -> "NES"
            LibraryTab.GAME_BOY_ADVANCE -> "Game Boy Advance"
            LibraryTab.SEGA_32X -> "Sega 32X"
            LibraryTab.SEGA_CD -> "Sega CD"
            LibraryTab.GAME_BOY -> "Game Boy"
            LibraryTab.GAME_BOY_COLOR -> "Game Boy Color"
            LibraryTab.SNES -> "Super Nintendo"
            LibraryTab.SNES_MSU1 -> "SNES MSU-1"
            LibraryTab.SATELLAVIEW -> "Nintendo Satellaview"
            LibraryTab.SUFAMI_TURBO -> "Sufami Turbo"
            LibraryTab.MEGADRIVE_MSU -> "Mega Drive MSU"
            LibraryTab.SEGA_GENESIS -> "Sega Genesis"
            LibraryTab.SEGA_MASTER_SYSTEM -> "Sega Master System"
            LibraryTab.SEGA_SG1000 -> "Sega SG-1000"
            LibraryTab.SEGA_GAME_GEAR -> "Sega Game Gear"
            LibraryTab.PC_ENGINE -> "PC Engine"
            LibraryTab.PC_ENGINE_CD -> "PC Engine CD"
            LibraryTab.SUPERGRAFX -> "SuperGrafx"
            LibraryTab.NEO_GEO_POCKET -> "Neo Geo Pocket"
            LibraryTab.NEO_GEO_POCKET_COLOR -> "Neo Geo Pocket Color"
            LibraryTab.WONDERSWAN -> "WonderSwan"
            LibraryTab.WONDERSWAN_COLOR -> "WonderSwan Color"
            LibraryTab.ATARI_2600 -> "Atari 2600"
            LibraryTab.ATARI_5200 -> "Atari 5200"
            LibraryTab.ATARI_7800 -> "Atari 7800"
            LibraryTab.ATARI_LYNX -> "Atari Lynx"
            LibraryTab.CPS1 -> "Capcom CPS1"
            LibraryTab.CPS2 -> "Capcom CPS2"
            LibraryTab.CPS3 -> "Capcom CPS3"
            LibraryTab.NINTENDO_64 -> "Nintendo 64"
            LibraryTab.PLAYSTATION -> "Sony PlayStation"
            LibraryTab.DREAMCAST -> "Sega Dreamcast"
            LibraryTab.SATURN -> "Sega Saturn"
            LibraryTab.NINTENDO_DS -> "Nintendo DS"
            LibraryTab.NINTENDO_3DS -> "Nintendo 3DS"
            LibraryTab.SONY_PSP -> "Sony PSP"
            LibraryTab.NEO_GEO -> "SNK Neo Geo"
            LibraryTab.NEO_GEO_CD -> "SNK Neo Geo CD"
            LibraryTab.NAOMI -> "Sega NAOMI"
            LibraryTab.NAOMI_2 -> "Sega NAOMI 2"
            LibraryTab.ATOMISWAVE -> "Sammy Atomiswave"
            LibraryTab.GAMECUBE -> "Nintendo GameCube"
            LibraryTab.GAMECUBE_HD -> "Nintendo GameCube HD"
            LibraryTab.TRIFORCE -> "Sega Triforce"
            LibraryTab.WII -> "Nintendo Wii"
            else -> ""
        }
        AlertDialog(
            onDismissRequest = { showConfirmDeleteIndividualDialog = false },
            title = {
                Text("Confirmar Borrado Individual", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
            },
            text = {
                Text(
                    text = "¿Confirmas que deseas borrar la biblioteca de $currentSystemName? Se restablecerá la ruta de la carpeta y se limpiará la caché de juegos de este sistema.",
                    color = Color(0xFFD8DEE9),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteIndividualDialog = false
                        onClearIndividualLibrary(selectedLibraryTab)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                ) {
                    Text("Sí, Borrar", color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteIndividualDialog = false }) {
                    Text("Cancelar", color = Color(0xFF88C0D0))
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    if (showConfirmDeleteGeneralDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteGeneralDialog = false },
            title = {
                Text("Confirmar Borrado General", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
            },
            text = {
                Text(
                    text = "¿Confirmas que deseas borrar la Biblioteca General? Se restablecerán TODAS las rutas de carpetas de todos los sistemas y se limpiarán todas las cachés de juegos.",
                    color = Color(0xFFD8DEE9),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteGeneralDialog = false
                        onClearAllLibraries()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                ) {
                    Text("Sí, Borrar Todo", color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteGeneralDialog = false }) {
                    Text("Cancelar", color = Color(0xFF88C0D0))
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    val activeDialogRom = remember(selectedGameInfoRomFileName, sortedFilteredRoms, activeRomList) {
        if (selectedGameInfoRomFileName == null) null
        else sortedFilteredRoms.firstOrNull { it.fileName == selectedGameInfoRomFileName }
            ?: activeRomList.firstOrNull { it.fileName == selectedGameInfoRomFileName }
    }

    if (activeDialogRom != null) {
        val sysTag = resolveRomBadgeSystem(activeDialogRom, currentSystemTag, romSystemTagMap)
        GameInfoDialogModal(
            rom = activeDialogRom,
            romList = sortedFilteredRoms,
            systemTag = sysTag,
            isFavorite = activeDialogRom.isFavorite(favoriteRoms),
            cleanRomTitles = cleanRomTitles,
            boxartRefreshTick = boxartRefreshTick,
            showMarqueeInsteadOfName = showMarqueeInsteadOfName,
            onPlayRom = handleRomClick,
            onToggleFavorite = { onToggleFavorite(activeDialogRom) },
            onScrapeSingleRom = onScrapeSingleRom,
            onCancelScraping = onCancelScraping,
            onSkipScrapingStep = onSkipScrapingStep,
            onDeleteSingleBoxart = onDeleteSingleBoxart,
            onSearchSimilarBoxarts = onSearchSimilarBoxarts,
            onDownloadSpecificBoxartUrl = onDownloadSpecificBoxartUrl,
            onSearchSimilarWheels = onSearchSimilarWheels,
            onDownloadSpecificWheelUrl = onDownloadSpecificWheelUrl,
            onSearchSimilarVideos = onSearchSimilarVideos,
            onDownloadSpecificVideoUrl = onDownloadSpecificVideoUrl,
            onSearchSimilarDescriptions = onSearchSimilarDescriptions,
            onApplySpecificDescription = onApplySpecificDescription,
            onSearchSimilarBezels = onSearchSimilarBezels,
            onDownloadSpecificBezelUrl = onDownloadSpecificBezelUrl,
            onNotifyBoxartsChanged = onNotifyBoxartsChanged,
            onDeleteAllMediasForRom = onDeleteAllMediasForRom,
            raHardcoreMode = state.raHardcoreMode,
            onInspectRomRetroAchievements = onInspectRomRetroAchievements,
            onDismiss = { selectedGameInfoRomFileName = null }
        )
    }

    quickRaModalTarget?.let { (targetRom, targetSysTag) ->
        LibraryQuickAchievementsDialog(
            rom = targetRom,
            systemTag = targetSysTag,
            cleanRomTitles = cleanRomTitles,
            onInspectRomRetroAchievements = onInspectRomRetroAchievements,
            onDismiss = { quickRaModalTarget = null }
        )
    }
}

// ResumeGameDialog and SearchRomDialog moved to LibraryResumeAndSearchDialogs.kt

private data class NormalizedWheelBitmap(
    val imageBitmap: ImageBitmap,
    val aspectRatio: Float
)

private val normalizedWheelBitmapCache = object : LruCache<String, NormalizedWheelBitmap>(140) {}

private fun decodeAndTrimWheelBitmap(file: File): NormalizedWheelBitmap? {
    val cacheKey = "${file.absolutePath}:${file.length()}:${file.lastModified()}"
    normalizedWheelBitmapCache.get(cacheKey)?.let { return it }
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > 640 || boundsOpts.outHeight / sampleSize > 360) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val w = raw.width
        val h = raw.height
        if (w <= 0 || h <= 0) return null

        val pixels = IntArray(w * h)
        raw.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > 18) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        val finalBitmap = if (maxX >= minX && maxY >= minY) {
            val cropW = (maxX - minX + 1).coerceAtLeast(1)
            val cropH = (maxY - minY + 1).coerceAtLeast(1)
            if (cropW < w || cropH < h) {
                val cropped = Bitmap.createBitmap(raw, minX, minY, cropW, cropH)
                if (cropped !== raw) raw.recycle()
                cropped
            } else {
                raw
            }
        } else {
            raw
        }

        val aspect = (finalBitmap.width.toFloat() / finalBitmap.height.toFloat().coerceAtLeast(1f)).coerceIn(0.5f, 8.0f)
        val result = NormalizedWheelBitmap(
            imageBitmap = finalBitmap.asImageBitmap(),
            aspectRatio = aspect
        )
        normalizedWheelBitmapCache.put(cacheKey, result)
        result
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun NormalizedWheelImage(
    file: File,
    contentDescription: String?,
    isTopHeader: Boolean,
    alignment: Alignment = Alignment.Center,
    modifier: Modifier = Modifier
) {
    val cacheKey = remember(file.absolutePath, file.length(), file.lastModified()) {
        "${file.absolutePath}:${file.length()}:${file.lastModified()}"
    }
    var normalized by remember(cacheKey) {
        mutableStateOf(normalizedWheelBitmapCache.get(cacheKey))
    }
    LaunchedEffect(cacheKey) {
        val cached = normalizedWheelBitmapCache.get(cacheKey)
        if (cached != null) {
            normalized = cached
        } else {
            normalized = withContext(Dispatchers.IO) {
                decodeAndTrimWheelBitmap(file)
            }
        }
    }

    val current = normalized
    if (current != null) {
        val aspect = current.aspectRatio
        // Normalize visual bounding box by aspect ratio so square/tall logos and ultra-wide logos have uniform visual weight
        val (targetWidth, targetHeight) = if (isTopHeader) {
            when {
                aspect >= 3.0f -> 215.dp to 60.dp
                aspect >= 2.0f -> 192.dp to 64.dp
                aspect >= 1.4f -> 162.dp to 62.dp
                else -> 132.dp to 58.dp
            }
        } else {
            when {
                aspect >= 3.0f -> 174.dp to 48.dp
                aspect >= 2.0f -> 156.dp to 52.dp
                aspect >= 1.4f -> 134.dp to 50.dp
                else -> 112.dp to 46.dp
            }
        }
        Box(
            modifier = modifier.size(width = targetWidth, height = targetHeight),
            contentAlignment = alignment
        ) {
            Image(
                bitmap = current.imageBitmap,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                alignment = alignment
            )
        }
    } else {
        val fallbackWidth = if (isTopHeader) 190.dp else 156.dp
        val fallbackHeight = if (isTopHeader) 62.dp else 50.dp
        Box(
            modifier = modifier.size(width = fallbackWidth, height = fallbackHeight),
            contentAlignment = alignment
        ) {
            AsyncImage(
                model = file,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                alignment = alignment
            )
        }
    }
}

private data class RomQuickMetadata(
    val year: String? = null,
    val genre: String? = null,
    val players: String? = null
)

private val romQuickMetadataCache = object : LruCache<String, RomQuickMetadata>(250) {}

private fun normalizeGenreToSpanish(rawGenre: String?): String? {
    if (rawGenre.isNullOrBlank()) return null
    val primary = rawGenre.substringBefore("/").substringBefore(",").substringBefore(";").trim()
    if (primary.isBlank()) return null
    val lower = primary.lowercase()
    return when {
        lower.contains("plataform") || lower.contains("platform") -> "Plataformas"
        lower.contains("beat") || lower.contains("yo contra") || lower.contains("brawler") -> "Beat 'em up"
        lower.contains("shoot") || lower.contains("disparo") || lower.contains("matamarciano") || lower.contains("shmup") || lower.contains("run and gun") -> "Disparos"
        lower.contains("lucha") || lower.contains("pelea") || lower.contains("fight") -> "Lucha"
        lower.contains("carrera") || lower.contains("conducci") || lower.contains("racing") || lower.contains("driving") || lower.contains("kart") -> "Carreras"
        lower.contains("rol") || lower.contains("rpg") -> "RPG"
        lower.contains("survival horror") || lower.contains("terror") -> "Survival Horror"
        lower.contains("aventura") || lower.contains("adventure") -> "Aventura"
        lower.contains("estrategia") || lower.contains("táctic") || lower.contains("strategy") -> "Estrategia"
        lower.contains("puzle") || lower.contains("puzzle") || lower.contains("rompecabezas") || lower.contains("habilidad") -> "Puzle"
        lower.contains("deporte") || lower.contains("sport") || lower.contains("fútbol") || lower.contains("soccer") || lower.contains("tenis") || lower.contains("golf") || lower.contains("basket") -> "Deportes"
        lower.contains("simulaci") || lower.contains("simulation") || lower.contains("vuelo") -> "Simulación"
        lower.contains("music") || lower.contains("ritmo") || lower.contains("rhythm") -> "Musical"
        lower.contains("acción") || lower.contains("accion") || lower.contains("action") -> "Acción"
        lower.contains("arcade") -> "Arcade"
        else -> primary.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }.take(16)
    }
}

private fun normalizePlayersLabel(rawPlayers: String?): String? {
    if (rawPlayers.isNullOrBlank()) return null
    val clean = rawPlayers.trim()
    val lower = clean.lowercase()
    return when {
        lower == "1" || lower.startsWith("1 player") || lower == "1 jugador" -> "1 Jug."
        lower == "2" || lower == "1-2" || lower.startsWith("2 player") || lower.contains("1-2") -> "1-2 Jug."
        lower == "4" || lower == "1-4" || lower.contains("1-4") || lower.startsWith("4 player") -> "1-4 Jug."
        lower == "8" || lower == "1-8" || lower.contains("1-8") -> "1-8 Jug."
        lower.contains("multi") -> "Multijugador"
        clean.all { it.isDigit() } -> "1-$clean Jug."
        else -> clean.take(10)
    }
}

private val WIKI_YEAR_REGEX = Regex("""\b(19[7-9]\d|20[0-2]\d)\b""")

private fun extractMetadataFromWikipediaAndSources(
    context: android.content.Context,
    rom: RomItem,
    sysTag: String,
    wikiOrDescText: String?,
    displayTitle: String
): RomQuickMetadata {
    val cacheKey = "$sysTag:${rom.fileName}:${wikiOrDescText?.hashCode() ?: 0}"
    romQuickMetadataCache.get(cacheKey)?.let { return it }

    val gamelistEntry = BoxartManager.getGamelistEntryForRom(context, rom, sysTag)
    val pureStem = File(rom.fileName.removePrefix("./")).nameWithoutExtension.lowercase()
    val neoGeoEntry = NeoGeoDatabase.entries[pureStem]

    val text = wikiOrDescText?.takeIf { !it.startsWith("Sin descripción") } ?: ""
    val lowerText = text.lowercase()
    val lowerTitle = displayTitle.lowercase()

    // 1. Año de lanzamiento (gamelist.xml -> NeoGeoDatabase -> Wikipedia -> nombre de archivo)
    val yearFromGamelist = gamelistEntry?.displayReleaseYear?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    val yearFromNeoGeo = neoGeoEntry?.releaseDate?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    val yearFromWiki = if (text.isNotBlank()) WIKI_YEAR_REGEX.find(text)?.value else null
    val yearFromFile = WIKI_YEAR_REGEX.find(rom.fileName)?.value
    val finalYear = yearFromGamelist ?: yearFromNeoGeo ?: yearFromWiki ?: yearFromFile

    // 2. Género (gamelist.xml -> NeoGeoDatabase -> Texto de Wikipedia -> Inferencia por título)
    val genreFromGamelist = normalizeGenreToSpanish(gamelistEntry?.genre)
    val genreFromNeoGeo = normalizeGenreToSpanish(neoGeoEntry?.genre)
    val genreFromWiki = if (lowerText.isNotBlank()) {
        when {
            lowerText.contains("plataformas") || lowerText.contains("platform") -> "Plataformas"
            lowerText.contains("beat 'em up") || lowerText.contains("beat'em up") || lowerText.contains("yo contra el barrio") -> "Beat 'em up"
            lowerText.contains("shoot 'em up") || lowerText.contains("matamarcianos") || lowerText.contains("run and gun") || lowerText.contains("disparos") || lowerText.contains("shooter") -> "Disparos"
            lowerText.contains("videojuego de lucha") || lowerText.contains("juego de lucha") || lowerText.contains("pelea") || lowerText.contains("fighting") || lowerText.contains("combate uno contra uno") -> "Lucha"
            lowerText.contains("carreras") || lowerText.contains("conducción") || lowerText.contains("automovilismo") || lowerText.contains("kart") || lowerText.contains("racing") -> "Carreras"
            lowerText.contains("videojuego de rol") || lowerText.contains("juego de rol") || lowerText.contains("rpg") || lowerText.contains("jrpg") -> "RPG"
            lowerText.contains("survival horror") || lowerText.contains("terror") -> "Survival Horror"
            lowerText.contains("acción-aventura") || lowerText.contains("acción y aventura") || lowerText.contains("aventura") || lowerText.contains("adventure") -> "Aventura"
            lowerText.contains("estrategia") || lowerText.contains("táctico") || lowerText.contains("táctica") -> "Estrategia"
            lowerText.contains("rompecabezas") || lowerText.contains("puzle") || lowerText.contains("puzzle") -> "Puzle"
            lowerText.contains("fútbol") || lowerText.contains("baloncesto") || lowerText.contains("tenis") || lowerText.contains("golf") || lowerText.contains("béisbol") || lowerText.contains("deportes") || lowerText.contains("boxeo") -> "Deportes"
            lowerText.contains("simulación") || lowerText.contains("simulador") || lowerText.contains("combate aéreo") -> "Simulación"
            lowerText.contains("musical") || lowerText.contains("ritmo") -> "Musical"
            lowerText.contains("acción") || lowerText.contains("action") -> "Acción"
            else -> null
        }
    } else null

    val genreFromTitle = when {
        lowerTitle.contains("street fighter") || lowerTitle.contains("king of fighters") || lowerTitle.contains("kof") || lowerTitle.contains("mortal kombat") || lowerTitle.contains("tekken") || lowerTitle.contains("fatal fury") || lowerTitle.contains("samurai shodown") || lowerTitle.contains("garou") || lowerTitle.contains("marvel vs") || lowerTitle.contains("capcom vs") || lowerTitle.contains("dead or alive") || lowerTitle.contains("soulcalibur") || lowerTitle.contains("virtua fighter") || lowerTitle.contains("darkstalkers") || lowerTitle.contains("guilty gear") || lowerTitle.contains(" smash ") -> "Lucha"
        lowerTitle.contains("mario kart") || lowerTitle.contains("outrun") || lowerTitle.contains("out run") || lowerTitle.contains("gran turismo") || lowerTitle.contains("ridge racer") || lowerTitle.contains("daytona") || lowerTitle.contains("sega rally") || lowerTitle.contains("f-zero") || lowerTitle.contains("need for speed") || lowerTitle.contains("crazy taxi") || lowerTitle.contains("cruis'n") || lowerTitle.contains("burnout") || lowerTitle.contains("wipeout") -> "Carreras"
        lowerTitle.contains("pokemon") || lowerTitle.contains("pokémon") || lowerTitle.contains("final fantasy") || lowerTitle.contains("dragon quest") || lowerTitle.contains("chrono") || lowerTitle.contains("golden sun") || lowerTitle.contains("fire emblem") || lowerTitle.contains("breath of fire") || lowerTitle.contains("phantasy star") || lowerTitle.contains("shining force") || lowerTitle.contains("xenoblade") || lowerTitle.contains("persona") -> "RPG"
        lowerTitle.contains("zelda") || lowerTitle.contains("metroid") || lowerTitle.contains("castlevania") || lowerTitle.contains("tomb raider") || lowerTitle.contains("shenmue") || lowerTitle.contains("luigi's mansion") -> "Aventura"
        lowerTitle.contains("resident evil") || lowerTitle.contains("silent hill") || lowerTitle.contains("dino crisis") || lowerTitle.contains("alone in the dark") -> "Survival Horror"
        lowerTitle.contains("metal slug") || lowerTitle.contains("contra") || lowerTitle.contains("gradius") || lowerTitle.contains("r-type") || lowerTitle.contains("raiden") || lowerTitle.contains("1941") || lowerTitle.contains("1942") || lowerTitle.contains("1943") || lowerTitle.contains("1944") || lowerTitle.contains("19xx") || lowerTitle.contains("ikaruga") || lowerTitle.contains("radiant silvergun") || lowerTitle.contains("gigawing") || lowerTitle.contains("star fox") || lowerTitle.contains("house of the dead") || lowerTitle.contains("time crisis") -> "Disparos"
        lowerTitle.contains("streets of rage") || lowerTitle.contains("final fight") || lowerTitle.contains("double dragon") || lowerTitle.contains("golden axe") || lowerTitle.contains("cadillacs") || lowerTitle.contains("captain commando") || lowerTitle.contains("alien vs. predator") || lowerTitle.contains("punisher") || lowerTitle.contains("knights of the round") || lowerTitle.contains("dungeons & dragons") || lowerTitle.contains("tmnt") || lowerTitle.contains("turtles") || lowerTitle.contains("simpsons") -> "Beat 'em up"
        lowerTitle.contains("sonic") || lowerTitle.contains("super mario") || lowerTitle.contains("donkey kong") || lowerTitle.contains("kirby") || lowerTitle.contains("rayman") || lowerTitle.contains("crash bandicoot") || lowerTitle.contains("spyro") || lowerTitle.contains("mega man") || lowerTitle.contains("megaman") || lowerTitle.contains("wario") || lowerTitle.contains("yoshi") || lowerTitle.contains("banjo") || lowerTitle.contains("ghouls") || lowerTitle.contains("aladdin") || lowerTitle.contains("lion king") || lowerTitle.contains("shinobi") -> "Plataformas"
        lowerTitle.contains("tetris") || lowerTitle.contains("puyo") || lowerTitle.contains("puzzle") || lowerTitle.contains("bust-a-move") || lowerTitle.contains("dr. mario") || lowerTitle.contains("columns") || lowerTitle.contains("lumines") || lowerTitle.contains("picross") -> "Puzle"
        lowerTitle.contains("fifa") || lowerTitle.contains("pes ") || lowerTitle.contains("pro evolution") || lowerTitle.contains("winning eleven") || lowerTitle.contains("iss ") || lowerTitle.contains("virtua tennis") || lowerTitle.contains("virtua striker") || lowerTitle.contains("nba ") || lowerTitle.contains("nhl ") || lowerTitle.contains("madden") || lowerTitle.contains("tony hawk") || lowerTitle.contains("mario tennis") || lowerTitle.contains("mario golf") || lowerTitle.contains(" turf ") || lowerTitle.contains("punch-out") -> "Deportes"
        lowerTitle.contains("advance wars") || lowerTitle.contains("command & conquer") || lowerTitle.contains("warcraft") || lowerTitle.contains("age of empires") || lowerTitle.contains("ogre battle") -> "Estrategia"
        else -> null
    }
    val finalGenre = genreFromGamelist ?: genreFromNeoGeo ?: genreFromWiki ?: genreFromTitle

    // 3. Jugadores (gamelist.xml -> NeoGeoDatabase -> Wikipedia)
    val playersFromGamelist = normalizePlayersLabel(gamelistEntry?.players)
    val playersFromNeoGeo = normalizePlayersLabel(neoGeoEntry?.players)
    val playersFromWiki = if (lowerText.isNotBlank()) {
        when {
            lowerText.contains("hasta 8 jugadores") || lowerText.contains("ocho jugadores") || lowerText.contains("8 jugadores") -> "1-8 Jug."
            lowerText.contains("hasta 4 jugadores") || lowerText.contains("cuatro jugadores") || lowerText.contains("4 jugadores") || lowerText.contains("1 a 4 jugadores") -> "1-4 Jug."
            lowerText.contains("hasta 2 jugadores") || lowerText.contains("dos jugadores") || lowerText.contains("2 jugadores") || lowerText.contains("1 o 2 jugadores") || lowerText.contains("cooperativo") -> "1-2 Jug."
            lowerText.contains("multijugador") -> "Multijugador"
            lowerText.contains("un jugador") || lowerText.contains("un solo jugador") -> "1 Jug."
            else -> null
        }
    } else null
    val finalPlayers = playersFromGamelist ?: playersFromNeoGeo ?: playersFromWiki

    val result = RomQuickMetadata(
        year = finalYear,
        genre = finalGenre,
        players = finalPlayers
    )
    romQuickMetadataCache.put(cacheKey, result)
    return result
}

@Composable
private fun MetadataQuickChip(
    text: String,
    accentColor: Color,
    isHighlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isHighlighted) accentColor.copy(alpha = 0.22f) else Color(0xCC1E222A),
        border = BorderStroke(
            width = if (isHighlighted) 1.dp else 0.75.dp,
            color = if (isHighlighted) accentColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.42f)
        )
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (isHighlighted) accentColor else Color(0xFFECEFF4),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private fun resolveSpecialEditionBadge(systemTag: String?, romSystemTag: String? = null): String? {
    val sysLower = systemTag?.lowercase(Locale.ROOT)?.trim() ?: ""
    val romLower = romSystemTag?.lowercase(Locale.ROOT)?.trim() ?: ""
    val gchdAliases = setOf("gchd", "gamecube_hd", "gamecubehd", "gc_hd", "nintendo gamecube hd")
    if (sysLower in gchdAliases || romLower in gchdAliases) {
        return "HD"
    }

    val mdMsuAliases = setOf(
        "megadrive_msu", "megadrive-msu", "megadrivemsu", "megadrive msu",
        "mega drive msu", "mega drive msu (cd audio)", "mega_drive_msu", "mega-drive-msu",
        "sega megadrive msu", "sega mega drive msu", "sega_megadrive_msu", "sega-megadrive-msu",
        "md_msu", "md-msu", "mdmsu", "md msu", "msu-md", "msumd", "msu_md",
        "genesis_msu", "genesis-msu", "mdplus", "md+"
    )
    val isMdMsu = sysLower in mdMsuAliases ||
        romLower in mdMsuAliases ||
        sysLower.contains("megadrive_msu") || sysLower.contains("mega drive msu") || sysLower.contains("msu-md") || sysLower.contains("msumd") ||
        romLower.contains("megadrive_msu") || romLower.contains("mega drive msu") || romLower.contains("msu-md") || romLower.contains("msumd")
    if (isMdMsu) {
        return "MD MSU"
    }

    val snesMsuAliases = setOf("snes_msu1", "snes-msu1", "snesmsu1", "msu1", "msu-1", "snes msu-1", "snes msu1")
    val isSnesMsu1 = sysLower in snesMsuAliases ||
        romLower in snesMsuAliases ||
        sysLower.contains("msu") ||
        romLower.contains("msu")
    if (isSnesMsu1) {
        return "MSU1"
    }

    return null
}

@Composable
private fun SpecialEditionBadgePill(
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (bgColor, borderColor) = when (label.uppercase(Locale.ROOT)) {
        "HD" -> Color(0xEBD3193C) to Color(0xFFFF8A9B)
        "MD MSU" -> Color(0xEB0C4A6E) to Color(0xFF38BDF8)
        "MSU1" -> Color(0xEB5B21B6) to Color(0xFFC4B5FD)
        else -> Color(0xEB1E293B) to Color(0xFF94A3B8)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 4.dp else 5.dp),
        color = bgColor,
        border = BorderStroke(if (compact) 0.8.dp else 1.dp, borderColor),
        shadowElevation = if (compact) 2.dp else 3.dp
    ) {
        Text(
            text = label,
            fontSize = if (compact) 8.sp else 9.5.sp,
            lineHeight = if (compact) 10.sp else 12.sp,
            letterSpacing = if (compact) 0.3.sp else 0.4.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(
                horizontal = if (compact) 4.5.dp else 6.dp,
                vertical = if (compact) 1.5.dp else 2.dp
            )
        )
    }
}

@Composable
private fun EsDeArcWheelLandscapeView(
    sortedFilteredRoms: List<RomItem>,
    focusedRomIndex: Int,
    onFocusRom: (Int) -> Unit,
    onPlayRom: (RomItem) -> Unit,
    onToggleFavorite: (RomItem) -> Unit,
    onOpenGameInfo: ((RomItem) -> Unit)? = null,
    favoriteRoms: Set<String>,
    cleanRomTitles: Boolean,
    showMarqueeInsteadOfName: Boolean = false,
    boxartRefreshTick: Long,
    currentSystemTag: String?,
    selectedLibraryTab: LibraryTab,
    romSystemTagMap: Map<String, String>,
    getRomSavesStatus: ((RomItem) -> RomSavesStatus)? = null,
    onOpenAchievements: ((RomItem, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (sortedFilteredRoms.isEmpty()) return
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val enableInfiniteLoop = sortedFilteredRoms.size >= 2
    val realCount = sortedFilteredRoms.size
    val loopMultiplier = if (enableInfiniteLoop) 2000 else 1
    val wheelItemCount = if (enableInfiniteLoop) realCount * loopMultiplier else realCount

    val initialIndex = if (enableInfiniteLoop) {
        (loopMultiplier / 2) * realCount + focusedRomIndex.coerceIn(0, realCount - 1)
    } else {
        0
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val density = LocalDensity.current
    var currentVirtualIndex by remember(realCount) { mutableStateOf(initialIndex) }
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    // Helper to get exact centered virtual index in LazyColumn viewport
    fun getCenteredVirtualIndex(): Int {
        if (!enableInfiniteLoop) return 0
        val layoutInfo = listState.layoutInfo
        val visibleItems = layoutInfo.visibleItemsInfo
        if (visibleItems.isEmpty()) return currentVirtualIndex
        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
        val centeredItem = visibleItems.minByOrNull { item ->
            kotlin.math.abs((item.offset + item.size / 2f) - viewportCenter)
        }
        return centeredItem?.index ?: currentVirtualIndex
    }

    // Helper to compute scrollOffset that places the target item in the vertical center of the wheel viewport
    fun computeCenterScrollOffset(): Int {
        val layoutInfo = listState.layoutInfo
        val viewportH = layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset
        val itemH = with(density) { 68.dp.roundToPx() }
        return if (viewportH > itemH) {
            -((viewportH - itemH) / 2)
        } else {
            val fallbackViewportPx = with(density) { configuration.screenHeightDp.dp.roundToPx() }
            -((fallbackViewportPx - itemH) / 2)
        }
    }

    // Center initial selection once viewport is measured
    LaunchedEffect(realCount) {
        if (realCount > 0) {
            isProgrammaticScroll = true
            try {
                val targetReal = focusedRomIndex.coerceIn(0, realCount - 1)
                currentVirtualIndex = if (enableInfiniteLoop) {
                    (loopMultiplier / 2) * realCount + targetReal
                } else {
                    0
                }
                if (enableInfiniteLoop) {
                    listState.scrollToItem(currentVirtualIndex, computeCenterScrollOffset())
                } else {
                    listState.scrollToItem(0, 0)
                }
            } catch (_: Exception) {
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    // Sync focusedRomIndex changes from external (D-pad / Joystick 1-by-1)
    LaunchedEffect(focusedRomIndex) {
        if (realCount > 1 && enableInfiniteLoop) {
            val targetReal = focusedRomIndex.coerceIn(0, realCount - 1)
            val currentReal = ((currentVirtualIndex % realCount) + realCount) % realCount
            if (currentReal != targetReal) {
                var diff = targetReal - currentReal
                if (diff > realCount / 2) diff -= realCount
                else if (diff < -realCount / 2) diff += realCount
                val targetVirtual = (currentVirtualIndex + diff).coerceIn(0, wheelItemCount - 1)
                currentVirtualIndex = targetVirtual
                isProgrammaticScroll = true
                try {
                    listState.animateScrollToItem(targetVirtual, computeCenterScrollOffset())
                } catch (_: Exception) {
                    try {
                        listState.scrollToItem(targetVirtual, computeCenterScrollOffset())
                    } catch (_: Exception) {}
                } finally {
                    isProgrammaticScroll = false
                }
            }
        }
    }

    // Sync manual touch scroll state back to focusedRomIndex without overriding D-pad/Joystick steps
    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress && !isProgrammaticScroll && realCount > 1 && enableInfiniteLoop) {
            val centerVirtual = getCenteredVirtualIndex()
            currentVirtualIndex = centerVirtual
            val centerReal = ((centerVirtual % realCount) + realCount) % realCount
            if (centerReal != focusedRomIndex && centerReal in 0 until realCount) {
                onFocusRom(centerReal)
            }
        }
    }

    val safeIndex = focusedRomIndex.coerceIn(0, sortedFilteredRoms.lastIndex.coerceAtLeast(0))
    val focusedRom = sortedFilteredRoms.getOrNull(safeIndex)

    Row(
        modifier = modifier.fillMaxSize().padding(start = 8.dp, end = 0.dp, top = 0.dp, bottom = 0.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // LEFT SIDE: PREVIEW & DETAILS CARD (ES-DE / RETROBAT STYLE) - BROADER CARÁTULA VIEW WITHOUT CUTS
        Box(
            modifier = Modifier
                .weight(0.63f)
                .fillMaxHeight()
                .padding(top = 44.dp, bottom = 6.dp)
                .background(Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (focusedRom != null) {
                val sysTag = resolveRomBadgeSystem(focusedRom, currentSystemTag, romSystemTagMap)
                val displayTitle = remember(focusedRom, sysTag, cleanRomTitles, boxartRefreshTick) {
                    val effectiveTitle = BoxartManager.getEffectiveTitle(context, focusedRom, sysTag)
                    BoxartManager.cleanTitle(effectiveTitle, cleanRomTitles)
                }
                val fetchedOrCachedDesc by produceState<String?>(
                    initialValue = remember(focusedRom, sysTag, boxartRefreshTick) {
                        BoxartManager.getDescription(context, focusedRom, sysTag)
                    },
                    focusedRom.fileName, sysTag, boxartRefreshTick
                ) {
                    val cached = BoxartManager.getDescription(context, focusedRom, sysTag)
                    if (cached != null) {
                        value = cached
                    } else {
                        delay(420)
                        value = withContext(Dispatchers.IO) {
                            BoxartManager.fetchDescriptionForRom(context, focusedRom, sysTag, "es")
                        }
                    }
                }
                val description = fetchedOrCachedDesc ?: "Buscando información en Wikipedia..."

                val quickMeta = remember(focusedRom.fileName, sysTag, fetchedOrCachedDesc, displayTitle, boxartRefreshTick) {
                    extractMetadataFromWikipediaAndSources(
                        context = context,
                        rom = focusedRom,
                        sysTag = sysTag,
                        wikiOrDescText = fetchedOrCachedDesc,
                        displayTitle = displayTitle
                    )
                }

                val savesStatus by produceState<RomSavesStatus?>(
                    initialValue = null,
                    focusedRom.fileName, boxartRefreshTick
                ) {
                    value = if (getRomSavesStatus != null) {
                        withContext(Dispatchers.IO) {
                            try {
                                getRomSavesStatus(focusedRom)
                            } catch (_: Exception) {
                                null
                            }
                        }
                    } else null
                }

                val localBoxartFile by produceState<File?>(
                    initialValue = remember(focusedRom.fileName, sysTag, boxartRefreshTick) { BoxartManager.getCachedBoxartFile(focusedRom, sysTag) },
                    focusedRom.fileName, sysTag, boxartRefreshTick
                ) {
                    val cached = BoxartManager.getCachedBoxartFile(focusedRom, sysTag)
                    if (cached != null) {
                        value = cached
                    } else {
                        value = null
                        value = withContext(Dispatchers.IO) {
                            BoxartManager.findLocalBoxartFile(context, focusedRom, sysTag)
                        }
                    }
                }

                val localVideoFile by produceState<File?>(
                    initialValue = null,
                    focusedRom.fileName, sysTag, boxartRefreshTick
                ) {
                    value = null
                    value = withContext(Dispatchers.IO) {
                        BoxartManager.findLocalVideoFile(context, focusedRom, sysTag)
                    }
                }

                val ytUrl = remember(localVideoFile) {
                    if (localVideoFile != null && localVideoFile!!.exists() && localVideoFile!!.length() > 0) {
                        try {
                            if (localVideoFile!!.extension.equals("ytb", ignoreCase = true)) {
                                val t = localVideoFile!!.readText().trim()
                                if (t.contains("youtube.com") || t.contains("youtu.be")) t else null
                            } else if (localVideoFile!!.length() in 10..2000L) {
                                val t = localVideoFile!!.readText().trim()
                                if (t.contains("youtube.com") || t.contains("youtu.be")) {
                                    if (t.contains("/embed/")) t
                                    else if (t.contains("v=")) "https://www.youtube.com/embed/" + t.substringAfter("v=").substringBefore("&") + "?autoplay=1"
                                    else t
                                } else null
                            } else null
                        } catch (_: Exception) { null }
                    } else null
                }

                val hasValidVideo = localVideoFile != null && localVideoFile!!.exists() && localVideoFile!!.length() > 2000L
                val boxartModel: Any? = localBoxartFile?.takeIf { it.exists() && it.length() > 0 && !BoxartManager.isBezelImageFile(it) }
                val hasValidBoxart = boxartModel != null

                var isPlayingVideo by remember(focusedRom?.fileName) { mutableStateOf(false) }

                LaunchedEffect(focusedRom?.fileName, ytUrl, localVideoFile?.absolutePath) {
                    isPlayingVideo = false
                    if (ytUrl != null || hasValidVideo) {
                        delay(4000)
                        isPlayingVideo = true
                    }
                }

                val focusedMarqueeFile by produceState<File?>(
                    initialValue = remember(focusedRom.fileName, sysTag, boxartRefreshTick) { BoxartManager.getCachedWheelFile(focusedRom, sysTag) },
                    focusedRom.fileName, sysTag, boxartRefreshTick
                ) {
                    val cached = BoxartManager.getCachedWheelFile(focusedRom, sysTag)
                    if (cached != null) {
                        value = cached
                    } else {
                        value = null
                        value = withContext(Dispatchers.IO) { BoxartManager.findLocalWheelFile(context, focusedRom, sysTag) }
                    }
                }

                if (isPlayingVideo && (ytUrl != null || hasValidVideo)) {
                    // Full-width video container (occupying the combined area of boxart and description)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ytUrl != null) {
                            YouTubePlayerView(
                                videoUrlOrId = ytUrl,
                                modifier = Modifier.fillMaxSize(),
                                autoPlay = true
                            )
                        } else if (hasValidVideo) {
                            LoopingVideoBackground(
                                videoFile = localVideoFile!!,
                                modifier = Modifier.fillMaxSize(),
                                enableAudio = true
                            )
                        }

                        // Floating Stop / Play action buttons or info/favorite
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { isPlayingVideo = false },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Detener video",
                                    tint = Color(0xFF88C0D0),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val focusedEditionBadge = resolveSpecialEditionBadge(sysTag, focusedRom.systemTag)

                        // LEFT COLUMN: Boxart / Media Preview (Takes 43% width, transparent background)
                        Box(
                            modifier = Modifier
                                .weight(0.43f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasValidBoxart) {
                                AsyncImage(
                                    model = boxartModel,
                                    contentDescription = displayTitle,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = null,
                                        tint = Color(0x6688C0D0),
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = displayTitle,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFD8DEE9),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // FLOATING ACTION OVERLAY BUTTONS (Info & Favorite)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (onOpenGameInfo != null) {
                                    IconButton(
                                        onClick = { onOpenGameInfo(focusedRom) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "Información del juego",
                                            tint = Color(0xFF88C0D0),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                val isFav = focusedRom.isFavorite(favoriteRoms)
                                IconButton(
                                    onClick = { onToggleFavorite(focusedRom) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorito",
                                        tint = if (isFav) Color(0xFFBF616A) else Color(0xFFD8DEE9),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // RIGHT COLUMN: Wheel logo/Title, Scrollable Description, and JUGAR button (Takes 57% width)
                        Column(
                            modifier = Modifier
                                .weight(0.57f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Heartbeat (latido de corazón) & initial pop effect for the top game info wheel
                            val topWheelPopScale = remember { Animatable(1.0f) }
                            LaunchedEffect(focusedRom.fileName, focusedMarqueeFile?.absolutePath) {
                                topWheelPopScale.snapTo(1.0f)
                                topWheelPopScale.animateTo(
                                    targetValue = 1.38f,
                                    animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                                )
                                topWheelPopScale.animateTo(
                                    targetValue = 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )
                            }

                            val topWheelHeartbeatTransition = rememberInfiniteTransition(label = "TopInfoWheelHeartbeat")
                            val topWheelHeartbeatScale by topWheelHeartbeatTransition.animateFloat(
                                initialValue = 1.0f,
                                targetValue = 1.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = keyframes {
                                        durationMillis = 1350
                                        1.00f at 0 with FastOutSlowInEasing
                                        1.16f at 190 with FastOutSlowInEasing // Primer latido (lub)
                                        1.03f at 360 with FastOutSlowInEasing
                                        1.24f at 540 with FastOutSlowInEasing // Segundo latido más intenso (dub)
                                        1.00f at 880 with FastOutSlowInEasing
                                        1.00f at 1350
                                    },
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "topWheelHeartbeatScale"
                            )
                            val topWheelFloatY by topWheelHeartbeatTransition.animateFloat(
                                initialValue = -4.5f,
                                targetValue = 4.5f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "topWheelFloatY"
                            )
                            val topWheelTiltAngle by topWheelHeartbeatTransition.animateFloat(
                                initialValue = -2.2f,
                                targetValue = 2.2f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "topWheelTiltAngle"
                            )

                            val supportsRaFocused = remember(sysTag) { RetroAchievementsManager.consoleIdForSystemTag(sysTag) > 0 }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                if (focusedMarqueeFile != null && focusedMarqueeFile!!.exists() && focusedMarqueeFile!!.length() > 0) {
                                    Box(
                                        modifier = Modifier
                                            .height(74.dp)
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        NormalizedWheelImage(
                                            file = focusedMarqueeFile!!,
                                            contentDescription = "Logo de $displayTitle",
                                            isTopHeader = true,
                                            alignment = Alignment.Center,
                                            modifier = Modifier.graphicsLayer {
                                                val combinedScale = topWheelPopScale.value * topWheelHeartbeatScale
                                                scaleX = combinedScale
                                                scaleY = combinedScale
                                                translationY = topWheelFloatY
                                                rotationZ = topWheelTiltAngle
                                            }
                                        )
                                        if (focusedEditionBadge != null) {
                                            SpecialEditionBadgePill(
                                                label = focusedEditionBadge,
                                                compact = false,
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(end = 4.dp, bottom = 2.dp)
                                                    .zIndex(2f)
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .height(58.dp)
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                            modifier = Modifier
                                                .fillMaxWidth(0.96f)
                                                .graphicsLayer {
                                                    val combinedScale = topWheelPopScale.value * topWheelHeartbeatScale
                                                    scaleX = combinedScale
                                                    scaleY = combinedScale
                                                    translationY = topWheelFloatY
                                                }
                                        ) {
                                            Text(
                                                text = displayTitle,
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.White,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (focusedEditionBadge != null) {
                                                SpecialEditionBadgePill(
                                                    label = focusedEditionBadge,
                                                    compact = false
                                                )
                                            }
                                        }
                                    }
                                }

                                // Quick Metadata Chips Row (Year, Genre, Players from Wikipedia/gamelist.xml, plus Savestate/SRAM, Favorite & RetroAchievements)
                                val isFocusedFav = focusedRom.isFavorite(favoriteRoms)
                                val slotCount = savesStatus?.availableSlots?.size ?: 0
                                val hasSramSave = savesStatus?.hasSram == true
                                val hasAnyChip = supportsRaFocused || quickMeta.year != null || quickMeta.genre != null || quickMeta.players != null || slotCount > 0 || hasSramSave || isFocusedFav

                                if (hasAnyChip) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (supportsRaFocused) {
                                            RomRaBadgePill(
                                                rom = focusedRom,
                                                systemTag = sysTag,
                                                compact = false,
                                                debounceMs = 260L,
                                                onOpenAchievements = onOpenAchievements
                                            )
                                        }
                                        if (slotCount > 0) {
                                            MetadataQuickChip(
                                                text = if (slotCount > 1) "💾 Savestate ($slotCount)" else "💾 Savestate",
                                                accentColor = Color(0xFFA3BE8C),
                                                isHighlighted = true
                                            )
                                        } else if (hasSramSave) {
                                            MetadataQuickChip(
                                                text = "🔋 Batería SRAM",
                                                accentColor = Color(0xFFA3BE8C),
                                                isHighlighted = true
                                            )
                                        }
                                        if (isFocusedFav) {
                                            MetadataQuickChip(
                                                text = "⭐ Favorito",
                                                accentColor = Color(0xFFEBCB8B),
                                                isHighlighted = true
                                            )
                                        }
                                        quickMeta.year?.let { yr ->
                                            MetadataQuickChip(
                                                text = "📅 $yr",
                                                accentColor = Color(0xFF88C0D0)
                                            )
                                        }
                                        quickMeta.genre?.let { gn ->
                                            MetadataQuickChip(
                                                text = "🎮 $gn",
                                                accentColor = Color(0xFFB48EAD)
                                            )
                                        }
                                        quickMeta.players?.let { pl ->
                                            MetadataQuickChip(
                                                text = "👥 $pl",
                                                accentColor = Color(0xFF8FBCBB)
                                            )
                                        }
                                    }
                                }

                                // Semi-transparent scrollable description panel
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
                                        .border(0.5.dp, Color(0x2288C0D0), RoundedCornerShape(10.dp))
                                        .padding(8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = description,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                            color = Color(0xFFD8DEE9),
                                            textAlign = TextAlign.Start
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Cozy Play + Achievements Buttons at bottom right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onPlayRom(focusedRom) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("JUGAR", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                                if (supportsRaFocused && onOpenAchievements != null) {
                                    OutlinedButton(
                                        onClick = { onOpenAchievements(focusedRom, sysTag) },
                                        border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.8f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0xCC1E222A),
                                            contentColor = Color(0xFFEBCB8B)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("landscape_focus_ra_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = "Ver logros",
                                            tint = Color(0xFFEBCB8B),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Logros",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFEBCB8B)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // RIGHT SIDE: VERTICAL C-SHAPE / ARC WHEEL (ES-DE & RETROBAT) - UNIFIED SIZE & CENTERED SINGLE GAME
        BoxWithConstraints(
            modifier = Modifier
                .weight(0.37f)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterEnd
        ) {
            val centerVirtual by remember {
                derivedStateOf {
                    if (!enableInfiniteLoop) 0
                    else if (isProgrammaticScroll) currentVirtualIndex
                    else getCenteredVirtualIndex()
                }
            }

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                userScrollEnabled = enableInfiniteLoop,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalArrangement = if (!enableInfiniteLoop) Arrangement.Center else Arrangement.spacedBy((-6).dp),
                horizontalAlignment = Alignment.End
            ) {
                items(wheelItemCount, key = { it }) { virtualIndex ->
                    val realIndex = virtualIndex % realCount
                    val rom = sortedFilteredRoms[realIndex]
                    val isSelected = if (!enableInfiniteLoop) true else (realIndex == safeIndex)
                    val sysTag = resolveRomBadgeSystem(rom, currentSystemTag, romSystemTagMap)

                    val distFromCenter = if (!enableInfiniteLoop) 0f else (virtualIndex - centerVirtual).toFloat()
                    val absDist = kotlin.math.abs(distFromCenter)
                    val arcFactor = (1.0f - (absDist / 3.4f).coerceIn(0f, 1f))
                    val xOffset = (-36.dp) * arcFactor
                    val itemScale = 0.86f + (0.28f * arcFactor)
                    val itemAlpha = 0.52f + (0.48f * arcFactor)

                    val localMarqueeFile by produceState<File?>(
                        initialValue = remember(rom, sysTag, boxartRefreshTick) { BoxartManager.getCachedWheelFile(rom, sysTag) },
                        rom, sysTag, boxartRefreshTick
                    ) {
                        value = BoxartManager.getCachedWheelFile(rom, sysTag)
                            ?: withContext(Dispatchers.IO) { BoxartManager.findLocalWheelFile(context, rom, sysTag) }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .padding(end = 10.dp)
                            .zIndex(if (isSelected) 2f else (1f - (absDist * 0.1f)).coerceAtLeast(0f))
                            .graphicsLayer {
                                translationX = xOffset.toPx()
                                scaleX = itemScale
                                scaleY = itemScale
                                alpha = itemAlpha
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (isSelected) {
                                    onPlayRom(rom)
                                } else {
                                    onFocusRom(realIndex)
                                }
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        val hasMarquee = (showMarqueeInsteadOfName || localMarqueeFile != null) && localMarqueeFile != null && localMarqueeFile!!.exists()
                        val wheelEditionBadge = resolveSpecialEditionBadge(sysTag, rom.systemTag)
                        if (hasMarquee) {
                            Box(
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                NormalizedWheelImage(
                                    file = localMarqueeFile!!,
                                    contentDescription = rom.fileName,
                                    isTopHeader = false,
                                    alignment = Alignment.CenterEnd
                                )
                                if (wheelEditionBadge != null) {
                                    SpecialEditionBadgePill(
                                        label = wheelEditionBadge,
                                        compact = true,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 2.dp, bottom = 2.dp)
                                            .zIndex(2f)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color(0xEE3B4252) else Color(0xAA282C37),
                                border = if (isSelected) BorderStroke(1.8.dp, Color(0xFF88C0D0)) else null,
                                modifier = Modifier
                                    .width(172.dp)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = null,
                                        tint = if (isSelected) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = BoxartManager.cleanTitle(BoxartManager.getEffectiveTitle(context, rom, sysTag), cleanRomTitles),
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else Color(0xFFD8DEE9),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (wheelEditionBadge != null) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        SpecialEditionBadgePill(
                                            label = wheelEditionBadge,
                                            compact = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RomCardItem(
    rom: RomItem,
    systemTag: String = "GB", // "SNES", "GBC", "GB"
    isFavorite: Boolean = false,
    isFocusedItem: Boolean = false,
    cleanRomTitles: Boolean = true,
    boxartRefreshTick: Long = 0L,
    showMarqueeInsteadOfName: Boolean = false,
    onPlayRom: (RomItem) -> Unit,
    onToggleFavorite: () -> Unit = {},
    onOpenGameInfo: ((RomItem) -> Unit)? = null,
    onOpenAchievements: ((RomItem, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val systemLabel = SystemPathResolver.getSystemDisplayName(systemTag)
    val badgeColor = SystemPathResolver.getSystemBadgeColor(systemTag)
    val context = LocalContext.current
    val displayTitle = remember(rom, systemTag, cleanRomTitles, boxartRefreshTick) {
        val rawTitle = BoxartManager.getEffectiveTitle(context, rom, systemTag)
        BoxartManager.cleanTitle(rawTitle, cleanRomTitles)
    }
    val sizeFormatted = when {
        rom.sizeBytes >= 1024L * 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f GB", rom.sizeBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
        rom.sizeBytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", rom.sizeBytes.toDouble() / (1024.0 * 1024.0))
        else -> "${(rom.sizeBytes / 1024L).coerceAtLeast(1)} KB"
    }

    val localBoxartFile by produceState<File?>(
        initialValue = remember(rom, systemTag, boxartRefreshTick) { BoxartManager.getCachedBoxartFile(rom, systemTag) },
        rom, systemTag, boxartRefreshTick
    ) {
        value = BoxartManager.getCachedBoxartFile(rom, systemTag)
            ?: withContext(Dispatchers.IO) {
                BoxartManager.findLocalBoxartFile(context, rom, systemTag)
            }
    }

    val localMarqueeFile by produceState<File?>(
        initialValue = remember(rom, systemTag, boxartRefreshTick, showMarqueeInsteadOfName) {
            if (showMarqueeInsteadOfName) BoxartManager.getCachedWheelFile(rom, systemTag) else null
        },
        rom, systemTag, boxartRefreshTick, showMarqueeInsteadOfName
    ) {
        if (showMarqueeInsteadOfName) {
            value = BoxartManager.getCachedWheelFile(rom, systemTag)
                ?: withContext(Dispatchers.IO) {
                    BoxartManager.findLocalWheelFile(context, rom, systemTag)
                }
        } else {
            value = null
        }
    }
    val boxartFile = localBoxartFile
    val marqueeFile = localMarqueeFile
    val hasMarquee = showMarqueeInsteadOfName && marqueeFile != null && marqueeFile.exists() && marqueeFile.length() > 0

    ElevatedCard(
        onClick = { onPlayRom(rom) },
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFocusedItem) Modifier.border(2.dp, Color(0xFF00E5FF), RectangleShape) else Modifier.border(1.dp, Color(0x22FFFFFF), RectangleShape))
            .testTag("rom_item_${rom.fileName}"),
        shape = RectangleShape,
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isFocusedItem) Color(0xAA2E3440) else Color(0x551E222A)
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isFocusedItem) 4.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val wheelCornerBadge = resolveSpecialEditionBadge(systemTag, rom.systemTag)
                val shortPlaceholderTag = when (systemTag.uppercase(Locale.ROOT).trim()) {
                    "MEGADRIVE_MSU", "MD_MSU", "MSUMD" -> "MD MSU"
                    "SNES_MSU1", "MSU1" -> "MSU-1"
                    "SATELLAVIEW", "BSX", "BS-X" -> "BS-X"
                    "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> "SUFAMI"
                    "PCECD", "PCENGINECD", "PCE-CD" -> "PCE CD"
                    "GCHD", "GAMECUBE_HD", "GAMECUBEHD" -> "GC HD"
                    "PSX", "PS1" -> "PS1"
                    else -> systemTag.replace('_', ' ')
                }

                // Large Retro Cartridge / Boxart Image (Carátula grande tipo tarjeta de juego con bordes rectos)
                Surface(
                    shape = RectangleShape,
                    color = Color(0x881E222A),
                    border = BorderStroke(
                        1.dp,
                        badgeColor.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .width(58.dp)
                        .height(76.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val boxartModel: File? = remember(boxartFile, rom, systemTag, boxartRefreshTick) {
                            if (boxartFile != null && boxartFile.exists() && boxartFile.length() > 0 && !BoxartManager.isBezelImageFile(boxartFile)) {
                                boxartFile
                            } else {
                                null
                            }
                        }

                        if (boxartModel != null) {
                            key(boxartModel.absolutePath, boxartModel.lastModified(), boxartModel.length(), boxartRefreshTick) {
                                AsyncImage(
                                    model = boxartModel,
                                    contentDescription = displayTitle,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 3.dp)
                            ) {
                                Icon(
                                    Icons.Default.VideogameAsset,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = shortPlaceholderTag,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    color = badgeColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                if (hasMarquee) {
                    // Prominent Wheel logo filling the card cleanly (Pure ES-DE style)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp, max = 74.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        key(marqueeFile!!.absolutePath, marqueeFile.lastModified(), marqueeFile.length(), boxartRefreshTick) {
                            AsyncImage(
                                model = marqueeFile,
                                contentDescription = displayTitle,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart
                            )
                        }
                        if (wheelCornerBadge != null) {
                            SpecialEditionBadgePill(
                                label = wheelCornerBadge,
                                compact = true,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 2.dp, bottom = 2.dp)
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        // Line 1: Game name with horizontal marquee + non-overlapping edition badge pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFFECEFF4),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .basicMarquee(iterations = Int.MAX_VALUE)
                            )
                            if (wheelCornerBadge != null) {
                                SpecialEditionBadgePill(
                                    label = wheelCornerBadge,
                                    compact = true
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Line 2: System and ROM size in single non-wrapping line (unobstructed)
                        Text(
                            text = buildAnnotatedString {
                                withStyle(style = SpanStyle(color = badgeColor)) {
                                    append(systemLabel)
                                }
                                withStyle(style = SpanStyle(color = Color(0xFFD8DEE9).copy(alpha = 0.6f))) {
                                    append("  •  ")
                                }
                                withStyle(style = SpanStyle(color = Color(0xFFA3BE8C))) {
                                    append(sizeFormatted)
                                }
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Action Buttons (Favorite + More options)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(26.dp)
                        .testTag("btn_fav_rom_${rom.fileName}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                        tint = if (isFavorite) Color(0xFFBF616A) else Color(0xFF88C0D0),
                        modifier = Modifier.size(14.dp)
                    )
                }

                IconButton(
                    onClick = { onOpenGameInfo?.invoke(rom) },
                    modifier = Modifier
                        .size(26.dp)
                        .testTag("btn_more_rom_${rom.fileName}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Opciones del juego",
                        tint = Color(0xFFD8DEE9),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GameInfoDialogModal(
    rom: RomItem,
    romList: List<RomItem> = emptyList(),
    systemTag: String = "GB", // "SNES", "GBC", "GB"
    isFavorite: Boolean = false,
    cleanRomTitles: Boolean = true,
    boxartRefreshTick: Long = 0L,
    showMarqueeInsteadOfName: Boolean = false,
    onPlayRom: (RomItem) -> Unit,
    onToggleFavorite: () -> Unit = {},
    onScrapeSingleRom: (RomItem, String, String?, (String) -> Unit, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onCancelScraping: () -> Unit = {},
    onSkipScrapingStep: () -> Unit = {},
    onDeleteSingleBoxart: (RomItem, String) -> Unit = { _, _ -> },
    onSearchSimilarBoxarts: (RomItem, String, String?, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDownloadSpecificBoxartUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarWheels: (RomItem, String, String?, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDownloadSpecificWheelUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarVideos: (RomItem, String, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _ -> },
    onDownloadSpecificVideoUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarDescriptions: (RomItem, String, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _ -> },
    onApplySpecificDescription: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onSearchSimilarBezels: (RomItem, String, String?, (List<BoxartSearchResult>) -> Unit) -> Unit = { _, _, _, _ -> },
    onDownloadSpecificBezelUrl: (RomItem, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onNotifyBoxartsChanged: () -> Unit = {},
    onDeleteAllMediasForRom: (RomItem, String) -> Unit = { _, _ -> },
    raHardcoreMode: Boolean = false,
    onInspectRomRetroAchievements: suspend (RomItem, String, Boolean) -> RaRomInspectionResult = { romItem, sys, _ ->
        RaRomInspectionResult(romFileName = romItem.fileName, systemTag = sys)
    },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var localMediaTick by remember { mutableStateOf(0L) }
    var currentDialogRom by remember(rom) { mutableStateOf(rom) }

    val infoVm: GameBoyViewModel = viewModel()
    val infoVmState by infoVm.uiState.collectAsStateWithLifecycle()

    var raInspection by remember(currentDialogRom.fileName, systemTag) {
        mutableStateOf<RaRomInspectionResult?>(null)
    }
    var isLoadingRaInspection by remember(currentDialogRom.fileName, systemTag) {
        mutableStateOf(true)
    }
    var raInspectTick by remember { mutableIntStateOf(0) }
    var showRaAchievementsModal by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentDialogRom.fileName, systemTag, raInspectTick, infoVmState.raIsLoggedIn) {
        isLoadingRaInspection = true
        raInspection = try {
            onInspectRomRetroAchievements(currentDialogRom, systemTag, raInspectTick > 0)
        } catch (_: Exception) {
            RaRomInspectionResult(
                romFileName = currentDialogRom.fileName,
                systemTag = systemTag,
                matchStatus = RaGameMatchStatus.ERROR,
                statusDetail = "No se pudo consultar RetroAchievements."
            )
        }
        isLoadingRaInspection = false
    }

    val coroutineScope = rememberCoroutineScope()
    var isScrapingThisRom by rememberSaveable { mutableStateOf(false) }
    var showScrapingProgressDialog by rememberSaveable { mutableStateOf(false) }
    var scrapeProgressStep by rememberSaveable { mutableStateOf("") }
    var scrapeStatusMsg by rememberSaveable { mutableStateOf<String?>(null) }

    // Task Checklist states for single ROM scraping
    var descTaskStatus by rememberSaveable { mutableStateOf("PENDING") }
    var videoTaskStatus by rememberSaveable { mutableStateOf("PENDING") }
    var bezelTaskStatus by rememberSaveable { mutableStateOf("PENDING") }
    var coverTaskStatus by rememberSaveable { mutableStateOf("PENDING") }
    var wheelTaskStatus by rememberSaveable { mutableStateOf("PENDING") }

    var showSimilarSearchDialog by rememberSaveable { mutableStateOf(false) }
    var similarSearchResults by remember { mutableStateOf<List<BoxartSearchResult>>(emptyList()) }
    var isSearchingSimilar by rememberSaveable { mutableStateOf(false) }
    var customSearchQuery by rememberSaveable { mutableStateOf(BoxartManager.cleanTitle(rom.fileName)) }
    var searchMediaTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Carátulas, 1 = Wheels/Logos, 2 = Vídeos, 3 = Descripciones, 4 = Bezels
    var selectedResultItem by remember { mutableStateOf<BoxartSearchResult?>(null) }
    var customDescriptionDraft by rememberSaveable { mutableStateOf("") }
    var isApplyingMedia by rememberSaveable { mutableStateOf(false) }
    var activeScrapeProvider by rememberSaveable { mutableStateOf("AUTOMATIC") }

    // Staged multi-media selection state for batch applying
    var stagedCoverItem by remember { mutableStateOf<BoxartSearchResult?>(null) }
    var stagedWheelItem by remember { mutableStateOf<BoxartSearchResult?>(null) }
    var stagedVideoItem by remember { mutableStateOf<BoxartSearchResult?>(null) }
    var stagedInfoText by remember { mutableStateOf<String?>(null) }
    var stagedBezelItem by remember { mutableStateOf<BoxartSearchResult?>(null) }
    var youtubePreviewItem by remember { mutableStateOf<BoxartSearchResult?>(null) }
    var videoSortOrder by rememberSaveable { mutableStateOf("relevance") }

    val performMediaSearch = { queryText: String ->
        isSearchingSimilar = true
        selectedResultItem = when (searchMediaTab) {
            0 -> stagedCoverItem
            1 -> stagedWheelItem
            2 -> stagedVideoItem
            4 -> stagedBezelItem
            else -> null
        }
        when (searchMediaTab) {
            0 -> onSearchSimilarBoxarts(currentDialogRom, systemTag, queryText, activeScrapeProvider) { list ->
                similarSearchResults = list
                isSearchingSimilar = false
            }
            1 -> onSearchSimilarWheels(currentDialogRom, systemTag, queryText, activeScrapeProvider) { list ->
                similarSearchResults = list
                isSearchingSimilar = false
            }
            2 -> onSearchSimilarVideos(currentDialogRom, systemTag, queryText) { list ->
                similarSearchResults = list
                isSearchingSimilar = false
            }
            3 -> onSearchSimilarDescriptions(currentDialogRom, systemTag, queryText) { list ->
                similarSearchResults = list
                isSearchingSimilar = false
                if (list.isNotEmpty() && customDescriptionDraft.isBlank()) {
                    customDescriptionDraft = list.first().contentText ?: ""
                }
            }
            4 -> onSearchSimilarBezels(currentDialogRom, systemTag, queryText) { list ->
                similarSearchResults = list
                isSearchingSimilar = false
            }
        }
    }

    LaunchedEffect(showSimilarSearchDialog, currentDialogRom) {
        if (showSimilarSearchDialog) {
            activeScrapeProvider = "AUTOMATIC"
            selectedResultItem = null
            stagedCoverItem = null
            stagedWheelItem = null
            stagedVideoItem = null
            stagedInfoText = null
            stagedBezelItem = null
            val rawRomStem = currentDialogRom.fileName.substringAfterLast('/').substringBeforeLast('.').trim()
            val humanRealTitle = BoxartManager.getEffectiveTitle(context, currentDialogRom, systemTag).ifBlank { rawRomStem }
            val cleanDisplayTitle = BoxartManager.cleanSearchTitle(humanRealTitle).ifBlank { BoxartManager.cleanSearchTitle(rawRomStem) }
            val defaultTitle = cleanDisplayTitle.ifBlank { rawRomStem }
            customSearchQuery = defaultTitle
            customDescriptionDraft = BoxartManager.getDescription(context, currentDialogRom, systemTag) ?: ""
            performMediaSearch(defaultTitle)
        }
    }

    val performBatchApply = { onComplete: (Boolean) -> Unit ->
        val hasCover = stagedCoverItem != null || (searchMediaTab == 0 && selectedResultItem != null)
        val hasWheel = stagedWheelItem != null || (searchMediaTab == 1 && selectedResultItem != null)
        val hasVideo = stagedVideoItem != null || (searchMediaTab == 2 && selectedResultItem != null)
        val hasDesc = !stagedInfoText.isNullOrBlank() || (searchMediaTab == 3 && customDescriptionDraft.isNotBlank())
        val hasBezel = stagedBezelItem != null || (searchMediaTab == 4 && selectedResultItem != null)

        val coverItemToSave = stagedCoverItem ?: if (searchMediaTab == 0) selectedResultItem else null
        val wheelItemToSave = stagedWheelItem ?: if (searchMediaTab == 1) selectedResultItem else null
        val videoItemToSave = stagedVideoItem ?: if (searchMediaTab == 2) selectedResultItem else null
        val descToSave = stagedInfoText ?: if (searchMediaTab == 3 && customDescriptionDraft.isNotBlank()) customDescriptionDraft.trim() else null
        val bezelItemToSave = stagedBezelItem ?: if (searchMediaTab == 4) selectedResultItem else null

        if (!hasCover && !hasWheel && !hasVideo && !hasDesc && !hasBezel) {
            onComplete(false)
        } else {
            isApplyingMedia = true
            coroutineScope.launch(Dispatchers.IO) {
                var appliedCount = 0
                coverItemToSave?.let { item ->
                    val success = BoxartManager.downloadSpecificBoxartUrl(context, currentDialogRom, systemTag, item.imageUrl)
                    if (success) appliedCount++
                }
                wheelItemToSave?.let { item ->
                    val success = BoxartManager.downloadSpecificWheelUrl(context, currentDialogRom, systemTag, item.imageUrl)
                    if (success) appliedCount++
                }
                videoItemToSave?.let { item ->
                    val success = BoxartManager.downloadSpecificVideoUrl(context, currentDialogRom, systemTag, item.imageUrl)
                    if (success) appliedCount++
                }
                descToSave?.let { text ->
                    val success = BoxartManager.applySpecificDescription(context, currentDialogRom, systemTag, text, "es")
                    if (success) appliedCount++
                }
                bezelItemToSave?.let { item ->
                    val success = BoxartManager.downloadSpecificBezelUrl(context, currentDialogRom, systemTag, item.imageUrl)
                    if (success) appliedCount++
                }

                BoxartManager.clearCoilCache(context)

                withContext(Dispatchers.Main) {
                    isApplyingMedia = false
                    if (appliedCount > 0) {
                        localMediaTick++
                        onNotifyBoxartsChanged()
                        scrapeStatusMsg = if (appliedCount > 1) "¡Se guardaron $appliedCount medios correctamente!" else "¡Medio guardado correctamente!"
                        stagedCoverItem = null
                        stagedWheelItem = null
                        stagedVideoItem = null
                        stagedInfoText = null
                        stagedBezelItem = null
                        onComplete(true)
                    } else {
                        onComplete(false)
                    }
                }
            }
        }
    }

    var isPlayingVideo by remember(currentDialogRom) { mutableStateOf(false) }
    var videoPlaybackPositionSeconds by rememberSaveable(currentDialogRom.fileName) { mutableFloatStateOf(0f) }
    var localVideoPositionMs by rememberSaveable(currentDialogRom.fileName) { mutableIntStateOf(0) }
    val isLandscapeDialog = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val currentSystemLabel = SystemPathResolver.getSystemDisplayName(systemTag)
    val badgeColor = SystemPathResolver.getSystemBadgeColor(systemTag)

    val currentDisplayTitle = remember(currentDialogRom, systemTag, cleanRomTitles, boxartRefreshTick, localMediaTick) {
        val effectiveTitle = BoxartManager.getEffectiveTitle(context, currentDialogRom, systemTag)
        BoxartManager.cleanTitle(effectiveTitle, cleanRomTitles)
    }
    val currentSizeFormatted = when {
        currentDialogRom.sizeBytes >= 1024L * 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f GB", currentDialogRom.sizeBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
        currentDialogRom.sizeBytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", currentDialogRom.sizeBytes.toDouble() / (1024.0 * 1024.0))
        else -> "${(currentDialogRom.sizeBytes / 1024L).coerceAtLeast(1)} KB"
    }
    var manualDescOverride by remember(currentDialogRom) { mutableStateOf<String?>(null) }

    val currentLocalBoxartFile = produceState<File?>(
        initialValue = remember(currentDialogRom, systemTag, boxartRefreshTick, localMediaTick) { BoxartManager.getCachedBoxartFile(currentDialogRom, systemTag) },
        currentDialogRom, systemTag, boxartRefreshTick, localMediaTick
    ) {
        value = BoxartManager.getCachedBoxartFile(currentDialogRom, systemTag)
            ?: withContext(Dispatchers.IO) { BoxartManager.findLocalBoxartFile(context, currentDialogRom, systemTag) }
    }.value

    val wheelFile = produceState<File?>(
        initialValue = remember(currentDialogRom, systemTag, boxartRefreshTick, localMediaTick) { BoxartManager.getCachedWheelFile(currentDialogRom, systemTag) },
        currentDialogRom, systemTag, boxartRefreshTick, localMediaTick
    ) {
        value = BoxartManager.getCachedWheelFile(currentDialogRom, systemTag)
            ?: withContext(Dispatchers.IO) { BoxartManager.findLocalWheelFile(context, currentDialogRom, systemTag) }
    }.value

    val bezelFile = produceState<File?>(
        initialValue = null,
        currentDialogRom, systemTag, boxartRefreshTick, localMediaTick
    ) {
        value = withContext(Dispatchers.IO) { BoxartManager.findLocalBezelFile(context, currentDialogRom, systemTag) }
    }.value

    val videoFile = produceState<File?>(
        initialValue = null,
        currentDialogRom, systemTag, boxartRefreshTick, localMediaTick
    ) {
        value = withContext(Dispatchers.IO) { BoxartManager.findLocalVideoFile(context, currentDialogRom, systemTag) }
    }.value

    val loadedDescText = produceState<String?>(
        initialValue = null,
        currentDialogRom, systemTag, boxartRefreshTick, localMediaTick
    ) {
        value = withContext(Dispatchers.IO) { BoxartManager.getDescription(context, currentDialogRom, systemTag) }
    }.value

    val currentDescText = manualDescOverride ?: loadedDescText

        val wheelAnimScale = remember { Animatable(1.0f) }
        LaunchedEffect(currentDialogRom.fileName, wheelFile?.absolutePath) {
            if (wheelFile != null && wheelFile.exists() && wheelFile.length() > 200) {
                // Efecto de palpitar al 150% del tamaño de forma muy visual y enérgica
                wheelAnimScale.snapTo(1.0f)
                wheelAnimScale.animateTo(
                    targetValue = 1.50f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
                wheelAnimScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }

        // Movimiento continuo de las marquesinas (marquee): flotación vertical, respiración de escala y leve inclinación
        // No se detiene a los 4 segundos cuando comienza el vídeo; continúa ininterrumpidamente hasta cambiar de juego.
        val marqueeInfiniteTransition = rememberInfiniteTransition(label = "WheelMarqueeContinuousTransition")
        val marqueeFloatY by marqueeInfiniteTransition.animateFloat(
            initialValue = -9f,
            targetValue = 9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "marqueeFloatY"
        )
        val marqueeBreatheScale by marqueeInfiniteTransition.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.10f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "marqueeBreatheScale"
        )
        val marqueeTiltAngle by marqueeInfiniteTransition.animateFloat(
            initialValue = -4.0f,
            targetValue = 4.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "marqueeTiltAngle"
        )

        LaunchedEffect(currentDialogRom.fileName, videoFile?.absolutePath) {
            if (videoFile != null && videoFile.exists() && videoFile.length() > 0) {
                delay(4000)
                if (videoFile.exists() && videoFile.length() > 0) {
                    isPlayingVideo = true
                }
            }
        }

        LaunchedEffect(showSimilarSearchDialog, showScrapingProgressDialog, isScrapingThisRom) {
            if (showSimilarSearchDialog || showScrapingProgressDialog || isScrapingThisRom) {
                isPlayingVideo = false
            }
        }

        var showConfirmDeleteAllMediasDialog by remember { mutableStateOf(false) }
        var isInfoExpanded by remember { mutableStateOf(true) }

        val currentRomIndex = remember(currentDialogRom, romList) {
            if (romList.isNotEmpty()) romList.indexOfFirst { it.fileName == currentDialogRom.fileName } else -1
        }
        val hasPrev = currentRomIndex > 0
        val hasNext = currentRomIndex in 0 until romList.lastIndex

        val hasAnyMedia = (currentLocalBoxartFile != null && currentLocalBoxartFile.exists()) ||
                (wheelFile != null && wheelFile.exists()) ||
                (videoFile != null && videoFile.exists()) ||
                (bezelFile != null && bezelFile.exists()) ||
                !currentDescText.isNullOrBlank()

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF2E3440),
                modifier = if (isLandscapeDialog) {
                    Modifier
                        .fillMaxWidth(0.95f)
                        .fillMaxHeight(0.96f)
                        .padding(4.dp)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isLandscapeDialog) 6.dp else 8.dp)
                    ) {
                        val dialogHeartbeatScale by marqueeInfiniteTransition.animateFloat(
                            initialValue = 1.0f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = keyframes {
                                    durationMillis = 1350
                                    1.00f at 0 with FastOutSlowInEasing
                                    1.15f at 190 with FastOutSlowInEasing
                                    1.03f at 360 with FastOutSlowInEasing
                                    1.22f at 540 with FastOutSlowInEasing
                                    1.00f at 880 with FastOutSlowInEasing
                                    1.00f at 1350
                                },
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "dialogHeartbeatScale"
                        )

                        // Wheel Header Composable - Larger, eye-catching, and with heartbeat effect
                        val wheelHeader = @Composable {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (isLandscapeDialog) 64.dp else 72.dp, max = if (isLandscapeDialog) 76.dp else 86.dp)
                                    .padding(top = 6.dp, bottom = 6.dp, start = 36.dp, end = 36.dp)
                            ) {
                                if (wheelFile != null && wheelFile.exists() && wheelFile.length() > 200) {
                                    key(wheelFile.absolutePath, wheelFile.length(), wheelFile.lastModified(), boxartRefreshTick, localMediaTick, currentDialogRom.fileName) {
                                        SubcomposeAsyncImage(
                                            model = wheelFile,
                                            contentDescription = currentDisplayTitle,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .heightIn(max = if (isLandscapeDialog) 70.dp else 80.dp)
                                                .fillMaxWidth(0.88f)
                                                .graphicsLayer {
                                                    val combinedScale = wheelAnimScale.value * dialogHeartbeatScale
                                                    scaleX = combinedScale
                                                    scaleY = combinedScale
                                                    translationY = marqueeFloatY * 0.45f
                                                    rotationZ = marqueeTiltAngle * 0.55f
                                                },
                                            error = {
                                                Text(
                                                    text = currentDisplayTitle,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = if (isLandscapeDialog) 16.sp else 18.sp,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        )
                                    }
                                } else {
                                    Text(
                                        text = currentDisplayTitle,
                                        fontWeight = FontWeight.Black,
                                        fontSize = if (isLandscapeDialog) 16.sp else 18.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.graphicsLayer {
                                            val combinedScale = wheelAnimScale.value * dialogHeartbeatScale
                                            scaleX = combinedScale
                                            scaleY = combinedScale
                                            translationY = marqueeFloatY * 0.45f
                                        }
                                    )
                                }
                            }
                        }

                        // Reusable Boxart / Video Surface
                        val boxartPreview = @Composable { modifier: Modifier ->
                            val hasVideo = videoFile != null && videoFile.exists() && videoFile.length() > 0

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = modifier
                                    .fillMaxWidth()
                                    .heightIn(
                                        min = if (isLandscapeDialog) 120.dp else 160.dp,
                                        max = if (isLandscapeDialog) 165.dp else 210.dp
                                    )
                            ) {
                                if (isPlayingVideo && !showSimilarSearchDialog && !isScrapingThisRom && !showScrapingProgressDialog && hasVideo && videoFile != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable { isPlayingVideo = false },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        key(currentDialogRom.fileName, videoFile.absolutePath) {
                                            val ytUrl = remember(videoFile.absolutePath, videoFile.lastModified()) {
                                                if (videoFile.exists()) {
                                                    try {
                                                        if (videoFile.extension.equals("ytb", ignoreCase = true)) {
                                                            val t = videoFile.readText().trim()
                                                            if (t.contains("youtube.com") || t.contains("youtu.be")) t else null
                                                        } else if (videoFile.length() in 10..2000) {
                                                            val t = videoFile.readText().trim()
                                                            if (t.contains("youtube.com") || t.contains("youtu.be")) {
                                                                if (t.contains("/embed/")) t
                                                                else if (t.contains("v=")) "https://www.youtube.com/embed/" + t.substringAfter("v=").substringBefore("&") + "?autoplay=1"
                                                                else t
                                                            } else null
                                                        } else null
                                                    } catch (_: Exception) { null }
                                                } else null
                                            }

                                             if (ytUrl != null) {
                                                YouTubePlayerView(
                                                    videoUrlOrId = ytUrl,
                                                    modifier = Modifier.fillMaxSize(),
                                                    autoPlay = true,
                                                    startSeconds = videoPlaybackPositionSeconds.toInt(),
                                                    onCurrentTimeUpdate = { sec ->
                                                        if (sec > 0f) videoPlaybackPositionSeconds = sec
                                                    }
                                                )
                                            } else {
                                                AndroidView(
                                                    factory = { ctx ->
                                                        android.widget.VideoView(ctx).apply {
                                                            setVideoPath(videoFile.absolutePath)
                                                            setOnPreparedListener { mp ->
                                                                mp.isLooping = true
                                                                if (localVideoPositionMs > 0) {
                                                                    mp.seekTo(localVideoPositionMs)
                                                                }
                                                                start()
                                                            }
                                                        }
                                                    },
                                                    update = { videoView ->
                                                        if (!videoView.isPlaying) {
                                                            videoView.start()
                                                        }
                                                        if (videoView.currentPosition > 0) {
                                                            localVideoPositionMs = videoView.currentPosition
                                                        }
                                                    },
                                                    onRelease = { videoView ->
                                                        try {
                                                            videoView.stopPlayback()
                                                        } catch (_: Exception) {}
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val displayBoxartModel: File? = remember(currentLocalBoxartFile, boxartRefreshTick, localMediaTick) {
                                        if (currentLocalBoxartFile != null && currentLocalBoxartFile.exists() && currentLocalBoxartFile.length() > 200) {
                                            currentLocalBoxartFile
                                        } else {
                                            null
                                        }
                                    }

                                    if (displayBoxartModel != null) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { if (hasVideo) isPlayingVideo = true }
                                        ) {
                                            key(displayBoxartModel.toString(), boxartRefreshTick, localMediaTick) {
                                                SubcomposeAsyncImage(
                                                    model = displayBoxartModel,
                                                    contentDescription = currentDisplayTitle,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize(),
                                                    error = {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = Color(0xFF1E222A),
                                                            modifier = Modifier
                                                                .width(if (isLandscapeDialog) 130.dp else 160.dp)
                                                                .height(if (isLandscapeDialog) 120.dp else 160.dp)
                                                        ) {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.Center,
                                                                modifier = Modifier.fillMaxSize()
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.VideogameAsset,
                                                                    contentDescription = null,
                                                                    tint = badgeColor,
                                                                    modifier = Modifier.size(if (isLandscapeDialog) 32.dp else 44.dp)
                                                                )
                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                Text(
                                                                    text = systemTag,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 11.sp,
                                                                    color = badgeColor
                                                                )
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                            if (hasVideo) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.Black.copy(alpha = 0.75f),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = "Ver vídeo",
                                                            tint = Color(0xFF88C0D0),
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(2.dp))
                                                        Text(
                                                            text = "Vídeo",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF1E222A),
                                            modifier = Modifier
                                                .width(if (isLandscapeDialog) 130.dp else 160.dp)
                                                .height(if (isLandscapeDialog) 120.dp else 160.dp)
                                                .clickable { if (hasVideo) isPlayingVideo = true }
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.VideogameAsset,
                                                    contentDescription = null,
                                                    tint = badgeColor,
                                                    modifier = Modifier.size(if (isLandscapeDialog) 32.dp else 40.dp)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = currentSystemLabel,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    color = badgeColor
                                                )
                                                Text(
                                                    text = if (hasVideo) "Toca para ver vídeo" else "Sin carátula",
                                                    fontSize = 9.sp,
                                                    color = Color(0xFFD8DEE9).copy(alpha = 0.7f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Media Box wrapper with Next/Previous chevron arrows and horizontal swipe gestures
                        val mediaBox = @Composable { modifier: Modifier ->
                            var dragOffsetX by remember { mutableFloatStateOf(0f) }
                            Box(
                                modifier = modifier
                                    .fillMaxWidth()
                                    .pointerInput(currentDialogRom, romList, isScrapingThisRom) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragOffsetX = 0f },
                                            onDragEnd = {
                                                if (isScrapingThisRom) {
                                                    if (Math.abs(dragOffsetX) > 30f) {
                                                        Toast.makeText(context, "Scrapeando medios en curso. Por favor, espere a que termine.", Toast.LENGTH_SHORT).show()
                                                    }
                                                } else {
                                                    if (dragOffsetX < -50f && hasNext) {
                                                        currentDialogRom = romList[currentRomIndex + 1]
                                                    } else if (dragOffsetX > 50f && hasPrev) {
                                                        currentDialogRom = romList[currentRomIndex - 1]
                                                    }
                                                }
                                            },
                                            onHorizontalDrag = { _, dragAmount ->
                                                dragOffsetX += dragAmount
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                boxartPreview(Modifier)

                                if (hasPrev) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isScrapingThisRom) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, if (isScrapingThisRom) Color(0xFF4C566A) else Color(0xFF88C0D0)),
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(start = 2.dp)
                                            .size(30.dp)
                                            .clickable {
                                                if (isScrapingThisRom) {
                                                    Toast.makeText(context, "Scrapeando medios en curso. Por favor, espere a que termine.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    currentDialogRom = romList[currentRomIndex - 1]
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowBackIos,
                                                contentDescription = "Juego anterior",
                                                tint = if (isScrapingThisRom) Color.Gray else Color.White,
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .offset(x = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (hasNext) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isScrapingThisRom) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, if (isScrapingThisRom) Color(0xFF4C566A) else Color(0xFF88C0D0)),
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = 2.dp)
                                            .size(30.dp)
                                            .clickable {
                                                if (isScrapingThisRom) {
                                                    Toast.makeText(context, "Scrapeando medios en curso. Por favor, espere a que termine.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    currentDialogRom = romList[currentRomIndex + 1]
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowForwardIos,
                                                contentDescription = "Siguiente juego",
                                                tint = if (isScrapingThisRom) Color.Gray else Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Reusable ROM Info Box - Collapsible with internal scroll
                        val romInfoCard = @Composable { modifier: Modifier, enableScroll: Boolean ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF3B4252),
                                modifier = modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(if (isLandscapeDialog) 6.dp else 8.dp)
                                        .then(if (enableScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isInfoExpanded = !isInfoExpanded },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = Color(0xFF88C0D0),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Información de la ROM",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = Color.White
                                            )
                                        }

                                        Icon(
                                            imageVector = if (isInfoExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (isInfoExpanded) "Plegar info" else "Desplegar info",
                                            tint = Color(0xFFD8DEE9),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    if (isInfoExpanded) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            InfoRowItem(label = "Sistema", value = currentSystemLabel)
                                            InfoRowItem(label = "Archivo", value = currentDialogRom.fileName)
                                            InfoRowItem(label = "Tamaño", value = currentSizeFormatted)
                                            if (currentDialogRom.internalTitle.isNotBlank()) {
                                                InfoRowItem(label = "Cabecera", value = currentDialogRom.internalTitle)
                                            }
                                            InfoRowItem(
                                                label = "Descripción",
                                                value = if (!currentDescText.isNullOrBlank()) "Guardada" else "No descargada"
                                            )
                                            InfoRowItem(
                                                label = "Carátula",
                                                value = if (currentLocalBoxartFile != null && currentLocalBoxartFile.exists()) "Guardada" else "No descargada"
                                            )
                                            InfoRowItem(
                                                label = "Wheel",
                                                value = if (wheelFile != null && wheelFile.exists()) "Guardado" else "No descargado"
                                            )
                                            InfoRowItem(
                                                label = "Bezel",
                                                value = if (bezelFile != null && bezelFile.exists()) "Guardado" else "No descargado"
                                            )
                                            InfoRowItem(
                                                label = "Vídeo",
                                                value = if (videoFile != null && videoFile.exists()) "Guardado" else "No descargado"
                                            )
                                            InfoRowItem(
                                                label = "Favorito",
                                                value = if (isFavorite) "Sí" else "No"
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))
                                            HorizontalDivider(color = Color(0xFF4C566A).copy(alpha = 0.6f), thickness = 1.dp)
                                            Spacer(modifier = Modifier.height(6.dp))

                                            val infoSnap = raInspection
                                            val raAccent = when {
                                                isLoadingRaInspection -> Color(0xFF88C0D0)
                                                infoSnap?.matchStatus == RaGameMatchStatus.ACTIVE -> Color(0xFFA3BE8C)
                                                infoSnap?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS -> Color(0xFFEBCB8B)
                                                infoSnap?.matchStatus == RaGameMatchStatus.HASH_MISMATCH -> Color(0xFFD08770)
                                                infoSnap?.matchStatus == RaGameMatchStatus.UNSUPPORTED_SYSTEM -> Color(0xFF81A1C1)
                                                infoSnap?.matchStatus == RaGameMatchStatus.ERROR -> Color(0xFFBF616A)
                                                else -> Color(0xFF88C0D0)
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.EmojiEvents,
                                                        contentDescription = null,
                                                        tint = Color(0xFFEBCB8B),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "RetroAchievements",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = Color(0xFFEBCB8B)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = raAccent.copy(alpha = 0.18f),
                                                    border = BorderStroke(0.8.dp, raAccent.copy(alpha = 0.65f))
                                                ) {
                                                    Text(
                                                        text = when {
                                                            isLoadingRaInspection -> "VERIFICANDO..."
                                                            infoSnap?.matchStatus == RaGameMatchStatus.ACTIVE -> "HASH COMPATIBLE"
                                                            infoSnap?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS -> "SIN LOGROS"
                                                            infoSnap?.matchStatus == RaGameMatchStatus.HASH_MISMATCH -> "HASH NO COINCIDE"
                                                            infoSnap?.matchStatus == RaGameMatchStatus.UNSUPPORTED_SYSTEM -> "SIN SOPORTE"
                                                            infoSnap?.matchStatus == RaGameMatchStatus.ERROR -> "NO VERIFICADO"
                                                            else -> "PENDIENTE"
                                                        },
                                                        color = raAccent,
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            InfoRowItem(
                                                label = "Hash compatible",
                                                value = when {
                                                    isLoadingRaInspection -> "Comprobando..."
                                                    infoSnap?.matchStatus == RaGameMatchStatus.ACTIVE ||
                                                        infoSnap?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS -> "Sí (compatible)"
                                                    infoSnap?.matchStatus == RaGameMatchStatus.HASH_MISMATCH -> "No coincide"
                                                    infoSnap?.matchStatus == RaGameMatchStatus.UNSUPPORTED_SYSTEM -> "Sistema no soportado"
                                                    infoSnap?.matchStatus == RaGameMatchStatus.ERROR -> "No verificado"
                                                    else -> "-"
                                                }
                                            )
                                            if (!infoSnap?.hash.isNullOrBlank()) {
                                                InfoRowItem(
                                                    label = "Hash MD5",
                                                    value = infoSnap!!.hash
                                                )
                                            }
                                            InfoRowItem(
                                                label = "¿Hay logros?",
                                                value = when {
                                                    isLoadingRaInspection -> "Consultando..."
                                                    infoSnap?.matchStatus == RaGameMatchStatus.ACTIVE && infoSnap.totalCount > 0 ->
                                                        "Sí (${infoSnap.totalCount} logros · ${infoSnap.totalPoints} pts)"
                                                    infoSnap?.matchStatus == RaGameMatchStatus.ACTIVE && !infoSnap.isLoggedIn ->
                                                        "Compatible (ID #${infoSnap.raGameId} · inicia sesión para ver)"
                                                    infoSnap?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS ->
                                                        "No (sin logros publicados)"
                                                    infoSnap?.matchStatus == RaGameMatchStatus.HASH_MISMATCH ->
                                                        "No disponible (hash incompatible)"
                                                    infoSnap?.matchStatus == RaGameMatchStatus.UNSUPPORTED_SYSTEM ->
                                                        "No (consola sin soporte)"
                                                    else -> infoSnap?.statusDetail?.takeIf { it.isNotBlank() } ?: "No verificado"
                                                }
                                            )
                                            if (!isLoadingRaInspection && infoSnap?.matchStatus == RaGameMatchStatus.ACTIVE && infoSnap.totalCount > 0) {
                                                InfoRowItem(
                                                    label = "Tu progreso",
                                                    value = "${infoSnap.unlockedCount}/${infoSnap.totalCount} logros (${infoSnap.earnedPoints}/${infoSnap.totalPoints} pts)"
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                LinearProgressIndicator(
                                                    progress = {
                                                        (infoSnap.unlockedCount.toFloat() / infoSnap.totalCount.toFloat()).coerceIn(0f, 1f)
                                                    },
                                                    color = Color(0xFFEBCB8B),
                                                    trackColor = Color(0xFF232731),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            OutlinedButton(
                                                onClick = { showRaAchievementsModal = true },
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, raAccent.copy(alpha = 0.8f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = Color(0xFF1E222A),
                                                    contentColor = Color(0xFFECEFF4)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 34.dp)
                                                    .testTag("game_info_view_achievements_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.EmojiEvents,
                                                    contentDescription = "Ver logros y progreso",
                                                    tint = Color(0xFFEBCB8B),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (!isLoadingRaInspection && infoSnap != null && infoSnap.totalCount > 0) {
                                                        "Ver logros y progreso (${infoSnap.unlockedCount}/${infoSnap.totalCount})"
                                                    } else {
                                                        "Ver logros y progreso"
                                                    },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFECEFF4)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Reusable Description Box - Sized to half screen in landscape with smooth auto-scroll
                        val descriptionCard = @Composable { modifier: Modifier ->
                            val descTextToDisplay = if (!currentDescText.isNullOrBlank()) {
                                currentDescText!!
                            } else {
                                "Sin descripción disponible para $currentDisplayTitle. Usa el botón 'Scrapear' o 'Buscar' para obtener información."
                            }

                            val descScrollState = rememberScrollState()
                            LaunchedEffect(descTextToDisplay) {
                                descScrollState.scrollTo(0)
                                delay(2000)
                                while (true) {
                                    val max = descScrollState.maxValue
                                    if (max > 0) {
                                        val remaining = max - descScrollState.value
                                        if (remaining <= 0) {
                                            delay(2000)
                                            descScrollState.scrollTo(0)
                                            delay(1500)
                                        } else {
                                            val durationMillis = (remaining * 35).coerceAtLeast(600)
                                            descScrollState.animateScrollTo(
                                                value = max,
                                                animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing)
                                            )
                                        }
                                    } else {
                                        delay(3000)
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF232731),
                                modifier = modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "📖 Descripción del juego",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color(0xFF88C0D0)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(descScrollState)
                                    ) {
                                        Text(
                                            text = descTextToDisplay,
                                            fontSize = 10.sp,
                                            color = Color(0xFFD8DEE9),
                                            lineHeight = 14.sp,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Action Buttons Row (Jugar, Scrapear, Buscar, Borrar todas las medias)
                        val actionButtonsRow = @Composable {
                            val btnHeight = if (isLandscapeDialog) 28.dp else 32.dp
                            val btnFontSize = if (isLandscapeDialog) 10.sp else 11.sp
                            val btnPadding = if (isLandscapeDialog) PaddingValues(horizontal = 6.dp, vertical = 2.dp) else PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                            val btnRadius = if (isLandscapeDialog) 6.dp else 8.dp
                            val iconSize = if (isLandscapeDialog) 12.dp else 14.dp

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Jugar Button
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onPlayRom(currentDialogRom)
                                        },
                                        shape = RoundedCornerShape(btnRadius),
                                        contentPadding = btnPadding,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFA3BE8C),
                                            contentColor = Color(0xFF2E3440)
                                        ),
                                        modifier = Modifier.height(btnHeight)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Jugar",
                                            modifier = Modifier.size(iconSize)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(text = "Jugar", fontSize = btnFontSize, fontWeight = FontWeight.Black)
                                    }

                                    Button(
                                        onClick = {
                                            isPlayingVideo = false
                                            isScrapingThisRom = true
                                            scrapeStatusMsg = null
                                            descTaskStatus = "PENDING"
                                            videoTaskStatus = "PENDING"
                                            bezelTaskStatus = "PENDING"
                                            coverTaskStatus = "PENDING"
                                            wheelTaskStatus = "PENDING"
                                            scrapeProgressStep = "Iniciando búsqueda de medias..."
                                            showScrapingProgressDialog = true
                                            onScrapeSingleRom(currentDialogRom, systemTag, activeScrapeProvider, { step ->
                                                scrapeProgressStep = step
                                            if (step.startsWith("TASK:")) {
                                                val parts = step.split("|")
                                                val taskInfo = parts[0].removePrefix("TASK:").split(":")
                                                if (taskInfo.size >= 2) {
                                                    val tName = taskInfo[0]
                                                    val tStatus = taskInfo[1]
                                                    when (tName) {
                                                        "DESC" -> descTaskStatus = tStatus
                                                        "VIDEO" -> videoTaskStatus = tStatus
                                                        "BEZEL" -> bezelTaskStatus = tStatus
                                                        "COVER" -> coverTaskStatus = tStatus
                                                        "WHEEL" -> wheelTaskStatus = tStatus
                                                    }
                                                }
                                            }
                                        }) { resultText ->
                                            coroutineScope.launch {
                                                kotlinx.coroutines.delay(1000L)
                                                isScrapingThisRom = false
                                                showScrapingProgressDialog = false
                                                localMediaTick++
                                                onNotifyBoxartsChanged()
                                                scrapeStatusMsg = resultText

                                                val toastMessage = if (resultText.isNotBlank()) {
                                                    resultText
                                                } else {
                                                    "Scraping completado para ${currentDialogRom.fileName}"
                                                }
                                                Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()

                                                if (resultText.contains("No se encontró", ignoreCase = true)) {
                                                    showSimilarSearchDialog = true
                                                    performMediaSearch(customSearchQuery)
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isScrapingThisRom,
                                    shape = RoundedCornerShape(btnRadius),
                                    contentPadding = btnPadding,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF5E81AC),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.height(btnHeight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ImageSearch,
                                        contentDescription = null,
                                        modifier = Modifier.size(iconSize)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(text = "Scrapear", fontSize = btnFontSize, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        isPlayingVideo = false
                                        showSimilarSearchDialog = true
                                        performMediaSearch(customSearchQuery)
                                    },
                                    shape = RoundedCornerShape(btnRadius),
                                    contentPadding = btnPadding,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFF88C0D0)
                                    ),
                                    border = BorderStroke(1.dp, Color(0xFF88C0D0)),
                                    modifier = Modifier.height(btnHeight)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(iconSize)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(text = "Buscar", fontSize = btnFontSize, fontWeight = FontWeight.Bold)
                                }

                                if (hasAnyMedia) {
                                    OutlinedButton(
                                        onClick = {
                                            showConfirmDeleteAllMediasDialog = true
                                        },
                                        shape = RoundedCornerShape(btnRadius),
                                        contentPadding = btnPadding,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = Color(0xFFBF616A)
                                        ),
                                        border = BorderStroke(1.dp, Color(0xFFBF616A)),
                                        modifier = Modifier.height(btnHeight)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Borrar medias",
                                            modifier = Modifier.size(iconSize)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(text = "Borrar", fontSize = btnFontSize, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Compact RetroAchievements quick status & button strip
                            val barInfo = raInspection
                            val barAccent = when {
                                isLoadingRaInspection -> Color(0xFF88C0D0)
                                barInfo?.matchStatus == RaGameMatchStatus.ACTIVE -> Color(0xFFA3BE8C)
                                barInfo?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS -> Color(0xFFEBCB8B)
                                barInfo?.matchStatus == RaGameMatchStatus.HASH_MISMATCH -> Color(0xFFD08770)
                                barInfo?.matchStatus == RaGameMatchStatus.UNSUPPORTED_SYSTEM -> Color(0xFF81A1C1)
                                barInfo?.matchStatus == RaGameMatchStatus.ERROR -> Color(0xFFBF616A)
                                else -> Color(0xFF88C0D0)
                            }
                            val barText = when {
                                isLoadingRaInspection -> "Comprobando hash y logros RA..."
                                barInfo?.matchStatus == RaGameMatchStatus.ACTIVE && barInfo.totalCount > 0 ->
                                    "Hash ✓ · ${barInfo.unlockedCount}/${barInfo.totalCount} logros"
                                barInfo?.matchStatus == RaGameMatchStatus.ACTIVE ->
                                    "Hash compatible ✓ (inicia sesión)"
                                barInfo?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS ->
                                    "Hash ✓ · Sin logros publicados"
                                barInfo?.matchStatus == RaGameMatchStatus.HASH_MISMATCH ->
                                    "Hash incompatible ✗ (sin logros)"
                                barInfo?.matchStatus == RaGameMatchStatus.UNSUPPORTED_SYSTEM ->
                                    "RA: Sistema sin soporte"
                                barInfo?.matchStatus == RaGameMatchStatus.ERROR ->
                                    "RA: No verificado"
                                else -> "RetroAchievements"
                            }
                            Surface(
                                shape = RoundedCornerShape(btnRadius),
                                color = Color(0xFF1E222A),
                                border = BorderStroke(1.dp, barAccent.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isLoadingRaInspection) {
                                            CircularProgressIndicator(
                                                color = barAccent,
                                                strokeWidth = 1.8.dp,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = when (barInfo?.matchStatus) {
                                                    RaGameMatchStatus.ACTIVE -> Icons.Default.CheckCircle
                                                    RaGameMatchStatus.HASH_MISMATCH,
                                                    RaGameMatchStatus.ERROR -> Icons.Default.Warning
                                                    else -> Icons.Default.EmojiEvents
                                                },
                                                contentDescription = null,
                                                tint = barAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = barText,
                                            color = barAccent,
                                            fontSize = if (isLandscapeDialog) 9.5.sp else 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        onClick = { showRaAchievementsModal = true },
                                        shape = RoundedCornerShape(5.dp),
                                        color = Color(0xFFEBCB8B).copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.7f)),
                                        modifier = Modifier.testTag("game_info_ra_bar_btn")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = "Ver logros y progreso",
                                                tint = Color(0xFFEBCB8B),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Ver logros",
                                                color = Color(0xFFEBCB8B),
                                                fontSize = if (isLandscapeDialog) 9.5.sp else 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                        // Reusable Feedback Status (hidden in game info per user request)
                        val statusFeedback = @Composable {
                        }

                        // Use movableContentOf so Video playback, WebView, and Wheel animations
                        // seamlessly move across Portrait <-> Landscape without disposing, reloading, or restarting!
                        val movableWheelHeader = remember(currentDialogRom.fileName) {
                            movableContentOf {
                                wheelHeader()
                            }
                        }

                        val movableMediaBox = remember(currentDialogRom.fileName) {
                            movableContentOf { mod: Modifier ->
                                mediaBox(mod)
                            }
                        }

                        if (isLandscapeDialog) {
                            // LANDSCAPE ORIENTATION: Two Cards layout
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // TARJETA 1 (Izquierda): Wheel arriba, Carátula/Vídeo al centro, Botones pegados abajo
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF232731),
                                    modifier = Modifier
                                        .weight(0.48f)
                                        .fillMaxHeight()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        movableWheelHeader()

                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            movableMediaBox(Modifier)
                                        }

                                        statusFeedback()

                                        actionButtonsRow()
                                    }
                                }

                                // TARJETA 2 (Derecha): Descripción ocupa el 50% de la pantalla, Información de ROM plegable/desplegable
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF232731),
                                    modifier = Modifier
                                        .weight(0.52f)
                                        .fillMaxHeight()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isInfoExpanded) {
                                            descriptionCard(Modifier.weight(0.50f))
                                            romInfoCard(Modifier.weight(0.50f), true)
                                        } else {
                                            descriptionCard(Modifier.weight(1f))
                                            romInfoCard(Modifier, false)
                                        }
                                    }
                                }
                            }
                        } else {
                            // PORTRAIT ORIENTATION: Fixed wheel header, media box, and description card; scrollable rom info card below
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                movableWheelHeader()
                                movableMediaBox(Modifier)
                                actionButtonsRow()

                                // Fixed description card that never scrolls away
                                descriptionCard(Modifier.heightIn(min = 70.dp, max = 110.dp))

                                // Scrollable rom info card
                                romInfoCard(Modifier.fillMaxWidth().weight(1f), true)
                            }
                        }
                    }

                    // Floating Close X Button superimposed at Top-Right
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 4.dp)
                            .size(30.dp)
                            .clickable { onDismiss() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Modal Scraping Progress Window on top of Game Info with Cancel button
                    if (showScrapingProgressDialog || isScrapingThisRom) {
                        val dialogConfig = LocalConfiguration.current
                        val maxScrapeHeight = (dialogConfig.screenHeightDp * 0.88f).dp
                        val allTaskStatuses = listOf(
                            descTaskStatus,
                            videoTaskStatus,
                            bezelTaskStatus,
                            coverTaskStatus,
                            wheelTaskStatus
                        )
                        val completedTasks = allTaskStatuses.count { it == "SUCCESS" || it == "FAILED" || it == "SKIPPED" }
                        val foundTasks = allTaskStatuses.count { it == "SUCCESS" }
                        val cancelScrapingAction = {
                            showScrapingProgressDialog = false
                            isScrapingThisRom = false
                            onCancelScraping()
                            scrapeStatusMsg = "Búsqueda cancelada"
                        }
                        val skipScrapingStepAction = {
                            onSkipScrapingStep()
                            scrapeProgressStep = "Saltando proceso actual..."
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.72f))
                                .clickable(enabled = false) {},
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLandscapeDialog) {
                                // LANDSCAPE: Two side-by-side windows so all 5 media tasks and controls are visible at once
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth(0.94f)
                                        .widthIn(max = 780.dp)
                                        .heightIn(max = maxScrapeHeight)
                                        .height(IntrinsicSize.Min)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // VENTANA 1 (Izquierda): Cabecera, juego, progreso general y botón Cancelar
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF232731),
                                        border = BorderStroke(1.5.dp, Color(0xFF88C0D0)),
                                        modifier = Modifier
                                            .weight(0.43f)
                                            .fillMaxHeight()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    color = Color(0xFF88C0D0),
                                                    strokeWidth = 2.5.dp
                                                )
                                                Text(
                                                    text = "Buscando Medias...",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }

                                            Text(
                                                text = currentDisplayTitle,
                                                fontSize = 12.sp,
                                                color = Color(0xFFECEFF4),
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFF2E3440),
                                                border = BorderStroke(1.dp, Color(0xFF4C566A))
                                            ) {
                                                Text(
                                                    text = systemTag.uppercase(),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF88C0D0),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }

                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Progreso: $completedTasks / 5",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFFD8DEE9)
                                                    )
                                                    Text(
                                                        text = "$foundTasks encontradas",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFA3BE8C)
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { completedTasks / 5f },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp)),
                                                    color = Color(0xFF88C0D0),
                                                    trackColor = Color(0xFF3B4252)
                                                )
                                            }

                                            Spacer(modifier = Modifier.weight(1f))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = cancelScrapingAction,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFFBF616A),
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("cancel_scrape_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Cancelar búsqueda",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Cancelar",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Button(
                                                    onClick = skipScrapingStepAction,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFFEBCB8B),
                                                        contentColor = Color(0xFF1E222A)
                                                    ),
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("skip_scrape_step_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SkipNext,
                                                        contentDescription = "Saltar proceso actual",
                                                        tint = Color(0xFF1E222A),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Saltar",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF1E222A),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "Descargando recursos multimedia en segundo plano...",
                                                fontSize = 9.sp,
                                                color = Color(0xFFD8DEE9).copy(alpha = 0.7f),
                                                textAlign = TextAlign.Center,
                                                maxLines = 2
                                            )
                                        }
                                    }

                                    // VENTANA 2 (Derecha): Lista completa de las 5 tareas de scraping visibles sin scroll
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF232731),
                                        border = BorderStroke(1.5.dp, Color(0xFF4C566A)),
                                        modifier = Modifier
                                            .weight(0.57f)
                                            .fillMaxHeight()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CloudDownload,
                                                        contentDescription = null,
                                                        tint = Color(0xFF88C0D0),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Recursos multimedia",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.5.sp,
                                                        color = Color(0xFFECEFF4)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFF2E3440)
                                                ) {
                                                    Text(
                                                        text = "$completedTasks/5",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF88C0D0),
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF1E222A),
                                                border = BorderStroke(1.dp, Color(0xFF3B4252)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f, fill = false)
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .verticalScroll(rememberScrollState())
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    ScrapingTaskRow("Descripción", descTaskStatus, Icons.Default.Edit)
                                                    HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                    ScrapingTaskRow("Vídeo", videoTaskStatus, Icons.Default.PlayArrow)
                                                    HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                    ScrapingTaskRow("Bezel", bezelTaskStatus, Icons.Default.Info)
                                                    HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                    ScrapingTaskRow("Carátula", coverTaskStatus, Icons.Default.Star)
                                                    HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                    ScrapingTaskRow("Marquee", wheelTaskStatus, Icons.Default.Search)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // PORTRAIT: Clean single-window modal
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF232731),
                                    border = BorderStroke(1.5.dp, Color(0xFF88C0D0)),
                                    modifier = Modifier
                                        .fillMaxWidth(0.88f)
                                        .widthIn(max = 480.dp)
                                        .heightIn(max = maxScrapeHeight)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color(0xFF88C0D0),
                                                strokeWidth = 2.5.dp
                                            )
                                            Text(
                                                text = "Buscando Medias...",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = Color.White
                                            )
                                        }

                                        Text(
                                            text = currentDisplayTitle,
                                            fontSize = 11.sp,
                                            color = Color(0xFFECEFF4),
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF1E222A),
                                            border = BorderStroke(1.dp, Color(0xFF4C566A)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f, fill = false)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ScrapingTaskRow("Descripción", descTaskStatus, Icons.Default.Edit)
                                                HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                ScrapingTaskRow("Vídeo", videoTaskStatus, Icons.Default.PlayArrow)
                                                HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                ScrapingTaskRow("Bezel", bezelTaskStatus, Icons.Default.Info)
                                                HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                ScrapingTaskRow("Carátula", coverTaskStatus, Icons.Default.Star)
                                                HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)
                                                ScrapingTaskRow("Marquee", wheelTaskStatus, Icons.Default.Search)
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = cancelScrapingAction,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFFBF616A),
                                                    contentColor = Color.White
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("cancel_scrape_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Cancelar búsqueda",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Cancelar",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Button(
                                                onClick = skipScrapingStepAction,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFFEBCB8B),
                                                    contentColor = Color(0xFF1E222A)
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("skip_scrape_step_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.SkipNext,
                                                    contentDescription = "Saltar proceso actual",
                                                    tint = Color(0xFF1E222A),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Saltar",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1E222A),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Text(
                                            text = "Descargando recursos multimedia en segundo plano...",
                                            fontSize = 9.sp,
                                            color = Color(0xFFD8DEE9).copy(alpha = 0.7f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Confirmation Dialog to delete all media of this specific game
        if (showConfirmDeleteAllMediasDialog) {
            AlertDialog(
                onDismissRequest = { showConfirmDeleteAllMediasDialog = false },
                title = {
                    Text(
                        text = "¿Borrar todas las medias?",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFBF616A)
                    )
                },
                text = {
                    Text(
                        text = "Se eliminarán la carátula, logo wheel, vídeo, bezel y descripción guardadas de '$currentDisplayTitle'.",
                        color = Color(0xFFECEFF4),
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showConfirmDeleteAllMediasDialog = false
                            isPlayingVideo = false
                            manualDescOverride = null
                            onDeleteAllMediasForRom(currentDialogRom, systemTag)
                            scrapeStatusMsg = "Todas las medias han sido eliminadas"
                            Toast.makeText(context, "Medias y descripción de $currentDisplayTitle eliminadas", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFBF616A)
                        )
                    ) {
                        Text("Eliminar todo", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmDeleteAllMediasDialog = false }) {
                        Text("Cancelar", color = Color(0xFFD8DEE9))
                    }
                },
                containerColor = Color(0xFF2E3440)
            )
        }

    if (showSimilarSearchDialog) {
        val isLandscapeDialog = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        Dialog(
            onDismissRequest = { showSimilarSearchDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(if (isLandscapeDialog) 10.dp else 16.dp),
                color = Color(0xFF232731),
                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                modifier = if (isLandscapeDialog) {
                    Modifier
                        .fillMaxWidth(0.96f)
                        .fillMaxHeight(0.96f)
                        .padding(2.dp)
                } else {
                    Modifier
                        .fillMaxWidth(0.96f)
                        .fillMaxHeight(0.94f)
                        .padding(4.dp)
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isLandscapeDialog) 8.dp else 10.dp,
                            vertical = if (isLandscapeDialog) 4.dp else 6.dp
                        )
                ) {
                    // Header Row (Ultra-compact)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = Color(0xFF88C0D0),
                                modifier = Modifier.size(if (isLandscapeDialog) 16.dp else 18.dp)
                            )
                            val activeProviderLabel = when (activeScrapeProvider.uppercase()) {
                                "GOOGLE_IMAGES", "GOOGLE" -> "Google Imágenes"
                                "DAN36_WHEELS" -> "Dan36"
                                "LIBRETRO" -> "Libretro"
                                "WIKIPEDIA" -> "Wikipedia"
                                else -> "Auto"
                            }
                            if (isLandscapeDialog) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Buscador de Medias",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "• $activeProviderLabel • ${currentDialogRom.fileName}",
                                        fontSize = 9.5.sp,
                                        color = Color(0xFF88C0D0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Buscador de Medias",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "• $activeProviderLabel",
                                        fontSize = 9.5.sp,
                                        color = Color(0xFF88C0D0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showSimilarSearchDialog = false },
                            modifier = Modifier.size(if (isLandscapeDialog) 22.dp else 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = Color(0xFFD8DEE9),
                                modifier = Modifier.size(if (isLandscapeDialog) 15.dp else 16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Media Type Tabs Row (Ultra-compact with staged indicators)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E222A), RoundedCornerShape(6.dp))
                            .padding(1.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        val tabs = listOf(
                            0 to (if (stagedCoverItem != null) "🖼️ Cover ✓" else "🖼️ Cover"),
                            1 to (if (stagedWheelItem != null) "🎡 Wheel ✓" else "🎡 Wheel"),
                            2 to (if (stagedVideoItem != null) "🎬 Vídeo ✓" else "🎬 Vídeo"),
                            3 to (if (!stagedInfoText.isNullOrBlank() || customDescriptionDraft.isNotBlank()) "📝 Info ✓" else "📝 Info"),
                            4 to (if (stagedBezelItem != null) "📺 Bezel ✓" else "📺 Bezel")
                        )
                        for ((tabIdx, tabLabel) in tabs) {
                            val isSelectedTab = searchMediaTab == tabIdx
                            Surface(
                                onClick = {
                                    if (searchMediaTab != tabIdx) {
                                        searchMediaTab = tabIdx
                                        val queryToRun = customSearchQuery.trim().ifBlank {
                                            val resolvedStem = BoxartManager.resolveRomMediaStem(currentDialogRom.fileName, currentDialogRom.internalTitle)
                                            val humanRealTitle = BoxartManager.getEffectiveTitle(context, currentDialogRom, systemTag).ifBlank { resolvedStem }
                                            val cleanDisplayTitle = BoxartManager.cleanSearchTitle(humanRealTitle).ifBlank { BoxartManager.cleanSearchTitle(resolvedStem) }
                                            val fallbackQuery = cleanDisplayTitle.ifBlank { resolvedStem }
                                            customSearchQuery = fallbackQuery
                                            fallbackQuery
                                        }
                                        performMediaSearch(queryToRun)
                                    }
                                },
                                color = if (isSelectedTab) Color(0xFF5E81AC) else Color.Transparent,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    tabLabel,
                                    fontSize = if (isLandscapeDialog) 8.5.sp else 9.sp,
                                    fontWeight = if (isSelectedTab) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelectedTab) Color.White else Color(0xFFD8DEE9),
                                    modifier = Modifier.padding(vertical = if (isLandscapeDialog) 3.dp else 4.dp),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Provider / Source Selector for Covers & Media
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Fuente:",
                            fontSize = if (isLandscapeDialog) 8.5.sp else 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF88C0D0)
                        )
                        val providerList = listOf(
                            "AUTOMATIC" to "🚀 Auto",
                            "WIKIPEDIA" to "🌐 Wiki",
                            "GOOGLE_IMAGES" to "🔍 Google",
                            "DAN36_WHEELS" to "✨ Dan36",
                            "LIBRETRO" to "📁 Libretro"
                        )
                        providerList.forEach { (pCode, pLabel) ->
                            val isSelected = activeScrapeProvider.equals(pCode, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isSelected) Color(0xFF5E81AC) else Color(0xFF1E222A),
                                border = BorderStroke(1.dp, if (isSelected) Color(0xFF88C0D0) else Color(0xFF4C566A)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        activeScrapeProvider = pCode
                                        performMediaSearch(customSearchQuery)
                                    }
                            ) {
                                Text(
                                    text = pLabel,
                                    fontSize = if (isLandscapeDialog) 8.sp else 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else Color(0xFFD8DEE9),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = if (isLandscapeDialog) 2.5.dp else 3.5.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // System Anchoring Indicator Badge and Quick Switcher Chips
                    val dialogSysTag = BoxartManager.getSystemFolderTag(currentDialogRom, systemTag)
                    val dialogSysName = BoxartManager.getSystemDisplayName(dialogSysTag)
                    val rawRomStem = BoxartManager.resolveRomMediaStem(currentDialogRom.fileName, currentDialogRom.internalTitle)
                    val humanRealTitle = BoxartManager.getEffectiveTitle(context, currentDialogRom, systemTag).ifBlank { rawRomStem }
                    val cleanDisplayTitle = BoxartManager.cleanSearchTitle(humanRealTitle).ifBlank { BoxartManager.cleanSearchTitle(rawRomStem) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF2E3440).copy(alpha = 0.8f),
                            border = BorderStroke(0.5.dp, Color(0xFF4C566A))
                        ) {
                            Text(
                                text = "🎯 $dialogSysName",
                                fontSize = if (isLandscapeDialog) 8.sp else 8.5.sp,
                                color = Color(0xFF88C0D0),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        // Chip 1: Quick button for exact ROM filename
                        val isStemActive = customSearchQuery.equals(rawRomStem, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isStemActive) Color(0xFF5E81AC) else Color(0xFF2E3440),
                            border = BorderStroke(0.5.dp, if (isStemActive) Color(0xFF88C0D0) else Color(0xFF4C566A)),
                            modifier = Modifier.clickable {
                                customSearchQuery = rawRomStem
                                performMediaSearch(rawRomStem)
                            }
                        ) {
                            Text(
                                text = "📁 $rawRomStem",
                                fontSize = if (isLandscapeDialog) 8.sp else 8.5.sp,
                                color = if (isStemActive) Color.White else Color(0xFFD8DEE9),
                                fontWeight = if (isStemActive) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Chip 2: Quick button for clean Human Game Title
                        if (cleanDisplayTitle.isNotBlank() && !cleanDisplayTitle.equals(rawRomStem, ignoreCase = true)) {
                            val isTitleActive = customSearchQuery.equals(cleanDisplayTitle, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isTitleActive) Color(0xFF5E81AC) else Color(0xFF2E3440),
                                border = BorderStroke(0.5.dp, if (isTitleActive) Color(0xFF88C0D0) else Color(0xFF4C566A)),
                                modifier = Modifier.clickable {
                                    customSearchQuery = cleanDisplayTitle
                                    performMediaSearch(cleanDisplayTitle)
                                }
                            ) {
                                Text(
                                    text = "🏷️ $cleanDisplayTitle",
                                    fontSize = if (isLandscapeDialog) 8.sp else 8.5.sp,
                                    color = if (isTitleActive) Color.White else Color(0xFFD8DEE9),
                                    fontWeight = if (isTitleActive) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Universal Compact Search Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E222A),
                            border = BorderStroke(1.dp, Color(0xFF4C566A)),
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isLandscapeDialog) 28.dp else 32.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                androidx.compose.foundation.text.BasicTextField(
                                    value = customSearchQuery,
                                    onValueChange = { customSearchQuery = it },
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        color = Color.White,
                                        fontSize = if (isLandscapeDialog) 11.sp else 12.sp
                                    ),
                                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                        onSearch = { performMediaSearch(customSearchQuery) },
                                        onDone = { performMediaSearch(customSearchQuery) }
                                    ),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                                    ),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { innerTextField ->
                                        if (customSearchQuery.isEmpty()) {
                                            Text(
                                                "Buscar $dialogSysName...",
                                                color = Color.Gray,
                                                fontSize = if (isLandscapeDialog) 10.sp else 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                        innerTextField()
                                    }
                                )
                                if (customSearchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Limpiar",
                                        tint = Color(0xFFD8DEE9),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { customSearchQuery = "" }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { performMediaSearch(customSearchQuery) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = if (isLandscapeDialog) 10.dp else 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(if (isLandscapeDialog) 28.dp else 32.dp)
                        ) {
                            Text("Buscar", fontSize = if (isLandscapeDialog) 10.5.sp else 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        if (similarSearchResults.isNotEmpty()) {
                            Text(
                                text = "${similarSearchResults.size} op.",
                                fontSize = if (isLandscapeDialog) 9.sp else 10.sp,
                                color = Color(0xFF88C0D0),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isLandscapeDialog) 3.dp else 6.dp))

                    // Content Area (Landscape 2-Column Grid or Portrait Stacked)
                    if (searchMediaTab == 3) {
                        // TAB 3: DESCRIPTIONS & SYNOPSIS EDITOR + ONLINE DISCOVERED TEXTS
                        if (isLandscapeDialog) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Left: Editable text area
                                Column(
                                    modifier = Modifier
                                        .weight(0.5f)
                                        .fillMaxHeight()
                                ) {
                                    Text(
                                        text = "Sinopsis actual (editable):",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF88C0D0)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    OutlinedTextField(
                                        value = customDescriptionDraft,
                                        onValueChange = { 
                                            customDescriptionDraft = it 
                                            stagedInfoText = it
                                        },
                                        placeholder = { Text("Escribe o edita la sinopsis del juego...", fontSize = 10.sp, color = Color.Gray) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = Color.White),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = Color(0xFFA3BE8C),
                                            unfocusedBorderColor = Color(0xFF4C566A),
                                            focusedContainerColor = Color(0xFF1E222A),
                                            unfocusedContainerColor = Color(0xFF1E222A)
                                        )
                                    )
                                }

                                // Right: Suggestions from Wikipedia / Libretro
                                Column(
                                    modifier = Modifier
                                        .weight(0.5f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (similarSearchResults.isNotEmpty()) "Descripciones en línea (${similarSearchResults.size}):" else "Sugerencias en línea:",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEBCB8B)
                                    )

                                    if (isSearchingSimilar) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                CircularProgressIndicator(color = Color(0xFF88C0D0), modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("Consultando Wikipedia...", fontSize = 9.5.sp, color = Color(0xFF88C0D0))
                                            }
                                        }
                                    } else if (similarSearchResults.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .background(Color(0xFF2E3440), RoundedCornerShape(6.dp))
                                                .padding(8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Pulsa 'Buscar' para recuperar sinopsis de Wikipedia.",
                                                fontSize = 9.5.sp,
                                                color = Color(0xFFD8DEE9).copy(alpha = 0.7f),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            items(similarSearchResults) { descItem ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFF2E3842),
                                                    border = BorderStroke(1.dp, Color(0xFF4C566A)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = descItem.title,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.5.sp,
                                                                color = Color(0xFF88C0D0),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Button(
                                                                onClick = {
                                                                    customDescriptionDraft = descItem.contentText ?: ""
                                                                    stagedInfoText = customDescriptionDraft
                                                                    selectedResultItem = descItem
                                                                },
                                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                                shape = RoundedCornerShape(4.dp),
                                                                modifier = Modifier.height(22.dp)
                                                            ) {
                                                                Text("Copiar", fontSize = 8.5.sp, color = Color.White)
                                                            }
                                                        }
                                                        Text(
                                                            text = descItem.contentText ?: "",
                                                            fontSize = 9.sp,
                                                            color = Color(0xFFECEFF4),
                                                            maxLines = 3,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Portrait Mode Info
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Sinopsis actual (editable):",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF88C0D0)
                                )
                                OutlinedTextField(
                                    value = customDescriptionDraft,
                                    onValueChange = { 
                                        customDescriptionDraft = it 
                                        stagedInfoText = it
                                    },
                                    placeholder = { Text("Escribe o edita la sinopsis del juego...", fontSize = 10.sp, color = Color.Gray) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.45f),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 10.sp, color = Color.White),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = Color(0xFFA3BE8C),
                                        unfocusedBorderColor = Color(0xFF4C566A),
                                        focusedContainerColor = Color(0xFF1E222A),
                                        unfocusedContainerColor = Color(0xFF1E222A)
                                    )
                                )

                                Text(
                                    text = if (similarSearchResults.isNotEmpty()) "Descripciones en línea (${similarSearchResults.size}):" else "Sugerencias en línea:",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEBCB8B)
                                )

                                if (isSearchingSimilar) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.55f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = Color(0xFF88C0D0), modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    }
                                } else if (similarSearchResults.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.55f)
                                            .background(Color(0xFF2E3440), RoundedCornerShape(6.dp))
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Pulsa 'Buscar' para recuperar sinopsis de Wikipedia.",
                                            fontSize = 10.sp,
                                            color = Color(0xFFD8DEE9).copy(alpha = 0.7f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.55f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        items(similarSearchResults) { descItem ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFF2E3842),
                                                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = descItem.title,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp,
                                                            color = Color(0xFF88C0D0),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Button(
                                                            onClick = {
                                                                customDescriptionDraft = descItem.contentText ?: ""
                                                                stagedInfoText = customDescriptionDraft
                                                                selectedResultItem = descItem
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                            shape = RoundedCornerShape(4.dp),
                                                            modifier = Modifier.height(22.dp)
                                                        ) {
                                                            Text("Copiar", fontSize = 9.sp, color = Color.White)
                                                        }
                                                    }
                                                    Text(
                                                        text = descItem.contentText ?: "",
                                                        fontSize = 9.5.sp,
                                                        color = Color(0xFFECEFF4),
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (searchMediaTab == 2) {
                        // TAB 2: VIDEOS PREVIEW MP4 SEARCH & SELECTION
                        if (isSearchingSimilar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Color(0xFF88C0D0), modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Buscando vídeos de gameplay...", fontSize = 10.sp, color = Color(0xFF88C0D0))
                                }
                            }
                        } else if (similarSearchResults.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(Color(0xFF2E3440), RoundedCornerShape(6.dp))
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No se encontraron vídeos directamente para este término.\nPrueba con un término más corto (ej. 'Sonic' o 'Mario').",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFEBCB8B),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            val sortedVideos = remember(similarSearchResults, videoSortOrder) {
                                when (videoSortOrder) {
                                    "short" -> similarSearchResults.sortedWith(
                                        compareBy<BoxartSearchResult> { if (it.durationSeconds > 0) it.durationSeconds else 999999 }
                                            .thenBy { it.title }
                                    )
                                    "long" -> similarSearchResults.sortedWith(
                                        compareByDescending<BoxartSearchResult> { it.durationSeconds }
                                            .thenBy { it.title }
                                    )
                                    "az" -> similarSearchResults.sortedBy { it.title.lowercase() }
                                    "za" -> similarSearchResults.sortedByDescending { it.title.lowercase() }
                                    else -> similarSearchResults
                                }
                            }

                            // Barra de Ordenación de Vídeos (Cortos, Largos, A-Z, Z-A, Relevancia)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ordenar:",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD8DEE9)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val sortOptions = listOf(
                                        "relevance" to "Original",
                                        "short" to "⏱ Cortos",
                                        "long" to "⏱ Largos",
                                        "az" to "A - Z",
                                        "za" to "Z - A"
                                    )
                                    sortOptions.forEach { (mode, label) ->
                                        val isSelected = videoSortOrder == mode
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (isSelected) Color(0xFF88C0D0) else Color(0xFF2E3440),
                                            border = if (isSelected) null else BorderStroke(0.8.dp, Color(0xFF4C566A)),
                                            modifier = Modifier.clickable { videoSortOrder = mode }
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 9.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val renderVideoCard = @Composable { videoItem: BoxartSearchResult ->
                                val isVidSelected = stagedVideoItem?.imageUrl == videoItem.imageUrl || selectedResultItem?.imageUrl == videoItem.imageUrl
                                val previewUrl = videoItem.previewImageUrl ?: videoItem.imageUrl
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isVidSelected) Color(0xFF2E3842) else Color(0xFF252A34),
                                    border = BorderStroke(if (isVidSelected) 2.dp else 1.dp, if (isVidSelected) Color(0xFFA3BE8C) else Color(0xFF4C566A)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Video Preview Thumbnail Box
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFF191D24),
                                            border = BorderStroke(1.dp, Color(0xFF4C566A).copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .width(64.dp)
                                                .height(44.dp)
                                                .clickable { youtubePreviewItem = videoItem }
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AsyncImage(
                                                    model = previewUrl,
                                                    contentDescription = videoItem.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = Color.Red.copy(alpha = 0.85f),
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .padding(2.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(9.dp)
                                                        )
                                                        Text(
                                                            text = "YouTube",
                                                            fontSize = 7.5.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = Color.White
                                                        )
                                                    }
                                                }

                                                // Badge de duración sobre la miniatura
                                                if (!videoItem.durationText.isNullOrBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(3.dp),
                                                        color = Color.Black.copy(alpha = 0.85f),
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(2.dp)
                                                    ) {
                                                        Text(
                                                            text = videoItem.durationText!!,
                                                            fontSize = 7.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            if (videoItem.isLocal || videoItem.imageUrl.startsWith("file:") || videoItem.imageUrl.startsWith("/")) {
                                                Surface(
                                                    shape = RoundedCornerShape(3.dp),
                                                    color = Color(0xFF88C0D0).copy(alpha = 0.2f),
                                                    border = BorderStroke(0.5.dp, Color(0xFF88C0D0).copy(alpha = 0.7f)),
                                                    modifier = Modifier.padding(bottom = 2.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Folder,
                                                            contentDescription = null,
                                                            tint = Color(0xFF88C0D0),
                                                            modifier = Modifier.size(8.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(2.dp))
                                                        Text(
                                                            text = "EN DISPOSITIVO",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 7.5.sp,
                                                            color = Color(0xFF88C0D0)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = videoItem.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = Color.White,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = videoItem.matchReason ?: "YouTube Video",
                                                fontSize = 9.sp,
                                                color = Color(0xFF88C0D0),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            // Ver / Previsualizar
                                            Button(
                                                onClick = { youtubePreviewItem = videoItem },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Previsualizar",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text("Ver", fontSize = 9.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                            }

                                            // Elegir
                                            Button(
                                                onClick = { 
                                                    stagedVideoItem = if (stagedVideoItem?.imageUrl == videoItem.imageUrl) null else videoItem
                                                    selectedResultItem = stagedVideoItem
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isVidSelected) Color(0xFFA3BE8C) else Color(0xFF5E81AC)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Text(
                                                    text = if (isVidSelected) "✓ Elegido" else "Elegir",
                                                    fontSize = 9.5.sp,
                                                    color = if (isVidSelected) Color(0xFF2E3440) else Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (isLandscapeDialog) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                 ) {
                                    gridItems(sortedVideos) { videoItem ->
                                        renderVideoCard(videoItem)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(sortedVideos) { videoItem ->
                                        renderVideoCard(videoItem)
                                    }
                                }
                            }
                        }
                    } else {
                        // TAB 0 (Covers), TAB 1 (Wheels), TAB 4 (Bezels)
                        if (isSearchingSimilar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Color(0xFF88C0D0), modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Buscando en repositorios de medios...", fontSize = 10.sp, color = Color(0xFF88C0D0))
                                }
                            }
                        } else if (similarSearchResults.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No se encontraron coincidencias.\nPrueba buscando por una palabra clave arriba.",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFEBCB8B),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            val allResultsAreLocal = similarSearchResults.isNotEmpty() && similarSearchResults.all { it.isLocal || it.imageUrl.startsWith("file:") || it.imageUrl.startsWith("/") }
                            if (allResultsAreLocal) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFD08770).copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, Color(0xFFD08770).copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = Color(0xFFEBCB8B),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = when (searchMediaTab) {
                                                1 -> "No se encontró en el servidor de medias. Mostrando logos disponibles en tu dispositivo."
                                                4 -> "No se encontró en el servidor de medias. Mostrando bezels disponibles en tu dispositivo."
                                                else -> "No se encontró en el servidor de medias. Mostrando carátulas disponibles en tu dispositivo."
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFFECEFF4),
                                            lineHeight = 12.sp
                                        )
                                    }
                                }
                            }

                            val renderMediaCard = @Composable { item: BoxartSearchResult ->
                                val isItemSelected = when (searchMediaTab) {
                                    0 -> stagedCoverItem?.imageUrl == item.imageUrl
                                    1 -> stagedWheelItem?.imageUrl == item.imageUrl
                                    4 -> stagedBezelItem?.imageUrl == item.imageUrl
                                    else -> selectedResultItem?.imageUrl == item.imageUrl
                                }
                                val isRec = item.isRecommended

                                val toggleSelection = {
                                    when (searchMediaTab) {
                                        0 -> {
                                            stagedCoverItem = if (stagedCoverItem?.imageUrl == item.imageUrl) null else item
                                            selectedResultItem = stagedCoverItem
                                        }
                                        1 -> {
                                            stagedWheelItem = if (stagedWheelItem?.imageUrl == item.imageUrl) null else item
                                            selectedResultItem = stagedWheelItem
                                        }
                                        4 -> {
                                            stagedBezelItem = if (stagedBezelItem?.imageUrl == item.imageUrl) null else item
                                            selectedResultItem = stagedBezelItem
                                        }
                                        else -> {
                                            selectedResultItem = if (selectedResultItem?.imageUrl == item.imageUrl) null else item
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isItemSelected) Color(0xFF2E3842) else if (isRec) Color(0xFF252A34) else Color(0xFF2E3440),
                                    border = BorderStroke(
                                        if (isItemSelected) 2.dp else if (isRec) 1.5.dp else 1.dp,
                                        if (isItemSelected) Color(0xFFA3BE8C) else if (isRec) Color(0xFFA3BE8C).copy(alpha = 0.7f) else Color(0xFF4C566A)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { toggleSelection() }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MediaThumbnailBox(
                                            imageUrl = item.previewImageUrl ?: item.imageUrl,
                                            title = item.title,
                                            isWheel = (searchMediaTab == 1 || searchMediaTab == 4),
                                            modifier = Modifier
                                                .width(if (searchMediaTab == 4 || searchMediaTab == 1) 58.dp else 40.dp)
                                                .height(if (searchMediaTab == 4 || searchMediaTab == 1) 34.dp else 54.dp),
                                            cornerRadius = 4.dp
                                        )

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (isRec) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Default.Star,
                                                            contentDescription = null,
                                                            tint = Color(0xFFEBCB8B),
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(2.dp))
                                                        Text(
                                                            text = "RECOMENDADA",
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 8.sp,
                                                            color = Color(0xFFA3BE8C)
                                                        )
                                                    }
                                                }

                                                if (item.isLocal || item.imageUrl.startsWith("file:") || item.imageUrl.startsWith("/")) {
                                                    Surface(
                                                        shape = RoundedCornerShape(3.dp),
                                                        color = Color(0xFF88C0D0).copy(alpha = 0.2f),
                                                        border = BorderStroke(0.5.dp, Color(0xFF88C0D0).copy(alpha = 0.7f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Folder,
                                                                contentDescription = null,
                                                                tint = Color(0xFF88C0D0),
                                                                modifier = Modifier.size(8.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(2.dp))
                                                            Text(
                                                                text = "EN DISPOSITIVO",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 7.5.sp,
                                                                color = Color(0xFF88C0D0)
                                                            )
                                                        }
                                                    }
                                                }

                                                if (item.imageUrl.contains("wikimedia.org") || item.imageUrl.contains("wikipedia.org") || (item.matchReason != null && item.matchReason.contains("Wikipedia", ignoreCase = true))) {
                                                    Surface(
                                                        shape = RoundedCornerShape(3.dp),
                                                        color = Color(0xFF5E81AC).copy(alpha = 0.25f),
                                                        border = BorderStroke(0.5.dp, Color(0xFF81A1C1).copy(alpha = 0.8f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "🌐 WIKIPEDIA",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 7.5.sp,
                                                                color = Color(0xFF88C0D0)
                                                            )
                                                        }
                                                    }
                                                }

                                                if (item.matchReason?.contains("Google", ignoreCase = true) == true || item.imageUrl.contains("gstatic.com") || item.matchReason?.contains("Web", ignoreCase = true) == true) {
                                                    Surface(
                                                        shape = RoundedCornerShape(3.dp),
                                                        color = Color(0xFFEBCB8B).copy(alpha = 0.22f),
                                                        border = BorderStroke(0.5.dp, Color(0xFFEBCB8B).copy(alpha = 0.8f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "🔍 GOOGLE (PNG)",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 7.5.sp,
                                                                color = Color(0xFFEBCB8B)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Text(
                                                text = item.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp,
                                                color = Color(0xFFECEFF4),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            if (!item.matchReason.isNullOrBlank()) {
                                                Text(
                                                    text = item.matchReason,
                                                    fontSize = 8.5.sp,
                                                    color = Color(0xFFD8DEE9).copy(alpha = 0.7f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = { toggleSelection() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isItemSelected) Color(0xFFA3BE8C) else Color(0xFF5E81AC)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Text(
                                                text = if (isItemSelected) "✓ Elegido" else "Elegir",
                                                fontSize = 9.5.sp,
                                                color = if (isItemSelected) Color(0xFF2E3440) else Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (isLandscapeDialog) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    gridItems(similarSearchResults) { item ->
                                        renderMediaCard(item)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(similarSearchResults) { item ->
                                        renderMediaCard(item)
                                    }
                                }
                            }
                        }
                    }

                    // BOTTOM ACTION BAR (Ultra-compact, supporting single or batch apply)
                    val stagedChips = buildList {
                        stagedCoverItem?.let { add("Cover" to "🖼️") }
                        stagedWheelItem?.let { add("Wheel" to "🎡") }
                        stagedVideoItem?.let { add("Vídeo" to "🎬") }
                        if (!stagedInfoText.isNullOrBlank() || (searchMediaTab == 3 && customDescriptionDraft.isNotBlank())) {
                            add("Info" to "📝")
                        }
                        stagedBezelItem?.let { add("Bezel" to "📺") }
                    }
                    val totalStagedCount = stagedChips.size
                    val hasActionableMedia = totalStagedCount > 0 || selectedResultItem != null || (searchMediaTab == 3 && customDescriptionDraft.isNotBlank())

                    if (hasActionableMedia) {
                        Spacer(modifier = Modifier.height(if (isLandscapeDialog) 2.dp else 4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF191D24),
                            border = BorderStroke(1.dp, Color(0xFFA3BE8C)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = if (isLandscapeDialog) 2.dp else 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (totalStagedCount > 1) {
                                        // Show badge list of staged media
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            for ((label, emoji) in stagedChips) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = Color(0xFF2E3440),
                                                    border = BorderStroke(1.dp, Color(0xFFA3BE8C))
                                                ) {
                                                    Text(
                                                        text = "$emoji $label",
                                                        fontSize = 8.5.sp,
                                                        color = Color(0xFFA3BE8C),
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "($totalStagedCount listos)",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    } else if (searchMediaTab == 3) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = Color(0xFFA3BE8C),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (customDescriptionDraft.isNotBlank()) "Sinopsis: ${customDescriptionDraft.take(35)}..." else "Sinopsis lista para guardar",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (searchMediaTab == 2 && selectedResultItem != null) {
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = Color(0xFF191D24),
                                            border = BorderStroke(1.dp, Color(0xFFA3BE8C)),
                                            modifier = Modifier
                                                .width(32.dp)
                                                .height(20.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AsyncImage(
                                                    model = selectedResultItem!!.previewImageUrl ?: selectedResultItem!!.imageUrl,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Vídeo: ${selectedResultItem!!.title}",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (selectedResultItem != null) {
                                        MediaThumbnailBox(
                                            imageUrl = selectedResultItem!!.previewImageUrl ?: selectedResultItem!!.imageUrl,
                                            title = selectedResultItem!!.title,
                                            isWheel = (searchMediaTab == 1 || searchMediaTab == 4),
                                            modifier = Modifier.size(if (searchMediaTab == 4 || searchMediaTab == 1) 30.dp else 22.dp),
                                            cornerRadius = 3.dp
                                        )
                                        val mediaLabel = when (searchMediaTab) {
                                            1 -> "Wheel"
                                            4 -> "Bezel"
                                            else -> "Carátula"
                                        }
                                        Text(
                                            text = "$mediaLabel: ${selectedResultItem!!.title}",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = "Medio seleccionado listo para aplicar",
                                            fontSize = 9.5.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Button(
                                    onClick = {
                                        isApplyingMedia = true
                                        performBatchApply { success ->
                                            isApplyingMedia = false
                                            if (success) {
                                                showSimilarSearchDialog = false
                                            }
                                        }
                                    },
                                    enabled = !isApplyingMedia,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFA3BE8C),
                                        disabledContainerColor = Color(0xFF4C566A)
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    if (isApplyingMedia) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            color = Color.White,
                                            strokeWidth = 1.5.dp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Guardando...", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF2E3440),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        val btnLabel = if (totalStagedCount > 1) {
                                            "Aplicar Todo ($totalStagedCount)"
                                        } else when (searchMediaTab) {
                                            0 -> "Aplicar Carátula"
                                            1 -> "Aplicar Wheel"
                                            2 -> "Descargar Vídeo"
                                            3 -> "Guardar Sinopsis"
                                            4 -> "Aplicar Bezel"
                                            else -> "Aplicar"
                                        }
                                        Text(
                                            text = btnLabel,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF2E3440)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (youtubePreviewItem != null) {
            val previewEmbed = youtubePreviewItem!!.contentText ?: youtubePreviewItem!!.imageUrl
            var youtubePlayerSizeMode by remember { mutableStateOf("small") }

            Dialog(
                onDismissRequest = { youtubePreviewItem = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(1.5.dp, Color(0xFFBF616A)),
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .wrapContentHeight()
                        .padding(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Red,
                                    modifier = Modifier.padding(2.dp)
                                ) {
                                    Text("YouTube", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                }
                                Text(
                                    text = youtubePreviewItem!!.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val vid = extractYouTubeVideoId(previewEmbed)
                                        val watchUrl = "https://www.youtube.com/watch?v=$vid"
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl))
                                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(intent)
                                        } catch (_: Exception) {}
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = "Abrir en YouTube", tint = Color(0xFF88C0D0), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { youtubePreviewItem = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Size switcher for small, medium, large player + controls toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Tamaño:",
                                    fontSize = 10.sp,
                                    color = Color(0xFFD8DEE9)
                                )
                                listOf("small" to "Pequeño", "medium" to "Mediano", "large" to "Grande").forEach { (mode, label) ->
                                    val isSelected = youtubePlayerSizeMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (isSelected) Color(0xFF88C0D0) else Color(0xFF2E3440),
                                        border = if (isSelected) null else BorderStroke(0.8.dp, Color(0xFF4C566A)),
                                        modifier = Modifier.clickable { youtubePlayerSizeMode = mode }
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val playerHeight = when (youtubePlayerSizeMode) {
                            "small" -> 155.dp
                            "large" -> 260.dp
                            else -> 200.dp
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(playerHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            YouTubePlayerView(
                                videoUrlOrId = previewEmbed,
                                modifier = Modifier.fillMaxSize(),
                                autoPlay = true
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { youtubePreviewItem = null },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Cerrar", fontSize = 11.sp, color = Color(0xFFD8DEE9))
                            }

                            OutlinedButton(
                                onClick = {
                                    val vid = extractYouTubeVideoId(previewEmbed)
                                    val watchUrl = "https://www.youtube.com/watch?v=$vid"
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl))
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    } catch (_: Exception) {}
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("App YouTube", fontSize = 11.sp, color = Color(0xFF88C0D0))
                            }

                            Button(
                                onClick = {
                                    stagedVideoItem = youtubePreviewItem
                                    selectedResultItem = youtubePreviewItem
                                    youtubePreviewItem = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C)),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF2E3440), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Aceptar y Elegir Vídeo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E3440))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRaAchievementsModal) {
        GameAchievementsInspectionDialog(
            inspection = raInspection,
            fallbackTitle = currentDisplayTitle,
            isHardcoreMode = raHardcoreMode,
            isLoading = isLoadingRaInspection,
            onRefresh = { raInspectTick++ },
            onDismiss = { showRaAchievementsModal = false }
        )
    }
}

@Composable
private fun InfoRowItem(label: String, value: String) {
    val cleanLabel = label.trimEnd(':')
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$cleanLabel:",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF88C0D0)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 11.sp,
            color = Color(0xFFECEFF4),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

// RetroAppBackground, LoopingVideoBackground, ScrapingTaskRow, and search helpers moved to LibraryBackgroundsAndSearch.kt

