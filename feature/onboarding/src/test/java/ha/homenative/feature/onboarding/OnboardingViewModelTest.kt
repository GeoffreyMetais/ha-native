package ha.homenative.feature.onboarding

import ha.homenative.core.domain.ConnectionError
import ha.homenative.core.domain.HomeAssistantException
import ha.homenative.core.domain.OnboardingRepository
import ha.homenative.core.model.ConnectionCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    @Test
    fun `successful connection trims credentials and updates state`() =
        viewModelTest {
            val repository = FakeOnboardingRepository()
            val viewModel = OnboardingViewModel(repository)
            viewModel.onUrlChange("  http://ha.local:8123  ")
            viewModel.onTokenChange("  secret  ")

            viewModel.testConnection()
            runCurrent()

            assertEquals(ConnectionCredentials("http://ha.local:8123", "secret"), repository.credentials)
            assertTrue(viewModel.state.value.success)
            assertFalse(viewModel.state.value.isTesting)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `DNS failure is exposed clearly`() =
        viewModelTest {
            val repository =
                FakeOnboardingRepository().apply {
                    error = HomeAssistantException(ConnectionError.Dns, "Unknown host")
                }
            val viewModel = OnboardingViewModel(repository)
            viewModel.onUrlChange("http://unknown.local")
            viewModel.onTokenChange("token")

            viewModel.testConnection()
            runCurrent()

            assertEquals(ConnectionError.Dns, viewModel.state.value.error)
            assertFalse(viewModel.state.value.isTesting)
            assertFalse(viewModel.state.value.success)
        }

    @Test
    fun `authentication failure is exposed clearly`() =
        viewModelTest {
            val repository =
                FakeOnboardingRepository().apply {
                    error = HomeAssistantException(ConnectionError.Authentication, "Invalid token")
                }
            val viewModel = OnboardingViewModel(repository)
            viewModel.onUrlChange("http://ha.local")
            viewModel.onTokenChange("bad")

            viewModel.testConnection()
            runCurrent()

            assertEquals(ConnectionError.Authentication, viewModel.state.value.error)
        }

    @Test
    fun `blank input is rejected without network call`() =
        viewModelTest {
            val repository = FakeOnboardingRepository()
            val viewModel = OnboardingViewModel(repository)

            viewModel.testConnection()
            runCurrent()

            assertEquals(ConnectionError.InvalidUrl, viewModel.state.value.error)
            assertNull(repository.credentials)
        }

    private fun viewModelTest(block: suspend TestScope.() -> Unit) =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                block()
            } finally {
                Dispatchers.resetMain()
            }
        }
}

private class FakeOnboardingRepository : OnboardingRepository {
    var credentials: ConnectionCredentials? = null
    var error: HomeAssistantException? = null

    override suspend fun onboard(credentials: ConnectionCredentials) {
        this.credentials = credentials
        error?.let { throw it }
    }
}
