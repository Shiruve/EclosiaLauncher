package com.nendo.argosy.ui.screens.eclosia

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    val lavender: androidx.compose.ui.graphics.Color,
    val onPrimary: androidx.compose.ui.graphics.Color
)

@Composable
private fun eclosiaPalette(): EclosiaPalette {
    val scheme = MaterialTheme.colorScheme
    return EclosiaPalette(scheme.primary, scheme.background, scheme.onSurface,
        scheme.surface, scheme.outlineVariant, scheme.onSurfaceVariant,
        scheme.surfaceVariant, scheme.onPrimary)
}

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
    val rows = DimensionTokens.Layout.eclosiaRows
    val openTile: (Int) -> Unit = { index ->
        viewModel.select(index)
        state.tiles.getOrNull(index)?.let { if (it.packageName != null) viewModel.launchApp(it.packageName) else if (it.game) onGameSelect(it.id) else viewModel.openPlatform(it.id) }
    }
    val openDock: (Int) -> Unit = { index ->
        when (index) { 0, 1, 2, 3 -> viewModel.showSection(index); 4 -> onDownloads(); 5 -> onSearch(); 6 -> onSettings() }
    }
    val currentOpenTile by rememberUpdatedState(openTile)
    val currentOpenDock by rememberUpdatedState(openDock)
    val handler = remember(viewModel, onDrawerToggle) {
        object : InputHandler {
            override fun onLeft(): InputResult { if (viewModel.dock.value != null) viewModel.focusDock(-1) else viewModel.moveColumn(-1, rows); return InputResult.HANDLED }
            override fun onRight(): InputResult { if (viewModel.dock.value != null) viewModel.focusDock(1) else viewModel.moveColumn(1, rows); return InputResult.HANDLED }
            override fun onUp(): InputResult { if (viewModel.dock.value != null) viewModel.leaveDock() else if (viewModel.focus.value.mod(rows) > 0) viewModel.move(-1); return InputResult.HANDLED }
            override fun onDown(): InputResult {
                if (viewModel.focus.value.mod(rows) == rows - 1 || viewModel.focus.value + 1 >= viewModel.state.value.tiles.size) viewModel.focusDock()
                else viewModel.move(1)
                return InputResult.HANDLED
            }
            override fun onConfirm(): InputResult {
                viewModel.dock.value?.let { currentOpenDock(it) } ?: currentOpenTile(viewModel.focus.value)
                return InputResult.HANDLED
            }
            override fun onBack(): InputResult = if (viewModel.back()) InputResult.HANDLED else InputResult.UNHANDLED
            override fun onMenu(): InputResult { onDrawerToggle(); return InputResult.HANDLED }
            override fun onNextSection(): InputResult { viewModel.showSection(browserSection(viewModel.state.value.section, 1)); return InputResult.HANDLED }
            override fun onPrevSection(): InputResult { viewModel.showSection(browserSection(viewModel.state.value.section, -1)); return InputResult.HANDLED }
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
    EclosiaBrowserContent(state, focus, dock, openTile, openDock,
        onBack = { viewModel.back() }, onHome = { viewModel.showSection(0) })
}

@Composable
internal fun EclosiaBrowserContent(
    state: EclosiaBrowserState, focus: Int, dock: Int?,
    openTile: (Int) -> Unit, openDock: (Int) -> Unit,
    onBack: () -> Unit, onHome: () -> Unit
) {
    val paint = eclosiaPalette()
    val selected = state.tiles.getOrNull(focus)
    val rows = DimensionTokens.Layout.eclosiaRows
    val grid = rememberLazyGridState()
    LaunchedEffect(focus, state.tiles.size) { if (state.tiles.isNotEmpty()) grid.animateScrollToItem(focus.coerceAtMost(state.tiles.lastIndex)) }
    BoxWithConstraints(Modifier.fillMaxSize().background(paint.paper)) {
        EclosiaDots(Modifier.fillMaxSize())
        val compact = maxHeight < DimensionTokens.Layout.eclosiaCompactHeight.dp.scaled()
        Column(Modifier.fillMaxSize().padding(if (compact) Dimens.spacingSm else Dimens.spacingMd), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Surface(shape = RoundedCornerShape(Dimens.radiusPill), color = paint.purple,
                    modifier = Modifier.clickableNoFocus { onHome() }) {
                    Row(Modifier.padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.eclosia_tulip), null, Modifier.size(Dimens.iconSm), tint = paint.onPrimary)
                        Spacer(Modifier.width(Dimens.spacingSm))
                        Text(stringResource(R.string.eclosia_brand), color = paint.onPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Text(stringResource(R.string.eclosia_shoulder_hint), color = paint.muted, style = MaterialTheme.typography.labelSmall)
            }
            if (!compact && !presentationTakesSlotsState()) {
                EclosiaStage(selected, Modifier.fillMaxWidth().height(DimensionTokens.Layout.eclosiaStage.dp.scaled()).padding(vertical = Dimens.spacingSm))
            }
            val gridSpacing = if (compact) Dimens.spacingSm else Dimens.spacingMd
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
                        modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(Dimens.spacingSm),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing), verticalArrangement = Arrangement.spacedBy(gridSpacing)) {
                        itemsIndexed(state.tiles, key = { _, tile -> tile.id }) { index, tile ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier
                                .width(((maxHeight - Dimens.spacingSm * 2 - gridSpacing * (rows - 1)) / rows).coerceAtLeast(Dimens.iconSm))
                                .fillMaxHeight().clickableNoFocus { openTile(index) }) {
                                Box(Modifier.weight(1f).aspectRatio(1f)
                                    .shadow(if (focus == index && dock == null) Dimens.spacingSm else Dimens.spacingXs, RoundedCornerShape(Dimens.radiusXl))
                                    .clip(RoundedCornerShape(Dimens.radiusXl)).background(paint.white)
                                    .then(if (focus == index && dock == null) Modifier.border(DimensionTokens.Layout.eclosiaFocusBorder.dp.scaled(), paint.purple, RoundedCornerShape(Dimens.radiusXl)) else Modifier)
                                    .padding(Dimens.spacingXs), contentAlignment = Alignment.Center) {
                                    if (tile.icon == null && tile.iconPackageName != null) AsyncImage(com.nendo.argosy.ui.coil.AppIconData(tile.iconPackageName), tile.title, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                                    else if (tile.icon != null) AsyncImage(tile.icon, tile.title, Modifier.fillMaxSize().clip(RoundedCornerShape(Dimens.radiusLg)), contentScale = if (tile.game) ContentScale.Crop else ContentScale.Fit)
                                    else Icon(if (tile.game) Icons.Rounded.SportsEsports else Icons.Rounded.Folder, null, Modifier.size(Dimens.iconXl), tint = paint.purple)
                                    if (tile.game && (tile.installed || tile.remote)) Icon(if (tile.installed) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                                        stringResource(if (tile.installed) R.string.eclosia_installed else R.string.eclosia_cloud),
                                        Modifier.align(Alignment.BottomEnd).background(paint.white, RoundedCornerShape(Dimens.radiusPill)).padding(Dimens.spacingXs).size(Dimens.iconSm), tint = paint.purple)
                                }
                                Text(tile.title, color = paint.ink, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = Dimens.spacingXs))
                            }
                        }
                    }
                }
            }
            Surface(shape = RoundedCornerShape(Dimens.radiusPill), color = paint.white, shadowElevation = Dimens.spacingXs,
                modifier = Modifier.padding(top = Dimens.spacingSm).widthIn(max = DimensionTokens.Layout.eclosiaDock.dp.scaled() * EclosiaBrowserViewModel.DOCK_COUNT + Dimens.spacingXs * (EclosiaBrowserViewModel.DOCK_COUNT + 1)).fillMaxWidth()) {
                Row(Modifier.padding(Dimens.spacingXs), horizontalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                    val icons = listOf(Icons.Rounded.Folder, Icons.Rounded.SportsEsports, Icons.Rounded.Favorite, Icons.Rounded.Apps, Icons.Rounded.Download, Icons.Rounded.Search, Icons.Rounded.Settings)
                    val labels = listOf(R.string.eclosia_platforms, R.string.eclosia_all, R.string.eclosia_favorites, R.string.library_apps_title, R.string.eclosia_downloads, R.string.eclosia_search, R.string.eclosia_settings)
                    icons.forEachIndexed { index, icon ->
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(Dimens.radiusPill))
                            .background(if (dock == index || (dock == null && state.section == index && state.platformTitle == null)) paint.lavender else paint.white)
                            .then(if (dock == index) Modifier.border(DimensionTokens.Layout.eclosiaFocusBorder.dp.scaled(), paint.purple, RoundedCornerShape(Dimens.radiusPill)) else Modifier)
                            .clickableNoFocus { openDock(index) }, contentAlignment = Alignment.Center) {
                            Icon(icon, stringResource(labels[index]), Modifier.size(Dimens.iconMd), tint = paint.purple)
                        }
                    }
                }
            }
        }
    }
}

private fun sectionLabel(section: Int) = when (section) { 1 -> R.string.eclosia_all; 2 -> R.string.eclosia_favorites; 3 -> R.string.library_apps_title; else -> R.string.eclosia_platforms }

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
    Box(modifier.clip(RoundedCornerShape(Dimens.radiusPanel)).background(paint.lavender)) {
        EclosiaDots(Modifier.fillMaxSize())
        tile?.hero?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = if (tile.game) ContentScale.Crop else ContentScale.Fit, alignment = Alignment.CenterEnd) }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(paint.paper, androidx.compose.ui.graphics.Color.Transparent))))
        Column(Modifier.align(Alignment.CenterStart).padding(Dimens.spacingLg).fillMaxWidth(com.nendo.argosy.ui.theme.generated.ComponentDefaults.Eclosia.stageTextWidthRatio)) {
            Text(stringResource(R.string.eclosia_library), style = MaterialTheme.typography.labelSmall, color = paint.purple)
            if (tile?.logo != null) AsyncImage(tile.logo, tile.title, Modifier.fillMaxWidth().weight(1f, fill = false), contentScale = ContentScale.Fit)
            else Text(tile?.title ?: stringResource(R.string.eclosia_brand), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = paint.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (tile?.game == true) stringResource(if (tile.installed) R.string.eclosia_installed else if (tile.remote) R.string.eclosia_cloud else R.string.eclosia_not_installed)
                else stringResource(R.string.eclosia_stage_hint), style = MaterialTheme.typography.bodySmall, color = paint.ink)
        }
    }
}
