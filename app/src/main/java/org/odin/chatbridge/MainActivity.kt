package org.odin.chatbridge

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * User-controlled review and handoff screen.
 * Cross-device handoff uses Android's system share sheet (for example Quick Share).
 */
class MainActivity : Activity() {
    private var transferText: String = ""
    private lateinit var editor: EditText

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

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val incoming = when {
            intent.hasExtra(EXTRA_CAPTURED_TEXT) ->
                intent.getCharSequenceExtra(EXTRA_CAPTURED_TEXT)?.toString()
            intent.action == Intent.ACTION_SEND && intent.type == "text/plain" ->
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            else -> null
        } ?: return

        transferText = incoming
            .replace("\u0000", "")
            .take(MAX_TEXT_CHARS)
            .trim()
    }

    private fun reviewedText(): String = editor.text.toString().take(MAX_TEXT_CHARS).trim()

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
            text = "Review and edit the captured text. Odin never presses Send."
            textSize = 15f
            setPadding(0, 12, 0, 12)
        })
        root.addView(TextView(this).apply {
            text = "Capture: enable Odin in Android Accessibility settings, open ChatGPT, then press the system Accessibility button while ChatGPT is the active app."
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
                Toast.makeText(this@MainActivity, "Copied. Open the destination ChatGPT chat and paste manually.", Toast.LENGTH_LONG).show()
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
            text = "Clear preview"
            setOnClickListener {
                transferText = ""
                render()
            }
        })
        setContentView(root)
    }

    companion object {
        const val EXTRA_CAPTURED_TEXT = "org.odin.chatbridge.CAPTURED_TEXT"
        private const val MAX_TEXT_CHARS = 20_000
    }
}
