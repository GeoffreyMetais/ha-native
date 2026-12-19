package ha.homenative.core.domain

import ha.homenative.core.model.ConnectionCredentials

interface OnboardingRepository {
    suspend fun onboard(credentials: ConnectionCredentials)
}
