package com.kingtheofx.aether

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.net.URLEncoder
import java.util.Locale

private val Night = Color(0xFF080D18)
private val Panel = Color(0xFF111B2C)
private val Panel2 = Color(0xFF17243A)
private val Cyan = Color(0xFF42D9F5)
private val Muted = Color(0xFF91A3BA)
private val White = Color(0xFFF3F7FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AetherApp() }
    }
}

private data class BrowserTab(
    val id: Int,
    var url: String = "https://www.google.com",
    var title: String = "New tab"
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AetherApp() {
    val context = LocalContext.current
    val tabs = remember { mutableStateListOf(BrowserTab(1)) }
    var activeTabId by remember { mutableIntStateOf(1) }
    var nextId by remember { mutableIntStateOf(2) }
    var address by remember { mutableStateOf("https://www.google.com") }
    var currentUrl by remember { mutableStateOf("https://www.google.com") }
    var pageTitle by remember { mutableStateOf("Aether Browser") }
    var progress by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showTabs by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var desktopMode by remember { mutableStateOf(false) }
    var privateMode by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(listOf("https://www.google.com", "https://www.wikipedia.org")) }
    var history by remember { mutableStateOf(listOf<String>()) }

    fun normalize(input: String): String {
        val value = input.trim()
        if (value.isEmpty()) return "https://www.google.com"
        return if (value.contains(" ") || (!value.contains(".") && !value.startsWith("http"))) {
            "https://www.google.com/search?q=" + URLEncoder.encode(value, "UTF-8")
        } else if (!value.startsWith("http://") && !value.startsWith("https://")) {
            "https://$value"
        } else value
    }

    fun load(input: String) {
        val target = normalize(input)
        address = target
        currentUrl = target
        tabs.find { it.id == activeTabId }?.url = target
        webView?.loadUrl(target)
        showBookmarks = false
        showHistory = false
    }

    fun newTab() {
        val tab = BrowserTab(nextId++)
        tabs.add(tab)
        activeTabId = tab.id
        address = tab.url
        currentUrl = tab.url
        webView?.loadUrl(tab.url)
        showTabs = false
    }

    BackHandler(enabled = showMenu || showTabs || showBookmarks || showHistory || (webView?.canGoBack() == true)) {
        when {
            showMenu -> showMenu = false
            showTabs -> showTabs = false
            showBookmarks -> showBookmarks = false
            showHistory -> showHistory = false
            webView?.canGoBack() == true -> webView?.goBack()
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan, background = Night, surface = Panel,
        onPrimary = Night, onBackground = White, onSurface = White
    )) {
        Column(Modifier.fillMaxSize().background(Night)) {
            // Brand header
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(
                    androidx.compose.ui.graphics.Brush.linearGradient(listOf(Cyan, Color(0xFF5577FF)))
                ), contentAlignment = Alignment.Center) {
                    Text("A", color = Night, fontSize = 23.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("AETHER", color = White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                    Text("BROWSER", color = Muted, fontSize = 9.sp, letterSpacing = 3.sp)
                }
                Box(Modifier.clip(CircleShape).background(Panel2).clickable { privateMode = !privateMode }.padding(horizontal = 11.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, null, tint = if (privateMode) Cyan else Muted, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (privateMode) "PRIVATE" else "PROTECTED", color = if (privateMode) Cyan else Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Address / search bar
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(18.dp))
                    .background(Panel2).padding(start = 13.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, null, tint = Cyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(color = White, fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { load(address) }),
                    decorationBox = { inner ->
                        Box {
                            if (address.isEmpty()) Text("Search or enter website", color = Muted, fontSize = 13.sp)
                            inner()
                        }
                    }
                )
                IconButton(onClick = { load(address) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ArrowForward, "Go", tint = Cyan)
                }
            }

            if (loading) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp), color = Cyan, trackColor = Night)
            } else Spacer(Modifier.height(2.dp))

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (showTabs) {
                    Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Your tabs", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("${tabs.size} OPEN", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(16.dp))
                        tabs.toList().forEach { tab ->
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(16.dp))
                                    .background(Panel).clickable {
                                        activeTabId = tab.id
                                        address = tab.url
                                        currentUrl = tab.url
                                        webView?.loadUrl(tab.url)
                                        showTabs = false
                                    }.padding(15.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Language, null, tint = Cyan)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(tab.title, color = White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(tab.url, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = {
                                    tabs.remove(tab)
                                    if (tabs.isEmpty()) newTab()
                                    else if (activeTabId == tab.id) {
                                        activeTabId = tabs.first().id
                                        address = tabs.first().url
                                        webView?.loadUrl(address)
                                    }
                                }) { Icon(Icons.Default.Close, "Close tab", tint = Muted) }
                            }
                        }
                        Button(onClick = { newTab() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan), shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.Add, null, tint = Night)
                            Spacer(Modifier.width(8.dp))
                            Text("New tab", color = Night, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (showBookmarks || showHistory) {
                    Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Text(if (showBookmarks) "Bookmarks" else "History", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        val items = if (showBookmarks) bookmarks else history.reversed()
                        if (items.isEmpty()) Text("Nothing here yet.", color = Muted)
                        items.forEach { item ->
                            Row(Modifier.fillMaxWidth().clickable { load(item) }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (showBookmarks) Icons.Default.Bookmark else Icons.Default.History, null, tint = Cyan)
                                Spacer(Modifier.width(12.dp))
                                Text(item, color = White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            HorizontalDivider(color = Panel2)
                        }
                    }
                } else {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadsImagesAutomatically = true
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.setSupportMultipleWindows(false)
                                settings.javaScriptCanOpenWindowsAutomatically = false
                                settings.userAgentString = if (desktopMode) settings.userAgentString.replace("Mobile", "Desktop") else settings.userAgentString
                                if (privateMode) {
                                    settings.cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
                                    clearCache(true)
                                    clearHistory()
                                    CookieManager.getInstance().removeAllCookies(null)
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val url = request?.url?.toString() ?: return false
                                        if (url.startsWith("http://") || url.startsWith("https://")) return false
                                        return true
                                    }
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                        url?.let {
                                            currentUrl = it
                                            address = it
                                            if (!privateMode) history = (history + it).distinct().takeLast(200)
                                            tabs.find { tab -> tab.id == activeTabId }?.url = it
                                        }
                                        loading = true
                                    }
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        loading = false
                                        pageTitle = view?.title ?: "Aether Browser"
                                        tabs.find { it.id == activeTabId }?.title = pageTitle
                                    }
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        progress = newProgress
                                        loading = newProgress < 100
                                    }
                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        pageTitle = title ?: "Aether Browser"
                                    }
                                }
                                setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                                    try {
                                        val request = DownloadManager.Request(Uri.parse(url))
                                            .setMimeType(mimeType)
                                            .addRequestHeader("User-Agent", userAgent)
                                            .setTitle(android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType))
                                            .setDescription("Downloading with Aether Browser")
                                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                                                android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType))
                                        (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                                    } catch (_: Exception) { }
                                })
                                loadUrl(currentUrl)
                            }.also { webView = it }
                        },
                        update = { webView = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                AnimatedVisibility(visible = !showTabs && !showBookmarks && !showHistory && currentUrl == "https://www.google.com", enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                    // Home is provided by Google; this is intentionally unobtrusive.
                    Spacer(Modifier.height(1.dp))
                }
            }

            // Bottom navigation
            Row(
                Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomAction(Icons.Default.Home, "Home") { load("https://www.google.com") }
                BottomAction(Icons.Default.BookmarkBorder, "Saved") { showBookmarks = true; showHistory = false; showTabs = false }
                BottomAction(Icons.Default.ArrowBack, "Back") { webView?.goBack() }
                BottomAction(Icons.Default.ArrowForward, "Next") { webView?.goForward() }
                Box {
                    BottomAction(Icons.Default.MoreHoriz, "Menu") { showMenu = true }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(Panel)) {
                        MenuItem("New tab", Icons.Default.Add) { newTab() }
                        MenuItem("Tabs (${tabs.size})", Icons.Default.Tab) { showTabs = true; showBookmarks = false; showHistory = false }
                        MenuItem("Bookmarks", Icons.Default.Bookmark) { showBookmarks = true; showHistory = false; showTabs = false }
                        MenuItem("History", Icons.Default.History) { showHistory = true; showBookmarks = false; showTabs = false }
                        MenuItem(if (desktopMode) "Mobile site" else "Desktop site", Icons.Default.Computer) {
                            desktopMode = !desktopMode
                            webView?.settings?.userAgentString = if (desktopMode) webView?.settings?.userAgentString?.replace("Mobile", "Desktop") ?: "" else null
                            webView?.reload()
                        }
                        MenuItem("Add bookmark", Icons.Default.BookmarkAdd) {
                            if (!bookmarks.contains(currentUrl)) bookmarks = bookmarks + currentUrl
                        }
                        MenuItem(if (privateMode) "Turn off private mode" else "Private browsing", Icons.Default.Shield) { privateMode = !privateMode; webView?.clearHistory() }
                        MenuItem("Refresh", Icons.Default.Refresh) { webView?.reload() }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = if (label == "Home") Cyan else Muted, modifier = Modifier.size(21.dp))
        Text(label, color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun MenuItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, color = White, fontSize = 14.sp) },
        leadingIcon = { Icon(icon, null, tint = Cyan) },
        onClick = onClick
    )
}
