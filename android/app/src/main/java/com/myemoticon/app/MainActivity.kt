package com.myemoticon.app

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader

class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        fileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        fileCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)
        // 상태바·내비게이션바에 화면이 가리지 않게
        ViewCompat.setOnApplyWindowInsetsListener(web) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }

        // 앱 안 파일을 https 주소로 열어야 Gemini 요청과 저장소(IndexedDB)가 정상 동작
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                loader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url
                if (u.host == "appassets.androidplatform.net") return false
                startActivity(Intent(Intent.ACTION_VIEW, u)) // 외부 링크(AI 스튜디오 등)는 브라우저로
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = cb
                pickImage.launch("image/*")
                return true
            }
        }
        web.addJavascriptInterface(Bridge(), "AndroidApp")
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) web.goBack() else finish()
            }
        })
    }

    private fun toast(msg: String) = runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }

    /** 웹 화면(index.html)에서 window.AndroidApp 으로 부르는 기능들 */
    inner class Bridge {
        @JavascriptInterface fun saveSticker(id: String, b64: String) = Stickers.save(this@MainActivity, id, b64)
        @JavascriptInterface fun hasSticker(id: String) = Stickers.file(this@MainActivity, id).exists()
        @JavascriptInterface fun deleteSticker(id: String) { Stickers.file(this@MainActivity, id).delete() }

        @JavascriptInterface fun share(name: String, b64: String) {
            val f = Stickers.temp(this@MainActivity, name, b64)
            runOnUiThread { startActivity(Stickers.shareIntent(this@MainActivity, f)) }
        }

        @JavascriptInterface fun copy(name: String, b64: String) {
            Stickers.copy(this@MainActivity, Stickers.temp(this@MainActivity, name, b64))
            toast("복사했어요. 카톡 입력창을 길게 눌러 붙여넣기 하세요.")
        }

        @JavascriptInterface fun saveToGallery(name: String, b64: String) {
            try { Stickers.saveToGallery(this@MainActivity, name, b64); toast("사진첩의 '내 이모티콘' 앨범에 저장했어요.") }
            catch (e: Exception) { toast("저장하지 못했어요: ${e.message}") }
        }

        @JavascriptInterface fun isKeyboardEnabled(): Boolean {
            val imm = getSystemService(InputMethodManager::class.java)
            return imm.enabledInputMethodList.any { it.packageName == packageName }
        }

        @JavascriptInterface fun openKeyboardSettings() =
            runOnUiThread { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }

        @JavascriptInterface fun showKeyboardPicker() =
            runOnUiThread { getSystemService(InputMethodManager::class.java).showInputMethodPicker() }
    }
}
