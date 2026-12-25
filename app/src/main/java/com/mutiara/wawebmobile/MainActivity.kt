package com.mutiara.wawebmobile

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.*
import android.widget.PopupMenu
import android.widget.ProgressBar
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var isMobileLayoutEnabled = false

    private val desktopUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val results = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            filePathCallback?.onReceiveValue(results)
            filePathCallback = null
        }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        val fabMenu: FloatingActionButton = findViewById(R.id.fabMenu)

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = true
            allowContentAccess = true
            userAgentString = desktopUserAgent
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.contains("whatsapp.com") || url.contains("whatsapp.net")) {
                    return false
                }
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                return true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE
                applyViewportAndLayout()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
                progressBar.progress = newProgress
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                request ?: return
                val needed = mutableListOf<String>()
                if (request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                ) {
                    needed.add(Manifest.permission.CAMERA)
                }
                if (request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE) &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                ) {
                    needed.add(Manifest.permission.RECORD_AUDIO)
                }
                if (needed.isNotEmpty()) {
                    permissionLauncher.launch(needed.toTypedArray())
                }
                request.grant(request.resources)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                val intent = params?.createIntent() ?: return false
                return try {
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: Exception) {
                    filePathCallback = null
                    false
                }
            }
        }

        fabMenu.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menu.add(0, 1, 0, "Reload")
            popup.menu.add(0, 2, 1, if (isMobileLayoutEnabled) "Ganti ke Desktop View (Scan QR)" else "Ganti ke Mobile View")
            popup.menu.add(0, 3, 2, "Kembali ke Daftar Chat")
            popup.menu.add(0, 4, 3, "Hapus Sesi (Logout)")
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    1 -> webView.reload()
                    2 -> {
                        isMobileLayoutEnabled = !isMobileLayoutEnabled
                        webView.reload()
                    }
                    3 -> goBackToChatList()
                    4 -> {
                        CookieManager.getInstance().removeAllCookies(null)
                        WebStorage.getInstance().deleteAllData()
                        webView.clearCache(true)
                        webView.loadUrl("https://web.whatsapp.com")
                    }
                }
                true
            }
            popup.show()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isMobileLayoutEnabled) {
                    goBackToChatList()
                } else if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        webView.loadUrl("https://web.whatsapp.com")
    }

    private fun goBackToChatList() {
        val js = """
            (function() {
                if (document.body.classList.contains('wa-mobile-chat-open')) {
                    document.body.classList.remove('wa-mobile-chat-open');
                    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', keyCode: 27, bubbles: true }));
                }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun applyViewportAndLayout() {
        val js = if (isMobileLayoutEnabled) {
            """
            (function() {
                let vp = document.querySelector('meta[name=viewport]');
                if (!vp) {
                    vp = document.createElement('meta');
                    vp.name = 'viewport';
                    document.head.appendChild(vp);
                }
                vp.content = 'width=device-width, initial-scale=1.0, minimum-scale=0.3, maximum-scale=5.0, user-scalable=yes';

                const oldStyle = document.getElementById('wa-desktop-style');
                if (oldStyle) oldStyle.remove();

                if (document.getElementById('wa-mobile-style')) return;
                const style = document.createElement('style');
                style.id = 'wa-mobile-style';
                style.innerHTML = `
                    html, body, #app {
                        max-width: 100vw !important;
                        overflow-x: auto !important;
                        margin: 0 !important;
                        padding: 0 !important;
                    }
                    #side {
                        width: 100vw !important;
                        max-width: 100vw !important;
                        flex: 0 0 100vw !important;
                    }
                    #main {
                        display: none !important;
                        width: 100vw !important;
                        max-width: 100vw !important;
                        flex: 0 0 100vw !important;
                    }
                    body.wa-mobile-chat-open #side {
                        display: none !important;
                    }
                    body.wa-mobile-chat-open #main {
                        display: flex !important;
                    }
                    * {
                        box-sizing: border-box !important;
                    }
                `;
                document.head.appendChild(style);

                document.addEventListener('click', function(e) {
                    const row = e.target.closest('#pane-side [role="listitem"], #pane-side [role="row"], #pane-side > div > div > div > div');
                    if (row && e.target.closest('#side')) {
                        setTimeout(function() {
                            if (document.querySelector('#main')) {
                                document.body.classList.add('wa-mobile-chat-open');
                            }
                        }, 80);
                    }
                }, true);
            })();
            """.trimIndent()
        } else {
            """
            (function() {
                const oldMobile = document.getElementById('wa-mobile-style');
                if (oldMobile) oldMobile.remove();

                let vp = document.querySelector('meta[name=viewport]');
                if (!vp) {
                    vp = document.createElement('meta');
                    vp.name = 'viewport';
                    document.head.appendChild(vp);
                }
                vp.content = 'width=1024, initial-scale=0.35, minimum-scale=0.25, maximum-scale=5.0, user-scalable=yes';
            })();
            """.trimIndent()
        }
        webView.evaluateJavascript(js, null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        webView.restoreState(savedInstanceState)
    }
}