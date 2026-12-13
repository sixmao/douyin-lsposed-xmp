# 抖音 _10_xmp.png -> _12_xmp.png LSPosed 模块

正则：`_10_xmp\.png` 替换为 `_12_xmp.png`

Hook 点：
- `java.net.URL` 全部 String 构造器
- OkHttp：`Request.Builder.url(String/HttpUrl)`、`HttpUrl.parse/get`、`OkHttpClient.newCall(Request)`
- `WebView.loadUrl`
- Glide `RequestManager/RequestBuilder.load(String)`
- Fresco `ImageRequest.fromUri(String)`

作用域：`com.ss.android.ugc.aweme`、`com.ss.android.ugc.aweme.lite`

使用：LSPosed 中启用本模块，勾选抖音，重启抖音。

构建：GitHub Actions 自动构建，产物 `app-debug.apk`。
