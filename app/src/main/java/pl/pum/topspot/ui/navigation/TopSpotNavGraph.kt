package pl.pum.topspot.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.pum.topspot.AppContainer
import pl.pum.topspot.ui.auth.AuthViewModel
import pl.pum.topspot.ui.auth.LoginScreen
import pl.pum.topspot.ui.auth.RegisterScreen
import pl.pum.topspot.ui.list.SpotListScreen
import pl.pum.topspot.ui.list.SpotListViewModel
import pl.pum.topspot.ui.map.MapScreen
import pl.pum.topspot.ui.map.MapViewModel
import pl.pum.topspot.ui.profile.ProfileScreen
import pl.pum.topspot.ui.profile.ProfileViewModel
import pl.pum.topspot.ui.qr.QrScannerScreen
import pl.pum.topspot.ui.qr.QrScannerViewModel
import pl.pum.topspot.ui.spots.SpotDetailScreen
import pl.pum.topspot.ui.spots.SpotDetailViewModel
import pl.pum.topspot.ui.spots.SpotFormScreen
import pl.pum.topspot.ui.spots.SpotFormViewModel
import pl.pum.topspot.ui.theme.CardWhite
import pl.pum.topspot.ui.theme.ChalkBackground
import pl.pum.topspot.ui.theme.LimestoneBorder
import pl.pum.topspot.ui.theme.PineContainer
import pl.pum.topspot.ui.theme.PineGreen
import pl.pum.topspot.ui.theme.StoneGray

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(TopSpotRoutes.MAP, "Mapa", Icons.Outlined.Map),
    BottomNavItem(TopSpotRoutes.SPOTS_LIST, "Trasy", Icons.Outlined.FormatListBulleted),
    BottomNavItem(TopSpotRoutes.PROFILE, "Profil", Icons.Outlined.Person)
)

@Composable
fun TopSpotNavGraph(container: AppContainer) {
    val currentUserId by container.authRepository.currentUserId.collectAsState()

    if (currentUserId == null) {
        AuthNavHost(container = container)
    } else {
        MainNavHost(
            container = container,
            userId = currentUserId!!
        )
    }
}

@Composable
private fun AuthNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(container.authRepository)
    )
    val loginState by authViewModel.loginState.collectAsState()
    val registerState by authViewModel.registerState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = TopSpotRoutes.LOGIN
    ) {
        composable(TopSpotRoutes.LOGIN) {
            LoginScreen(
                state = loginState,
                onUsernameChange = authViewModel::onLoginUsernameChange,
                onPasswordChange = authViewModel::onLoginPasswordChange,
                onRememberMeChange = authViewModel::onRememberMeChange,
                onLoginClick = authViewModel::submitLogin,
                onNavigateToRegister = {
                    authViewModel.clearLoginError()
                    navController.navigate(TopSpotRoutes.REGISTER) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(TopSpotRoutes.REGISTER) {
            RegisterScreen(
                state = registerState,
                onUsernameChange = authViewModel::onRegisterUsernameChange,
                onPasswordChange = authViewModel::onRegisterPasswordChange,
                onConfirmPasswordChange = authViewModel::onRegisterConfirmPasswordChange,
                onScaleChange = authViewModel::onRegisterScaleChange,
                onRegisterClick = authViewModel::submitRegister,
                onNavigateToLogin = {
                    authViewModel.clearRegisterError()
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun MainNavHost(
    container: AppContainer,
    userId: Long
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in TopSpotRoutes.bottomBarRoutes

    Scaffold(
        containerColor = ChalkBackground,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(color = LimestoneBorder)
                    NavigationBar(
                        containerColor = CardWhite,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PineGreen,
                                    selectedTextColor = PineGreen,
                                    indicatorColor = PineContainer,
                                    unselectedIconColor = StoneGray,
                                    unselectedTextColor = StoneGray
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopSpotRoutes.MAP,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopSpotRoutes.MAP) {
                val mapViewModel: MapViewModel = viewModel(
                    factory = MapViewModel.Factory(
                        userId = userId,
                        authRepository = container.authRepository,
                        spotRepository = container.spotRepository,
                        sessionManager = container.sessionManager
                    )
                )
                val mapState by mapViewModel.uiState.collectAsState()
                MapScreen(
                    state = mapState,
                    initialViewport = mapViewModel.loadInitialViewport(),
                    onSaveViewport = mapViewModel::saveViewport,
                    onSpotClick = { spotId ->
                        navController.navigate(TopSpotRoutes.spotDetail(spotId))
                    },
                    onAddSpotAt = { lat, lng ->
                        navController.navigate(TopSpotRoutes.spotFormNew(lat, lng))
                    },
                    onQrScannerClick = {
                        navController.navigate(TopSpotRoutes.QR_SCANNER)
                    }
                )
            }
            composable(TopSpotRoutes.SPOTS_LIST) {
                val listViewModel: SpotListViewModel = viewModel(
                    factory = SpotListViewModel.Factory(
                        userId = userId,
                        authRepository = container.authRepository,
                        spotRepository = container.spotRepository,
                        photoStorage = container.photoStorage
                    )
                )
                val listState by listViewModel.uiState.collectAsState()
                SpotListScreen(
                    state = listState,
                    photoStorage = listViewModel.photoStorage,
                    onSelectAll = listViewModel::selectAllFilter,
                    onToggleFavorites = listViewModel::toggleFavoritesOnly,
                    onToggleTopped = listViewModel::toggleToppedOnly,
                    onToggleCategory = listViewModel::toggleCategory,
                    onGradeRangeChange = listViewModel::onGradeRangeChange,
                    onSpotClick = { spotId ->
                        navController.navigate(TopSpotRoutes.spotDetail(spotId))
                    },
                    onFavoriteClick = listViewModel::toggleFavorite
                )
            }
            composable(TopSpotRoutes.PROFILE) {
                val profileViewModel: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.Factory(
                        userId = userId,
                        authRepository = container.authRepository,
                        spotRepository = container.spotRepository,
                        backupManager = container.backupManager
                    )
                )
                val profileState by profileViewModel.uiState.collectAsState()
                ProfileScreen(
                    state = profileState,
                    onScaleSelected = profileViewModel::onScaleSelected,
                    onOpenChangePassword = profileViewModel::openChangePasswordDialog,
                    onDismissChangePassword = profileViewModel::dismissChangePasswordDialog,
                    onCurrentPasswordChange = profileViewModel::onCurrentPasswordChange,
                    onNewPasswordChange = profileViewModel::onNewPasswordChange,
                    onConfirmPasswordChange = profileViewModel::onConfirmPasswordChange,
                    onSubmitChangePassword = profileViewModel::submitChangePassword,
                    onExportBackup = profileViewModel::exportBackup,
                    onImportBackup = profileViewModel::importBackup,
                    onConsumeStatusMessage = profileViewModel::consumeStatusMessage,
                    onLogoutClick = profileViewModel::logout
                )
            }
            composable(
                route = TopSpotRoutes.SPOT_DETAIL,
                arguments = listOf(navArgument("spotId") { type = NavType.LongType })
            ) { entry ->
                val spotId = entry.arguments?.getLong("spotId") ?: -1L
                val detailViewModel: SpotDetailViewModel = viewModel(
                    key = "spot_detail_$spotId",
                    factory = SpotDetailViewModel.Factory(
                        userId = userId,
                        spotId = spotId,
                        authRepository = container.authRepository,
                        spotRepository = container.spotRepository,
                        photoStorage = container.photoStorage
                    )
                )
                val detailState by detailViewModel.uiState.collectAsState()
                SpotDetailScreen(
                    state = detailState,
                    photoStorage = detailViewModel.photoStorage,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { navController.navigate(TopSpotRoutes.spotFormEdit(spotId)) },
                    onDeleteConfirm = {
                        detailViewModel.deleteSpot {
                            navController.popBackStack()
                        }
                    },
                    onFavoriteClick = detailViewModel::toggleFavorite,
                    onIncrementAttempts = detailViewModel::incrementAttempts,
                    onDecrementAttempts = detailViewModel::decrementAttempts,
                    onIncrementTops = detailViewModel::incrementTops,
                    onDecrementTops = detailViewModel::decrementTops,
                    onShareQrClick = {}
                )
            }
            composable(
                route = TopSpotRoutes.SPOT_FORM,
                arguments = listOf(
                    navArgument("spotId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("lat") {
                        type = NavType.StringType
                        defaultValue = "0.0"
                    },
                    navArgument("lng") {
                        type = NavType.StringType
                        defaultValue = "0.0"
                    }
                )
            ) { entry ->
                val spotId = entry.arguments?.getLong("spotId") ?: -1L
                val lat = entry.arguments?.getString("lat")?.toDoubleOrNull() ?: 0.0
                val lng = entry.arguments?.getString("lng")?.toDoubleOrNull() ?: 0.0
                val formViewModel: SpotFormViewModel = viewModel(
                    key = "spot_form_${spotId}_${lat}_${lng}",
                    factory = SpotFormViewModel.Factory(
                        userId = userId,
                        spotIdArg = spotId,
                        initialLat = lat,
                        initialLng = lng,
                        authRepository = container.authRepository,
                        spotRepository = container.spotRepository,
                        photoStorage = container.photoStorage
                    )
                )
                val formState by formViewModel.uiState.collectAsState()
                SpotFormScreen(
                    state = formState,
                    photoStorage = formViewModel.photoStorage,
                    onNameChange = formViewModel::onNameChange,
                    onCategoryChange = formViewModel::onCategoryChange,
                    onGradeSelected = formViewModel::onGradeSelected,
                    onNotesChange = formViewModel::onNotesChange,
                    onAddPhotos = formViewModel::addPhotoUris,
                    onRemovePhotoAt = formViewModel::removePhotoAt,
                    onSaveClick = {
                        formViewModel.saveSpot { savedId ->
                            if (spotId > 0L) {
                                navController.popBackStack()
                            } else {
                                navController.navigate(TopSpotRoutes.spotDetail(savedId)) {
                                    popUpTo(TopSpotRoutes.MAP)
                                }
                            }
                        }
                    },
                    onCloseClick = { navController.popBackStack() }
                )
            }
            composable(TopSpotRoutes.QR_SCANNER) {
                val context = LocalContext.current
                val qrViewModel: QrScannerViewModel = viewModel(
                    factory = QrScannerViewModel.Factory(
                        userId = userId,
                        spotRepository = container.spotRepository
                    )
                )
                val qrState by qrViewModel.uiState.collectAsState()
                QrScannerScreen(
                    state = qrState,
                    onCodeScanned = { rawText ->
                        qrViewModel.onCodeScanned(rawText) { importedId ->
                            Toast.makeText(
                                context,
                                "Zaimportowano punkt (bez zdjęć).",
                                Toast.LENGTH_SHORT
                            ).show()
                            navController.navigate(TopSpotRoutes.spotDetail(importedId)) {
                                popUpTo(TopSpotRoutes.MAP)
                            }
                        }
                    },
                    onClearError = qrViewModel::clearError,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}
