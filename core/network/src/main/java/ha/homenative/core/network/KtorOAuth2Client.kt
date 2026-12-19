package ha.homenative.core.network

import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.domain.OAuth2Client
import ha.homenative.core.model.OAuth2Authorization
import ha.homenative.core.model.OAuth2Config
import ha.homenative.core.model.OAuth2Tokens
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.submitForm
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

class KtorOAuth2Client(
    private val client: HttpClient,
    private val random: SecureRandom = SecureRandom(),
) : OAuth2Client {
    override suspend fun authorization(config: OAuth2Config): OAuth2Authorization {
        val state = randomToken()
        val verifier = randomToken()
        val challenge =
            Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()),
            )
        val url =
            URLBuilder(HaEndpoint.httpUrl(config.baseUrl, "auth/authorize")).apply {
                parameters.append("response_type", "code")
                parameters.append("client_id", config.clientId)
                parameters.append("redirect_uri", config.redirectUri)
                parameters.append("state", state)
                parameters.append("code_challenge", challenge)
                parameters.append("code_challenge_method", "S256")
                config.scope?.let { parameters.append("scope", it) }
            }.build().toString()
        return OAuth2Authorization(url, state, verifier)
    }

    override suspend fun exchangeCode(
        config: OAuth2Config,
        authorization: OAuth2Authorization,
        code: String,
    ): OAuth2Tokens =
        tokenRequest(
            config,
            Parameters.build {
                append("grant_type", "authorization_code")
                append("code", code)
                append("client_id", config.clientId)
                append("redirect_uri", config.redirectUri)
                append("code_verifier", authorization.codeVerifier)
            },
        )

    override suspend fun refresh(
        config: OAuth2Config,
        refreshToken: String,
    ): OAuth2Tokens =
        tokenRequest(
            config,
            Parameters.build {
                append("grant_type", "refresh_token")
                append("refresh_token", refreshToken)
                append("client_id", config.clientId)
            },
        )

    private suspend fun tokenRequest(
        config: OAuth2Config,
        parameters: Parameters,
    ): OAuth2Tokens {
        val response =
            client.submitForm(
                url = HaEndpoint.httpUrl(config.baseUrl, "auth/token"),
                formParameters = parameters,
            )
        if (!response.status.isSuccess()) {
            val error =
                if (response.status == HttpStatusCode.Unauthorized ||
                    response.status == HttpStatusCode.BadRequest
                ) {
                    ConnectionError.Authentication
                } else {
                    ConnectionError.Http
                }
            throw HomeAssistantException(error, "OAuth2 token endpoint returned ${response.status}")
        }
        return response.body<OAuth2TokenResponse>().let {
            OAuth2Tokens(it.accessToken, it.refreshToken, it.expiresIn)
        }
    }

    private fun randomToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}

@Serializable
private data class OAuth2TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
)
