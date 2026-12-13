package com.nendo.argosy.ui.screens.eclosia

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nendo.argosy.R
import com.nendo.argosy.ui.components.ModalBackdrop
import com.nendo.argosy.ui.input.*
import com.nendo.argosy.ui.theme.Dimens
import com.nendo.argosy.ui.theme.generated.ColorTokens
import com.nendo.argosy.ui.theme.generated.DimensionTokens
import com.nendo.argosy.ui.theme.scaled
import com.nendo.argosy.ui.util.clickableNoFocus

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun EclosiaActionsMenu(title: String, tile: EclosiaTile?, labels: List<String>,
    onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    var focus by remember(title, labels) { mutableIntStateOf(0) }
    val select by rememberUpdatedState(onSelect)
    val dismiss by rememberUpdatedState(onDismiss)
    val count by rememberUpdatedState(labels.size)
    val handler = remember(title, labels) {
        object : InputHandler {
            override fun onUp(): InputResult { focus = (focus - 1).mod(count); return InputResult.HANDLED }
            override fun onDown(): InputResult { focus = (focus + 1).mod(count); return InputResult.HANDLED }
            override fun onConfirm(): InputResult { select(focus); return InputResult.HANDLED }
            override fun onBack(): InputResult { dismiss(); return InputResult.HANDLED }
            override fun onMenu(): InputResult { dismiss(); return InputResult.HANDLED }
            override fun onContextMenu(): InputResult { dismiss(); return InputResult.HANDLED }
        }
    }
    ModalPresenceEffect()
    ModalInputEffect(true, handler)
    BackHandler(onBack = onDismiss)
    val colors = ColorTokens.Domain.Eclosia
    ModalBackdrop(colors.background.copy(alpha = com.nendo.argosy.ui.theme.generated.ComponentDefaults.Eclosia.menuScrimOpacity), onDismiss) {
        Column(Modifier.align(if (tile == null) Alignment.CenterStart else Alignment.Center)
            .padding(Dimens.spacingLg).widthIn(max = DimensionTokens.Layout.eclosiaMenuWidth.dp.scaled())
            .fillMaxWidth().clip(RoundedCornerShape(Dimens.radiusPanel))
            .background(colors.surface).clickableNoFocus {}
            .padding(Dimens.spacingLg).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
            if (tile != null) {
                AsyncImage(tile.icon, null, Modifier.size(DimensionTokens.Layout.eclosiaMenuPreview.dp.scaled())
                    .align(Alignment.CenterHorizontally), contentScale = ContentScale.Fit)
            }
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                color = colors.ink, modifier = Modifier.padding(bottom = Dimens.spacingMd))
            labels.forEachIndexed { index, label ->
                val intoView = remember { BringIntoViewRequester() }
                LaunchedEffect(focus == index) { if (focus == index) intoView.bringIntoView() }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(Dimens.radiusMd))
                    .bringIntoViewRequester(intoView)
                    .background(if (focus == index) colors.selectedSurface else colors.surface)
                    .clickableNoFocus { focus = index; onSelect(index) }
                    .padding(Dimens.spacingMd)) {
                    Text(label, color = if (focus == index) colors.focus else colors.ink,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            Text(stringResource(R.string.eclosia_menu_hint), color = colors.muted,
                style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = Dimens.spacingSm))
        }
    }
}
