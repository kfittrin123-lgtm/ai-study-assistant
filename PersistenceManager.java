// ============================================================================
// [MEMBER 2 STARTER CONTRACT & VALIDATION STUBS]
// Responsibility: .txt file persistence (notes.txt, quizzes.txt, history.txt)
//                 + input/quiz/submission validation rules.
// Rules: Plain arrays + int counters ONLY (no ArrayList, HashMap, java.util.*).
//        Throw custom exceptions cleanly; do NOT use collections.
// ============================================================================

import java.io.IOException;

public class PersistenceManager {
    // Suggested validation constants (adjust if needed with team)
    public static final int MIN_NOTE_CHARS = 10;
    public static final int MAX_SUPPORTED_QUESTIONS = 10;

    // Suggested fixed-size array limits for line/field parsing (no Collections)
    protected static final int MAX_FIELDS_PER_LINE = 32;
    protected static final int MAX_LIST_ITEMS = 20;

    private final String notesFilePath;
    private final String quizzesFilePath;
    private final String historyFilePath;

    public PersistenceManager() {
        this("notes.txt", "quizzes.txt", "history.txt");
    }

    public PersistenceManager(String notesFilePath, String quizzesFilePath, String historyFilePath) {
        this.notesFilePath = notesFilePath;
        this.quizzesFilePath = quizzesFilePath;
        this.historyFilePath = historyFilePath;
    }

    public String getNotesFilePath() {
        return notesFilePath;
    }

    public String getQuizzesFilePath() {
        return quizzesFilePath;
    }

    public String getHistoryFilePath() {
        return historyFilePath;
    }

    // ------------------------------------------------------------------------
    // [MEMBER 2 - VALIDATION STUBS]
    // Enforce business rules and throw Member 1's custom exceptions.
    // ------------------------------------------------------------------------

    /**
     * Rule: Study notes cannot be null, blank, or shorter than MIN_NOTE_CHARS.
     */
    public void validateNotesInput(String rawText) throws EmptyMaterialException {
        // TODO (Member 2): Check null/blank and length < MIN_NOTE_CHARS
        // throw new EmptyMaterialException("...");
    }

    /**
     * Rule: Quiz generation requires non-empty study material and a valid questionCount.
     */
    public void validateQuizConfig(String rawText, int questionCount) throws InvalidQuizConfigException {
        // TODO (Member 2): Check null/blank study material and questionCount range (1..MAX_SUPPORTED_QUESTIONS)
        // throw new InvalidQuizConfigException("...");
    }

    /**
     * Rule: All expected quiz questions must have a non-blank answer before submission.
     */
    public void validateQuizSubmission(String[] answers, int expectedCount) throws IncompleteQuizException {
        // TODO (Member 2): Check answers array length and ensure answers[0..expectedCount-1] are non-empty
        // throw new IncompleteQuizException("...");
    }

    // ------------------------------------------------------------------------
    // [MEMBER 2 - FILE I/O CONTRACT STUBS]
    // Save and reload plain arrays + counters from StudyStorage using .txt files.
    // ------------------------------------------------------------------------

    public void saveAllToFiles(StudyStorage storage) throws IOException {
        if (storage == null) {
            throw new IllegalArgumentException("StudyStorage cannot be null.");
        }
        // TODO (Member 2):
        // 1. Save notes using storage.getNotes() and storage.getNoteCount() -> notesFilePath
        // 2. Save questions using storage.getQuestions() and storage.getQuestionCount() -> quizzesFilePath
        // 3. Save history using storage.getHistory() and storage.getAttemptCount() -> historyFilePath
    }

    public void loadAllFromFiles(StudyStorage storage)
            throws IOException, StorageFullException, InvalidQuizConfigException {
        if (storage == null) {
            throw new IllegalArgumentException("StudyStorage cannot be null.");
        }
        // TODO (Member 2):
        // 1. If notesFilePath exists, read lines and add SummaryNote items via storage.addNote(...)
        // 2. If quizzesFilePath exists, rebuild Question[] (MCQ / TF) and call storage.setQuestions(arr, count)
        // 3. If historyFilePath exists, rebuild QuizAttempt items and call storage.addAttempt(...)
    }

    // ------------------------------------------------------------------------
    // [MEMBER 2 - OPTIONAL ARRAY/STRING HELPER STUBS]
    // Use plain arrays + count instead of String.split(...).
    // ------------------------------------------------------------------------

    protected int splitByDelimiter(String text, char delimiter, String[] out) {
        // TODO (Member 2): Split `text` by `delimiter` into `out` array and return item count
        return 0;
    }
}


