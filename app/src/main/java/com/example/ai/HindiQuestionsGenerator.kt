package com.example.ai

import kotlin.random.Random

object HindiQuestionsGenerator {

    fun splitTextIntoLines(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val rawSentences = text.split(Regex("[\\n।॥.?!]+"))
            .map { it.trim() }
            .filter { it.length > 5 }

        return if (rawSentences.isNotEmpty()) rawSentences else listOf(text.trim())
    }

    /**
     * Parses explicit multiple choice questions from user text.
     * E.g.:
     * 1. Question
     * A. pachchis b. Sat
     * C. aath D. Panch
     * Or with (A) (B) (C) (D), 1 2 3 4, (1) (2) (3) (4), अबसद, (अ) (ब) (स) (द).
     */
    fun parseExplicitMultipleChoiceQuestions(content: String): List<HindiLineQuestion> {
        val result = mutableListOf<HindiLineQuestion>()
        if (content.isBlank()) return result

        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var currentQuestionNumber = 1
        var currentQuestionText: String? = null
        var currentOptions = mutableListOf<String>()
        var currentAnswerIndex = 0

        // Regex for detecting an option marker: A., (A), a., (a), 1., (1), अ., (अ), ब., (ब), etc.
        val optionMarkerRegex = Regex("(?:^|[ \\t]+)(?:\\(([A-Da-d]|[1-4]|[अबसदकखगघ])\\)|([A-Da-d]|[1-4]|[अबसदकखगघ])[.\\-\\]])[ \\t]*")
        // Regex for question heading: 1. Question, (1) Question, 1) Question, etc.
        val questionStartRegex = Regex("^(?:\\(?(\\d+|[०-९]+)\\)?[.\\-\\)]|प्रश्न\\s*(\\d+)?[:.-]?|Q(?:uestion)?\\s*(\\d+)?[:.-]?)\\s*(.+)$", RegexOption.IGNORE_CASE)
        val answerKeyRegex = Regex("^(?:उत्तर|Ans(?:wer)?)\\s*[:=-]?\\s*([A-Da-d]|[1-4]|[अबसदकखगघ])", RegexOption.IGNORE_CASE)

        fun commitCurrentQuestion() {
            val qText = currentQuestionText
            if (!qText.isNullOrBlank() && currentOptions.isNotEmpty()) {
                val isHindi = qText.any { it in '\u0900'..'\u097F' }
                val paddedOptions = currentOptions.toMutableList()
                while (paddedOptions.size < 4) {
                    paddedOptions.add(if (isHindi) "उपर्युक्त में से कोई नहीं" else "None of the above")
                }
                result.add(
                    HindiLineQuestion(
                        id = currentQuestionNumber,
                        lineIndex = currentQuestionNumber,
                        originalLine = qText,
                        category = HindiQuestionCategory.WHAT,
                        questionText = qText,
                        answerText = paddedOptions.getOrElse(currentAnswerIndex) { paddedOptions.first() },
                        entityOrTarget = "MCQ Option",
                        explanationHindi = if (isHindi) "यह प्रश्न आपके पाठ के विकल्पों पर आधारित है।" else "This question is parsed directly from your passage options.",
                        options = paddedOptions.take(4),
                        correctOptionIndex = currentAnswerIndex.coerceIn(0, 3)
                    )
                )
                currentQuestionNumber++
            }
            currentQuestionText = null
            currentOptions = mutableListOf()
            currentAnswerIndex = 0
        }

        for (line in lines) {
            // Check for Answer key line (e.g. "Ans: B" or "उत्तर: ब")
            val ansMatch = answerKeyRegex.find(line)
            if (ansMatch != null) {
                val key = ansMatch.groupValues[1].uppercase()
                currentAnswerIndex = when (key) {
                    "A", "1", "अ", "क" -> 0
                    "B", "2", "ब", "ख" -> 1
                    "C", "3", "स", "ग" -> 2
                    "D", "4", "द", "घ" -> 3
                    else -> 0
                }
                continue
            }

            // Check if this line contains option markers (e.g. "A. pachchis b. Sat" or "(अ) पच्चीस")
            val optionMatches = optionMarkerRegex.findAll(line).toList()
            if (optionMatches.isNotEmpty()) {
                // Extract options from line
                for (i in optionMatches.indices) {
                    val match = optionMatches[i]
                    val start = match.range.last + 1
                    val end = if (i < optionMatches.size - 1) optionMatches[i + 1].range.first else line.length
                    val optText = line.substring(start, end).trim()
                    if (optText.isNotEmpty()) {
                        currentOptions.add(optText)
                    }
                }
                continue
            }

            // Check if line is a new question
            val qMatch = questionStartRegex.find(line)
            if (qMatch != null) {
                commitCurrentQuestion()
                currentQuestionText = line
                continue
            }

            // If we have an ongoing question with no options yet, append to question
            if (currentQuestionText != null && currentOptions.isEmpty()) {
                currentQuestionText = "$currentQuestionText $line"
            }
        }

        commitCurrentQuestion()
        return result
    }

    /**
     * Generates accurate, meaningful questions and answers from Hindi or English passage.
     */
    fun generateQuestions(title: String, content: String): HindiQuestionsSheetData {
        val explicitQuestions = parseExplicitMultipleChoiceQuestions(content)
        val lines = splitTextIntoLines(content)
        val isHindi = content.any { it in '\u0900'..'\u097F' }
        val effectiveTitle = title.ifBlank { if (isHindi) "अभ्यास गद्यांश" else "Practice Passage" }

        val questionsList = mutableListOf<HindiLineQuestion>()
        var qId = 1

        // If explicit questions exist in the text, add them first!
        for (eq in explicitQuestions) {
            questionsList.add(eq.copy(id = qId++))
        }

        // 1. Overall Passage Main Idea / Theme Question (if text is long enough)
        if (lines.size >= 2 || explicitQuestions.isEmpty()) {
            if (isHindi) {
                val mainTopicQ = "इस गद्यांश ('$effectiveTitle') का मुख्य विषय या केंद्रीय विचार क्या है?"
                val mainTopicA = if (lines.isNotEmpty()) {
                    "यह गद्यांश '${lines.first().take(65)}...' के मुख्य संदर्भ में स्पष्ट विवरण प्रस्तुत करता है।"
                } else {
                    "इस गद्यांश का उद्देश्य $effectiveTitle से संबंधित महत्वपूर्ण जानकारी प्रदान करना है।"
                }
                val distractors = listOf(
                    "$effectiveTitle के विपरीत विचारों की चर्चा",
                    "केवल सामान्य मनोरंजन संबंधी विवरण",
                    "उपर्युक्त में से कोई नहीं"
                )
                val (shuffledOptions, correctIdx) = makeShuffledOptions(mainTopicA, distractors, qId)

                questionsList.add(
                    HindiLineQuestion(
                        id = qId++,
                        lineIndex = 1,
                        originalLine = lines.firstOrNull() ?: content.take(80),
                        category = HindiQuestionCategory.WHAT,
                        questionText = mainTopicQ,
                        answerText = mainTopicA,
                        entityOrTarget = effectiveTitle,
                        explanationHindi = "गद्यांश की प्रारंभिक पंक्तियों से मुख्य विषय एवं केंद्रीय विचार स्पष्ट होता है।",
                        options = shuffledOptions,
                        correctOptionIndex = correctIdx
                    )
                )
            } else {
                val mainTopicQ = "What is the primary theme or central idea of '$effectiveTitle'?"
                val mainTopicA = if (lines.isNotEmpty()) {
                    "The passage focuses on: '${lines.first().take(65)}...'"
                } else {
                    "The central theme relates to key concepts of $effectiveTitle."
                }
                val distractors = listOf(
                    "Historical fiction unrelated to the text",
                    "An informal personal diary entry",
                    "None of the above"
                )
                val (shuffledOptions, correctIdx) = makeShuffledOptions(mainTopicA, distractors, qId)

                questionsList.add(
                    HindiLineQuestion(
                        id = qId++,
                        lineIndex = 1,
                        originalLine = lines.firstOrNull() ?: content.take(80),
                        category = HindiQuestionCategory.WHAT,
                        questionText = mainTopicQ,
                        answerText = mainTopicA,
                        entityOrTarget = effectiveTitle,
                        explanationHindi = "The opening sentences establish the central theme.",
                        options = shuffledOptions,
                        correctOptionIndex = correctIdx
                    )
                )
            }
        }

        // 2. Line-by-line smart grammatical and factual questions
        lines.forEachIndexed { idx, line ->
            val lineNum = idx + 1
            val trimmedLine = line.trim()
            if (trimmedLine.length < 8) return@forEachIndexed

            val q = createQuestionForSentence(trimmedLine, lineNum, isHindi, qId++)
            questionsList.add(q)
        }

        // 3. Overall Summary / Conclusion Question
        if (lines.size >= 3) {
            val lastLine = lines.last()
            if (isHindi) {
                val distractors = listOf(
                    "प्रारंभिक विषय को अधूरा छोड़ देना",
                    "बिना किसी निष्कर्ष के केवल आँकड़े प्रस्तुत करना",
                    "अन्य विषयों पर अचानक चर्चा प्रारंभ करना"
                )
                val (shuffledOptions, correctIdx) = makeShuffledOptions(lastLine, distractors, qId)
                questionsList.add(
                    HindiLineQuestion(
                        id = qId++,
                        lineIndex = lines.size,
                        originalLine = lastLine,
                        category = HindiQuestionCategory.EXTRA,
                        questionText = "गद्यांश के अंत में लेखक क्या निष्कर्ष या मुख्य संदेश देता है?",
                        answerText = lastLine,
                        entityOrTarget = "निष्कर्ष",
                        explanationHindi = "अंतिम पंक्ति में पूरे गद्यांश का संक्षेप और परिणाम निहित है।",
                        options = shuffledOptions,
                        correctOptionIndex = correctIdx
                    )
                )
            } else {
                val distractors = listOf(
                    "An unrelated historical anecdote",
                    "Abandoning the main thesis without resolution",
                    "None of the above"
                )
                val (shuffledOptions, correctIdx) = makeShuffledOptions(lastLine, distractors, qId)
                questionsList.add(
                    HindiLineQuestion(
                        id = qId++,
                        lineIndex = lines.size,
                        originalLine = lastLine,
                        category = HindiQuestionCategory.EXTRA,
                        questionText = "What conclusion or key takeaway is emphasized at the end of the text?",
                        answerText = lastLine,
                        entityOrTarget = "Conclusion",
                        explanationHindi = "The final sentence encapsulates the key takeaway.",
                        options = shuffledOptions,
                        correctOptionIndex = correctIdx
                    )
                )
            }
        }

        return HindiQuestionsSheetData(
            transcriptionTitle = effectiveTitle,
            totalLines = lines.size,
            totalQuestions = questionsList.size,
            questions = questionsList,
            generatedWithAi = true
        )
    }

    private fun makeShuffledOptions(
        correct: String,
        distractors: List<String>,
        seed: Int
    ): Pair<List<String>, Int> {
        val list = mutableListOf(correct)
        list.addAll(distractors.take(3))
        while (list.size < 4) {
            list.add("अन्य कोई विकल्प नहीं")
        }
        val shuffled = list.shuffled(Random(seed * 37 + 13))
        val correctIndex = shuffled.indexOf(correct).coerceAtLeast(0)
        return Pair(shuffled, correctIndex)
    }

    private fun createQuestionForSentence(sentence: String, lineNum: Int, isHindi: Boolean, id: Int): HindiLineQuestion {
        if (isHindi) {
            // Check for definitions (कहते हैं, कहा जाता है, माना जाता है, अर्थ है)
            if (sentence.contains("कहते हैं") || sentence.contains("कहा जाता है") || sentence.contains("अर्थ है") || sentence.contains("माना जाता है")) {
                val keyword = sentence.split(Regex("कहते|कहा|अर्थ|माना")).firstOrNull()?.trim()?.takeLast(30) ?: "इस संकल्पना"
                val distractors = listOf(
                    "इसका अर्थ पूर्णतः विपरीत स्थिति से है",
                    "यह केवल एक काल्पनिक धारणा है",
                    "उपर्युक्त में से कोई नहीं"
                )
                val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)
                return HindiLineQuestion(
                    id = id,
                    lineIndex = lineNum,
                    originalLine = sentence,
                    category = HindiQuestionCategory.WHAT,
                    questionText = "पंक्ति $lineNum के अनुसार '$keyword' किसे कहा गया है / इसका क्या अर्थ है?",
                    answerText = sentence,
                    entityOrTarget = keyword,
                    explanationHindi = "यह पंक्ति परिभाषा या संकल्पना को स्पष्ट करती है।",
                    options = opts,
                    correctOptionIndex = corrIdx
                )
            }

            // Check for reasons (क्योंकि, कारण, इसलिए, जिससे, ताकि, वजह)
            if (sentence.contains("क्योंकि") || sentence.contains("कारण") || sentence.contains("इसलिए") || sentence.contains("ताकि") || sentence.contains("वजह")) {
                val distractors = listOf(
                    "बिना किसी कारण के अचानक हुई घटना",
                    "विपरीत कारणों से उत्पन्न भ्रांति",
                    "कोई स्पष्ट कारण नहीं दिया गया"
                )
                val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)
                return HindiLineQuestion(
                    id = id,
                    lineIndex = lineNum,
                    originalLine = sentence,
                    category = HindiQuestionCategory.WHY,
                    questionText = "पंक्ति $lineNum में व्यक्त स्थिति का क्या कारण या उद्देश्य बताया गया है?",
                    answerText = sentence,
                    entityOrTarget = "कारण",
                    explanationHindi = "यह पंक्ति कारण-परिणाम संबंध को दर्शाती है।",
                    options = opts,
                    correctOptionIndex = corrIdx
                )
            }

            // Check for numbers or statistics (years, percentages, ranges like 40-50)
            val rangeMatch = Regex("(\\d+|[०-९]+)\\s*[-—–]\\s*(\\d+|[०-९]+)").find(sentence)
            val hasDigits = sentence.any { it.isDigit() || it in '०'..'९' }
            if (rangeMatch != null) {
                val rangeStr = rangeMatch.value
                val distractors = listOf(
                    "10-20",
                    "60-70",
                    "उपर्युक्त में से कोई नहीं"
                )
                val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)
                return HindiLineQuestion(
                    id = id,
                    lineIndex = lineNum,
                    originalLine = sentence,
                    category = HindiQuestionCategory.HOW_MANY,
                    questionText = "पंक्ति $lineNum में उल्लेखित सीमा अथवा विस्तार ($rangeStr) का क्या महत्व है?",
                    answerText = sentence,
                    entityOrTarget = rangeStr,
                    explanationHindi = "यह पंक्ति $rangeStr संख्यात्मक सीमा को दर्शाती है।",
                    options = opts,
                    correctOptionIndex = corrIdx
                )
            } else if (hasDigits || sentence.contains("प्रतिशत") || sentence.contains("वर्ष") || sentence.contains("संख्या")) {
                val distractors = listOf(
                    "इसमें कोई निश्चित संख्या नहीं है",
                    "यह केवल अनुमानित काल्पनिक आँकड़ा है",
                    "उपर्युक्त में से कोई नहीं"
                )
                val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)
                return HindiLineQuestion(
                    id = id,
                    lineIndex = lineNum,
                    originalLine = sentence,
                    category = HindiQuestionCategory.HOW_MANY,
                    questionText = "पंक्ति $lineNum में कौन सा महत्वपूर्ण आँकड़ा, संख्या या तथ्य उल्लेखित है?",
                    answerText = sentence,
                    entityOrTarget = "संख्यात्मक तथ्य",
                    explanationHindi = "यह पंक्ति विशिष्ट संख्यात्मक अथवा सांख्यिकीय जानकारी देती है।",
                    options = opts,
                    correctOptionIndex = corrIdx
                )
            }

            // Check for place / location (में, पर, स्थित, स्थान, शहर, देश, भारत)
            if (sentence.contains("स्थित") || sentence.contains("स्थान") || sentence.contains("शहर") || sentence.contains("देश") || sentence.contains("भारत")) {
                val distractors = listOf(
                    "स्थान का कोई उल्लेख नहीं है",
                    "किसी अज्ञात काल्पनिक स्थल की चर्चा है",
                    "उपर्युक्त में से कोई नहीं"
                )
                val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)
                return HindiLineQuestion(
                    id = id,
                    lineIndex = lineNum,
                    originalLine = sentence,
                    category = HindiQuestionCategory.WHERE,
                    questionText = "पंक्ति $lineNum के अनुसार कौन सा स्थान, भौगोलिक क्षेत्र या केंद्र उल्लेखित है?",
                    answerText = sentence,
                    entityOrTarget = "स्थान",
                    explanationHindi = "यह पंक्ति स्थान या भौगोलिक संदर्भ को दर्शाती है।",
                    options = opts,
                    correctOptionIndex = corrIdx
                )
            }

            // Check for important entities / proper nouns / keywords
            val words = sentence.split(" ").filter { it.length > 3 }
            val prominentWord = words.firstOrNull() ?: "इस वाक्य"
            val distractors = listOf(
                "इसके संदर्भ में कोई विशेष विवरण नहीं है",
                "यह बात गद्यांश में अस्वीकार की गई है",
                "उपर्युक्त में से कोई नहीं"
            )
            val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)

            return HindiLineQuestion(
                id = id,
                lineIndex = lineNum,
                originalLine = sentence,
                category = HindiQuestionCategory.WHAT,
                questionText = "पंक्ति $lineNum के अनुसार '$prominentWord' के संदर्भ में क्या बताया गया है?",
                answerText = sentence,
                entityOrTarget = prominentWord,
                explanationHindi = "यह पंक्ति विषय के महत्वपूर्ण पहलू को रेखांकित करती है।",
                options = opts,
                correctOptionIndex = corrIdx
            )
        } else {
            // English question generation
            if (sentence.contains("because", ignoreCase = true) || sentence.contains("due to", ignoreCase = true) || sentence.contains("therefore", ignoreCase = true)) {
                val distractors = listOf("No specific cause was identified", "An accidental unrelated coincidence", "None of the above")
                val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)
                return HindiLineQuestion(
                    id = id,
                    lineIndex = lineNum,
                    originalLine = sentence,
                    category = HindiQuestionCategory.WHY,
                    questionText = "According to sentence $lineNum, what is the cause or reasoning presented?",
                    answerText = sentence,
                    entityOrTarget = "Cause & Effect",
                    explanationHindi = "This sentence explains a causal relationship.",
                    options = opts,
                    correctOptionIndex = corrIdx
                )
            }

            val hasDigits = sentence.any { it.isDigit() }
            if (hasDigits || sentence.contains("percent", ignoreCase = true) || sentence.contains("year", ignoreCase = true)) {
                val distractors = listOf("It contains no numbers or facts", "Only speculative guesses", "None of the above")
                val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)
                return HindiLineQuestion(
                    id = id,
                    lineIndex = lineNum,
                    originalLine = sentence,
                    category = HindiQuestionCategory.HOW_MANY,
                    questionText = "What specific statistic, date, or factual detail is given in sentence $lineNum?",
                    answerText = sentence,
                    entityOrTarget = "Factual Detail",
                    explanationHindi = "This sentence highlights concrete factual data.",
                    options = opts,
                    correctOptionIndex = corrIdx
                )
            }

            val words = sentence.split(" ").filter { it.length > 4 }
            val keyWord = words.firstOrNull() ?: "the author"
            val distractors = listOf("The text opposes this statement", "It is deemed irrelevant to the theme", "None of the above")
            val (opts, corrIdx) = makeShuffledOptions(sentence, distractors, id)

            return HindiLineQuestion(
                id = id,
                lineIndex = lineNum,
                originalLine = sentence,
                category = HindiQuestionCategory.WHAT,
                questionText = "In sentence $lineNum, what key information is stated regarding '$keyWord'?",
                answerText = sentence,
                entityOrTarget = keyWord,
                explanationHindi = "This sentence provides essential context.",
                options = opts,
                correctOptionIndex = corrIdx
            )
        }
    }
}
