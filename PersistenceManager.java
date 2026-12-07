// PersistenceManager.java
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class PersistenceManager {
    public static final int MIN_NOTE_CHARS = 10;
    public static final int MAX_SUPPORTED_QUESTIONS = 10;

    private final String notesFilePath;
    private final String quizzesFilePath;
    private final String historyFilePath;

    public PersistenceManager() {
        this("notes.txt", "quizzes.txt", "history.txt");
    }

    public PersistenceManager(String notesFilePath, String quizzesFilePath, String historyFilePath) {
        this.notesFilePath = (notesFilePath == null || notesFilePath.trim().isEmpty())
                ? "notes.txt" : notesFilePath.trim();
        this.quizzesFilePath = (quizzesFilePath == null || quizzesFilePath.trim().isEmpty())
                ? "quizzes.txt" : quizzesFilePath.trim();
        this.historyFilePath = (historyFilePath == null || historyFilePath.trim().isEmpty())
                ? "history.txt" : historyFilePath.trim();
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
    // VALIDATION RULES (THROWING MEMBER 1 CUSTOM EXCEPTIONS)
    // ------------------------------------------------------------------------
    public void validateNotesInput(String rawText) throws EmptyMaterialException {
        if (rawText == null || rawText.trim().length() < MIN_NOTE_CHARS) {
            throw new EmptyMaterialException(
                    "Study material must contain at least " + MIN_NOTE_CHARS + " characters."
            );
        }
    }

    public void validateQuizConfig(String rawText, int questionCount) throws InvalidQuizConfigException {
        if (rawText == null || rawText.trim().isEmpty()
                || questionCount < 1 || questionCount > MAX_SUPPORTED_QUESTIONS) {
            throw new InvalidQuizConfigException(
                    "Provide study material and choose between 1 and " + MAX_SUPPORTED_QUESTIONS + " questions."
            );
        }
    }

    public void validateQuizSubmission(String[] answers, int expectedCount) throws IncompleteQuizException {
        if (answers == null || expectedCount < 1 || answers.length < expectedCount) {
            throw new IncompleteQuizException("Quiz answers are incomplete.");
        }
        for (int i = 0; i < expectedCount; i++) {
            if (answers[i] == null || answers[i].trim().isEmpty()) {
                throw new IncompleteQuizException("Please answer question " + (i + 1) + " before submitting.");
            }
        }
    }

    // ------------------------------------------------------------------------
    // SAVE & LOAD (.TXT PERSISTENCE USING PLAIN ARRAYS + COUNTERS)
    // ------------------------------------------------------------------------
    public void saveAllToFiles(StudyStorage storage) throws IOException {
        if (storage == null) {
            throw new IllegalArgumentException("StudyStorage cannot be null.");
        }
        saveNotes(storage);
        saveQuestions(storage);
        saveHistory(storage);
    }

    private void saveNotes(StudyStorage storage) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(notesFilePath))) {
            SummaryNote[] notes = storage.getNotes();
            int count = storage.getNoteCount();
            for (int i = 0; i < count; i++) {
                if (notes[i] != null) {
                    writer.write(notes[i].formatForFile());
                    writer.newLine();
                }
            }
        }
    }

    private void saveQuestions(StudyStorage storage) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(quizzesFilePath))) {
            Question[] questions = storage.getQuestions();
            int count = storage.getQuestionCount();
            for (int i = 0; i < count; i++) {
                if (questions[i] != null) {
                    writer.write(questions[i].formatForFile());
                    writer.newLine();
                }
            }
        }
    }

    private void saveHistory(StudyStorage storage) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFilePath))) {
            QuizAttempt[] history = storage.getHistory();
            int count = storage.getAttemptCount();
            for (int i = 0; i < count; i++) {
                if (history[i] != null) {
                    writer.write(history[i].formatForFile());
                    writer.newLine();
                }
            }
        }
    }

    public void loadAllFromFiles(StudyStorage storage)
            throws IOException, StorageFullException, InvalidQuizConfigException {
        if (storage == null) {
            throw new IllegalArgumentException("StudyStorage cannot be null.");
        }
        storage.clearAll();
        loadNotes(storage);
        loadQuestions(storage);
        loadHistory(storage);
    }

    private void loadNotes(StudyStorage storage) throws IOException, StorageFullException {
        SummaryNote[] parsed = new SummaryNote[StudyStorage.MAX_NOTES];
        int parsedCount = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(notesFilePath))) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (parsedCount >= StudyStorage.MAX_NOTES) {
                    throw new StorageFullException(
                            "Notes storage is full (max " + StudyStorage.MAX_NOTES + ")."
                    );
                }
                String[] fields = splitByChar(line, '|');
                if (fields.length != 6) {
                    System.err.println("Skipping malformed note line " + lineNum + ": " + line);
                    continue;
                }
                SummaryNote note = new SummaryNote(fields[0], fields[1], fields[2], fields[3]);
                try {
                    String[] keywords = splitListByDoubleSemi(fields[4]);
                    for (int i = 0; i < keywords.length; i++) {
                        note.addKeyword(keywords[i]);
                    }
                    String[] keyPoints = splitListByDoubleSemi(fields[5]);
                    for (int i = 0; i < keyPoints.length; i++) {
                        note.addKeyPoint(keyPoints[i]);
                    }
                } catch (StorageFullException e) {
                    System.err.println("Skipping note line " + lineNum + " (" + e.getMessage() + ")");
                    continue;
                }
                parsed[parsedCount++] = note;
            }
        } catch (FileNotFoundException e) {
            return;
        }

        for (int i = 0; i < parsedCount; i++) {
            storage.addNote(parsed[i]);
        }
    }

    private void loadQuestions(StudyStorage storage)
            throws IOException, InvalidQuizConfigException, StorageFullException {
        Question[] loaded = new Question[StudyStorage.MAX_QUESTIONS];
        int count = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(quizzesFilePath))) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (count >= StudyStorage.MAX_QUESTIONS) {
                    throw new StorageFullException(
                            "Exceeded max question capacity (" + StudyStorage.MAX_QUESTIONS + ")."
                    );
                }
                String[] fields = splitByChar(line, '|');
                if (fields.length == 5 && "MCQ".equals(fields[0])) {
                    String[] options = splitListByDoubleSemi(fields[2]);
                    loaded[count++] = new MultipleChoiceQuestion(
                            fields[1], options, options.length, fields[3], fields[4]
                    );
                } else if (fields.length == 4 && "TF".equals(fields[0])) {
                    loaded[count++] = new TrueFalseQuestion(fields[1], fields[2], fields[3]);
                } else {
                    System.err.println("Skipping malformed question line " + lineNum + ": " + line);
                }
            }
        } catch (FileNotFoundException e) {
            return;
        }

        if (count > 0) {
            storage.setQuestions(loaded, count);
        }
    }

    private void loadHistory(StudyStorage storage) throws IOException, StorageFullException {
        QuizAttempt[] parsed = new QuizAttempt[StudyStorage.MAX_ATTEMPTS];
        int parsedCount = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(historyFilePath))) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (parsedCount >= StudyStorage.MAX_ATTEMPTS) {
                    throw new StorageFullException(
                            "Quiz history storage is full (max " + StudyStorage.MAX_ATTEMPTS + ")."
                    );
                }
                String[] fields = splitByChar(line, '|');
                if (fields.length != 6) {
                    System.err.println("Skipping malformed history line " + lineNum + ": " + line);
                    continue;
                }
                int score;
                int total;
                try {
                    score = Integer.parseInt(fields[2].trim());
                    total = Integer.parseInt(fields[3].trim());
                } catch (NumberFormatException e) {
                    System.err.println("Skipping history line " + lineNum + " with invalid numbers: " + line);
                    continue;
                }

                QuizAttempt attempt = new QuizAttempt(fields[0], fields[1], Math.max(0, total));
                try {
                    String[] answers = splitListByDoubleSemi(fields[5]);
                    for (int i = 0; i < answers.length; i++) {
                        attempt.recordAnswer(answers[i]);
                    }
                } catch (StorageFullException e) {
                    System.err.println("Skipping history line " + lineNum + " (" + e.getMessage() + ")");
                    continue;
                }
                attempt.setScore(score);
                parsed[parsedCount++] = attempt;
            }
        } catch (FileNotFoundException e) {
            return;
        }

        for (int i = 0; i < parsedCount; i++) {
            storage.addAttempt(parsed[i]);
        }
    }

    // ------------------------------------------------------------------------
    // PLAIN-ARRAY STRING SPLIT HELPERS (NO JAVA COLLECTIONS)
    // ------------------------------------------------------------------------
    private String[] splitByChar(String text, char delimiter) {
        if (text == null) {
            return new String[0];
        }
        int partsCount = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == delimiter) {
                partsCount++;
            }
        }
        String[] result = new String[partsCount];
        int start = 0;
        int idx = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == delimiter) {
                result[idx++] = text.substring(start, i);
                start = i + 1;
            }
        }
        result[idx] = text.substring(start);
        return result;
    }

    private String[] splitListByDoubleSemi(String text) {
        if (text == null || text.isEmpty()) {
            return new String[0];
        }
        int itemCount = 1;
        int i = 0;
        while (i < text.length() - 1) {
            if (text.charAt(i) == ';' && text.charAt(i + 1) == ';') {
                itemCount++;
                i += 2;
            } else {
                i++;
            }
        }
        String[] result = new String[itemCount];
        int start = 0;
        int idx = 0;
        i = 0;
        while (i < text.length() - 1) {
            if (text.charAt(i) == ';' && text.charAt(i + 1) == ';') {
                result[idx++] = text.substring(start, i);
                start = i + 2;
                i += 2;
            } else {
                i++;
            }
        }
        result[idx] = text.substring(start);
        return result;
    }
}