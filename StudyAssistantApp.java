import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.filechooser.FileNameExtensionFilter;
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
    // --- [REVIEW HIGHLIGHT COLORS] ---
    private static final Color COLOR_CORRECT_BG   = Color.decode("#86EFAC");
    private static final Color COLOR_CORRECT_TEXT = Color.decode("#052E16");
    private static final Color COLOR_WRONG_BG     = Color.decode("#FCA5A5");
    private static final Color COLOR_WRONG_TEXT   = Color.decode("#450A0A");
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
    private JButton setApiKeyBtn;
    // --- [SCREEN 1: SUMMARIZE & EXTRACT COMPONENTS] ---
    private JTextField noteTitleField;
    private JTextArea rawNotesArea;
    private JTextArea summaryOutputArea;
    private JTextArea keywordsOutputArea;
    private JTextArea keyPointsOutputArea;
    private JButton generateSummaryBtn;
    // --- [SCREEN 2: QUIZ & EXPLAIN COMPONENTS (PLAIN ARRAYS + COUNTERS)] ---
    private JComboBox<Integer> questionCountCombo;
    private JButton generateQuizBtn;
    private JButton explainAnswerBtn;
    private JPanel questionCard;
    private JPanel optionsPanel;
    private JLabel quizQuestionLabel;
    private String rawQuestionText = "Click 'Generate Quiz From Notes' to start.";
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
        setTitle("AI Study Assistant | Smart Study Tutor");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 820);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_BG_OFFWHITE);
        setLayout(new BorderLayout());
    }
    private void initSidebarNavigation() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 24));
        sidebar.setBackground(COLOR_PRIMARY_NAVY);
        sidebar.setPreferredSize(new Dimension(242, 700));
        sidebar.setBorder(BorderFactory.createEmptyBorder(28, 18, 22, 18));

        JPanel brand = new JPanel(new BorderLayout(0, 5));
        brand.setOpaque(false);
        JLabel brandLabel = new JLabel("AI Study Assistant");
        brandLabel.setForeground(COLOR_PURE_WHITE);
        brandLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        JLabel brandSubtitle = new JLabel("SMART STUDY TUTOR");
        brandSubtitle.setForeground(new Color(203, 213, 225));
        brandSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 10));
        brand.add(brandLabel, BorderLayout.NORTH);
        brand.add(brandSubtitle, BorderLayout.CENTER);

        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 10));
        nav.setOpaque(false);
        navSummarizeBtn = createNavButton("✦   Summarize & Extract");
        navQuizBtn = createNavButton("▣   Quiz & Explain");
        navSummarizeBtn.addActionListener(e -> switchScreen("SUMMARIZE"));
        navQuizBtn.addActionListener(e -> switchScreen("QUIZ"));
        nav.add(navSummarizeBtn);
        nav.add(navQuizBtn);

        JPanel utility = new JPanel(new GridLayout(0, 1, 0, 10));
        utility.setOpaque(false);
        aiModeToggleBtn = createNavButton("AI Mode: Live");
        setApiKeyBtn = createNavButton("Set API Key");
        aiModeToggleBtn.addActionListener(e -> toggleAiMode());
        setApiKeyBtn.addActionListener(e -> promptAndSaveApiKey());
        utility.add(aiModeToggleBtn);
        utility.add(setApiKeyBtn);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(nav, BorderLayout.CENTER);
        sidebar.add(utility, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.WEST);
    }
    private void setAiBusyState(boolean busy, String statusHint) {
        this.aiBusy = busy;
        if (generateSummaryBtn != null) {
            generateSummaryBtn.setEnabled(!busy);
            generateSummaryBtn.setText(busy ? "Generating..." : "Generate Study Notes");
        }
        if (generateQuizBtn != null) {
            generateQuizBtn.setEnabled(!busy);
            generateQuizBtn.setText(busy ? "Generating..." : "Generate Quiz From Notes");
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
                aiService.setOfflineFallbackMode(false);
                updateAiModeButtonLabel();
                JOptionPane.showMessageDialog(
                        this,
                        "API key saved to:\n" + configPath.toAbsolutePath() + "\nAI Mode set to Live.",
                        "API Key Saved",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException ex) {
                showErrorAlert("Save Error", "Failed to save API key: " + ex.getMessage());
            }
        }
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
        btn.setHorizontalAlignment(JButton.LEFT);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(COLOR_PRIMARY_NAVY);
        btn.setForeground(COLOR_PURE_WHITE);
        btn.setBorder(BorderFactory.createEmptyBorder(13, 14, 13, 10));
        btn.setOpaque(true);
        return btn;
    }
    private void switchScreen(String screenName) {
        cardLayout.show(contentCards, screenName);
        boolean summarize = "SUMMARIZE".equals(screenName);
        navSummarizeBtn.setBackground(summarize ? COLOR_SKY_ACCENT : COLOR_PRIMARY_NAVY);
        navSummarizeBtn.setForeground(summarize ? COLOR_DARK_TEXT : COLOR_PURE_WHITE);
        navQuizBtn.setBackground(summarize ? COLOR_PRIMARY_NAVY : COLOR_SKY_ACCENT);
        navQuizBtn.setForeground(summarize ? COLOR_PURE_WHITE : COLOR_DARK_TEXT);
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
        JPanel screen = new JPanel(new BorderLayout(0, 18));
        screen.setBackground(COLOR_BG_OFFWHITE);
        screen.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));

        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Summarize & Extract");
        title.setFont(new Font("SansSerif", Font.BOLD, 25));
        title.setForeground(COLOR_DARK_TEXT);
        JLabel subtitle = new JLabel("Import lecture notes or paste study material to distill summaries, key terms and core concepts.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(COLOR_SLATE_GRAY);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);

        JPanel inputCard = createCardPanel();
        inputCard.setLayout(new BorderLayout(0, 14));
        JLabel inputHeading = new JLabel("Study Material");
        inputHeading.setFont(new Font("SansSerif", Font.BOLD, 16));
        inputHeading.setForeground(COLOR_DARK_TEXT);
        noteTitleField = new JTextField("Lecture Note 1");
        noteTitleField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        noteTitleField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(COLOR_BORDER_GRAY), "Topic / Note Title"),
                BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        rawNotesArea = new JTextArea();
        rawNotesArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        rawNotesArea.setForeground(COLOR_DARK_TEXT);
        rawNotesArea.setBackground(COLOR_TINT_FILL);
        rawNotesArea.setLineWrap(true);
        rawNotesArea.setWrapStyleWord(true);
        rawNotesArea.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JScrollPane notesScrollPane = new JScrollPane(rawNotesArea);
        notesScrollPane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_GRAY),
                "Paste Notes or Drop a File (.txt, .md, .docx, .ppt, .pptx, .pdf)"));
        setupFileDragAndDrop(rawNotesArea, notesScrollPane);

        JButton importFileBtn = new JButton("Import Notes File");
        styleActionButton(importFileBtn, false);
        importFileBtn.addActionListener(e -> handleImportNotesFile());
        generateSummaryBtn = new JButton("✦  Generate Study Notes");
        styleActionButton(generateSummaryBtn, true);
        generateSummaryBtn.addActionListener(e -> handleGenerateSummary());
        JPanel actions = new JPanel(new GridLayout(1, 2, 12, 0));
        actions.setOpaque(false);
        actions.add(importFileBtn);
        actions.add(generateSummaryBtn);

        JPanel inputTop = new JPanel(new BorderLayout(0, 12));
        inputTop.setOpaque(false);
        inputTop.add(inputHeading, BorderLayout.NORTH);
        inputTop.add(noteTitleField, BorderLayout.CENTER);
        inputCard.add(inputTop, BorderLayout.NORTH);
        inputCard.add(notesScrollPane, BorderLayout.CENTER);
        inputCard.add(actions, BorderLayout.SOUTH);

        JPanel outputColumn = new JPanel(new GridLayout(3, 1, 0, 12));
        outputColumn.setOpaque(false);
        summaryOutputArea = createReadOnlyOutputArea("Summary");
        keywordsOutputArea = createReadOnlyOutputArea("Key Keywords");
        keyPointsOutputArea = createReadOnlyOutputArea("Important Concepts");
        outputColumn.add(createOutputCard("Summary", "AI distilled overview", summaryOutputArea));
        outputColumn.add(createOutputCard("Key Keywords", "Important terms extracted", keywordsOutputArea));
        outputColumn.add(createOutputCard("Important Concepts", "Core ideas to remember", keyPointsOutputArea));

        JSplitPane workspace = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputCard, outputColumn);
        workspace.setResizeWeight(0.52);
        workspace.setDividerSize(10);
        workspace.setBorder(null);
        workspace.setOpaque(false);
        workspace.setContinuousLayout(true);
        screen.add(heading, BorderLayout.NORTH);
        screen.add(workspace, BorderLayout.CENTER);
        return screen;
    }
    private void setupFileDragAndDrop(JTextArea targetArea, JScrollPane scrollPane) {
        final Border defaultBorder = scrollPane.getBorder();
        final Border activeDropBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(COLOR_SKY_ACCENT, 2),
                "Drop File Here to Import"
        );
        new DropTarget(targetArea, DnDConstants.ACTION_COPY, new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetDragEvent dtde) {
                if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    dtde.acceptDrag(DnDConstants.ACTION_COPY);
                    scrollPane.setBorder(activeDropBorder);
                    targetArea.setBackground(COLOR_TINT_FILL);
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
        JPanel screen = new JPanel(new BorderLayout(0, 18));
        screen.setBackground(COLOR_BG_OFFWHITE);
        screen.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));

        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        JLabel title = new JLabel("Quiz & Explain");
        title.setFont(new Font("SansSerif", Font.BOLD, 25));
        title.setForeground(COLOR_DARK_TEXT);
        JLabel subtitle = new JLabel("Test your understanding and use AI explanations to learn from mistakes.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(COLOR_SLATE_GRAY);
        heading.add(title, BorderLayout.NORTH);
        heading.add(subtitle, BorderLayout.CENTER);

        JPanel topBar = createCardPanel();
        topBar.setLayout(new BorderLayout(14, 8));
        JPanel progressInfo = new JPanel(new BorderLayout(0, 7));
        progressInfo.setOpaque(false);
        quizProgressLabel = new JLabel("No quiz loaded yet.");
        quizProgressLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        quizProgressLabel.setForeground(COLOR_DARK_TEXT);
        quizProgressBar = new JProgressBar(0, 100);
        quizProgressBar.setValue(0);
        quizProgressBar.setStringPainted(false);
        quizProgressBar.setForeground(COLOR_SKY_ACCENT);
        quizProgressBar.setBackground(COLOR_TINT_FILL);
        quizProgressBar.setBorderPainted(false);
        progressInfo.add(quizProgressLabel, BorderLayout.NORTH);
        progressInfo.add(quizProgressBar, BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.setOpaque(false);
        Integer[] counts = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        questionCountCombo = new JComboBox<>(counts);
        questionCountCombo.setSelectedItem(3);
        generateQuizBtn = new JButton("Generate Quiz From Notes");
        styleActionButton(generateQuizBtn, true);
        generateQuizBtn.addActionListener(e -> handleGenerateQuiz());
        JLabel countLabel = new JLabel("Questions:");
        countLabel.setForeground(COLOR_SLATE_GRAY);
        controls.add(countLabel);
        controls.add(questionCountCombo);
        controls.add(generateQuizBtn);
        topBar.add(progressInfo, BorderLayout.CENTER);
        topBar.add(controls, BorderLayout.EAST);

        questionCard = createCardPanel();
        questionCard.setLayout(new BorderLayout(0, 18));
        quizQuestionLabel = new JLabel();
        quizQuestionLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        quizQuestionLabel.setForeground(COLOR_DARK_TEXT);
        setWrappedLabelText(quizQuestionLabel, rawQuestionText, 760);

        optionsPanel = new JPanel(new GridLayout(4, 1, 0, 10));
        optionsPanel.setBackground(COLOR_PURE_WHITE);
        optionButtons = new JRadioButton[4];
        optionGroup = new ButtonGroup();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            rawOptionTexts[i] = "Option " + (i + 1);
            optionButtons[i] = new JRadioButton();
            optionButtons[i].setOpaque(true);
            optionButtons[i].setBackground(COLOR_TINT_FILL);
            optionButtons[i].setForeground(COLOR_DARK_TEXT);
            optionButtons[i].setFont(new Font("SansSerif", Font.PLAIN, 14));
            optionButtons[i].setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(COLOR_BORDER_GRAY),
                    BorderFactory.createEmptyBorder(13, 14, 13, 14)));
            setWrappedOptionText(optionButtons[i], rawOptionTexts[i], 760);
            optionButtons[i].addActionListener(e -> recordSelectedOption(idx));
            optionGroup.add(optionButtons[i]);
            optionsPanel.add(optionButtons[i]);
        }
        JPanel optionsWrapper = new JPanel(new BorderLayout());
        optionsWrapper.setBackground(COLOR_PURE_WHITE);
        optionsWrapper.add(optionsPanel, BorderLayout.CENTER);

        explanationOutputArea = createReadOnlyOutputArea("AI Explanation");
        explanationOutputArea.setRows(3);
        JScrollPane explanationScroll = new JScrollPane(explanationOutputArea);
        explanationScroll.setPreferredSize(new Dimension(100, 135));
        explanationScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_GRAY), "AI Explanation"));
        JSplitPane bodySplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, optionsWrapper, explanationScroll);
        bodySplitPane.setResizeWeight(0.72);
        bodySplitPane.setContinuousLayout(true);
        bodySplitPane.setOneTouchExpandable(true);
        bodySplitPane.setDividerSize(8);
        bodySplitPane.setBorder(null);
        bodySplitPane.setBackground(COLOR_PURE_WHITE);
        questionCard.add(quizQuestionLabel, BorderLayout.NORTH);
        questionCard.add(bodySplitPane, BorderLayout.CENTER);
        questionCard.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { refreshQuizTextWrapping(); }
        });

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bottomBar.setOpaque(false);
        JButton prevBtn = new JButton("←  Previous");
        explainAnswerBtn = new JButton("✦  Explain My Answer");
        JButton nextBtn = new JButton("Next Question  →");
        JButton submitBtn = new JButton("Submit & Save Quiz");
        styleActionButton(prevBtn, false);
        styleActionButton(explainAnswerBtn, false);
        styleActionButton(nextBtn, false);
        styleActionButton(submitBtn, true);
        prevBtn.addActionListener(e -> navigateQuestion(-1));
        explainAnswerBtn.addActionListener(e -> handleExplainCurrentAnswer());
        nextBtn.addActionListener(e -> navigateQuestion(1));
        submitBtn.addActionListener(e -> handleSubmitQuiz());
        bottomBar.add(prevBtn);
        bottomBar.add(explainAnswerBtn);
        bottomBar.add(nextBtn);
        bottomBar.add(submitBtn);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(topBar, BorderLayout.NORTH);
        center.add(questionCard, BorderLayout.CENTER);
        screen.add(heading, BorderLayout.NORTH);
        screen.add(center, BorderLayout.CENTER);
        screen.add(bottomBar, BorderLayout.SOUTH);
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
            boolean usedFallback = false;
            String fallbackReason = "";
            SummaryNote builtNote = null;
            try {
                try {
                    builtNote = aiService.generateSummaryAndKeywords(noteId, title, rawText);
                } catch (AIServiceException aiEx) {
                    if (!aiService.isOfflineFallbackMode()) {
                        aiService.setOfflineFallbackMode(true);
                        usedFallback = true;
                        fallbackReason = aiEx.getMessage();
                        builtNote = aiService.generateSummaryAndKeywords(noteId, title, rawText);
                    } else {
                        throw aiEx;
                    }
                }
                final SummaryNote finalNote = builtNote;
                final boolean finalFallback = usedFallback;
                final String finalReason = fallbackReason;
                SwingUtilities.invokeLater(() -> {
                    try {
                        storage.addNote(finalNote);
                        persistenceManager.saveAllToFiles(storage);
                        summaryOutputArea.setText(finalNote.getSummaryText());
                        keywordsOutputArea.setText(formatArrayLines(finalNote.getKeywords(), finalNote.getKeywordCount()));
                        keyPointsOutputArea.setText(formatArrayLines(finalNote.getKeyPoints(), finalNote.getPointCount()));
                        updateAiModeButtonLabel();
                        if (finalFallback) {
                            JOptionPane.showMessageDialog(
                                    this,
                                    "Live AI unavailable (" + finalReason + "). Switched to Offline mode.",
                                    "Fallback Active",
                                    JOptionPane.WARNING_MESSAGE
                            );
                        }
                    } catch (StorageFullException | IOException ex) {
                        showErrorAlert("Summarization Error", ex.getMessage());
                    } finally {
                        setAiBusyState(false, null);
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    updateAiModeButtonLabel();
                    setAiBusyState(false, null);
                    showErrorAlert("Summarization Error", ex.getMessage());
                });
            }
        }, "SummaryWorker").start();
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
            boolean usedFallback = false;
            String fallbackReason = "";
            Question[] generatedQuiz = null;
            try {
                try {
                    generatedQuiz = aiService.generateQuiz(studyMaterial, count);
                } catch (AIServiceException aiEx) {
                    if (!aiService.isOfflineFallbackMode()) {
                        aiService.setOfflineFallbackMode(true);
                        usedFallback = true;
                        fallbackReason = aiEx.getMessage();
                        generatedQuiz = aiService.generateQuiz(studyMaterial, count);
                    } else {
                        throw aiEx;
                    }
                }
                final Question[] finalQuiz = generatedQuiz;
                final boolean finalFallback = usedFallback;
                final String finalReason = fallbackReason;
                SwingUtilities.invokeLater(() -> {
                    try {
                        storage.setQuestions(finalQuiz, count);
                        persistenceManager.saveAllToFiles(storage);
                        currentUserAnswers = new String[count];
                        currentQuestionIndex = 0;
                        quizSubmitted = false;
                        renderCurrentQuestion();
                        updateAiModeButtonLabel();
                        if (finalFallback) {
                            JOptionPane.showMessageDialog(
                                    this,
                                    "Live AI unavailable (" + finalReason + "). Switched to Offline mode.",
                                    "Fallback Active",
                                    JOptionPane.WARNING_MESSAGE
                            );
                        }
                    } catch (InvalidQuizConfigException | StorageFullException | IOException ex) {
                        showErrorAlert("Quiz Generation Error", ex.getMessage());
                    } finally {
                        setAiBusyState(false, null);
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    updateAiModeButtonLabel();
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
        explanationOutputArea.setText("Generating explanation...");
        new Thread(() -> {
            try {
                String explanation;
                try {
                    explanation = aiService.explainAnswer(q, userAns, isCorrect);
                } catch (AIServiceException aiEx) {
                    if (!aiService.isOfflineFallbackMode()) {
                        aiService.setOfflineFallbackMode(true);
                        explanation = aiService.explainAnswer(q, userAns, isCorrect);
                    } else {
                        throw aiEx;
                    }
                }
                final String finalExplanation = explanation;
                SwingUtilities.invokeLater(() -> {
                    updateAiModeButtonLabel();
                    explanationOutputArea.setText(finalExplanation);
                    setAiBusyState(false, null);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    updateAiModeButtonLabel();
                    explanationOutputArea.setText("");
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
        refreshQuizTextWrapping();
    }
    private void resetOptionColors() {
        for (int i = 0; i < optionButtons.length; i++) {
            optionButtons[i].setOpaque(true);
            optionButtons[i].setBackground(COLOR_TINT_FILL);
            optionButtons[i].setForeground(COLOR_DARK_TEXT);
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
                optionButtons[i].setOpaque(true);
                optionButtons[i].setBackground(COLOR_CORRECT_BG);
                optionButtons[i].setForeground(COLOR_CORRECT_TEXT);
            } else if (isThisOptionPicked && !answeredCorrectly) {
                optionButtons[i].setOpaque(true);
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
        int questionWidth = (cardWidth > 120) ? (cardWidth - 64) : 640;
        int optionWidth = Math.max(240, questionWidth - 52);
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
    private JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setBackground(COLOR_PURE_WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_GRAY, 1),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)));
        return card;
    }
    private void styleActionButton(JButton button, boolean primary) {
        button.setFocusPainted(false);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setOpaque(true);
        button.setBackground(primary ? COLOR_PRIMARY_NAVY : COLOR_TINT_FILL);
        button.setForeground(primary ? COLOR_PURE_WHITE : COLOR_DARK_TEXT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? COLOR_PRIMARY_NAVY : COLOR_BORDER_GRAY),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
    }
    private JPanel createOutputCard(String title, String subtitle, JTextArea area) {
        JPanel card = createCardPanel();
        card.setLayout(new BorderLayout(0, 8));
        JPanel heading = new JPanel(new BorderLayout(0, 3));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        titleLabel.setForeground(COLOR_DARK_TEXT);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subtitleLabel.setForeground(COLOR_SLATE_GRAY);
        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(subtitleLabel, BorderLayout.CENTER);
        area.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER_GRAY));
        card.add(heading, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }
    private JTextArea createReadOnlyOutputArea(String title) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("SansSerif", Font.PLAIN, 13));
        area.setBackground(COLOR_TINT_FILL);
        area.setForeground(COLOR_DARK_TEXT);
        area.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        area.setToolTipText(title);
        return area;
    }
    private void showErrorAlert(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StudyAssistantApp().setVisible(true));
    }
}
