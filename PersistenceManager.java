// PersistenceManager.java
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class PersistenceManager {
    public static final int MIN_NOTE_CHARS = 10;
    public static final int MAX_SUPPORTED_QUESTIONS = 40;

    private final String notesFilePath;
    private final String quizzesFilePath;
    private final String historyFilePath;
    private final String libraryFilePath;
    private final String mindMapsFilePath;

    public PersistenceManager() {
        this("notes.txt", "quizzes.txt", "history.txt", "library.txt", "mindmaps.txt");
    }

    public PersistenceManager(String notesFilePath, String quizzesFilePath, String historyFilePath) {
        this(notesFilePath, quizzesFilePath, historyFilePath, null, null);
    }

    public PersistenceManager(String notesFilePath, String quizzesFilePath, String historyFilePath,
            String libraryFilePath, String mindMapsFilePath) {
        this.notesFilePath = (notesFilePath == null || notesFilePath.trim().isEmpty())
                ? "notes.txt" : notesFilePath.trim();
        this.quizzesFilePath = (quizzesFilePath == null || quizzesFilePath.trim().isEmpty())
                ? "quizzes.txt" : quizzesFilePath.trim();
        this.historyFilePath = (historyFilePath == null || historyFilePath.trim().isEmpty())
                ? "history.txt" : historyFilePath.trim();
        this.libraryFilePath = (libraryFilePath == null || libraryFilePath.trim().isEmpty())
                ? "library.txt" : libraryFilePath.trim();
        this.mindMapsFilePath = (mindMapsFilePath == null || mindMapsFilePath.trim().isEmpty())
                ? "mindmaps.txt" : mindMapsFilePath.trim();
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
        saveLibrary(storage);
        saveMindMaps(storage);
    }

    // Library file layout: one item per block.
    //   ITEM|id|title|fileName|fileType|subject|uploadStamp
    //   CONTENT lines... (raw, until END_ITEM)
    private void saveLibrary(StudyStorage storage) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(libraryFilePath))) {
            LibraryItem[] items = storage.getLibraryItems();
            int count = storage.getLibraryItemCount();
            for (int i = 0; i < count; i++) {
                if (items[i] == null) {
                    continue;
                }
                LibraryItem item = items[i];
                writer.write("ITEM|" + TextSanitizer.sanitizeField(item.id) + "|"
                        + TextSanitizer.sanitizeField(item.title) + "|"
                        + TextSanitizer.sanitizeField(item.fileName) + "|"
                        + TextSanitizer.sanitizeField(item.fileType) + "|"
                        + TextSanitizer.sanitizeField(item.subject) + "|"
                        + TextSanitizer.sanitizeField(item.uploadStamp));
                writer.newLine();
                writer.write("CONTENT");
                writer.newLine();
                writer.write(item.content == null ? "" : item.content);
                writer.newLine();
                writer.write("END_ITEM");
                writer.newLine();
            }
        }
    }

    // Mind map file layout: one map per block.
    //   MAP|id|title|createdStamp
    //   NODE|depth|collapsed(0/1)|label [| description]
    // Depth 0 = root; each NODE belongs to the most recent node of depth-1.
    private void saveMindMaps(StudyStorage storage) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(mindMapsFilePath))) {
            MindMap[] maps = storage.getMindMaps();
            int count = storage.getMindMapCount();
            for (int i = 0; i < count; i++) {
                if (maps[i] == null || maps[i].root == null) {
                    continue;
                }
                MindMap map = maps[i];
                writer.write("MAP|" + TextSanitizer.sanitizeField(map.id) + "|"
                        + TextSanitizer.sanitizeField(map.title) + "|"
                        + TextSanitizer.sanitizeField(map.createdStamp));
                writer.newLine();
                writeNodeLines(writer, map.root, 0);
                writer.write("END_MAP");
                writer.newLine();
            }
        }
    }

    private void writeNodeLines(BufferedWriter writer, MindMapNode node, int depth)
            throws IOException {
        writer.write("NODE|" + depth + "|" + (node.collapsed ? "1" : "0") + "|"
                + TextSanitizer.sanitizeField(node.label)
                + (node.description == null || node.description.isEmpty()
                        ? "" : "|" + TextSanitizer.sanitizeField(node.description)));
        writer.newLine();
        for (int i = 0; i < node.childCount; i++) {
            writeNodeLines(writer, node.children[i], depth + 1);
        }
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
        loadLibrary(storage);
        loadMindMaps(storage);
    }

    private void loadLibrary(StudyStorage storage) throws IOException, StorageFullException {
        try (BufferedReader reader = new BufferedReader(new FileReader(libraryFilePath))) {
            String line;
            LibraryItem current = null;
            boolean inContent = false;
            StringBuilder contentBuf = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("ITEM|")) {
                    String[] fields = splitByChar(line, '|');
                    if (fields.length == 7) {
                        current = new LibraryItem(fields[1], fields[2], fields[3],
                                fields[4], fields[5], fields[6], "");
                    }
                    inContent = false;
                    contentBuf.setLength(0);
                } else if ("CONTENT".equals(line)) {
                    inContent = true;
                    contentBuf.setLength(0);
                } else if ("END_ITEM".equals(line)) {
                    if (current != null) {
                        current.content = contentBuf.toString();
                        storage.addLibraryItem(current);
                    }
                    current = null;
                    inContent = false;
                    contentBuf.setLength(0);
                } else if (inContent) {
                    contentBuf.append(line).append("\n");
                }
            }
        } catch (FileNotFoundException e) {
            return;
        }
    }

    private void loadMindMaps(StudyStorage storage) throws IOException, StorageFullException {
        try (BufferedReader reader = new BufferedReader(new FileReader(mindMapsFilePath))) {
            String line;
            MindMap current = null;
            MindMapNode[] lastAtDepth = new MindMapNode[16];
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("MAP|")) {
                    String[] fields = splitByChar(line, '|');
                    if (fields.length >= 3) {
                        String stamp = fields.length >= 4 ? fields[3] : "";
                        current = new MindMap(fields[1], fields[2],
                                new MindMapNode(fields[2]));
                        current.createdStamp = stamp;
                        lastAtDepth = new MindMapNode[16];
                        lastAtDepth[0] = current.root;
                    }
                } else if (line.startsWith("NODE|")) {
                    if (current == null) {
                        continue;
                    }
                    String[] fields = splitByChar(line, '|');
                    if (fields.length < 4) {
                        continue;
                    }
                    try {
                        int depth = Integer.parseInt(fields[1].trim());
                        boolean collapsed = "1".equals(fields[2].trim());
                        String label = fields[3];
                        String description = fields.length >= 5 ? fields[4] : "";
                        MindMapNode node = new MindMapNode(label);
                        node.description = description;
                        node.collapsed = collapsed;
                        if (depth > 0 && depth < lastAtDepth.length && lastAtDepth[depth - 1] != null) {
                            lastAtDepth[depth - 1].addChild(node);
                        }
                        if (depth < lastAtDepth.length) {
                            lastAtDepth[depth] = node;
                        }
                    } catch (NumberFormatException ignored) {
                        // Skip malformed depth.
                    }
                } else if ("END_MAP".equals(line)) {
                    if (current != null) {
                        storage.addMindMap(current);
                    }
                    current = null;
                }
            }
        } catch (FileNotFoundException e) {
            return;
        }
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