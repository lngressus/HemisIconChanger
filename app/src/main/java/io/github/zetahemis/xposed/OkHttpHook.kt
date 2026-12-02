package io.github.zetahemis.xposed

import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

object OkHttpHook {
    private val avatarKeywords = listOf(
        "avatar",
        "profile",
        "photo",
        "student/image",
        "user/image",
        "uploads/student",
        "uploads/user",
        "uploads/avatar",
        "picture"
    )

    private val excludedKeywords = listOf(
        "logo",
        "banner",
        "icon",
        "favicon",
        "news",
        "qr",
        ".svg",
        ".json"
    )

    fun install(classLoader: ClassLoader) {
        val candidateCalls = listOf(
            "okhttp3.internal.connection.RealCall",
            "okhttp3.RealCall"
        )
        val candidateMethods = listOf(
            "getResponseWithInterceptorChain\$okhttp",
            "getResponseWithInterceptorChain"
        )

        var hookedAny = false
        for (className in candidateCalls) {
            val realCallClass = XposedHelpers.findClassIfExists(className, classLoader) ?: continue
            for (methodName in candidateMethods) {
                val method = XposedHelpers.findMethodExactIfExists(realCallClass, methodName) ?: continue
                XposedBridge.hookMethod(method, object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (!AvatarProvider.isNetworkEnabled()) return
                        val response = param.result ?: return
                        val modified = maybeReplaceAvatarResponse(response, classLoader)
                        if (modified != null) {
                            param.result = modified
                        }
                    }
                })
                hookedAny = true
                AvatarProvider.logInfo("Hooked OkHttp: $className.$methodName")
            }
        }

        if (!hookedAny) {
            AvatarProvider.logDebug("OkHttp RealCall not found in target ClassLoader")
        }
    }

    private fun maybeReplaceAvatarResponse(response: Any, classLoader: ClassLoader): Any? {
        return runCatching {
            val request = XposedHelpers.callMethod(response, "request") ?: return null
            val httpUrl = XposedHelpers.callMethod(request, "url") ?: return null
            val urlString = httpUrl.toString()
            val lowerUrl = urlString.lowercase()

            val contentTypeHeader = runCatching {
                XposedHelpers.callMethod(response, "header", "Content-Type") as? String
            }.getOrNull()?.lowercase().orEmpty()

            val isImageContent = contentTypeHeader.startsWith("image/")
            val matchesKeyword = avatarKeywords.any { lowerUrl.contains(it) }
            val isExcluded = excludedKeywords.any { lowerUrl.contains(it) }

            if (AvatarProvider.debugLog && (isImageContent || matchesKeyword)) {
                AvatarProvider.logDebug("HTTP Inspect -> url=$urlString | type=$contentTypeHeader")
            }

            if (!matchesKeyword || isExcluded) return null
            if (contentTypeHeader.contains("application/json") || contentTypeHeader.contains("text/html")) {
                return null
            }

            val customBytes = AvatarProvider.getActivePngBytes() ?: return null

            val mediaTypeClass = XposedHelpers.findClass("okhttp3.MediaType", classLoader)
            val responseBodyClass = XposedHelpers.findClass("okhttp3.ResponseBody", classLoader)

            val mediaType = runCatching {
                XposedHelpers.callStaticMethod(mediaTypeClass, "parse", "image/png")
            }.getOrNull() ?: runCatching {
                XposedHelpers.callStaticMethod(mediaTypeClass, "get", "image/png")
            }.getOrNull()

            val newBody = XposedHelpers.callStaticMethod(
                responseBodyClass,
                "create",
                mediaType,
                customBytes
            ) ?: return null

            val builder = XposedHelpers.callMethod(response, "newBuilder") ?: return null
            XposedHelpers.callMethod(builder, "code", 200)
            XposedHelpers.callMethod(builder, "message", "OK")
            XposedHelpers.callMethod(builder, "header", "Content-Type", "image/png")
            XposedHelpers.callMethod(builder, "body", newBody)

            val newResponse = XposedHelpers.callMethod(builder, "build")
            AvatarProvider.logDebug("Replaced HTTP avatar response for: $urlString")
            newResponse
        }.getOrNull()
    }
}
