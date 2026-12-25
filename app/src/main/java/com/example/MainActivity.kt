package com.example

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.GoogleAuthOutcome
import com.example.firebase.PortalCloudState
import com.example.firebase.PortalMainStateSync
import com.example.firebase.PortalRepository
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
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
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val databaseId = remember(context) {
        context.getString(R.string.firestore_database_id)
    }
    val webClientId = remember(context) {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId != 0) context.getString(resId) else ""
    }

    // Attempt non-blocking silent Google Sign-In once on launch so returning users
    // sync automatically without showing a blocking sign-in wall.
    LaunchedEffect(activity, webClientId) {
        if (Firebase.auth.currentUser == null && activity != null && webClientId.isNotBlank()) {
            GoogleAuthHelper.attemptSilentSignIn(activity, webClientId)
        }
    }

    var activeViewModel by remember { mutableStateOf<PortalViewModel?>(null) }
    var cloudUiState by remember { mutableStateOf<UiState<PortalCloudState>?>(null) }

    val user = currentUser
    if (user != null) {
        val uid = user.uid
        key(uid) {
            val vm: PortalViewModel = viewModel(
                key = uid,
                factory = PortalViewModel.factory(
                    databaseId = databaseId,
                    currentUser = user
                )
            )
            val vmState by vm.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(vm, vmState) {
                activeViewModel = vm
                cloudUiState = vmState
            }
        }
    } else {
        LaunchedEffect(Unit) {
            activeViewModel = null
            cloudUiState = null
        }
    }

    val view = LocalView.current
    var themeBarColorArgb by remember { mutableStateOf(AndroidColor.WHITE) }
    var themeBarColor by remember { mutableStateOf(ComposeColor.White) }
    var useLightSystemBarIcons by remember { mutableStateOf(true) }

    LaunchedEffect(activity, view, themeBarColorArgb, useLightSystemBarIcons) {
        val window = activity?.window ?: return@LaunchedEffect
        window.decorView.setBackgroundColor(themeBarColorArgb)
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = themeBarColorArgb
            window.navigationBarColor = themeBarColorArgb
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            window.navigationBarDividerColor = themeBarColorArgb
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = useLightSystemBarIcons
        controller.isAppearanceLightNavigationBars = useLightSystemBarIcons
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeBarColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(themeBarColor)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        ) {
            PortalWebScreen(
                databaseId = databaseId,
                currentUser = user,
                viewModel = activeViewModel,
                cloudUiState = cloudUiState,
                webClientId = webClientId,
                onSignIn = {
                    if (activity != null && webClientId.isNotBlank()) {
                        scope.launch {
                            GoogleAuthHelper.signInWithGoogle(activity, webClientId)
                        }
                    }
                },
                onSignOut = {
                    scope.launch {
                        GoogleAuthHelper.signOut(context)
                    }
                },
                onThemeColorChanged = { hexColor ->
                    val trimmed = hexColor.trim()
                    try {
                        val parsed = AndroidColor.parseColor(trimmed)
                        themeBarColorArgb = parsed
                        themeBarColor = ComposeColor(parsed)
                        useLightSystemBarIcons = ColorUtils.calculateLuminance(parsed) > 0.55
                    } catch (_: IllegalArgumentException) {
                    }
                }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars)
                .background(themeBarColor)
        )
    }
}

private class AndroidFirestoreJsBridge(
    private val onSyncRequested: (String) -> Unit,
    private val onSignInRequested: () -> Unit,
    private val onSignOutRequested: () -> Unit,
    private val onReadyRequested: () -> Unit,
    private val onFetchMainStateRequested: () -> Unit,
    private val onSubmitResetRequest: (String) -> Unit,
    private val onResolveResetRequest: (String, String, String) -> Unit,
    private val onAppendAuditLog: (String) -> Unit,
    private val onVerifyMasterAdminGoogle: () -> Unit,
    private val onExitAppRequested: () -> Unit
) {
    @JavascriptInterface
    fun syncPortalState(jsonPayload: String) {
        onSyncRequested(jsonPayload)
    }

    @JavascriptInterface
    fun signInGoogle() {
        onSignInRequested()
    }

    @JavascriptInterface
    fun signOutGoogle() {
        onSignOutRequested()
    }

    @JavascriptInterface
    fun requestCloudState() {
        onReadyRequested()
    }

    @JavascriptInterface
    fun fetchMainStateNow() {
        onFetchMainStateRequested()
    }

    @JavascriptInterface
    fun submitPasswordResetRequest(jsonPayload: String) {
        onSubmitResetRequest(jsonPayload)
    }

    @JavascriptInterface
    fun resolvePasswordResetRequest(requestId: String, resolvedBy: String, resolvedAt: String) {
        onResolveResetRequest(requestId, resolvedBy, resolvedAt)
    }

    @JavascriptInterface
    fun appendAuditLog(jsonPayload: String) {
        onAppendAuditLog(jsonPayload)
    }

    @JavascriptInterface
    fun verifyMasterAdminGoogle() {
        onVerifyMasterAdminGoogle()
    }

    @JavascriptInterface
    fun exitApp() {
        onExitAppRequested()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PortalWebScreen(
    databaseId: String,
    currentUser: FirebaseUser?,
    viewModel: PortalViewModel?,
    cloudUiState: UiState<PortalCloudState>?,
    webClientId: String,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onThemeColorChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val mainStateSync = remember(context, databaseId) {
        PortalMainStateSync(context, databaseId)
    }

    val latestUser by rememberUpdatedState(currentUser)
    val latestViewModel by rememberUpdatedState(viewModel)
    val latestUiState by rememberUpdatedState(cloudUiState)
    val latestOnSignIn by rememberUpdatedState(onSignIn)
    val latestOnSignOut by rememberUpdatedState(onSignOut)
    val latestOnThemeColorChanged by rememberUpdatedState(onThemeColorChanged)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPageFinished by remember { mutableStateOf(false) }

    fun pushStateToWeb(webView: WebView, user: FirebaseUser?, state: UiState<PortalCloudState>?) {
        if (user == null || state == null) {
            webView.evaluateJavascript(
                "window.__onFirestoreSignedOut && window.__onFirestoreSignedOut();",
                null
            )
            return
        }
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
                val emailLiteral = JSONObject.quote(user.email ?: "")
                webView.evaluateJavascript(
                    "window.__onFirestoreConnecting && window.__onFirestoreConnecting($emailLiteral);",
                    null
                )
            }
        }
    }

    fun pushMasterVerificationToWeb(authorized: Boolean, email: String, message: String) {
        val wv = webViewRef ?: return
        val emailLit = JSONObject.quote(email)
        val msgLit = JSONObject.quote(message)
        wv.evaluateJavascript(
            "window.__onMasterAdminRecoveryVerified && window.__onMasterAdminRecoveryVerified($authorized, $emailLit, $msgLit);",
            null
        )
    }

    LaunchedEffect(currentUser, cloudUiState, isPageFinished, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!isPageFinished) return@LaunchedEffect
        pushStateToWeb(wv, currentUser, cloudUiState)
    }

    DisposableEffect(mainStateSync, isPageFinished, webViewRef) {
        val wv = webViewRef
        if (wv == null || !isPageFinished) {
            onDispose {}
        } else {
            val registration = mainStateSync.observeMainState(
                onRemoteState = { stateJson ->
                    wv.post {
                        if (stateJson.isNotBlank()) {
                            val jsLiteral = JSONObject.quote(stateJson)
                            wv.evaluateJavascript(
                                "window.__applyWebFirestoreState && window.__applyWebFirestoreState(JSON.parse($jsLiteral));",
                                null
                            )
                        }
                        wv.evaluateJavascript(
                            "window.__setWebSyncStatus && window.__setWebSyncStatus('live');",
                            null
                        )
                    }
                },
                onRemoteEmpty = {
                    wv.post {
                        wv.evaluateJavascript(
                            "window.__onCloudMainStateEmpty && window.__onCloudMainStateEmpty();",
                            null
                        )
                        wv.evaluateJavascript(
                            "window.__setWebSyncStatus && window.__setWebSyncStatus('live');",
                            null
                        )
                    }
                },
                onError = { errCode ->
                    val errLit = JSONObject.quote("⚠️ Firebase क्लाउड सिंक त्रुटि ($errCode) • स्थानीय बैकअप सक्रिय")
                    wv.post {
                        wv.evaluateJavascript(
                            "window.__setWebSyncStatus && window.__setWebSyncStatus('error', $errLit);",
                            null
                        )
                    }
                }
            )
            onDispose {
                registration.remove()
            }
        }
    }

    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null && isPageFinished) {
            wv.evaluateJavascript(
                "window.__handleSmartBack && window.__handleSmartBack();",
                null
            )
        } else {
            activity?.finish()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { viewContext ->
            WebView(viewContext).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                overScrollMode = WebView.OVER_SCROLL_NEVER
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
                            post {
                                latestViewModel?.syncFromWebJson(payload)
                                scope.launch {
                                    val res = mainStateSync.pushMainState(payload)
                                    val wv = webViewRef ?: return@launch
                                    wv.post {
                                        if (res.isSuccess) {
                                            wv.evaluateJavascript(
                                                "window.__setWebSyncStatus && window.__setWebSyncStatus('live');",
                                                null
                                            )
                                        } else {
                                            val errMsg = JSONObject.quote("⚠️ क्लाउड सेव त्रुटि (${res.exceptionOrNull()?.localizedMessage ?: "network"}) • स्थानीय बैकअप सक्रिय")
                                            wv.evaluateJavascript(
                                                "window.__setWebSyncStatus && window.__setWebSyncStatus('error', $errMsg);",
                                                null
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        onSignInRequested = {
                            post { latestOnSignIn() }
                        },
                        onSignOutRequested = {
                            post { latestOnSignOut() }
                        },
                        onReadyRequested = {
                            post { pushStateToWeb(this, latestUser, latestUiState) }
                        },
                        onFetchMainStateRequested = {
                            post {
                                scope.launch {
                                    val remoteJson = mainStateSync.fetchLatestFromServer()
                                    val wv = webViewRef ?: return@launch
                                    wv.post {
                                        if (!remoteJson.isNullOrBlank()) {
                                            val jsLiteral = JSONObject.quote(remoteJson)
                                            wv.evaluateJavascript(
                                                "window.__applyWebFirestoreState && window.__applyWebFirestoreState(JSON.parse($jsLiteral));",
                                                null
                                            )
                                            wv.evaluateJavascript(
                                                "window.__setWebSyncStatus && window.__setWebSyncStatus('live');",
                                                null
                                            )
                                        }
                                        val okFlag = if (!remoteJson.isNullOrBlank()) "true" else "false"
                                        wv.evaluateJavascript(
                                            "window.__onAndroidMainStateFetchDone && window.__onAndroidMainStateFetchDone($okFlag);",
                                            null
                                        )
                                    }
                                }
                            }
                        },
                        onSubmitResetRequest = { payload ->
                            post { latestViewModel?.submitPasswordResetRequest(payload) }
                        },
                        onResolveResetRequest = { reqId, resolvedBy, resolvedAt ->
                            post { latestViewModel?.resolvePasswordResetRequest(reqId, resolvedBy, resolvedAt) }
                        },
                        onAppendAuditLog = { payload ->
                            post { latestViewModel?.appendAuditLog(payload) }
                        },
                        onVerifyMasterAdminGoogle = {
                            post {
                                if (activity == null) {
                                    pushMasterVerificationToWeb(false, "", "सत्यापन उपलब्ध नहीं है।")
                                    return@post
                                }
                                scope.launch {
                                    when (val outcome = GoogleAuthHelper.signInWithGoogle(activity, webClientId)) {
                                        is GoogleAuthOutcome.Success -> {
                                            val verifiedUser = outcome.user
                                            val isAuthorizedMaster = verifiedUser.isEmailVerified &&
                                                verifiedUser.email?.equals(
                                                    PortalRepository.BOOTSTRAPPED_ADMIN_EMAIL,
                                                    ignoreCase = true
                                                ) == true
                                            if (isAuthorizedMaster) {
                                                pushMasterVerificationToWeb(true, verifiedUser.email.orEmpty(), "")
                                            } else {
                                                pushMasterVerificationToWeb(
                                                    false,
                                                    verifiedUser.email.orEmpty(),
                                                    "यह Google खाता अधिकृत मास्टर एडमिन खाता नहीं है।"
                                                )
                                            }
                                        }
                                        is GoogleAuthOutcome.Cancelled,
                                        is GoogleAuthOutcome.NoSavedCredential -> {
                                            pushMasterVerificationToWeb(false, "", "Google खाता सत्यापन रद्द किया गया।")
                                        }
                                        is GoogleAuthOutcome.Error -> {
                                            pushMasterVerificationToWeb(false, "", outcome.message)
                                        }
                                    }
                                }
                            }
                        },
                        onExitAppRequested = {
                            post { activity?.finish() }
                        }
                    ),
                    "AndroidFirestore"
                )
                addJavascriptInterface(
                    AndroidDownloadsJsBridge(
                        context = viewContext.applicationContext,
                        activityProvider = { activity },
                        webViewProvider = { this },
                        onThemeColorChanged = { hex -> latestOnThemeColorChanged(hex) }
                    ),
                    "AndroidDownloads"
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        isPageFinished = true
                        view?.evaluateJavascript(
                            "window.applyColorTheme && window.applyColorTheme(localStorage.getItem('nykss_color_theme') || 'teal', false);",
                            null
                        )
                    }
                }
                clearCache(true)
                setBackgroundColor(AndroidColor.WHITE)
                loadUrl("file:///android_asset/index.html")
                webViewRef = this
            }
        }
    )
}

private class AndroidDownloadsJsBridge(
    private val context: Context,
    private val activityProvider: () -> Activity?,
    private val webViewProvider: () -> WebView?,
    private val onThemeColorChanged: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun setThemeColor(hexColor: String?) {
        val safeHex = hexColor?.trim().orEmpty()
        if (safeHex.isBlank()) return
        mainHandler.post {
            onThemeColorChanged(safeHex)
        }
    }

    @JavascriptInterface
    fun printPage(jobName: String?): Boolean {
        val act = activityProvider() ?: return false
        val wv = webViewProvider() ?: return false
        val safeJob = (jobName?.trim().takeUnless { it.isNullOrBlank() } ?: "YKSS_Jhansi_Document")
            .take(80)
        mainHandler.post {
            try {
                val printManager = act.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager == null) {
                    Toast.makeText(context, "प्रिंट / PDF सेवा उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
                    return@post
                }
                val adapter = wv.createPrintDocumentAdapter(safeJob)
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print(safeJob, adapter, attrs)
            } catch (_: Exception) {
                Toast.makeText(context, "PDF प्रिंट शुरू करने में समस्या आई", Toast.LENGTH_SHORT).show()
            }
        }
        return true
    }

    @JavascriptInterface
    fun saveTextFile(filename: String?, mimeType: String?, content: String?): Boolean {
        if (content == null) return false
        val safeMime = mimeType?.trim().takeUnless { it.isNullOrBlank() } ?: "text/plain"
        return writeBytesToDownloads(
            rawName = filename ?: "YKSS_Export.txt",
            mimeType = safeMime,
            bytes = content.toByteArray(Charsets.UTF_8)
        )
    }

    @JavascriptInterface
    fun saveBase64File(filename: String?, mimeType: String?, base64Data: String?): Boolean {
        if (base64Data.isNullOrBlank()) return false
        return try {
            val cleaned = if (base64Data.contains(",")) {
                base64Data.substringAfter(",")
            } else {
                base64Data
            }.trim()
            val bytes = Base64.decode(cleaned, Base64.DEFAULT)
            if (bytes.isEmpty()) return false
            val safeMime = mimeType?.trim().takeUnless { it.isNullOrBlank() } ?: "application/octet-stream"
            writeBytesToDownloads(
                rawName = filename ?: "YKSS_Photo.jpg",
                mimeType = safeMime,
                bytes = bytes
            )
        } catch (_: Exception) {
            false
        }
    }

    private fun sanitizeFilename(rawName: String): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\').trim()
        val cleaned = base.replace(Regex("[^a-zA-Z0-9._\\-\\u0900-\\u097F]"), "_")
            .replace(Regex("_+"), "_")
            .trim('.', '_')
        return cleaned.ifBlank { "YKSS_File_${System.currentTimeMillis()}" }.take(120)
    }

    private fun writeBytesToDownloads(rawName: String, mimeType: String, bytes: ByteArray): Boolean {
        val safeName = sanitizeFilename(rawName)
        return try {
            val cleanMime = mimeType.substringBefore(';').trim().ifBlank { "application/octet-stream" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, cleanMime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: run {
                        resolver.delete(uri, null, null)
                        return false
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    try { resolver.delete(uri, null, null) } catch (_: Exception) {}
                    return false
                }
            } else {
                @Suppress("DEPRECATION")
                val publicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val targetDir = if (publicDir != null && (publicDir.exists() || publicDir.mkdirs()) && publicDir.canWrite()) {
                    publicDir
                } else {
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                }
                val outFile = File(targetDir, safeName)
                FileOutputStream(outFile).use { out ->
                    out.write(bytes)
                    out.flush()
                }
            }
            mainHandler.post {
                Toast.makeText(
                    context,
                    "Downloads फ़ोल्डर में सेव हो गया: $safeName",
                    Toast.LENGTH_LONG
                ).show()
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}

