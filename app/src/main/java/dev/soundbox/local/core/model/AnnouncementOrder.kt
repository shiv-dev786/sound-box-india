package dev.soundbox.local.core.model

enum class AnnouncementPreset(
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String
) {
    PAYMENT_FIRST(
        code = "payment_first",
        titleEn = "Payment First (Default)",
        titleHi = "भुगतान पहले (डिफ़ॉल्ट)",
        subtitleEn = "₹500 प्राप्त हुए, [Shop Name], धन्यवाद!"
    ),
    SHOP_FIRST(
        code = "shop_first",
        titleEn = "Shop Name First",
        titleHi = "दुकान का नाम पहले",
        subtitleEn = "[Shop Name] में ₹500 प्राप्त हुए, धन्यवाद!"
    ),
    PAYMENT_ONLY(
        code = "payment_only",
        titleEn = "Payment Only (Short & Fast)",
        titleHi = "केवल राशि (तेज़)",
        subtitleEn = "₹500 प्राप्त हुए"
    ),
    CUSTOM(
        code = "custom",
        titleEn = "Full Custom Order",
        titleHi = "कस्टम ऑर्डर चुनें",
        subtitleEn = "Reorder & toggle all 4 voice blocks"
    );

    companion object {
        fun fromCode(code: String?): AnnouncementPreset =
            entries.firstOrNull { it.code == code } ?: PAYMENT_FIRST
    }
}

enum class AnnouncementBlock(
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val chipTag: String
) {
    SHOP_NAME(
        code = "shop",
        titleEn = "Greeting / Shop Name",
        titleHi = "दुकान का नाम",
        chipTag = "[Shop Name]"
    ),
    AMOUNT(
        code = "amount",
        titleEn = "Amount Received",
        titleHi = "प्राप्त राशि",
        chipTag = "[Amount Received]"
    ),
    APP_NAME(
        code = "app",
        titleEn = "Sender / App Name",
        titleHi = "ऐप का नाम (GPay/PhonePe)",
        chipTag = "[UPI App]"
    ),
    THANK_YOU(
        code = "thank_you",
        titleEn = "Thank You Message",
        titleHi = "धन्यवाद संदेश",
        chipTag = "[Thank You]"
    );

    companion object {
        val defaultOrder: List<AnnouncementBlock> = listOf(
            AMOUNT,
            SHOP_NAME,
            APP_NAME,
            THANK_YOU
        )

        val defaultEnabled: Set<AnnouncementBlock> = setOf(
            AMOUNT,
            SHOP_NAME,
            THANK_YOU
        )

        fun serializeOrder(order: List<AnnouncementBlock>): String {
            val normalized = normalizeOrder(order)
            return normalized.joinToString(",") { it.code }
        }

        fun parseOrder(raw: String?): List<AnnouncementBlock> {
            if (raw.isNullOrBlank()) return defaultOrder
            val parsed = raw.split(",")
                .mapNotNull { code -> entries.firstOrNull { it.code == code.trim() } }
            return normalizeOrder(parsed)
        }

        fun normalizeOrder(order: List<AnnouncementBlock>): List<AnnouncementBlock> {
            val result = mutableListOf<AnnouncementBlock>()
            order.forEach { block -> if (block !in result) result += block }
            defaultOrder.forEach { block -> if (block !in result) result += block }
            return result
        }

        fun serializeEnabled(enabled: Set<AnnouncementBlock>): String {
            val safe = enabled.ifEmpty { setOf(AMOUNT) }
            return safe.joinToString(",") { it.code }
        }

        fun parseEnabled(raw: String?): Set<AnnouncementBlock> {
            if (raw.isNullOrBlank()) return defaultEnabled
            val parsed = raw.split(",")
                .mapNotNull { code -> entries.firstOrNull { it.code == code.trim() } }
                .toSet()
            return parsed.ifEmpty { setOf(AMOUNT) }
        }
    }
}
