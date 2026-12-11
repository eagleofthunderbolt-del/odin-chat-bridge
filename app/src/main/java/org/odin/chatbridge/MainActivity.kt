package org.odin.chatbridge

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Initial UI shell. No Accessibility Service is registered or enabled in this foundation build.
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 48, 32, 32)
        }

        content.addView(TextView(this).apply {
            text = "Odin Chat Bridge"
            textSize = 26f
            gravity = Gravity.CENTER
        })

        content.addView(TextView(this).apply {
            text = "Two-way, user-approved transfers between ChatGPT conversations."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 24)
        })

        content.addView(TextView(this).apply {
            text = """
                Foundation build · v0.1.0

                Safety defaults
                • No background monitoring
                • No source-side messages or actions
                • Review before transfer
                • Confirm destination every time
                • User sends the final message
                • Stop if destination or delivery is uncertain

                Device targets
                • Samsung Galaxy S20 (SM-G986B), Android 13
                • Samsung Galaxy Tab A7 (SM-T505N)

                Current status
                The transfer state machine and unit tests are being established.
                ChatGPT screen capture and Accessibility automation are not enabled in this build.
            """.trimIndent()
            textSize = 15f
            setLineSpacing(6f, 1f)
        })

        setContentView(ScrollView(this).apply { addView(content) })
    }
}
