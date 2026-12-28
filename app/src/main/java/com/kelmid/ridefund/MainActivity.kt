package com.kelmid.ridefund

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.JavascriptInterface
import android.content.Context
import kotlin.math.roundToLong
import android.util.Base64
import java.io.File

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    @Suppress("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 13, 17)
        window.navigationBarColor = android.graphics.Color.rgb(9, 13, 17)
        window.decorView.systemUiVisibility = 0
        webView = WebView(this)
        webView.addJavascriptInterface(SavingWidgetBridge(this), "SavingWidget")
        webView.setBackgroundColor(android.graphics.Color.rgb(9, 13, 17))
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true
        webView.settings.javaScriptCanOpenWindowsAutomatically = false
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = callback
                return try {
                    val pickerIntent = fileChooserParams?.createIntent()
                        ?: Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
                    startActivityForResult(
                        Intent.createChooser(pickerIntent, "Choose motorcycle photo"),
                        FILE_CHOOSER_REQUEST
                    )
                    true
                } catch (e: Exception) {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = null
                    false
                }
            }
        }
        setContentView(webView)
        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl("file:///android_asset/index.html")
        }
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == FILE_CHOOSER_REQUEST) {
            val callback = filePathCallback ?: return
            filePathCallback = null
            val selected = if (resultCode == Activity.RESULT_OK) {
                WebChromeClient.FileChooserParams.parseResult(resultCode, data)
            } else {
                null
            }
            callback.onReceiveValue(selected)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }

    companion object {
        private const val FILE_CHOOSER_REQUEST = 4107
    }
}


private class SavingWidgetBridge(private val context: Context) {
    @JavascriptInterface
    fun updateWidget(goal: Double, saved: Double, left: Double, progress: Double, lang: String, title: String, photoData: String, opacity: Int, zoom: Int) {
        fun cents(value: Double) = (value.coerceAtLeast(0.0) * 100.0).roundToLong()
        context.getSharedPreferences("saving_widget", Context.MODE_PRIVATE).edit()
            .putLong("goal", cents(goal))
            .putLong("saved", cents(saved))
            .putLong("left", cents(left))
            .putInt("progress", progress.toInt().coerceIn(0, 100))
            .putString("lang", lang)
            .putString("title", title.take(48))
            .putInt("photoOpacity", opacity.coerceIn(5, 100))
            .putInt("photoZoom", zoom.coerceIn(70, 180))
            .apply()
        try {
            if (photoData.startsWith("data:image/")) {
                val encoded = photoData.substringAfter(",")
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                val hash = bytes.contentHashCode().toString()
                val prefs = context.getSharedPreferences("saving_widget", Context.MODE_PRIVATE)
                if (prefs.getString("photoHash", "") != hash) {
                    File(context.filesDir, "saving_widget_bg.jpg").writeBytes(bytes)
                    prefs.edit().putString("photoHash", hash).apply()
                }
            }
        } catch (_: Exception) { }
        SavingWidgetProvider.refresh(context)
    }
}
