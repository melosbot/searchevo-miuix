package android.util

import android.content.Context
import android.graphics.Rect

/** Test-only Xiaomi framework stub. No Xiaomi framework classes ship in the app. */
object MiuiMultiWindowUtils {
    var makeOptions: ((Context, String, Int, Int) -> Any?)? = null
    var customRect7: ((Context, Int, Int, Boolean, String, Boolean, Boolean) -> Rect?)? = null
    var oriScale5: ((Context, Boolean, Boolean, Boolean, String) -> Float?)? = null
    var screenOrientation: ((Context, String) -> Int)? = null
    var orientationLandscape: ((Int) -> Boolean)? = null

    fun reset() {
        makeOptions = null
        customRect7 = null
        oriScale5 = null
        screenOrientation = null
        orientationLandscape = null
    }

    @JvmStatic
    fun makeActivityOptions(context: Context, pkg: String, left: Int, top: Int): Any? =
        makeOptions?.invoke(context, pkg, left, top)

    @JvmStatic
    fun getCustomFreeformRect(
        context: Context,
        left: Int,
        top: Int,
        isFreeformLandscape: Boolean,
        pkg: String,
        isNormalFreeForm: Boolean,
        desktopActive: Boolean,
    ): Rect? = customRect7?.invoke(context, left, top, isFreeformLandscape, pkg, isNormalFreeForm, desktopActive)

    @JvmStatic
    fun getOriFreeformScale(
        context: Context,
        isFreeformLandscape: Boolean,
        isNormalFreeForm: Boolean,
        desktopActive: Boolean,
        pkg: String,
    ): Float? = oriScale5?.invoke(context, isFreeformLandscape, isNormalFreeForm, desktopActive, pkg)

    @JvmStatic
    fun getActivityScreenOrientation(context: Context, pkg: String): Int =
        screenOrientation?.invoke(context, pkg) ?: -1

    @JvmStatic
    fun isOrientationLandscape(orientation: Int): Boolean =
        orientationLandscape?.invoke(orientation) ?: false
}
