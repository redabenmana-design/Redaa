package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.ThemeMode
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.OrderRadarTheme
import com.example.ui.theme.RadarTheme

const val ROUTE_RADAR = "radar"
const val ROUTE_RULES = "rules"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"

private data class NavDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val destinations =
  listOf(
    NavDestination(ROUTE_RADAR, R.string.nav_radar, Icons.Rounded.Radar, Icons.Outlined.Radar),
    NavDestination(ROUTE_RULES, R.string.nav_rules, Icons.Rounded.Tune, Icons.Outlined.Tune),
    NavDestination(ROUTE_HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
    NavDestination(ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
  )

@Composable
fun OrderRadarApp(viewModel: OrderRadarViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  val haptics = LocalHapticFeedback.current
  val currentBackStack by navController.currentBackStackEntryAsState()
  val currentRoute = currentBackStack?.destination?.route ?: ROUTE_RADAR

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is RadarEvent.Message -> snackbarHostState.showSnackbar(event.text)
        RadarEvent.HapticConfirm -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        RadarEvent.HapticReject -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
    }
  }

  val navigateTo: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  OrderRadarTheme(darkTheme = uiState.settings.themeMode == ThemeMode.DARK) {
    val colors = RadarTheme.colors

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!useNavRail) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surfaceContainer,
              tonalElevation = 0.dp,
            ) {
              destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = stringResource(dest.labelRes)
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTo(dest.route) },
                  modifier = Modifier.testTag("nav_${dest.route}"),
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = colors.accept,
                      selectedTextColor = colors.accept,
                      indicatorColor = colors.acceptContainer,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useNavRail) {
            NavigationRail(
              containerColor = MaterialTheme.colorScheme.surfaceContainer,
              modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets(0)),
            ) {
              Spacer(modifier = Modifier.weight(1f))
              destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = stringResource(dest.labelRes)
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTo(dest.route) },
                  modifier = Modifier.testTag("nav_rail_${dest.route}"),
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                )
              }
              Spacer(modifier = Modifier.weight(1f))
            }
          }

          NavHost(
            navController = navController,
            startDestination = ROUTE_RADAR,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            composable(ROUTE_RADAR) {
              RadarScreen(
                uiState = uiState,
                onToggleEngine = viewModel::toggleEngineArmed,
                onSimulateOffer = viewModel::simulateNextOffer,
                onToggleAutoFeed = viewModel::toggleAutoFeed,
                onOpenParseSheet = { viewModel.openParseSheet() },
                onCloseParseSheet = viewModel::closeParseSheet,
                onUpdateParseDraft = viewModel::updateParseDraft,
                onSubmitParseDraft = { viewModel.submitPastedText() },
                onAcceptOffer = viewModel::acceptCurrentOffer,
                onSkipOffer = viewModel::skipCurrentOffer,
                onCancelAutoCountdown = viewModel::cancelCountdown,
                onNavigateToRules = { navigateTo(ROUTE_RULES) },
                onNavigateToHistory = { navigateTo(ROUTE_HISTORY) },
              )
            }
            composable(ROUTE_RULES) {
              RulesScreen(
                uiState = uiState,
                onSelectProfile = viewModel::selectProfile,
                onSaveProfile = viewModel::saveProfile,
                onDeleteProfile = viewModel::deleteProfile,
              )
            }
            composable(ROUTE_HISTORY) {
              HistoryScreen(
                uiState = uiState,
                onFilterChange = viewModel::updateHistoryFilter,
                onSearchChange = viewModel::updateHistorySearch,
                onDeleteOrder = viewModel::deleteOrder,
              )
            }
            composable(ROUTE_SETTINGS) {
              SettingsScreen(
                uiState = uiState,
                onCurrencyChange = viewModel::setCurrency,
                onHapticsChange = viewModel::setHapticsEnabled,
                onThemeModeChange = viewModel::setThemeMode,
                onClearHistory = viewModel::clearHistory,
                onResetDefaults = viewModel::resetDefaultProfiles,
              )
            }
          }
        }
      }
    }
  }
}
