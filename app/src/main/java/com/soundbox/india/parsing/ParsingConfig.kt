package com.soundbox.india.parsing

import android.content.Context
import com.soundbox.india.core.common.AppLog
import org.json.JSONObject

data class TemplatePattern(
    val regex: Regex,
    val amountGroup: Int,
    val payerGroup: Int?
)

data class PaymentTemplate(
    val appName: String,
    val packages: List<String>,
    val patterns: List<TemplatePattern>
)

data class ParsingConfig(
    val version: Int,
    val creditKeywords: List<String>,
    val debitKeywords: List<String>,
    val spamKeywords: List<String>,
    val templates: List<PaymentTemplate>,
    val bankSenders: List<String>
)

object ParsingConfigLoader {

    fun load(context: Context): ParsingConfig {
        return runCatching {
            val text = context.assets.open("parsing_config.json")
                .bufferedReader()
                .use { it.readText() }
            parse(text)
        }.getOrElse { error ->
            AppLog.warn("config", "Parsing config unavailable; using built-in fallback", error)
            fallback()
        }
    }

    private fun parse(text: String): ParsingConfig {
        val root = JSONObject(text)
        val templates = mutableListOf<PaymentTemplate>()
        val templateArray = root.optJSONArray("templates") ?: return fallback()
        for (i in 0 until templateArray.length()) {
            val item = templateArray.getJSONObject(i)
            val packages = item.optJSONArray("packages").toStringList()
            val patterns = mutableListOf<TemplatePattern>()
            val patternArray = item.optJSONArray("patterns")
            if (patternArray != null) {
                for (j in 0 until patternArray.length()) {
                    val p = patternArray.getJSONObject(j)
                    val regex = runCatching {
                        Regex(p.getString("regex"), RegexOption.IGNORE_CASE)
                    }.getOrNull() ?: continue
                    patterns += TemplatePattern(
                        regex = regex,
                        amountGroup = p.optInt("amount", 1),
                        payerGroup = p.optInt("payer", 0).takeIf { it > 0 }
                    )
                }
            }
            if (packages.isNotEmpty() && patterns.isNotEmpty()) {
                templates += PaymentTemplate(
                    appName = item.optString("app", "UPI"),
                    packages = packages,
                    patterns = patterns
                )
            }
        }
        return ParsingConfig(
            version = root.optInt("version", 1),
            creditKeywords = root.optJSONArray("credit_keywords").toStringList(),
            debitKeywords = root.optJSONArray("debit_keywords").toStringList(),
            spamKeywords = root.optJSONArray("spam_keywords").toStringList(),
            templates = templates,
            bankSenders = root.optJSONArray("bank_senders").toStringList()
        )
    }

    private fun org.json.JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until length()) {
            val value = optString(i, "").trim()
            if (value.isNotEmpty()) result += value
        }
        return result
    }

    private fun fallback(): ParsingConfig = ParsingConfig(
        version = 0,
        creditKeywords = listOf("credited", "received", "sent you", "paid you"),
        debitKeywords = listOf("debited", "withdrawn", "spent"),
        spamKeywords = listOf("otp", "loan", "offer", "cashback"),
        templates = emptyList(),
        bankSenders = listOf("HDFCBK", "ICICIB", "SBIINB", "AXISBK", "KOTAKB")
    )
}
