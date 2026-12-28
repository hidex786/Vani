package com.example.data

object PresetData {
    val presets = listOf(
        TranscriptionItem(
            id = 1,
            title = "🌞 हिन्दी श्रुतलेखन अभ्यास",
            content = "कभी हार मत मानो! [pause 4s] {serious} लक्ष्य 4.11 पर ध्यान केंद्रित करें। परीक्षा में 1,35,191 विद्यार्थियों ने भाग लिया। (सत्य और निष्ठा) के मार्ग पर चलने से मन को असीम शक्ति मिलती है।",
            language = "hi",
            chunkSize = 3,
            pauseSeconds = 4.0f,
            fullStopPauseSeconds = 2.5f,
            commaPauseSeconds = 1.2f,
            bracketPauseSeconds = 1.5f,
            speechRate = 0.95f,
            voiceModelId = "ravi",
            isPreset = true
        ),
        TranscriptionItem(
            id = 2,
            title = "🌸 सुलेखन अभ्यास",
            content = "नमस्ते! घबराइए नहीं। [pause 4s] प्रत्येक शब्द को शांति और एकाग्रता से लिखिए। (सुंदर और साफ़ अक्षर) आपके आत्मविश्वास को बढ़ाते हैं। निरंतर अभ्यास करते रहिए।",
            language = "hi",
            chunkSize = 2,
            pauseSeconds = 3.5f,
            fullStopPauseSeconds = 2.0f,
            commaPauseSeconds = 1.0f,
            bracketPauseSeconds = 1.5f,
            speechRate = 0.88f,
            voiceModelId = "meera",
            isPreset = true
        ),
        TranscriptionItem(
            id = 3,
            title = "📘 English Precision Drill",
            content = "Important Instructions:\nStay calm and composed. [pause 4s] Listen carefully to each word's rhythm. The candidate's score reached 4.11 in round one. (Precision in every stroke) creates mastery in transcription.",
            language = "en",
            chunkSize = 3,
            pauseSeconds = 4.0f,
            fullStopPauseSeconds = 2.0f,
            commaPauseSeconds = 1.0f,
            bracketPauseSeconds = 1.5f,
            speechRate = 0.92f,
            voiceModelId = "arjun",
            isPreset = true
        ),
        TranscriptionItem(
            id = 4,
            title = "📗 Reality and Perception",
            content = "Reality and Perception:-\nPeople live their lives bound by what they accept as correct. [pause 5s] One's mind must remain sharp and untroubled. Focus your attention (on the truth of words) and write with unwavering calm.",
            language = "en",
            chunkSize = 3,
            pauseSeconds = 4.2f,
            fullStopPauseSeconds = 2.2f,
            commaPauseSeconds = 1.2f,
            bracketPauseSeconds = 1.6f,
            speechRate = 0.90f,
            voiceModelId = "dev",
            isPreset = true
        ),
        TranscriptionItem(
            id = 5,
            title = "🔥 भाव और विराम अभ्यास",
            content = "मुख्य नियम:-\nअनुशासन ही विजय का आधार है। [pause 4s] इस वर्ष 1,35,191 सैनिकों ने प्रशिक्षण पूर्ण किया। (दृढ़ संकल्प) से ही कठिन से कठिन परीक्षा उत्तीर्ण होती है। तत्परता बनाए रखें।",
            language = "hi",
            chunkSize = 3,
            pauseSeconds = 4.5f,
            fullStopPauseSeconds = 2.5f,
            commaPauseSeconds = 1.2f,
            bracketPauseSeconds = 1.8f,
            speechRate = 0.95f,
            voiceModelId = "rajan",
            isPreset = true
        ),
        TranscriptionItem(
            id = 6,
            title = "अभ्यास पाठ",
            content = "महत्वपूर्ण निर्देश:-\nधैर्य और एकाग्रता ही सफलता की कुंजी है। [pause 4s] प्रत्येक शब्द और मात्रा को स्पष्ट रूप से लिखिए। सतत साधना से ही हस्तलेखन में निपुणता आती है।",
            language = "hi",
            chunkSize = 3,
            pauseSeconds = 4.0f,
            fullStopPauseSeconds = 2.0f,
            commaPauseSeconds = 1.0f,
            bracketPauseSeconds = 1.5f,
            speechRate = 0.85f,
            voiceModelId = "acharya_guru",
            isPreset = true
        )
    )
}
