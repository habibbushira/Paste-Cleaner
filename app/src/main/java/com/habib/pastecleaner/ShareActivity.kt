package com.habib.pastecleaner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Invisible activity — launched when user shares text from any other app.
 * Cleans the text and copies it back to clipboard, then closes.
 * No UI shown; just a brief toast confirmation.
 */
class ShareActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.action == Intent.ACTION_SEND &&
            intent.type?.startsWith("text/") == true
        ) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)

            if (sharedText.isNullOrBlank()) {
                Toast.makeText(this, "No text found to clean.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

            // Default to PDF preset (best for general use); user can change in main app
            val result = CleanerEngine.clean(sharedText, CleanPreset.PDF)

            // Copy cleaned text straight to clipboard
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("cleaned", result.cleaned))

            val saved = result.charsBefore - result.charsAfter
            val msg = if (saved > 0)
                "✓ Cleaned & copied! ($saved chars removed)"
            else
                "✓ Copied! (text was already clean)"

            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Nothing to clean.", Toast.LENGTH_SHORT).show()
        }

        finish()
    }
}
