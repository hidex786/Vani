package `in`.vaani.engine

/** Prompts the user copies into an AI assistant of their choice. */
object Prompts {
    fun lesson(topic: String, language: String, level: String) =
        "Write about ${topic.ifBlank { "[TOPIC]" }} in $language for ${level.ifBlank { "[LEVEL]" }} with correct " +
            "grammar, headings and numbered points. Start each section with an emotion tag like {calm 60%}. " +
            "Put tables between (table horizontal) or (table vertical) and (end table), with semicolons between columns."

    fun quiz(language: String, text: String) =
        "From the text below, make 6 multiple-choice questions in $language, each with 4 options, one correct " +
            "answer and a short explanation. Use exactly this format:\n" +
            "(quiz)\nQ: question\nA) option\nB) option\nC) option\nD) option\nAnswer: B\nExplanation: text\n(end quiz)\n" +
            "Text: ${text.ifBlank { "[PASTE]" }}"
}
