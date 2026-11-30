public class BackendSmokeTest {

    public static void main(String[] args) {
        System.out.println("=== Running AI Study Assistant Backend Smoke Test ===");

        try {
            // 1. Test SummaryNote (inheritance + fixed arrays with counters)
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

            // 2. Test polymorphic Question subclasses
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

            // 3. Test QuizAttempt & percentage calculation
            QuizAttempt attempt = new QuizAttempt("ATT01", "OOP Quiz", 2);
            attempt.recordAnswer("A. Encapsulation");
            attempt.recordAnswer("false");
            int score = 0;
            if (quiz[0].evaluateResponse(attempt.getUserAnswers()[0])) score++;
            if (quiz[1].evaluateResponse(attempt.getUserAnswers()[1])) score++;
            attempt.setScore(score);

            System.out.println("Attempt summary: " + attempt.formatForFile()
                    + " (" + attempt.getPercentage() + "%)");

            // 4. Test StudyStorage
            StudyStorage storage = new StudyStorage();
            storage.addNote(note);
            storage.setQuestions(quiz, 2);
            storage.addAttempt(attempt);

            System.out.println("Storage counts -> Notes: " + storage.getNoteCount()
                    + ", Questions: " + storage.getQuestionCount()
                    + ", Attempts: " + storage.getAttemptCount());

            // 5. Verify all 5 custom exceptions can be thrown and caught
            testCustomExceptions();

            System.out.println("=== ALL CHECKS PASSED ===");
        } catch (Exception e) {
            System.err.println("Unexpected error during smoke test: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void testCustomExceptions() {
        try {
            throw new EmptyMaterialException("Study material is empty.");
        } catch (EmptyMaterialException e) {
            System.out.println("Caught EmptyMaterialException: " + e.getMessage());
        }

        try {
            throw new InvalidQuizConfigException("Invalid question count.");
        } catch (InvalidQuizConfigException e) {
            System.out.println("Caught InvalidQuizConfigException: " + e.getMessage());
        }

        try {
            throw new StorageFullException("Array capacity reached.");
        } catch (StorageFullException e) {
            System.out.println("Caught StorageFullException: " + e.getMessage());
        }

        try {
            throw new IncompleteQuizException("Not all questions answered.");
        } catch (IncompleteQuizException e) {
            System.out.println("Caught IncompleteQuizException: " + e.getMessage());
        }

        try {
            throw new AIServiceException("AI request timed out.");
        } catch (AIServiceException e) {
            System.out.println("Caught AIServiceException: " + e.getMessage());
        }
    }
}