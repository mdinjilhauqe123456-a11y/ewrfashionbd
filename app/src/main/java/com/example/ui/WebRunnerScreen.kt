package com.example.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.os.Message
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AppPreferences
import com.example.model.UrlUtils
import com.example.ui.theme.SecureGreen
import com.example.ui.theme.WarningAmber

private const val DESKTOP_USER_AGENT =
  "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private class PullAwareWebView(context: Context) : WebView(context) {
  var pullEnabled: Boolean = true
  var onPullRefresh: (() -> Unit)? = null

  private var startY = 0f
  private var trackingTopPull = false

  override fun onTouchEvent(event: MotionEvent): Boolean {
    if (pullEnabled) {
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startY = event.y
          trackingTopPull = scrollY == 0
        }
        MotionEvent.ACTION_MOVE -> {
          if (scrollY > 0) {
            trackingTopPull = false
          }
        }
        MotionEvent.ACTION_UP -> {
          if (trackingTopPull && scrollY == 0 && (event.y - startY) > 220f) {
            onPullRefresh?.invoke()
          }
          trackingTopPull = false
        }
        MotionEvent.ACTION_CANCEL -> {
          trackingTopPull = false
        }
      }
    }
    return super.onTouchEvent(event)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebRunnerScreen(
  targetUrl: String,
  siteTitleHint: String,
  preferences: AppPreferences,
  reloadTrigger: Int = 0,
  onOpenSiteHub: () -> Unit,
  onOpenAddProduct: () -> Unit,
  onOpenSettings: () -> Unit,
  onSaveSite: (url: String, title: String?) -> Unit,
  onToggleDesktopMode: (Boolean) -> Unit,
  onToggleFullscreenMode: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val resources = LocalAppResources.current
  val isImeVisible = WindowInsets.ime.getBottom(density) > 0

  var webViewRef by remember { mutableStateOf<PullAwareWebView?>(null) }
  var currentUrl by remember(targetUrl) { mutableStateOf(targetUrl) }
  var pageTitle by remember(targetUrl) { mutableStateOf(siteTitleHint) }
  var loadProgress by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(true) }
  var canGoBack by remember { mutableStateOf(false) }
  var canGoForward by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showQuickSheet by remember { mutableStateOf(false) }
  var lastBackPressTime by remember { mutableLongStateOf(0L) }
  var customVideoView by remember { mutableStateOf<View?>(null) }
  var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

  var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
  val filePickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
      pendingFileCallback?.onReceiveValue(uris.toTypedArray())
      pendingFileCallback = null
    }

  val defaultUserAgent = remember {
    runCatching { WebSettings.getDefaultUserAgent(context) }.getOrNull()
  }

  DisposableEffect(Unit) {
    onDispose {
      pendingFileCallback?.onReceiveValue(null)
      pendingFileCallback = null
      webViewRef?.apply {
        stopLoading()
        destroy()
      }
      webViewRef = null
    }
  }

  // Sync dynamic settings (JS, Desktop UA, Pull-to-refresh) whenever preferences change
  LaunchedEffect(
    webViewRef,
    preferences.desktopMode,
    preferences.javaScriptEnabled,
    preferences.pullToRefreshEnabled,
  ) {
    val wv = webViewRef ?: return@LaunchedEffect
    wv.pullEnabled = preferences.pullToRefreshEnabled
    val settings = wv.settings
    val jsChanged = settings.javaScriptEnabled != preferences.javaScriptEnabled
    settings.javaScriptEnabled = preferences.javaScriptEnabled

    val desiredUa = if (preferences.desktopMode) DESKTOP_USER_AGENT else defaultUserAgent
    val uaChanged = settings.userAgentString != desiredUa
    if (uaChanged && desiredUa != null) {
      settings.userAgentString = desiredUa
    }
    if (jsChanged || uaChanged) {
      wv.reload()
    }
  }

  // Load new targetUrl if switched from SiteHub
  LaunchedEffect(webViewRef, targetUrl) {
    val wv = webViewRef ?: return@LaunchedEffect
    if (targetUrl.isNotBlank() && wv.url != targetUrl) {
      errorMessage = null
      isLoading = true
      wv.loadUrl(targetUrl)
    }
  }

  LaunchedEffect(reloadTrigger) {
    if (reloadTrigger > 0) {
      errorMessage = null
      isLoading = true
      webViewRef?.reload()
    }
  }

  BackHandler {
    val customView = customVideoView
    if (customView != null) {
      customViewCallback?.onCustomViewHidden()
      customVideoView = null
      customViewCallback = null
      return@BackHandler
    }
    if (showQuickSheet) {
      showQuickSheet = false
      return@BackHandler
    }
    val wv = webViewRef
    if (wv != null && wv.canGoBack()) {
      wv.goBack()
    } else {
      val now = System.currentTimeMillis()
      if (now - lastBackPressTime < 2000L) {
        (context as? Activity)?.finish()
      } else {
        lastBackPressTime = now
        Toast.makeText(
          context,
          resources.getString(R.string.runner_press_back_again),
          Toast.LENGTH_SHORT,
        ).show()
      }
    }
  }

  val shareLabel = appString(R.string.runner_share_link)
  val downloadStartedTemplate = appString(R.string.runner_download_started, "%1\$s")
  val downloadFailedMsg = appString(R.string.runner_download_failed)
  val externalAppErrorMsg = appString(R.string.runner_external_app_error)
  val siteSavedMsg = appString(R.string.runner_site_saved_toast)

  fun shareCurrentPage() {
    val urlToShare = currentUrl.ifBlank { targetUrl }
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, pageTitle.ifBlank { siteTitleHint })
        putExtra(Intent.EXTRA_TEXT, urlToShare)
      }
    runCatching { context.startActivity(Intent.createChooser(intent, shareLabel)) }
  }

  fun openInExternalBrowser() {
    val urlToOpen = currentUrl.ifBlank { targetUrl }
    runCatching {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlToOpen)))
    }.onFailure {
      Toast.makeText(context, externalAppErrorMsg, Toast.LENGTH_SHORT).show()
    }
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.statusBars)
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      if (!preferences.fullscreenMode) {
        WebRunnerTopBar(
          title = pageTitle.ifBlank { siteTitleHint.ifBlank { UrlUtils.deriveDisplayName(currentUrl) } },
          url = currentUrl,
          isLoading = isLoading,
          canGoBack = canGoBack,
          canGoForward = canGoForward,
          isDesktopMode = preferences.desktopMode,
          showOverflowMenu = showOverflowMenu,
          onToggleOverflowMenu = { showOverflowMenu = it },
          onBack = { webViewRef?.goBack() },
          onForward = { webViewRef?.goForward() },
          onReloadOrStop = {
            val wv = webViewRef ?: return@WebRunnerTopBar
            if (isLoading) {
              wv.stopLoading()
              isLoading = false
            } else {
              errorMessage = null
              wv.reload()
            }
          },
          onOpenSiteHub = onOpenSiteHub,
          onOpenAddProduct = onOpenAddProduct,
          onSaveSite = {
            onSaveSite(currentUrl.ifBlank { targetUrl }, pageTitle)
            Toast.makeText(context, siteSavedMsg, Toast.LENGTH_SHORT).show()
          },
          onShare = ::shareCurrentPage,
          onOpenExternal = ::openInExternalBrowser,
          onToggleDesktopMode = { onToggleDesktopMode(!preferences.desktopMode) },
          onEnableFullscreen = { onToggleFullscreenMode(true) },
          onOpenSettings = onOpenSettings,
        )
      }

      AnimatedVisibility(
        visible = isLoading && loadProgress in 1..99,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        LinearProgressIndicator(
          progress = { loadProgress / 100f },
          modifier = Modifier.fillMaxWidth().height(3.dp),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
      }

      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(
              if (preferences.fullscreenMode) {
                WindowInsets.ime
              } else {
                WindowInsets.navigationBars.union(WindowInsets.ime)
              }
            )
      ) {
        AndroidView(
          modifier = Modifier.fillMaxSize().testTag("web_runner_webview"),
          factory = { ctx ->
            PullAwareWebView(ctx).apply {
              layoutParams =
                ViewGroup.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                )
              pullEnabled = preferences.pullToRefreshEnabled
              onPullRefresh = {
                errorMessage = null
                reload()
              }

              val currentWebView = this
              CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(currentWebView, true)
              }

              settings.apply {
                javaScriptEnabled = preferences.javaScriptEnabled
                domStorageEnabled = true
                databaseEnabled = true
                loadsImagesAutomatically = true
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                allowFileAccess = false
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(true)
                if (preferences.desktopMode) {
                  userAgentString = DESKTOP_USER_AGENT
                }
              }

              setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                runCatching {
                  val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                  val request =
                    DownloadManager.Request(Uri.parse(url)).apply {
                      setMimeType(mimetype)
                      addRequestHeader("User-Agent", userAgent)
                      val cookies = CookieManager.getInstance().getCookie(url)
                      if (!cookies.isNullOrBlank()) {
                        addRequestHeader("Cookie", cookies)
                      }
                      setTitle(fileName)
                      setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                      )
                      setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    }
                  val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                  dm.enqueue(request)
                  Toast.makeText(
                    ctx,
                    String.format(downloadStartedTemplate, fileName),
                    Toast.LENGTH_SHORT,
                  ).show()
                }.onFailure {
                  runCatching {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                  }.onFailure {
                    Toast.makeText(ctx, downloadFailedMsg, Toast.LENGTH_SHORT).show()
                  }
                }
              }

              webViewClient =
                object : WebViewClient() {
                  override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                  ): Boolean {
                    val uri = request?.url ?: return false
                    return handleExternalOrMessagingUri(
                      context = ctx,
                      webView = view,
                      uri = uri,
                      externalAppErrorMsg = externalAppErrorMsg,
                    )
                  }

                  override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    isLoading = true
                    errorMessage = null
                    if (!url.isNullOrBlank()) {
                      currentUrl = url
                    }
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                  }

                  override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    isLoading = false
                    loadProgress = 100
                    if (!url.isNullOrBlank()) {
                      currentUrl = url
                    }
                    view?.title?.takeIf { it.isNotBlank() && !it.startsWith("http") }?.let {
                      pageTitle = it
                    }
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                  }

                  override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                  ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                      val code = error?.errorCode ?: 0
                      // Ignore benign request cancellations during redirects
                      if (code != ERROR_UNSUPPORTED_SCHEME && code != -1) {
                        isLoading = false
                        errorMessage = error?.description?.toString()
                      }
                    }
                  }
                }

              webChromeClient =
                object : WebChromeClient() {
                  override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                    if (newProgress >= 100) {
                      isLoading = false
                    }
                  }

                  override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank() && !title.startsWith("http")) {
                      pageTitle = title
                    }
                  }

                  override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                  ): Boolean {
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = filePathCallback
                    val acceptTypes =
                      fileChooserParams?.acceptTypes
                        ?.filter { it.isNotBlank() }
                        ?.toTypedArray()
                        ?.takeIf { it.isNotEmpty() }
                        ?: arrayOf("*/*")
                    return runCatching {
                      filePickerLauncher.launch(acceptTypes)
                      true
                    }.getOrElse {
                      pendingFileCallback?.onReceiveValue(null)
                      pendingFileCallback = null
                      false
                    }
                  }

                  override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (customVideoView != null) {
                      callback?.onCustomViewHidden()
                      return
                    }
                    customVideoView = view
                    customViewCallback = callback
                  }

                  override fun onHideCustomView() {
                    customViewCallback?.onCustomViewHidden()
                    customVideoView = null
                    customViewCallback = null
                  }

                  override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                  ): Boolean {
                    val hitExtra = view?.hitTestResult?.extra
                    if (!hitExtra.isNullOrBlank()) {
                      val hitUri = runCatching { Uri.parse(hitExtra) }.getOrNull()
                      if (hitUri != null && UrlUtils.isExternalMessagingUrl(hitExtra)) {
                        handleExternalOrMessagingUri(
                          context = ctx,
                          webView = view,
                          uri = hitUri,
                          externalAppErrorMsg = externalAppErrorMsg,
                        )
                        return false
                      }
                    }

                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    val popupWebView = WebView(ctx).apply {
                      var handled = false
                      webViewClient =
                        object : WebViewClient() {
                          override fun shouldOverrideUrlLoading(
                            popup: WebView?,
                            request: WebResourceRequest?,
                          ): Boolean {
                            val targetUri = request?.url ?: return false
                            if (!handled) {
                              handled = true
                              val intercepted =
                                handleExternalOrMessagingUri(
                                  context = ctx,
                                  webView = view,
                                  uri = targetUri,
                                  externalAppErrorMsg = externalAppErrorMsg,
                                )
                              if (!intercepted) {
                                view?.loadUrl(targetUri.toString())
                              }
                              popup?.destroy()
                            }
                            return true
                          }

                          override fun onPageStarted(
                            popup: WebView?,
                            url: String?,
                            favicon: Bitmap?,
                          ) {
                            if (!handled && !url.isNullOrBlank()) {
                              handled = true
                              val targetUri = Uri.parse(url)
                              val intercepted =
                                handleExternalOrMessagingUri(
                                  context = ctx,
                                  webView = view,
                                  uri = targetUri,
                                  externalAppErrorMsg = externalAppErrorMsg,
                                )
                              if (!intercepted) {
                                view?.loadUrl(url)
                              }
                              popup?.stopLoading()
                              popup?.destroy()
                            }
                          }
                        }
                    }
                    transport.webView = popupWebView
                    resultMsg.sendToTarget()
                    return true
                  }
                }

              webViewRef = this
              if (targetUrl.isNotBlank()) {
                loadUrl(targetUrl)
              }
            }
          },
          update = { wv ->
            wv.pullEnabled = preferences.pullToRefreshEnabled
          },
        )

        // Friendly Native Error Overlay
        if (errorMessage != null) {
          WebErrorOverlay(
            url = currentUrl,
            detail = errorMessage,
            onRetry = {
              errorMessage = null
              isLoading = true
              webViewRef?.reload()
            },
            onChangeWebsite = onOpenSiteHub,
          )
        }

        // Fullscreen App Mode floating pill
        if (preferences.fullscreenMode && errorMessage == null && !isImeVisible) {
          SmallFloatingActionButton(
            onClick = { showQuickSheet = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier =
              Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
                .minimumInteractiveComponentSize()
                .testTag("fullscreen_quick_menu_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = appString(R.string.runner_quick_menu),
            )
          }
        }
      }
    }

    // HTML5 Fullscreen video overlay
    customVideoView?.let { videoView ->
      AndroidView(
        factory = { ctx ->
          FrameLayout(ctx).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            (videoView.parent as? ViewGroup)?.removeView(videoView)
            addView(
              videoView,
              FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              ),
            )
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (showQuickSheet) {
      ModalBottomSheet(
        onDismissRequest = { showQuickSheet = false },
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        QuickControlsSheetContent(
          title = pageTitle.ifBlank { siteTitleHint },
          url = currentUrl,
          canGoBack = canGoBack,
          canGoForward = canGoForward,
          isDesktopMode = preferences.desktopMode,
          onBack = {
            webViewRef?.goBack()
            showQuickSheet = false
          },
          onForward = {
            webViewRef?.goForward()
            showQuickSheet = false
          },
          onReload = {
            errorMessage = null
            webViewRef?.reload()
            showQuickSheet = false
          },
          onOpenSiteHub = {
            showQuickSheet = false
            onOpenSiteHub()
          },
          onOpenAddProduct = {
            showQuickSheet = false
            onOpenAddProduct()
          },
          onSaveSite = {
            onSaveSite(currentUrl.ifBlank { targetUrl }, pageTitle)
            Toast.makeText(context, siteSavedMsg, Toast.LENGTH_SHORT).show()
            showQuickSheet = false
          },
          onShare = {
            showQuickSheet = false
            shareCurrentPage()
          },
          onOpenExternal = {
            showQuickSheet = false
            openInExternalBrowser()
          },
          onToggleDesktop = { onToggleDesktopMode(!preferences.desktopMode) },
          onExitFullscreen = {
            onToggleFullscreenMode(false)
            showQuickSheet = false
          },
          onOpenSettings = {
            showQuickSheet = false
            onOpenSettings()
          },
        )
      }
    }
  }
}

@Composable
private fun WebRunnerTopBar(
  title: String,
  url: String,
  isLoading: Boolean,
  canGoBack: Boolean,
  canGoForward: Boolean,
  isDesktopMode: Boolean,
  showOverflowMenu: Boolean,
  onToggleOverflowMenu: (Boolean) -> Unit,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onOpenSiteHub: () -> Unit,
  onOpenAddProduct: () -> Unit,
  onSaveSite: () -> Unit,
  onShare: () -> Unit,
  onOpenExternal: () -> Unit,
  onToggleDesktopMode: () -> Unit,
  onEnableFullscreen: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val isHttps = UrlUtils.isSecureHttps(url)
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          enabled = canGoBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("web_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = appString(R.string.runner_back),
          )
        }

        Column(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
              contentDescription =
                if (isHttps) appString(R.string.runner_ssl_secure)
                else appString(R.string.runner_ssl_insecure),
              tint = if (isHttps) SecureGreen else WarningAmber,
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = UrlUtils.extractHost(url),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        IconButton(
          onClick = onReloadOrStop,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("web_reload_button"),
        ) {
          Icon(
            imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
            contentDescription =
              if (isLoading) appString(R.string.runner_stop) else appString(R.string.runner_reload),
          )
        }

        IconButton(
          onClick = onOpenAddProduct,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("web_add_product_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.AddBox,
            contentDescription = appString(R.string.product_add_action),
            tint = MaterialTheme.colorScheme.primary,
          )
        }

        IconButton(
          onClick = onOpenSiteHub,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("web_hub_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = appString(R.string.runner_switch_site),
          )
        }

        Box {
          IconButton(
            onClick = { onToggleOverflowMenu(true) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("web_more_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.MoreVert,
              contentDescription = appString(R.string.runner_more_options),
            )
          }

          DropdownMenu(
            expanded = showOverflowMenu,
            onDismissRequest = { onToggleOverflowMenu(false) },
          ) {
            DropdownMenuItem(
              text = { Text(appString(R.string.product_add_action)) },
              leadingIcon = {
                Icon(
                  Icons.Rounded.AddBox,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              onClick = {
                onToggleOverflowMenu(false)
                onOpenAddProduct()
              },
            )
            DropdownMenuItem(
              text = { Text(appString(R.string.runner_forward)) },
              leadingIcon = {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
              },
              enabled = canGoForward,
              onClick = {
                onToggleOverflowMenu(false)
                onForward()
              },
            )
            DropdownMenuItem(
              text = { Text(appString(R.string.runner_bookmark_site)) },
              leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, contentDescription = null) },
              onClick = {
                onToggleOverflowMenu(false)
                onSaveSite()
              },
            )
            DropdownMenuItem(
              text = { Text(appString(R.string.runner_share_link)) },
              leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
              onClick = {
                onToggleOverflowMenu(false)
                onShare()
              },
            )
            DropdownMenuItem(
              text = { Text(appString(R.string.runner_open_external)) },
              leadingIcon = {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
              },
              onClick = {
                onToggleOverflowMenu(false)
                onOpenExternal()
              },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            DropdownMenuItem(
              text = { Text(appString(R.string.runner_desktop_mode)) },
              leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null) },
              trailingIcon = {
                Switch(
                  checked = isDesktopMode,
                  onCheckedChange = null,
                )
              },
              onClick = {
                onToggleOverflowMenu(false)
                onToggleDesktopMode()
              },
            )
            DropdownMenuItem(
              text = { Text(appString(R.string.runner_fullscreen_mode)) },
              leadingIcon = { Icon(Icons.Rounded.Fullscreen, contentDescription = null) },
              onClick = {
                onToggleOverflowMenu(false)
                onEnableFullscreen()
              },
            )
            DropdownMenuItem(
              text = { Text(appString(R.string.hub_settings_button)) },
              leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
              onClick = {
                onToggleOverflowMenu(false)
                onOpenSettings()
              },
            )
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
private fun QuickControlsSheetContent(
  title: String,
  url: String,
  canGoBack: Boolean,
  canGoForward: Boolean,
  isDesktopMode: Boolean,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReload: () -> Unit,
  onOpenSiteHub: () -> Unit,
  onOpenAddProduct: () -> Unit,
  onSaveSite: () -> Unit,
  onShare: () -> Unit,
  onOpenExternal: () -> Unit,
  onToggleDesktop: () -> Unit,
  onExitFullscreen: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = url,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      QuickActionButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        label = appString(R.string.runner_back),
        enabled = canGoBack,
        onClick = onBack,
        modifier = Modifier.weight(1f),
      )
      QuickActionButton(
        icon = Icons.AutoMirrored.Rounded.ArrowForward,
        label = appString(R.string.runner_forward),
        enabled = canGoForward,
        onClick = onForward,
        modifier = Modifier.weight(1f),
      )
      QuickActionButton(
        icon = Icons.Rounded.Refresh,
        label = appString(R.string.runner_reload),
        enabled = true,
        onClick = onReload,
        modifier = Modifier.weight(1f),
      )
      QuickActionButton(
        icon = Icons.Rounded.Apps,
        label = appString(R.string.runner_switch_site),
        enabled = true,
        onClick = onOpenSiteHub,
        modifier = Modifier.weight(1f),
      )
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Button(
      onClick = onOpenAddProduct,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).minimumInteractiveComponentSize(),
    ) {
      Icon(Icons.Rounded.AddBox, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(appString(R.string.product_add_action))
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onSaveSite,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.runner_bookmark_site), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      OutlinedButton(
        onClick = onShare,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.runner_share_link), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilledTonalButton(
        onClick = onToggleDesktop,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.DesktopWindows, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (isDesktopMode) "${appString(R.string.runner_desktop_mode)} ✓"
          else appString(R.string.runner_desktop_mode),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      FilledTonalButton(
        onClick = onExitFullscreen,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.FullscreenExit, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.runner_exit_fullscreen), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onOpenExternal,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.runner_open_external), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      OutlinedButton(
        onClick = onOpenSettings,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(appString(R.string.hub_settings_button), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun QuickActionButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    color =
      if (enabled) MaterialTheme.colorScheme.surfaceVariant
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint =
          if (enabled) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color =
          if (enabled) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun WebErrorOverlay(
  url: String,
  detail: String?,
  onRetry: () -> Unit,
  onChangeWebsite: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 420.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.size(72.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(34.dp),
          )
        }
      }

      Text(
        text = appString(R.string.error_page_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )

      Text(
        text = appString(R.string.error_page_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Text(
          text = if (!detail.isNullOrBlank()) "$url\n($detail)" else url,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }

      Spacer(Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onChangeWebsite,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("error_change_url_button"),
        ) {
          Text(appString(R.string.error_page_change_url))
        }
        Button(
          onClick = onRetry,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("error_retry_button"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(appString(R.string.error_page_retry))
        }
      }
    }
  }
}

private fun handleExternalOrMessagingUri(
  context: Context,
  webView: WebView?,
  uri: Uri,
  externalAppErrorMsg: String,
): Boolean {
  val rawUrl = uri.toString()
  val scheme = uri.scheme?.lowercase() ?: return false
  if (scheme == "about" || scheme == "data" || scheme == "blob" || scheme == "javascript" || scheme == "file") {
    return false
  }

  if (scheme == "intent") {
    return runCatching {
      val intent = Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
      val launched = runCatching { context.startActivity(intent) }.isSuccess
      if (!launched) {
        val fallback = intent.getStringExtra("browser_fallback_url")
        if (!fallback.isNullOrBlank()) {
          val fallbackUri = Uri.parse(fallback)
          if (UrlUtils.isExternalMessagingUrl(fallback)) {
            handleExternalOrMessagingUri(context, webView, fallbackUri, externalAppErrorMsg)
          } else {
            webView?.loadUrl(fallback)
          }
        } else {
          Toast.makeText(context, externalAppErrorMsg, Toast.LENGTH_SHORT).show()
        }
      }
      true
    }.getOrElse {
      Toast.makeText(context, externalAppErrorMsg, Toast.LENGTH_SHORT).show()
      true
    }
  }

  if (!UrlUtils.isExternalMessagingUrl(rawUrl)) {
    return false
  }

  val whatsAppDeepLink = UrlUtils.buildWhatsAppDeepLinkUrl(rawUrl)
  if (!whatsAppDeepLink.isNullOrBlank()) {
    val openedDirect =
      runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(whatsAppDeepLink)))
      }.isSuccess
    if (openedDirect) {
      return true
    }
  }

  return runCatching {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    true
  }.getOrElse {
    Toast.makeText(context, externalAppErrorMsg, Toast.LENGTH_SHORT).show()
    true
  }
}
