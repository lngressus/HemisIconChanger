package io.github.zetahemis.util

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Properties
import java.util.concurrent.TimeUnit

enum class HookMode(val id: String, val title: String, val subtitle: String) {
    HYBRID(
        "HYBRID",
        "Гибридный (Рекомендуется)",
        "Перехват сети OkHttp3 + подмена ImageView/Drawable"
    ),
    NETWORK(
        "NETWORK",
        "Только сетевой слой",
        "Подмена HTTP-ответа загрузки фото профиля (OkHttp3)"
    ),
    UI(
        "UI",
        "Только UI-слой",
        "Подмена Bitmap/Drawable напрямую в компонентах экрана"
    )
}

data class ZetaConfig(
    val enabled: Boolean = true,
    val hookMode: HookMode = HookMode.HYBRID,
    val circleCrop: Boolean = false,
    val debugLog: Boolean = false,
    val revision: Long = 1L
)

data class TargetAppInfo(
    val installed: Boolean,
    val versionName: String
)

object RootStorageManager {
    private val ioMutex = Mutex()

    suspend fun checkRootAccess(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(3, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@runCatching false
            }
            val output = process.inputStream.bufferedReader().readText()
            process.exitValue() == 0 && output.contains("uid=0")
        }.getOrDefault(false)
    }

    fun getTargetAppInfo(context: Context): TargetAppInfo {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(HookStatus.TARGET_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(HookStatus.TARGET_PACKAGE, 0)
            }
            TargetAppInfo(installed = true, versionName = info.versionName ?: "unknown")
        } catch (_: Exception) {
            TargetAppInfo(installed = false, versionName = "")
        }
    }

    suspend fun decodeUriSafely(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                    val w = info.size.width
                    val h = info.size.height
                    if (w > maxDim || h > maxDim) {
                        val scale = maxDim.toFloat() / maxOf(w, h)
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        }

    fun renderCroppedSquare(
        source: Bitmap,
        scale: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
        outputSize: Int = 512
    ): Bitmap {
        val out = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val baseScale = outputSize.toFloat() / minOf(source.width, source.height).toFloat()
        val totalScale = baseScale * scale

        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(totalScale, totalScale)
            postTranslate(
                outputSize / 2f + offsetXFraction * outputSize,
                outputSize / 2f + offsetYFraction * outputSize
            )
        }
        canvas.drawBitmap(source, matrix, paint)
        return out
    }

    fun applyCircleMask(source: Bitmap): Bitmap {
        val size = minOf(source.width, source.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val radius = size / 2f

        canvas.drawCircle(radius, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val left = (size - source.width) / 2f
        val top = (size - source.height) / 2f
        canvas.drawBitmap(source, left, top, paint)
        return output
    }

    suspend fun loadLocalPreview(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        val localFile = File(context.filesDir, "avatar_active.png")
        if (localFile.exists()) {
            BitmapFactory.decodeFile(localFile.absolutePath)
        } else {
            val shared = File(HookStatus.AVATAR_FILE)
            if (shared.exists() && shared.canRead()) {
                BitmapFactory.decodeFile(shared.absolutePath)
            } else {
                null
            }
        }
    }

    fun loadLocalConfig(context: Context): ZetaConfig {
        val file = File(context.filesDir, "config.properties")
        if (!file.exists()) return ZetaConfig()
        return runCatching {
            val props = Properties()
            file.inputStream().use { props.load(it) }
            val modeStr = props.getProperty("hookMode", HookMode.HYBRID.id)
            val mode = HookMode.entries.find { it.id == modeStr } ?: HookMode.HYBRID
            ZetaConfig(
                enabled = props.getProperty("enabled", "true").toBoolean(),
                hookMode = mode,
                circleCrop = props.getProperty("circleCrop", "false").toBoolean(),
                debugLog = props.getProperty("debugLog", "false").toBoolean(),
                revision = props.getProperty("revision", "1").toLongOrNull() ?: 1L
            )
        }.getOrDefault(ZetaConfig())
    }

    suspend fun syncToSharedStorage(
        context: Context,
        bitmap: Bitmap?,
        config: ZetaConfig
    ): Result<ZetaConfig> = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val updatedConfig = config.copy(revision = config.revision + 1L)

                val localAvatar = File(context.filesDir, "avatar_active.png")
                if (bitmap != null) {
                    FileOutputStream(localAvatar).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }

                val localConfig = File(context.filesDir, "config.properties")
                val props = Properties().apply {
                    setProperty("enabled", updatedConfig.enabled.toString())
                    setProperty("hookMode", updatedConfig.hookMode.id)
                    setProperty("circleCrop", updatedConfig.circleCrop.toString())
                    setProperty("debugLog", updatedConfig.debugLog.toString())
                    setProperty("revision", updatedConfig.revision.toString())
                }
                FileOutputStream(localConfig).use { out ->
                    props.store(out, "ZetaHemis Hook Configuration")
                }

                val sb = StringBuilder()
                sb.append("mkdir -p ${HookStatus.SHARED_DIR} && ")
                sb.append("chmod 755 ${HookStatus.SHARED_DIR} && ")
                if (localAvatar.exists()) {
                    sb.append("cp '${localAvatar.absolutePath}' '${HookStatus.AVATAR_FILE}' && ")
                    sb.append("chmod 644 '${HookStatus.AVATAR_FILE}' && ")
                }
                sb.append("cp '${localConfig.absolutePath}' '${HookStatus.CONFIG_FILE}' && ")
                sb.append("chmod 644 '${HookStatus.CONFIG_FILE}'")

                val process = ProcessBuilder("su", "-c", sb.toString())
                    .redirectErrorStream(true)
                    .start()
                val ok = process.waitFor(4, TimeUnit.SECONDS)
                if (!ok) {
                    process.destroyForcibly()
                    error("Тайм-аут выполнения su-команды")
                }
                if (process.exitValue() != 0) {
                    val err = process.inputStream.bufferedReader().readText()
                    error("Ошибка Root (${process.exitValue()}): $err")
                }

                updatedConfig
            }
        }
    }

    suspend fun clearCustomAvatar(context: Context): Result<Unit> = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                File(context.filesDir, "avatar_active.png").delete()
                val cmd = "rm -f '${HookStatus.AVATAR_FILE}'"
                val process = ProcessBuilder("su", "-c", cmd)
                    .redirectErrorStream(true)
                    .start()
                process.waitFor(3, TimeUnit.SECONDS)
                Unit
            }
        }
    }

    suspend fun forceRestartHemis(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stopProc = ProcessBuilder("su", "-c", "am force-stop ${HookStatus.TARGET_PACKAGE}")
                .redirectErrorStream(true)
                .start()
            stopProc.waitFor(3, TimeUnit.SECONDS)

            val launchIntent = context.packageManager.getLaunchIntentForPackage(HookStatus.TARGET_PACKAGE)
            if (launchIntent != null) {
                launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            }
            Unit
        }
    }
}
