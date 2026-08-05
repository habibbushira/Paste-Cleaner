package com.habib.pastecleaner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var inputEditText: EditText
    private lateinit var outputTextView: TextView
    private lateinit var cleanButton: Button
    private lateinit var copyButton: Button
    private lateinit var clearButton: Button
    private lateinit var pasteButton: Button
    private lateinit var statsLayout: LinearLayout
    private lateinit var charBeforeText: TextView
    private lateinit var charAfterText: TextView
    private lateinit var percentText: TextView
    private lateinit var outputCard: View
    private lateinit var emptyHint: TextView

    private val presetButtons = mutableListOf<Button>()
    private var activePreset = CleanPreset.PDF
    private var lastResult: CleanerEngine.CleanResult? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupPresetButtons()
        setupListeners()
        updateCleanButtonState()

        // Handle text shared from another app
        handleIncomingShareIntent()
    }

    // ── View binding ──────────────────────────────────────────────────────

    private fun bindViews() {
        inputEditText   = findViewById(R.id.inputEditText)
        outputTextView  = findViewById(R.id.outputTextView)
        cleanButton     = findViewById(R.id.cleanButton)
        copyButton      = findViewById(R.id.copyButton)
        clearButton     = findViewById(R.id.clearButton)
        pasteButton     = findViewById(R.id.pasteButton)
        statsLayout     = findViewById(R.id.statsLayout)
        charBeforeText  = findViewById(R.id.charBeforeText)
        charAfterText   = findViewById(R.id.charAfterText)
        percentText     = findViewById(R.id.percentText)
        outputCard      = findViewById(R.id.outputCard)
        emptyHint       = findViewById(R.id.emptyHint)

        presetButtons.addAll(listOf(
            findViewById(R.id.presetPdf),
            findViewById(R.id.presetLines),
            findViewById(R.id.presetSpaces),
            findViewById(R.id.presetCode)
        ))
    }

    // ── Preset buttons ────────────────────────────────────────────────────

    private fun setupPresetButtons() {
        val presets = CleanPreset.values()
        presetButtons.forEachIndexed { index, button ->
            button.text = presets[index].label
            button.setOnClickListener {
                activePreset = presets[index]
                updatePresetSelection()
            }
        }
        updatePresetSelection()
    }

    private fun updatePresetSelection() {
        val presets = CleanPreset.values()
        presetButtons.forEachIndexed { index, button ->
            val isActive = presets[index] == activePreset
            button.isSelected = isActive
            
            val bgColor = if (isActive) ContextCompat.getColor(this, R.color.preset_active_bg)
            else ContextCompat.getColor(this, R.color.preset_inactive_bg)
            
            val textColor = if (isActive) ContextCompat.getColor(this, R.color.preset_active_text)
            else ContextCompat.getColor(this, R.color.preset_inactive_text)

            if (button is MaterialButton) {
                button.backgroundTintList = ColorStateList.valueOf(bgColor)
                button.iconTint = ColorStateList.valueOf(textColor)
                button.rippleColor = ColorStateList.valueOf(textColor).withAlpha(30)
            } else {
                button.setBackgroundColor(bgColor)
            }
            button.setTextColor(textColor)
        }
    }

    // ── Listeners ─────────────────────────────────────────────────────────

    private fun setupListeners() {
        inputEditText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = updateCleanButtonState()
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        cleanButton.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            performClean()
        }

        copyButton.setOnClickListener {
            lastResult?.let { result ->
                copyToClipboard(result.cleaned)
                copyButton.setText(R.string.btn_copied)
                copyButton.postDelayed({ copyButton.setText(R.string.btn_copy) }, 2000)
                hapticSuccess()
            }
        }

        clearButton.setOnClickListener {
            inputEditText.setText("")
            showEmptyOutput()
            lastResult = null
        }

        pasteButton.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = clipboard.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0).coerceToText(this).toString()
                inputEditText.setText(text)
                inputEditText.setSelection(text.length)
            } else {
                Toast.makeText(this, R.string.msg_clipboard_empty, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ── Clean action ──────────────────────────────────────────────────────

    private fun performClean() {
        val input = inputEditText.text.toString()
        if (input.isBlank()) return

        val result = CleanerEngine.clean(input, activePreset)
        lastResult = result

        outputTextView.text = result.cleaned
        emptyHint.visibility = View.GONE
        outputTextView.visibility = View.VISIBLE
        copyButton.visibility = View.VISIBLE

        charBeforeText.text = result.charsBefore.toString()
        charAfterText.text = result.charsAfter.toString()
        percentText.text = "${result.percentCleaned}%"
        statsLayout.visibility = View.VISIBLE
    }

    private fun showEmptyOutput() {
        outputTextView.visibility = View.GONE
        emptyHint.visibility = View.VISIBLE
        copyButton.visibility = View.GONE
        statsLayout.visibility = View.GONE
    }

    private fun updateCleanButtonState() {
        cleanButton.isEnabled = inputEditText.text.isNotBlank()
        cleanButton.alpha = if (cleanButton.isEnabled) 1f else 0.4f
    }

    // ── Share intent ──────────────────────────────────────────────────────

    private fun handleIncomingShareIntent() {
        if (intent?.action == android.content.Intent.ACTION_SEND &&
            intent.type?.startsWith("text/") == true) {
            val sharedText = intent.getStringExtra(android.content.Intent.EXTRA_TEXT) ?: return
            inputEditText.setText(sharedText)
            // Auto-clean immediately when opened via share sheet
            performClean()
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Cleaned text", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, R.string.msg_copied, Toast.LENGTH_SHORT).show()
    }

    private fun hapticSuccess() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val vm = getSystemService(VibratorManager::class.java)
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(40)
                }
            }
        } catch (_: Exception) {}
    }
}
