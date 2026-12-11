package org.odin.chatbridge

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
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
        transferText = when {
            intent.hasExtra(EXTRA_CAPTURED_TEXT) -> intent.getStringExtra(EXTRA_CAPTURED_TEXT).orEmpty()
            intent.action == Intent.ACTION_SEND && intent.type == "text/plain" ->
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
            else -> transferText
        }.take(MAX_TEXT_CHARS)
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "Odin Chat Bridge"
            textSize = 26f
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Capture is manual. Review content before sharing it to your other device."
            textSize = 15f
            setPadding(0, 16, 0, 16)
        })
        root.addView(TextView(this).apply {
            text = "To capture: enable Odin under Android Accessibility settings, open the ChatGPT conversation, then press the system Accessibility button."
            textSize = 14f
            setPadding(0, 0, 0, 16)
        })

        val preview = TextView(this).apply {
            text = if (transferText.isBlank()) "No message captured or received yet." else transferText
            textSize = 14f
            setTextIsSelectable(true)
            setPadding(12, 12, 12, 12)
        }
        root.addView(ScrollView(this).apply {
            addView(preview)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        })

        root.addView(Button(this).apply {
            text = "Copy reviewed text"
            isEnabled = transferText.isNotBlank()
            setOnClickListener {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Odin transfer", transferText))
                Toast.makeText(this@MainActivity, "Copied. Open the destination ChatGPT chat and paste manually.", Toast.LENGTH_LONG).show()
            }
        })
        root.addView(Button(this).apply {
            text = "Send to other device"
            isEnabled = transferText.isNotBlank()
            setOnClickListener {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, transferText)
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
