package io.github.zetahemis.xposed

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import kotlin.math.abs

object UiAvatarHook {
    private val positiveNameHints = listOf(
        "avatar",
        "profile",
        "user_photo",
        "student_photo",
        "user_pic",
        "img_user",
        "iv_user",
        "account_image"
    )

    private val negativeNameHints = listOf(
        "logo",
        "ic_",
        "icon",
        "banner",
        "qr",
        "badge",
        "arrow",
        "close",
        "back"
    )

    fun install() {
        XposedHelpers.findAndHookMethod(
            ImageView::class.java,
            "setImageBitmap",
            Bitmap::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!AvatarProvider.isUiEnabled()) return
                    val view = param.thisObject as? ImageView ?: return
                    val bmp = param.args[0] as? Bitmap ?: return

                    if (shouldReplaceForView(view, bmp.width, bmp.height)) {
                        AvatarProvider.getActiveBitmap()?.let { custom ->
                            param.args[0] = custom
                            AvatarProvider.logDebug("Replaced ImageView.setImageBitmap on ${resolveEntryName(view)}")
                        }
                    }
                }
            }
        )

        XposedHelpers.findAndHookMethod(
            ImageView::class.java,
            "setImageDrawable",
            Drawable::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!AvatarProvider.isUiEnabled()) return
                    val view = param.thisObject as? ImageView ?: return
                    val drawable = param.args[0] as? BitmapDrawable ?: return
                    val bmp = drawable.bitmap ?: return

                    if (shouldReplaceForView(view, bmp.width, bmp.height)) {
                        AvatarProvider.getActiveBitmap()?.let { custom ->
                            if (bmp !== custom) {
                                param.args[0] = BitmapDrawable(view.resources, custom)
                                AvatarProvider.logDebug("Replaced ImageView.setImageDrawable on ${resolveEntryName(view)}")
                            }
                        }
                    }
                }
            }
        )
    }

    private fun shouldReplaceForView(view: ImageView, width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false

        val ownName = resolveEntryName(view).lowercase()
        val parentName = (view.parent as? View)?.let { resolveEntryName(it).lowercase() }.orEmpty()

        if (AvatarProvider.debugLog && width in 64..900 && height in 64..900) {
            AvatarProvider.logDebug("UI Inspect -> id=$ownName parent=$parentName size=${width}x${height}")
        }

        if (negativeNameHints.any { ownName.contains(it) }) return false
        if (positiveNameHints.any { ownName.contains(it) || parentName.contains(it) }) {
            return true
        }

        // Heuristic fallback: square profile photo dimensions (96px..640px) inside a profile-like container
        val isSquare = abs(width - height) <= (maxOf(width, height) * 0.12f)
        val inAvatarRange = width in 96..640 && height in 96..640
        val hasProfileContext = parentName.contains("header") ||
            parentName.contains("student") ||
            parentName.contains("drawer") ||
            parentName.contains("card")

        return isSquare && inAvatarRange && hasProfileContext
    }

    private fun resolveEntryName(view: View): String {
        val id = view.id
        if (id == View.NO_ID) return "no_id"
        return try {
            view.resources.getResourceEntryName(id)
        } catch (_: Resources.NotFoundException) {
            "id_$id"
        }
    }
}
