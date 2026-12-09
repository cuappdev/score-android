package com.cornellappdev.score.auth

import com.cornellappdev.score.model.OnboardingPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class AuthRepository
@Inject
constructor(
    private val authApi: AuthApi,
    private val sessionStorage: SessionStorage,
    private val preferences: OnboardingPreferencesRepository,
) {
    private val mutex = Mutex()
    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState = _authState.asStateFlow()
    private var session: AuthSession? = null
    private var hasRestoredSession = false

    suspend fun restoreSession() {
        var restoredFromStorage = false
        for (attempt in 0 until RESTORE_ATTEMPTS) {
            try {
                mutex.withLock { restoreStoredSession() }
                restoredFromStorage = true
                break
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (attempt < RESTORE_ATTEMPTS - 1) {
                    delay((RESTORE_RETRY_DELAY_MILLIS * (attempt + 1)).milliseconds)
                }
            }
        }

        if (!restoredFromStorage) {
            mutex.withLock { if (!hasRestoredSession) _authState.value = AuthState.SignedOut }
            return
        }

        try {
            getValidAccessToken()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // Network or refresh failures should not prevent a later token request from retrying.
        }
    }

    suspend fun signIn(identity: GoogleIdentity) =
        mutex.withLock {
            require(identity.user.email.endsWith("@cornell.edu", ignoreCase = true))
            var onboardingStage = OnboardingStage.COMPLETE
            val tokens =
                try {
                    authApi.login(identity.firebaseIdToken)
                } catch (_: UserNotFoundException) {
                    val signupTokens = authApi.signup(identity.firebaseIdToken)
                    onboardingStage = OnboardingStage.PROFILE
                    signupTokens
                }
            saveSession(
                AuthSession(identity.user, tokens.accessToken, tokens.refreshToken, onboardingStage)
            )
            hasRestoredSession = true
        }

    suspend fun getValidAccessToken(): String? =
        mutex.withLock {
            restoreStoredSession()
            val current = session ?: return@withLock null
            if (!isTokenExpired(current.accessToken)) return@withLock current.accessToken
            if (isTokenExpired(current.refreshToken)) {
                clearSession()
                return@withLock null
            }
            try {
                val token = authApi.refresh(current.refreshToken)
                saveSession(current.copy(accessToken = token))
                token
            } catch (_: InvalidSessionException) {
                clearSession()
                null
            }
        }

    suspend fun completeOnboardingStep(expectedStage: OnboardingStage) =
        mutex.withLock {
            val current = checkNotNull(session)
            check(current.onboardingStage == expectedStage)
            val nextStage =
                when (expectedStage) {
                    OnboardingStage.PROFILE -> OnboardingStage.SPORTS
                    OnboardingStage.SPORTS -> OnboardingStage.COMPLETE
                    OnboardingStage.COMPLETE -> error("Onboarding is already complete")
                }
            saveSession(current.copy(onboardingStage = nextStage))
        }

    /**
     * Deletes the signed-in account and clears the local session.
     *
     * A missing user counts as success: an earlier attempt may have deleted the account before its
     * response was lost. A rejected session is cleared so the user can sign in again and retry,
     * then rethrown because the account was not deleted. Once the server has answered, clearing
     * the session is not cancellable, so a deleted account never keeps its local tokens.
     */
    suspend fun deleteAccount() {
        val token = checkNotNull(getValidAccessToken()) { "Sign in to delete your account" }
        mutex.withLock {
            check(session?.accessToken == token) { "Session changed" }
            try {
                authApi.deleteAccount(token)
            } catch (_: UserNotFoundException) {
                // Already deleted; fall through and clear the local session.
            } catch (error: InvalidSessionException) {
                withContext(NonCancellable) { clearSession() }
                throw error
            }
            withContext(NonCancellable) { clearSession() }
        }
    }

    /**
     * Clears the session after the server rejected [rejectedToken]. Does nothing if the session
     * has changed since, so a late failure can't sign out a refreshed or new session.
     */
    suspend fun invalidateSession(rejectedToken: String) =
        mutex.withLock {
            if (session?.accessToken == rejectedToken) {
                withContext(NonCancellable) { clearSession() }
            }
        }

    suspend fun signOut() {
        val previous =
            mutex.withLock {
                val current = session
                clearSession()
                current
            } ?: return
        for (token in listOf(previous.refreshToken, previous.accessToken)) {
            try {
                authApi.revoke(token)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {}
        }
    }

    private suspend fun restoreStoredSession() {
        if (hasRestoredSession) return
        session = sessionStorage.read()
        hasRestoredSession = true
        publishState()
    }

    private suspend fun saveSession(value: AuthSession) {
        sessionStorage.save(value)
        session = value
        publishState()
    }

    private suspend fun clearSession() {
        sessionStorage.clear()
        preferences.clearAccountPreferences()
        session = null
        hasRestoredSession = true
        publishState()
    }

    private fun publishState() {
        _authState.value =
            session?.let { AuthState.SignedIn(it.user, it.onboardingStage) } ?: AuthState.SignedOut
    }

    private companion object {
        const val RESTORE_ATTEMPTS = 3
        const val RESTORE_RETRY_DELAY_MILLIS = 100L
    }
}
