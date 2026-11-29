.class public Ldz/setifbook/lite/LiteBridge;
.super Ljava/lang/Object;
.source "LiteBridge.java"

.field private final activity:Ldz/setifbook/lite/MainActivity;

.method public constructor <init>(Ldz/setifbook/lite/MainActivity;)V
    .registers 2
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    iput-object p1, p0, Ldz/setifbook/lite/LiteBridge;->activity:Ldz/setifbook/lite/MainActivity;
    return-void
.end method

.method public saveServerUrl(Ljava/lang/String;)V
    .registers 3
    .annotation runtime Landroid/webkit/JavascriptInterface;
    .end annotation

    if-eqz p1, :done
    iget-object v0, p0, Ldz/setifbook/lite/LiteBridge;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v0, p1}, Ldz/setifbook/lite/MainActivity;->saveServerUrlNative(Ljava/lang/String;)V
    :done
    return-void
.end method

.method public getServerUrl()Ljava/lang/String;
    .registers 2
    .annotation runtime Landroid/webkit/JavascriptInterface;
    .end annotation

    iget-object v0, p0, Ldz/setifbook/lite/LiteBridge;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v0}, Ldz/setifbook/lite/MainActivity;->getServerUrlNative()Ljava/lang/String;
    move-result-object v0
    return-object v0
.end method

.method public openServerSettings()V
    .registers 3
    .annotation runtime Landroid/webkit/JavascriptInterface;
    .end annotation

    iget-object v0, p0, Ldz/setifbook/lite/LiteBridge;->activity:Ldz/setifbook/lite/MainActivity;
    const-string v1, "file:///android_asset/lite.html?settings=1"
    invoke-virtual {v0, v1}, Ldz/setifbook/lite/MainActivity;->loadUrlOnUi(Ljava/lang/String;)V
    return-void
.end method

.method public reloadServer()V
    .registers 3
    .annotation runtime Landroid/webkit/JavascriptInterface;
    .end annotation

    iget-object v0, p0, Ldz/setifbook/lite/LiteBridge;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v0}, Ldz/setifbook/lite/MainActivity;->getServerUrlNative()Ljava/lang/String;
    move-result-object v1
    if-eqz v1, :hub
    invoke-virtual {v1}, Ljava/lang/String;->length()I
    move-result v0
    if-lez v0, :hub
    iget-object v0, p0, Ldz/setifbook/lite/LiteBridge;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v0, v1}, Ldz/setifbook/lite/MainActivity;->loadUrlOnUi(Ljava/lang/String;)V
    return-void

    :hub
    iget-object v0, p0, Ldz/setifbook/lite/LiteBridge;->activity:Ldz/setifbook/lite/MainActivity;
    const-string v1, "file:///android_asset/lite.html"
    invoke-virtual {v0, v1}, Ldz/setifbook/lite/MainActivity;->loadUrlOnUi(Ljava/lang/String;)V
    return-void
.end method
