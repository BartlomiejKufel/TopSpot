package pl.pum.topspot.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pl.pum.topspot.AppContainer
import pl.pum.topspot.ui.auth.AuthViewModel
import pl.pum.topspot.ui.auth.LoginScreen
import pl.pum.topspot.ui.auth.RegisterScreen
import pl.pum.topspot.ui.components.TopSpotPrimaryButton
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
                PlaceholderScreen(
                    title = "Mapa",
                    subtitle = "Zalogowany użytkownik ID: $userId"
                )
            }
            composable(TopSpotRoutes.SPOTS_LIST) {
                PlaceholderScreen(
                    title = "Twoje trasy"
                )
            }
            composable(TopSpotRoutes.PROFILE) {
                PlaceholderScreen(
                    title = "Profil",
                    actionLabel = "Wyloguj się",
                    onAction = { container.authRepository.logout() }
                )
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (subtitle != null) {
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = StoneGray)
        }
        if (actionLabel != null && onAction != null) {
            TopSpotPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}
