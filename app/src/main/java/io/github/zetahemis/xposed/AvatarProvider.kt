package io.github.zetahemis.xposed

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import de.robv.android.xposed.XposedBridge
import io.github.zetahemis.util.HookStatus
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Properties

object AvatarProvider {
    private const val TAG = "[ZetaHemis]"

    @Volatile
    private var cachedRevision: Long = -1L

    @Volatile
    private var cachedFileStamp: Long = -1L

    @Volatile
    private var squareBitmap: Bitmap? = null

    @Volatile
    private var circleBitmap: Bitmap? = null

    @Volatile
    private var pngBytes: ByteArray? = null

    @Volatile
    var enabled: Boolean = true
        private set

    @Volatile
    var hookMode: String = "HYBRID"
        private set

    @Volatile
    var circleCrop: Boolean = false
        private set

    @Volatile
    var debugLog: Boolean = false
        private set

    fun logDebug(message: String) {
        if (debugLog) {
            XposedBridge.log("$TAG $message")
        }
    }

    fun logInfo(message: String) {
        XposedBridge.log("$TAG $message")
    }

    @Synchronized
    private fun refreshIfNeeded() {
        try {
            val cfgFile = File(HookStatus.CONFIG_FILE)
            var rev = 0L
            if (cfgFile.exists() && cfgFile.canRead()) {
                val props = Properties()
                cfgFile.inputStream().use { props.load(it) }
                enabled = props.getProperty("enabled", "true").toBoolean()
                hookMode = props.getProperty("hookMode", "HYBRID")
                circleCrop = props.getProperty("circleCrop", "false").toBoolean()
                debugLog = props.getProperty("debugLog", "false").toBoolean()
                rev = props.getProperty("revision", "0").toLongOrNull() ?: 0L
            }

            if (!enabled) return

            val imgFile = File(HookStatus.AVATAR_FILE)
            if (!imgFile.exists() || !imgFile.canRead()) {
                squareBitmap = null
                circleBitmap = null
                pngBytes = null
                return
            }

            val fileStamp = imgFile.lastModified() xor imgFile.length()
            if (squareBitmap != null && rev == cachedRevision && fileStamp == cachedFileStamp) {
                return
            }

            val decoded = BitmapFactory.decodeFile(imgFile.absolutePath) ?: return
            val circled = makeCircleBitmap(decoded)
            val activeBmp = if (circleCrop) circled else decoded

            val baos = ByteArrayOutputStream()
            activeBmp.compress(Bitmap.CompressFormat.PNG, 100, baos)

            squareBitmap = decoded
            circleBitmap = circled
            pngBytes = baos.toByteArray()
            cachedRevision = rev
            cachedFileStamp = fileStamp

            logDebug("Loaded custom avatar rev=$rev (${decoded.width}x${decoded.height}, circle=$circleCrop)")
        } catch (t: Throwable) {
            XposedBridge.log("$TAG Failed to refresh avatar cache: ${t.message}")
        }
    }

    fun getActiveBitmap(): Bitmap? {
        refreshIfNeeded()
        if (!enabled) return null
        return if (circleCrop) circleBitmap else squareBitmap
    }

    fun getActivePngBytes(): ByteArray? {
        refreshIfNeeded()
        if (!enabled) return null
        return pngBytes
    }

    fun isNetworkEnabled(): Boolean {
        refreshIfNeeded()
        return enabled && (hookMode == "HYBRID" || hookMode == "NETWORK")
    }

    fun isUiEnabled(): Boolean {
        refreshIfNeeded()
        return enabled && (hookMode == "HYBRID" || hookMode == "UI")
    }

    private fun makeCircleBitmap(src: Bitmap): Bitmap {
        val size = minOf(src.width, src.height)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val r = size / 2f
        canvas.drawCircle(r, r, r, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, (size - src.width) / 2f, (size - src.height) / 2f, paint)
        return out
    }
}
