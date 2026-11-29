.class public Ldz/setifbook/lite/MainActivity;
.super Landroid/app/Activity;
.source "MainActivity.java"

.field public filePathCallback:Landroid/webkit/ValueCallback;
.field public prefs:Landroid/content/SharedPreferences;
.field public progressBar:Landroid/widget/ProgressBar;
.field public webView:Landroid/webkit/WebView;

.method public constructor <init>()V
    .registers 1
    invoke-direct {p0}, Landroid/app/Activity;-><init>()V
    return-void
.end method

.method public onCreate(Landroid/os/Bundle;)V
    .registers 9
    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    # SharedPreferences("setifbook_lite", MODE_PRIVATE)
    const-string v0, "setifbook_lite"
    const/4 v1, 0x0
    invoke-virtual {p0, v0, v1}, Landroid/app/Activity;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;
    move-result-object v0
    iput-object v0, p0, Ldz/setifbook/lite/MainActivity;->prefs:Landroid/content/SharedPreferences;

    # Root vertical LinearLayout (#006B38 Emerald background)
    new-instance v0, Landroid/widget/LinearLayout;
    invoke-direct {v0, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V
    const/4 v2, 0x1
    invoke-virtual {v0, v2}, Landroid/widget/LinearLayout;->setOrientation(I)V
    const v3, -0xff94c8
    invoke-virtual {v0, v3}, Landroid/view/View;->setBackgroundColor(I)V

    # Top horizontal ProgressBar (MATCH_PARENT x 6px)
    new-instance v3, Landroid/widget/ProgressBar;
    const/4 v4, 0x0
    const v5, 0x01010078
    invoke-direct {v3, p0, v4, v5}, Landroid/widget/ProgressBar;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V
    const/16 v4, 0x64
    invoke-virtual {v3, v4}, Landroid/widget/ProgressBar;->setMax(I)V
    iput-object v3, p0, Ldz/setifbook/lite/MainActivity;->progressBar:Landroid/widget/ProgressBar;

    new-instance v4, Landroid/widget/LinearLayout$LayoutParams;
    const/4 v5, -0x1
    const/4 v6, 0x6
    invoke-direct {v4, v5, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V
    invoke-virtual {v0, v3, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    # Full-screen WebView (MATCH_PARENT x 0dp, weight 1.0f)
    new-instance v3, Landroid/webkit/WebView;
    invoke-direct {v3, p0}, Landroid/webkit/WebView;-><init>(Landroid/content/Context;)V
    iput-object v3, p0, Ldz/setifbook/lite/MainActivity;->webView:Landroid/webkit/WebView;

    new-instance v4, Landroid/widget/LinearLayout$LayoutParams;
    const/high16 v6, 0x3f800000
    invoke-direct {v4, v5, v1, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V
    invoke-virtual {v0, v3, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V

    # CookieManager persistent session cookies (for Laravel Auth & Messenger)
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;
    move-result-object v4
    invoke-virtual {v4, v2}, Landroid/webkit/CookieManager;->setAcceptCookie(Z)V
    invoke-virtual {v4, v3, v2}, Landroid/webkit/CookieManager;->setAcceptThirdPartyCookies(Landroid/webkit/WebView;Z)V

    # WebSettings configuration
    invoke-virtual {v3}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;
    move-result-object v4
    invoke-virtual {v4, v2}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V
    invoke-virtual {v4, v2}, Landroid/webkit/WebSettings;->setDomStorageEnabled(Z)V
    invoke-virtual {v4, v2}, Landroid/webkit/WebSettings;->setDatabaseEnabled(Z)V
    invoke-virtual {v4, v2}, Landroid/webkit/WebSettings;->setLoadWithOverviewMode(Z)V
    invoke-virtual {v4, v2}, Landroid/webkit/WebSettings;->setUseWideViewPort(Z)V
    invoke-virtual {v4, v1}, Landroid/webkit/WebSettings;->setBuiltInZoomControls(Z)V
    invoke-virtual {v4, v1}, Landroid/webkit/WebSettings;->setDisplayZoomControls(Z)V
    invoke-virtual {v4, v1}, Landroid/webkit/WebSettings;->setMediaPlaybackRequiresUserGesture(Z)V
    invoke-virtual {v4, v2}, Landroid/webkit/WebSettings;->setAllowFileAccess(Z)V
    invoke-virtual {v4, v2}, Landroid/webkit/WebSettings;->setAllowContentAccess(Z)V
    const/4 v5, 0x2
    invoke-virtual {v4, v5}, Landroid/webkit/WebSettings;->setMixedContentMode(I)V

    # Append SetifbookLiteAndroid/1.0 to User-Agent
    invoke-virtual {v4}, Landroid/webkit/WebSettings;->getUserAgentString()Ljava/lang/String;
    move-result-object v5
    new-instance v6, Ljava/lang/StringBuilder;
    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V
    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    const-string v5, " SetifbookLiteAndroid/1.0"
    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
    move-result-object v5
    invoke-virtual {v4, v5}, Landroid/webkit/WebSettings;->setUserAgentString(Ljava/lang/String;)V

    # JavaScript Bridge: window.AndroidLite
    new-instance v5, Ldz/setifbook/lite/LiteBridge;
    invoke-direct {v5, p0}, Ldz/setifbook/lite/LiteBridge;-><init>(Ldz/setifbook/lite/MainActivity;)V
    const-string v6, "AndroidLite"
    invoke-virtual {v3, v5, v6}, Landroid/webkit/WebView;->addJavascriptInterface(Ljava/lang/Object;Ljava/lang/String;)V

    # WebViewClient, WebChromeClient (File Upload), DownloadListener
    new-instance v5, Ldz/setifbook/lite/LiteWebClient;
    invoke-direct {v5, p0}, Ldz/setifbook/lite/LiteWebClient;-><init>(Ldz/setifbook/lite/MainActivity;)V
    invoke-virtual {v3, v5}, Landroid/webkit/WebView;->setWebViewClient(Landroid/webkit/WebViewClient;)V

    new-instance v5, Ldz/setifbook/lite/LiteChromeClient;
    invoke-direct {v5, p0}, Ldz/setifbook/lite/LiteChromeClient;-><init>(Ldz/setifbook/lite/MainActivity;)V
    invoke-virtual {v3, v5}, Landroid/webkit/WebView;->setWebChromeClient(Landroid/webkit/WebChromeClient;)V

    new-instance v5, Ldz/setifbook/lite/LiteDownloadListener;
    invoke-direct {v5, p0}, Ldz/setifbook/lite/LiteDownloadListener;-><init>(Ldz/setifbook/lite/MainActivity;)V
    invoke-virtual {v3, v5}, Landroid/webkit/WebView;->setDownloadListener(Landroid/webkit/DownloadListener;)V

    # Route initial intent or saved server URL
    invoke-virtual {p0}, Landroid/app/Activity;->getIntent()Landroid/content/Intent;
    move-result-object v5
    invoke-virtual {p0, v5}, Ldz/setifbook/lite/MainActivity;->handleIncomingIntent(Landroid/content/Intent;)V

    return-void
.end method

.method public handleIncomingIntent(Landroid/content/Intent;)V
    .registers 5
    if-eqz p1, :check_saved

    invoke-virtual {p1}, Landroid/content/Intent;->getData()Landroid/net/Uri;
    move-result-object v0
    if-eqz v0, :check_saved

    invoke-virtual {v0}, Landroid/net/Uri;->getScheme()Ljava/lang/String;
    move-result-object v1
    const-string v2, "setifbook"
    invoke-virtual {v2, v1}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z
    move-result v1
    if-eqz v1, :check_saved

    const-string v1, "url"
    invoke-virtual {v0, v1}, Landroid/net/Uri;->getQueryParameter(Ljava/lang/String;)Ljava/lang/String;
    move-result-object v1
    if-eqz v1, :check_saved

    const-string v2, "http"
    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
    move-result v2
    if-eqz v2, :check_saved

    invoke-virtual {p0, v1}, Ldz/setifbook/lite/MainActivity;->saveServerUrlNative(Ljava/lang/String;)V
    iget-object v0, p0, Ldz/setifbook/lite/MainActivity;->webView:Landroid/webkit/WebView;
    invoke-virtual {v0, v1}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    return-void

    :check_saved
    invoke-virtual {p0}, Ldz/setifbook/lite/MainActivity;->getServerUrlNative()Ljava/lang/String;
    move-result-object v0
    if-eqz v0, :load_hub

    invoke-virtual {v0}, Ljava/lang/String;->length()I
    move-result v1
    if-lez v1, :load_hub

    iget-object v1, p0, Ldz/setifbook/lite/MainActivity;->webView:Landroid/webkit/WebView;
    invoke-virtual {v1, v0}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    return-void

    :load_hub
    iget-object v0, p0, Ldz/setifbook/lite/MainActivity;->webView:Landroid/webkit/WebView;
    const-string v1, "file:///android_asset/lite.html"
    invoke-virtual {v0, v1}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    return-void
.end method

.method public onNewIntent(Landroid/content/Intent;)V
    .registers 2
    invoke-super {p0, p1}, Landroid/app/Activity;->onNewIntent(Landroid/content/Intent;)V
    invoke-virtual {p0, p1}, Landroid/app/Activity;->setIntent(Landroid/content/Intent;)V
    invoke-virtual {p0, p1}, Ldz/setifbook/lite/MainActivity;->handleIncomingIntent(Landroid/content/Intent;)V
    return-void
.end method

.method public saveServerUrlNative(Ljava/lang/String;)V
    .registers 4
    iget-object v0, p0, Ldz/setifbook/lite/MainActivity;->prefs:Landroid/content/SharedPreferences;
    if-eqz v0, :done
    invoke-interface {v0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;
    move-result-object v0
    const-string v1, "server_url"
    invoke-interface {v0, v1, p1}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;
    move-result-object v0
    invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V
    :done
    return-void
.end method

.method public getServerUrlNative()Ljava/lang/String;
    .registers 4
    iget-object v0, p0, Ldz/setifbook/lite/MainActivity;->prefs:Landroid/content/SharedPreferences;
    const-string v1, ""
    if-eqz v0, :done
    const-string v2, "server_url"
    invoke-interface {v0, v2, v1}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    move-result-object v1
    :done
    return-object v1
.end method

.method public loadUrlOnUi(Ljava/lang/String;)V
    .registers 3
    new-instance v0, Ldz/setifbook/lite/LoadUrlTask;
    invoke-direct {v0, p0, p1}, Ldz/setifbook/lite/LoadUrlTask;-><init>(Ldz/setifbook/lite/MainActivity;Ljava/lang/String;)V
    invoke-virtual {p0, v0}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V
    return-void
.end method

.method public onActivityResult(IILandroid/content/Intent;)V
    .registers 6
    invoke-super {p0, p1, p2, p3}, Landroid/app/Activity;->onActivityResult(IILandroid/content/Intent;)V
    const/16 v0, 0x3e9
    if-ne p1, v0, :done

    iget-object v0, p0, Ldz/setifbook/lite/MainActivity;->filePathCallback:Landroid/webkit/ValueCallback;
    if-eqz v0, :done

    invoke-static {p2, p3}, Landroid/webkit/WebChromeClient$FileChooserParams;->parseResult(ILandroid/content/Intent;)[Landroid/net/Uri;
    move-result-object v1
    invoke-interface {v0, v1}, Landroid/webkit/ValueCallback;->onReceiveValue(Ljava/lang/Object;)V
    const/4 v0, 0x0
    iput-object v0, p0, Ldz/setifbook/lite/MainActivity;->filePathCallback:Landroid/webkit/ValueCallback;

    :done
    return-void
.end method

.method public onBackPressed()V
    .registers 2
    iget-object v0, p0, Ldz/setifbook/lite/MainActivity;->webView:Landroid/webkit/WebView;
    if-eqz v0, :super_back
    invoke-virtual {v0}, Landroid/webkit/WebView;->canGoBack()Z
    move-result v0
    if-eqz v0, :super_back
    iget-object v0, p0, Ldz/setifbook/lite/MainActivity;->webView:Landroid/webkit/WebView;
    invoke-virtual {v0}, Landroid/webkit/WebView;->goBack()V
    return-void

    :super_back
    invoke-super {p0}, Landroid/app/Activity;->onBackPressed()V
    return-void
.end method

.method public onPause()V
    .registers 2
    invoke-super {p0}, Landroid/app/Activity;->onPause()V
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;
    move-result-object v0
    invoke-virtual {v0}, Landroid/webkit/CookieManager;->flush()V
    return-void
.end method
