package com.example.speprove.presentation.screens.login

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.speprove.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun rememberGoogleSignInLauncher(
    onTokenReceived: (String) -> Unit,
    onFailure: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var pickingAccount by remember { mutableStateOf(false) }
    val currentOnTokenReceived by rememberUpdatedState(onTokenReceived)
    val currentOnFailure by rememberUpdatedState(onFailure)

    return remember(context, coroutineScope) {
        {
            coroutineScope.launch {
                if (pickingAccount) return@launch
                pickingAccount = true
                val token = try {
                    val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
                    check(clientId.isNotBlank())
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                        .build()
                    val credential = CredentialManager.create(context).getCredential(context, request).credential
                    check(
                        credential is CustomCredential &&
                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    )
                    GoogleIdTokenCredential.createFrom(credential.data).idToken
                } catch (_: GetCredentialCancellationException) {
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("GoogleSignIn", "Google sign-in failed: ${e.javaClass.simpleName}")
                    currentOnFailure()
                    return@launch
                } finally {
                    pickingAccount = false
                }
                currentOnTokenReceived(token)
            }
        }
    }
}
