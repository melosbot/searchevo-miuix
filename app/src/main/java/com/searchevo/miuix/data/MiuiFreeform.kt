package com.searchevo.miuix.data

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Bundle
import java.lang.reflect.Method

/** MIUI's logical task bounds and the scale of its surface are a single, ROM-owned pair. */
internal object MiuiFreeform {
    private val factories: List<Method> by lazy {
        val manager = "miui.app.MiuiFreeFormManager"
        val utils = "android.util.MiuiMultiWindowUtils"
        listOfNotNull(factory(manager), factory(utils), factory(utils, hasMiniFlag = false))
    }

    val supported: Boolean get() = factories.isNotEmpty()

    private fun factory(owner: String, hasMiniFlag: Boolean = true): Method? = runCatching {
        val parameters = arrayOf(Context::class.java, String::class.java, Boolean::class.javaPrimitiveType!!)
        val signature = if (hasMiniFlag) parameters + Boolean::class.javaPrimitiveType!! else parameters
        Class.forName(owner).getMethod("getActivityOptions", *signature)
    }.getOrNull()

    fun launch(host: Activity, intent: Intent): Boolean {
        val packageName = intent.component?.packageName ?: return false
        val options = options(host, packageName) ?: return false
        return runCatching { host.startActivity(intent, options) }.isSuccess
    }

    private fun options(host: Activity, packageName: String): Bundle? = factories.firstNotNullOfOrNull { method ->
        runCatching {
            // Normal interactive freeform, not the minimized corner thumbnail.
            val result = if (method.parameterCount == 4) {
                method.invoke(null, host, packageName, true, false)
            } else {
                method.invoke(null, host, packageName, true)
            }
            val bundle = if (result is ActivityOptions) result.toBundle() else result as? Bundle
            // Some ROMs return basic/fullscreen options when a target is not eligible.
            bundle?.takeIf { it.getInt("android.activity.windowingMode") == 5 }
        }.getOrNull()
    }
}
