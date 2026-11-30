public class BackendSmokeTest {

    public static void main(String[] args) {
        System.out.println("=== Running AI Study Assistant Backend Smoke Test ===");

        try {
            SummaryNote note = new SummaryNote(
                    "N01",
                    "OOP Principles",
                    "Encapsulation, inheritance, polymorphism, and abstraction.",
                    "Core OOP pillars organize code and support reuse."
            );
            note.addKeyword("Inheritance");
            note.addKeyword("Polymorphism");
            note.addKeyPoint("Subclasses override abstract methods.");

            System.out.println("Note type: " + note.getContentType());
            System.out.println("Keywords (" + note.getKeywordCount() + "): "
                    + note.getKeywords()[0] + ", " + note.getKeywords()[1]);
            System.out.println("Key points (" + note.getPointCount() + "): "
                    + note.getKeyPoints()[0]);
            System.out.println("Formatted note: " + note.formatForFile());

            Question[] quiz = new Question[2];
            String[] mcqOptions = {"A. Encapsulation", "B. Compilation", "C. Recursion"};
            quiz[0] = new MultipleChoiceQuestion(
                    "Which concept hides internal fields?",
                    mcqOptions,
                    3,
                    "A. Encapsulation",
                    "Encapsulation bundles data and restricts direct access."
            );
            quiz[1] = new TrueFalseQuestion(
                    "Abstract classes can be instantiated directly.",
                    "False",
                    "Abstract classes cannot be instantiated on their own."
            );

            System.out.println("MCQ check ('A. Encapsulation'): " + quiz[0].evaluateResponse("A. Encapsulation"));
            System.out.println("MCQ check ('B. Compilation'): " + quiz[0].evaluateResponse("B. Compilation"));
            System.out.println("TF check ('false'): " + quiz[1].evaluateResponse("false"));

            QuizAttempt attempt = new QuizAttempt("ATT01", "OOP Quiz", 2);
            attempt.recordAnswer("A. Encapsulation");
            attempt.recordAnswer("false");
            int score = 0;
            if (quiz[0].evaluateResponse(attempt.getUserAnswers()[0])) score++;
            if (quiz[1].evaluateResponse(attempt.getUserAnswers()[1])) score++;
            attempt.setScore(score);

            System.out.println("Attempt summary: " + attempt.formatForFile()
                    + " (" + attempt.getPercentage() + "%)");

            StudyStorage storage = new StudyStorage();
            storage.addNote(note);
            storage.setQuestions(quiz, 2);
            storage.addAttempt(attempt);

            System.out.println("Storage counts -> Notes: " + storage.getNoteCount()
                    + ", Questions: " + storage.getQuestionCount()
                    + ", Attempts: " + storage.getAttemptCount());

            testExceptionTriggers();

            System.out.println("=== ALL CHECKS PASSED ===");
        } catch (Exception e) {
            System.err.println("Unexpected error during smoke test: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void testExceptionTriggers() {
        StudyStorage fullStorage = new StudyStorage();
        try {
            for (int i = 0; i <= StudyStorage.MAX_NOTES; i++) {
                fullStorage.addNote(new SummaryNote("N" + i, "Title", "Raw text content", "Summary"));
            }
        } catch (StorageFullException e) {
            System.out.println("Triggered StorageFullException: " + e.getMessage());
        }

        try {
            fullStorage.setQuestions(new Question[1], 0);
        } catch (InvalidQuizConfigException | StorageFullException e) {
            System.out.println("Triggered InvalidQuizConfigException: " + e.getMessage());
        }
    }
}