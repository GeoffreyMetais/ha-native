package ha.homenative.core.network

import ha.homenative.core.model.OAuth2Config
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64

class KtorOAuth2ClientTest {
    private val config =
        OAuth2Config(
            baseUrl = "https://ha.example.com",
            clientId = "ha-native-client",
            redirectUri = "ha-native://oauth",
        )

    @Test
    fun `authorization uses random state and S256 PKCE`() =
        runTest {
            val client = KtorOAuth2Client(HttpClient(MockEngine { respond("") }))

            val first = client.authorization(config)
            val second = client.authorization(config)
            val url = Url(first.url)
            val expectedChallenge =
                Base64.getUrlEncoder().withoutPadding().encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(first.codeVerifier.toByteArray()),
                )

            assertNotEquals(first.state, second.state)
            assertNotEquals(first.codeVerifier, second.codeVerifier)
            assertEquals("/auth/authorize", url.encodedPath)
            assertEquals("code", url.parameters["response_type"])
            assertEquals(config.clientId, url.parameters["client_id"])
            assertEquals(config.redirectUri, url.parameters["redirect_uri"])
            assertEquals(first.state, url.parameters["state"])
            assertEquals("S256", url.parameters["code_challenge_method"])
            assertEquals(expectedChallenge, url.parameters["code_challenge"])
            assertNotEquals(first.codeVerifier, url.parameters["code_challenge"])
        }

    @Test
    fun `exchange code posts authorization code and verifier`() =
        runTest {
            var body = ""
            val engine =
                MockEngine { request ->
                    body = request.body.toByteArray().decodeToString()
                    assertEquals(HttpMethod.Post, request.method)
                    assertEquals("/auth/token", request.url.encodedPath)
                    respond(
                        content = """{"access_token":"access","refresh_token":"refresh","expires_in":3600}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client = KtorOAuth2Client(jsonClient(engine))
            val authorization = client.authorization(config)

            val tokens = client.exchangeCode(config, authorization, "code123")

            assertEquals("access", tokens.accessToken)
            assertEquals("refresh", tokens.refreshToken)
            assertEquals(3600L, tokens.expiresIn)
            assertTrue(body.contains("grant_type=authorization_code"))
            assertTrue(body.contains("code=code123"))
            assertTrue(body.contains("code_verifier=${authorization.codeVerifier}"))
            assertTrue(body.contains("redirect_uri=ha-native%3A%2F%2Foauth"))
        }

    @Test
    fun `refresh posts refresh token grant`() =
        runTest {
            var body = ""
            val engine =
                MockEngine { request ->
                    body = request.body.toByteArray().decodeToString()
                    respond(
                        content = """{"access_token":"new-access","refresh_token":"new-refresh"}""",
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val client = KtorOAuth2Client(jsonClient(engine))

            val tokens = client.refresh(config, "refresh123")

            assertEquals("new-access", tokens.accessToken)
            assertEquals("new-refresh", tokens.refreshToken)
            assertTrue(body.contains("grant_type=refresh_token"))
            assertTrue(body.contains("refresh_token=refresh123"))
        }

    private fun jsonClient(engine: MockEngine) =
        HttpClient(engine) {
            install(ContentNegotiation) {
                json()
            }
        }
}
