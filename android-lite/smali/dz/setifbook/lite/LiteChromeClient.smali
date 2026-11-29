.class public Ldz/setifbook/lite/LiteChromeClient;
.super Landroid/webkit/WebChromeClient;
.source "LiteChromeClient.java"

.field private final activity:Ldz/setifbook/lite/MainActivity;

.method public constructor <init>(Ldz/setifbook/lite/MainActivity;)V
    .registers 2
    invoke-direct {p0}, Landroid/webkit/WebChromeClient;-><init>()V
    iput-object p1, p0, Ldz/setifbook/lite/LiteChromeClient;->activity:Ldz/setifbook/lite/MainActivity;
    return-void
.end method

.method public onProgressChanged(Landroid/webkit/WebView;I)V
    .registers 5
    iget-object v0, p0, Ldz/setifbook/lite/LiteChromeClient;->activity:Ldz/setifbook/lite/MainActivity;
    iget-object v0, v0, Ldz/setifbook/lite/MainActivity;->progressBar:Landroid/widget/ProgressBar;
    if-eqz v0, :done
    invoke-virtual {v0, p2}, Landroid/widget/ProgressBar;->setProgress(I)V
    const/16 v1, 0x64
    if-ge p2, v1, :hide_bar
    const/4 v1, 0x0
    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V
    return-void

    :hide_bar
    const/16 v1, 0x8
    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    :done
    return-void
.end method

.method public onShowFileChooser(Landroid/webkit/WebView;Landroid/webkit/ValueCallback;Landroid/webkit/WebChromeClient$FileChooserParams;)Z
    .registers 7
    const/4 v0, 0x0
    iget-object v1, p0, Ldz/setifbook/lite/LiteChromeClient;->activity:Ldz/setifbook/lite/MainActivity;
    iget-object v2, v1, Ldz/setifbook/lite/MainActivity;->filePathCallback:Landroid/webkit/ValueCallback;
    if-eqz v2, :save_cb
    invoke-interface {v2, v0}, Landroid/webkit/ValueCallback;->onReceiveValue(Ljava/lang/Object;)V

    :save_cb
    iput-object p2, v1, Ldz/setifbook/lite/MainActivity;->filePathCallback:Landroid/webkit/ValueCallback;

    :try_start
    new-instance v1, Landroid/content/Intent;
    const-string v2, "android.intent.action.GET_CONTENT"
    invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
    const-string v2, "android.intent.category.OPENABLE"
    invoke-virtual {v1, v2}, Landroid/content/Intent;->addCategory(Ljava/lang/String;)Landroid/content/Intent;
    const-string v2, "*/*"
    invoke-virtual {v1, v2}, Landroid/content/Intent;->setType(Ljava/lang/String;)Landroid/content/Intent;

    const-string v2, "SETIFBOOK Media"
    invoke-static {v1, v2}, Landroid/content/Intent;->createChooser(Landroid/content/Intent;Ljava/lang/CharSequence;)Landroid/content/Intent;
    move-result-object v1

    iget-object v2, p0, Ldz/setifbook/lite/LiteChromeClient;->activity:Ldz/setifbook/lite/MainActivity;
    const/16 p3, 0x3e9
    invoke-virtual {v2, v1, p3}, Landroid/app/Activity;->startActivityForResult(Landroid/content/Intent;I)V
    :try_end
    .catch Ljava/lang/Exception; {:try_start .. :try_end} :catch_err

    const/4 v0, 0x1
    return v0

    :catch_err
    iget-object v1, p0, Ldz/setifbook/lite/LiteChromeClient;->activity:Ldz/setifbook/lite/MainActivity;
    iput-object v0, v1, Ldz/setifbook/lite/MainActivity;->filePathCallback:Landroid/webkit/ValueCallback;
    const/4 v0, 0x0
    return v0
.end method
