package com.example.upishieldkeyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.Toast
import android.util.Log

class UPIShieldIME : InputMethodService(), View.OnClickListener {

    override fun onCreateInputView(): View {
        // Inflate our custom keyboard layout
        val view = layoutInflater.inflate(R.layout.keyboard_input, null)

        // Attach click listeners to keys
        view.findViewById<Button>(R.id.key_q).setOnClickListener(this)
        view.findViewById<Button>(R.id.key_w).setOnClickListener(this)
        view.findViewById<Button>(R.id.key_e).setOnClickListener(this)

        return view
    }

    override fun onClick(v: View?) {
        val ic: InputConnection = currentInputConnection ?: return

        // 1) What character should this key type?
        val text = when (v?.id) {
            R.id.key_q -> "Q"
            R.id.key_w -> "W"
            R.id.key_e -> "E"
            else -> ""
        }

        // 2) Type it into the focused text field
        if (text.isNotEmpty()) {
            ic.commitText(text, 1)
        }

        // 3) Run our simple fraud / UPI check
        runShieldCheck(ic)
    }

    // --- Very simple first version of UPI Shield ---

    private fun runShieldCheck(ic: InputConnection) {
        val before = ic.getTextBeforeCursor(80, 0)?.toString() ?: ""
        val after  = ic.getTextAfterCursor(80, 0)?.toString() ?: ""
        val fullText = before + after

        val result = analyzeRisk(fullText)

        if (result.level == RiskLevel.SAFE) {
            // No warning, quietly return
            return
        }

        // Build a short message from reasons
        val msg = when (result.level) {
            RiskLevel.CAUTION -> "⚠️ UPI Shield: Please double-check – ${result.reasons.joinToString("; ")}"
            RiskLevel.DANGER  -> "🚨 UPI Shield: HIGH RISK – ${result.reasons.joinToString("; ")}"
            else              -> "" // already handled above
        }
        Log.d("UPIShield", "Triggered: text='$fullText'")

        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        Log.d("UPIShield", "Risk=${result.level} text='$fullText' reasons=${result.reasons}")
    }
    private fun analyzeRisk(text: String): ShieldResult {
        val reasons = mutableListOf<String>()

        val lower = text.lowercase()

        // 1. Detect UPI handle patterns
        val hasUpiWord  = "upi" in lower
        val hasHandleSbi = "@oksbi" in lower || "@oksbiq" in lower
        val hasHandleHdfc = "@okhdfcbank" in lower

        if (hasUpiWord) {
            reasons += "UPI transfer detected"
        }
        if (hasHandleSbi || hasHandleHdfc) {
            reasons += "Known UPI handle pattern"
        }

        // 2. Try to spot an amount (very rough pattern)
        //    Looks for a number like 500 or 15000 in the text
        val amountRegex = Regex("""\b\d{2,6}\b""")
        val match = amountRegex.find(lower)
        val amount = match?.value?.toIntOrNull()

        if (amount != null) {
            when {
                amount >= 50000 -> reasons += "Very high amount: ₹$amount"
                amount >= 10000 -> reasons += "High amount: ₹$amount"
                amount >= 2000  -> reasons += "Medium amount: ₹$amount"
            }
        }

        // 3. Trigger words (common in scams)
        val triggerWords = listOf("refund", "kyc", "lottery", "verification", "offer", "cashback")
        val foundTriggers = triggerWords.filter { it in lower }
        if (foundTriggers.isNotEmpty()) {
            reasons += "Suspicious words: ${foundTriggers.joinToString(", ")}"
        }

        // Decide RiskLevel based on what we saw
        val level = when {
            hasUpiWord && amount != null && amount >= 50000 -> RiskLevel.DANGER
            hasUpiWord && (hasHandleSbi || hasHandleHdfc) && amount != null && amount >= 10000 -> RiskLevel.DANGER
            hasUpiWord && (hasHandleSbi || hasHandleHdfc) -> RiskLevel.CAUTION
            hasUpiWord && amount != null && amount >= 2000 -> RiskLevel.CAUTION
            hasUpiWord && foundTriggers.isNotEmpty() -> RiskLevel.CAUTION
            else -> RiskLevel.SAFE
        }

        return ShieldResult(level, reasons)
    }



    enum class RiskLevel {
        SAFE,
        CAUTION,
        DANGER
    }

    data class ShieldResult(
        val level: RiskLevel,
        val reasons: List<String>
    )

}

