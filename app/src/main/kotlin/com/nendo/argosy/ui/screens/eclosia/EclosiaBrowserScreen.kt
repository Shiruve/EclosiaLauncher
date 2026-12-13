package com.nendo.argosy.ui.screens.eclosia

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import com.nendo.argosy.ui.components.ScreenBackdropLayer
import com.nendo.argosy.ui.theme.backdrop.BackdropRole
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.nendo.argosy.R
import com.nendo.argosy.ui.dualscreen.*
import com.nendo.argosy.ui.input.*
import com.nendo.argosy.ui.navigation.Screen
import com.nendo.argosy.ui.theme.Dimens
import com.nendo.argosy.ui.theme.scaled
import com.nendo.argosy.ui.theme.generated.DimensionTokens
import com.nendo.argosy.ui.util.clickableNoFocus

private data class EclosiaPalette(
    val purple: androidx.compose.ui.graphics.Color,
    val paper: androidx.compose.ui.graphics.Color,
    val ink: androidx.compose.ui.graphics.Color,
    val white: androidx.compose.ui.graphics.Color,
    val dots: androidx.compose.ui.graphics.Color,
    val muted: androidx.compose.ui.graphics.Color,
    val lavender: androidx.compose.ui.graphics.Color
)

@Composable
private fun eclosiaPalette(): EclosiaPalette {
    val c = com.nendo.argosy.ui.theme.generated.ColorTokens.Domain.Eclosia
    return EclosiaPalette(c.focus, c.background, c.ink, c.surface, c.dots,
        c.muted, c.selectedSurface)
}

private enum class BrowserMenu { MAIN, TILE, SORT, ROWS, REMOVE_SHORTCUT, DELETE_BUILD }

@Composable
fun EclosiaBrowserScreen(
    onGameSelect: (Long) -> Unit, onSearch: () -> Unit,
    onDownloads: () -> Unit, onSettings: () -> Unit, onDrawerToggle: () -> Unit,
    inputRoute: String = Screen.ROUTE_HOME,
    initialSection: Int = 0, initialPlatformId: Long? = null,
    viewModel: EclosiaBrowserViewModel = hiltViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.launches.collect { (intent, options) ->
            try {
                context.startActivity(intent, options)
            } catch (error: Exception) {
                android.util.Log.e("EclosiaBrowser", "Failed to launch application", error)
                android.widget.Toast.makeText(context, R.string.library_apps_launch_failed, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    LaunchedEffect(viewModel) { viewModel.initialize(initialSection, initialPlatformId) }
    val state by viewModel.state.collectAsState()
    val focus by viewModel.focus.collectAsState()
    val dock by viewModel.dock.collectAsState()
    val selected = state.tiles.getOrNull(focus)
    val rows = state.rows
    var menu by remember { mutableStateOf<BrowserMenu?>(null) }
    var menuTile by remember { mutableStateOf<EclosiaTile?>(null) }
    val showContext: () -> Unit = { menuTile = selected; if (selected != null) menu = BrowserMenu.TILE }
    val openTile: (Int) -> Unit = { index ->
        viewModel.select(index)
        state.tiles.getOrNull(index)?.let { if (it.shortcutKey != null) viewModel.launchShortcut(it.shortcutKey) else if (it.packageName != null) viewModel.launchApp(it.packageName) else if (it.game) onGameSelect(it.id) else viewModel.openPlatform(it.id) }
    }
    val openDock: (Int) -> Unit = { index ->
        when (index) { 0, 1, 2, 3 -> viewModel.showSection(index); 4 -> onDownloads(); 5 -> onSearch(); 6 -> onSettings() }
    }
    val currentOpenTile by rememberUpdatedState(openTile)
    val currentOpenDock by rememberUpdatedState(openDock)
    val currentShowContext by rememberUpdatedState(showContext)
    val handler = remember(viewModel, onDrawerToggle, rows) {
        object : InputHandler {
            override fun onLeft(): InputResult { if (viewModel.dock.value != null) viewModel.focusDock(-1) else viewModel.moveColumn(-1, rows); return InputResult.HANDLED }
            override fun onRight(): InputResult { if (viewModel.dock.value != null) viewModel.focusDock(1) else viewModel.moveColumn(1, rows); return InputResult.HANDLED }
            override fun onUp(): InputResult { if (viewModel.dock.value != null) viewModel.leaveDock() else if (viewModel.focus.value.mod(rows) > 0) viewModel.move(-1); return InputResult.HANDLED }
            override fun onDown(): InputResult {
                if (viewModel.dock.value != null) return InputResult.HANDLED
                if (viewModel.focus.value.mod(rows) == rows - 1 || viewModel.focus.value + 1 >= viewModel.state.value.tiles.size) viewModel.focusDock()
                else viewModel.move(1)
                return InputResult.HANDLED
            }
            override fun onConfirm(): InputResult {
                viewModel.dock.value?.let { currentOpenDock(it) } ?: currentOpenTile(viewModel.focus.value)
                return InputResult.HANDLED
            }
            override fun onBack(): InputResult = if (viewModel.back()) InputResult.HANDLED else InputResult.UNHANDLED
            override fun onMenu(): InputResult { menu = BrowserMenu.MAIN; return InputResult.HANDLED }
            override fun onContextMenu(): InputResult { currentShowContext(); return InputResult.HANDLED }
            override fun onLongConfirm(): InputResult { currentShowContext(); return InputResult.HANDLED }
            override fun onSecondaryAction(): InputResult { menu = BrowserMenu.SORT; return InputResult.HANDLED }
            override fun onNextSection(): InputResult { viewModel.cycleSection(1); return InputResult.HANDLED }
            override fun onPrevSection(): InputResult { viewModel.cycleSection(-1); return InputResult.HANDLED }
        }
    }
    val dispatcher = LocalInputDispatcher.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, handler, inputRoute) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) { dispatcher.subscribeView(handler, forRoute = inputRoute); viewModel.refreshNativeBuilds() } }
        lifecycle.addObserver(observer)
        dispatcher.subscribeView(handler, forRoute = inputRoute)
        viewModel.refreshNativeBuilds()
        onDispose { lifecycle.removeObserver(observer) }
    }
    BackHandler(state.platformTitle != null || state.section != 0) { viewModel.back() }
    val owner = remember(viewModel) { SlotOwner.of("eclosia-browser", viewModel) }
    PresentOnCompanion(owner, PresentationSlot.EclosiaBrowser(selected))
    EclosiaBrowserContent(state, focus, dock, openTile, openDock, onBack = { viewModel.back(); Unit },
        onMenu = { menu = BrowserMenu.MAIN }, onContext = showContext, onSort = { menu = BrowserMenu.SORT })
    menu?.let { active ->
        val tile = menuTile
        val labels = when (active) {
            BrowserMenu.MAIN -> listOf(R.string.library_apps_title, R.string.eclosia_all, R.string.eclosia_favorites,
                R.string.eclosia_search, R.string.eclosia_sort, R.string.eclosia_grid, R.string.eclosia_settings).map { stringResource(it) }
            BrowserMenu.SORT -> listOf(R.string.eclosia_sort_name, R.string.eclosia_sort_recent, R.string.eclosia_sort_playtime, R.string.eclosia_sort_added).map { stringResource(it) }
            BrowserMenu.ROWS -> (2..6).map { stringResource(R.string.eclosia_rows_count, it) }
            BrowserMenu.REMOVE_SHORTCUT, BrowserMenu.DELETE_BUILD -> listOf(stringResource(android.R.string.cancel),
                stringResource(if (active == BrowserMenu.DELETE_BUILD) R.string.eclosia_build_files_delete else R.string.eclosia_shortcut_remove))
            BrowserMenu.TILE -> buildList {
                add(stringResource(R.string.eclosia_open))
                if (tile?.game == true) add(stringResource(R.string.eclosia_favorite_toggle))
                if (tile?.game == true && tile.nativeBuild) add(stringResource(R.string.eclosia_build_files_delete))
                if (tile?.shortcutKey != null) add(stringResource(R.string.eclosia_shortcut_remove))
            }
        }
        val title = when (active) {
            BrowserMenu.TILE -> tile?.title.orEmpty()
            BrowserMenu.DELETE_BUILD -> stringResource(R.string.eclosia_build_files_warning)
            BrowserMenu.REMOVE_SHORTCUT -> stringResource(R.string.eclosia_shortcut_remove_warning)
            BrowserMenu.SORT -> stringResource(R.string.eclosia_sort)
            BrowserMenu.ROWS -> stringResource(R.string.eclosia_grid)
            else -> stringResource(R.string.eclosia_menu)
        }
        key(active) { EclosiaActionsMenu(title, if (active == BrowserMenu.TILE) tile else null, labels, onSelect = { index ->
            menu = null
            when (active) {
                BrowserMenu.MAIN -> when (index) {
                    0 -> viewModel.showSection(3); 1 -> viewModel.showSection(1); 2 -> viewModel.showSection(2)
                    3 -> onSearch(); 4 -> menu = BrowserMenu.SORT; 5 -> menu = BrowserMenu.ROWS; 6 -> onSettings()
                }
                BrowserMenu.SORT -> viewModel.sortBy(BrowserSort.entries[index])
                BrowserMenu.ROWS -> viewModel.setRows(index + 2)
                BrowserMenu.REMOVE_SHORTCUT -> if (index == 1) tile?.shortcutKey?.let(viewModel::removeShortcut)
                BrowserMenu.DELETE_BUILD -> if (index == 1 && tile != null) viewModel.deleteBuildFiles(tile.id)
                BrowserMenu.TILE -> if (tile != null) {
                    when {
                        index == 0 -> when {
                            tile.game -> onGameSelect(tile.id)
                            tile.shortcutKey != null -> viewModel.launchShortcut(tile.shortcutKey)
                            tile.packageName != null -> viewModel.launchApp(tile.packageName)
                            else -> viewModel.openPlatform(tile.id)
                        }
                        tile.game && index == 1 -> viewModel.toggleFavorite(tile.id)
                        tile.game && tile.nativeBuild -> menu = BrowserMenu.DELETE_BUILD
                        tile.shortcutKey != null -> menu = BrowserMenu.REMOVE_SHORTCUT
                    }
                }
            }
        }, onDismiss = { menu = null }) }
    }
}

@Composable
internal fun EclosiaBrowserContent(
    state: EclosiaBrowserState, focus: Int, dock: Int?,
    openTile: (Int) -> Unit, openDock: (Int) -> Unit, onBack: () -> Unit = {},
    onMenu: () -> Unit = {}, onContext: () -> Unit = {}, onSort: () -> Unit = {}
) {
    val paint = eclosiaPalette()
    val rows = state.rows
    val grids = remember { mutableMapOf<Pair<Int, Long?>, LazyGridState>() }
    val grid = remember(state.section, state.platformId) {
        grids.getOrPut(state.section to state.platformId) { LazyGridState() }
    }
    LaunchedEffect(grid, focus, state.tiles.size) {
        if (state.tiles.isNotEmpty()) {
            val target = focus.coerceAtMost(state.tiles.lastIndex)
            val layout = grid.layoutInfo
            val visible = layout.visibleItemsInfo.any {
                it.index == target && it.offset.x >= layout.viewportStartOffset &&
                    it.offset.x + it.size.width <= layout.viewportEndOffset
            }
            if (!visible) grid.animateScrollToItem(target)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(paint.paper)) {
        ScreenBackdropLayer(BackdropRole.CONTENT)
        EclosiaDots(Modifier.fillMaxSize())
        val compact = maxHeight < DimensionTokens.Layout.eclosiaCompactHeight.dp.scaled()
        Column(Modifier.fillMaxSize().padding(if (compact) Dimens.spacingSm else Dimens.spacingMd), horizontalAlignment = Alignment.CenterHorizontally) {
            state.platformTitle?.let { title ->
                Row(Modifier.fillMaxWidth().padding(bottom = Dimens.spacingMd), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(Dimens.iconXl).clickableNoFocus(onClick = onBack), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ArrowBack, stringResource(R.string.eclosia_platforms), tint = paint.ink)
                    }
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        color = paint.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Rounded.Sort, stringResource(R.string.eclosia_sort), Modifier.size(Dimens.iconXl).clickableNoFocus(onClick = onSort), tint = paint.ink)
                }
            }
            val gridSpacing = DimensionTokens.Layout.eclosiaGridSpacing.dp.scaled()
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    state.loading -> CircularProgressIndicator(color = paint.purple)
                    state.error -> Text(stringResource(R.string.eclosia_error), color = paint.ink)
                    state.tiles.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.FolderOpen, null, Modifier.size(Dimens.iconXl), tint = paint.purple)
                        Text(stringResource(R.string.eclosia_empty), color = paint.ink, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.eclosia_empty_help), color = paint.muted, style = MaterialTheme.typography.bodySmall)
                    }
                    else -> LazyHorizontalGrid(rows = GridCells.Fixed(rows), state = grid,
                        modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(Dimens.spacingMd),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing), verticalArrangement = Arrangement.spacedBy(gridSpacing)) {
                        itemsIndexed(state.tiles, key = { _, tile -> tile.id }) { index, tile ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier
                                .width(((maxHeight - Dimens.spacingMd * 2 - gridSpacing * (rows - 1)) / rows).coerceAtLeast(Dimens.iconSm))
                                .fillMaxHeight().semantics(mergeDescendants = true) { contentDescription = tile.title }.clickableNoFocus { openTile(index) }) {
                                Box(Modifier.fillMaxSize().aspectRatio(1f), contentAlignment = Alignment.Center) {
                                    if (tile.icon == null && tile.iconPackageName != null) AsyncImage(com.nendo.argosy.ui.coil.AppIconData(tile.iconPackageName), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                    else if (tile.icon != null) AsyncImage(tile.icon, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                    else Icon(if (tile.game) Icons.Rounded.SportsEsports else Icons.Rounded.Folder, null, Modifier.size(Dimens.iconXl), tint = paint.purple)
                                    if (tile.game && (tile.installed || tile.remote)) Icon(if (tile.installed) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                                        stringResource(if (tile.installed) R.string.eclosia_installed else R.string.eclosia_cloud),
                                        Modifier.align(Alignment.BottomEnd).background(paint.white, RoundedCornerShape(Dimens.radiusPill)).padding(Dimens.spacingXs).size(Dimens.iconSm), tint = paint.purple)
                                    if (focus == index && dock == null) EclosiaFocusCorners(Modifier.matchParentSize())
                                    if (tile.nativeBuild) Text(stringResource(R.string.eclosia_build_badge),
                                        Modifier.align(Alignment.TopEnd).background(paint.paper, RoundedCornerShape(Dimens.radiusSm)).padding(Dimens.spacingXs),
                                        color = paint.purple, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = Dimens.spacingXs), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.eclosia_sort_hint), color = paint.muted,
                    modifier = Modifier.clickableNoFocus(onClick = onSort), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.eclosia_options_hint), color = paint.ink,
                    modifier = Modifier.clickableNoFocus(onClick = onContext), style = MaterialTheme.typography.labelMedium)
                Icon(Icons.Rounded.Menu, stringResource(R.string.eclosia_menu), Modifier.size(Dimens.iconMd).clickableNoFocus(onClick = onMenu), tint = paint.ink)
            }
            Surface(shape = RoundedCornerShape(Dimens.radiusPill), color = paint.white, shadowElevation = Dimens.spacingXs,
                modifier = Modifier.padding(top = Dimens.spacingSm).widthIn(max = DimensionTokens.Layout.eclosiaDock.dp.scaled() * EclosiaBrowserViewModel.DOCK_COUNT + Dimens.spacingXs * (EclosiaBrowserViewModel.DOCK_COUNT + 1)).fillMaxWidth()) {
                Row(Modifier.padding(Dimens.spacingXs), horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                    val icons = listOf(Icons.Rounded.Folder, Icons.Rounded.SportsEsports, Icons.Rounded.Favorite, Icons.Rounded.Apps, Icons.Rounded.Download, Icons.Rounded.Search, Icons.Rounded.Settings)
                    val labels = listOf(R.string.eclosia_platforms, R.string.eclosia_all, R.string.eclosia_favorites, R.string.library_apps_title, R.string.eclosia_downloads, R.string.eclosia_search, R.string.eclosia_settings)
                    icons.forEachIndexed { index, icon ->
                        Box(Modifier.weight(1f).aspectRatio(1f)
                            .clickableNoFocus { openDock(index) }, contentAlignment = Alignment.Center) {
                            Box(Modifier.padding(Dimens.spacingSm).fillMaxSize()
                                .background(Brush.verticalGradient(listOf(paint.purple, paint.lavender)), RoundedCornerShape(Dimens.radiusPill)),
                                contentAlignment = Alignment.Center) {
                                Icon(icon, stringResource(labels[index]), Modifier.size(Dimens.iconMd), tint = paint.ink)
                            }
                            if (dock == index) EclosiaFocusCorners(Modifier.matchParentSize())
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun EclosiaDots(modifier: Modifier) {
    val paint = eclosiaPalette()
    val pitch = DimensionTokens.Layout.eclosiaDotPitch.dp.scaled()
    val radius = DimensionTokens.Layout.eclosiaDotRadius.dp.scaled()
    Canvas(modifier) {
        val step = pitch.toPx()
        for (x in 0..(size.width / step).toInt()) for (y in 0..(size.height / step).toInt())
            drawCircle(paint.dots, radius.toPx(), Offset(x * step, y * step))
    }
}

@Composable
fun EclosiaStage(tile: EclosiaTile?, modifier: Modifier = Modifier.fillMaxSize()) {
    val paint = eclosiaPalette()
    Box(modifier.background(paint.paper)) {
        EclosiaStageBackdrop(Modifier.fillMaxSize())
        tile?.hero?.let {
            AsyncImage(it, null, Modifier.fillMaxSize(),
                contentScale = if (tile.game) ContentScale.Crop else ContentScale.Fit)
        }
        if (tile?.logo != null) {
            AsyncImage(tile.logo, tile.title,
                Modifier.align(Alignment.Center).fillMaxWidth(com.nendo.argosy.ui.theme.generated.ComponentDefaults.Eclosia.stageTextWidthRatio),
                contentScale = ContentScale.Fit)
        } else {
            Text(tile?.title ?: stringResource(R.string.eclosia_brand), color = paint.ink,
                modifier = Modifier.align(Alignment.Center).padding(Dimens.spacingLg),
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
