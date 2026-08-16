package com.example.upishieldkeyboard

import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UPIShieldIME : InputMethodService(), View.OnClickListener {

    private val engine = ThreatDetectorEngine()
    private var banner: android.widget.TextView? = null

    // Scope tied to the keyboard's lifetime; launches on Main by default
    private val shieldScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_input, null)
        banner = view.findViewById(R.id.shield_banner)   // <-- add this
        view.findViewById<Button>(R.id.key_q).setOnClickListener(this)
        view.findViewById<Button>(R.id.key_w).setOnClickListener(this)
        view.findViewById<Button>(R.id.key_e).setOnClickListener(this)
        return view
    }

    override fun onClick(v: View?) {
        val ic: InputConnection = currentInputConnection ?: return

        val text = when (v?.id) {
            R.id.key_q -> "Q"
            R.id.key_w -> "W"
            R.id.key_e -> "E"
            else -> ""
        }
        if (text.isNotEmpty()) {
            ic.commitText(text, 1)
        }

        runShieldCheck(ic)
    }

    private fun runShieldCheck(ic: InputConnection) {
        if (isSensitiveField()) return

        val before = ic.getTextBeforeCursor(120, 0)?.toString() ?: ""
        val after  = ic.getTextAfterCursor(120, 0)?.toString() ?: ""
        val fullText = before + after

        shieldScope.launch {
            val result = withContext(Dispatchers.Default) { engine.analyze(fullText) }
            val level = engine.levelFor(result.score)

            if (level == ThreatDetectorEngine.RiskLevel.SAFE) {
                banner?.visibility = View.GONE
                return@launch
            }

            withContext(Dispatchers.IO) {
                ShieldLogger.logEvent(this@UPIShieldIME, level, result.reasons, fullText)
            }

            // Show the warning INSIDE the keyboard
            banner?.apply {
                text = when (level) {
                    ThreatDetectorEngine.RiskLevel.DANGER ->
                        "🚨 HIGH RISK (${result.score}): ${result.reasons.joinToString("; ")}"
                    else ->
                        "⚠️ CAUTION (${result.score}): ${result.reasons.joinToString("; ")}"
                }
                setBackgroundColor(
                    if (level == ThreatDetectorEngine.RiskLevel.DANGER) 0xFFD32F2F.toInt()  // red
                    else 0xFFF9A825.toInt()                                                 // amber
                )
                visibility = View.VISIBLE
            }
        }
    }

    /** True if the current field is a password or numeric PIN — we never scan those. */
    private fun isSensitiveField(): Boolean {
        val editor = currentInputEditorInfo ?: return false
        val variation = editor.inputType and InputType.TYPE_MASK_VARIATION
        val isNumberPassword =
            (editor.inputType and InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_NUMBER &&
                    (editor.inputType and InputType.TYPE_NUMBER_VARIATION_PASSWORD) != 0

        return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                isNumberPassword
    }

    override fun onDestroy() {
        super.onDestroy()
        shieldScope.cancel()   // don't leak the scope when the keyboard is torn down
    }
}