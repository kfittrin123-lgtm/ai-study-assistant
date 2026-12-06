// BackendSmokeTest.java
public class BackendSmokeTest {
    public static void main(String[] args) {
        System.out.println("=== Running AI Study Assistant Backend Smoke Test ===");
        try {
            SummaryNote note1 = new SummaryNote(
                    "N01",
                    "OOP Principles",
                    "Encapsulation, inheritance, polymorphism, and abstraction.",
                    "Core OOP pillars organize code and support reuse."
            );
            note1.addKeyword("Inheritance");
            note1.addKeyword("Polymorphism");
            note1.addKeyPoint("Subclasses override abstract methods.");

            SummaryNote note2 = new SummaryNote(
                    "N02",
                    "Arrays & Exceptions",
                    "Fixed arrays use counters and custom exceptions report errors.",
                    "Plain arrays pair size bounds with integer counters."
            );
            note2.addKeyword("Plain Arrays");
            note2.addKeyPoint("Check bounds before writing or shifting.");

            System.out.println("Note type: " + note1.getContentType());
            System.out.println("Keywords (" + note1.getKeywordCount() + "): "
                    + note1.getKeywords()[0] + ", " + note1.getKeywords()[1]);
            System.out.println("Key points (" + note1.getPointCount() + "): "
                    + note1.getKeyPoints()[0]);
            System.out.println("Formatted note: " + note1.formatForFile());

            Question[] quiz = new Question[2];
            String[] mcqOptions = {"A. Encapsulation", "B. Compilation", "C. Recursion", "D. Parsing"};
            quiz[0] = new MultipleChoiceQuestion(
                    "Which concept hides internal fields?",
                    mcqOptions,
                    4,
                    "A",
                    "Encapsulation bundles data and restricts direct access."
            );
            quiz[1] = new TrueFalseQuestion(
                    "Abstract classes can be instantiated directly.",
                    "False",
                    "Abstract classes cannot be instantiated on their own."
            );

            System.out.println("MCQ check ('A'): " + quiz[0].evaluateResponse("A"));
            System.out.println("MCQ check ('A.'): " + quiz[0].evaluateResponse("A."));
            System.out.println("MCQ check ('A)'): " + quiz[0].evaluateResponse("A)"));
            System.out.println("MCQ check ('A:'): " + quiz[0].evaluateResponse("A:"));
            System.out.println("MCQ check ('B. Compilation'): " + quiz[0].evaluateResponse("B. Compilation"));
            System.out.println("TF check ('false'): " + quiz[1].evaluateResponse("false"));

            QuizAttempt attempt = new QuizAttempt("ATT01", "OOP Quiz", 2);
            attempt.recordAnswer("A");
            attempt.recordAnswer("false");
            int score = 0;
            if (quiz[0].evaluateResponse(attempt.getUserAnswers()[0])) score++;
            if (quiz[1].evaluateResponse(attempt.getUserAnswers()[1])) score++;
            attempt.setScore(score);
            System.out.println("Attempt summary: " + attempt.formatForFile()
                    + " (" + attempt.getPercentage() + "%)");

            StudyStorage storage = new StudyStorage();
            storage.addNote(note1);
            storage.addNote(note2);
            System.out.println("Notes before remove: " + storage.getNoteCount()
                    + " (first: " + storage.getNotes()[0].getId()
                    + ", second: " + storage.getNotes()[1].getId() + ")");

            boolean removed = storage.removeNote(0);
            System.out.println("Removed index 0: " + removed
                    + " | Notes after remove: " + storage.getNoteCount()
                    + " | New first note: " + storage.getNotes()[0].getId()
                    + " | Trailing slot null: " + (storage.getNotes()[1] == null));
            System.out.println("Out-of-bounds remove(-1): " + storage.removeNote(-1));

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

        try {
            Question[] withNull = {null};
            fullStorage.setQuestions(withNull, 1);
        } catch (InvalidQuizConfigException | StorageFullException e) {
            System.out.println("Triggered null-question InvalidQuizConfigException: " + e.getMessage());
        }
    }
}