// StudyStorage.java
public class StudyStorage {
    public static final int MAX_NOTES = 50;
    public static final int MAX_QUESTIONS = 50;
    public static final int MAX_ATTEMPTS = 100;
    public static final int MAX_LIBRARY_ITEMS = 100;
    public static final int MAX_MIND_MAPS = 50;

    private SummaryNote[] notes;
    private int noteCount;
    private Question[] questions;
    private int questionCount;
    private QuizAttempt[] history;
    private int attemptCount;
    private LibraryItem[] libraryItems;
    private int libraryItemCount;
    private MindMap[] mindMaps;
    private int mindMapCount;

    public StudyStorage() {
        this.notes = new SummaryNote[MAX_NOTES];
        this.noteCount = 0;
        this.questions = new Question[MAX_QUESTIONS];
        this.questionCount = 0;
        this.history = new QuizAttempt[MAX_ATTEMPTS];
        this.attemptCount = 0;
        this.libraryItems = new LibraryItem[MAX_LIBRARY_ITEMS];
        this.libraryItemCount = 0;
        this.mindMaps = new MindMap[MAX_MIND_MAPS];
        this.mindMapCount = 0;
    }

    // Notes management
    public void addNote(SummaryNote note) throws StorageFullException {
        if (note == null) {
            return;
        }
        if (noteCount >= MAX_NOTES) {
            throw new StorageFullException("Notes storage is full (max " + MAX_NOTES + ").");
        }
        notes[noteCount++] = note;
    }

    public boolean removeNote(int index) {
        if (index < 0 || index >= noteCount) {
            return false;
        }
        for (int i = index; i < noteCount - 1; i++) {
            notes[i] = notes[i + 1];
        }
        notes[noteCount - 1] = null;
        noteCount--;
        return true;
    }

    public SummaryNote[] getNotes() {
        return notes;
    }

    public int getNoteCount() {
        return noteCount;
    }

    // Active quiz questions management
    public void setQuestions(Question[] newQuestions, int count)
            throws InvalidQuizConfigException, StorageFullException {
        if (newQuestions == null || count <= 0) {
            throw new InvalidQuizConfigException("Question count must be at least 1.");
        }
        if (count > newQuestions.length) {
            throw new InvalidQuizConfigException("Requested count exceeds provided questions array.");
        }
        if (count > MAX_QUESTIONS) {
            throw new StorageFullException("Exceeds max question capacity (" + MAX_QUESTIONS + ").");
        }
        Question[] validated = new Question[MAX_QUESTIONS];
        for (int i = 0; i < count; i++) {
            if (newQuestions[i] == null) {
                throw new InvalidQuizConfigException("Question at index " + i + " cannot be null.");
            }
            validated[i] = newQuestions[i];
        }
        this.questions = validated;
        this.questionCount = count;
    }

    public Question[] getQuestions() {
        return questions;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    // Quiz history management
    public void addAttempt(QuizAttempt attempt) throws StorageFullException {
        if (attempt == null) {
            return;
        }
        if (attemptCount >= MAX_ATTEMPTS) {
            throw new StorageFullException("Quiz history storage is full (max " + MAX_ATTEMPTS + ").");
        }
        history[attemptCount++] = attempt;
    }

    public QuizAttempt[] getHistory() {
        return history;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    // Study Library management
    public void addLibraryItem(LibraryItem item) throws StorageFullException {
        if (item == null) {
            return;
        }
        if (libraryItemCount >= MAX_LIBRARY_ITEMS) {
            throw new StorageFullException(
                    "Library is full (max " + MAX_LIBRARY_ITEMS + " items).");
        }
        libraryItems[libraryItemCount++] = item;
    }

    public boolean removeLibraryItem(int index) {
        if (index < 0 || index >= libraryItemCount) {
            return false;
        }
        for (int i = index; i < libraryItemCount - 1; i++) {
            libraryItems[i] = libraryItems[i + 1];
        }
        libraryItems[libraryItemCount - 1] = null;
        libraryItemCount--;
        return true;
    }

    public LibraryItem[] getLibraryItems() {
        return libraryItems;
    }

    public int getLibraryItemCount() {
        return libraryItemCount;
    }

    // Mind map management
    public void addMindMap(MindMap map) throws StorageFullException {
        if (map == null) {
            return;
        }
        if (mindMapCount >= MAX_MIND_MAPS) {
            throw new StorageFullException(
                    "Mind map storage is full (max " + MAX_MIND_MAPS + ").");
        }
        mindMaps[mindMapCount++] = map;
    }

    public boolean removeMindMap(int index) {
        if (index < 0 || index >= mindMapCount) {
            return false;
        }
        for (int i = index; i < mindMapCount - 1; i++) {
            mindMaps[i] = mindMaps[i + 1];
        }
        mindMaps[mindMapCount - 1] = null;
        mindMapCount--;
        return true;
    }

    public MindMap[] getMindMaps() {
        return mindMaps;
    }

    public int getMindMapCount() {
        return mindMapCount;
    }

    public void clearAll() {
        this.notes = new SummaryNote[MAX_NOTES];
        this.noteCount = 0;
        this.questions = new Question[MAX_QUESTIONS];
        this.questionCount = 0;
        this.history = new QuizAttempt[MAX_ATTEMPTS];
        this.attemptCount = 0;
        this.libraryItems = new LibraryItem[MAX_LIBRARY_ITEMS];
        this.libraryItemCount = 0;
        this.mindMaps = new MindMap[MAX_MIND_MAPS];
        this.mindMapCount = 0;
    }
}