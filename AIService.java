// ============================================================================
// [MEMBER 3 STARTER CONTRACT & OFFLINE FALLBACK STUBS]
// Responsibility: Prompt engineering, LLM API integration/parsing, targeted
//                 right/wrong answer explanations, and offline fallback mode.
// Rules: Plain arrays + int counters ONLY (no ArrayList, HashMap, java.util.*).
//        Return Member 1's SummaryNote and Question subclasses (MCQ / TF).
// ============================================================================

public class AIService {
    private boolean offlineFallbackMode;

    public AIService(boolean offlineFallbackMode) {
        this.offlineFallbackMode = offlineFallbackMode;
    }

    public boolean isOfflineFallbackMode() {
        return offlineFallbackMode;
    }

    public void setOfflineFallbackMode(boolean offlineFallbackMode) {
        this.offlineFallbackMode = offlineFallbackMode;
    }

    // ------------------------------------------------------------------------
    // [MEMBER 3 - SUMMARY & KEYWORD EXTRACTION STUB]
    // ------------------------------------------------------------------------

    /**
     * Generates a SummaryNote populated with summaryText, keywords[], and keyPoints[].
     * Must work in offlineFallbackMode for reliable live demos without internet.
     */
    public SummaryNote generateSummaryAndKeywords(String noteId, String title, String rawText)
            throws EmptyMaterialException, StorageFullException, AIServiceException {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw new EmptyMaterialException("Cannot summarize empty study notes.");
        }

        if (offlineFallbackMode) {
            // TODO (Member 3): Customize offline fallback summary, keywords, and key points
            SummaryNote fallbackNote = new SummaryNote(
                    noteId,
                    title,
                    rawText,
                    "Offline fallback summary for: " + title
            );
            fallbackNote.addKeyword("Sample Keyword 1");
            fallbackNote.addKeyword("Sample Keyword 2");
            fallbackNote.addKeyPoint("Offline fallback key point from study notes.");
            return fallbackNote;
        }

        // TODO (Member 3):
        // 1. Build structured prompt for summary, keywords, and key points
        // 2. Call LLM API (throw AIServiceException on API/network/parse error)
        // 3. Parse response using plain arrays + counters and return SummaryNote
        throw new AIServiceException("Live AI summary generation not yet implemented.");
    }

    // ------------------------------------------------------------------------
    // [MEMBER 3 - QUIZ GENERATION STUB]
    // ------------------------------------------------------------------------

    /**
     * Generates an array of Question objects (MultipleChoiceQuestion / TrueFalseQuestion)
     * of exact length `questionCount`.
     */
    public Question[] generateQuiz(String studyMaterial, int questionCount)
            throws InvalidQuizConfigException, AIServiceException {
        if (studyMaterial == null || studyMaterial.trim().isEmpty() || questionCount <= 0) {
            throw new InvalidQuizConfigException("Valid study material and positive question count required.");
        }

        if (offlineFallbackMode) {
            // TODO (Member 3): Improve offline fallback questions as needed
            Question[] questions = new Question[questionCount];
            for (int i = 0; i < questionCount; i++) {
                if (i % 2 == 0) {
                    String[] options = new String[4];
                    options[0] = "A. Choice 1";
                    options[1] = "B. Choice 2";
                    options[2] = "C. Choice 3";
                    options[3] = "D. Choice 4";
                    questions[i] = new MultipleChoiceQuestion(
                            "Offline MCQ #" + (i + 1) + ": Select the best answer.",
                            options,
                            4,
                            "A",
                            "Choice A is the sample correct answer in offline mode."
                    );
                } else {
                    questions[i] = new TrueFalseQuestion(
                            "Offline True/False #" + (i + 1) + ": Active recall helps revision.",
                            "True",
                            "Testing yourself improves retention."
                    );
                }
            }
            return questions;
        }

        // TODO (Member 3):
        // 1. Build structured quiz prompt requesting `questionCount` questions
        // 2. Call LLM API and parse into Question[] (MultipleChoiceQuestion / TrueFalseQuestion)
        // 3. Throw AIServiceException if response is invalid or unparseable
        throw new AIServiceException("Live AI quiz generation not yet implemented.");
    }

    // ------------------------------------------------------------------------
    // [MEMBER 3 - ANSWER EXPLANATION STUB]
    // ------------------------------------------------------------------------

    /**
     * Explains why the user's answer is right or wrong for active recall feedback.
     */
    public String explainAnswer(Question question, String userAnswer, boolean isCorrect)
            throws AIServiceException {
        if (question == null) {
            throw new AIServiceException("Question cannot be null when generating explanation.");
        }

        if (offlineFallbackMode) {
            // TODO (Member 3): Refine right/wrong feedback phrasing for offline mode
            if (isCorrect) {
                return "Correct! " + question.getExplanation();
            }
            return "Incorrect (your answer: " + userAnswer + "). Expected: "
                    + question.getCorrectAnswer() + ". " + question.getExplanation();
        }

        // TODO (Member 3):
        // 1. Build explanation prompt using question, userAnswer, and isCorrect
        // 2. Call LLM API and return explanation text (throw AIServiceException on failure)
        throw new AIServiceException("Live AI answer explanation not yet implemented.");
    }
}


