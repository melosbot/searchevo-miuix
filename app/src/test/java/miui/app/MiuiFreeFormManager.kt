package miui.app

import android.content.Context

/** Test-only ROM API. No Xiaomi framework classes ship in the app. */
object MiuiFreeFormManager {
    var create: ((Context, String, Boolean, Boolean) -> Any?)? = null

    @JvmStatic
    fun getActivityOptions(context: Context, pkg: String, freeform: Boolean, mini: Boolean): Any? =
        create?.invoke(context, pkg, freeform, mini)
}
