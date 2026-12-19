package ha.homenative.core.data

import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.domain.OAuth2Client
import ha.homenative.core.domain.OAuth2TokenStore
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.ConnectionState
import ha.homenative.core.model.OAuth2Authorization
import ha.homenative.core.model.OAuth2Config
import ha.homenative.core.model.OAuth2Tokens
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DefaultOAuth2RepositoryTest {
    private val config = OAuth2Config("https://ha.example.com", "client", "ha-native://oauth")
    private val authorization = OAuth2Authorization("https://authorize", "expected", "verifier")

    @Test
    fun `complete exchanges code stores tokens and connects`() =
        runTest {
            val client = FakeOAuth2Client()
            val tokenStore = FakeOAuth2TokenStore()
            val gateway = FakeGateway()
            val sessions = FakeSessionStore()
            val homeRepository =
                DefaultHomeAssistantRepository(
                    gateway,
                    sessions,
                    FakeFavoriteStore(),
                    backgroundScope,
                )
            val repository = DefaultOAuth2Repository(client, tokenStore, homeRepository)

            assertEquals(authorization, repository.start(config))
            repository.complete(config, authorization, "code", "expected")

            assertEquals("access", tokenStore.tokens?.accessToken)
            assertEquals(
                ConnectionCredentials(config.baseUrl, "access"),
                sessions.credentials.first(),
            )
            assertEquals(ConnectionState.Authenticated, gateway.connectionState.value)
        }

    @Test
    fun `callback state mismatch is rejected before token exchange`() =
        runTest {
            val client = FakeOAuth2Client()
            val tokenStore = FakeOAuth2TokenStore()
            val gateway = FakeGateway()
            val homeRepository =
                DefaultHomeAssistantRepository(
                    gateway,
                    FakeSessionStore(),
                    FakeFavoriteStore(),
                    backgroundScope,
                )
            val repository = DefaultOAuth2Repository(client, tokenStore, homeRepository)

            val error =
                try {
                    repository.complete(config, authorization, "code", "wrong")
                    null
                } catch (error: HomeAssistantException) {
                    error
                }

            assertEquals(ConnectionError.Authentication, error?.error)
            assertNull(tokenStore.tokens)
            assertEquals(0, client.exchangeCount)
            assertEquals(0, gateway.stateRequests)
        }

    @Test
    fun `refresh uses stored refresh token`() =
        runTest {
            val client = FakeOAuth2Client()
            val tokenStore =
                FakeOAuth2TokenStore().apply {
                    tokens = OAuth2Tokens("old", "refresh", null)
                }
            val gateway = FakeGateway()
            val sessions = FakeSessionStore()
            val homeRepository =
                DefaultHomeAssistantRepository(
                    gateway,
                    sessions,
                    FakeFavoriteStore(),
                    backgroundScope,
                )
            val repository = DefaultOAuth2Repository(client, tokenStore, homeRepository)

            repository.refresh(config)

            assertEquals("refresh", client.refreshedWith)
            assertEquals("new-access", tokenStore.tokens?.accessToken)
            assertEquals(
                ConnectionCredentials(config.baseUrl, "new-access"),
                sessions.credentials.first(),
            )
        }
}

private class FakeOAuth2Client : OAuth2Client {
    val authorization = OAuth2Authorization("https://authorize", "expected", "verifier")
    var exchangeCount = 0
    var refreshedWith: String? = null

    override suspend fun authorization(config: OAuth2Config): OAuth2Authorization = authorization

    override suspend fun exchangeCode(
        config: OAuth2Config,
        authorization: OAuth2Authorization,
        code: String,
    ): OAuth2Tokens {
        exchangeCount += 1
        return OAuth2Tokens("access", "refresh", 3_600)
    }

    override suspend fun refresh(
        config: OAuth2Config,
        refreshToken: String,
    ): OAuth2Tokens {
        refreshedWith = refreshToken
        return OAuth2Tokens("new-access", "new-refresh", 3_600)
    }
}

private class FakeOAuth2TokenStore : OAuth2TokenStore {
    var tokens: OAuth2Tokens? = null

    override suspend fun save(tokens: OAuth2Tokens) {
        this.tokens = tokens
    }

    override suspend fun refreshToken(): String? = tokens?.refreshToken

    override suspend fun clear() {
        tokens = null
    }
}
