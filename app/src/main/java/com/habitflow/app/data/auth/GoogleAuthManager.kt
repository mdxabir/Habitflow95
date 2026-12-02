package com.habitflow.app.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.habitflow.app.data.preferences.GoogleAccountProfile

sealed class GoogleSignInResult {
    data class Success(val profile: GoogleAccountProfile) : GoogleSignInResult()
    data object Cancelled : GoogleSignInResult()
    data object NotConfigured : GoogleSignInResult()
    data class Error(val message: String) : GoogleSignInResult()
}

/**
 * Optional Google Account Sign-In via Jetpack Credential Manager.
 * Strictly independent from Health Connect (does NOT grant Health Connect access)
 * and never persists passwords, OAuth tokens, or raw ID tokens.
 */
class GoogleAuthManager {

    fun isConfigured(): Boolean {
        val clientId = runCatching { BuildConfig.GOOGLE_WEB_CLIENT_ID }.getOrDefault("")
        return clientId.isNotBlank() &&
            clientId != "YOUR_GOOGLE_WEB_CLIENT_ID" &&
            clientId.endsWith(".apps.googleusercontent.com")
    }

    suspend fun signIn(activityContext: Context): GoogleSignInResult {
        val serverClientId = runCatching { BuildConfig.GOOGLE_WEB_CLIENT_ID }.getOrDefault("")
        if (!isConfigured()) {
            return GoogleSignInResult.NotConfigured
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                // Extract only non-sensitive display metadata; never persist the raw ID token.
                val profile = GoogleAccountProfile(
                    displayName = googleCred.displayName?.takeIf { it.isNotBlank() }
                        ?: googleCred.id.substringBefore("@"),
                    email = googleCred.id,
                    photoUrl = googleCred.profilePictureUri?.toString()
                )
                GoogleSignInResult.Success(profile)
            } else {
                GoogleSignInResult.Error("Unsupported credential type returned.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Error("No Google account available on this device.")
        } catch (_: GoogleIdTokenParsingException) {
            GoogleSignInResult.Error("Could not verify Google account identity.")
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error(e.errorMessage?.toString() ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            GoogleSignInResult.Error(e.message ?: "Google Sign-In encountered an error.")
        }
    }

    suspend fun signOut(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
