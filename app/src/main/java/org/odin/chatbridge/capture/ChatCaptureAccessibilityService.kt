package org.odin.chatbridge.capture

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import org.odin.chatbridge.MainActivity

/**
 * User-triggered capture only. No text is collected from accessibility events.
 * A capture happens only when the user presses the system accessibility button.
 */
class ChatCaptureAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {
        // Intentionally do not inspect or persist event content.
    }

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Requesting the accessibility button is declared in service metadata.
    }

    override fun onAccessibilityButtonClicked() {
        val captured = captureVisibleText()
        if (captured.isBlank()) return

        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_CAPTURED_TEXT, captured)
        })
    }

    private fun captureVisibleText(): String {
        val parts = LinkedHashSet<String>()
        val windows = windows ?: listOfNotNull(rootInActiveWindow?.let {
            AccessibilityWindowInfo.obtain().apply { /* fallback handled below */ }
        })
        windows.forEach { window ->
            val root = window.root ?: return@forEach
            collectText(root, parts)
        }
        return parts.joinToString("\n").take(MAX_CAPTURE_CHARS).trim()
    }

    private fun collectText(node: AccessibilityNodeInfo, output: MutableSet<String>) {
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty()) output.add(text)
        val description = node.contentDescription?.toString()?.trim()
        if (!description.isNullOrEmpty()) output.add(description)
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { child ->
                collectText(child, output)
                child.recycle()
            }
        }
    }

    companion object {
        private const val MAX_CAPTURE_CHARS = 20_000
    }
}
