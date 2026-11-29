.class public Ldz/setifbook/lite/LiteWebClient;
.super Landroid/webkit/WebViewClient;
.source "LiteWebClient.java"

.field private final activity:Ldz/setifbook/lite/MainActivity;

.method public constructor <init>(Ldz/setifbook/lite/MainActivity;)V
    .registers 2
    invoke-direct {p0}, Landroid/webkit/WebViewClient;-><init>()V
    iput-object p1, p0, Ldz/setifbook/lite/LiteWebClient;->activity:Ldz/setifbook/lite/MainActivity;
    return-void
.end method

.method private handleUrl(Ljava/lang/String;)Z
    .registers 6
    const/4 v0, 0x0
    if-nez p1, :non_null
    return v0

    :non_null
    const/4 v1, 0x1

    # Deep link setifbook://connect?url=...
    const-string v2, "setifbook://"
    invoke-virtual {p1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
    move-result v2
    if-eqz v2, :check_external

    invoke-static {p1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;
    move-result-object v2
    const-string v3, "url"
    invoke-virtual {v2, v3}, Landroid/net/Uri;->getQueryParameter(Ljava/lang/String;)Ljava/lang/String;
    move-result-object v2
    if-eqz v2, :ret_true
    iget-object v3, p0, Ldz/setifbook/lite/LiteWebClient;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v3, v2}, Ldz/setifbook/lite/MainActivity;->saveServerUrlNative(Ljava/lang/String;)V
    iget-object v3, p0, Ldz/setifbook/lite/LiteWebClient;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v3, v2}, Ldz/setifbook/lite/MainActivity;->loadUrlOnUi(Ljava/lang/String;)V
    :ret_true
    return v1

    :check_external
    const-string v2, "tel:"
    invoke-virtual {p1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
    move-result v2
    if-nez v2, :open_external

    const-string v2, "mailto:"
    invoke-virtual {p1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
    move-result v2
    if-nez v2, :open_external

    const-string v2, "whatsapp:"
    invoke-virtual {p1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
    move-result v2
    if-nez v2, :open_external

    const-string v2, "https://wa.me/"
    invoke-virtual {p1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
    move-result v2
    if-eqz v2, :keep_in_webview

    :open_external
    :try_start
    new-instance v2, Landroid/content/Intent;
    const-string v3, "android.intent.action.VIEW"
    invoke-static {p1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;
    move-result-object v0
    invoke-direct {v2, v3, v0}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V
    iget-object v0, p0, Ldz/setifbook/lite/LiteWebClient;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v0, v2}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V
    :try_end
    .catch Ljava/lang/Exception; {:try_start .. :try_end} :catch_err
    :catch_err
    return v1

    :keep_in_webview
    return v0
.end method

.method public shouldOverrideUrlLoading(Landroid/webkit/WebView;Ljava/lang/String;)Z
    .registers 4
    invoke-direct {p0, p2}, Ldz/setifbook/lite/LiteWebClient;->handleUrl(Ljava/lang/String;)Z
    move-result v0
    return v0
.end method

.method public shouldOverrideUrlLoading(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Z
    .registers 4
    if-eqz p2, :ret_false
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;
    move-result-object v0
    if-eqz v0, :ret_false
    invoke-virtual {v0}, Landroid/net/Uri;->toString()Ljava/lang/String;
    move-result-object v0
    invoke-direct {p0, v0}, Ldz/setifbook/lite/LiteWebClient;->handleUrl(Ljava/lang/String;)Z
    move-result v0
    return v0

    :ret_false
    const/4 v0, 0x0
    return v0
.end method

.method public onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V
    .registers 3
    invoke-super {p0, p1, p2}, Landroid/webkit/WebViewClient;->onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V
    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;
    move-result-object p1
    invoke-virtual {p1}, Landroid/webkit/CookieManager;->flush()V
    return-void
.end method

.method public onReceivedError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceError;)V
    .registers 5
    invoke-super {p0, p1, p2, p3}, Landroid/webkit/WebViewClient;->onReceivedError(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;Landroid/webkit/WebResourceError;)V
    if-eqz p2, :done
    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->isForMainFrame()Z
    move-result v0
    if-eqz v0, :done

    invoke-interface {p2}, Landroid/webkit/WebResourceRequest;->getUrl()Landroid/net/Uri;
    move-result-object v0
    if-eqz v0, :load_offline
    invoke-virtual {v0}, Landroid/net/Uri;->toString()Ljava/lang/String;
    move-result-object v0
    const-string p3, "file:///android_asset/"
    invoke-virtual {v0, p3}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z
    move-result v0
    if-nez v0, :done

    :load_offline
    const-string v0, "file:///android_asset/lite.html?offline=1"
    invoke-virtual {p1, v0}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V

    :done
    return-void
.end method
