// StudyAssistantApp.java
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class StudyAssistantApp extends JFrame {
    // --- [MANDATORY COLOR PALETTE CONSTANTS] ---
    public static final Color COLOR_PRIMARY_NAVY = Color.decode("#1E293B");
    public static final Color COLOR_SLATE_GRAY   = Color.decode("#64748B");
    public static final Color COLOR_SKY_ACCENT     = Color.decode("#38BDF8");
    public static final Color COLOR_BG_OFFWHITE  = Color.decode("#F8FAFC");
    public static final Color COLOR_PURE_WHITE   = Color.decode("#FFFFFF");
    public static final Color COLOR_BORDER_GRAY  = Color.decode("#E2E8F0");
    public static final Color COLOR_TINT_FILL    = Color.decode("#F1F5F9");
    public static final Color COLOR_DARK_TEXT    = Color.decode("#0F172A");

    // --- [BACKEND CONNECTIONS] ---
    private final StudyStorage storage;
    private final PersistenceManager persistenceManager;
    private final AIService aiService;

    // --- [GUI NAVIGATION & SCREEN CONTAINERS] ---
    private CardLayout cardLayout;
    private JPanel contentCards;
    private JButton navSummarizeBtn;
    private JButton navQuizBtn;
    private JButton aiModeToggleBtn;

    // --- [SCREEN 1: SUMMARIZE & EXTRACT COMPONENTS] ---
    private JTextField noteTitleField;
    private JTextArea rawNotesArea;
    private JTextArea summaryOutputArea;
    private JTextArea keywordsOutputArea;
    private JTextArea keyPointsOutputArea;

    // --- [SCREEN 2: QUIZ & EXPLAIN COMPONENTS (PLAIN ARRAYS + COUNTERS)] ---
    private JComboBox<Integer> questionCountCombo;
    private JLabel quizQuestionLabel;
    private JRadioButton[] optionButtons;
    private ButtonGroup optionGroup;
    private JTextArea explanationOutputArea;
    private JLabel quizProgressLabel;
    private String[] currentUserAnswers;
    private int currentQuestionIndex;

    public StudyAssistantApp() {
        this.storage = new StudyStorage();
        this.persistenceManager = new PersistenceManager();
        this.aiService = new AIService(false);
        this.currentUserAnswers = new String[StudyStorage.MAX_QUESTIONS];
        this.currentQuestionIndex = 0;

        loadSavedDataOnStartup();
        initWindow();
        initSidebarNavigation();
        initScreens();
        updateAiModeButtonLabel();
        switchScreen("SUMMARIZE");
    }

    private void loadSavedDataOnStartup() {
        try {
            persistenceManager.loadAllFromFiles(storage);
        } catch (IOException | StorageFullException | InvalidQuizConfigException ex) {
            showErrorAlert("Startup Load Warning", ex.getMessage());
        }
    }

    private void initWindow() {
        setTitle("AI Study Assistant — Smart Summarizer & Adaptive Quiz Tutor");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1080, 700);
        setMinimumSize(new Dimension(920, 620));
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_BG_OFFWHITE);
        setLayout(new BorderLayout());
    }

    private void initSidebarNavigation() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(COLOR_PRIMARY_NAVY);
        sidebar.setPreferredSize(new Dimension(220, 700));
        sidebar.setLayout(new GridLayout(8, 1, 10, 12));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));

        JLabel brandLabel = new JLabel("AI Study Assistant");
        brandLabel.setForeground(COLOR_PURE_WHITE);
        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        navSummarizeBtn = createNavButton("Summarize & Extract");
        navQuizBtn = createNavButton("Quiz & Explain");
        aiModeToggleBtn = createNavButton("AI Mode: Live");

        navSummarizeBtn.addActionListener(e -> switchScreen("SUMMARIZE"));
        navQuizBtn.addActionListener(e -> switchScreen("QUIZ"));
        aiModeToggleBtn.addActionListener(e -> toggleAiMode());

        sidebar.add(brandLabel);
        sidebar.add(navSummarizeBtn);
        sidebar.add(navQuizBtn);
        sidebar.add(aiModeToggleBtn);
        add(sidebar, BorderLayout.WEST);
    }

    private void toggleAiMode() {
        boolean nextOffline = !aiService.isOfflineFallbackMode();
        aiService.setOfflineFallbackMode(nextOffline);
        updateAiModeButtonLabel();
    }

    private void updateAiModeButtonLabel() {
        if (aiModeToggleBtn == null) {
            return;
        }
        if (aiService.isOfflineFallbackMode()) {
            aiModeToggleBtn.setText("AI Mode: Offline");
        } else {
            aiModeToggleBtn.setText("AI Mode: Live");
        }
    }

    private JButton createNavButton(String label) {
        JButton btn = new JButton(label);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(COLOR_PRIMARY_NAVY);
        btn.setForeground(COLOR_PURE_WHITE);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        return btn;
    }

    private void switchScreen(String screenName) {
        cardLayout.show(contentCards, screenName);
        if ("SUMMARIZE".equals(screenName)) {
            navSummarizeBtn.setBackground(COLOR_SKY_ACCENT);
            navSummarizeBtn.setForeground(COLOR_DARK_TEXT);
            navQuizBtn.setBackground(COLOR_PRIMARY_NAVY);
            navQuizBtn.setForeground(COLOR_PURE_WHITE);
        } else {
            navQuizBtn.setBackground(COLOR_SKY_ACCENT);
            navQuizBtn.setForeground(COLOR_DARK_TEXT);
            navSummarizeBtn.setBackground(COLOR_PRIMARY_NAVY);
            navSummarizeBtn.setForeground(COLOR_PURE_WHITE);
        }
    }

    private void initScreens() {
        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        contentCards.setBackground(COLOR_BG_OFFWHITE);
        contentCards.add(buildSummarizeScreen(), "SUMMARIZE");
        contentCards.add(buildQuizScreen(), "QUIZ");
        add(contentCards, BorderLayout.CENTER);
    }

    private JPanel buildSummarizeScreen() {
        JPanel screen = new JPanel(new GridLayout(1, 2, 20, 0));
        screen.setBackground(COLOR_BG_OFFWHITE);
        screen.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel inputCard = createCardPanel();
        inputCard.setLayout(new BorderLayout(10, 12));
        noteTitleField = new JTextField("Lecture Note 1");
        noteTitleField.setBorder(BorderFactory.createTitledBorder("Topic / Note Title"));
        rawNotesArea = new JTextArea();
        rawNotesArea.setLineWrap(true);
        rawNotesArea.setWrapStyleWord(true);
        rawNotesArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JButton generateBtn = new JButton("Generate Study Materials");
        generateBtn.setBackground(COLOR_PRIMARY_NAVY);
        generateBtn.setForeground(COLOR_PURE_WHITE);
        generateBtn.setFocusPainted(false);
        generateBtn.addActionListener(e -> handleGenerateSummary());

        inputCard.add(noteTitleField, BorderLayout.NORTH);
        inputCard.add(new JScrollPane(rawNotesArea), BorderLayout.CENTER);
        inputCard.add(generateBtn, BorderLayout.SOUTH);

        JPanel outputCard = createCardPanel();
        outputCard.setLayout(new GridLayout(3, 1, 10, 12));
        summaryOutputArea = createReadOnlyOutputArea("Summary");
        keywordsOutputArea = createReadOnlyOutputArea("Key Keywords");
        keyPointsOutputArea = createReadOnlyOutputArea("Important Concepts");
        outputCard.add(new JScrollPane(summaryOutputArea));
        outputCard.add(new JScrollPane(keywordsOutputArea));
        outputCard.add(new JScrollPane(keyPointsOutputArea));

        screen.add(inputCard);
        screen.add(outputCard);
        return screen;
    }

    private JPanel buildQuizScreen() {
        JPanel screen = new JPanel(new BorderLayout(16, 16));
        screen.setBackground(COLOR_BG_OFFWHITE);
        screen.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel topBar = createCardPanel();
        topBar.setLayout(new BorderLayout(12, 0));
        Integer[] counts = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        questionCountCombo = new JComboBox<>(counts);
        questionCountCombo.setSelectedItem(3);

        JButton generateQuizBtn = new JButton("Generate Quiz From Notes");
        generateQuizBtn.setBackground(COLOR_PRIMARY_NAVY);
        generateQuizBtn.setForeground(COLOR_PURE_WHITE);
        generateQuizBtn.setFocusPainted(false);
        generateQuizBtn.addActionListener(e -> handleGenerateQuiz());

        quizProgressLabel = new JLabel("No quiz loaded yet.");
        quizProgressLabel.setForeground(COLOR_SLATE_GRAY);

        JPanel controls = new JPanel();
        controls.setBackground(COLOR_PURE_WHITE);
        controls.add(new JLabel("Questions:"));
        controls.add(questionCountCombo);
        controls.add(generateQuizBtn);

        topBar.add(quizProgressLabel, BorderLayout.WEST);
        topBar.add(controls, BorderLayout.EAST);

        JPanel questionCard = createCardPanel();
        questionCard.setLayout(new BorderLayout(12, 12));
        quizQuestionLabel = new JLabel("Click 'Generate Quiz From Notes' to start.");
        quizQuestionLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        quizQuestionLabel.setForeground(COLOR_DARK_TEXT);

        JPanel optionsPanel = new JPanel(new GridLayout(4, 1, 8, 8));
        optionsPanel.setBackground(COLOR_PURE_WHITE);
        optionButtons = new JRadioButton[4];
        optionGroup = new ButtonGroup();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            optionButtons[i] = new JRadioButton("Option " + (i + 1));
            optionButtons[i].setBackground(COLOR_TINT_FILL);
            optionButtons[i].setForeground(COLOR_DARK_TEXT);
            optionButtons[i].addActionListener(e -> recordSelectedOption(idx));
            optionGroup.add(optionButtons[i]);
            optionsPanel.add(optionButtons[i]);
        }

        explanationOutputArea = createReadOnlyOutputArea("AI Explanation");
        questionCard.add(quizQuestionLabel, BorderLayout.NORTH);
        questionCard.add(optionsPanel, BorderLayout.CENTER);
        questionCard.add(new JScrollPane(explanationOutputArea), BorderLayout.SOUTH);

        JPanel bottomBar = new JPanel(new GridLayout(1, 4, 12, 0));
        bottomBar.setBackground(COLOR_BG_OFFWHITE);
        JButton prevBtn = new JButton("Previous");
        JButton checkBtn = new JButton("Explain My Answer");
        JButton nextBtn = new JButton("Next Question");
        JButton submitBtn = new JButton("Submit & Save Quiz");
        submitBtn.setBackground(COLOR_PRIMARY_NAVY);
        submitBtn.setForeground(COLOR_PURE_WHITE);

        prevBtn.addActionListener(e -> navigateQuestion(-1));
        checkBtn.addActionListener(e -> handleExplainCurrentAnswer());
        nextBtn.addActionListener(e -> navigateQuestion(1));
        submitBtn.addActionListener(e -> handleSubmitQuiz());

        bottomBar.add(prevBtn);
        bottomBar.add(checkBtn);
        bottomBar.add(nextBtn);
        bottomBar.add(submitBtn);

        screen.add(topBar, BorderLayout.NORTH);
        screen.add(questionCard, BorderLayout.CENTER);
        screen.add(bottomBar, BorderLayout.SOUTH);
        return screen;
    }

    private void handleGenerateSummary() {
        String title = noteTitleField.getText();
        String rawText = rawNotesArea.getText();
        String noteId = "NOTE-" + (storage.getNoteCount() + 1);
        try {
            persistenceManager.validateNotesInput(rawText);
            SummaryNote note;
            try {
                note = aiService.generateSummaryAndKeywords(noteId, title, rawText);
            } catch (AIServiceException aiEx) {
                if (!aiService.isOfflineFallbackMode()) {
                    aiService.setOfflineFallbackMode(true);
                    updateAiModeButtonLabel();
                    note = aiService.generateSummaryAndKeywords(noteId, title, rawText);
                    JOptionPane.showMessageDialog(
                            this,
                            "Live AI unavailable (" + aiEx.getMessage() + "). Switched to Offline mode.",
                            "Fallback Active",
                            JOptionPane.WARNING_MESSAGE
                    );
                } else {
                    throw aiEx;
                }
            }
            storage.addNote(note);
            persistenceManager.saveAllToFiles(storage);
            summaryOutputArea.setText(note.getSummaryText());
            keywordsOutputArea.setText(formatArrayLines(note.getKeywords(), note.getKeywordCount()));
            keyPointsOutputArea.setText(formatArrayLines(note.getKeyPoints(), note.getPointCount()));
        } catch (EmptyMaterialException | StorageFullException | AIServiceException | IOException ex) {
            showErrorAlert("Summarization Error", ex.getMessage());
        }
    }

    private void handleGenerateQuiz() {
        String studyMaterial = rawNotesArea.getText();
        int count = (Integer) questionCountCombo.getSelectedItem();
        try {
            persistenceManager.validateQuizConfig(studyMaterial, count);
            Question[] generated;
            try {
                generated = aiService.generateQuiz(studyMaterial, count);
            } catch (AIServiceException aiEx) {
                if (!aiService.isOfflineFallbackMode()) {
                    aiService.setOfflineFallbackMode(true);
                    updateAiModeButtonLabel();
                    generated = aiService.generateQuiz(studyMaterial, count);
                    JOptionPane.showMessageDialog(
                            this,
                            "Live AI unavailable (" + aiEx.getMessage() + "). Switched to Offline mode.",
                            "Fallback Active",
                            JOptionPane.WARNING_MESSAGE
                    );
                } else {
                    throw aiEx;
                }
            }
            storage.setQuestions(generated, count);
            persistenceManager.saveAllToFiles(storage);
            currentUserAnswers = new String[count];
            currentQuestionIndex = 0;
            renderCurrentQuestion();
        } catch (InvalidQuizConfigException | StorageFullException | AIServiceException | IOException ex) {
            showErrorAlert("Quiz Generation Error", ex.getMessage());
        }
    }

    private void handleExplainCurrentAnswer() {
        if (storage.getQuestionCount() == 0) {
            showErrorAlert("No Quiz Loaded", "Generate a quiz first before checking an answer.");
            return;
        }
        Question q = storage.getQuestions()[currentQuestionIndex];
        String userAns = currentUserAnswers[currentQuestionIndex];
        try {
            boolean isCorrect = q.evaluateResponse(userAns);
            String explanation;
            try {
                explanation = aiService.explainAnswer(q, userAns, isCorrect);
            } catch (AIServiceException aiEx) {
                if (!aiService.isOfflineFallbackMode()) {
                    aiService.setOfflineFallbackMode(true);
                    updateAiModeButtonLabel();
                    explanation = aiService.explainAnswer(q, userAns, isCorrect);
                } else {
                    throw aiEx;
                }
            }
            explanationOutputArea.setText(explanation);
        } catch (AIServiceException ex) {
            showErrorAlert("AI Explanation Error", ex.getMessage());
        }
    }

    private void handleSubmitQuiz() {
        int total = storage.getQuestionCount();
        if (total == 0) {
            showErrorAlert("No Quiz Loaded", "Generate and answer a quiz before submitting.");
            return;
        }
        try {
            persistenceManager.validateQuizSubmission(currentUserAnswers, total);
            QuizAttempt attempt = new QuizAttempt(
                    "ATT-" + (storage.getAttemptCount() + 1),
                    noteTitleField.getText(),
                    total
            );
            int score = 0;
            Question[] questions = storage.getQuestions();
            for (int i = 0; i < total; i++) {
                attempt.recordAnswer(currentUserAnswers[i]);
                if (questions[i].evaluateResponse(currentUserAnswers[i])) {
                    score++;
                }
            }
            attempt.setScore(score);
            storage.addAttempt(attempt);
            persistenceManager.saveAllToFiles(storage);
            JOptionPane.showMessageDialog(
                    this,
                    "Score: " + score + "/" + total + " (" + String.format("%.1f", attempt.getPercentage()) + "%)",
                    "Quiz Submitted & Saved",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IncompleteQuizException | StorageFullException | IOException ex) {
            showErrorAlert("Quiz Submission Error", ex.getMessage());
        }
    }

    private void renderCurrentQuestion() {
        int total = storage.getQuestionCount();
        if (total == 0) {
            return;
        }
        Question q = storage.getQuestions()[currentQuestionIndex];
        quizProgressLabel.setText("Question " + (currentQuestionIndex + 1) + " of " + total);
        quizQuestionLabel.setText(q.getPrompt());
        explanationOutputArea.setText("");
        optionGroup.clearSelection();
        if (q instanceof MultipleChoiceQuestion) {
            MultipleChoiceQuestion mcq = (MultipleChoiceQuestion) q;
            String[] opts = mcq.getOptions();
            int optCount = mcq.getOptionCount();
            for (int i = 0; i < 4; i++) {
                if (i < optCount) {
                    optionButtons[i].setText(opts[i]);
                    optionButtons[i].setVisible(true);
                } else {
                    optionButtons[i].setVisible(false);
                }
            }
        } else if (q instanceof TrueFalseQuestion) {
            optionButtons[0].setText("True");
            optionButtons[0].setVisible(true);
            optionButtons[1].setText("False");
            optionButtons[1].setVisible(true);
            optionButtons[2].setVisible(false);
            optionButtons[3].setVisible(false);
        }
    }

    private void recordSelectedOption(int buttonIndex) {
        if (storage.getQuestionCount() == 0) {
            return;
        }
        currentUserAnswers[currentQuestionIndex] = optionButtons[buttonIndex].getText();
    }

    private void navigateQuestion(int delta) {
        int total = storage.getQuestionCount();
        if (total == 0) {
            return;
        }
        int next = currentQuestionIndex + delta;
        if (next >= 0 && next < total) {
            currentQuestionIndex = next;
            renderCurrentQuestion();
        }
    }

    private String formatArrayLines(String[] items, int count) {
        if (items == null || count <= 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (items[i] != null) {
                sb.append("• ").append(items[i]).append("\n");
            }
        }
        return sb.toString();
    }

    private JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setBackground(COLOR_PURE_WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_GRAY, 1),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));
        return card;
    }

    private JTextArea createReadOnlyOutputArea(String title) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(COLOR_TINT_FILL);
        area.setForeground(COLOR_DARK_TEXT);
        area.setBorder(BorderFactory.createTitledBorder(title));
        return area;
    }

    private void showErrorAlert(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StudyAssistantApp().setVisible(true));
    }
}