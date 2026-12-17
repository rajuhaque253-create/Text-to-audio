package com.example.domain.model

enum class SpeechLanguage(
    val bcp47: String,
    val labelBn: String,
    val nativeLabel: String,
    val sampleText: String,
) {
    BN_BD(
        bcp47 = "bn-BD",
        labelBn = "বাংলা (বাংলাদেশ)",
        nativeLabel = "বাংলা",
        sampleText = "স্বাগতম এআই টেক্সট টু অডিও স্টুডিওতে। এখানে আপনি বাংলা, ইংরেজি ও অন্যান্য ভাষায় স্বাভাবিক ও স্পষ্ট ভয়েস তৈরি করতে পারবেন।\n\nদীর্ঘ লেখাগুলো স্বয়ংক্রিয়ভাবে ছোট অংশে ভাগ হয়ে ধাপে ধাপে নিখুঁত অডিওতে রূপান্তরিত হয়।"
    ),
    BN_IN(
        bcp47 = "bn-IN",
        labelBn = "বাংলা (ভারত)",
        nativeLabel = "বাংলা",
        sampleText = "নমস্কার, এআই টেক্সট টু অডিও স্টুডিওতে আপনাকে স্বাগত। স্বাভাবিক কণ্ঠস্বর ও পরিষ্কার উচ্চারণে আপনার গল্প বা স্ক্রিপ্ট অডিওতে রূপান্তর করুন।"
    ),
    EN_US(
        bcp47 = "en-US",
        labelBn = "ইংরেজি (যুক্তরাষ্ট্র)",
        nativeLabel = "English (US)",
        sampleText = "Welcome to AI Text to Audio Studio. Write or paste your script to generate crisp, studio-grade speech with synchronized subtitles."
    ),
    EN_GB(
        bcp47 = "en-GB",
        labelBn = "ইংরেজি (যুক্তরাজ্য)",
        nativeLabel = "English (UK)",
        sampleText = "Good evening. This studio transforms long-form articles and scripts into balanced spoken audio ready for MP3 export."
    ),
    HI_IN(
        bcp47 = "hi-IN",
        labelBn = "হিন্দি (ভারত)",
        nativeLabel = "हिन्दी",
        sampleText = "एआई टेक्स्ट टू ऑडियो स्टूडियो में आपका स्वागत है। यहाँ आप प्राकृतिक आवाज़ में स्पष्ट ऑडियो और सबटाइटल तैयार कर सकते हैं।"
    ),
    AR_SA(
        bcp47 = "ar-SA",
        labelBn = "আরবি",
        nativeLabel = "العربية",
        sampleText = "مرحباً بكم في استوديو تحويل النص إلى صوت بالذكاء الاصطناعي. يمكنك إنشاء ملفات صوتية واضحة بجودة عالية."
    ),
    UR_PK(
        bcp47 = "ur-PK",
        labelBn = "উর্দু",
        nativeLabel = "اردو",
        sampleText = "اے آئی ٹیکسٹ ٹو آڈیو اسٹوڈیو میں خوش آمدید۔ یہاں آپ قدرتی آواز میں صاف آڈیو تیار کر سکتے ہیں۔"
    ),
    ES_ES(
        bcp47 = "es-ES",
        labelBn = "স্প্যানিশ",
        nativeLabel = "Español",
        sampleText = "Bienvenido a AI Text to Audio Studio. Convierte textos largos en audio natural con exportación MP3 y subtítulos."
    ),
    FR_FR(
        bcp47 = "fr-FR",
        labelBn = "ফরাসি",
        nativeLabel = "Français",
        sampleText = "Bienvenue dans AI Text to Audio Studio. Créez des voix naturelles et exportez vos pistes audio en format MP3."
    ),
    DE_DE(
        bcp47 = "de-DE",
        labelBn = "জার্মান",
        nativeLabel = "Deutsch",
        sampleText = "Willkommen im AI Text to Audio Studio. Erstellen Sie natürliche Sprachaufnahmen mit synchronisierten Untertiteln."
    ),
    JA_JP(
        bcp47 = "ja-JP",
        labelBn = "জাপানি",
        nativeLabel = "日本語",
        sampleText = "AIテキスト・トゥ・オーディオ・スタジオへようこそ。自然な音声と字幕を手軽に作成できます。"
    );

    companion object {
        fun fromBcp47(tag: String): SpeechLanguage =
            entries.firstOrNull { it.bcp47 == tag } ?: BN_BD
    }
}

enum class VoiceGender(val labelBn: String) {
    ALL("সব ভয়েস"),
    FEMALE("নারী ভয়েস"),
    MALE("পুরুষ ভয়েস"),
}

enum class SpeechStyle(
    val id: String,
    val labelBn: String,
    val rateFactor: Float,
    val pitchOffset: Float,
) {
    NATURAL("natural", "ন্যাচারাল ভয়েস", 1.0f, 1.0f),
    NEWS("news", "সংবাদ পাঠ", 1.06f, 0.98f),
    STORY("story", "গল্প বলা", 0.94f, 1.03f),
    CALM("calm", "শান্ত ও ধীর", 0.88f, 0.96f),
    ENERGETIC("energetic", "উদ্দীপক", 1.12f, 1.06f);

    companion object {
        fun fromId(id: String): SpeechStyle = entries.firstOrNull { it.id == id } ?: NATURAL
    }
}

enum class AudioQuality(
    val id: String,
    val labelBn: String,
    val sampleRateHz: Int,
    val mp3BitrateKbps: Int,
) {
    HIGH("high", "উচ্চ মান (44.1kHz • 192kbps)", 44100, 192),
    STANDARD("standard", "মানসম্মত (24kHz • 128kbps)", 24000, 128);

    companion object {
        fun fromId(id: String): AudioQuality = entries.firstOrNull { it.id == id } ?: HIGH
    }
}

enum class ExportFormat(val extension: String, val labelBn: String, val mimeType: String) {
    MP3("mp3", "MP3 (ডিফল্ট)", "audio/mpeg"),
    WAV("wav", "WAV (লসলেস)", "audio/wav");

    companion object {
        fun fromExtension(ext: String): ExportFormat =
            entries.firstOrNull { it.extension.equals(ext, ignoreCase = true) } ?: MP3
    }
}

data class VoiceProfile(
    val id: String,
    val displayNameBn: String,
    val gender: VoiceGender,
    val supportedLanguages: List<SpeechLanguage>,
    val badgeBn: String,
    val descriptionBn: String,
    val pitchMultiplier: Float,
    val baseToneHz: Float,
)

object StudioVoiceCatalog {
    val voices: List<VoiceProfile> = listOf(
        VoiceProfile(
            id = "bn_ananya_natural",
            displayNameBn = "অনন্যা — ন্যাচারাল",
            gender = VoiceGender.FEMALE,
            supportedLanguages = listOf(SpeechLanguage.BN_BD, SpeechLanguage.BN_IN, SpeechLanguage.EN_US),
            badgeBn = "ন্যাচারাল (ডিফল্ট)",
            descriptionBn = "স্বাভাবিক বাংলা উচ্চারণ, উপস্থাপনা ও পডকাস্টের জন্য উপযুক্ত।",
            pitchMultiplier = 1.08f,
            baseToneHz = 225f,
        ),
        VoiceProfile(
            id = "bn_arjun_natural",
            displayNameBn = "অর্জুন — ন্যাচারাল",
            gender = VoiceGender.MALE,
            supportedLanguages = listOf(SpeechLanguage.BN_BD, SpeechLanguage.BN_IN, SpeechLanguage.EN_GB),
            badgeBn = "গভীর ও স্পষ্ট",
            descriptionBn = "সংবাদ পাঠ, ডকুমেন্টারি ও শিক্ষামূলক কনটেন্টের জন্য।",
            pitchMultiplier = 0.88f,
            baseToneHz = 128f,
        ),
        VoiceProfile(
            id = "bn_meghna_story",
            displayNameBn = "মেঘনা — স্টুডিও",
            gender = VoiceGender.FEMALE,
            supportedLanguages = listOf(SpeechLanguage.BN_BD, SpeechLanguage.BN_IN, SpeechLanguage.HI_IN),
            badgeBn = "উষ্ণ কণ্ঠ",
            descriptionBn = "অডিওবুক, কবিতা ও গল্প বলার জন্য কোমল ও প্রাঞ্জল।",
            pitchMultiplier = 1.14f,
            baseToneHz = 242f,
        ),
        VoiceProfile(
            id = "bn_rafi_pro",
            displayNameBn = "রাফি — প্রো স্টুডিও",
            gender = VoiceGender.MALE,
            supportedLanguages = listOf(SpeechLanguage.BN_BD, SpeechLanguage.EN_US, SpeechLanguage.UR_PK),
            badgeBn = "স্টুডিও ব্যালেন্সড",
            descriptionBn = "এক্সপ্লেইনার ভিডিও ও টিউটোরিয়ালের জন্য স্পষ্ট কণ্ঠ।",
            pitchMultiplier = 0.93f,
            baseToneHz = 142f,
        ),
        VoiceProfile(
            id = "multi_maya_global",
            displayNameBn = "মায়া — মাল্টিলিঙ্গুয়াল",
            gender = VoiceGender.FEMALE,
            supportedLanguages = SpeechLanguage.entries,
            badgeBn = "সব ভাষা",
            descriptionBn = "বাংলা, ইংরেজি, হিন্দি, আরবিসহ সব সমর্থিত ভাষায় স্বাচ্ছন্দ্য।",
            pitchMultiplier = 1.05f,
            baseToneHz = 215f,
        ),
        VoiceProfile(
            id = "multi_kabir_global",
            displayNameBn = "কবির — মাল্টিলিঙ্গুয়াল",
            gender = VoiceGender.MALE,
            supportedLanguages = SpeechLanguage.entries,
            badgeBn = "সব ভাষা",
            descriptionBn = "আন্তর্জাতিক সব ভাষায় স্থির ও স্বাভাবিক বাচনভঙ্গি।",
            pitchMultiplier = 0.86f,
            baseToneHz = 122f,
        ),
    )

    fun byId(id: String): VoiceProfile = voices.firstOrNull { it.id == id } ?: voices.first()
}

data class TextChunk(
    val index: Int,
    val paragraphIndex: Int,
    val text: String,
)

data class SrtCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val isEstimatedTiming: Boolean = false,
)

data class GenerationProgress(
    val currentChunk: Int,
    val totalChunks: Int,
    val currentChunkPreview: String,
    val statusTextBn: String,
)

data class GeneratedAudioResult(
    val id: Long = 0L,
    val title: String,
    val sourceText: String,
    val languageCode: String,
    val languageLabelBn: String,
    val voiceId: String,
    val voiceNameBn: String,
    val styleLabelBn: String,
    val qualityLabelBn: String,
    val wavFilePath: String,
    val mp3FilePath: String,
    val durationMs: Long,
    val waveformPeaks: List<Float>,
    val srtCues: List<SrtCue>,
    val isPlaceholderDemo: Boolean,
    val demoNoticeBn: String,
    val createdAt: Long,
)
