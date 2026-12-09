//AIService.java
public class AIService {
    private boolean offlineFallbackMode;

    public AIService(boolean ignored) {
    // AI features use whatever provider is configured in ai_config.txt
    // (Gemini or any OpenAI-compatible API). Each request builds a fresh
    // AIHelper, which reloads the saved provider settings.
}

    // Called after provider settings change so any future caching layer
    // knows to reload. Helpers already re-read the config on construction.
    public void refreshProvider() {
        // No cached state yet; new AIHelper instances pick up changes.
    }
    // ------------------------------------------------------------------------
    // SUMMARY & KEYWORD EXTRACTION
    // ------------------------------------------------------------------------
    public SummaryNote generateSummaryAndKeywords(String noteId, String title, String rawText)
            throws EmptyMaterialException, StorageFullException, AIServiceException {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw new EmptyMaterialException("Cannot summarize empty study notes.");
        }
        String cleanTitle = (title == null || title.trim().isEmpty()) ? "Study Note" : title.trim();
        
        String prompt =
                "Summarize the study material and extract key study aids.\n"
                + "Return ONLY in this exact format:\n"
                + "SUMMARY:\n"
                + "one concise summary paragraph based strictly on the material\n"
                + "KEYWORDS:\n"
                + "keyword1, keyword2, keyword3, keyword4\n"
                + "KEYPOINTS:\n"
                + "key point 1\n"
                + "key point 2\n"
                + "key point 3\n\n"
                + "Title: " + cleanTitle + "\n"
                + "Study Material:\n" + rawText;
        AIHelper helper = new AIHelper();
        String response = helper.ask(prompt);
        return parseSummaryResponse(noteId, cleanTitle, rawText, response);
    }

    private SummaryNote buildOfflineSummaryNote(String noteId, String title, String rawText)
            throws StorageFullException {
        String[] sentences = splitSentences(rawText);
        StringBuilder summaryBuilder = new StringBuilder();
        int maxSummarySentences = Math.min(2, sentences.length);
        for (int i = 0; i < maxSummarySentences; i++) {
            if (i > 0) {
                summaryBuilder.append(" ");
            }
            summaryBuilder.append(sentences[i].trim());
        }
        String summary = summaryBuilder.length() > 0
                ? summaryBuilder.toString()
                : "Key overview for '" + title + "' based on provided study notes.";
        SummaryNote note = new SummaryNote(noteId, title, rawText, summary);
        String[] extractedKeywords = extractTopKeywords(rawText, title, SummaryNote.MAX_KEYWORDS);
        int kwLimit = Math.min(5, extractedKeywords.length);
        for (int i = 0; i < kwLimit; i++) {
            note.addKeyword(extractedKeywords[i]);
        }
        int kpLimit = Math.min(3, Math.min(sentences.length, SummaryNote.MAX_KEY_POINTS));
        if (kpLimit > 0) {
            for (int i = 0; i < kpLimit; i++) {
                note.addKeyPoint(sentences[i].trim());
            }
        } else {
            note.addKeyPoint("Review core definitions and examples in '" + title + "'.");
        }
        return note;
    }

    private SummaryNote parseSummaryResponse(String noteId, String title, String rawText, String response)
            throws AIServiceException, StorageFullException {
        if (response == null || response.trim().isEmpty()) {
            throw new AIServiceException("Empty summary response from AI service.");
        }
        String[] lines = splitLines(response);
        String section = "";
        StringBuilder summaryBuf = new StringBuilder();
        String[] keywords = new String[SummaryNote.MAX_KEYWORDS];
        int keywordCount = 0;
        String[] keyPoints = new String[SummaryNote.MAX_KEY_POINTS];
        int pointCount = 0;

        for (int i = 0; i < lines.length; i++) {
            String trimmed = stripMarkdownPrefix(lines[i].trim());
            if (trimmed.isEmpty()) {
                continue;
            }
            String upper = trimmed.toUpperCase();
            if (upper.startsWith("SUMMARY:")) {
                section = "SUMMARY";
                String rest = stripMarkdownPrefix(trimmed.substring(8).trim());
                if (!rest.isEmpty()) {
                    if (summaryBuf.length() > 0) {
                        summaryBuf.append(" ");
                    }
                    summaryBuf.append(rest);
                }
            } else if (upper.startsWith("KEYWORDS:")) {
                section = "KEYWORDS";
                String rest = stripMarkdownPrefix(trimmed.substring(9).trim());
                if (!rest.isEmpty()) {
                    keywordCount = addCommaSeparatedItems(rest, keywords, keywordCount);
                }
            } else if (upper.startsWith("KEYPOINTS:") || upper.startsWith("KEY POINTS:")) {
                section = "KEYPOINTS";
                int colonIdx = trimmed.indexOf(':');
                String rest = (colonIdx >= 0)
                        ? stripBulletPrefix(stripMarkdownPrefix(trimmed.substring(colonIdx + 1).trim()))
                        : "";
                if (!rest.isEmpty() && pointCount < SummaryNote.MAX_KEY_POINTS) {
                    keyPoints[pointCount++] = rest;
                }
            } else if ("SUMMARY".equals(section)) {
                if (summaryBuf.length() > 0) {
                    summaryBuf.append(" ");
                }
                summaryBuf.append(trimmed);
            } else if ("KEYWORDS".equals(section)) {
                keywordCount = addCommaSeparatedItems(trimmed, keywords, keywordCount);
            } else if ("KEYPOINTS".equals(section)) {
                if (pointCount < SummaryNote.MAX_KEY_POINTS) {
                    String cleanedPoint = stripBulletPrefix(trimmed);
                    if (!cleanedPoint.isEmpty()) {
                        keyPoints[pointCount++] = cleanedPoint;
                    }
                }
            }
        }

        String finalSummary = summaryBuf.toString().trim();
        if (finalSummary.isEmpty()) {
            throw new AIServiceException("Could not parse SUMMARY section from AI response.");
        }
        SummaryNote note = new SummaryNote(noteId, title, rawText, finalSummary);
        for (int i = 0; i < keywordCount; i++) {
            note.addKeyword(keywords[i]);
        }
        for (int i = 0; i < pointCount; i++) {
            note.addKeyPoint(keyPoints[i]);
        }
        return note;
    }

    // ------------------------------------------------------------------------
    // QUIZ GENERATION (MIXED MCQ & TRUE/FALSE)
    // ------------------------------------------------------------------------
    public Question[] generateQuiz(String studyMaterial, int questionCount)
            throws InvalidQuizConfigException, AIServiceException {
        if (studyMaterial == null || studyMaterial.trim().isEmpty() || questionCount <= 0) {
            throw new InvalidQuizConfigException("Valid study material and positive question count required.");
        }
                String prompt =
                "Generate exactly " + questionCount + " study questions based on the material below.\n"
                + "Alternate between Multiple Choice (TYPE: MCQ) and True/False (TYPE: TF) when possible.\n"
                + "Follow this exact format for every question:\n"
                + "TYPE: MCQ\n"
                + "QUESTION: question prompt\n"
                + "A. option A\n"
                + "B. option B\n"
                + "C. option C\n"
                + "D. option D\n"
                + "ANSWER: A\n"
                + "EXPLANATION: brief reason\n"
                + "---\n"
                + "For True/False use:\n"
                + "TYPE: TF\n"
                + "QUESTION: statement to evaluate\n"
                + "ANSWER: True\n"
                + "EXPLANATION: brief reason\n"
                + "---\n\n"
                + "Study Material:\n" + studyMaterial;
        AIHelper helper = new AIHelper();
        String response = helper.ask(prompt);
        return parseQuizResponse(response, questionCount);
    }

    private Question[] buildOfflineQuiz(String studyMaterial, int questionCount) {
        String[] sentences = splitSentences(studyMaterial);
        String[] topTerms = extractTopKeywords(studyMaterial, "", 4);
        String[] labels = {"A", "B", "C", "D"};
        Question[] questions = new Question[questionCount];

        for (int i = 0; i < questionCount; i++) {
            String term = (topTerms.length > 0)
                    ? topTerms[i % topTerms.length]
                    : "this topic";
            String baseSentence = (sentences.length > 0)
                    ? sentences[i % sentences.length].trim()
                    : studyMaterial.trim();
            String shortSentence = baseSentence.length() > 130
                    ? baseSentence.substring(0, 130).trim() + "..."
                    : baseSentence;

            if (i % 2 == 0) {
                int correctIdx = i % 4;
                String correctLetter = labels[correctIdx];
                String[] options = new String[4];
                int distractorNum = 1;
                for (int optIdx = 0; optIdx < 4; optIdx++) {
                    if (optIdx == correctIdx) {
                        options[optIdx] = labels[optIdx] + ". Directly relates to " + term + " in the study notes";
                    } else {
                        if (distractorNum == 1) {
                            options[optIdx] = labels[optIdx] + ". Contradicts the stated facts about " + term;
                        } else if (distractorNum == 2) {
                            options[optIdx] = labels[optIdx] + ". Unrelated concept not covered in the material";
                        } else {
                            options[optIdx] = labels[optIdx] + ". Applies only outside the given notes";
                        }
                        distractorNum++;
                    }
                }
                questions[i] = new MultipleChoiceQuestion(
                        "According to your notes, which statement best matches '" + term + "'?",
                        options,
                        4,
                        correctLetter,
                        "Option " + correctLetter + " matches the note details for '" + term + "'."
                );
            } else {
                boolean makeFalseStatement = (i % 4 == 3) && (topTerms.length >= 2);
                if (makeFalseStatement) {
                    String otherTerm = topTerms[(i + 1) % topTerms.length];
                    questions[i] = new TrueFalseQuestion(
                            "True or False: '" + term + "' and '" + otherTerm + "' have identical meanings in your notes.",
                            "False",
                            "'" + term + "' and '" + otherTerm + "' represent distinct items in your notes."
                    );
                } else {
                    questions[i] = new TrueFalseQuestion(
                            "True or False: " + shortSentence,
                            "True",
                            "This statement is drawn from your entered study notes."
                    );
                }
            }
        }
        return questions;
    }

    private Question[] parseQuizResponse(String response, int expectedCount) throws AIServiceException {
        if (response == null || response.trim().isEmpty()) {
            throw new AIServiceException("Empty quiz response from AI service.");
        }
        String[] lines = splitLines(response);
        Question[] parsed = new Question[expectedCount];
        int parsedCount = 0;
        String currentType = "";
        String currentPrompt = "";
        String[] currentOptions = new String[4];
        int currentOptionCount = 0;
        String currentAnswer = "";
        String currentExplanation = "";

        for (int i = 0; i <= lines.length; i++) {
            String rawLine = (i < lines.length) ? stripMarkdownPrefix(lines[i].trim()) : "---";
            boolean isSeparator = "---".equals(rawLine)
                    || (i < lines.length && rawLine.toUpperCase().startsWith("TYPE:") && !currentPrompt.isEmpty());
            if (isSeparator) {
                if (!currentPrompt.isEmpty() || !currentAnswer.isEmpty()) {
                    if (parsedCount < expectedCount) {
                        Question built = buildQuestionFromBlock(
                                currentType, currentPrompt, currentOptions, currentOptionCount,
                                currentAnswer, currentExplanation
                        );
                        if (built == null) {
                            throw new AIServiceException("Unparseable question block in AI quiz response.");
                        }
                        parsed[parsedCount++] = built;
                    }
                    currentType = "";
                    currentPrompt = "";
                    currentOptions = new String[4];
                    currentOptionCount = 0;
                    currentAnswer = "";
                    currentExplanation = "";
                }
                if (i == lines.length || "---".equals(rawLine)) {
                    continue;
                }
            }
            if (rawLine.isEmpty()) {
                continue;
            }
            String upper = rawLine.toUpperCase();
            if (upper.startsWith("TYPE:")) {
                currentType = stripMarkdownPrefix(rawLine.substring(5).trim()).toUpperCase();
            } else if (upper.startsWith("QUESTION:")) {
                currentPrompt = stripMarkdownPrefix(rawLine.substring(9).trim());
            } else if (upper.startsWith("ANSWER:")) {
                currentAnswer = stripMarkdownPrefix(rawLine.substring(7).trim());
            } else if (upper.startsWith("EXPLANATION:")) {
                currentExplanation = stripMarkdownPrefix(rawLine.substring(12).trim());
            } else if (isOptionLine(rawLine) && currentOptionCount < 4) {
                currentOptions[currentOptionCount++] = rawLine;
            }
        }

        if (parsedCount < expectedCount) {
            throw new AIServiceException(
                    "Expected " + expectedCount + " parsed questions, but got " + parsedCount + "."
            );
        }
        return parsed;
    }

    private Question buildQuestionFromBlock(String type, String prompt, String[] options,
                                           int optionCount, String answer, String explanation) {
        if (prompt == null || prompt.trim().isEmpty() || answer == null || answer.trim().isEmpty()) {
            return null;
        }
        String safeExplanation = (explanation == null || explanation.trim().isEmpty())
                ? "Review the study material for this concept."
                : explanation.trim();
        String trimmedAnswer = answer.trim();
        boolean isTrueFalse = "TF".equals(type) || "TRUE/FALSE".equals(type)
                || "TRUEFALSE".equals(type)
                || (("True".equalsIgnoreCase(trimmedAnswer) || "False".equalsIgnoreCase(trimmedAnswer))
                && optionCount == 0);
        if (isTrueFalse) {
            if ("True".equalsIgnoreCase(trimmedAnswer)) {
                return new TrueFalseQuestion(prompt.trim(), "True", safeExplanation);
            }
            if ("False".equalsIgnoreCase(trimmedAnswer)) {
                return new TrueFalseQuestion(prompt.trim(), "False", safeExplanation);
            }
            return null;
        }
        if (optionCount < 2) {
            return null;
        }
        return new MultipleChoiceQuestion(prompt.trim(), options, optionCount, trimmedAnswer, safeExplanation);
    }

    // ------------------------------------------------------------------------
    // ANSWER EXPLANATION
    // ------------------------------------------------------------------------
    public String explainAnswer(Question question, String userAnswer, boolean isCorrect)
            throws AIServiceException {        if (question == null) {
            throw new AIServiceException("Question cannot be null when generating explanation.");
        }
        boolean isUnanswered = (userAnswer == null || userAnswer.trim().isEmpty());
        String displayAnswer = isUnanswered ? "Unanswered" : userAnswer.trim();

        

        String prompt =
                "You are a concise study tutor.\n"
                + "Return plain text ONLY. Do NOT use Markdown (**bold**, *italics*, #) or LaTeX ($...$).\n"
                + "Question: " + question.getPrompt() + "\n"
                + "Student Answer: " + displayAnswer + "\n"
                + "Correct Answer: " + question.getCorrectAnswer() + "\n"
                + "Status: " + (isUnanswered ? "UNANSWERED" : (isCorrect ? "CORRECT" : "INCORRECT")) + "\n"
                + "Explain clearly and briefly why the student's answer is "
                + (isUnanswered ? "unanswered and how to reach the right answer."
                        : (isCorrect ? "correct." : "incorrect and how to reach the right answer."));
        AIHelper helper = new AIHelper();
        String reply = helper.ask(prompt);
        if (reply == null || reply.trim().isEmpty()) {
            throw new AIServiceException("Empty explanation received from AI service.");
        }
        String cleaned = reply.replace("**", "")
                .replace("*", "")
                .replace("$", "")
                .replace("\\times", "x")
                .trim();
        return cleaned;
    }
// ------------------------------------------------------------------------
// QUIZ EXPLANATION FOLLOW-UP QUESTIONS
// ------------------------------------------------------------------------
public String askExplanationFollowUp(Question question, String userAnswer, String followUpQuestion)
        throws AIServiceException {

    if (question == null || followUpQuestion == null || followUpQuestion.trim().isEmpty()) {
        throw new AIServiceException("A quiz question and a follow-up question are required.");
    }

    boolean isUnanswered = (userAnswer == null || userAnswer.trim().isEmpty());
    String displayAnswer = isUnanswered ? "Unanswered" : userAnswer.trim();

    String prompt =
            "You are a friendly study tutor.\n"
            + "Return plain text ONLY. Do NOT use Markdown (**bold**, *italics*, #) or LaTeX ($...$).\n"
            + "The student is looking at this quiz question:\n"
            + "Question: " + question.getPrompt() + "\n"
            + "Correct Answer: " + question.getCorrectAnswer() + "\n"
            + "Student Answer: " + displayAnswer + "\n\n"
            + "Answer the student's follow-up question clearly and simply, "
            + "based on the quiz question above.\n"
            + "Follow-up Question: " + followUpQuestion.trim();

    AIHelper helper = new AIHelper();
    String reply = helper.ask(prompt);

    if (reply == null || reply.trim().isEmpty()) {
        throw new AIServiceException("Empty follow-up response.");
    }

    return reply.replace("**", "")
            .replace("*", "")
            .replace("$", "")
            .trim();
}
// ------------------------------------------------------------------------
// ASK AI ABOUT THE STUDY NOTES (FREE-FORM QUESTIONS)
// ------------------------------------------------------------------------
public String askAboutNotes(String question, String studyMaterial)
        throws AIServiceException {

    if (question == null || question.trim().isEmpty()) {
        throw new AIServiceException("A question is required.");
    }
    if (studyMaterial == null || studyMaterial.trim().isEmpty()) {
        throw new AIServiceException("Study material is required to answer questions.");
    }

    String prompt =
            "You are a friendly, patient study tutor.\n"
            + "Return plain text ONLY. Do NOT use Markdown (**bold**, *italics*, #) or LaTeX ($...$).\n"
            + "The student pasted their study notes below and does not understand part of them.\n"
            + "Find the part of the notes the question refers to and explain it clearly "
            + "and simply, step by step.\n\n"
            + "Student's Question: " + question.trim() + "\n\n"
            + "Study Material:\n" + studyMaterial;

    AIHelper helper = new AIHelper();
    String reply = helper.ask(prompt);

    if (reply == null || reply.trim().isEmpty()) {
        throw new AIServiceException("Empty response from AI service.");
    }

    return reply.replace("**", "")
            .replace("*", "")
            .replace("$", "")
            .trim();
}
// ------------------------------------------------------------------------
// FLASHCARD GENERATION
// ------------------------------------------------------------------------
// Simple flashcard record: front prompt and back answer.
public static final class Flashcard {
    public final String front;
    public final String back;

    public Flashcard(String front, String back) {
        this.front = (front == null) ? "" : front.trim();
        this.back = (back == null) ? "" : back.trim();
    }
}

public Flashcard[] generateFlashcards(String studyMaterial, int cardCount)
        throws AIServiceException {

    if (studyMaterial == null || studyMaterial.trim().isEmpty()) {
        throw new AIServiceException("Study material is required to make flashcards.");
    }
    if (cardCount < 1 || cardCount > 40) {
        throw new AIServiceException("Choose between 1 and 40 flashcards.");
    }

    String prompt =
            "You are a study tutor creating flashcards.\n"
            + "Return plain text ONLY. Do NOT use Markdown or LaTeX.\n"
            + "Create exactly " + cardCount + " flashcards from the study material below.\n"
            + "Follow this exact format for every card:\n"
            + "FRONT: a short question or term\n"
            + "BACK: a concise answer or definition\n"
            + "---\n\n"
            + "Study Material:\n" + studyMaterial;

    AIHelper helper = new AIHelper();
    String response = helper.ask(prompt);
    if (response == null || response.trim().isEmpty()) {
        throw new AIServiceException("Empty flashcard response from AI service.");
    }

    // Plain array + counter (no Java Collections) per project restrictions.
    Flashcard[] cards = new Flashcard[40];
    int parsedCardCount = 0;
    String[] blocks = response.replace("\r\n", "\n").split("\\n---\\n|\\n---|---");
    for (String block : blocks) {
        String front = extractLabeledValue(block, "FRONT:");
        String back = extractLabeledValue(block, "BACK:");
        if (!front.isEmpty() && !back.isEmpty() && parsedCardCount < cards.length) {
            cards[parsedCardCount++] = new Flashcard(front, back);
        }
    }
    if (parsedCardCount == 0) {
        throw new AIServiceException("Could not read any flashcards from the AI response.");
    }
    return cards;
}

private String extractLabeledValue(String block, String label) {
    String text = block.replace("\r\n", "\n");
    int idx = indexOfLabel(text, label);
    if (idx < 0) {
        return "";
    }
    int start = idx + label.length();
    int end = text.length();
    String otherLabel = "FRONT:".equals(label) ? "BACK:" : "FRONT:";
    int other = indexOfLabel(text, otherLabel);
    if (other > start) {
        end = other;
    }
    return text.substring(start, end).replace("\n", " ").trim();
}

private int indexOfLabel(String text, String label) {
    // Case-insensitive, tolerant of stray markdown symbols before the label.
    String upper = text.toUpperCase();
    int pos = upper.indexOf(label);
    if (pos < 0) {
        pos = upper.indexOf(label.replace(":", " :"));
    }
    return pos;
}
// ------------------------------------------------------------------------
// MIND MAP GENERATION
// ------------------------------------------------------------------------
// Parses the AI response into a tree. Expected line format:
//   TOPIC: main topic
//   SUBTOPIC: subtopic title
//   DETAIL: supporting detail
//   DETAIL: another detail
//   SUBTOPIC: next subtopic
//   ...
// DETAIL lines attach to the most recent SUBTOPIC; lines without SUBTOPIC
// attach directly to the root as detail children.
public MindMap generateMindMap(String title, String studyMaterial)
        throws AIServiceException {

    if (studyMaterial == null || studyMaterial.trim().isEmpty()) {
        throw new AIServiceException("Study material is required to build a mind map.");
    }

    String prompt =
            "You are a study tutor building a mind map from lecture notes.\n"
            + "Return plain text ONLY. Do NOT use Markdown or LaTeX.\n"
            + "Follow this exact format:\n"
            + "TOPIC: the main central topic\n"
            + "SUBTOPIC: a major branch (give 3 to 6 subtopics)\n"
            + "DETAIL: a supporting point for the most recent subtopic (1 to 3 per subtopic)\n"
            + "DETAIL lines always come after their SUBTOPIC line.\n\n"
            + "Title hint: " + (title == null ? "" : title.trim()) + "\n"
            + "Study Material:\n" + studyMaterial;

    AIHelper helper = new AIHelper();
    String response = helper.ask(prompt);
    if (response == null || response.trim().isEmpty()) {
        throw new AIServiceException("Empty mind map response from AI service.");
    }

    MindMap map = parseMindMapResponse(title, response, studyMaterial);
    if (map == null || map.root.childCount == 0) {
        throw new AIServiceException("Could not read any subtopics from the AI response.");
    }
    return map;
}

MindMap parseMindMapResponse(String title, String response, String studyMaterial) {
    String[] lines = response.replace("\r\n", "\n").split("\n");
    MindMapNode root = null;
    MindMapNode currentSub = null;

    for (int i = 0; i < lines.length; i++) {
        String raw = lines[i].trim();
        if (raw.isEmpty()) {
            continue;
        }
        String cleaned = stripMarkdownPrefix(raw.replace("**", ""));
        String upper = cleaned.toUpperCase();
        if (upper.startsWith("TOPIC:")) {
            String value = cleaned.substring(6).trim();
            root = new MindMapNode(value.isEmpty() ? "Main Topic" : value);
        } else if (upper.startsWith("SUBTOPIC:")) {
            if (root == null) {
                root = new MindMapNode(title == null ? "Main Topic" : title.trim());
            }
            String value = cleaned.substring(9).trim();
            if (!value.isEmpty()) {
                currentSub = new MindMapNode(value);
                root.addChild(currentSub);
            }
        } else if (upper.startsWith("DETAIL:")) {
            if (root == null) {
                root = new MindMapNode(title == null ? "Main Topic" : title.trim());
            }
            String value = cleaned.substring(7).trim();
            if (value.isEmpty()) {
                continue;
            }
            if (currentSub != null) {
                currentSub.addChild(new MindMapNode(value));
            } else {
                root.addChild(new MindMapNode(value));
            }
        }
    }
    if (root == null) {
        return null;
    }
    MindMap map = new MindMap("MAP-" + System.currentTimeMillis() % 100000, title, root);
    if (studyMaterial != null) {
        map.sourceExcerpt = studyMaterial.length() > 400
                ? studyMaterial.substring(0, 400) : studyMaterial;
    }
    return map;
}

// ------------------------------------------------------------------------
// KEYWORD EXPLANATION & FOLLOW-UP QUESTIONS
// ------------------------------------------------------------------------
public String explainKeyword(String keyword, String studyMaterial)
        throws AIServiceException {

    if (keyword == null || keyword.trim().isEmpty()) {
        throw new AIServiceException("Keyword cannot be empty.");
    }

    

    String prompt =
            "You are a friendly study tutor.\n"
            + "Explain the following keyword in simple language.\n"
            + "Include its meaning and one example.\n"
            + "Base your explanation on the study material provided.\n\n"
            + "Keyword: " + keyword + "\n"
            + "Study Material:\n" + studyMaterial;

    AIHelper helper = new AIHelper();
    String reply = helper.ask(prompt);

    if (reply == null || reply.trim().isEmpty()) {
        throw new AIServiceException("Empty keyword explanation.");
    }

    return reply.trim();
}

public String askKeywordFollowUp(String keyword, String question,
        String studyMaterial) throws AIServiceException {

    if (keyword == null || keyword.trim().isEmpty()
            || question == null || question.trim().isEmpty()) {
        throw new AIServiceException("Keyword and question cannot be empty.");
    }

    

    String prompt =
            "You are a friendly study tutor.\n"
            + "Answer the student's question clearly and simply.\n"
            + "Focus on the selected keyword and use the study material "
            + "as your main reference.\n\n"
            + "Selected Keyword: " + keyword + "\n"
            + "Student's Question: " + question + "\n"
            + "Study Material:\n" + studyMaterial;

    AIHelper helper = new AIHelper();
    String reply = helper.ask(prompt);

    if (reply == null || reply.trim().isEmpty()) {
        throw new AIServiceException("Empty follow-up response.");
    }

    return reply.trim();
}
    // ------------------------------------------------------------------------
    // PLAIN-ARRAY STRING & TEXT HELPERS (NO JAVA COLLECTIONS)
    // ------------------------------------------------------------------------
    private String stripMarkdownPrefix(String text) {
        if (text == null) {
            return "";
        }
        String s = text.replace("**", "").trim();
        while (!s.isEmpty() && (s.charAt(0) == '*' || s.charAt(0) == '#')) {
            s = s.substring(1).trim();
        }
        while (!s.isEmpty() && s.charAt(s.length() - 1) == '*') {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }

    private String[] splitLines(String text) {
        if (text == null || text.isEmpty()) {
            return new String[0];
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        int count = 1;
        for (int i = 0; i < normalized.length(); i++) {
            if (normalized.charAt(i) == '\n') {
                count++;
            }
        }
        String[] lines = new String[count];
        int start = 0;
        int idx = 0;
        for (int i = 0; i < normalized.length(); i++) {
            if (normalized.charAt(i) == '\n') {
                lines[idx++] = normalized.substring(start, i);
                start = i + 1;
            }
        }
        lines[idx] = normalized.substring(start);
        return lines;
    }

    private String[] splitSentences(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new String[0];
        }
        String cleaned = text.replace('\r', ' ').replace('\n', ' ').trim();
        int count = 0;
        int start = 0;
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if (c == '.' || c == '!' || c == '?') {
                if (cleaned.substring(start, i).trim().length() > 0) {
                    count++;
                }
                start = i + 1;
            }
        }
        if (start < cleaned.length() && cleaned.substring(start).trim().length() > 0) {
            count++;
        }
        if (count == 0) {
            return new String[]{cleaned};
        }
        String[] result = new String[count];
        int idx = 0;
        start = 0;
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if (c == '.' || c == '!' || c == '?') {
                String seg = cleaned.substring(start, i).trim();
                if (!seg.isEmpty()) {
                    result[idx++] = seg + c;
                }
                start = i + 1;
            }
        }
        if (start < cleaned.length()) {
            String tail = cleaned.substring(start).trim();
            if (!tail.isEmpty()) {
                result[idx++] = tail;
            }
        }
        return result;
    }

    private int addCommaSeparatedItems(String line, String[] target, int currentCount) {
        int start = 0;
        int count = currentCount;
        for (int i = 0; i <= line.length(); i++) {
            if (i == line.length() || line.charAt(i) == ',') {
                String item = stripBulletPrefix(stripMarkdownPrefix(line.substring(start, i).trim()));
                if (!item.isEmpty() && count < target.length) {
                    target[count++] = item;
                }
                start = i + 1;
            }
        }
        return count;
    }

    private String stripBulletPrefix(String text) {
        if (text == null) {
            return "";
        }
        String s = text.trim();
        if (s.startsWith("- ") || s.startsWith("* ") || s.startsWith("• ")) {
            return s.substring(2).trim();
        }
        return s;
    }

    private boolean isOptionLine(String line) {
        if (line == null || line.length() < 3) {
            return false;
        }
        char first = Character.toUpperCase(line.charAt(0));
        char sep = line.charAt(1);
        return (first == 'A' || first == 'B' || first == 'C' || first == 'D')
                && (sep == '.' || sep == ')' || sep == ':');
    }

    private String[] extractTopKeywords(String text, String fallbackTitle, int maxCount) {
        String safeTitle = (fallbackTitle == null) ? "" : fallbackTitle;
        String combined = (safeTitle + " " + (text == null ? "" : text))
                .replaceAll("[^A-Za-z0-9 ]", " ");
        String[] rawTokens = splitBySpace(combined);
        String[] found = new String[maxCount];
        int foundCount = 0;
        for (int i = 0; i < rawTokens.length && foundCount < maxCount; i++) {
            String token = rawTokens[i].trim();
            if (token.length() < 4 || isCommonStopWord(token)) {
                continue;
            }
            boolean duplicate = false;
            for (int j = 0; j < foundCount; j++) {
                if (found[j].equalsIgnoreCase(token)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                found[foundCount++] = token;
            }
        }
        if (foundCount == 0 && !safeTitle.trim().isEmpty()) {
            found[foundCount++] = safeTitle.trim();
        }
        String[] result = new String[foundCount];
        for (int i = 0; i < foundCount; i++) {
            result[i] = found[i];
        }
        return result;
    }

    private String[] splitBySpace(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new String[0];
        }
        String trimmed = text.trim();
        int count = 1;
        for (int i = 0; i < trimmed.length(); i++) {
            if (trimmed.charAt(i) == ' ') {
                count++;
            }
        }
        String[] parts = new String[count];
        int start = 0;
        int idx = 0;
        for (int i = 0; i < trimmed.length(); i++) {
            if (trimmed.charAt(i) == ' ') {
                parts[idx++] = trimmed.substring(start, i);
                start = i + 1;
            }
        }
        parts[idx] = trimmed.substring(start);
        return parts;
    }

    private boolean isCommonStopWord(String word) {
        String lower = word.toLowerCase();
        return "this".equals(lower) || "that".equals(lower) || "with".equals(lower)
                || "from".equals(lower) || "have".equals(lower) || "into".equals(lower)
                || "when".equals(lower) || "what".equals(lower) || "which".equals(lower)
                || "were".equals(lower) || "been".equals(lower) || "they".equals(lower)
                || "their".equals(lower) || "there".equals(lower) || "about".equals(lower)
                || "study".equals(lower) || "notes".equals(lower);
    }
}


