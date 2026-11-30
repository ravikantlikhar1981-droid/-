package com.example

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.FirebaseAuthScreen
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.PortalCloudState
import com.example.firebase.PortalViewModel
import com.example.firebase.UiState
import com.example.firebase.authStateFlow
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val user = currentUser
            if (user == null) {
                FirebaseAuthScreen()
            } else {
                val uid = user.uid
                val databaseId = remember(context) {
                    context.getString(R.string.firestore_database_id)
                }
                key(uid) {
                    val viewModel: PortalViewModel = viewModel(
                        key = uid,
                        factory = PortalViewModel.factory(
                            databaseId = databaseId,
                            currentUser = user
                        )
                    )
                    PortalWebScreen(
                        currentUser = user,
                        viewModel = viewModel,
                        onSignOut = {
                            scope.launch {
                                GoogleAuthHelper.signOut(context)
                            }
                        }
                    )
                }
            }
        }
    }
}

private class AndroidFirestoreJsBridge(
    private val onSyncRequested: (String) -> Unit,
    private val onSignOutRequested: () -> Unit,
    private val onReadyRequested: () -> Unit
) {
    @JavascriptInterface
    fun syncPortalState(jsonPayload: String) {
        onSyncRequested(jsonPayload)
    }

    @JavascriptInterface
    fun signOutGoogle() {
        onSignOutRequested()
    }

    @JavascriptInterface
    fun requestCloudState() {
        onReadyRequested()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PortalWebScreen(
    currentUser: FirebaseUser,
    viewModel: PortalViewModel,
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageFinished by remember { mutableStateOf(false) }

    fun pushStateToWeb(webView: WebView, state: UiState<PortalCloudState>) {
        when (state) {
            is UiState.Success -> {
                val json = state.data.toWebBridgeJson()
                val jsLiteral = JSONObject.quote(json)
                webView.evaluateJavascript(
                    "window.__onFirestoreCloudUpdate && window.__onFirestoreCloudUpdate(JSON.parse($jsLiteral));",
                    null
                )
            }
            is UiState.Error -> {
                val msgLiteral = JSONObject.quote(state.message)
                webView.evaluateJavascript(
                    "window.__onFirestoreCloudError && window.__onFirestoreCloudError($msgLiteral);",
                    null
                )
            }
            is UiState.Loading -> {
                val emailLiteral = JSONObject.quote(currentUser.email ?: "")
                webView.evaluateJavascript(
                    "window.__onFirestoreConnecting && window.__onFirestoreConnecting($emailLiteral);",
                    null
                )
            }
        }
    }

    LaunchedEffect(uiState, isPageFinished, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!isPageFinished) return@LaunchedEffect
        pushStateToWeb(wv, uiState)
    }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }
                addJavascriptInterface(
                    AndroidFirestoreJsBridge(
                        onSyncRequested = { payload ->
                            post { viewModel.syncFromWebJson(payload) }
                        },
                        onSignOutRequested = {
                            post { onSignOut() }
                        },
                        onReadyRequested = {
                            post { pushStateToWeb(this, viewModel.uiState.value) }
                        }
                    ),
                    "AndroidFirestore"
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        isPageFinished = true
                    }
                }
                clearCache(true)
                setBackgroundColor(AndroidColor.parseColor("#FFFFFF"))
                loadUrl("file:///android_asset/index.html")
                webViewRef = this
            }
        }
    )
}
