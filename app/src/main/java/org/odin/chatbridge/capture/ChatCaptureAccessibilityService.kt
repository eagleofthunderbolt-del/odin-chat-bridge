package org.odin.chatbridge.capture

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityNodeInfo
import org.odin.chatbridge.MainActivity

/**
 * User-triggered capture only. Accessibility events are deliberately ignored.
 * Capture is rejected unless ChatGPT is the active window.
 */
class ChatCaptureAccessibilityService : AccessibilityService() {
    private var buttonController: AccessibilityButtonController? = null
    private var buttonCallback: AccessibilityButtonController.AccessibilityButtonCallback? = null

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {
        // Intentionally do not inspect or persist event content.
    }

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        val controller = accessibilityButtonController
        buttonController = controller
        val callback = object : AccessibilityButtonController.AccessibilityButtonCallback() {
            override fun onClicked(controller: AccessibilityButtonController) {
                captureAndOpenReview()
            }
        }
        buttonCallback = callback
        controller.registerAccessibilityButtonCallback(callback)
    }

    override fun onDestroy() {
        buttonCallback?.let { callback ->
            buttonController?.unregisterAccessibilityButtonCallback(callback)
        }
        buttonCallback = null
        buttonController = null
        super.onDestroy()
    }

    private fun captureAndOpenReview() {
        val captured = captureVisibleText()
        if (captured.isBlank()) return

        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_CAPTURED_TEXT, captured)
        })
    }

    private fun captureVisibleText(): String {
        val root = rootInActiveWindow ?: return ""
        return try {
            if (root.packageName?.toString() != CHATGPT_PACKAGE) return ""
            val parts = LinkedHashSet<String>()
            val visited = intArrayOf(0)
            collectText(root, parts, depth = 0, visited = visited)
            parts.joinToString("\n").take(MAX_CAPTURE_CHARS).trim()
        } catch (_: RuntimeException) {
            // UI trees can change while being traversed. Never crash or return partial
            // content from an unstable tree.
            ""
        } finally {
            root.recycle()
        }
    }

    private fun collectText(
        node: AccessibilityNodeInfo,
        output: MutableSet<String>,
        depth: Int,
        visited: IntArray
    ) {
        if (depth > MAX_TREE_DEPTH || visited[0] >= MAX_TREE_NODES) return
        visited[0]++
        if (!node.isVisibleToUser) return

        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(output::add)
        node.contentDescription?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }?.let(output::add)

        for (index in 0 until node.childCount) {
            if (visited[0] >= MAX_TREE_NODES) break
            val child = node.getChild(index) ?: continue
            try {
                collectText(child, output, depth + 1, visited)
            } finally {
                child.recycle()
            }
        }
    }

    companion object {
        private const val CHATGPT_PACKAGE = "com.openai.chatgpt"
        private const val MAX_CAPTURE_CHARS = 20_000
        private const val MAX_TREE_NODES = 600
        private const val MAX_TREE_DEPTH = 40
    }
}
