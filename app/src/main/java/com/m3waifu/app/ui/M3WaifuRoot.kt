package com.m3waifu.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.m3waifu.app.data.AppContainer
import com.m3waifu.app.data.SessionListItem
import com.m3waifu.app.ui.auth.AuthScreen
import com.m3waifu.app.ui.chat.ChatScreen
import com.m3waifu.app.ui.chats.ChatsScreen
import com.m3waifu.app.ui.create.CreateRobotScreen
import com.m3waifu.app.ui.home.HomeScreen
import com.m3waifu.app.ui.profile.ProfileScreen
import com.m3waifu.app.ui.profile.SettingsScreen
import com.m3waifu.app.ui.profile.UserProfileScreen
import com.m3waifu.app.ui.robot.RobotDetailScreen
import com.m3waifu.app.ui.search.SearchScreen
import com.m3waifu.app.ui.theme.M3WaifuTheme

@Composable
fun M3WaifuRoot(container: AppContainer) {
    val appVm: AppViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AppViewModel(container.repo, container.store) }
        },
    )
    val loggedIn by appVm.loggedIn.collectAsStateWithLifecycle()
    val profile by appVm.profile.collectAsStateWithLifecycle()
    val contentLang by appVm.contentLang.collectAsStateWithLifecycle()
    val darkMode by appVm.darkMode.collectAsStateWithLifecycle()
    val dynamicColor by appVm.dynamicColor.collectAsStateWithLifecycle()
    val currentUserId = profile?.user_id ?: 0L
    val darkTheme = when (darkMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    M3WaifuTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (!loggedIn) {
                AuthScreen(appVm)
            } else {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "main") {
                    composable("main") {
                        MainScaffold(
                            appVm = appVm,
                            contentLang = contentLang,
                            onOpenRobot = { robotId -> navController.navigate("robot/$robotId") },
                            onCreateRobot = { navController.navigate("create") },
                            onOpenProfile = { userId ->
                                if (userId > 0L) navController.navigate("user/$userId")
                            },
                            onOpenChat = { session ->
                                navController.navigate("chat/${session.id}/${session.chat_id}")
                            },
                        )
                    }
                    composable(
                        route = "user/{userId}",
                        arguments = listOf(navArgument("userId") { type = NavType.LongType }),
                    ) { entry ->
                        val userId = entry.arguments?.getLong("userId") ?: 0L
                        UserProfileScreen(
                            userId = userId,
                            currentUserId = currentUserId,
                            appVm = appVm,
                            onBack = { navController.popBackStack() },
                            onOpenRobot = { robotId ->
                                if (robotId > 0L) navController.navigate("robot/$robotId")
                            },
                            onOpenProfile = { otherId ->
                                if (otherId > 0L && otherId != userId) {
                                    navController.navigate("user/$otherId")
                                }
                            },
                        )
                    }
                    composable(
                        route = "robot/{robotId}",
                        arguments = listOf(navArgument("robotId") { type = NavType.LongType }),
                    ) { entry ->
                        val robotId = entry.arguments?.getLong("robotId") ?: 0L
                        RobotDetailScreen(
                            robotId = robotId,
                            currentUserId = currentUserId,
                            onBack = { navController.popBackStack() },
                            onOpenChat = { sessionId, chatId ->
                                navController.navigate("chat/$sessionId/$chatId")
                            },
                            onEdit = { navController.navigate("create?robotId=$robotId&clone=false") },
                            onClone = { navController.navigate("create?robotId=$robotId&clone=true") },
                            onOpenProfile = { userId ->
                                if (userId > 0L) navController.navigate("user/$userId")
                            },
                            onDeleted = {
                                // When the card was opened from a chat, leave that chat too:
                                // the character no longer exists.
                                val prevRoute = navController.previousBackStackEntry?.destination?.route
                                if (prevRoute != null && prevRoute.startsWith("chat/")) {
                                    navController.popBackStack("main", false)
                                } else {
                                    navController.popBackStack()
                                }
                            },
                        )
                    }
                    composable(
                        route = "create?robotId={robotId}&clone={clone}",
                        arguments = listOf(
                            navArgument("robotId") { type = NavType.LongType; defaultValue = 0L },
                            navArgument("clone") { type = NavType.BoolType; defaultValue = false },
                        ),
                    ) { entry ->
                        val robotId = entry.arguments?.getLong("robotId") ?: 0L
                        val clone = entry.arguments?.getBoolean("clone") ?: false
                        CreateRobotScreen(
                            robotId = robotId,
                            clone = clone,
                            onBack = { navController.popBackStack() },
                            onSaved = { savedId ->
                                if (savedId > 0L) {
                                    // Replace the editor with the saved robot's page.
                                    navController.navigate("robot/$savedId") {
                                        popUpTo("create?robotId={robotId}&clone={clone}") { inclusive = true }
                                    }
                                } else {
                                    navController.popBackStack()
                                }
                            },
                        )
                    }
                    composable(
                        route = "chat/{sessionId}/{chatId}",
                        arguments = listOf(
                            navArgument("sessionId") { type = NavType.LongType },
                            navArgument("chatId") { type = NavType.StringType },
                        ),
                    ) { entry ->
                        val sessionId = entry.arguments?.getLong("sessionId") ?: 0L
                        val chatId = entry.arguments?.getString("chatId").orEmpty()
                        ChatScreen(
                            sessionId = sessionId,
                            chatId = chatId,
                            onBack = { navController.popBackStack() },
                            onOpenRobot = { robotId -> navController.navigate("robot/$robotId") },
                        )
                    }
                }
            }
        }
    }
}

private data class TabSpec(
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
)

@Composable
private fun MainScaffold(
    appVm: AppViewModel,
    contentLang: String?,
    onOpenRobot: (Long) -> Unit,
    onCreateRobot: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onOpenChat: (SessionListItem) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        TabSpec("Главная", Icons.Rounded.Home, Icons.Outlined.Home),
        TabSpec("Поиск", Icons.Rounded.Search, Icons.Outlined.Search),
        TabSpec("Чаты", Icons.Rounded.Forum, Icons.Outlined.Forum),
        TabSpec("Профиль", Icons.Rounded.Person, Icons.Outlined.Person),
        TabSpec("Настройки", Icons.Rounded.Settings, Icons.Outlined.Settings),
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, spec ->
                    val selected = tab == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { tab = index },
                        icon = {
                            Icon(
                                imageVector = if (selected) spec.selectedIcon else spec.icon,
                                contentDescription = spec.label,
                            )
                        },
                        label = { Text(spec.label) },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (tab) {
                0 -> HomeScreen(contentLang = contentLang, onRobotClick = onOpenRobot)
                1 -> SearchScreen(onRobotClick = onOpenRobot)
                2 -> ChatsScreen(
                    onOpenChat = onOpenChat,
                    onExplore = { tab = 0 },
                )

                3 -> ProfileScreen(
                    appVm = appVm,
                    onOpenRobot = onOpenRobot,
                    onCreateRobot = onCreateRobot,
                    onOpenProfile = onOpenProfile,
                )

                else -> SettingsScreen(appVm = appVm)
            }
        }
    }
}
