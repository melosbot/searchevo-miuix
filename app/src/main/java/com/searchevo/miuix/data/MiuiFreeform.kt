package com.searchevo.miuix.data

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.Surface
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Method

/**
 * MIUI / HyperOS native freeform launch options.
 *
 * `getActivityOptions(...)` starts with `checkAuthority(context)` on Xiaomi ROMs and returns null
 * for third-party packages not in Xiaomi's allowlist, which previously caused silent fallback to
 * raw `am start --windowingMode 5` (narrow unscaled reflow window). Instead, prefer Xiaomi's
 * ungated `makeActivityOptions(...)` or assemble the same native `ActivityOptions` (logical bounds
 * + `miuiConfigFlag=2` + `freeformScale` + `normalFreeForm=true`) using `MiuiMultiWindowUtils`.
 */
internal object MiuiFreeform {
    private const val CLASS_MULTI_WINDOW_UTILS = "android.util.MiuiMultiWindowUtils"
    private const val CLASS_FREEFORM_MANAGER = "miui.app.MiuiFreeFormManager"
    private const val KEY_WINDOWING_MODE = "android.activity.windowingMode"
    private const val WINDOWING_MODE_FREEFORM = 5
    private const val MIUI_CONFIG_FLAG_FREEFORM = 2

    /** `MiuiMultiWindowUtils` sentinel for "let the ROM pick the default position" (Int.MIN_VALUE / 2). */
    internal const val POS_AUTO = -1073741824

    // Fallback logical bounds ratios matching Xiaomi's default freeform geometry (visual = bounds * 0.7).
    private const val FALLBACK_WIDTH_RATIO = 1.0f
    private const val FALLBACK_HEIGHT_RATIO = 0.737f
    private const val FALLBACK_X_RATIO = 0.15f
    private const val FALLBACK_PORTRAIT_Y_RATIO = 0.109f
    private const val FALLBACK_LANDSCAPE_Y_RATIO = 0.082f
    private const val DEFAULT_PORTRAIT_SCALE = 0.7f

    @Volatile
    private var hiddenApiBypassAttempted = false

    private fun ensureHiddenApiBypass() {
        if (hiddenApiBypassAttempted) return
        hiddenApiBypassAttempted = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                HiddenApiBypass.addHiddenApiExemptions(
                    "Landroid/app/ActivityOptions",
                    "Landroid/util/MiuiMultiWindowUtils",
                    "Lmiui/",
                    "Lcom/miui/",
                )
            }
        }
    }

    private fun loadClassOrNull(name: String): Class<*>? {
        ensureHiddenApiBypass()
        return runCatching { Class.forName(name) }.getOrNull()
    }

    private fun getActivityOptionsFactories(): List<Method> {
        ensureHiddenApiBypass()
        return listOfNotNull(
            resolveGetActivityOptions(CLASS_FREEFORM_MANAGER, hasMiniFlag = true),
            resolveGetActivityOptions(CLASS_MULTI_WINDOW_UTILS, hasMiniFlag = true),
            resolveGetActivityOptions(CLASS_MULTI_WINDOW_UTILS, hasMiniFlag = false),
        )
    }

    private fun resolveGetActivityOptions(owner: String, hasMiniFlag: Boolean): Method? = runCatching {
        val base = arrayOf(Context::class.java, String::class.java, Boolean::class.javaPrimitiveType!!)
        val signature = if (hasMiniFlag) base + Boolean::class.javaPrimitiveType!! else base
        Class.forName(owner).getMethod("getActivityOptions", *signature)
    }.getOrNull()

    val supported: Boolean
        get() = loadClassOrNull(CLASS_MULTI_WINDOW_UTILS) != null || getActivityOptionsFactories().isNotEmpty()

    fun launch(host: Activity, intent: Intent): Boolean {
        val packageName = intent.component?.packageName ?: return false
        val options = options(host, packageName) ?: return false
        return runCatching { host.startActivity(intent, options) }.isSuccess
    }

    internal fun options(host: Context, packageName: String): Bundle? {
        ensureHiddenApiBypass()
        val displayCtx = displayAware(host)
        val utilsClass = loadClassOrNull(CLASS_MULTI_WINDOW_UTILS)

        // 1. Ungated ROM builder used by HyperOS sidebar linkage (`makeActivityOptions`).
        if (utilsClass != null) {
            invokeMakeActivityOptions(utilsClass, displayCtx, packageName)?.let { return it }
            // 2. Assemble the exact same native MIUI options from ungated static helpers.
            assembleNativeOptions(utilsClass, displayCtx, packageName)?.let { return it }
        }

        // 3. Fallback to legacy / allowlisted `getActivityOptions(...)`.
        return invokeLegacyGetActivityOptions(host, packageName)
    }

    private fun findStaticMethod(clazz: Class<*>, name: String, vararg params: Class<*>): Method? =
        runCatching { clazz.getDeclaredMethod(name, *params).apply { isAccessible = true } }.getOrNull()
            ?: runCatching { clazz.getMethod(name, *params) }.getOrNull()

    private fun invokeMakeActivityOptions(
        utilsClass: Class<*>,
        context: Context,
        packageName: String,
    ): Bundle? {
        val result = runCatching {
            findStaticMethod(
                utilsClass,
                "makeActivityOptions",
                Context::class.java,
                String::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
            )?.invoke(null, context, packageName, POS_AUTO, POS_AUTO)
        }.getOrNull() ?: runCatching {
            findStaticMethod(
                utilsClass,
                "makeActivityOptions",
                Context::class.java,
                String::class.java,
                Boolean::class.javaPrimitiveType!!,
            )?.invoke(null, context, packageName, false)
        }.getOrNull() ?: return null

        return extractFreeformBundle(result)
    }

    private fun assembleNativeOptions(
        utilsClass: Class<*>,
        context: Context,
        packageName: String,
    ): Bundle? {
        val landscape = isAppLandscape(utilsClass, context, packageName)
        val normalFreeForm = isNormalFreeForm(utilsClass, context, packageName)
        val systemRect = resolveSystemRect(utilsClass, context, packageName, landscape, normalFreeForm)
        val systemScale = resolveSystemScale(utilsClass, context, packageName, landscape, normalFreeForm)

        val opts = ActivityOptions.makeBasic()
        if (!setLaunchWindowingMode(opts, WINDOWING_MODE_FREEFORM)) return null

        val effectiveScale = systemScale ?: if (!landscape) DEFAULT_PORTRAIT_SCALE else null
        val appliedMiuiExtras = applyMiuiFreeformExtras(opts, effectiveScale, normalFreeForm)

        val rect = systemRect ?: if (appliedMiuiExtras) fallbackRect(context) else null
        if (rect == null || rect.width() <= 0 || rect.height() <= 0) return null

        opts.setLaunchBounds(rect)
        return extractFreeformBundle(opts)
    }

    private fun invokeLegacyGetActivityOptions(host: Context, packageName: String): Bundle? =
        getActivityOptionsFactories().firstNotNullOfOrNull { method ->
            runCatching {
                // Normal interactive freeform, not the minimized corner thumbnail.
                val result = if (method.parameterCount == 4) {
                    method.invoke(null, host, packageName, true, false)
                } else {
                    method.invoke(null, host, packageName, true)
                }
                extractFreeformBundle(result)
            }.getOrNull()
        }

    private fun extractFreeformBundle(result: Any?): Bundle? {
        val bundle = when (result) {
            is ActivityOptions -> result.toBundle()
            is Bundle -> result
            else -> return null
        } ?: return null
        // Some ROMs return basic/fullscreen options when a target is not eligible.
        return bundle.takeIf { it.getInt(KEY_WINDOWING_MODE) == WINDOWING_MODE_FREEFORM }
    }

    @SuppressLint("BlockedPrivateApi", "PrivateApi")
    private fun setLaunchWindowingMode(opts: ActivityOptions, mode: Int): Boolean = runCatching {
        ActivityOptions::class.java
            .getDeclaredMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            .apply { isAccessible = true }
            .invoke(opts, mode)
    }.isSuccess

    /** Applies the MIUI-specific flags that `MiuiMultiWindowUtils.makeActivityOptions()` sets. */
    @SuppressLint("BlockedPrivateApi", "PrivateApi")
    private fun applyMiuiFreeformExtras(
        opts: ActivityOptions,
        scale: Float?,
        normalFreeForm: Boolean,
    ): Boolean {
        var applied = false
        val configFlagOk = runCatching {
            opts.javaClass
                .getDeclaredMethod("setMiuiConfigFlag", Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
                .invoke(opts, MIUI_CONFIG_FLAG_FREEFORM)
        }.isSuccess
        if (configFlagOk) applied = true

        runCatching {
            val injector = opts.javaClass
                .getDeclaredMethod("getActivityOptionsInjector")
                .apply { isAccessible = true }
                .invoke(opts) ?: return@runCatching
            if (scale != null && scale > 0f) {
                val scaleOk = runCatching {
                    injector.javaClass
                        .getDeclaredMethod("setFreeformScale", Float::class.javaPrimitiveType)
                        .apply { isAccessible = true }
                        .invoke(injector, scale)
                }.isSuccess
                if (scaleOk) applied = true
            }
            val normalOk = runCatching {
                injector.javaClass
                    .getDeclaredMethod("setNormalFreeForm", Boolean::class.javaPrimitiveType)
                    .apply { isAccessible = true }
                    .invoke(injector, normalFreeForm)
            }.isSuccess
            if (normalOk) applied = true
        }
        return applied
    }

    private fun isAppLandscape(utilsClass: Class<*>, context: Context, packageName: String): Boolean =
        runCatching {
            val orientation = findStaticMethod(
                utilsClass,
                "getActivityScreenOrientation",
                Context::class.java,
                String::class.java,
            )?.invoke(null, context, packageName) as? Int ?: return@runCatching false
            if (orientation < 0) return@runCatching false
            findStaticMethod(
                utilsClass,
                "isOrientationLandscape",
                Int::class.javaPrimitiveType!!,
            )?.invoke(null, orientation) as? Boolean ?: false
        }.getOrDefault(false)

    private fun isNormalFreeForm(utilsClass: Class<*>, context: Context, packageName: String): Boolean =
        runCatching {
            findStaticMethod(
                utilsClass,
                "isNormalFreeForm",
                Context::class.java,
                String::class.java,
                ComponentName::class.java,
            )?.invoke(null, context, packageName, null) as? Boolean ?: true
        }.getOrDefault(true)

    private fun resolveSystemRect(
        utilsClass: Class<*>,
        context: Context,
        packageName: String,
        landscape: Boolean,
        normalFreeForm: Boolean,
    ): Rect? {
        // 7-arg HyperOS signature: (Context, left, top, isFreeformLandscape, pkg, isNormalFreeForm, desktopActive)
        runCatching {
            findStaticMethod(
                utilsClass,
                "getCustomFreeformRect",
                Context::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
                String::class.java,
                Boolean::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
            )?.invoke(null, context, Int.MIN_VALUE, Int.MIN_VALUE, landscape, packageName, normalFreeForm, false) as? Rect
        }.getOrNull()?.takeIf { it.width() > 0 && it.height() > 0 }?.let { return it }

        // 6-arg HyperOS/MIUI signature: (Context, left, top, isFreeformLandscape, pkg, isNormalFreeForm)
        runCatching {
            findStaticMethod(
                utilsClass,
                "getCustomFreeformRect",
                Context::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
                String::class.java,
                Boolean::class.javaPrimitiveType!!,
            )?.invoke(null, context, POS_AUTO, POS_AUTO, landscape, packageName, normalFreeForm) as? Rect
        }.getOrNull()?.takeIf { it.width() > 0 && it.height() > 0 }?.let { return it }

        // 5-arg signature: (Context, left, top, isNormalFreeForm, pkg)
        runCatching {
            findStaticMethod(
                utilsClass,
                "getCustomFreeformRect",
                Context::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
                String::class.java,
            )?.invoke(null, context, POS_AUTO, POS_AUTO, normalFreeForm, packageName) as? Rect
        }.getOrNull()?.takeIf { it.width() > 0 && it.height() > 0 }?.let { return it }

        // 1-arg fallback: getFreeformRect(Context)
        return runCatching {
            findStaticMethod(utilsClass, "getFreeformRect", Context::class.java)
                ?.invoke(null, context) as? Rect
        }.getOrNull()?.takeIf { it.width() > 0 && it.height() > 0 }
    }

    private fun resolveSystemScale(
        utilsClass: Class<*>,
        context: Context,
        packageName: String,
        landscape: Boolean,
        normalFreeForm: Boolean,
    ): Float? {
        // 5-arg HyperOS signature: (Context, isFreeformLandscape, isNormalFreeForm, desktopActive, pkg)
        runCatching {
            findStaticMethod(
                utilsClass,
                "getOriFreeformScale",
                Context::class.java,
                Boolean::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
                Boolean::class.javaPrimitiveType!!,
                String::class.java,
            )?.invoke(null, context, landscape, normalFreeForm, false, packageName) as? Float
        }.getOrNull()?.takeIf { it > 0f }?.let { return it }

        // 2-arg signature: (Context, isNormalFreeForm)
        runCatching {
            findStaticMethod(
                utilsClass,
                "getOriFreeformScale",
                Context::class.java,
                Boolean::class.javaPrimitiveType!!,
            )?.invoke(null, context, normalFreeForm) as? Float
        }.getOrNull()?.takeIf { it > 0f }?.let { return it }

        // 1-arg signature: (Context)
        return runCatching {
            findStaticMethod(utilsClass, "getOriFreeformScale", Context::class.java)
                ?.invoke(null, context) as? Float
        }.getOrNull()?.takeIf { it > 0f }
    }

    private fun displayAware(context: Context): Context {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return context
        if (runCatching { context.display }.isSuccess) return context
        val display = runCatching {
            context.getSystemService(DisplayManager::class.java)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
        }.getOrNull() ?: return context
        return runCatching { context.createDisplayContext(display) }.getOrDefault(context)
    }

    internal fun fallbackRect(context: Context): Rect? = runCatching {
        val size = Point()
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        if (display != null) {
            @Suppress("DEPRECATION")
            display.getRealSize(size)
            val rotated = display.rotation == Surface.ROTATION_90 || display.rotation == Surface.ROTATION_270
            if (rotated != (size.x > size.y)) {
                val swap = size.x
                size.x = size.y
                size.y = swap
            }
        } else {
            size.x = context.resources.displayMetrics.widthPixels
            size.y = context.resources.displayMetrics.heightPixels
        }
        rectFor(size.x, size.y)
    }.getOrNull()

    internal fun rectFor(width: Int, height: Int): Rect? {
        if (width <= 0 || height <= 0) return null
        val yRatio = if (height >= width) FALLBACK_PORTRAIT_Y_RATIO else FALLBACK_LANDSCAPE_Y_RATIO
        val left = (width * FALLBACK_X_RATIO).toInt()
        val top = (height * yRatio).toInt()
        val pw = (width * FALLBACK_WIDTH_RATIO).toInt().coerceAtLeast(100)
        val ph = (height * FALLBACK_HEIGHT_RATIO).toInt().coerceAtLeast(100)
        return Rect(left, top, left + pw, top + ph)
    }
}
