package com.jwg.copyevo

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.jwg.copyevo.logging.FileLog
import com.jwg.copyevo.model.CopyNode
import com.jwg.copyevo.ocr.PaddleOcrEngine
import com.jwg.copyevo.screenContent.screenshot.CaptureScreenService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ActionProxyActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())

    private var bound = false
    private var requestingProjection = false
    private var processing = false
    private var projectionStartMs = 0L
    private var requestedCallerPackage: String? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            FileLog.i(TAG, "capture service connected: $name")
            bound = true
            val binder = service as CaptureScreenService.CaptureBinder
            binder.capture(object : CaptureScreenService.Callback {
                override fun onCaptured(bitmap: Bitmap) {
                    // Release MediaProjection foreground service immediately once the frame is in memory.
                    unbindCaptureService()
                    FileLog.i(TAG, "screen captured bitmap=${bitmap.width}x${bitmap.height}")
                    processBitmap(bitmap)
                }

                override fun onError(error: Throwable) {
                    unbindCaptureService()
                    Log.e(TAG, "Screen capture failed", error)
                    FileLog.e(TAG, "Screen capture failed", error)
                    Toast.makeText(this@ActionProxyActivity, R.string.toast_capture_failed, Toast.LENGTH_SHORT).show()
                    finishAfterCleanup()
                }
            })
        }

        override fun onServiceDisconnected(name: ComponentName) {
            bound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedCallerPackage = intent?.getStringExtra(EXTRA_CALLER_PACKAGE)?.takeIf { it.isNotBlank() }
        FileLog.i(TAG, "onCreate action=${intent?.action}, data=${intent?.data}, caller=$requestedCallerPackage")
        val manager = getSystemService(MediaProjectionManager::class.java)
        requestingProjection = true
        projectionStartMs = System.currentTimeMillis()
        @Suppress("DEPRECATION")
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_MEDIA_PROJECTION)
    }

    @Deprecated("Deprecated in Activity API, kept for MediaProjection compatibility.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        FileLog.i(TAG, "onActivityResult request=$requestCode result=$resultCode hasData=${data != null}")
        requestingProjection = false
        if (requestCode != REQUEST_MEDIA_PROJECTION || resultCode != RESULT_OK || data == null) {
            finishAfterCleanup()
            return
        }

        val service = Intent(this, CaptureScreenService::class.java).apply {
            putExtra(CaptureScreenService.EXTRA_RESULT_CODE, resultCode)
            putExtra(CaptureScreenService.EXTRA_RESULT_DATA, data)
        }
        val delayMs = (300L - (System.currentTimeMillis() - projectionStartMs)).coerceAtLeast(0L)
        handler.postDelayed({
            processing = true
            bound = bindService(service, connection, Context.BIND_AUTO_CREATE)
            FileLog.i(TAG, "bind capture service result=$bound")
            if (!bound) {
                Toast.makeText(this, R.string.toast_capture_failed, Toast.LENGTH_SHORT).show()
                finishAfterCleanup()
            }
        }, delayMs)
    }

    override fun onStop() {
        super.onStop()
        if (!requestingProjection && !processing && !isChangingConfigurations) {
            finishAfterCleanup()
        }
    }

    override fun onDestroy() {
        finishAfterCleanup()
        scope.cancel()
        super.onDestroy()
    }

    private fun processBitmap(bitmap: Bitmap) {
        scope.launch {
            try {
                val nodes = PaddleOcrEngine.detect(applicationContext, bitmap)
                FileLog.d(TAG, "detected nodes=${nodes.size}")
                if (nodes.isEmpty()) {
                    Toast.makeText(this@ActionProxyActivity, R.string.toast_no_text, Toast.LENGTH_SHORT).show()
                } else {
                    sendToSearchEvo(nodes)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "OCR failed", t)
                FileLog.e(TAG, "OCR failed", t)
                Toast.makeText(this@ActionProxyActivity, R.string.toast_ocr_failed, Toast.LENGTH_SHORT).show()
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
                finishAfterCleanup()
            }
        }
    }

    private suspend fun sendToSearchEvo(nodes: ArrayList<CopyNode>): Boolean = withContext(Dispatchers.Main.immediate) {
        if (nodes.isEmpty()) return@withContext false

        val json = nodesToJson(nodes)
        val jsonBytes = json.toByteArray(Charsets.UTF_8).size
        val targetPkg = resolveTargetHostPackage()
        FileLog.i(TAG, "sendToSearchEvo nodes=${nodes.size}, jsonBytes=$jsonBytes, targetPkg=$targetPkg")

        val intent = Intent(Intent.ACTION_VIEW).apply {
            putExtra(EXTRA_IS_COPY_EVO, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (jsonBytes <= MAX_JSON_EXTRA_BYTES) {
            intent.data = Uri.Builder()
                .scheme("searchevo")
                .authority("main")
                .path("/screenContent")
                .build()
            if (targetPkg != null) {
                intent.`package` = targetPkg
            }
            intent.putExtra(EXTRA_SCREEN_CONTENT_JSON, json)
        } else {
            val uri = withContext(Dispatchers.IO) { writeJsonForReceiver(json) }
            val receiverPkg = targetPkg ?: SEARCH_EVO_MIUIX_PACKAGE
            val receiverClass = if (receiverPkg == SEARCH_EVO_LEGACY_PACKAGE) {
                "com.jwg.searchEVO.screenContent.ScreenContentActivity"
            } else {
                "com.searchevo.miuix.ScreenOcrActivity"
            }
            intent.component = ComponentName(receiverPkg, receiverClass)
            intent.data = uri
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            grantUriPermission(receiverPkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        try {
            startActivity(intent)
            FileLog.i(TAG, "SearchEVO activity started")
            true
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "SearchEVO host not installed", e)
            FileLog.e(TAG, "SearchEVO host not installed", e)
            Toast.makeText(this@ActionProxyActivity, R.string.toast_search_evo_missing, Toast.LENGTH_SHORT).show()
            false
        }
    }

    private fun resolveTargetHostPackage(): String? {
        val explicit = requestedCallerPackage
        if (explicit != null && isPackageInstalled(explicit)) return explicit
        if (isPackageInstalled(SEARCH_EVO_MIUIX_PACKAGE)) return SEARCH_EVO_MIUIX_PACKAGE
        if (isPackageInstalled(SEARCH_EVO_LEGACY_PACKAGE)) return SEARCH_EVO_LEGACY_PACKAGE
        return null
    }

    private fun isPackageInstalled(pkg: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(pkg, 0)
            }
            true
        }.getOrDefault(false)
    }

    private fun nodesToJson(nodes: List<CopyNode>): String {
        val array = JSONArray()
        for (node in nodes) {
            val rect = node.bound
            array.put(
                JSONObject()
                    .put("left", rect.left)
                    .put("top", rect.top)
                    .put("width", rect.width())
                    .put("height", rect.height())
                    .put("content", node.content),
            )
        }
        return array.toString()
    }

    private fun writeJsonForReceiver(json: String): Uri {
        val file = File(cacheDir, "screen_content_nodes.json")
        file.writeText(json, Charsets.UTF_8)
        FileLog.i(TAG, "wrote receiver json file path=${file.absolutePath}, bytes=${file.length()}")
        return FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    }

    private fun unbindCaptureService() {
        if (bound) {
            runCatching { unbindService(connection) }
            bound = false
        }
    }

    private fun finishAfterCleanup() {
        handler.removeCallbacksAndMessages(null)
        unbindCaptureService()
        processing = false
        if (!isFinishing) finish()
    }

    companion object {
        private const val TAG = "ActionProxy"
        private const val REQUEST_MEDIA_PROJECTION = 1000
        private const val MAX_JSON_EXTRA_BYTES = 512 * 1024
        private const val EXTRA_CALLER_PACKAGE = "callerPackage"
        private const val SEARCH_EVO_MIUIX_PACKAGE = "com.searchevo.miuix"
        private const val SEARCH_EVO_LEGACY_PACKAGE = "com.jwg.searchEVO"
        private const val EXTRA_IS_COPY_EVO = "isCopyEVO"
        private const val EXTRA_SCREEN_CONTENT_JSON = "ScreenContentNodeJson"
    }
}
