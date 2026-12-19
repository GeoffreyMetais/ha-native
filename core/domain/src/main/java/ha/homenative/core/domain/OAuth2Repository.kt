package ha.homenative.core.domain

import ha.homenative.core.model.OAuth2Authorization
import ha.homenative.core.model.OAuth2Config
import ha.homenative.core.model.OAuth2Tokens

interface OAuth2Client {
    suspend fun authorization(config: OAuth2Config): OAuth2Authorization

    suspend fun exchangeCode(
        config: OAuth2Config,
        authorization: OAuth2Authorization,
        code: String,
    ): OAuth2Tokens

    suspend fun refresh(
        config: OAuth2Config,
        refreshToken: String,
    ): OAuth2Tokens
}

interface OAuth2TokenStore {
    suspend fun save(tokens: OAuth2Tokens)

    suspend fun refreshToken(): String?

    suspend fun clear()
}

interface OAuth2Repository {
    suspend fun start(config: OAuth2Config): OAuth2Authorization

    suspend fun complete(
        config: OAuth2Config,
        authorization: OAuth2Authorization,
        code: String,
        callbackState: String,
    )

    suspend fun refresh(config: OAuth2Config)
}
