import java.io.*;

public class PersistenceManager {

    public static final int MIN_NOTE_CHARS = 10;
    public static final int MAX_SUPPORTED_QUESTIONS = 10;

    private String notesFilePath, quizzesFilePath, historyFilePath;

    public PersistenceManager() {
    this("C:/Users/amin/Documents/GitHub/ai-study-assistant/notes.txt",
         "C:/Users/amin/Documents/GitHub/ai-study-assistant/quizzes.txt",
         "C:/Users/amin/Documents/GitHub/ai-study-assistant/history.txt");
}

    public PersistenceManager(String n, String q, String h) {
        notesFilePath = n;
        quizzesFilePath = q;
        historyFilePath = h;
    }

    public String getNotesFilePath() { return notesFilePath; }
    public String getQuizzesFilePath() { return quizzesFilePath; }
    public String getHistoryFilePath() { return historyFilePath; }

    // VALIDATION

    public void validateNotesInput(String text) throws EmptyMaterialException {
        if (text == null || text.trim().length() < MIN_NOTE_CHARS)
            throw new EmptyMaterialException("Study material must contain at least 10 characters.");
    }

    public void validateQuizConfig(String text, int count) throws InvalidQuizConfigException {
        if (text == null || text.trim().isEmpty() || count < 1 || count > MAX_SUPPORTED_QUESTIONS)
            throw new InvalidQuizConfigException("Provide study material and choose 1 to 10 questions.");
    }

    public void validateQuizSubmission(String[] answers, int count) throws IncompleteQuizException {
        if (answers == null || count < 1 || answers.length < count)
            throw new IncompleteQuizException("The quiz is incomplete.");

        for (int i = 0; i < count; i++)
            if (answers[i] == null || answers[i].trim().isEmpty())
                throw new IncompleteQuizException("Answer question " + (i + 1) + " before submitting.");
    }

    // SAVE FILES

    public void saveAllToFiles(StudyStorage s) throws IOException {
        if (s == null) throw new IllegalArgumentException("Storage cannot be null.");
        System.out.println("Saving files to: "
            + new java.io.File(".").getAbsolutePath());
        saveNotes(s);
        saveQuestions(s);
        saveHistory(s);
    }

    private void saveNotes(StudyStorage s) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(notesFilePath))) {
            for (int i = 0; i < s.getNoteCount(); i++)
                w.write(s.getNotes()[i].formatForFile() + "\n");
        }
    }

    private void saveQuestions(StudyStorage s) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(quizzesFilePath))) {
            for (int i = 0; i < s.getQuestionCount(); i++)
                w.write(s.getQuestions()[i].formatForFile() + "\n");
        }
    }

    private void saveHistory(StudyStorage s) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(historyFilePath))) {
            for (int i = 0; i < s.getAttemptCount(); i++)
                w.write(s.getHistory()[i].formatForFile() + "\n");
        }
    }

    // LOAD FILES

    public void loadAllFromFiles(StudyStorage s)
            throws IOException, StorageFullException, InvalidQuizConfigException {
        if (s == null) throw new IllegalArgumentException("Storage cannot be null.");
        loadNotes(s);
        loadQuestions(s);
        loadHistory(s);
        System.out.println("Loaded notes: " + s.getNoteCount());
System.out.println("Loaded questions: " + s.getQuestionCount());
System.out.println("Loaded history: " + s.getAttemptCount());
    }

    private void loadNotes(StudyStorage s) throws IOException, StorageFullException {
        try (BufferedReader r = new BufferedReader(new FileReader(notesFilePath))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = split(line, '|');
                if (f.length != 6) throw new IOException("Invalid note: " + line);

                SummaryNote n = new SummaryNote(f[0], f[1], f[2], f[3]);

                String[] words = splitList(f[4]);
                for (int i = 0; i < words.length; i++) n.addKeyword(words[i]);

                words = splitList(f[5]);
                for (int i = 0; i < words.length; i++) n.addKeyPoint(words[i]);

                s.addNote(n);
            }
        } catch (FileNotFoundException e) {
            // No saved notes yet.
        }
    }

    private void loadQuestions(StudyStorage s)
            throws IOException, InvalidQuizConfigException, StorageFullException {
        Question[] questions = new Question[StudyStorage.MAX_QUESTIONS];
        int count = 0;

        try (BufferedReader r = new BufferedReader(new FileReader(quizzesFilePath))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = split(line, '|');
                if (count == questions.length) throw new IOException("Too many questions.");

                if (f.length == 5 && f[0].equals("MCQ")) {
                    String[] options = splitList(f[2]);
                    questions[count++] = new MultipleChoiceQuestion(
                            f[1], options, options.length, f[3], f[4]);
                } else if (f.length == 4 && f[0].equals("TF")) {
                    questions[count++] = new TrueFalseQuestion(f[1], f[2], f[3]);
                } else {
                    throw new IOException("Invalid question: " + line);
                }
            }
        } catch (FileNotFoundException e) {
            return;
        }

        if (count > 0) s.setQuestions(questions, count);
    }

    private void loadHistory(StudyStorage s) throws IOException, StorageFullException {
        try (BufferedReader r = new BufferedReader(new FileReader(historyFilePath))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = split(line, '|');
                if (f.length != 6) throw new IOException("Invalid history: " + line);

                int total = Integer.parseInt(f[3]);
                QuizAttempt a = new QuizAttempt(f[0], f[1], total);

                String[] answers = splitList(f[5]);
                for (int i = 0; i < answers.length; i++) a.recordAnswer(answers[i]);

                a.setScore(Integer.parseInt(f[2]));
                s.addAttempt(a);
            }
        } catch (FileNotFoundException e) {
            // No saved history yet.
        } catch (NumberFormatException e) {
            throw new IOException("Invalid number in history.", e);
        }
    }

    // STRING HELPERS

    private String[] split(String text, char separator) {
        int count = 1;
        for (int i = 0; i < text.length(); i++)
            if (text.charAt(i) == separator) count++;

        String[] parts = new String[count];
        int start = 0, index = 0;

        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == separator) {
                parts[index++] = text.substring(start, i);
                start = i + 1;
            }
        }

        parts[index] = text.substring(start);
        return parts;
    }

    private String[] splitList(String text) {
        if (text.isEmpty()) return new String[0];

        int count = 1, start = 0;

        for (int i = 0; i < text.length() - 1; i++)
            if (text.substring(i, i + 2).equals(";;")) {
                count++;
                i++;
            }

        String[] parts = new String[count];
        int index = 0;

        for (int i = 0; i < text.length() - 1; i++) {
            if (text.substring(i, i + 2).equals(";;")) {
                parts[index++] = text.substring(start, i);
                start = i + 2;
                i++;
            }
        }

        parts[index] = text.substring(start);
        return parts;
    }
}