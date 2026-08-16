
package com.example.upishieldkeyboard

class ThreatDetectorEngine {

    enum class RiskLevel { SAFE, CAUTION, DANGER }

    data class ShieldResult(
        val score: Int,
        val reasons: List<String>
    )

    // Compiled ONCE here, reused on every keystroke (was rebuilt every time before)
    private val amountRegex = Regex("""\b\d{2,6}\b""")
    private val triggerWords = listOf("refund", "kyc", "lottery", "verification", "offer", "cashback")

    fun analyze(text: String): ShieldResult {
        var score = 0
        val reasons = mutableListOf<String>()
        val lower = text.lowercase()

        if ("upi" in lower) {
            score += 20
            reasons += "UPI transfer detected"
        }

        if ("@oksbi" in lower || "@okhdfcbank" in lower) {
            score += 15
            reasons += "Known UPI handle pattern"
        }

        val amount = amountRegex.find(lower)?.value?.toIntOrNull()
        if (amount != null) {
            when {
                amount >= 50000 -> { score += 30; reasons += "Very high amount: ₹$amount" }
                amount >= 10000 -> { score += 20; reasons += "High amount: ₹$amount" }
                amount >= 2000  -> { score += 10; reasons += "Medium amount: ₹$amount" }
            }
        }

        val foundTriggers = triggerWords.filter { it in lower }
        if (foundTriggers.isNotEmpty()) {
            score += 15
            reasons += "Suspicious words: ${foundTriggers.joinToString(", ")}"
        }

        return ShieldResult(score.coerceAtMost(100), reasons)
    }

    // One place that owns the score → level thresholds
    fun levelFor(score: Int): RiskLevel = when {
        score >= 70 -> RiskLevel.DANGER
        score >= 30 -> RiskLevel.CAUTION
        else        -> RiskLevel.SAFE
    }
}