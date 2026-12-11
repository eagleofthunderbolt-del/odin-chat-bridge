package org.odin.chatbridge

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.content.pm.PackageManager
import android.os.Build
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.odin.chatbridge.background.BackgroundWorkScheduler
import org.odin.chatbridge.notifications.BackgroundTaskNotifier
import org.odin.chatbridge.signal.SignalNoiseEngine
import org.odin.chatbridge.signal.SignalInboxStore
import org.odin.chatbridge.signal.SignalChangeDetector
import org.odin.chatbridge.signal.SignalChangeType

/**
 * User-controlled review and handoff screen.
 * Preparing a ChatGPT draft never sends it. The user chooses the destination chat,
 * focuses its empty composer, and explicitly triggers insertion with Android's
 * Accessibility button.
 */
class MainActivity : Activity() {
    private var transferText: String = ""
    private lateinit var editor: EditText
    private lateinit var statusView: TextView
    private lateinit var verifyButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        render()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::statusView.isInitialized) updateStatus()
    }


    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                BackgroundTaskNotifier.setEnabled(this, true)
                Toast.makeText(this, "Background notifications enabled.", Toast.LENGTH_SHORT).show()
            } else {
                BackgroundTaskNotifier.setEnabled(this, false)
                Toast.makeText(this, "Notification permission was not granted.", Toast.LENGTH_LONG).show()
            }
            render()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val incoming = when {
            intent.hasExtra(EXTRA_CAPTURED_TEXT) ->
                intent.getCharSequenceExtra(EXTRA_CAPTURED_TEXT)?.toString()
            intent.action == Intent.ACTION_SEND && intent.type == "text/plain" ->
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            else -> null
        } ?: return

        transferText = incoming.replace("\u0000", "").take(MAX_TEXT_CHARS).trim()
        val capturedAt = System.currentTimeMillis()
        val captureId = "explicit_capture:${java.util.UUID.randomUUID()}"
        SignalInboxStore.add(this, SignalNoiseEngine().analyze(transferText, captureId, capturedAt).items)
    }

    private fun reviewedText(): String = editor.text.toString().take(MAX_TEXT_CHARS).trim()

    private fun updateStatus() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val pending = prefs.getString(KEY_PENDING_DRAFT, null)
        val expiresAt = prefs.getLong(KEY_DRAFT_EXPIRES, 0L)
        val result = prefs.getString(KEY_LAST_RESULT, null)
        val draftStatus = when {
            !pending.isNullOrBlank() && expiresAt > System.currentTimeMillis() ->
                "Draft waiting. In ChatGPT, choose the destination conversation, focus its empty message box, then press Android's Accessibility button. Odin will only insert text, never send."
            result == RESULT_INSERTED ->
                "Draft inserted. Check the conversation, press Send yourself, then return here and confirm the sent message is visible."
            result == RESULT_VERIFIED ->
                "Delivery manually verified by you."
            result == RESULT_UNSAFE_TARGET ->
                "Draft not inserted: Odin could not confirm one focused, empty message field. Nothing was changed."
            result == RESULT_EXPIRED ->
                "The prepared draft expired. Prepare it again if needed."
            else -> "No draft is waiting."
        }
        val tasks = BackgroundWorkScheduler.getRecentTasks(this)
        val latestTask = tasks.firstOrNull()
        val activeCount = tasks.count { it.status in setOf("QUEUED", "RUNNING", "RETRYING") }
        val taskStatus = latestTask?.let {
            listOf(
                "Background queue: ${activeCount} active",
                "Latest: ${it.type} | ${it.status} | attempts: ${it.attempts}",
                it.detail.takeIf { detail -> detail.isNotBlank() }
            ).filterNotNull().joinToString("\n", prefix = "\n")
        } ?: "\nBackground queue: idle"
        statusView.text = draftStatus + taskStatus
        if (::verifyButton.isInitialized) verifyButton.isEnabled = result == RESULT_INSERTED
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "Odin Chat Bridge"
            textSize = 26f
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Review and edit captured text. Odin never presses Send."
            textSize = 15f
            setPadding(0, 12, 0, 12)
        })
        root.addView(TextView(this).apply {
            text = "Capture: enable Odin in Android Accessibility settings, open ChatGPT, then press the system Accessibility button."
            textSize = 14f
            setPadding(0, 0, 0, 12)
        })

        editor = EditText(this).apply {
            setText(transferText)
            hint = "Captured or shared text appears here"
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setTextIsSelectable(true)
            minLines = 8
            maxLines = 18
            setPadding(12, 12, 12, 12)
        }
        root.addView(ScrollView(this).apply {
            isFillViewport = true
            addView(editor, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        })

        statusView = TextView(this).apply {
            textSize = 14f
            setPadding(0, 12, 0, 12)
        }
        root.addView(statusView)

        verifyButton = Button(this).apply {
            text = "Confirm sent message is visible"
            isEnabled = false
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Verify delivery")
                    .setMessage("Only confirm after you have pressed Send in ChatGPT and personally checked that the message is visible in the intended conversation.")
                    .setNegativeButton("Not yet", null)
                    .setPositiveButton("I checked") { _, _ ->
                        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                            .putString(KEY_LAST_RESULT, RESULT_VERIFIED)
                            .apply()
                        updateStatus()
                    }
                    .show()
            }
        }
        root.addView(verifyButton)

        root.addView(Button(this).apply {
            text = "Prepare draft in ChatGPT"
            isEnabled = transferText.isNotBlank()
            setOnClickListener {
                val text = reviewedText()
                if (text.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Nothing to prepare.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val launch = packageManager.getLaunchIntentForPackage(CHATGPT_PACKAGE)
                if (launch == null) {
                    Toast.makeText(this@MainActivity, "ChatGPT is not installed.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                    .putString(KEY_PENDING_DRAFT, text)
                    .putLong(KEY_DRAFT_EXPIRES, System.currentTimeMillis() + DRAFT_TTL_MS)
                    .putString(KEY_LAST_RESULT, null)
                    .apply()
                BackgroundWorkScheduler.scheduleDraftExpiry(this@MainActivity, DRAFT_TTL_MS)
                transferText = text
                updateStatus()
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launch)
                Toast.makeText(
                    this@MainActivity,
                    "Choose the destination chat, focus its empty message box, then press the Accessibility button.",
                    Toast.LENGTH_LONG
                ).show()
            }
        })
        root.addView(Button(this).apply {
            text = "Copy reviewed text"
            isEnabled = transferText.isNotBlank()
            setOnClickListener {
                val text = reviewedText()
                if (text.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Nothing to copy.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                transferText = text
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Odin transfer", text))
                Toast.makeText(this@MainActivity, "Copied. Paste manually into the destination chat.", Toast.LENGTH_LONG).show()
            }
        })
        root.addView(Button(this).apply {
            text = "Send to other device"
            isEnabled = transferText.isNotBlank()
            setOnClickListener {
                val text = reviewedText()
                if (text.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Nothing to share.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                transferText = text
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(send, "Transfer with Android sharing"))
            }
        })
        root.addView(Button(this).apply {
            text = if (BackgroundTaskNotifier.isEnabled(this@MainActivity)) {
                "Background notifications: ON"
            } else {
                "Enable background notifications"
            }
            setOnClickListener {
                if (BackgroundTaskNotifier.isEnabled(this@MainActivity)) {
                    BackgroundTaskNotifier.setEnabled(this@MainActivity, false)
                    Toast.makeText(this@MainActivity, "Background notifications disabled.", Toast.LENGTH_SHORT).show()
                    render()
                } else if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
                } else {
                    BackgroundTaskNotifier.setEnabled(this@MainActivity, true)
                    Toast.makeText(this@MainActivity, "Background notifications enabled.", Toast.LENGTH_SHORT).show()
                    render()
                }
            }
        })
        root.addView(Button(this).apply {
            text = "Signal inbox"
            setOnClickListener { showSignalInbox() }
        })
        root.addView(Button(this).apply {
            text = "Background task manager"
            setOnClickListener { showBackgroundTaskManager() }
        })
        root.addView(Button(this).apply {
            text = "Cancel prepared draft"
            setOnClickListener {
                clearPendingDraft()
                updateStatus()
            }
        })
        root.addView(Button(this).apply {
            text = "Clear preview"
            setOnClickListener {
                transferText = ""
                clearPendingDraft()
                render()
            }
        })
        setContentView(root)
        updateStatus()
    }


    private fun showSignalInbox() {
        val items = SignalInboxStore.recent(this)
        if (items.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Signal inbox")
                .setMessage("No active signals. Capture or share text into ODIN, or restore a dismissed item.")
                .setNeutralButton("Dismissed (${SignalInboxStore.allDismissed(this).size})") { _, _ -> showDismissedSignals() }
                .setPositiveButton("Close", null).show()
            return
        }
        val changes = SignalChangeDetector.analyze(SignalInboxStore.all(this))
        val labels = items.take(30).map { item ->
            val marker = when (changes[item.id]?.type) {
                SignalChangeType.CONFLICT -> " • POTENTIAL CONFLICT"
                SignalChangeType.CHANGED -> " • CHANGED"
                SignalChangeType.UNCHANGED -> " • REPEATED"
                else -> " • NEW"
            }
            "${item.category}$marker • ${item.score}/20 • ${(item.confidence * 100).toInt()}% confidence\n${item.summary}"
        }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Signal inbox (${items.size})")
            .setItems(labels) { _, index ->
                val item = items[index]
                AlertDialog.Builder(this)
                    .setTitle(item.category.name + " • " + (item.confidence * 100).toInt() + "% confidence")
                    .setMessage(buildString {
                        append(item.explanation)
                        append("\\n\\nCurrent evidence:\\n")
                        append(item.evidence.originalText)
                        append("\\n\\nSource: ")
                        append(item.evidence.sourceId)
                        val change = changes[item.id]
                        val related = change?.relatedCandidateId?.let { relatedId ->
                            SignalInboxStore.all(this@MainActivity).firstOrNull { it.id == relatedId }
                        }
                        if (related != null) {
                            append("\\n\\nCompared with earlier evidence (")
                            append(change.type.name)
                            append("):\\n")
                            append(related.evidence.originalText)
                            append("\\n\\nEarlier source: ")
                            append(related.evidence.sourceId)
                            append("\\nCaptured: ")
                            append(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(related.evidence.capturedAtEpochMs)))
                        }
                    })
                    .setNeutralButton(if (item.pinned) "Unpin" else "Pin") { _, _ ->
                        SignalInboxStore.update(this, item.copy(pinned = !item.pinned))
                        showSignalInbox()
                    }
                    .setNegativeButton("Dismiss as noise") { _, _ ->
                        SignalInboxStore.update(this, item.copy(dismissed = true))
                        showSignalInbox()
                    }
                    .setPositiveButton("Close", null).show()
            }
            .setNeutralButton("Dismissed (${SignalInboxStore.allDismissed(this).size})") { _, _ -> showDismissedSignals() }
            .setPositiveButton("Close", null).show()
    }

    private fun showDismissedSignals() {
        val dismissed = SignalInboxStore.allDismissed(this)
        if (dismissed.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Dismissed signals")
                .setMessage("Nothing has been dismissed.")
                .setPositiveButton("Close", null).show()
            return
        }
        val labels = dismissed.take(50).map { "${it.category} • ${it.summary}" }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Dismissed signals (${dismissed.size})")
            .setItems(labels) { _, index ->
                val item = dismissed[index]
                AlertDialog.Builder(this).setTitle(item.category.name)
                    .setMessage(item.summary + "\n\nOriginal evidence:\n" + item.evidence.originalText)
                    .setNegativeButton("Close", null)
                    .setPositiveButton("Restore to inbox") { _, _ ->
                        SignalInboxStore.update(this, item.copy(dismissed = false))
                        showSignalInbox()
                    }.show()
            }.setPositiveButton("Close", null).show()
    }

    private fun showBackgroundTaskManager() {
        val tasks = BackgroundWorkScheduler.getRecentTasks(this)
        if (tasks.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Background tasks")
                .setMessage("The queue is empty. Scheduled work will appear here.")
                .setPositiveButton("Close", null)
                .show()
            return
        }
        val labels = tasks.map { task ->
            val time = java.text.DateFormat.getDateTimeInstance().format(java.util.Date(task.runAt))
            "${task.type}  •  ${task.status}  •  attempts ${task.attempts}\\n$time\\n${task.detail}"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Background tasks (${tasks.size})")
            .setItems(labels) { _, which ->
                val selected = tasks[which]
                if (selected.status in setOf("QUEUED", "RUNNING", "RETRYING")) {
                    AlertDialog.Builder(this)
                        .setTitle("Cancel task?")
                        .setMessage("Cancel ${selected.type}? This stops its scheduled work.")
                        .setNegativeButton("Keep", null)
                        .setPositiveButton("Cancel task") { _, _ ->
                            BackgroundWorkScheduler.cancelTask(this, selected.id)
                            updateStatus()
                            Toast.makeText(this, "Task cancelled.", Toast.LENGTH_SHORT).show()
                        }
                        .show()
                } else {
                    AlertDialog.Builder(this)
                        .setTitle(selected.type + " • " + selected.status)
                        .setMessage(selected.detail.ifBlank { "No additional details." })
                        .setPositiveButton("Close", null)
                        .show()
                }
            }
            .setPositiveButton("Close", null)
            .show()
    }

    private fun clearPendingDraft() {
        BackgroundWorkScheduler.cancelDraftExpiry(this)
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
            .remove(KEY_PENDING_DRAFT)
            .remove(KEY_DRAFT_EXPIRES)
            .putString(KEY_LAST_RESULT, null)
            .apply()
    }

    companion object {
        const val EXTRA_CAPTURED_TEXT = "org.odin.chatbridge.CAPTURED_TEXT"
        const val PREFS_NAME = "odin_transfer"
        const val KEY_PENDING_DRAFT = "pending_draft"
        const val KEY_DRAFT_EXPIRES = "draft_expires_at"
        const val KEY_LAST_RESULT = "last_result"
        const val RESULT_INSERTED = "inserted"
        const val RESULT_UNSAFE_TARGET = "unsafe_target"
        const val RESULT_EXPIRED = "expired"
        const val RESULT_VERIFIED = "verified"
        private const val CHATGPT_PACKAGE = "com.openai.chatgpt"
        private const val DRAFT_TTL_MS = 10 * 60 * 1000L
        private const val REQUEST_NOTIFICATIONS = 4102
        private const val MAX_TEXT_CHARS = 20_000
    }
}
