package ha.homenative.core.data

import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.domain.HomeAssistantRepository
import ha.homenative.core.domain.OAuth2Client
import ha.homenative.core.domain.OAuth2Repository
import ha.homenative.core.domain.OAuth2TokenStore
import ha.homenative.core.model.ConnectionCredentials
import ha.homenative.core.model.OAuth2Authorization
import ha.homenative.core.model.OAuth2Config
import ha.homenative.core.model.OAuth2Tokens

class DefaultOAuth2Repository(
    private val client: OAuth2Client,
    private val tokenStore: OAuth2TokenStore,
    private val homeRepository: HomeAssistantRepository,
) : OAuth2Repository {
    override suspend fun start(config: OAuth2Config): OAuth2Authorization = client.authorization(config)

    override suspend fun complete(
        config: OAuth2Config,
        authorization: OAuth2Authorization,
        code: String,
        callbackState: String,
    ) {
        if (authorization.state != callbackState) {
            throw HomeAssistantException(ConnectionError.Authentication, "OAuth2 state mismatch")
        }
        val tokens = client.exchangeCode(config, authorization, code)
        connect(config, tokens)
    }

    override suspend fun refresh(config: OAuth2Config) {
        val refreshToken =
            tokenStore.refreshToken()
                ?: throw HomeAssistantException(ConnectionError.Authentication, "Missing OAuth2 refresh token")
        val tokens = client.refresh(config, refreshToken)
        connect(config, tokens)
    }

    private suspend fun connect(
        config: OAuth2Config,
        tokens: OAuth2Tokens,
    ) {
        homeRepository.connect(ConnectionCredentials(config.baseUrl, tokens.accessToken))
        tokenStore.save(tokens)
    }
}
