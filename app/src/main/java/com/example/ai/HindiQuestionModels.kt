package com.example.ai

enum class HindiQuestionCategory(val icon: String, val hindiTitle: String) {
    WHO("👤", "कौन"),
    WHERE("📍", "कहाँ"),
    WHEN("🕒", "कब"),
    HOW_MANY("🔢", "कितने"),
    WHAT("❓", "क्या"),
    WHY("💡", "क्यों"),
    EXTRA("📝", "अन्य")
}

data class HindiLineQuestion(
    val id: Int,
    val lineIndex: Int,
    val originalLine: String,
    val category: HindiQuestionCategory,
    val questionText: String,
    val answerText: String,
    val entityOrTarget: String,
    val explanationHindi: String,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0
)

data class HindiQuestionsSheetData(
    val transcriptionTitle: String,
    val totalLines: Int,
    val totalQuestions: Int,
    val questions: List<HindiLineQuestion>,
    val generatedWithAi: Boolean
)
