package com.douyin.xmp;

import android.webkit.WebView;

import java.net.URL;
import java.util.Map;
import java.util.regex.Pattern;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * LSPosed module for Douyin (com.ss.android.ugc.aweme).
 *
 * Regex: _10_xmp\.png  ->  _12_xmp.png
 * Hooks every common URL entry point so any loaded link containing
 * _10_xmp.png is rewritten before the request is sent.
 */
public class HookMain implements IXposedHookLoadPackage {

    private static final Pattern PATTERN = Pattern.compile("_10_xmp\\.png");
    private static final String PKG_AWEME = "com.ss.android.ugc.aweme";
    private static final String PKG_AWEME_LITE = "com.ss.android.ugc.aweme.lite";

    public static String replace(String url) {
        if (url == null) return null;
        if (!url.contains("_10_xmp.png")) return url;
        String out = PATTERN.matcher(url).replaceAll("_12_xmp.png");
        try {
            XposedBridge.log("[DouyinXmp] " + url + " -> " + out);
        } catch (Throwable ignored) {
        }
        return out;
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!PKG_AWEME.equals(lpparam.packageName)
                && !PKG_AWEME_LITE.equals(lpparam.packageName)) {
            return;
        }
        XposedBridge.log("[DouyinXmp] hooked " + lpparam.packageName);
        hookJavaNetUrl();
        hookOkHttp(lpparam);
        hookWebView(lpparam);
        hookGlide(lpparam);
        hookFresco(lpparam);
    }

    // --- 1. java.net.URL : covers HttpURLConnection, most image loaders ---
    private void hookJavaNetUrl() {
        try {
            XposedHelpers.findAndHookConstructor(URL.class, String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] instanceof String) {
                        param.args[0] = replace((String) param.args[0]);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] URL(String) hook failed: " + t);
        }
        try {
            XposedHelpers.findAndHookConstructor(URL.class, URL.class, String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[1] instanceof String) {
                        param.args[1] = replace((String) param.args[1]);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] URL(URL,String) hook failed: " + t);
        }
        try {
            XposedHelpers.findAndHookConstructor(URL.class, String.class, String.class, String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    // protocol, host, file
                    if (param.args[2] instanceof String) {
                        param.args[2] = replace((String) param.args[2]);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] URL(p,h,f) hook failed: " + t);
        }
    }

    // --- 2. OkHttp : Douyin's main network stack ---
    private void hookOkHttp(XC_LoadPackage.LoadPackageParam lpparam) {
        ClassLoader cl = lpparam.classLoader;
        // Request.Builder.url(String)
        try {
            Class<?> builder = XposedHelpers.findClass("okhttp3.Request$Builder", cl);
            XposedHelpers.findAndHookMethod(builder, "url", String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] instanceof String) {
                        param.args[0] = replace((String) param.args[0]);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] OkHttp Request.Builder.url(String) failed: " + t);
        }
        // Request.Builder.url(HttpUrl)
        try {
            final Class<?> builder = XposedHelpers.findClass("okhttp3.Request$Builder", cl);
            final Class<?> httpUrl = XposedHelpers.findClass("okhttp3.HttpUrl", cl);
            XposedHelpers.findAndHookMethod(builder, "url", httpUrl, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] != null) {
                        String s = param.args[0].toString();
                        String r = replace(s);
                        if (!r.equals(s)) {
                            Object parsed = XposedHelpers.callStaticMethod(httpUrl, "parse", r);
                            if (parsed != null) param.args[0] = parsed;
                        }
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] OkHttp Request.Builder.url(HttpUrl) failed: " + t);
        }
        // HttpUrl.parse(String) / HttpUrl.get(String)
        try {
            final Class<?> httpUrl = XposedHelpers.findClass("okhttp3.HttpUrl", cl);
            XC_MethodHook hook = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] instanceof String) {
                        param.args[0] = replace((String) param.args[0]);
                    }
                }
            };
            try {
                XposedHelpers.findAndHookMethod(httpUrl, "parse", String.class, hook);
            } catch (Throwable ignored) {
            }
            try {
                XposedHelpers.findAndHookMethod(httpUrl, "get", String.class, hook);
            } catch (Throwable ignored) {
            }
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] OkHttp HttpUrl failed: " + t);
        }
        // OkHttpClient.newCall(Request) - last line of defence: rebuild request
        try {
            final Class<?> client = XposedHelpers.findClass("okhttp3.OkHttpClient", cl);
            final Class<?> request = XposedHelpers.findClass("okhttp3.Request", cl);
            XposedHelpers.findAndHookMethod(client, "newCall", request, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        Object req = param.args[0];
                        if (req == null) return;
                        Object urlObj = XposedHelpers.callMethod(req, "url");
                        if (urlObj == null) return;
                        String s = urlObj.toString();
                        String r = replace(s);
                        if (!r.equals(s)) {
                            Object builder = XposedHelpers.callMethod(req, "newBuilder");
                            XposedHelpers.callMethod(builder, "url", r);
                            param.args[0] = XposedHelpers.callMethod(builder, "build");
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] OkHttp newCall failed: " + t);
        }
        // okhttp3.Request constructor via Builder is already covered; also hook
        // okhttp3.HttpUrl$Builder.addPathSegment etc. is unnecessary - URL is
        // rebuilt at newCall time.
    }

    // --- 3. WebView ---
    private void hookWebView(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "loadUrl", String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] instanceof String) {
                        param.args[0] = replace((String) param.args[0]);
                    }
                }
            });
            XposedHelpers.findAndHookMethod(WebView.class, "loadUrl", String.class, Map.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] instanceof String) {
                        param.args[0] = replace((String) param.args[0]);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[DouyinXmp] WebView hook failed: " + t);
        }
    }

    // --- 4. Glide ---
    private void hookGlide(XC_LoadPackage.LoadPackageParam lpparam) {
        ClassLoader cl = lpparam.classLoader;
        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args.length > 0 && param.args[0] instanceof String) {
                    param.args[0] = replace((String) param.args[0]);
                }
            }
        };
        try {
            Class<?> rm = XposedHelpers.findClass("com.bumptech.glide.RequestManager", cl);
            XposedHelpers.findAndHookMethod(rm, "load", String.class, hook);
        } catch (Throwable ignored) {
        }
        try {
            Class<?> rb = XposedHelpers.findClass("com.bumptech.glide.RequestBuilder", cl);
            XposedHelpers.findAndHookMethod(rb, "load", String.class, hook);
        } catch (Throwable ignored) {
        }
    }

    // --- 5. Fresco (ImageRequest.fromUri) - Douyin also uses Fresco in places ---
    private void hookFresco(XC_LoadPackage.LoadPackageParam lpparam) {
        ClassLoader cl = lpparam.classLoader;
        try {
            Class<?> ir = XposedHelpers.findClass("com.facebook.imagepipeline.request.ImageRequest", cl);
            XposedHelpers.findAndHookMethod(ir, "fromUri", String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args[0] instanceof String) {
                        param.args[0] = replace((String) param.args[0]);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }
}
