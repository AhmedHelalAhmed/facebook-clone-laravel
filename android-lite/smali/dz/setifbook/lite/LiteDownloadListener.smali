.class public Ldz/setifbook/lite/LiteDownloadListener;
.super Ljava/lang/Object;
.source "LiteDownloadListener.java"
.implements Landroid/webkit/DownloadListener;

.field private final activity:Ldz/setifbook/lite/MainActivity;

.method public constructor <init>(Ldz/setifbook/lite/MainActivity;)V
    .registers 2
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    iput-object p1, p0, Ldz/setifbook/lite/LiteDownloadListener;->activity:Ldz/setifbook/lite/MainActivity;
    return-void
.end method

.method public onDownloadStart(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)V
    .locals 3
    if-eqz p1, :done
    :try_start
    new-instance v0, Landroid/content/Intent;
    const-string v1, "android.intent.action.VIEW"
    invoke-static {p1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;
    move-result-object v2
    invoke-direct {v0, v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V
    iget-object v1, p0, Ldz/setifbook/lite/LiteDownloadListener;->activity:Ldz/setifbook/lite/MainActivity;
    invoke-virtual {v1, v0}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V
    :try_end
    .catch Ljava/lang/Exception; {:try_start .. :try_end} :catch_err
    :catch_err
    :done
    return-void
.end method
