.class public Ldz/setifbook/lite/LoadUrlTask;
.super Ljava/lang/Object;
.source "LoadUrlTask.java"
.implements Ljava/lang/Runnable;

.field private final activity:Ldz/setifbook/lite/MainActivity;
.field private final url:Ljava/lang/String;

.method public constructor <init>(Ldz/setifbook/lite/MainActivity;Ljava/lang/String;)V
    .registers 3
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    iput-object p1, p0, Ldz/setifbook/lite/LoadUrlTask;->activity:Ldz/setifbook/lite/MainActivity;
    iput-object p2, p0, Ldz/setifbook/lite/LoadUrlTask;->url:Ljava/lang/String;
    return-void
.end method

.method public run()V
    .registers 3
    iget-object v0, p0, Ldz/setifbook/lite/LoadUrlTask;->activity:Ldz/setifbook/lite/MainActivity;
    iget-object v0, v0, Ldz/setifbook/lite/MainActivity;->webView:Landroid/webkit/WebView;
    if-eqz v0, :done
    iget-object v1, p0, Ldz/setifbook/lite/LoadUrlTask;->url:Ljava/lang/String;
    invoke-virtual {v0, v1}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;)V
    :done
    return-void
.end method
