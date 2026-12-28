package com.example.tts

import java.util.Locale

enum class CharacterType {
    TEACHER_RAVI, TEACHER_MEERA, TEACHER_ARJUN, TEACHER_KABIR, TEACHER_NEEL, TEACHER_VIKRAM, TEACHER_DEV, TEACHER_RAJAN, TEACHER_ACHARYA, TEACHER_SHARMA, TEACHER_SARAH, TEACHER_OLIVER, TEACHER_AARAV
}

data class VoiceModel(
    val id: String,
    val name: String,
    val subtitle: String,
    val gender: String, // "Male" or "Female"
    val accent: String,
    val accentCode: String = "hi_in",
    val flagEmoji: String = "🌞",
    val pitch: Float,
    val speedModifier: Float,
    val sampleText: String,
    val preferredLocale: Locale,
    val characterType: CharacterType = CharacterType.TEACHER_RAVI
)

data class AvatarItem(
    val id: String,
    val name: String,
    val title: String,
    val characterType: CharacterType,
    val emoji: String,
    val colorHex: Long
)

object AvatarRegistry {
    val avatars = listOf(
        AvatarItem("ravi", "Ravi Sir", "🌞 रवि सर", CharacterType.TEACHER_RAVI, "🌞", 0xFFFF9800),
        AvatarItem("meera", "Meera Madam", "🌸 मीरा मैडम", CharacterType.TEACHER_MEERA, "🌸", 0xFFAB47BC),
        AvatarItem("arjun", "Arjun Sir", "📘 अर्जुन सर", CharacterType.TEACHER_ARJUN, "📘", 0xFF0288D1),
        AvatarItem("kabir", "Kabir Sir", "🌊 कबीर सर", CharacterType.TEACHER_KABIR, "🌊", 0xFF00ACC1),
        AvatarItem("neel", "Neel Sir", "✨ नील सर", CharacterType.TEACHER_NEEL, "✨", 0xFF1E88E5),
        AvatarItem("vikram", "Vikram Sir", "🎙️ विक्रम सर", CharacterType.TEACHER_VIKRAM, "🎙️", 0xFFC62828),
        AvatarItem("dev", "Dev Sir", "📗 देव सर", CharacterType.TEACHER_DEV, "📗", 0xFF2E7D32),
        AvatarItem("rajan", "Rajan Sir", "🔥 राजन सर", CharacterType.TEACHER_RAJAN, "🔥", 0xFFC2185B),
        AvatarItem("acharya_guru", "Acharya Ji", "🪷 आचार्य जी", CharacterType.TEACHER_ACHARYA, "🪷", 0xFFFB8C00),
        AvatarItem("sharma_madam", "Sharma Madam", "👩‍🏫 शर्मा मैडम", CharacterType.TEACHER_SHARMA, "👩‍🏫", 0xFFE91E63),
        AvatarItem("sarah_american", "Sarah", "🇺🇸 सारा", CharacterType.TEACHER_SARAH, "🇺🇸", 0xFF5C6BC0),
        AvatarItem("oliver_british", "Oliver", "🇬🇧 ऑलिवर", CharacterType.TEACHER_OLIVER, "🇬🇧", 0xFF455A64),
        AvatarItem("aarav_standard", "Aarav", "🎧 आरव", CharacterType.TEACHER_AARAV, "🎧", 0xFF00897B)
    )

    fun getByType(type: CharacterType): AvatarItem = avatars.firstOrNull { it.characterType == type } ?: avatars.first()

    fun getById(id: String): AvatarItem = avatars.firstOrNull { it.id == id } ?: avatars.first()
}

object VoiceRegistry {
    val models = listOf(
        VoiceModel(
            id = "ravi", name = "Ravi Sir (रवि सर • 🌞)", subtitle = "Indian Hindi teacher voice", gender = "Male",
            accent = "Indian Hindi", accentCode = "hi_in", flagEmoji = "🌞", pitch = 1.25f, speedModifier = 1.1f,
            sampleText = "नमस्ते! ध्यान से सुनिए और साफ़ अक्षरों में लिखिए।", preferredLocale = Locale("hi", "IN"), characterType = CharacterType.TEACHER_RAVI
        ),
        VoiceModel(
            id = "meera", name = "Meera Madam (मीरा मैडम • 🌸)", subtitle = "Indian Hindi teacher voice", gender = "Female",
            accent = "Indian Hindi", accentCode = "hi_in", flagEmoji = "🌸", pitch = 1.4f, speedModifier = 0.86f,
            sampleText = "नमस्ते! ध्यान से सुनिए और साफ़ अक्षरों में लिखिए।", preferredLocale = Locale("hi", "IN"), characterType = CharacterType.TEACHER_MEERA
        ),
        VoiceModel(
            id = "arjun", name = "Arjun Sir (अर्जुन सर • 📘)", subtitle = "Indian English teacher voice", gender = "Male",
            accent = "Indian English", accentCode = "en_in", flagEmoji = "📘", pitch = 0.86f, speedModifier = 0.95f,
            sampleText = "Listen carefully and write each phrase neatly.", preferredLocale = Locale("en", "IN"), characterType = CharacterType.TEACHER_ARJUN
        ),
        VoiceModel(
            id = "kabir", name = "Kabir Sir (कबीर सर • 🌊)", subtitle = "Indian English teacher voice", gender = "Male",
            accent = "Indian English", accentCode = "en_in", flagEmoji = "🌊", pitch = 0.94f, speedModifier = 0.98f,
            sampleText = "Listen carefully and write each phrase neatly.", preferredLocale = Locale("en", "IN"), characterType = CharacterType.TEACHER_KABIR
        ),
        VoiceModel(
            id = "neel", name = "Neel Sir (नील सर • ✨)", subtitle = "Indian English teacher voice", gender = "Male",
            accent = "Indian English", accentCode = "en_in", flagEmoji = "✨", pitch = 1.08f, speedModifier = 1.06f,
            sampleText = "Listen carefully and write each phrase neatly.", preferredLocale = Locale("en", "IN"), characterType = CharacterType.TEACHER_NEEL
        ),
        VoiceModel(
            id = "vikram", name = "Vikram Sir (विक्रम सर • 🎙️)", subtitle = "Indian Hindi teacher voice", gender = "Male",
            accent = "Indian Hindi", accentCode = "hi_in", flagEmoji = "🎙️", pitch = 0.65f, speedModifier = 0.88f,
            sampleText = "नमस्ते! ध्यान से सुनिए और साफ़ अक्षरों में लिखिए।", preferredLocale = Locale("hi", "IN"), characterType = CharacterType.TEACHER_VIKRAM
        ),
        VoiceModel(
            id = "dev", name = "Dev Sir (देव सर • 📗)", subtitle = "Indian English teacher voice", gender = "Male",
            accent = "Indian English", accentCode = "en_in", flagEmoji = "📗", pitch = 0.82f, speedModifier = 0.92f,
            sampleText = "Listen carefully and write each phrase neatly.", preferredLocale = Locale("en", "IN"), characterType = CharacterType.TEACHER_DEV
        ),
        VoiceModel(
            id = "rajan", name = "Rajan Sir (राजन सर • 🔥)", subtitle = "Indian Hindi teacher voice", gender = "Male",
            accent = "Indian Hindi", accentCode = "hi_in", flagEmoji = "🔥", pitch = 0.72f, speedModifier = 0.9f,
            sampleText = "नमस्ते! ध्यान से सुनिए और साफ़ अक्षरों में लिखिए।", preferredLocale = Locale("hi", "IN"), characterType = CharacterType.TEACHER_RAJAN
        ),
        VoiceModel(
            id = "acharya_guru", name = "Acharya Ji (आचार्य जी • 🪷)", subtitle = "Indian Hindi teacher voice", gender = "Male",
            accent = "Indian Hindi", accentCode = "hi_in", flagEmoji = "🪷", pitch = 0.85f, speedModifier = 0.9f,
            sampleText = "नमस्ते! ध्यान से सुनिए और साफ़ अक्षरों में लिखिए।", preferredLocale = Locale("hi", "IN"), characterType = CharacterType.TEACHER_ACHARYA
        ),
        VoiceModel(
            id = "sharma_madam", name = "Sharma Madam (शर्मा मैडम • 👩‍🏫)", subtitle = "Indian Hindi teacher voice", gender = "Female",
            accent = "Indian Hindi", accentCode = "hi_in", flagEmoji = "👩‍🏫", pitch = 1.2f, speedModifier = 0.95f,
            sampleText = "नमस्ते! ध्यान से सुनिए और साफ़ अक्षरों में लिखिए।", preferredLocale = Locale("hi", "IN"), characterType = CharacterType.TEACHER_SHARMA
        ),
        VoiceModel(
            id = "sarah_american", name = "Sarah (सारा • 🇺🇸)", subtitle = "American English teacher voice", gender = "Female",
            accent = "American English", accentCode = "en_us", flagEmoji = "🇺🇸", pitch = 1.1f, speedModifier = 1.0f,
            sampleText = "Listen carefully and write each phrase neatly.", preferredLocale = Locale("en", "US"), characterType = CharacterType.TEACHER_SARAH
        ),
        VoiceModel(
            id = "oliver_british", name = "Oliver (ऑलिवर • 🇬🇧)", subtitle = "British English teacher voice", gender = "Male",
            accent = "British English", accentCode = "en_gb", flagEmoji = "🇬🇧", pitch = 0.95f, speedModifier = 1.0f,
            sampleText = "Listen carefully and write each phrase neatly.", preferredLocale = Locale("en", "GB"), characterType = CharacterType.TEACHER_OLIVER
        ),
        VoiceModel(
            id = "aarav_standard", name = "Aarav (आरव • 🎧)", subtitle = "Indian Hindi teacher voice", gender = "Male",
            accent = "Indian Hindi", accentCode = "hi_in", flagEmoji = "🎧", pitch = 1.0f, speedModifier = 1.0f,
            sampleText = "नमस्ते! ध्यान से सुनिए और साफ़ अक्षरों में लिखिए।", preferredLocale = Locale("hi", "IN"), characterType = CharacterType.TEACHER_AARAV
        )
    )

    fun getById(id: String): VoiceModel = models.firstOrNull { it.id == id } ?: models.first()

    fun getModelForCharacter(characterType: CharacterType): VoiceModel =
        models.firstOrNull { it.characterType == characterType } ?: models.first()
}
