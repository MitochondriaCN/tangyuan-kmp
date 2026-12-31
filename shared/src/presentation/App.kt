package ink.qingshuige.tangyuan.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Hash
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.User
import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.network.BindPlatformTokenStorageContext
import ink.qingshuige.tangyuan.core.session.SessionStore
import ink.qingshuige.tangyuan.data.dto.PostResponse
import ink.qingshuige.tangyuan.di.appModule
import ink.qingshuige.tangyuan.presentation.component.ImageLightboxDialog
import ink.qingshuige.tangyuan.presentation.page.auth.AuthDialog
import ink.qingshuige.tangyuan.presentation.page.category.CategoryPage
import ink.qingshuige.tangyuan.presentation.page.category.CategoryViewModel
import ink.qingshuige.tangyuan.presentation.page.composer.PostComposerDialog
import ink.qingshuige.tangyuan.presentation.page.feed.FeedPage
import ink.qingshuige.tangyuan.presentation.page.feed.FeedViewModel
import ink.qingshuige.tangyuan.presentation.page.me.MePage
import ink.qingshuige.tangyuan.presentation.page.me.MeViewModel
import ink.qingshuige.tangyuan.presentation.page.notification.NotificationPage
import ink.qingshuige.tangyuan.presentation.page.notification.NotificationViewModel
import ink.qingshuige.tangyuan.presentation.page.post.PostDetailDialog
import ink.qingshuige.tangyuan.presentation.page.search.SearchPage
import ink.qingshuige.tangyuan.presentation.page.search.SearchViewModel
import ink.qingshuige.tangyuan.presentation.page.user.UserProfileDialog
import ink.qingshuige.tangyuan.presentation.theme.TangyuanTheme
import io.ktor.client.HttpClient
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.koinConfiguration

private data class ActivePostDetail(
    val postId: Long,
    val initialPost: PostResponse? = null,
)

@Composable
@Preview
@DevelopmentEntryPoint
fun App() {
    BindPlatformTokenStorageContext()

    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { HttpClient() }))
            }
            .crossfade(true)
            .build()
    }

    KoinApplication(
        configuration = koinConfiguration { modules(appModule) }
    ) {
        AppContent()
    }
}

@Composable
private fun AppContent(
    sessionStore: SessionStore = koinInject(),
    baseUrlProvider: ApiBaseUrlProvider = koinInject(),
) {
    val session by sessionStore.state.collectAsStateWithLifecycle()
    val feedViewModel: FeedViewModel = koinViewModel()
    val categoryViewModel: CategoryViewModel = koinViewModel()
    val searchViewModel: SearchViewModel = koinViewModel()
    val notificationViewModel: NotificationViewModel = koinViewModel()
    val meViewModel: MeViewModel = koinViewModel()

    var currentDestination by rememberSaveable { mutableStateOf(TangyuanDestination.FEED) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var authInitialRegister by remember { mutableStateOf(false) }
    var composerInitialCategoryId by remember { mutableStateOf<Long?>(null) }
    var showComposer by remember { mutableStateOf(false) }
    var activePost by remember { mutableStateOf<ActivePostDetail?>(null) }
    var activeUserId by remember { mutableStateOf<Long?>(null) }
    var lightboxImageGuid by remember { mutableStateOf<String?>(null) }

    fun openAuth(register: Boolean = false) {
        authInitialRegister = register
        showAuthDialog = true
    }

    fun requestCompose(categoryId: Long? = null) {
        if (!session.isAuthenticated) {
            openAuth(register = false)
            return
        }
        composerInitialCategoryId = categoryId
        showComposer = true
    }

    TangyuanTheme {
        if (!session.isReady) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            NavigationSuiteScaffold(
                navigationSuiteItems = {
                    TangyuanDestination.entries.forEach { dest ->
                        item(
                            selected = dest == currentDestination,
                            onClick = { currentDestination = dest },
                            icon = {
                                if (dest == TangyuanDestination.NOTIFICATIONS && session.unreadNotificationCount > 0L) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                val badgeText = if (session.unreadNotificationCount > 99L) {
                                                    "99+"
                                                } else {
                                                    session.unreadNotificationCount.toString()
                                                }
                                                Text(badgeText)
                                            }
                                        }
                                    ) {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                } else {
                                    Icon(dest.icon, contentDescription = dest.label)
                                }
                            },
                            label = { Text(dest.label) },
                        )
                    }
                }
            ) {
                when (currentDestination) {
                    TangyuanDestination.FEED -> FeedPage(
                        viewModel = feedViewModel,
                        onOpenPost = { activePost = ActivePostDetail(it.id, it) },
                        onOpenUser = { activeUserId = it },
                        onOpenCategory = { categoryId ->
                            categoryViewModel.selectCategoryById(categoryId)
                            currentDestination = TangyuanDestination.CATEGORIES
                        },
                        onOpenImage = { lightboxImageGuid = it },
                        onComposePost = { requestCompose(null) },
                    )

                    TangyuanDestination.CATEGORIES -> CategoryPage(
                        viewModel = categoryViewModel,
                        session = session,
                        onOpenPost = { activePost = ActivePostDetail(it.id, it) },
                        onOpenUser = { activeUserId = it },
                        onOpenImage = { lightboxImageGuid = it },
                        onComposeInCategory = { categoryId -> requestCompose(categoryId) },
                    )

                    TangyuanDestination.SEARCH -> SearchPage(
                        viewModel = searchViewModel,
                        onOpenPost = { activePost = ActivePostDetail(it.id, it) },
                        onOpenPostById = { postId -> activePost = ActivePostDetail(postId, null) },
                        onOpenUser = { activeUserId = it },
                        onOpenCategory = { categoryId ->
                            categoryViewModel.selectCategoryById(categoryId)
                            currentDestination = TangyuanDestination.CATEGORIES
                        },
                        onOpenImage = { lightboxImageGuid = it },
                    )

                    TangyuanDestination.NOTIFICATIONS -> NotificationPage(
                        viewModel = notificationViewModel,
                        session = session,
                        onRequireAuth = { openAuth(register = false) },
                        onOpenPostById = { postId -> activePost = ActivePostDetail(postId, null) },
                        onOpenUser = { activeUserId = it },
                    )

                    TangyuanDestination.ME -> MePage(
                        viewModel = meViewModel,
                        session = session,
                        onRequireAuth = { register -> openAuth(register) },
                        onOpenPost = { activePost = ActivePostDetail(it.id, it) },
                        onOpenUser = { activeUserId = it },
                        onOpenImage = { lightboxImageGuid = it },
                    )
                }
            }

            if (showAuthDialog) {
                AuthDialog(
                    initialRegister = authInitialRegister,
                    onDismiss = { showAuthDialog = false },
                    onAuthenticated = { showAuthDialog = false },
                )
            }

            if (showComposer) {
                PostComposerDialog(
                    canPublishNotice = session.canModerate,
                    initialCategoryId = composerInitialCategoryId,
                    onDismiss = { showComposer = false },
                    onPublished = { created ->
                        showComposer = false
                        feedViewModel.onPostCreated(created)
                        categoryViewModel.onPostCreated(created)
                        meViewModel.onPostCreated(created)
                    },
                )
            }

            activePost?.let { target ->
                PostDetailDialog(
                    postId = target.postId,
                    initialPost = target.initialPost,
                    session = session,
                    onDismiss = { activePost = null },
                    onRequireAuth = { openAuth(register = false) },
                    onOpenUser = { uid -> activeUserId = uid },
                    onOpenImage = { guid -> lightboxImageGuid = guid },
                    onPostDeleted = { deletedId ->
                        activePost = null
                        feedViewModel.onPostDeleted(deletedId)
                        categoryViewModel.onPostDeleted(deletedId)
                        meViewModel.onPostDeleted(deletedId)
                    },
                )
            }

            activeUserId?.let { uid ->
                UserProfileDialog(
                    userId = uid,
                    session = session,
                    onDismiss = { activeUserId = null },
                    onRequireAuth = { openAuth(register = false) },
                    onOpenPost = { post ->
                        activeUserId = null
                        activePost = ActivePostDetail(post.id, post)
                    },
                    onOpenUser = { nextUid -> activeUserId = nextUid },
                    onOpenImage = { guid -> lightboxImageGuid = guid },
                )
            }

            lightboxImageGuid?.let { guid ->
                ImageLightboxDialog(
                    imageUrl = baseUrlProvider.buildImageUrl(guid),
                    onDismiss = { lightboxImageGuid = null },
                )
            }
        }
    }
}

enum class TangyuanDestination(
    val label: String,
    val icon: ImageVector,
) {
    FEED("广场", Lucide.Flame),
    CATEGORIES("领域", Lucide.Hash),
    SEARCH("搜索", Lucide.Search),
    NOTIFICATIONS("通知", Lucide.Bell),
    ME("我的", Lucide.User),
}
