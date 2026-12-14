package com.soundbox.india.core.model

enum class Language(
    val code: String,
    val localeTag: String,
    val displayName: String,
    val nativeName: String,
    val spokenSuffix: String
) {
    ENGLISH("en", "en-IN", "English", "English", " rupees received in your account"),
    HINDI("hi", "hi-IN", "Hindi", "हिन्दी", " रुपये आपके खाते में प्राप्त हुए"),
    HINGLISH("hi-en", "en-IN", "Hinglish", "Hinglish", " rupees aapke account mein receive hue hain"),
    MARATHI("mr", "mr-IN", "Marathi", "मराठी", " रुपये तुमच्या खात्यात जमा झाले"),
    GUJARATI("gu", "gu-IN", "Gujarati", "ગુજરાતી", " રૂપિયા તમારા ખાતામાં જમા થયા"),
    PUNJABI("pa", "pa-IN", "Punjabi", "ਪੰਜਾਬੀ", " ਰੁਪਏ ਤੁਹਾਡੇ ਖਾਤੇ ਵਿੱਚ ਜਮ੍ਹਾਂ ਹੋਏ"),
    TAMIL("ta", "ta-IN", "Tamil", "தமிழ்", " ரூபாய் உங்கள் கணக்கில் வரவு வைக்கப்பட்டது"),
    TELUGU("te", "te-IN", "Telugu", "తెలుగు", " రూపాయలు మీ ఖాతాలో జమ అయ్యాయి"),
    KANNADA("kn", "kn-IN", "Kannada", "ಕನ್ನಡ", " ರೂಪಾಯಿ ನಿಮ್ಮ ಖಾತೆಗೆ ಜಮಾ ಆಗಿದೆ"),
    BENGALI("bn", "bn-IN", "Bengali", "বাংলা", " টাকা আপনার অ্যাকাউন্টে জমা হয়েছে"),
    MALAYALAM("ml", "ml-IN", "Malayalam", "മലയാളം", " രൂപ നിങ്ങളുടെ അക്കൗണ്ടിൽ ലഭിച്ചു"),
    ODIA("or", "or-IN", "Odia", "ଓଡ଼ିଆ", " ଟଙ୍କା ଆପଣଙ୍କ ଖାତାରେ ଜମା ହୋଇଛି"),
    ASSAMESE("as", "as-IN", "Assamese", "অসমীয়া", " টকা আপোনাৰ একাউণ্টত জমা হৈছে");

    companion object {
        fun fromCode(code: String?): Language = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}
