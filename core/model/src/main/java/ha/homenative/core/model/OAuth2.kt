package ha.homenative.core.model

data class OAuth2Config(
    val baseUrl: String,
    val clientId: String,
    val redirectUri: String,
    val scope: String? = null,
)

data class OAuth2Authorization(
    val url: String,
    val state: String,
    val codeVerifier: String,
)

data class OAuth2Tokens(
    val accessToken: String,
    val refreshToken: String?,
    val expiresIn: Long? = null,
)
