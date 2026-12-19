package ha.homenative.app.di

import android.content.Context
import ha.homenative.core.data.AndroidSsidProvider
import ha.homenative.core.data.DataStoreConnectionSettingsStore
import ha.homenative.core.data.DataStoreFavoriteStore
import ha.homenative.core.data.DataStoreOAuth2TokenStore
import ha.homenative.core.data.DataStoreSessionStore
import ha.homenative.core.data.DataStoreThemeModeStore
import ha.homenative.core.data.DefaultConnectionSettingsRepository
import ha.homenative.core.data.DefaultHomeAssistantRepository
import ha.homenative.core.data.DefaultOAuth2Repository
import ha.homenative.core.data.DefaultThemeRepository
import ha.homenative.core.data.TokenCipher
import ha.homenative.core.data.favoriteDataStore
import ha.homenative.core.data.sessionDataStore
import ha.homenative.core.data.settingsDataStore
import ha.homenative.core.domain.ConnectionSettingsRepository
import ha.homenative.core.domain.ConnectionSettingsStore
import ha.homenative.core.domain.FavoriteStore
import ha.homenative.core.domain.HaRealtimeGateway
import ha.homenative.core.domain.HomeAssistantRepository
import ha.homenative.core.domain.OAuth2Client
import ha.homenative.core.domain.OAuth2Repository
import ha.homenative.core.domain.OAuth2TokenStore
import ha.homenative.core.domain.OnboardingRepository
import ha.homenative.core.domain.SessionStore
import ha.homenative.core.domain.SsidProvider
import ha.homenative.core.domain.ThemeModeStore
import ha.homenative.core.domain.ThemeRepository
import ha.homenative.core.network.HaSocketFactory
import ha.homenative.core.network.HaWebSocketClient
import ha.homenative.core.network.KtorHaSocketFactory
import ha.homenative.core.network.KtorOAuth2Client
import ha.homenative.feature.home.HomeViewModel
import ha.homenative.feature.onboarding.OnboardingViewModel
import ha.homenative.feature.settings.SettingsViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val appModule =
    module {
        single {
            HttpClient(OkHttp) {
                install(WebSockets)
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
            }
        }
        single { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
        single<HaSocketFactory> { KtorHaSocketFactory(get()) }
        single<HaRealtimeGateway> { HaWebSocketClient(get(), get()) }
        single { TokenCipher() }
        single(named("session")) { get<Context>().sessionDataStore }
        single(named("favorites")) { get<Context>().favoriteDataStore }
        single(named("settings")) { get<Context>().settingsDataStore }
        single<SessionStore> { DataStoreSessionStore(get(named("session")), get()) }
        single<FavoriteStore> { DataStoreFavoriteStore(get(named("favorites"))) }
        single<ThemeModeStore> { DataStoreThemeModeStore(get(named("settings"))) }
        single<ThemeRepository> { DefaultThemeRepository(get(), get(), get()) }
        single<SsidProvider> { AndroidSsidProvider(get()) }
        single<ConnectionSettingsStore> { DataStoreConnectionSettingsStore(get(named("settings"))) }
        single<ConnectionSettingsRepository> { DefaultConnectionSettingsRepository(get(), get(), get()) }
        single<OAuth2Client> { KtorOAuth2Client(get()) }
        single<OAuth2TokenStore> { DataStoreOAuth2TokenStore(get(named("settings")), get()) }
        single<OAuth2Repository> { DefaultOAuth2Repository(get(), get(), get()) }
        single {
            DefaultHomeAssistantRepository(
                gateway = get(),
                sessionStore = get(),
                favoriteStore = get(),
                scope = get(),
            )
        }
        single<HomeAssistantRepository> { get<DefaultHomeAssistantRepository>() }
        single<OnboardingRepository> { get<DefaultHomeAssistantRepository>() }
        viewModel { OnboardingViewModel(get()) }
        viewModel { HomeViewModel(get()) }
        viewModel { SettingsViewModel(get(), get(), get()) }
    }
