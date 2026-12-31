package ink.qingshuige.tangyuan.di

import ink.qingshuige.tangyuan.core.session.SessionStore
import ink.qingshuige.tangyuan.getPlatform
import ink.qingshuige.tangyuan.presentation.page.category.CategoryViewModel
import ink.qingshuige.tangyuan.presentation.page.feed.FeedViewModel
import ink.qingshuige.tangyuan.presentation.page.me.MeViewModel
import ink.qingshuige.tangyuan.presentation.page.notification.NotificationViewModel
import ink.qingshuige.tangyuan.presentation.page.search.SearchViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    includes(networkModule)
    single { getPlatform() }
    single {
        SessionStore(
            authApi = get(),
            userApi = get(),
            notificationApi = get(),
            tokenProvider = get(),
        )
    }
    viewModelOf(::FeedViewModel)
    viewModelOf(::CategoryViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::NotificationViewModel)
    viewModelOf(::MeViewModel)
}
