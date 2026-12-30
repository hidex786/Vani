package `in`.vaani.teacher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import `in`.vaani.engine.Emotion
import `in`.vaani.engine.Segment
import java.io.File
import kotlinx.coroutines.delay
import org.json.JSONObject

private const val HOST = "https://appassets.androidplatform.net"

fun customAvatar(context: Context) = File(context.filesDir, "avatar/custom.vrm")

/** Copies a user's model into the app, after checking that it is a binary glTF file. */
fun importAvatar(context: Context, uri: Uri) {
    val target = customAvatar(context).apply { parentFile!!.mkdirs() }
    context.contentResolver.openInputStream(uri)!!.use { input ->
        val head = ByteArray(4)
        require(input.read(head) == 4 && String(head) == "glTF") { "This is not a .vrm file." }
        target.outputStream().use { it.write(head); input.copyTo(it) }
    }
}

/**
 * The 3D teacher: a VRM model drawn by three.js in a WebView, entirely from files inside the app.
 * If the model or WebGL cannot be used, a simple drawn face is shown instead.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Avatar(speaking: Boolean, word: String, segment: Segment?, reaction: Reaction, modifier: Modifier = Modifier) {
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<WebView?>(null) }
    val emotion = segment?.emotion ?: Emotion.NORMAL

    if (failed) {
        Box(modifier, contentAlignment = Alignment.Center) { DrawnAvatar(speaking, word, emotion) }
        return
    }

    fun call(script: String) = view?.evaluateJavascript("window.teacher && window.teacher.$script", null)

    // If the page never reports that it is ready, do not leave an empty space.
    LaunchedEffect(ready) {
        if (!ready) {
            delay(20_000)
            failed = true
        }
    }
    LaunchedEffect(ready, speaking, word, emotion, segment?.intensity) {
        val state = JSONObject()
            .put("speaking", speaking).put("word", word)
            .put("emotion", emotion.name).put("intensity", segment?.intensity ?: 50)
        call("set($state)")
    }
    LaunchedEffect(ready, segment) {
        if (speaking && segment != null) call("gesture('${segment.gesture.name}')")
    }
    LaunchedEffect(ready, reaction.id) { call("gesture('${reaction.gesture.name}')") }

    AndroidView(
        modifier = modifier.semantics { contentDescription = "Teacher" },
        factory = { context ->
            val loader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .addPathHandler("/custom/", WebViewAssetLoader.InternalStoragePathHandler(
                    context, File(context.filesDir, "avatar").apply { mkdirs() }))
                .build()
            WebView(context).apply {
                setBackgroundColor(0)
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                        loader.shouldInterceptRequest(request.url)

                    // Only the bundled page is ever shown.
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                        request.url.host != Uri.parse(HOST).host
                }
                addJavascriptInterface(object {
                    @JavascriptInterface fun ready() { post { ready = true } }
                    @JavascriptInterface fun failed() { post { failed = true } }
                }, "Android")
                val model = if (customAvatar(context).exists()) "/custom/custom.vrm" else "/assets/avatar/teacher.vrm"
                loadUrl("$HOST/assets/avatar/index.html?model=$model")
                view = this
            }
        },
        onRelease = { view = null; it.destroy() },
    )
}
