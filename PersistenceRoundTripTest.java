// PersistenceRoundTripTest.java
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;

public class PersistenceRoundTripTest {
    private static final String TEST_NOTES = "test_notes.txt";
    private static final String TEST_QUIZZES = "test_quizzes.txt";
    private static final String TEST_HISTORY = "test_history.txt";

    public static void main(String[] args) {
        System.out.println("=== Running Persistence Round-Trip Test ===");
        cleanupFiles();
        try {
            PersistenceManager pm = new PersistenceManager(TEST_NOTES, TEST_QUIZZES, TEST_HISTORY);

            // 1. Populate initial storage
            StudyStorage original = new StudyStorage();

            SummaryNote note = new SummaryNote(
                    "N01",
                    "Data Structures",
                    "Arrays have fixed size; linked lists grow dynamically.",
                    "Plain arrays pair fixed capacity with an integer counter."
            );
            note.addKeyword("Arrays");
            note.addKeyword("Counters");
            note.addKeyPoint("Track active elements explicitly with a counter.");
            original.addNote(note);

            String[] options = {"A. O(1)", "B. O(n)", "C. O(log n)", "D. O(n^2)"};
            Question[] questions = new Question[2];
            questions[0] = new MultipleChoiceQuestion(
                    "What is the time complexity of indexed array access?",
                    options,
                    4,
                    "A",
                    "Direct index arithmetic gives O(1) access."
            );
            questions[1] = new TrueFalseQuestion(
                    "Plain arrays require java.util.ArrayList.",
                    "False",
                    "Plain arrays are built directly into the Java language."
            );
            original.setQuestions(questions, 2);

            QuizAttempt attempt = new QuizAttempt("ATT01", "Data Structures Quiz", 2);
            attempt.recordAnswer("A");
            attempt.recordAnswer("False");
            attempt.setScore(2);
            original.addAttempt(attempt);

            // 2. Save to .txt files
            pm.saveAllToFiles(original);

            // 3. Reload into a fresh StudyStorage instance
            StudyStorage reloaded = new StudyStorage();
            pm.loadAllFromFiles(reloaded);

            assertTrue(reloaded.getNoteCount() == 1, "Expected 1 reloaded note");
            assertTrue("N01".equals(reloaded.getNotes()[0].getId()), "Note ID mismatch");
            assertTrue(reloaded.getNotes()[0].getKeywordCount() == 2, "Expected 2 keywords");
            assertTrue(reloaded.getNotes()[0].getPointCount() == 1, "Expected 1 key point");

            assertTrue(reloaded.getQuestionCount() == 2, "Expected 2 reloaded questions");
            assertTrue(reloaded.getQuestions()[0] instanceof MultipleChoiceQuestion, "Expected MCQ");
            assertTrue(reloaded.getQuestions()[1] instanceof TrueFalseQuestion, "Expected TF");
            assertTrue(reloaded.getQuestions()[0].evaluateResponse("A."), "MCQ evaluation failed after reload");
            assertTrue(reloaded.getQuestions()[1].evaluateResponse("false"), "TF evaluation failed after reload");

            assertTrue(reloaded.getAttemptCount() == 1, "Expected 1 reloaded attempt");
            assertTrue(reloaded.getHistory()[0].getScore() == 2, "Score mismatch after reload");
            assertTrue(reloaded.getHistory()[0].getAnswerCount() == 2, "Answer count mismatch after reload");

            // 4. Test loading twice does not duplicate data
            pm.loadAllFromFiles(reloaded);
            assertTrue(reloaded.getNoteCount() == 1, "Expected 1 note after second loadAllFromFiles");
            assertTrue(reloaded.getQuestionCount() == 2, "Expected 2 questions after second loadAllFromFiles");
            assertTrue(reloaded.getAttemptCount() == 1, "Expected 1 attempt after second loadAllFromFiles");

            // 5. Test corrupted line handling (skips bad line, keeps valid line)
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(TEST_NOTES))) {
                writer.write("N01|Data Structures|Raw text|Summary|Arrays;;Counters|Key point 1");
                writer.newLine();
                writer.write("CORRUPTED_LINE_WITHOUT_ENOUGH_FIELDS");
                writer.newLine();
                writer.write("N02|Algorithms|More raw text|Summary 2|Sorting|Key point 2");
                writer.newLine();
            }
            StudyStorage partialRecovery = new StudyStorage();
            pm.loadAllFromFiles(partialRecovery);
            assertTrue(partialRecovery.getNoteCount() == 2, "Expected 2 valid notes after skipping corrupted line");
            assertTrue("N01".equals(partialRecovery.getNotes()[0].getId()), "First recovered note should be N01");
            assertTrue("N02".equals(partialRecovery.getNotes()[1].getId()), "Second recovered note should be N02");

            System.out.println("Reloaded Notes: " + reloaded.getNoteCount()
                    + " | Recovered Notes (with 1 bad line skipped): " + partialRecovery.getNoteCount());
            System.out.println("=== PERSISTENCE ROUND-TRIP PASSED ===");
        } catch (Exception e) {
            System.err.println("Persistence test failed: " + e.getMessage());
            e.printStackTrace();
        } finally {
            cleanupFiles();
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void cleanupFiles() {
        new File(TEST_NOTES).delete();
        new File(TEST_QUIZZES).delete();
        new File(TEST_HISTORY).delete();
    }
}