package com.searchevo.miuix

import android.os.Bundle
import android.os.Looper
import android.view.Choreographer
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.AndroidUiFrameClock
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.descendants
import kotlinx.coroutines.Dispatchers
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit

// Robolectric resets frame callbacks between tests. Bind each window to the current
// choreographer instead of reusing a UI dispatcher with a pending callback from a prior test.
internal fun ComponentActivity.bindTestWindowClock() {
    val content = findViewById<ViewGroup>(android.R.id.content)
    content.compositionContext = content.createLifecycleAwareWindowRecomposer(
        Dispatchers.Main + AndroidUiFrameClock(Choreographer.getInstance()),
        lifecycle = lifecycle,
    )
}

internal fun withSearchActivity(screen: Class<out ComponentActivity>, check: ComponentActivity.() -> Unit) {
    val controller = Robolectric.buildActivity(screen).create(Bundle())
    val activity = controller.get()
    activity.bindTestWindowClock()
    controller.start().resume().visible().windowFocusChanged(true)
    try {
        activity.check()
    } finally {
        controller.pause().stop().destroy()
        shadowOf(Looper.getMainLooper()).idle()
    }
}

internal fun ComponentActivity.awaitSearchItem(label: String): SemanticsNode = awaitSearchNode(label) { node ->
    node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true ||
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
}

internal fun ComponentActivity.awaitSearchNode(label: String, matches: (SemanticsNode) -> Boolean): SemanticsNode {
    val root = (window.decorView as ViewGroup).descendants.filterIsInstance<ViewRootForTest>().first()
    fun find(node: SemanticsNode): SemanticsNode? {
        if (matches(node)) return node
        return node.children.firstNotNullOfOrNull(::find)
    }
    repeat(240) {
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idleFor(32, TimeUnit.MILLISECONDS)
        root.measureAndLayoutForTest()
        find(root.semanticsOwner.rootSemanticsNode)?.let { return it }
        Thread.sleep(5)
    }
    error("Missing $label on ${javaClass.simpleName}")
}
