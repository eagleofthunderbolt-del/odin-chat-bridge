package org.odin.chatbridge.capture

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import org.odin.chatbridge.MainActivity

/**
 * The Accessibility button is the explicit user action for either capture or draft
 * insertion. Pending drafts are inserted only into one focused, empty editable
 * node in the official ChatGPT app. This service never presses Send.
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
                handleAccessibilityButton()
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

    private fun handleAccessibilityButton() {
        val prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE)
        val pending = prefs.getString(MainActivity.KEY_PENDING_DRAFT, null)
        if (!pending.isNullOrBlank()) {
            insertPendingDraft(pending)
        } else {
            captureAndOpenReview()
        }
    }

    private fun insertPendingDraft(text: String) {
        val expiresAt = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE)
            .getLong(MainActivity.KEY_DRAFT_EXPIRES, 0L)
        val prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE)
        if (expiresAt <= System.currentTimeMillis()) {
            prefs.edit()
                .remove(MainActivity.KEY_PENDING_DRAFT)
                .remove(MainActivity.KEY_DRAFT_EXPIRES)
                .putString(MainActivity.KEY_LAST_RESULT, MainActivity.RESULT_EXPIRED)
                .apply()
            Toast.makeText(this, "Odin draft expired. Prepare it again.", Toast.LENGTH_LONG).show()
            return
        }

        val root = rootInActiveWindow
        if (root == null) {
            reportUnsafeTarget()
            return
        }

        var focused: AccessibilityNodeInfo? = null
        try {
            if (root.packageName?.toString() != CHATGPT_PACKAGE) {
                reportUnsafeTarget()
                return
            }
            focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            val node = focused ?: run {
                reportUnsafeTarget()
                return
            }
            val safe = DraftTargetPolicy.canInsert(
                isChatGpt = root.packageName?.toString() == CHATGPT_PACKAGE,
                isFocused = node.isFocused,
                isEditable = node.isEditable,
                isEmpty = node.text.isNullOrEmpty(),
                isEnabled = node.isEnabled,
                isVisible = node.isVisibleToUser
            )
            if (!safe) {
                reportUnsafeTarget()
                return
            }

            val args = Bundle().apply {
                putCharSequence(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    text
                )
            }
            val inserted = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            if (inserted) {
                prefs.edit()
                    .remove(MainActivity.KEY_PENDING_DRAFT)
                    .remove(MainActivity.KEY_DRAFT_EXPIRES)
                    .putString(MainActivity.KEY_LAST_RESULT, MainActivity.RESULT_INSERTED)
                    .apply()
                Toast.makeText(
                    this,
                    "Draft inserted. Review the chat and press Send yourself.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                reportUnsafeTarget()
            }
        } catch (_: RuntimeException) {
            reportUnsafeTarget()
        } finally {
            focused?.recycle()
            root.recycle()
        }
    }

    private fun reportUnsafeTarget() {
        getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE).edit()
            .putString(MainActivity.KEY_LAST_RESULT, MainActivity.RESULT_UNSAFE_TARGET)
            .apply()
        Toast.makeText(
            this,
            "Odin did not insert anything. Focus the empty ChatGPT message box and try again.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun captureAndOpenReview() {
        val captured = captureVisibleText()
        if (captured.isBlank()) {
            Toast.makeText(this, "No visible ChatGPT text could be captured.", Toast.LENGTH_SHORT).show()
            return
        }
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

/** Pure policy so the fail-closed target rules can be unit tested. */
internal object DraftTargetPolicy {
    fun canInsert(
        isChatGpt: Boolean,
        isFocused: Boolean,
        isEditable: Boolean,
        isEmpty: Boolean,
        isEnabled: Boolean,
        isVisible: Boolean
    ): Boolean = isChatGpt && isFocused && isEditable && isEmpty && isEnabled && isVisible
}
