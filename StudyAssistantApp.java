import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
public class StudyAssistantApp extends JFrame {
    // --- [DESIGN C: FRIENDLY & EDUCATIONAL PALETTE] ---
    public static final Color COLOR_PRIMARY_NAVY = Color.decode("#22385C");
    public static final Color COLOR_SLATE_GRAY   = Color.decode("#6B7C92");
    public static final Color COLOR_SKY_ACCENT   = Color.decode("#8CC8F0");
    public static final Color COLOR_BG_OFFWHITE  = Color.decode("#F9F4EA");
    public static final Color COLOR_PURE_WHITE   = Color.decode("#FFFFFF");
    public static final Color COLOR_BORDER_GRAY  = Color.decode("#DCE6F0");
    public static final Color COLOR_TINT_FILL    = Color.decode("#F5F9FD");
    public static final Color COLOR_DARK_TEXT    = Color.decode("#2A3B4D");

    // Soft accents used across cards, buttons and selected states.
    private static final Color COLOR_ACCENT_BLUE       = Color.decode("#5B9BD0");
    private static final Color COLOR_ACCENT_BLUE_DARK  = Color.decode("#3F7FAF");
    private static final Color COLOR_PASTEL_BLUE       = Color.decode("#E4F1FB");
    private static final Color COLOR_PASTEL_BLUE_DEEP  = Color.decode("#CBE6F8");
    private static final Color COLOR_BUTTON_BLUE       = Color.decode("#A6D4F2");
    private static final Color COLOR_BUTTON_BLUE_HOVER = Color.decode("#8FC7EC");
    private static final Color COLOR_BUTTON_BLUE_EDGE  = Color.decode("#87BEE3");
    private static final Color COLOR_SOFT_SHADOW       = new Color(31, 53, 82, 16);
    private static final Color COLOR_SCROLL_THUMB      = Color.decode("#C5D6E5");

    private static final int CARD_ARC = 20;
    private static final int CONTROL_ARC = 12;

    private static final String FONT_FAMILY = chooseFontFamily();

    // --- [REVIEW HIGHLIGHT COLORS] ---
    private static final Color COLOR_CORRECT_BG   = Color.decode("#D7F0DF");
    private static final Color COLOR_CORRECT_TEXT = Color.decode("#165C34");
    private static final Color COLOR_WRONG_BG     = Color.decode("#FBDDDD");
    private static final Color COLOR_WRONG_TEXT   = Color.decode("#8C2B2B");
    // --- [BACKEND CONNECTIONS] ---
    private final StudyStorage storage;
    private final PersistenceManager persistenceManager;
    private final AIService aiService;
    // --- [GUI NAVIGATION & SCREEN CONTAINERS] ---
    private CardLayout cardLayout;
    private JPanel contentCards;
    private SideNavButton navSummarizeBtn;
    private SideNavButton navQuizBtn;
    
    private JButton setApiKeyBtn;
    // --- [SCREEN 1: SUMMARIZE & EXTRACT COMPONENTS] ---
    private JTextField noteTitleField;
    private JTextArea rawNotesArea;
    private JTextArea summaryOutputArea;
    private JTextArea keywordsOutputArea;
    private JTextArea keyPointsOutputArea;
    private JButton generateSummaryBtn;
    
    private JTextArea keywordExplanationArea;
private JTextField keywordQuestionField;
private JButton askKeywordBtn;
private String selectedKeyword = "";
    // --- [SCREEN 2: QUIZ & EXPLAIN COMPONENTS (PLAIN ARRAYS + COUNTERS)] ---
    private JComboBox<Integer> questionCountCombo;
    private JButton generateQuizBtn;
    private JButton explainAnswerBtn;
    private JPanel questionCard;
    private JPanel optionsPanel;
    private JLabel quizQuestionLabel;
    private String rawQuestionText = "Click 'Generate Quiz' to start.";
    private JRadioButton[] optionButtons;
    private String[] rawOptionTexts;
    private ButtonGroup optionGroup;
    private JTextArea explanationOutputArea;
    private JLabel quizProgressLabel;
    private JProgressBar quizProgressBar;
    private String[] currentUserAnswers;
    private int currentQuestionIndex;
    private boolean quizSubmitted;
    private boolean aiBusy;
    public StudyAssistantApp() {
        this.storage = new StudyStorage();
        this.persistenceManager = new PersistenceManager();
        this.aiService = new AIService(false);
        this.currentUserAnswers = new String[StudyStorage.MAX_QUESTIONS];
        this.rawOptionTexts = new String[4];
        this.currentQuestionIndex = 0;
        this.quizSubmitted = false;
        this.aiBusy = false;
        loadSavedDataOnStartup();
        initWindow();
        initSidebarNavigation();
        initScreens();
        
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
        setTitle("AI Study Assistant | Smart Study Tutor");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1320, 860);
        setMinimumSize(new Dimension(1060, 720));
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_BG_OFFWHITE);
        setLayout(new BorderLayout());
    }
    private void initSidebarNavigation() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 20));
        sidebar.setBackground(COLOR_PURE_WHITE);
        sidebar.setPreferredSize(new Dimension(210, 700));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, COLOR_BORDER_GRAY),
                BorderFactory.createEmptyBorder(24, 16, 20, 16)));

        // Brand block: a friendly pastel badge plus the product name.
        JPanel brand = new JPanel(new BorderLayout(11, 0));
        brand.setOpaque(false);
        RoundedPanel badge = new RoundedPanel(new BorderLayout(), 14, false);
        badge.setBackground(COLOR_PASTEL_BLUE);
        badge.setPreferredSize(new Dimension(42, 42));
        JLabel badgeGlyph = new JLabel("AI", SwingConstants.CENTER);
        badgeGlyph.setFont(uiFont(Font.BOLD, 14));
        badgeGlyph.setForeground(COLOR_ACCENT_BLUE_DARK);
        badge.add(badgeGlyph, BorderLayout.CENTER);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandLabel = new JLabel("Study Assistant");
        brandLabel.setFont(uiFont(Font.BOLD, 15));
        brandLabel.setForeground(COLOR_PRIMARY_NAVY);
        JLabel brandSubtitle = new JLabel("AI LEARNING TUTOR");
        brandSubtitle.setFont(uiFont(Font.BOLD, 10));
        brandSubtitle.setForeground(COLOR_SLATE_GRAY);
        brandText.add(brandLabel);
        brandText.add(Box.createVerticalStrut(3));
        brandText.add(brandSubtitle);

        brand.add(badge, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        JLabel navCaption = new JLabel("WORKSPACE");
        navCaption.setFont(uiFont(Font.BOLD, 11));
        navCaption.setForeground(COLOR_SLATE_GRAY);
        navCaption.setBorder(BorderFactory.createEmptyBorder(0, 6, 9, 0));
        navCaption.setAlignmentX(Component.LEFT_ALIGNMENT);

        navSummarizeBtn = createNavButton("Summarize & Extract");
        navQuizBtn = createNavButton("Quiz & Explain");
        navSummarizeBtn.addActionListener(e -> switchScreen("SUMMARIZE"));
        navQuizBtn.addActionListener(e -> switchScreen("QUIZ"));

        navigation.add(navCaption);
        navigation.add(navSummarizeBtn);
        navigation.add(Box.createVerticalStrut(6));
        navigation.add(navQuizBtn);

        JPanel utility = new JPanel();
        utility.setOpaque(false);
        utility.setLayout(new BoxLayout(utility, BoxLayout.Y_AXIS));
        JLabel settingsCaption = new JLabel("SETTINGS");
        settingsCaption.setFont(uiFont(Font.BOLD, 11));
        settingsCaption.setForeground(COLOR_SLATE_GRAY);
        settingsCaption.setBorder(BorderFactory.createEmptyBorder(0, 6, 9, 0));
        settingsCaption.setAlignmentX(Component.LEFT_ALIGNMENT);

        setApiKeyBtn = new RoundedButton("Set API Key", COLOR_PURE_WHITE,
                COLOR_TINT_FILL, COLOR_PRIMARY_NAVY, COLOR_BORDER_GRAY, CONTROL_ARC);
        setApiKeyBtn.setFont(uiFont(Font.BOLD, 13));
        setApiKeyBtn.setHorizontalAlignment(SwingConstants.LEFT);
        setApiKeyBtn.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        setApiKeyBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        setApiKeyBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        setApiKeyBtn.addActionListener(e -> promptAndSaveApiKey());

        JLabel savedHint = new JLabel("Saved locally on this device");
        savedHint.setFont(uiFont(Font.PLAIN, 11));
        savedHint.setForeground(COLOR_SLATE_GRAY);
        savedHint.setBorder(BorderFactory.createEmptyBorder(7, 6, 0, 0));
        savedHint.setAlignmentX(Component.LEFT_ALIGNMENT);

        utility.add(settingsCaption);
        utility.add(setApiKeyBtn);
        utility.add(savedHint);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navigation, BorderLayout.CENTER);
        sidebar.add(utility, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.WEST);
    }
    private void setAiBusyState(boolean busy, String statusHint) {
        this.aiBusy = busy;
        if (generateSummaryBtn != null) {
            generateSummaryBtn.setEnabled(!busy);
            generateSummaryBtn.setText(busy ? "Generating..." : "Generate Notes");
        }
        if (generateQuizBtn != null) {
            generateQuizBtn.setEnabled(!busy);
            generateQuizBtn.setText(busy ? "Generating..." : "Generate Quiz");
        }
        if (explainAnswerBtn != null) {
            explainAnswerBtn.setEnabled(!busy);
        }
        if (busy && statusHint != null && quizProgressLabel != null) {
            quizProgressLabel.setText(statusHint);
        }
    }
    private void promptAndSaveApiKey() {
        Path configPath = AIHelper.resolveConfigPath();
        String existingKey = "";
        if (Files.exists(configPath)) {
            try {
                existingKey = new String(Files.readAllBytes(configPath), StandardCharsets.UTF_8).trim();
            } catch (IOException ignored) {
                existingKey = "";
            }
        }
        JPasswordField keyField = new JPasswordField(existingKey, 32);
        keyField.setEchoChar('*');
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("Enter your Gemini API key (saved locally to config.txt):"), BorderLayout.NORTH);
        panel.add(keyField, BorderLayout.CENTER);
        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Configure Gemini API Key",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result == JOptionPane.OK_OPTION) {
            String enteredKey = new String(keyField.getPassword()).trim();
            if (enteredKey.isEmpty()) {
                showErrorAlert("Invalid API Key", "API key cannot be empty.");
                return;
            }
            try {
                if (configPath.getParent() != null) {
                    Files.createDirectories(configPath.getParent());
                }
                Files.write(configPath, enteredKey.getBytes(StandardCharsets.UTF_8));
                
                JOptionPane.showMessageDialog(
                        this,
                        "API key saved to:\n" + configPath.toAbsolutePath()
+ "\nAI features will use it automatically.",
                        "API Key Saved",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException ex) {
                showErrorAlert("Save Error", "Failed to save API key: " + ex.getMessage());
            }
        }
    }
    
    
    private SideNavButton createNavButton(String label) {
        SideNavButton btn = new SideNavButton(label);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setPreferredSize(new Dimension(178, 46));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btn.setMinimumSize(new Dimension(120, 46));
        return btn;
    }
    private void switchScreen(String screenName) {
        cardLayout.show(contentCards, screenName);
        boolean summarize = "SUMMARIZE".equals(screenName);
        navSummarizeBtn.setActive(summarize);
        navQuizBtn.setActive(!summarize);
        if (!summarize) refreshQuizTextWrapping();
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
        JPanel screen = new JPanel(new BorderLayout(0, 22));
        screen.setBackground(COLOR_BG_OFFWHITE);
        screen.setBorder(BorderFactory.createEmptyBorder(30, 34, 30, 34));
        screen.add(buildScreenHeader(
                "Summarize & Extract",
                "Turn lecture notes into clear summaries, key terms and explanations you can study from."),
                BorderLayout.NORTH);

        // ---------- Left: study material input ----------
        RoundedPanel inputCard = createCardPanel();
        inputCard.setLayout(new BorderLayout(0, 18));
        inputCard.setPreferredSize(new Dimension(470, 500));

        JPanel inputHeader = new JPanel(new BorderLayout(0, 4));
        inputHeader.setOpaque(false);
        JLabel inputHeading = sectionTitle("Study Material");
        JLabel inputHint = new JLabel("Paste your notes or drag a file into the box below.");
        inputHint.setFont(uiFont(Font.PLAIN, 13));
        inputHint.setForeground(COLOR_SLATE_GRAY);
        inputHeader.add(inputHeading, BorderLayout.NORTH);
        inputHeader.add(inputHint, BorderLayout.CENTER);

        noteTitleField = new JTextField("Lecture Note 1");
        noteTitleField.setFont(uiFont(Font.PLAIN, 15));
        noteTitleField.setForeground(COLOR_DARK_TEXT);
        noteTitleField.setCaretColor(COLOR_ACCENT_BLUE_DARK);
        noteTitleField.setBackground(COLOR_PURE_WHITE);
        noteTitleField.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        noteTitleField.setToolTipText("Give this set of notes a short title");
        JPanel titleFieldWrapper = new JPanel(new BorderLayout());
        titleFieldWrapper.setOpaque(false);
        titleFieldWrapper.setBorder(new RoundedLineBorder(COLOR_BORDER_GRAY, 1, CONTROL_ARC));
        titleFieldWrapper.add(noteTitleField, BorderLayout.CENTER);

        JPanel titleBlock = new JPanel(new BorderLayout(0, 7));
        titleBlock.setOpaque(false);
        titleBlock.add(fieldCaption("TOPIC / NOTE TITLE"), BorderLayout.NORTH);
        titleBlock.add(titleFieldWrapper, BorderLayout.CENTER);

        rawNotesArea = new JTextArea();
        rawNotesArea.setFont(uiFont(Font.PLAIN, 15));
        rawNotesArea.setForeground(COLOR_DARK_TEXT);
        rawNotesArea.setBackground(COLOR_PURE_WHITE);
        rawNotesArea.setCaretColor(COLOR_ACCENT_BLUE_DARK);
        rawNotesArea.setSelectionColor(COLOR_PASTEL_BLUE_DEEP);
        rawNotesArea.setSelectedTextColor(COLOR_PRIMARY_NAVY);
        rawNotesArea.setLineWrap(true);
        rawNotesArea.setWrapStyleWord(true);
        rawNotesArea.setBorder(BorderFactory.createEmptyBorder(14, 15, 14, 15));
        rawNotesArea.setToolTipText("Paste notes here, or drag and drop a .txt, .md, .docx, .pptx or .pdf file");
        JScrollPane notesScrollPane = new JScrollPane(rawNotesArea);
        notesScrollPane.setBorder(new RoundedLineBorder(COLOR_BORDER_GRAY, 1, 16));
        notesScrollPane.getViewport().setBackground(COLOR_PURE_WHITE);
        notesScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        notesScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(notesScrollPane);
        setupFileDragAndDrop(rawNotesArea, notesScrollPane);

        JPanel notesHeader = new JPanel(new BorderLayout());
        notesHeader.setOpaque(false);
        notesHeader.add(fieldCaption("YOUR NOTES"), BorderLayout.WEST);
        JLabel dropHint = new JLabel("Drop .txt   .md   .docx   .pptx   .pdf");
        dropHint.setFont(uiFont(Font.PLAIN, 12));
        dropHint.setForeground(COLOR_SLATE_GRAY);
        notesHeader.add(dropHint, BorderLayout.EAST);

        JPanel notesBlock = new JPanel(new BorderLayout(0, 8));
        notesBlock.setOpaque(false);
        notesBlock.add(notesHeader, BorderLayout.NORTH);
        notesBlock.add(notesScrollPane, BorderLayout.CENTER);

        JPanel fieldStack = new JPanel(new BorderLayout(0, 18));
        fieldStack.setOpaque(false);
        fieldStack.add(titleBlock, BorderLayout.NORTH);
        fieldStack.add(notesBlock, BorderLayout.CENTER);

        JButton importFileBtn = new RoundedButton("Import File", COLOR_PURE_WHITE,
                COLOR_TINT_FILL, COLOR_PRIMARY_NAVY, COLOR_BORDER_GRAY, CONTROL_ARC);
        importFileBtn.addActionListener(e -> handleImportNotesFile());
        generateSummaryBtn = new RoundedButton("Generate Notes", COLOR_BUTTON_BLUE,
                COLOR_BUTTON_BLUE_HOVER, COLOR_PRIMARY_NAVY, COLOR_BUTTON_BLUE_EDGE, CONTROL_ARC);
        generateSummaryBtn.addActionListener(e -> handleGenerateSummary());
        JPanel actions = new JPanel(new GridLayout(1, 2, 14, 0));
        actions.setOpaque(false);
        actions.add(importFileBtn);
        actions.add(generateSummaryBtn);

        inputCard.add(inputHeader, BorderLayout.NORTH);
        inputCard.add(fieldStack, BorderLayout.CENTER);
        inputCard.add(actions, BorderLayout.SOUTH);

        // ---------- Right: AI study output ----------
        summaryOutputArea = createReadOnlyOutputArea("Summary");
        keywordsOutputArea = createReadOnlyOutputArea("Key Keywords");
        keywordsOutputArea.setToolTipText("Click a keyword to see an explanation");
        keywordsOutputArea.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        keywordExplanationArea = createReadOnlyOutputArea("Keyword Explanation");
        keywordQuestionField = new JTextField();
        keywordQuestionField.setFont(uiFont(Font.PLAIN, 14));
        keywordQuestionField.setForeground(COLOR_DARK_TEXT);
        keywordQuestionField.setCaretColor(COLOR_ACCENT_BLUE_DARK);
        keywordQuestionField.setToolTipText("Ask a question about the selected keyword...");

        askKeywordBtn = new RoundedButton("Ask AI", COLOR_BUTTON_BLUE,
                COLOR_BUTTON_BLUE_HOVER, COLOR_PRIMARY_NAVY, COLOR_BUTTON_BLUE_EDGE, CONTROL_ARC);
        askKeywordBtn.addActionListener(e -> handleAskKeywordFollowUp());

        keywordsOutputArea.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                try {
                    int offset = keywordsOutputArea.viewToModel2D(e.getPoint());
                    int line = keywordsOutputArea.getLineOfOffset(offset);
                    int start = keywordsOutputArea.getLineStartOffset(line);
                    int end = keywordsOutputArea.getLineEndOffset(line);

                    String keyword = keywordsOutputArea
                            .getText(start, end - start)
                            .replace("\u2022", "")
                            .trim();

                    if (!keyword.isEmpty()) {
                        selectedKeyword = keyword;
                        handleExplainKeyword();
                    }

                } catch (javax.swing.text.BadLocationException ex) {
                    showErrorAlert("Keyword Error",
                            "Could not read the selected keyword.");
                }
            }
        });

        keyPointsOutputArea = createReadOnlyOutputArea("Important Concepts");

        VerticalStackPanel outputColumn = new VerticalStackPanel();
        outputColumn.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        addToStack(outputColumn, createOutputCard(
                "Summary", "A clear overview of your notes", summaryOutputArea, 300), 16);
        addToStack(outputColumn, createOutputCard(
                "Key Keywords", "Click a keyword to learn more", keywordsOutputArea, 215), 16);
        addToStack(outputColumn, buildKeywordTutorCard(), 16);
        addToStack(outputColumn, createOutputCard(
                "Important Concepts", "Core ideas worth remembering", keyPointsOutputArea, 215), 0);

        JScrollPane outputScroll = new JScrollPane(outputColumn);
        outputScroll.setBorder(null);
        outputScroll.setOpaque(false);
        outputScroll.getViewport().setBackground(COLOR_BG_OFFWHITE);
        outputScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        outputScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(outputScroll);
        outputScroll.setPreferredSize(new Dimension(540, 500));

        JSplitPane workspace = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputCard, outputScroll);
        workspace.setResizeWeight(0.47);
        workspace.setDividerSize(20);
        workspace.setBorder(null);
        workspace.setBackground(COLOR_BG_OFFWHITE);
        workspace.setOpaque(false);
        workspace.setContinuousLayout(true);
        workspace.addComponentListener(new ComponentAdapter() {
            private boolean dividerPlaced = false;

            @Override
            public void componentResized(ComponentEvent e) {
                if (!dividerPlaced && workspace.getWidth() > 240) {
                    workspace.setDividerLocation(0.46);
                    dividerPlaced = true;
                }
            }
        });

        screen.add(workspace, BorderLayout.CENTER);
        return screen;
    }

    private JPanel buildKeywordTutorCard() {
        RoundedPanel card = createCardPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(400, 340));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
        card.setMinimumSize(new Dimension(260, 300));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(sectionTitle("Keyword Tutor"), BorderLayout.NORTH);
        JLabel subtitle = new JLabel("Click a keyword, then ask a follow-up.");
        subtitle.setFont(uiFont(Font.PLAIN, 13));
        subtitle.setForeground(COLOR_SLATE_GRAY);
        header.add(subtitle, BorderLayout.CENTER);

        JScrollPane explanationScroll = new JScrollPane(keywordExplanationArea);
        explanationScroll.setBorder(new RoundedLineBorder(COLOR_BORDER_GRAY, 1, 14));
        explanationScroll.getViewport().setBackground(COLOR_TINT_FILL);
        explanationScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        explanationScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(explanationScroll);

        JPanel questionRow = new JPanel(new BorderLayout(10, 0));
        questionRow.setOpaque(false);
        JPanel fieldWrapper = new JPanel(new BorderLayout());
        fieldWrapper.setOpaque(false);
        fieldWrapper.setBorder(new RoundedLineBorder(COLOR_BORDER_GRAY, 1, CONTROL_ARC));
        keywordQuestionField.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        keywordQuestionField.setBackground(COLOR_PURE_WHITE);
        fieldWrapper.add(keywordQuestionField, BorderLayout.CENTER);
        questionRow.add(fieldWrapper, BorderLayout.CENTER);
        questionRow.add(askKeywordBtn, BorderLayout.EAST);

        card.add(header, BorderLayout.NORTH);
        card.add(explanationScroll, BorderLayout.CENTER);
        card.add(questionRow, BorderLayout.SOUTH);
        return card;
    }
    private void addToStack(JPanel stack, JComponent component, int gapAfter) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(component);
        if (gapAfter > 0) {
            stack.add(Box.createVerticalStrut(gapAfter));
        }
    }
    private void setupFileDragAndDrop(JTextArea targetArea, JScrollPane scrollPane) {
        final Border defaultBorder = scrollPane.getBorder();
        final Border activeDropBorder = new RoundedLineBorder(COLOR_ACCENT_BLUE, 2, 16);
        new DropTarget(targetArea, DnDConstants.ACTION_COPY, new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetDragEvent dtde) {
                if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    dtde.acceptDrag(DnDConstants.ACTION_COPY);
                    scrollPane.setBorder(activeDropBorder);
                    targetArea.setBackground(COLOR_PASTEL_BLUE);
                } else {
                    dtde.rejectDrag();
                }
            }
            @Override
            public void dragExit(DropTargetEvent dte) {
                scrollPane.setBorder(defaultBorder);
                targetArea.setBackground(COLOR_PURE_WHITE);
            }
            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent dtde) {
                scrollPane.setBorder(defaultBorder);
                targetArea.setBackground(COLOR_PURE_WHITE);
                try {
                    if (!dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        dtde.rejectDrop();
                        return;
                    }
                    dtde.acceptDrop(DnDConstants.ACTION_COPY);
                    List<File> droppedFiles = (List<File>) dtde.getTransferable()
                            .getTransferData(DataFlavor.javaFileListFlavor);
                    if (droppedFiles == null || droppedFiles.isEmpty()) {
                        dtde.dropComplete(false);
                        return;
                    }
                    File firstFile = droppedFiles.get(0);
                    dtde.dropComplete(true);
                    SwingUtilities.invokeLater(() -> importNotesFromFile(firstFile));
                } catch (Exception ex) {
                    dtde.dropComplete(false);
                    showErrorAlert("Drag & Drop Error", "Could not read dropped file: " + ex.getMessage());
                }
            }
        }, true);
    }
    private void handleImportNotesFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Lecture or Slide Notes File");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Notes & Presentations (*.txt, *.md, *.csv, *.log, *.docx, *.ppt, *.pptx, *.pdf)",
                "txt", "md", "csv", "log", "docx", "ppt", "pptx", "pdf"
        ));
        int choice = chooser.showOpenDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) {
            return;
        }
        importNotesFromFile(chooser.getSelectedFile());
    }
    private void importNotesFromFile(File selected) {
        if (selected == null || !selected.exists() || selected.isDirectory()) {
            showErrorAlert("File Error", "Please select or drop a valid file (not a folder).");
            return;
        }
        String lowerName = selected.getName().toLowerCase();
        if (!(lowerName.endsWith(".txt") || lowerName.endsWith(".md") || lowerName.endsWith(".csv")
                || lowerName.endsWith(".log") || lowerName.endsWith(".docx") || lowerName.endsWith(".ppt")
                || lowerName.endsWith(".pptx") || lowerName.endsWith(".pdf"))) {
            showErrorAlert(
                    "Unsupported File Type",
                    "Supported formats: .txt, .md, .csv, .log, .docx, .ppt, .pptx, and .pdf"
            );
            return;
        }
        try {
            String extracted = extractTextFromFile(selected);
            if (extracted == null || extracted.trim().isEmpty()) {
                showErrorAlert(
                        "Empty or Unreadable File",
                        "No readable text could be extracted from '" + selected.getName()
                        + "'. If your slides only contain images, paste the text directly."
                );
                return;
            }
            if ((lowerName.endsWith(".pdf") || lowerName.endsWith(".ppt")) && !hasReadableWords(extracted)) {
                showErrorAlert(
                        "Unreadable File Content",
                        "Extracted text from '" + selected.getName()
                        + "' looks garbled or image-based. Copy and paste your lecture text directly instead."
                );
                return;
            }
            boolean appendMode = false;
            if (!rawNotesArea.getText().trim().isEmpty()) {
                JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
                modePanel.add(new JLabel("Notes box already has text. Replace or append?"));
                int option = JOptionPane.showOptionDialog(
                        this,
                        modePanel,
                        "Import Notes",
                        JOptionPane.YES_NO_CANCEL_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        new String[]{"Replace", "Append", "Cancel"},
                        "Replace"
                );
                if (option == 1) {
                    appendMode = true;
                } else if (option == 2 || option == JOptionPane.CLOSED_OPTION) {
                    return;
                }
            }
            String cleanedText = extracted.trim();
            if (appendMode) {
                rawNotesArea.append("\n\n--- Imported: " + selected.getName() + " ---\n" + cleanedText);
            } else {
                rawNotesArea.setText(cleanedText);
                String baseName = stripExtension(selected.getName());
                if (!baseName.isEmpty()) {
                    noteTitleField.setText(baseName);
                }
            }
            rawNotesArea.setCaretPosition(0);
        } catch (IOException ex) {
            showErrorAlert("Import Error", "Failed to read '" + selected.getName() + "': " + ex.getMessage());
        }
    }
    private String extractTextFromFile(File file) throws IOException {
        String lower = file.getName().toLowerCase();
        if (lower.endsWith(".docx")) {
            return extractDocxText(file);
        }
        if (lower.endsWith(".pptx")) {
            return extractPptxText(file);
        }
        if (lower.endsWith(".ppt")) {
            return extractPptBinaryText(file);
        }
        if (lower.endsWith(".pdf")) {
            return extractPdfText(file);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }
    private String extractDocxText(File file) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(file))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    String xml = readZipEntryAsUtf8(zis);
                    sb.append(stripXmlTags(xml, "</w:p>"));
                    break;
                }
            }
        }
        return sb.toString();
    }
    private String extractPptxText(File file) throws IOException {
        String[] names = new String[256];
        String[] texts = new String[256];
        int slideCount = 0;
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(file))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null && slideCount < 256) {
                String name = entry.getName();
                if (name.startsWith("ppt/slides/slide") && name.endsWith(".xml")) {
                    String xml = readZipEntryAsUtf8(zis);
                    String slideText = stripXmlTags(xml, "</a:p>").trim();
                    if (!slideText.isEmpty()) {
                        names[slideCount] = name;
                        texts[slideCount] = slideText;
                        slideCount++;
                    }
                }
            }
        }
        for (int i = 0; i < slideCount - 1; i++) {
            int minIdx = i;
            int minNum = extractSlideNumber(names[i]);
            for (int j = i + 1; j < slideCount; j++) {
                int candNum = extractSlideNumber(names[j]);
                if (candNum < minNum) {
                    minNum = candNum;
                    minIdx = j;
                }
            }
            if (minIdx != i) {
                String tmpName = names[i];
                String tmpText = texts[i];
                names[i] = names[minIdx];
                texts[i] = texts[minIdx];
                names[minIdx] = tmpName;
                texts[minIdx] = tmpText;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < slideCount; i++) {
            int slideNum = extractSlideNumber(names[i]);
            sb.append("--- Slide ").append(slideNum > 0 ? slideNum : (i + 1)).append(" ---\n");
            sb.append(texts[i]).append("\n\n");
        }
        return sb.toString();
    }
    private String extractPptBinaryText(File file) throws IOException {
        byte[] data = Files.readAllBytes(file.toPath());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i <= data.length - 8; i++) {
            int recType = ((data[i + 3] & 0xFF) << 8) | (data[i + 2] & 0xFF);
            long recLen = ((long) (data[i + 7] & 0xFF) << 24)
                        | ((long) (data[i + 6] & 0xFF) << 16)
                        | ((long) (data[i + 5] & 0xFF) << 8)
                        | ((long) (data[i + 4] & 0xFF));
            if (recLen <= 0 || recLen > 200_000 || i + 8 + recLen > data.length) {
                continue;
            }
            if (recType == 0x0FA0 && recLen % 2 == 0) {
                String text = new String(data, i + 8, (int) recLen, StandardCharsets.UTF_16LE)
                        .replace('\r', '\n')
                        .replaceAll("[^\\x20-\\x7E\\n\\t]", " ")
                        .trim();
                if (text.length() >= 3 && hasReadableWords(text)) {
                    sb.append(text).append("\n\n");
                    i += 7 + (int) recLen;
                }
            } else if (recType == 0x0FA8) {
                String text = new String(data, i + 8, (int) recLen, StandardCharsets.ISO_8859_1)
                        .replace('\r', '\n')
                        .replaceAll("[^\\x20-\\x7E\\n\\t]", " ")
                        .trim();
                if (text.length() >= 3 && hasReadableWords(text)) {
                    sb.append(text).append("\n\n");
                    i += 7 + (int) recLen;
                }
            }
        }
        return sb.toString()
                .replaceAll("[ \\t]{2,}", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }
    private int extractSlideNumber(String entryName) {
        String digits = entryName.replaceAll("\\D+", "");
        if (digits.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    private String readZipEntryAsUtf8(ZipInputStream zis) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int read;
        while ((read = zis.read(buf)) != -1) {
            baos.write(buf, 0, read);
        }
        return baos.toString(StandardCharsets.UTF_8.name());
    }
    private String stripXmlTags(String xml, String paragraphCloseTag) {
        return xml
                .replaceAll(paragraphCloseTag, "\n")
                .replaceAll("<[^>]+>", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replaceAll("[ \\t]+", " ")
                .replaceAll(" ?\\n ?", "\n")
                .replaceAll("\\n{3,}", "\n\n");
    }
    private String extractPdfText(File file) throws IOException {
        try {
            return PdfTextExtractor.extractText(file);
        } catch (EmptyMaterialException ex) {
            throw new IOException(ex.getMessage(), ex);
        }
    }
        private boolean hasReadableWords(String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        int letters = 0;
        int nonSpace = 0;
        int bad = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                continue;
            }
            nonSpace++;
            if (Character.isLetter(c)) {
                letters++;
            } else if (Character.isISOControl(c) || c == '\uFFFD' || (c >= '\uE000' && c <= '\uF8FF')) {
                bad++;
            }
        }
        return letters >= 3
                && ((double) letters / nonSpace) >= 0.30
                && ((double) bad / nonSpace) <= 0.10;
    }
    private String stripExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        return (dot > 0) ? fileName.substring(0, dot).trim() : fileName.trim();
    }
    private JPanel buildQuizScreen() {
        JPanel screen = new JPanel(new BorderLayout(0, 20));
        screen.setBackground(COLOR_BG_OFFWHITE);
        screen.setBorder(BorderFactory.createEmptyBorder(30, 34, 26, 34));
        screen.add(buildScreenHeader(
                "Quiz & Explain",
                "Test your understanding, then let AI walk you through every answer."),
                BorderLayout.NORTH);

        // ---------- Quiz controls + progress ----------
        RoundedPanel topBar = createCardPanel();
        topBar.setLayout(new BorderLayout(18, 0));
        topBar.setPreferredSize(new Dimension(400, 104));
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        topBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel progressInfo = new JPanel(new BorderLayout(0, 10));
        progressInfo.setOpaque(false);
        quizProgressLabel = new JLabel("No quiz loaded yet.");
        quizProgressLabel.setFont(uiFont(Font.BOLD, 16));
        quizProgressLabel.setForeground(COLOR_PRIMARY_NAVY);
        JLabel progressHint = new JLabel("Choose how many questions, then generate a quiz from your notes.");
        progressHint.setFont(uiFont(Font.PLAIN, 12));
        progressHint.setForeground(COLOR_SLATE_GRAY);
        JPanel progressText = new JPanel(new BorderLayout(0, 2));
        progressText.setOpaque(false);
        progressText.add(quizProgressLabel, BorderLayout.NORTH);
        progressText.add(progressHint, BorderLayout.CENTER);
        quizProgressBar = new JProgressBar(0, 100);
        quizProgressBar.setValue(0);
        quizProgressBar.setStringPainted(false);
        quizProgressBar.setForeground(COLOR_ACCENT_BLUE);
        quizProgressBar.setBackground(COLOR_PASTEL_BLUE);
        quizProgressBar.setBorderPainted(false);
        quizProgressBar.setPreferredSize(new Dimension(100, 10));
        progressInfo.add(progressText, BorderLayout.NORTH);
        progressInfo.add(quizProgressBar, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        controls.setOpaque(false);
        Integer[] counts = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        questionCountCombo = new JComboBox<>(counts);
        questionCountCombo.setSelectedItem(3);
        questionCountCombo.setFont(uiFont(Font.PLAIN, 14));
        questionCountCombo.setForeground(COLOR_DARK_TEXT);
        questionCountCombo.setBackground(COLOR_PURE_WHITE);
        questionCountCombo.setPreferredSize(new Dimension(80, 42));
        questionCountCombo.setBorder(new RoundedLineBorder(COLOR_BORDER_GRAY, 1, 10));
        questionCountCombo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton button = new JButton();
                button.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 8));
                button.setContentAreaFilled(false);
                button.setOpaque(false);
                button.setFocusable(false);
                button.setIcon(new ChevronIcon());
                return button;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(COLOR_PURE_WHITE);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
        });
        generateQuizBtn = new RoundedButton("Generate Quiz", COLOR_BUTTON_BLUE,
                COLOR_BUTTON_BLUE_HOVER, COLOR_PRIMARY_NAVY, COLOR_BUTTON_BLUE_EDGE, CONTROL_ARC);
        generateQuizBtn.addActionListener(e -> handleGenerateQuiz());
        JLabel countLabel = new JLabel("Questions");
        countLabel.setFont(uiFont(Font.BOLD, 13));
        countLabel.setForeground(COLOR_SLATE_GRAY);
        controls.add(countLabel);
        controls.add(questionCountCombo);
        controls.add(generateQuizBtn);
        topBar.add(progressInfo, BorderLayout.CENTER);
        topBar.add(controls, BorderLayout.EAST);

        // ---------- Question card ----------
        questionCard = createWideCardPanel();
        questionCard.setLayout(new BorderLayout(0, 22));
        questionCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel questionHeader = new JPanel();
        questionHeader.setOpaque(false);
        questionHeader.setLayout(new BoxLayout(questionHeader, BoxLayout.Y_AXIS));
        JPanel questionPill = createPill("PRACTICE QUESTION", COLOR_PASTEL_BLUE, COLOR_ACCENT_BLUE_DARK);
        questionPill.setAlignmentX(Component.LEFT_ALIGNMENT);
        quizQuestionLabel = new JLabel();
        quizQuestionLabel.setFont(uiFont(Font.BOLD, 21));
        quizQuestionLabel.setForeground(COLOR_PRIMARY_NAVY);
        quizQuestionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        setWrappedLabelText(quizQuestionLabel, rawQuestionText, 760);
        questionHeader.add(questionPill);
        questionHeader.add(Box.createVerticalStrut(12));
        questionHeader.add(quizQuestionLabel);

        optionsPanel = new JPanel(new GridLayout(0, 1, 0, 12));
        optionsPanel.setOpaque(false);
        optionButtons = new JRadioButton[4];
        optionGroup = new ButtonGroup();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            rawOptionTexts[i] = "Option " + (i + 1);
            OptionButton optionButton = new OptionButton();
            optionButton.setBackground(COLOR_TINT_FILL);
            optionButton.setForeground(COLOR_DARK_TEXT);
            setWrappedOptionText(optionButton, rawOptionTexts[i], 760);
            optionButton.addActionListener(e -> recordSelectedOption(idx));
            optionButtons[i] = optionButton;
            optionGroup.add(optionButton);
            optionsPanel.add(optionButton);
        }

        questionCard.add(questionHeader, BorderLayout.NORTH);
        questionCard.add(optionsPanel, BorderLayout.CENTER);
        questionCard.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { refreshQuizTextWrapping(); }
        });

        // ---------- AI explanation card ----------
        explanationOutputArea = createReadOnlyOutputArea("AI Explanation");
        explanationOutputArea.setRows(4);

        RoundedPanel explanationCard = createCardPanel();
        explanationCard.setLayout(new BorderLayout(0, 12));
        explanationCard.setPreferredSize(new Dimension(400, 300));
        explanationCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        explanationCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel explanationHeader = new JPanel(new BorderLayout(0, 4));
        explanationHeader.setOpaque(false);
        explanationHeader.add(sectionTitle("AI Explanation"), BorderLayout.NORTH);
        JLabel explanationHint = new JLabel("Pick an answer above, then ask AI to explain the reasoning.");
        explanationHint.setFont(uiFont(Font.PLAIN, 13));
        explanationHint.setForeground(COLOR_SLATE_GRAY);
        explanationHeader.add(explanationHint, BorderLayout.CENTER);

        JScrollPane explanationScroll = new JScrollPane(explanationOutputArea);
        explanationScroll.setBorder(new RoundedLineBorder(COLOR_BORDER_GRAY, 1, 14));
        explanationScroll.getViewport().setBackground(COLOR_TINT_FILL);
        explanationScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        explanationScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(explanationScroll);
        explanationCard.add(explanationHeader, BorderLayout.NORTH);
        explanationCard.add(explanationScroll, BorderLayout.CENTER);

        // ---------- Scrollable quiz workspace ----------
        VerticalStackPanel quizStack = new VerticalStackPanel();
        quizStack.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        addToStack(quizStack, topBar, 18);
        addToStack(quizStack, questionCard, 18);
        addToStack(quizStack, explanationCard, 0);

        JScrollPane workScroll = new JScrollPane(quizStack);
        workScroll.setBorder(null);
        workScroll.setOpaque(false);
        workScroll.getViewport().setBackground(COLOR_BG_OFFWHITE);
        workScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        workScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(workScroll);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(workScroll, BorderLayout.CENTER);

        // ---------- Footer actions ----------
        RoundedPanel footer = createCardPanel();
        footer.setLayout(new BorderLayout(16, 0));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_GRAY, 1),
                BorderFactory.createEmptyBorder(13, 18, 13, 18)));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftActions.setOpaque(false);
        JButton prevBtn = new RoundedButton("\u2190  Previous", COLOR_PURE_WHITE,
                COLOR_TINT_FILL, COLOR_PRIMARY_NAVY, COLOR_BORDER_GRAY, CONTROL_ARC);
        explainAnswerBtn = new RoundedButton("Explain My Answer", COLOR_PASTEL_BLUE,
                COLOR_PASTEL_BLUE_DEEP, COLOR_PRIMARY_NAVY, COLOR_PASTEL_BLUE_DEEP, CONTROL_ARC);
        JButton nextBtn = new RoundedButton("Next Question  \u2192", COLOR_PURE_WHITE,
                COLOR_TINT_FILL, COLOR_PRIMARY_NAVY, COLOR_BORDER_GRAY, CONTROL_ARC);
        prevBtn.addActionListener(e -> navigateQuestion(-1));
        explainAnswerBtn.addActionListener(e -> handleExplainCurrentAnswer());
        nextBtn.addActionListener(e -> navigateQuestion(1));
        leftActions.add(prevBtn);
        leftActions.add(explainAnswerBtn);
        leftActions.add(nextBtn);

        JButton submitBtn = new RoundedButton("Submit & Save Quiz", COLOR_BUTTON_BLUE,
                COLOR_BUTTON_BLUE_HOVER, COLOR_PRIMARY_NAVY, COLOR_BUTTON_BLUE_EDGE, CONTROL_ARC);
        submitBtn.addActionListener(e -> handleSubmitQuiz());
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightActions.setOpaque(false);
        rightActions.add(submitBtn);

        footer.add(leftActions, BorderLayout.CENTER);
        footer.add(rightActions, BorderLayout.EAST);

        screen.add(center, BorderLayout.CENTER);
        screen.add(footer, BorderLayout.SOUTH);
        return screen;
    }
    private void handleGenerateSummary() {
        if (aiBusy) {
            return;
        }
        final String title = noteTitleField.getText();
        final String rawText = rawNotesArea.getText();
        final String noteId = "NOTE-" + (storage.getNoteCount() + 1);
        try {
            persistenceManager.validateNotesInput(rawText);
        } catch (EmptyMaterialException ex) {
            showErrorAlert("Summarization Error", ex.getMessage());
            return;
        }
        setAiBusyState(true, null);
        new Thread(() -> {
    try {
        SummaryNote builtNote =
                aiService.generateSummaryAndKeywords(noteId, title, rawText);

        SwingUtilities.invokeLater(() -> {
            try {
                storage.addNote(builtNote);
                persistenceManager.saveAllToFiles(storage);

                setOutputText(summaryOutputArea, builtNote.getSummaryText());
                setOutputText(keywordsOutputArea,
                        formatArrayLines(builtNote.getKeywords(), builtNote.getKeywordCount()));
                setOutputText(keyPointsOutputArea,
                        formatArrayLines(builtNote.getKeyPoints(), builtNote.getPointCount()));
            } catch (StorageFullException | IOException ex) {
                showErrorAlert("Summarization Error", ex.getMessage());
            } finally {
                setAiBusyState(false, null);
            }
        });

    } catch (Exception ex) {
        SwingUtilities.invokeLater(() -> {
            setAiBusyState(false, null);
            showErrorAlert("Summarization Error", ex.getMessage());
        });
    }
}, "SummaryWorker").start();
    }
    private void handleExplainKeyword() {
    if (selectedKeyword == null || selectedKeyword.trim().isEmpty()) {
        return;
    }

    String keyword = selectedKeyword;
    String studyMaterial = rawNotesArea.getText();

    new Thread(() -> {
        try {
            String explanation = aiService.explainKeyword(
                    keyword, studyMaterial);

            SwingUtilities.invokeLater(() -> {
                setOutputText(keywordExplanationArea, explanation);
            });

        } catch (AIServiceException ex) {
            SwingUtilities.invokeLater(() -> {
                showErrorAlert("Keyword Explanation Error",
                        ex.getMessage());
            });
        }
    }).start();
}
    private void handleAskKeywordFollowUp() {
    if (selectedKeyword == null || selectedKeyword.trim().isEmpty()) {
        showErrorAlert("No Keyword Selected",
                "Please click a keyword first.");
        return;
    }

    String question = keywordQuestionField.getText().trim();

    if (question.isEmpty()) {
        showErrorAlert("Empty Question",
                "Please enter a question first.");
        return;
    }

    String keyword = selectedKeyword;
    String studyMaterial = rawNotesArea.getText();

    new Thread(() -> {
        try {
            String answer = aiService.askKeywordFollowUp(
                    keyword, question, studyMaterial);

            SwingUtilities.invokeLater(() -> {
                keywordExplanationArea.append(
                        "\n\nYou: " + question
                        + "\n\nAI: " + answer);
                keywordExplanationArea.setCaretPosition(
                        keywordExplanationArea.getDocument().getLength());
                keywordQuestionField.setText("");
            });

        } catch (AIServiceException ex) {
            SwingUtilities.invokeLater(() -> {
                showErrorAlert("Follow-up Error", ex.getMessage());
            });
        }
    }).start();
}
    
private void handleGenerateQuiz() {
    if (aiBusy) {
        return;
    }

    final String studyMaterial = rawNotesArea.getText();
    final int count = (Integer) questionCountCombo.getSelectedItem();

    try {
        persistenceManager.validateQuizConfig(studyMaterial, count);
    } catch (InvalidQuizConfigException ex) {
        showErrorAlert("Quiz Generation Error", ex.getMessage());
        return;
    }

    setAiBusyState(true, "Generating quiz questions...");

    new Thread(() -> {
        try {
            Question[] generatedQuiz = aiService.generateQuiz(studyMaterial, count);

            SwingUtilities.invokeLater(() -> {
                try {
                    storage.setQuestions(generatedQuiz, count);
                    persistenceManager.saveAllToFiles(storage);

                    currentUserAnswers = new String[count];
                    currentQuestionIndex = 0;
                    quizSubmitted = false;

                    renderCurrentQuestion();

                } catch (InvalidQuizConfigException | StorageFullException | IOException ex) {
                    showErrorAlert("Quiz Generation Error", ex.getMessage());
                } finally {
                    setAiBusyState(false, null);
                }
            });

        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> {
                setAiBusyState(false, null);
                showErrorAlert("Quiz Generation Error", ex.getMessage());
            });
        }
    }, "QuizWorker").start();
}

    
    
private void handleExplainCurrentAnswer() {
    if (aiBusy) {
        return;
    }

    if (storage.getQuestionCount() == 0) {
        showErrorAlert("No Quiz Loaded", "Generate a quiz first before checking an answer.");
        return;
    }

    final Question q = storage.getQuestions()[currentQuestionIndex];
    final String userAns = currentUserAnswers[currentQuestionIndex];
    final boolean isCorrect = q.evaluateResponse(userAns);

    setAiBusyState(true, null);
    setOutputText(explanationOutputArea, "Generating explanation...");

    new Thread(() -> {
        try {
            String explanation = aiService.explainAnswer(q, userAns, isCorrect);

            SwingUtilities.invokeLater(() -> {
                setOutputText(explanationOutputArea, explanation);
                setAiBusyState(false, null);
            });

        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> {
                setOutputText(explanationOutputArea, "");
                setAiBusyState(false, null);
                showErrorAlert("AI Explanation Error", ex.getMessage());
            });
        }
    }, "ExplainWorker").start();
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
            StringBuilder wrongSummary = new StringBuilder();
            int wrongCount = 0;
            for (int i = 0; i < total; i++) {
                attempt.recordAnswer(currentUserAnswers[i]);
                if (questions[i].evaluateResponse(currentUserAnswers[i])) {
                    score++;
                } else {
                    wrongCount++;
                    String chosen = (currentUserAnswers[i] == null || currentUserAnswers[i].trim().isEmpty())
                            ? "None"
                            : currentUserAnswers[i].trim();
                    wrongSummary.append("• Q").append(i + 1)
                            .append(": You picked '").append(chosen).append("'")
                            .append(" | Expected: ").append(questions[i].getCorrectAnswer())
                            .append("\n");
                }
            }
            attempt.setScore(score);
            storage.addAttempt(attempt);
            persistenceManager.saveAllToFiles(storage);
            quizSubmitted = true;
            applyOptionReviewColors(questions[currentQuestionIndex], currentUserAnswers[currentQuestionIndex]);
            String message = "Score: " + score + "/" + total
                    + " (" + String.format("%.1f", attempt.getPercentage()) + "%)\n\n";
            if (wrongCount == 0) {
                message += "All answers are correct!";
            } else {
                message += "Incorrect Questions (" + wrongCount + "):\n" + wrongSummary.toString().trim();
            }
            JOptionPane.showMessageDialog(
                    this,
                    message,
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
        if (quizProgressBar != null) { quizProgressBar.setValue((int) Math.round((currentQuestionIndex + 1) * 100.0 / total)); }
        rawQuestionText = q.getPrompt();
        explanationOutputArea.setText("");
        rawOptionTexts = new String[4];
        if (q instanceof MultipleChoiceQuestion) {
            MultipleChoiceQuestion mcq = (MultipleChoiceQuestion) q;
            String[] opts = mcq.getOptions();
            int optCount = mcq.getOptionCount();
            for (int i = 0; i < 4; i++) {
                if (i < optCount) {
                    rawOptionTexts[i] = opts[i];
                    optionButtons[i].setVisible(true);
                } else {
                    rawOptionTexts[i] = null;
                    optionButtons[i].setVisible(false);
                }
            }
        } else if (q instanceof TrueFalseQuestion) {
            rawOptionTexts[0] = "True";
            optionButtons[0].setVisible(true);
            rawOptionTexts[1] = "False";
            optionButtons[1].setVisible(true);
            optionButtons[2].setVisible(false);
            optionButtons[3].setVisible(false);
        }
        String savedAns = currentUserAnswers[currentQuestionIndex];
        optionGroup.clearSelection();
        if (savedAns != null && !savedAns.trim().isEmpty()) {
            for (int i = 0; i < optionButtons.length; i++) {
                if (optionButtons[i].isVisible() && rawOptionTexts[i] != null
                        && isSameOption(rawOptionTexts[i], savedAns)) {
                    optionButtons[i].setSelected(true);
                    break;
                }
            }
        }
        if (quizSubmitted) {
            applyOptionReviewColors(q, savedAns);
        } else {
            resetOptionColors();
        }
        refreshOptionsPanel();
        refreshQuizTextWrapping();
    }
    private void refreshOptionsPanel() {
        if (optionsPanel == null || optionButtons == null) {
            return;
        }
        optionsPanel.removeAll();
        for (int i = 0; i < optionButtons.length; i++) {
            if (optionButtons[i].isVisible()) {
                optionsPanel.add(optionButtons[i]);
            }
        }
        optionsPanel.revalidate();
        optionsPanel.repaint();
    }
    private void resetOptionColors() {
        for (int i = 0; i < optionButtons.length; i++) {
            optionButtons[i].setBackground(COLOR_TINT_FILL);
            optionButtons[i].setForeground(COLOR_DARK_TEXT);
            optionButtons[i].repaint();
        }
        optionsPanel.repaint();
    }
    private void applyOptionReviewColors(Question q, String userAns) {
        resetOptionColors();
        if (q == null) {
            return;
        }
        boolean answeredCorrectly = q.evaluateResponse(userAns);
        String expectedAns = q.getCorrectAnswer();
        for (int i = 0; i < optionButtons.length; i++) {
            if (!optionButtons[i].isVisible() || rawOptionTexts[i] == null) {
                continue;
            }
            String optText = rawOptionTexts[i];
            boolean isThisOptionCorrect = q.evaluateResponse(optText)
                    || (expectedAns != null && isSameOption(optText, expectedAns));
            boolean isThisOptionPicked = userAns != null && !userAns.trim().isEmpty()
                    && isSameOption(optText, userAns);
            if (isThisOptionCorrect) {
                optionButtons[i].setBackground(COLOR_CORRECT_BG);
                optionButtons[i].setForeground(COLOR_CORRECT_TEXT);
            } else if (isThisOptionPicked && !answeredCorrectly) {
                optionButtons[i].setBackground(COLOR_WRONG_BG);
                optionButtons[i].setForeground(COLOR_WRONG_TEXT);
            }
        }
        optionsPanel.revalidate();
        optionsPanel.repaint();
    }
    private boolean isSameOption(String candidate, String target) {
        if (candidate == null || target == null) {
            return false;
        }
        String a = candidate.trim();
        String b = target.trim();
        if (a.equalsIgnoreCase(b)) {
            return true;
        }
        String codeA = extractLeadingCode(a);
        String codeB = extractLeadingCode(b);
        return codeA != null && codeB != null && codeA.equalsIgnoreCase(codeB);
    }
    private String extractLeadingCode(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.length() == 1) {
            return trimmed;
        }
        if (trimmed.length() >= 2 && (trimmed.charAt(1) == '.' || trimmed.charAt(1) == ')' || trimmed.charAt(1) == ':')) {
            return trimmed.substring(0, 1);
        }
        return null;
    }
    private void refreshQuizTextWrapping() {
        if (questionCard == null || quizQuestionLabel == null || optionButtons == null) {
            return;
        }
        int cardWidth = questionCard.getWidth();
        if (cardWidth < 320) {
            int contentWidth = contentCards != null ? contentCards.getWidth() : 0;
            cardWidth = (contentWidth > 480) ? (contentWidth - 150) : 700;
        }
        int questionWidth = Math.max(320, cardWidth - 60);
        int optionWidth = Math.max(280, questionWidth - 64);
        setWrappedLabelText(quizQuestionLabel, rawQuestionText, questionWidth);
        for (int i = 0; i < optionButtons.length; i++) {
            if (rawOptionTexts[i] != null) {
                setWrappedOptionText(optionButtons[i], rawOptionTexts[i], optionWidth);
            }
        }
        questionCard.revalidate();
        questionCard.repaint();
    }
    private void recordSelectedOption(int buttonIndex) {
        if (storage.getQuestionCount() == 0) {
            return;
        }
        String selected = rawOptionTexts[buttonIndex];
        currentUserAnswers[currentQuestionIndex] = (selected != null)
                ? selected
                : optionButtons[buttonIndex].getText();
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
    private void setWrappedLabelText(JLabel label, String text, int widthPx) {
        label.setText("<html><body style='width:" + widthPx + "px;'>" + escapeHtml(text) + "</body></html>");
    }
    private void setWrappedOptionText(JRadioButton button, String text, int widthPx) {
        button.setText("<html><body style='width:" + widthPx + "px;'>" + escapeHtml(text) + "</body></html>");
    }
    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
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
    private JPanel buildScreenHeader(String titleText, String subtitleText) {
        JPanel heading = new JPanel(new BorderLayout(0, 7));
        heading.setOpaque(false);
        JLabel title = new JLabel(titleText);
        title.setFont(uiFont(Font.BOLD, 29));
        title.setForeground(COLOR_PRIMARY_NAVY);
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setFont(uiFont(Font.PLAIN, 14));
        subtitle.setForeground(COLOR_SLATE_GRAY);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);
        return heading;
    }
    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(uiFont(Font.BOLD, 18));
        label.setForeground(COLOR_PRIMARY_NAVY);
        return label;
    }
    private JLabel fieldCaption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(uiFont(Font.BOLD, 11));
        label.setForeground(COLOR_SLATE_GRAY);
        return label;
    }
    private JPanel createPill(String text, Color background, Color foreground) {
        RoundedPanel pill = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 11, 5), 16, false);
        pill.setBackground(background);
        JLabel label = new JLabel(text);
        label.setFont(uiFont(Font.BOLD, 11));
        label.setForeground(foreground);
        pill.add(label);
        pill.setMinimumSize(new Dimension(0, 26));
        pill.setMaximumSize(new Dimension(230, 26));
        return pill;
    }
    private static String chooseFontFamily() {
        try {
            Set<String> available = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            String[] preferred = {"Segoe UI", "Nunito", "Inter", "Helvetica Neue", "Verdana"};
            for (String name : preferred) {
                if (available.contains(name)) {
                    return name;
                }
            }
        } catch (Exception ignored) {
            // Fall back to the platform sans-serif font.
        }
        return Font.SANS_SERIF;
    }
    private static Font uiFont(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }
    private static Color blend(Color base, Color overlay, float ratio) {
        float clamped = Math.max(0f, Math.min(1f, ratio));
        int red = Math.round(base.getRed() * (1f - clamped) + overlay.getRed() * clamped);
        int green = Math.round(base.getGreen() * (1f - clamped) + overlay.getGreen() * clamped);
        int blue = Math.round(base.getBlue() * (1f - clamped) + overlay.getBlue() * clamped);
        return new Color(red, green, blue);
    }
    private static void installSlimScrollBar(JScrollPane scrollPane) {
        JScrollBar bar = scrollPane.getVerticalScrollBar();
        bar.setUnitIncrement(18);
        bar.setPreferredSize(new Dimension(10, 0));
        bar.setOpaque(false);
        bar.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = COLOR_SCROLL_THUMB;
                this.trackColor = new Color(0, 0, 0, 0);
            }
            @Override
            protected JButton createDecreaseButton(int orientation) {
                return zeroButton();
            }
            @Override
            protected JButton createIncreaseButton(int orientation) {
                return zeroButton();
            }
            private JButton zeroButton() {
                JButton button = new JButton();
                Dimension zero = new Dimension(0, 0);
                button.setPreferredSize(zero);
                button.setMinimumSize(zero);
                button.setMaximumSize(zero);
                button.setFocusable(false);
                button.setBorder(BorderFactory.createEmptyBorder());
                return button;
            }
            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
                // Keep the track invisible for a clean, card-like appearance.
            }
            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
                if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_SCROLL_THUMB);
                g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2,
                        Math.max(4, thumbBounds.width - 4),
                        Math.max(4, thumbBounds.height - 4), 8, 8);
                g2.dispose();
            }
        });
    }
    private RoundedPanel createCardPanel() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        card.setBackground(COLOR_PURE_WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        return card;
    }
    private RoundedPanel createWideCardPanel() {
        WideCardPanel card = new WideCardPanel();
        card.setBackground(COLOR_PURE_WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        return card;
    }
    private JPanel createOutputCard(String title, String subtitle, JTextArea area, int height) {
        RoundedPanel card = createCardPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(400, height));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        card.setMinimumSize(new Dimension(240, height));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel heading = new JPanel(new BorderLayout(0, 4));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(uiFont(Font.BOLD, 17));
        titleLabel.setForeground(COLOR_PRIMARY_NAVY);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(uiFont(Font.PLAIN, 13));
        subtitleLabel.setForeground(COLOR_SLATE_GRAY);
        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(subtitleLabel, BorderLayout.CENTER);

        area.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(new RoundedLineBorder(COLOR_BORDER_GRAY, 1, 14));
        scroll.getViewport().setBackground(COLOR_TINT_FILL);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(scroll);

        card.add(heading, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }
    private void setOutputText(JTextArea area, String text) {
        if (area == null) {
            return;
        }
        area.setText(text == null ? "" : text);
        area.setCaretPosition(0);
    }
    private JTextArea createReadOnlyOutputArea(String title) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(uiFont(Font.PLAIN, 15));
        area.setBackground(COLOR_TINT_FILL);
        area.setForeground(COLOR_DARK_TEXT);
        area.setCaretColor(COLOR_DARK_TEXT);
        area.setSelectionColor(COLOR_PASTEL_BLUE_DEEP);
        area.setSelectedTextColor(COLOR_PRIMARY_NAVY);
        area.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        area.setToolTipText(title);
        area.setTabSize(4);
        return area;
    }

    // --- [ROUNDED, FRIENDLY COMPONENTS] ---
    private static class RoundedPanel extends JPanel {
        private final int arc;
        private final boolean shadow;

        RoundedPanel(java.awt.LayoutManager layout, int arc, boolean shadow) {
            super(layout);
            this.arc = arc;
            this.shadow = shadow;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            int shapeWidth = Math.max(0, shadow ? width - 4 : width - 1);
            int shapeHeight = Math.max(0, shadow ? height - 5 : height - 1);
            if (shadow && width > 14 && height > 14) {
                g2.setColor(COLOR_SOFT_SHADOW);
                g2.fillRoundRect(3, 4, shapeWidth, shapeHeight, arc, arc);
            }
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, shapeWidth, shapeHeight, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class WideCardPanel extends RoundedPanel {
        WideCardPanel() {
            super(new BorderLayout(), CARD_ARC, true);
        }

        @Override
        public Dimension getMaximumSize() {
            Dimension preferred = getPreferredSize();
            return new Dimension(Integer.MAX_VALUE, preferred.height);
        }
    }

    private static class RoundedLineBorder extends AbstractBorder {        private final Color color;
        private final int thickness;
        private final int arc;

        RoundedLineBorder(Color color, int thickness, int arc) {
            this.color = color;
            this.thickness = thickness;
            this.arc = arc;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            int inset = Math.max(1, thickness / 2);
            g2.drawRoundRect(x + inset, y + inset,
                    Math.max(0, width - thickness), Math.max(0, height - thickness), arc, arc);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            int pad = thickness + 1;
            return new Insets(pad, pad, pad, pad);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            int pad = thickness + 1;
            insets.set(pad, pad, pad, pad);
            return insets;
        }
    }

    private static class RoundedButton extends JButton {
        private final Color baseBackground;
        private final Color hoverBackground;
        private final Color edgeColor;
        private final int arc;

        RoundedButton(String text, Color background, Color hover, Color foreground,
                Color edge, int arc) {
            super(text);
            this.baseBackground = background;
            this.hoverBackground = hover;
            this.edgeColor = edge;
            this.arc = arc;
            setFont(uiFont(Font.BOLD, 14));
            setForeground(foreground);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            Color fill = baseBackground;
            if (!isEnabled()) {
                fill = blend(baseBackground, COLOR_PURE_WHITE, 0.58f);
            } else if (getModel().isPressed()) {
                fill = blend(hoverBackground, Color.BLACK, 0.08f);
            } else if (getModel().isRollover()) {
                fill = hoverBackground;
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width, height, arc, arc);
            if (edgeColor != null) {
                g2.setColor(isEnabled() ? edgeColor : blend(edgeColor, COLOR_PURE_WHITE, 0.55f));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1), arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class OptionButton extends JRadioButton {
        private static final int OPTION_ARC = 14;

        OptionButton() {
            super();
            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setFont(uiFont(Font.PLAIN, 15));
            setForeground(COLOR_DARK_TEXT);
            setBackground(COLOR_TINT_FILL);
            setIcon(new RadioDotIcon(false));
            setSelectedIcon(new RadioDotIcon(true));
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(15, 16, 15, 16));
            setIconTextGap(12);
            setHorizontalAlignment(SwingConstants.LEFT);
        }

        @Override
        public void setBackground(Color background) {
            super.setBackground(background);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            Color fill = getBackground();
            boolean reviewColor = fill.equals(COLOR_CORRECT_BG) || fill.equals(COLOR_WRONG_BG);
            Color edge = COLOR_BORDER_GRAY;
            if (reviewColor) {
                edge = getForeground();
            } else if (isSelected()) {
                fill = COLOR_PASTEL_BLUE;
                edge = COLOR_ACCENT_BLUE;
            } else if (getModel().isRollover()) {
                fill = blend(COLOR_TINT_FILL, COLOR_PASTEL_BLUE, 0.5f);
                edge = COLOR_ACCENT_BLUE;
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1),
                    OPTION_ARC, OPTION_ARC);
            g2.setColor(edge);
            g2.setStroke(new BasicStroke(isSelected() || reviewColor ? 1.6f : 1f));
            g2.drawRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1),
                    OPTION_ARC, OPTION_ARC);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RadioDotIcon implements Icon {
        private final boolean selected;

        RadioDotIcon(boolean selected) {
            this.selected = selected;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int size = 18;
            g2.setColor(selected ? COLOR_ACCENT_BLUE_DARK : Color.decode("#A9BACB"));
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawOval(x + 1, y + 1, size - 3, size - 3);
            if (selected) {
                g2.setColor(COLOR_ACCENT_BLUE_DARK);
                g2.fillOval(x + 5, y + 5, size - 10, size - 10);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }

    private static class ChevronIcon implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(COLOR_SLATE_GRAY);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 5, x + 6, y + 9);
            g2.drawLine(x + 10, y + 5, x + 6, y + 9);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }
    }

    private static class SideNavButton extends JButton {
        private boolean active;

        SideNavButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 12));
            setFont(uiFont(Font.PLAIN, 13));
            setForeground(COLOR_SLATE_GRAY);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? COLOR_PRIMARY_NAVY : COLOR_SLATE_GRAY);
            setFont(uiFont(active ? Font.BOLD : Font.PLAIN, 13));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            if (active) {
                g2.setColor(COLOR_PASTEL_BLUE);
                g2.fillRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1), 14, 14);
                g2.setColor(COLOR_ACCENT_BLUE);
                g2.fillRoundRect(0, 10, 4, Math.max(0, height - 20), 4, 4);
            } else if (getModel().isRollover()) {
                g2.setColor(COLOR_TINT_FILL);
                g2.fillRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1), 14, 14);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class VerticalStackPanel extends JPanel implements Scrollable {
        VerticalStackPanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(50, visibleRect.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
    private void showErrorAlert(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StudyAssistantApp().setVisible(true));
    }
}
