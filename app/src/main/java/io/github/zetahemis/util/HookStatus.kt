package io.github.zetahemis.util

import androidx.annotation.Keep

@Keep
object HookStatus {
    /**
     * Self-hooked by HookEntry when ZetaHemis is loaded inside LSPosed.
     */
    @JvmStatic
    fun isModuleActive(): Boolean = false

    const val TARGET_PACKAGE = "com.tmetjem.hemis"
    const val SHARED_DIR = "/data/local/tmp/zetahemis"
    const val AVATAR_FILE = "$SHARED_DIR/avatar.png"
    const val CONFIG_FILE = "$SHARED_DIR/config.properties"
}
