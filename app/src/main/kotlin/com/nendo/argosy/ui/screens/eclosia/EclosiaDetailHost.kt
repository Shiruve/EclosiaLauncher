package com.nendo.argosy.ui.screens.eclosia

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nendo.argosy.ui.ArgosyViewModel
import com.nendo.argosy.ui.components.FooterHost
import com.nendo.argosy.ui.components.FooterHostController
import com.nendo.argosy.ui.components.LocalFooterHost
import com.nendo.argosy.ui.input.GamepadEvent
import com.nendo.argosy.ui.input.InputDispatcher
import com.nendo.argosy.ui.input.LocalGamepadInputHandler
import com.nendo.argosy.ui.input.LocalInputDispatcher
import com.nendo.argosy.ui.input.LocalModalPresence
import com.nendo.argosy.ui.navigation.NavGraph
import com.nendo.argosy.ui.navigation.Screen

@Composable
fun EclosiaDetailHost(gameId: Long) {
    val manager = com.nendo.argosy.DualScreenManagerHolder.instance ?: return
    val viewModel: ArgosyViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val dispatcher = remember { InputDispatcher(viewModel.hapticManager, viewModel.soundManager) }
    val footer = remember { FooterHostController() }
    val entry by navController.currentBackStackEntryAsState()
    val closeOrBack: () -> Unit = {
        if (!navController.popBackStack()) manager.closeEclosiaDetail()
    }
    LaunchedEffect(entry) { dispatcher.setCurrentRoute(entry?.destination?.route) }
    LaunchedEffect(gameId) {
        if (navController.currentBackStackEntry?.arguments?.getLong("gameId") != gameId) {
            navController.navigate(Screen.GameDetail.createRoute(gameId)) {
                popUpTo(navController.graph.id) { inclusive = false }
            }
        }
    }
    DisposableEffect(dispatcher, navController) {
        val routeInput: (com.nendo.argosy.ui.input.GamepadInput) -> Unit = { input ->
            val result = dispatcher.dispatch(input)
            if (!result.handled && input.event == GamepadEvent.Back) closeOrBack()
        }
        manager.eclosiaDetailInput = routeInput
        onDispose {
            if (manager.eclosiaDetailInput === routeInput) manager.eclosiaDetailInput = null
        }
    }
    BackHandler {
        val result = dispatcher.dispatch(com.nendo.argosy.ui.input.GamepadInput(GamepadEvent.Back))
        if (!result.handled) closeOrBack()
    }
    CompositionLocalProvider(
        com.nendo.argosy.ui.input.LocalABIconsSwapped provides uiState.abIconsSwapped,
        com.nendo.argosy.ui.input.LocalXYIconsSwapped provides uiState.xyIconsSwapped,
        com.nendo.argosy.ui.input.LocalSwapStartSelect provides uiState.swapStartSelect,
        LocalInputDispatcher provides dispatcher,
        LocalModalPresence provides dispatcher,
        LocalGamepadInputHandler provides viewModel.gamepadInputHandler,
        LocalFooterHost provides footer
    ) {
        Box(Modifier.fillMaxSize()) {
            NavGraph(
                navController = navController,
                startDestination = Screen.GameDetail.createRoute(gameId),
                onDrawerToggle = {},
                argosyViewModel = viewModel,
                onRootBack = { manager.closeEclosiaDetail() },
                isPresentationSurface = true
            )
            FooterHost(footer, Modifier.align(Alignment.BottomCenter))
        }
    }
}
