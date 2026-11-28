package com.example.speprove.presentation.screens.login

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.speprove.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun rememberGoogleSignInLauncher(
    onTokenReceived: (String) -> Unit,
    onCancelled: () -> Unit,
    onFailure: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentOnTokenReceived by rememberUpdatedState(onTokenReceived)
    val currentOnCancelled by rememberUpdatedState(onCancelled)
    val currentOnFailure by rememberUpdatedState(onFailure)

    return remember(context, coroutineScope, credentialManager) {
        {
            if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
                currentOnFailure()
            } else {
                coroutineScope.launch {
                    try {
                        val googleOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                            .build()
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(googleOption)
                            .build()
                        val result = credentialManager.getCredential(context, request)
                        val credential = GoogleIdTokenCredential.createFrom(result.credential.data)
                        currentOnTokenReceived(credential.idToken)
                    } catch (e: GetCredentialCancellationException) {
                        currentOnCancelled()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("GoogleSignIn", "Google sign-in failed", e)
                        currentOnFailure()
                    }
                }
            }
        }
    }
}
