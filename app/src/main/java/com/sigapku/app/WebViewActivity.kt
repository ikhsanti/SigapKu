package com.sigapku.app

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.sigapku.app.databinding.ActivityWebViewBinding
import java.io.ByteArrayInputStream

class WebViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebViewBinding
    private var pageUrl: String = ""

    companion object {
        const val EXTRA_URL = "extra_url"
        const val EXTRA_JUDUL = "extra_judul"
        private const val HTTPS_SCHEME = "https"
        private const val HTTP_ERROR_THRESHOLD = 400
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = androidx.activity.SystemBarStyle.light(
                getColor(R.color.putih),
                getColor(R.color.putih),
            ),
        )
        binding = ActivityWebViewBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val baseWebToolbarHeight = binding.toolbarWeb.layoutParams.height
        val baseWebToolbarTop = binding.toolbarWeb.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            binding.toolbarWeb.layoutParams = binding.toolbarWeb.layoutParams.apply {
                height = baseWebToolbarHeight + systemBars.top
            }
            binding.toolbarWeb.setPaddingRelative(
                binding.toolbarWeb.paddingStart,
                baseWebToolbarTop + systemBars.top,
                binding.toolbarWeb.paddingEnd,
                binding.toolbarWeb.paddingBottom,
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)

        setSupportActionBar(binding.toolbarWeb)
        supportActionBar?.title = intent.getStringExtra(EXTRA_JUDUL).orEmpty()
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        pageUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        binding.webView.settings.javaScriptEnabled = true
        binding.webView.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.pageProgress.progress = newProgress
                binding.pageProgress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }
        }
        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return !request.url.isHttps()
            }

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                return if (request.url.isHttps()) {
                    null
                } else {
                    WebResourceResponse(
                        "text/plain",
                        "UTF-8",
                        403,
                        getString(R.string.webview_https_required),
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                if (!url.isHttpsUrl()) {
                    view.stopLoading()
                    showError(getString(R.string.webview_invalid_url))
                    return
                }
                binding.errorPanel.visibility = View.GONE
                binding.webView.visibility = View.VISIBLE
                binding.pageProgress.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView, url: String) {
                binding.swipeRefresh.isRefreshing = false
                binding.pageProgress.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: android.webkit.WebResourceError,
            ) {
                if (request.isForMainFrame) {
                    binding.swipeRefresh.isRefreshing = false
                    showNetworkOrLoadError()
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse,
            ) {
                if (request.isForMainFrame && errorResponse.statusCode >= HTTP_ERROR_THRESHOLD) {
                    binding.swipeRefresh.isRefreshing = false
                    showNetworkOrLoadError()
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
                binding.swipeRefresh.isRefreshing = false
                showError(getString(R.string.webview_invalid_url))
            }
        }

        binding.swipeRefresh.setColorSchemeResources(R.color.oranye_siaga)
        binding.swipeRefresh.setOnRefreshListener { loadPage() }
        binding.btnRetry.setOnClickListener { loadPage() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                navigateBack()
            }
        })

        loadPage()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            navigateBack()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun navigateBack() {
        if (binding.webView.canGoBack()) {
            binding.webView.goBack()
        } else {
            finish()
        }
    }

    private fun loadPage() {
        binding.swipeRefresh.isRefreshing = false
        if (!pageUrl.isHttpsUrl()) {
            binding.pageProgress.visibility = View.GONE
            showError(
                if (pageUrl.isBlank()) getString(R.string.webview_no_url)
                else getString(R.string.webview_invalid_url),
            )
            return
        }
        if (!isNetworkAvailable()) {
            showError(getString(R.string.webview_error_message))
            return
        }
        binding.errorPanel.visibility = View.GONE
        binding.webView.visibility = View.VISIBLE
        binding.pageProgress.progress = 0
        binding.pageProgress.visibility = View.VISIBLE
        binding.webView.loadUrl(pageUrl)
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun showNetworkOrLoadError() {
        showError(
            if (isNetworkAvailable()) getString(R.string.webview_load_failed)
            else getString(R.string.webview_error_message),
        )
    }

    private fun showError(message: String) {
        binding.pageProgress.visibility = View.GONE
        binding.swipeRefresh.isRefreshing = false
        binding.webView.visibility = View.GONE
        binding.errorMessage.text = message
        binding.errorPanel.visibility = View.VISIBLE
    }

    private fun android.net.Uri.isHttps(): Boolean =
        scheme.equals(HTTPS_SCHEME, ignoreCase = true)

    private fun String.isHttpsUrl(): Boolean {
        val uri = Uri.parse(this)
        return uri.isHttps() && !uri.host.isNullOrBlank()
    }

}
