// ============================================================================
// [MEMBER 3 STARTER CONTRACT & OFFLINE FALLBACK STUBS]
// Responsibility: Prompt engineering, LLM API integration/parsing, targeted
//                 right/wrong answer explanations, and offline fallback mode.
// Rules: Plain arrays + int counters ONLY (no ArrayList, HashMap, java.util.*).
//        Return Member 1's SummaryNote and Question subclasses (MCQ / TF).
// ============================================================================

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;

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
            fallbackNote.addKeyword("Study");
            fallbackNote.addKeyword("Learning");
            fallbackNote.addKeyword("Revision");
            fallbackNote.addKeyword("Practice");
            fallbackNote.addKeyPoint("Review key concepts regularly.");
            fallbackNote.addKeyPoint("Practice active recall.");
            fallbackNote.addKeyPoint("Focus on understanding important topics.");
            return fallbackNote;
        }

        // TODO (Member 3):
        // 1. Build structured prompt for summary, keywords, and key points
        // 2. Call LLM API (throw AIServiceException on API/network/parse error)
        // 3. Parse response using plain arrays + counters and return SummaryNote
        String prompt =
        """
        Return ONLY in this format:

        SUMMARY:
        one paragraph

        KEYWORDS:
        keyword1,keyword2,keyword3

        KEYPOINTS:
        point1
        point2
        point3

        Study Material:
        """
    + rawText;

        AIHelper helper = new AIHelper();

        String response =
        helper.ask(prompt);

        String summaryText = response;

        SummaryNote note =
                new SummaryNote(
                        noteId,
                        title,
                        rawText,
                        summaryText);

        return note;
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
        String prompt =
        """
        Generate %d multiple choice questions.

        Format exactly like this:

        QUESTION:
        question text

        A. option A
        B. option B
        C. option C
        D. option D

        ANSWER:
        A

        EXPLANATION:
        short explanation
        """
        .formatted(questionCount);

        AIHelper helper = new AIHelper();

        String response =
        helper.ask(
                prompt + "\n\nStudy Material:\n" + studyMaterial);

        System.out.println(response);

        Question[] questions = new Question[1];

        String[] options = {
                "A. Test Option",
                "B. Test Option",
                "C. Test Option",
                "D. Test Option"
        };

        questions[0] = new MultipleChoiceQuestion(
                "Temporary AI Question",
                options,
                4,
                "A",
                "Temporary explanation");

        return questions;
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
            String prompt = "Question: " + question.getPrompt()
        + "\nStudent Answer: " + userAnswer
        + "\nCorrect Answer: " + question.getCorrectAnswer()
        + "\nExplain briefly why the answer is "
        + (isCorrect ? "correct" : "incorrect");

        AIHelper helper = new AIHelper();

        return helper.ask(prompt);
    }
    
    

            
}
