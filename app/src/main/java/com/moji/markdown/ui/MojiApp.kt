package com.moji.markdown.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.moji.markdown.MojiApplication
import com.moji.markdown.ui.adaptive.LocalWindowLayout
import com.moji.markdown.ui.adaptive.WindowLayout
import com.moji.markdown.ui.adaptive.windowLayoutFor
import com.moji.markdown.ui.components.EmptyDetailPane
import com.moji.markdown.ui.components.MojiNavigationRail
import com.moji.markdown.ui.editor.EditorScreen
import com.moji.markdown.ui.library.FavoritesScreen
import com.moji.markdown.ui.library.LibraryScreen
import com.moji.markdown.ui.reader.ReaderScreen
import com.moji.markdown.ui.search.SearchScreen
import com.moji.markdown.ui.settings.SettingsScreen
import com.moji.markdown.ui.theme.MojiTheme
import com.moji.markdown.widget.WidgetIntents

@Composable
fun MojiApp(
    application: MojiApplication,
    widgetIntent: Intent?,
    onWidgetIntentHandled: () -> Unit,
) {
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.factory(application.container.repository, application.container.settings),
    )
    val themeMode by mainViewModel.themeMode.collectAsState()
    MojiTheme(themeMode) {
        BoxWithConstraints {
            val layout = windowLayoutFor(maxWidth)
            CompositionLocalProvider(LocalWindowLayout provides layout) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MojiNavigation(
                        application = application,
                        mainViewModel = mainViewModel,
                        layout = layout,
                        widgetIntent = widgetIntent,
                        onWidgetIntentHandled = onWidgetIntentHandled,
                    )
                }
            }
        }
    }
}

@Composable
private fun MojiNavigation(
    application: MojiApplication,
    mainViewModel: MainViewModel,
    layout: WindowLayout,
    widgetIntent: Intent?,
    onWidgetIntentHandled: () -> Unit,
) {
    val singleNav = rememberNavController()
    if (layout.usesTwoPane) {
        TwoPaneNavigation(application, mainViewModel, widgetIntent, onWidgetIntentHandled)
    } else if (layout.usesNavigationRail) {
        // 中等宽屏：左侧导航栏 + 单页面
        val entry by singleNav.currentBackStackEntryAsState()
        Row(Modifier.fillMaxSize()) {
            MojiNavigationRail(
                current = entry?.destination?.route.asRootTab(),
                onNavigate = { navigateRoot(singleNav, it) },
            )
            VerticalDivider()
            SinglePaneNavHost(
                navController = singleNav,
                application = application,
                mainViewModel = mainViewModel,
                modifier = Modifier.weight(1f),
            )
        }
        WidgetIntentEffect(
            mainViewModel = mainViewModel,
            widgetIntent = widgetIntent,
            onOpenEditor = { singleNav.navigate("editor/$it") },
            onOpenReader = { singleNav.navigate("reader/$it") },
            onLibrary = { navigateRoot(singleNav, "library") },
            onHandled = onWidgetIntentHandled,
        )
    } else {
        SinglePaneNavHost(
            navController = singleNav,
            application = application,
            mainViewModel = mainViewModel,
        )
        WidgetIntentEffect(
            mainViewModel = mainViewModel,
            widgetIntent = widgetIntent,
            onOpenEditor = { singleNav.navigate("editor/$it") },
            onOpenReader = { singleNav.navigate("reader/$it") },
            onLibrary = { navigateRoot(singleNav, "library") },
            onHandled = onWidgetIntentHandled,
        )
    }
}

/** 宽屏双栏：左侧文档列表 / 右侧阅读与编辑，各自持有独立返回栈。 */
@Composable
private fun TwoPaneNavigation(
    application: MojiApplication,
    mainViewModel: MainViewModel,
    widgetIntent: Intent?,
    onWidgetIntentHandled: () -> Unit,
) {
    val repository = application.container.repository
    val listNav = rememberNavController()
    val detailNav = rememberNavController()

    fun openDetail(route: String) {
        detailNav.navigate(route) {
            popUpTo("detail_empty") { inclusive = false }
            launchSingleTop = true
        }
    }

    val listEntry by listNav.currentBackStackEntryAsState()
    val detailEntry by detailNav.currentBackStackEntryAsState()
    val railSelection = when {
        detailEntry?.destination?.route?.startsWith("settings") == true -> "settings"
        listEntry?.destination?.route?.startsWith("favorites") == true -> "favorites"
        else -> "library"
    }

    Row(Modifier.fillMaxSize()) {
        MojiNavigationRail(
            current = railSelection,
            onNavigate = { tab ->
                when (tab) {
                    "settings", "search" -> openDetail(tab)
                    else -> listNav.navigate(tab) {
                        popUpTo("library") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            },
        )
        VerticalDivider()

        NavHost(
            navController = listNav,
            startDestination = "library",
            modifier = Modifier.weight(0.4f),
        ) {
            libraryRoute(
                mainViewModel = mainViewModel,
                onNavigate = { route -> if (route == "search") openDetail("search") },
                onOpenDocument = { openDetail("reader/$it") },
                onEditDocument = { openDetail("editor/$it") },
            )
            favoritesRoute(
                mainViewModel = mainViewModel,
                onNavigate = { route -> if (route == "settings") openDetail("settings") },
                onOpenDocument = { openDetail("reader/$it") },
            )
            readerRoute(
                navController = listNav,
                repository = repository,
                mainViewModel = mainViewModel,
                onEdit = { openDetail("editor/$it") },
            )
            editorRoute(
                navController = listNav,
                repository = repository,
                onPreview = { id -> openDetail("reader/$id") },
            )
        }

        VerticalDivider()

        NavHost(
            navController = detailNav,
            startDestination = "detail_empty",
            modifier = Modifier.weight(0.6f),
        ) {
            composable("detail_empty") {
                EmptyDetailPane(
                    onCreate = {
                        mainViewModel.createDocument(
                            onCreated = { openDetail("editor/$it") },
                            onError = {},
                        )
                    },
                    onSearch = { openDetail("search") },
                )
            }
            searchRoute(
                navController = detailNav,
                repository = repository,
                onOpenDocument = { openDetail("reader/$it") },
            )
            settingsRoute(mainViewModel = mainViewModel, onNavigate = { openDetail("settings") })
            readerRoute(
                navController = detailNav,
                repository = repository,
                mainViewModel = mainViewModel,
                onEdit = { detailNav.navigate("editor/$it") },
            )
            editorRoute(
                navController = detailNav,
                repository = repository,
                onPreview = { id ->
                    if (!detailNav.popBackStack("reader/$id", false)) {
                        detailNav.popBackStack()
                        openDetail("reader/$id")
                    }
                },
            )
        }
    }

    // 双栏时返回键先退出详情栈
    BackHandler(enabled = detailEntry != null && detailNav.previousBackStackEntry != null) {
        detailNav.popBackStack()
    }

    WidgetIntentEffect(
        mainViewModel = mainViewModel,
        widgetIntent = widgetIntent,
        onOpenEditor = { openDetail("editor/$it") },
        onOpenReader = { openDetail("reader/$it") },
        onLibrary = {
            listNav.popBackStack("library", false)
            detailNav.popBackStack("detail_empty", false)
        },
        onHandled = onWidgetIntentHandled,
    )
}

@Composable
private fun SinglePaneNavHost(
    navController: NavHostController,
    application: MojiApplication,
    mainViewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val repository = application.container.repository
    NavHost(
        navController = navController,
        startDestination = "library",
        modifier = modifier,
    ) {
        libraryRoute(
            mainViewModel = mainViewModel,
            onNavigate = { route ->
                if (route == "search") navController.navigate("search") else navigateRoot(navController, route)
            },
            onOpenDocument = { navController.navigate("reader/$it") },
            onEditDocument = { navController.navigate("editor/$it") },
        )
        favoritesRoute(
            mainViewModel = mainViewModel,
            onNavigate = { navigateRoot(navController, it) },
            onOpenDocument = { navController.navigate("reader/$it") },
        )
        settingsRoute(
            mainViewModel = mainViewModel,
            onNavigate = { navigateRoot(navController, it) },
        )
        searchRoute(
            navController = navController,
            repository = repository,
            onOpenDocument = { navController.navigate("reader/$it") },
        )
        readerRoute(
            navController = navController,
            repository = repository,
            mainViewModel = mainViewModel,
            onEdit = { navController.navigate("editor/$it") },
        )
        editorRoute(
            navController = navController,
            repository = repository,
            onPreview = { id ->
                if (!navController.popBackStack("reader/$id", false)) {
                    navController.popBackStack()
                    navController.navigate("reader/$id")
                }
            },
        )
    }
}

@Composable
private fun WidgetIntentEffect(
    mainViewModel: MainViewModel,
    widgetIntent: Intent?,
    onOpenEditor: (Long) -> Unit,
    onOpenReader: (Long) -> Unit,
    onLibrary: () -> Unit,
    onHandled: () -> Unit,
) {
    LaunchedEffect(widgetIntent) {
        if (widgetIntent == null) return@LaunchedEffect
        when (widgetIntent.getStringExtra(WidgetIntents.EXTRA_ACTION)) {
            WidgetIntents.ACTION_NEW -> mainViewModel.createDocument(
                onCreated = { id ->
                    onOpenEditor(id)
                    onHandled()
                },
                onError = { onHandled() },
            )
            WidgetIntents.ACTION_EDIT -> {
                val id = widgetIntent.getLongExtra(WidgetIntents.EXTRA_DOCUMENT_ID, 0L)
                if (id > 0) onOpenEditor(id)
                onHandled()
            }
            WidgetIntents.ACTION_READ -> {
                val id = widgetIntent.getLongExtra(WidgetIntents.EXTRA_DOCUMENT_ID, 0L)
                if (id > 0) onOpenReader(id)
                onHandled()
            }
            WidgetIntents.ACTION_LIBRARY -> {
                onLibrary()
                onHandled()
            }
            else -> onHandled()
        }
    }
}

// ------- 路由定义 -------

private fun NavGraphBuilder.libraryRoute(
    mainViewModel: MainViewModel,
    onNavigate: (String) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onEditDocument: (Long) -> Unit,
) = composable("library") {
    LibraryScreen(
        viewModel = mainViewModel,
        onNavigate = onNavigate,
        onOpenDocument = onOpenDocument,
        onEditDocument = onEditDocument,
    )
}

private fun NavGraphBuilder.favoritesRoute(
    mainViewModel: MainViewModel,
    onNavigate: (String) -> Unit,
    onOpenDocument: (Long) -> Unit,
) = composable("favorites") {
    FavoritesScreen(
        viewModel = mainViewModel,
        onNavigate = onNavigate,
        onOpenDocument = onOpenDocument,
    )
}

private fun NavGraphBuilder.settingsRoute(
    mainViewModel: MainViewModel,
    onNavigate: (String) -> Unit,
) = composable("settings") {
    SettingsScreen(mainViewModel, onNavigate)
}

private fun NavGraphBuilder.searchRoute(
    navController: NavHostController,
    repository: com.moji.markdown.data.DocumentRepository,
    onOpenDocument: (Long) -> Unit,
) = composable("search") {
    SearchScreen(
        repository = repository,
        onBack = { navController.popBackStack() },
        onOpenDocument = onOpenDocument,
    )
}

private fun NavGraphBuilder.readerRoute(
    navController: NavHostController,
    repository: com.moji.markdown.data.DocumentRepository,
    mainViewModel: MainViewModel,
    onEdit: (Long) -> Unit,
) = composable("reader/{documentId}") { entry ->
    val id = entry.arguments?.getString("documentId")?.toLongOrNull() ?: return@composable
    ReaderScreen(
        documentId = id,
        repository = repository,
        mainViewModel = mainViewModel,
        onBack = { navController.popBackStack() },
        onEdit = { onEdit(id) },
    )
}

private fun NavGraphBuilder.editorRoute(
    navController: NavHostController,
    repository: com.moji.markdown.data.DocumentRepository,
    onPreview: (Long) -> Unit,
) = composable("editor/{documentId}") { entry ->
    val id = entry.arguments?.getString("documentId")?.toLongOrNull() ?: return@composable
    EditorScreen(
        documentId = id,
        repository = repository,
        onBack = { navController.popBackStack() },
        onPreview = { onPreview(id) },
    )
}

private fun String?.asRootTab(): String = when {
    this?.startsWith("favorites") == true -> "favorites"
    this?.startsWith("settings") == true -> "settings"
    else -> "library"
}

private fun navigateRoot(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo("library") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
