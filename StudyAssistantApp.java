import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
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
import java.awt.event.FocusAdapter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.FocusEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JComboBox;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.JTextComponent;

public class StudyAssistantApp extends JFrame {

    // =====================================================================
    // THEME: light/dark base fused with an accent colour (blue/yellow/green/red).
    // Every custom-painted component resolves its colours from `theme` at paint
    // time, so switching the static reference + recolouring plain Swing widgets
    // restyles the whole app live.
    // =====================================================================
    public static final class Theme {
        // Base neutrals
        public final Color bgPage;        // app background
        public final Color card;          // card / panel surface
        public final Color cardAlt;       // slightly different surface (neutral buttons)
        public final Color fieldFill;     // text-area / input background
        public final Color sidebar;       // left navigation strip
        public final Color textPrimary;   // headings
        public final Color textBody;      // body text
        public final Color textMuted;     // captions / hints
        public final Color border;        // outlines
        public final Color shadow;        // soft card shadow
        public final Color scrollThumb;   // scrollbar fill

        // Accent-fusion family derived from the chosen accent.
        public final Color accent;
        public final Color accentDark;
        public final Color accentTint;
        public final Color accentTintDeep;
        public final Color buttonFill;
        public final Color buttonHover;
        public final Color buttonEdge;
        public final Color navActiveFill;
        public final Color navFill;
        public final Color highlight;   // warm yellow (sunbursts, Key Points)
        public final Color creamCard;   // pale yellow card surface

        // Semantic review colours (quiz correct / wrong).
        public final Color correctBg;
        public final Color correctText;
        public final Color wrongBg;
        public final Color wrongText;

        Theme(boolean dark, Color accentBase) {
            if (dark) {
                // Dark mode: deep blue-tinted surfaces, each at a slightly
                // different depth so the UI isn't one flat slab.
                this.bgPage       = blend(accentBase, Color.decode("#141A26"), 0.92f);
                this.card         = blend(accentBase, Color.decode("#1C2331"), 0.90f);
                this.cardAlt      = blend(accentBase, Color.decode("#252E3F"), 0.86f);
                this.fieldFill    = blend(accentBase, Color.decode("#161D29"), 0.93f);
                this.sidebar      = blend(accentBase, Color.decode("#1A2130"), 0.82f);
                this.textPrimary  = Color.decode("#EDF2FB");
                this.textBody     = Color.decode("#C6D0DF");
                this.textMuted    = blend(accentBase, Color.decode("#D6DEE9"), 0.12f);
                this.border       = blend(accentBase, Color.decode("#5B6B85"), 0.42f);
                this.shadow       = new Color(0, 0, 0, 95);
                this.scrollThumb  = blend(accentBase, Color.decode("#7B8AA5"), 0.40f);
            } else {
                // Light mode mirrors the reference: soft blue page, white cards,
                // warm yellow highlights, cream accents.
                this.bgPage       = blend(accentBase, Color.decode("#DDEBFA"), 0.10f);
                this.card         = Color.decode("#FFFFFF");
                this.cardAlt      = Color.decode("#F4F8FD");
                this.fieldFill    = Color.decode("#F6F9FD");
                this.sidebar      = blend(accentBase, Color.decode("#2E5E9E"), 0.55f);
                this.textPrimary  = Color.decode("#1E3A5F");
                this.textBody     = Color.decode("#33475C");
                this.textMuted    = Color.decode("#55627A");
                this.border       = blend(accentBase, Color.decode("#8D9DB4"), 0.42f);
                this.shadow       = new Color(31, 58, 102, 26);
                this.scrollThumb  = Color.decode("#C2D2E4");
            }

            // Warm yellow highlight used for sunbursts, Key Points pill, tips.
            this.highlight    = dark ? blend(Color.decode("#FFC53D"), this.card, 0.35f)
                                     : Color.decode("#FFC53D");
            this.creamCard    = dark ? blend(Color.decode("#FFC53D"), this.card, 0.86f)
                                     : Color.decode("#FDF6DC");

            this.accent        = accentBase;
            this.accentDark    = accentBase.darker();
            this.accentTint    = blend(accentBase, dark ? this.card : Color.WHITE, dark ? 0.72f : 0.74f);
            this.accentTintDeep= blend(accentBase, dark ? this.card : Color.WHITE, dark ? 0.48f : 0.46f);
            this.buttonFill    = accentBase;
            this.buttonHover   = accentBase.darker();
            this.buttonEdge    = accentBase.darker().darker();
            // Nav pills: white on blue in light mode, tinted in dark mode.
            this.navActiveFill = dark ? blend(accentBase, this.sidebar, 0.30f)
                                      : Color.WHITE;
            this.navFill       = dark ? blend(accentBase, Color.WHITE, 0.12f)
                                      : blend(this.sidebar, Color.WHITE, 0.18f);

            this.correctBg   = dark ? blend(Color.decode("#2E9E5B"), this.card, 0.62f)
                                    : Color.decode("#D2F4DF");
            this.correctText = dark ? Color.decode("#A9E8C0") : Color.decode("#0E6B33");
            this.wrongBg     = dark ? blend(Color.decode("#D65A56"), this.card, 0.62f)
                                    : Color.decode("#FFDBDA");
            this.wrongText   = dark ? Color.decode("#FFB3AE") : Color.decode("#A62F2B");
        }
    }

    private static final Color[] ACCENT_CHOICES = {
            Color.decode("#5B8DEF"), // blue
            Color.decode("#FFB020"), // orange
            Color.decode("#E84393"), // pink
            Color.decode("#3FBF7F"), // green
            Color.decode("#9B59D0"), // purple
            Color.decode("#E74C3C")  // red
    };
    private static final String[] ACCENT_NAMES = {"Blue", "Orange", "Pink", "Green", "Purple", "Red"};

    // Default accent is purple: cheerful and distinctive for a study app.
    private static Theme theme = new Theme(false, ACCENT_CHOICES[4]);
    private static boolean darkMode = false;
    private static int accentIndex = 4;

    private static final int CARD_ARC = 20;
    private static final int CONTROL_ARC = 12;
    private static final String FONT_FAMILY = chooseFontFamily();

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
    private ThemeToggleButton lightBtn;
    private ThemeToggleButton darkBtn;
    private AccentSwatchButton[] accentSwatches;

    // --- [SCREEN 1: SUMMARIZE & EXTRACT COMPONENTS] ---
    private JTextField noteTitleField;
    private JTextArea rawNotesArea;
    private JTextArea summaryOutputArea;
    private JTextArea keyPointsOutputArea;
    private JButton generateSummaryBtn;
    private JPanel keywordChipsPanel;
    private JLabel keywordEmptyHint;
    private KeywordChip[] keywordChips;

    private JTextArea keywordExplanationArea;
    private JTextField keywordQuestionField;
    private JButton askKeywordBtn;
    private String selectedKeyword = "";

    // Ask AI about the notes (free-form questions on any part of the material).
    private JTextField askAiQuestionField;
    private JButton askAiBtn;
    private JTextArea askAiAnswerArea;

    // --- [SCREEN 2: QUIZ & EXPLAIN COMPONENTS (PLAIN ARRAYS + COUNTERS)] ---
    private JTextField questionCountField;
    private int questionCountValue = 5;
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
    private JTextField explanationQuestionField;
    private JButton askExplanationFollowUpBtn;
    private JLabel quizProgressLabel;
    private JProgressBar quizProgressBar;
    private String[] currentUserAnswers;
    private int currentQuestionIndex;
    private boolean quizSubmitted;
    private boolean aiBusy;

    // --- [SCREEN 4: MIND MAPS COMPONENTS] ---
    private SideNavButton navMindMapsBtn;
    private JButton generateMapBtn;
    private JButton exportPngBtn;
    private JButton exportPdfBtn;
    private JButton addNodeBtn;
    private JButton deleteNodeBtn;
    private JButton editNodeBtn;
    private MindMapCanvas mindMapCanvas;
    private MindMap currentMindMap;
    private JTextField mapTitleField;

    // --- [SCREEN 5: FOCUS MODE COMPONENTS] ---
    private SideNavButton navFocusBtn;
    private javax.swing.JPanel focusDialPanel;
    private javax.swing.JLabel focusTimeLabel;
    private javax.swing.JLabel focusPhaseLabel;
    private javax.swing.JLabel focusSessionLabel;
    private javax.swing.JLabel focusTaskLabel;
    private javax.swing.JButton focusStartBtn;
    private javax.swing.JButton focusPauseBtn;
    private javax.swing.JButton focusResetBtn;
    private javax.swing.JButton focusSkipBtn;
    private javax.swing.JToggleButton focusSoundToggle;
    private javax.swing.JLabel focusStatsSessionsLabel;
    private javax.swing.JLabel focusStatsTimeLabel;
    private javax.swing.JLabel focusStatsBreaksLabel;
    private javax.swing.JProgressBar focusDailyBar;
    private javax.swing.JTextField focusStudyField;
    private javax.swing.JTextField focusBreakField;
    private int focusStudyMinutes = 25;
    private int focusBreakMinutes = 5;
    // Sidebar mini timer state.
    private javax.swing.JPanel focusMiniPanel;
    private javax.swing.JLabel focusMiniTimeLabel;
    private javax.swing.JLabel focusMiniPhaseLabel;
    private boolean focusMiniFlicker;   // break ended -> flicker until clicked
    private boolean focusMiniFlickerOn;
    private transient javax.swing.Timer focusFlickerTimer;
    // Pomodoro engine: wall-clock based, drift-free.
    private transient javax.swing.Timer focusTick;
    private long focusPhaseEndMillis;      // wall-clock end of current phase
    private long focusPhaseTotalMillis;    // total duration of current phase
    private long focusPauseAccum;          // accumulated pause offset
    private long focusPausedAt;            // wall-clock when paused
    private boolean focusRunning;
    private boolean focusPaused;
    private int focusPhase;                // 0=study 1=short break 2=long break
    private int focusSessionNumber = 1;
    private int focusCompletedSessions;
    private int focusBreaksTaken;
    private long focusTotalFocusMillis;

    // --- [SCREEN 3: FLASHCARDS COMPONENTS] ---
    private SideNavButton navFlashcardsBtn;
    private JTextField flashcardCountField;
    private int flashcardCountValue = 10;
    private JButton generateFlashcardsBtn;
    private JLabel flashcardProgressLabel;
    private JProgressBar flashcardProgressBar;
    private JPanel flashcardFacePanel;
    private JLabel flashcardFaceLabel;
    private AIService.Flashcard[] flashcardDeck = new AIService.Flashcard[0];
    private int currentFlashcardIndex = 0;
    private boolean flashcardShowingBack = false;
    private JButton flipCardBtn;
    private JButton prevCardBtn;
    private JButton nextCardBtn;
    private JLabel deckSummaryLabel;

    // Fullscreen expansion for the feature boxes.
    private FeatureExpander featureExpander;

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
        setMinimumSize(new Dimension(1080, 720));
        setLocationRelativeTo(null);
        getContentPane().setBackground(theme.bgPage);
        setLayout(new BorderLayout());
    }

    private void initSidebarNavigation() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 14));
        tagPanel(sidebar, "sidebar");
        sidebar.setBackground(theme.sidebar);
        sidebar.setPreferredSize(new Dimension(232, 700));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 16, 14));

        // --- Brand: white text so it stays readable on the tinted sidebar. ---
        JPanel brand = new JPanel(new BorderLayout(11, 0));
        brand.setOpaque(false);
        RoundedPanel badge = new RoundedPanel(new BorderLayout(), 14, false);
        tagPanel(badge, "accent");
        badge.setBackground(theme.accent);
        badge.setPreferredSize(new Dimension(42, 42));
        JLabel badgeGlyph = new JLabel("AI", SwingConstants.CENTER);
        badgeGlyph.setFont(uiFont(Font.BOLD, 14));
        badgeGlyph.setForeground(Color.WHITE);
        badge.add(badgeGlyph, BorderLayout.CENTER);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandLabel = new JLabel("Study Assistant");
        brandLabel.setFont(uiFont(Font.BOLD, 15));
        brandLabel.setForeground(Color.WHITE);
        brandLabel.putClientProperty("fgFixed", Boolean.TRUE);
        JLabel brandSubtitle = new JLabel("AI-Powered Learning Studio");
        brandSubtitle.setFont(uiFont(Font.BOLD, 10));
        brandSubtitle.setForeground(blend(theme.sidebar, Color.WHITE, 0.75f));
        brandSubtitle.putClientProperty("fgFixed", Boolean.TRUE);
        brandSubtitle.putClientProperty("fgFixedWhite", Boolean.TRUE);
        brandText.add(brandLabel);
        brandText.add(Box.createVerticalStrut(3));
        brandText.add(brandSubtitle);

        brand.add(badge, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);

        // --- WORKSPACE: two big full-width rectangles ---
        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        JLabel navCaption = new JLabel("WORKSPACE");
        navCaption.setFont(uiFont(Font.BOLD, 11));
        navCaption.setForeground(Color.WHITE);
        navCaption.putClientProperty("fgFixed", Boolean.TRUE);
        navCaption.putClientProperty("fgFixedWhite", Boolean.TRUE);
        navCaption.setBorder(BorderFactory.createEmptyBorder(0, 4, 9, 0));
        navCaption.setAlignmentX(Component.LEFT_ALIGNMENT);

        navSummarizeBtn = createNavButton("Summarize & Extract", GlyphIcon.Kind.HOUSE);
        navQuizBtn = createNavButton("Quizzes", GlyphIcon.Kind.CHAT);
        navFlashcardsBtn = createNavButton("Flashcards", GlyphIcon.Kind.CARDS);
        navMindMapsBtn = createNavButton("Mind Maps", GlyphIcon.Kind.WAND);
        navFocusBtn = createNavButton("Focus Mode", GlyphIcon.Kind.SUN);
        navSummarizeBtn.addActionListener(e -> switchScreen("SUMMARIZE"));
        navQuizBtn.addActionListener(e -> switchScreen("QUIZ"));
        navFlashcardsBtn.addActionListener(e -> switchScreen("FLASHCARDS"));
        navMindMapsBtn.addActionListener(e -> switchScreen("MINDMAPS"));
        navFocusBtn.addActionListener(e -> switchScreen("FOCUS"));

        navigation.add(navCaption);
        navigation.add(navSummarizeBtn);
        navigation.add(Box.createVerticalStrut(8));
        navigation.add(navQuizBtn);
        navigation.add(Box.createVerticalStrut(8));
        navigation.add(navFlashcardsBtn);
        navigation.add(Box.createVerticalStrut(8));
        navigation.add(navMindMapsBtn);
        navigation.add(Box.createVerticalStrut(8));
        navigation.add(navFocusBtn);

        // --- SETTINGS: white card with gear header + sun/moon toggles. ---
        RoundedPanel settingsCard = new RoundedPanel(new BorderLayout(0, 12), 16, false);
        settingsCard.setBackground(Color.WHITE);
        settingsCard.setShadow(false);
        settingsCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel settingsHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        settingsHeader.setOpaque(false);
        settingsHeader.add(new JLabel(new GlyphIcon(GlyphIcon.Kind.GEAR, 16, theme.textPrimary)));
        JLabel settingsCaption = new JLabel("Settings");
        settingsCaption.setFont(uiFont(Font.BOLD, 14));
        settingsCaption.setForeground(theme.textPrimary);
        settingsHeader.add(settingsCaption);

        // Row 1: sun/moon pill toggles.
        JPanel modeRow = new JPanel(new GridLayout(1, 2, 8, 0));
        modeRow.setOpaque(false);
        modeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        lightBtn = new ThemeToggleButton("Light", GlyphIcon.Kind.SUN);
        darkBtn = new ThemeToggleButton("Dark", GlyphIcon.Kind.MOON);
        lightBtn.setSelected(!darkMode);
        darkBtn.setSelected(darkMode);
        lightBtn.addActionListener(e -> applyTheme(false, accentIndex));
        darkBtn.addActionListener(e -> applyTheme(true, accentIndex));
        modeRow.add(lightBtn);
        modeRow.add(darkBtn);

        // Row 2: six accent swatches in two tidy rows of three.
        JPanel swatchGrid = new JPanel(new GridLayout(2, 3, 10, 8));
        swatchGrid.setOpaque(false);
        accentSwatches = new AccentSwatchButton[ACCENT_CHOICES.length];
        for (int i = 0; i < ACCENT_CHOICES.length; i++) {
            final int idx = i;
            AccentSwatchButton swatch = new AccentSwatchButton(ACCENT_CHOICES[i], ACCENT_NAMES[i]);
            swatch.setSelected(i == accentIndex);
            swatch.addActionListener(e -> applyTheme(darkMode, idx));
            accentSwatches[i] = swatch;
            swatchGrid.add(swatch);
        }

        // Row 3: API key, full width.
        setApiKeyBtn = new RoundedButton("Set API Key", BtnStyle.SIDEBAR);
        setApiKeyBtn.setFont(uiFont(Font.BOLD, 13));
        setApiKeyBtn.setHorizontalAlignment(SwingConstants.LEFT);
        setApiKeyBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        setApiKeyBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        setApiKeyBtn.addActionListener(e -> promptAndSaveApiKey());

        settingsCard.add(settingsHeader, BorderLayout.NORTH);
        settingsCard.add(modeRow, BorderLayout.CENTER);
        settingsCard.add(swatchGrid, BorderLayout.SOUTH);

        JPanel settingsStack = new JPanel();
        settingsStack.setOpaque(false);
        settingsStack.setLayout(new BoxLayout(settingsStack, BoxLayout.Y_AXIS));
        settingsCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        settingsStack.add(settingsCard);
        settingsStack.add(Box.createVerticalStrut(10));
        setApiKeyBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        settingsStack.add(setApiKeyBtn);

        // v1.0 footer with a small heart.
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        footer.add(new JLabel(new GlyphIcon(GlyphIcon.Kind.HEART, 14, Color.decode("#E85D75"))));
        JLabel versionLabel = new JLabel("v1.0");
        versionLabel.setFont(uiFont(Font.BOLD, 12));
        versionLabel.setForeground(Color.WHITE);
        versionLabel.putClientProperty("fgFixed", Boolean.TRUE);
        footer.add(versionLabel);
        settingsStack.add(footer);

        JPanel centerNav = new JPanel(new BorderLayout());
        centerNav.setOpaque(false);
        centerNav.setBorder(BorderFactory.createEmptyBorder(4, 0, 6, 0));
        centerNav.add(navigation, BorderLayout.NORTH);

        JPanel southStack = new JPanel();
        southStack.setOpaque(false);
        southStack.setLayout(new BoxLayout(southStack, BoxLayout.Y_AXIS));
        JPanel miniWrapper = new JPanel(new BorderLayout());
        miniWrapper.setOpaque(false);
        miniWrapper.add(buildSidebarMiniTimer(), BorderLayout.CENTER);
        miniWrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        miniWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        southStack.add(miniWrapper);
        southStack.add(Box.createVerticalStrut(10));
        settingsStack.setAlignmentX(Component.LEFT_ALIGNMENT);
        southStack.add(settingsStack);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(centerNav, BorderLayout.CENTER);
        sidebar.add(southStack, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.WEST);
    }

    // Compact always-visible timer chip: 00:00 when idle, live countdown when
    // the Focus Mode timer runs. Flickers after a break ends until clicked.
    private JPanel buildSidebarMiniTimer() {
        focusMiniPanel = new JPanel(new BorderLayout(0, 3)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth();
                int height = getHeight();
                Color fill = focusMiniFlicker && focusMiniFlickerOn
                        ? theme.accent : theme.navFill;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, Math.max(0, width - 1),
                        Math.max(0, height - 1), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        focusMiniPanel.setOpaque(false);
        focusMiniPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        focusMiniPanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        focusMiniPanel.setToolTipText("Focus Mode timer - click to dismiss the reminder");

        focusMiniTimeLabel = new JLabel("00:00", SwingConstants.CENTER);
        focusMiniTimeLabel.setFont(uiFont(Font.BOLD, 22));
        focusMiniTimeLabel.setForeground(theme.textPrimary);
        focusMiniPhaseLabel = new JLabel("FOCUS", SwingConstants.CENTER);
        focusMiniPhaseLabel.setFont(uiFont(Font.BOLD, 10));
        focusMiniPhaseLabel.setForeground(theme.textMuted);

        focusMiniPanel.add(focusMiniTimeLabel, BorderLayout.CENTER);
        focusMiniPanel.add(focusMiniPhaseLabel, BorderLayout.SOUTH);
        focusMiniPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // Always open the Focus Mode page; clicking also clears any
                // break-over flicker since the user has seen the reminder.
                if (focusMiniFlicker) {
                    stopMiniFlicker();
                }
                switchScreen("FOCUS");
            }
        });
        return focusMiniPanel;
    }

    private void updateMiniTimer() {
        if (focusMiniTimeLabel == null) {
            return;
        }
        if (focusRunning || focusPaused) {
            focusMiniTimeLabel.setText(formatFocusClock(focusRemainingMillis()));
            focusMiniPhaseLabel.setText(focusPhase == 0 ? "FOCUS"
                    : (focusPhase == 1 ? "SHORT BREAK" : "LONG BREAK"));
        } else if (!focusMiniFlicker) {
            focusMiniTimeLabel.setText("00:00");
            focusMiniPhaseLabel.setText("FOCUS");
        }
        focusMiniPanel.repaint();
    }

    // Flicker loop: toggles the chip colour every ~450ms until dismissed.
    private void startMiniFlicker() {
        focusMiniFlicker = true;
        focusMiniFlickerOn = true;
        javax.swing.Timer flicker = new javax.swing.Timer(450, e -> {
            focusMiniFlickerOn = !focusMiniFlickerOn;
            if (focusMiniPanel != null) {
                focusMiniPanel.repaint();
            }
        });
        flicker.start();
        focusFlickerTimer = flicker;
        updateMiniTimer();
        focusMiniPhaseLabel.setText("BREAK OVER!");
        focusMiniPhaseLabel.setForeground(Color.WHITE);
    }

    private void stopMiniFlicker() {
        focusMiniFlicker = false;
        focusMiniFlickerOn = false;
        if (focusFlickerTimer != null) {
            focusFlickerTimer.stop();
            focusFlickerTimer = null;
        }
        if (focusMiniPhaseLabel != null) {
            focusMiniPhaseLabel.setForeground(theme.textMuted);
        }
        updateMiniTimer();
    }

    // Applies light/dark + accent and recolours the whole UI live.
    private void applyTheme(boolean dark, int accentIdx) {
        darkMode = dark;
        accentIndex = Math.max(0, Math.min(ACCENT_CHOICES.length - 1, accentIdx));
        theme = new Theme(darkMode, ACCENT_CHOICES[accentIndex]);

        lightBtn.setSelected(!darkMode);
        darkBtn.setSelected(darkMode);
        for (int i = 0; i < accentSwatches.length; i++) {
            accentSwatches[i].setSelected(i == accentIndex);
        }

        getContentPane().setBackground(theme.bgPage);
        applyThemeToTree(getContentPane());
        if (featureExpander != null) {
            featureExpander.retheme();
        }
        if (optionButtons != null) {
            resetOptionColors();
        }
        // Full repaint is required: many labels hold colours set at construction
        // time, and dialog borders only re-render on a fresh paint pass.
        revalidate();
        repaint();
        // Give text components one more repaint pass after layout settles so
        // foregrounds set during construction are guaranteed to refresh.
        SwingUtilities.invokeLater(() -> {
            applyThemeToTree(getContentPane());
            repaint();
        });
    }

    // Recolours plain Swing widgets that carry explicit colours; custom painted
    // components already resolve from `theme` at paint time.
    private void applyThemeToTree(Component c) {
        // Give labels without an explicit fgRole the body colour so theme
        // switches recolour them; anything special opts in via themedLabel.
        if (c instanceof JLabel) {
            JLabel label = (JLabel) c;
            if (Boolean.TRUE.equals(label.getClientProperty("fgFixed"))) {
                // Sidebar-fixed labels stay white on the blue sidebar.
                label.setForeground(Color.WHITE);
            } else {
                Object role = label.getClientProperty("fgRole");
                if ("primary".equals(role)) {
                    label.setForeground(theme.textPrimary);
                } else if ("muted".equals(role)) {
                    label.setForeground(theme.textMuted);
                } else {
                    label.setForeground(theme.textBody);
                }
            }
        } else if (c instanceof JTextComponent) {
            JTextComponent t = (JTextComponent) c;
            t.setBackground(theme.fieldFill);
            t.setForeground(theme.textBody);
            t.setCaretColor(theme.textPrimary);
            t.setSelectionColor(theme.accentTintDeep);
            t.setSelectedTextColor(theme.textPrimary);
        } else if (c instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) c;
            // Match pane + viewport + corners so the box bottom edge never
            // shows a foreign colour under the rounded border.
            sp.setBackground(theme.fieldFill);
            sp.getViewport().setBackground(
                    "card".equals(sp.getClientProperty("viewportKind")) ? theme.card : theme.fieldFill);
            sp.getVerticalScrollBar().setBackground(theme.fieldFill);
            sp.getHorizontalScrollBar().setBackground(theme.fieldFill);
        } else if (c instanceof JProgressBar) {
            JProgressBar p = (JProgressBar) c;
            p.setForeground(theme.accent);
            p.setBackground(theme.accentTint);
        } else if (c instanceof JPanel) {
            JPanel panel = (JPanel) c;
            String kind = (String) panel.getClientProperty("panelKind");
            if (panel.isOpaque() || kind != null) {
                if ("sidebar".equals(kind)) {
                    panel.setBackground(theme.sidebar);
                } else if ("page".equals(kind)) {
                    panel.setBackground(theme.bgPage);
                } else if ("settingsCard".equals(kind)) {
                    panel.setBackground(theme.navFill);
                } else if ("accentTintDeep".equals(kind)) {
                    panel.setBackground(theme.accentTintDeep);
                } else if ("accent".equals(kind)) {
                    panel.setBackground(theme.accent);
                } else if ("accentTint".equals(kind)) {
                    panel.setBackground(theme.accentTint);
                } else if ("card".equals(kind)) {
                    panel.setBackground(theme.card);
                }
            }
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                applyThemeToTree(child);
            }
        }
    }

    private static void tagPanel(JPanel panel, String kind) {
        panel.putClientProperty("panelKind", kind);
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
        if (generateFlashcardsBtn != null) {
            generateFlashcardsBtn.setEnabled(!busy);
            generateFlashcardsBtn.setText(busy ? "Generating..." : "Generate Flashcards");
        }
        if (explainAnswerBtn != null) {
            explainAnswerBtn.setEnabled(!busy);
        }
        if (askExplanationFollowUpBtn != null) {
            askExplanationFollowUpBtn.setEnabled(!busy);
        }
        if (askKeywordBtn != null) {
            askKeywordBtn.setEnabled(!busy);
            askKeywordBtn.setText(busy ? "..." : "Ask");
        }
        if (askAiBtn != null) {
            askAiBtn.setEnabled(!busy);
            askAiBtn.setText(busy ? "..." : "Ask AI");
        }
        if (busy && statusHint != null && quizProgressLabel != null) {
            quizProgressLabel.setText(statusHint);
        }
    }

    private void promptAndSaveApiKey() {
        AIHelper.ProviderConfig cfg = AIHelper.ProviderConfig.load();

        // Provider presets: any OpenAI-compatible endpoint works via custom.
        String[][] presets = {
                {"Gemini (Google)", AIHelper.PROVIDER_GEMINI,
                        "https://generativelanguage.googleapis.com", "gemini-3.5-flash-lite"},
                {"ILMU API", AIHelper.PROVIDER_OPENAI_COMPATIBLE,
                        "https://api.ilmu.ai", "ilmu-glm-5.3"},
                {"OpenAI", AIHelper.PROVIDER_OPENAI_COMPATIBLE,
                        "https://api.openai.com", "gpt-4o-mini"},
                {"Groq", AIHelper.PROVIDER_OPENAI_COMPATIBLE,
                        "https://api.groq.com", "llama-3.1-8b-instant"},
                {"OpenRouter", AIHelper.PROVIDER_OPENAI_COMPATIBLE,
                        "https://openrouter.ai", "openrouter/auto"},
                {"Mistral", AIHelper.PROVIDER_OPENAI_COMPATIBLE,
                        "https://api.mistral.ai", "mistral-small-latest"},
                {"Custom (OpenAI-compatible)", AIHelper.PROVIDER_OPENAI_COMPATIBLE,
                        "", ""}
        };

        javax.swing.JComboBox<String> providerCombo = new javax.swing.JComboBox<>();
        for (String[] preset : presets) {
            providerCombo.addItem(preset[0]);
        }
        // Select the preset matching the saved config (custom if no match).
        int matchIdx = presets.length - 1;
        for (int i = 0; i < presets.length - 1; i++) {
            if (presets[i][1].equals(cfg.provider) && presets[i][2].equals(cfg.baseUrl)) {
                matchIdx = i;
                break;
            }
        }
        providerCombo.setSelectedIndex(matchIdx);

        JTextField baseUrlField = new JTextField(matchIdx == presets.length - 1
                ? cfg.baseUrl : presets[matchIdx][2], 34);
        JTextField modelField = new JTextField(matchIdx == presets.length - 1
                ? cfg.model : presets[matchIdx][3], 34);
        JPasswordField keyField = new JPasswordField(cfg.apiKey, 34);
        keyField.setEchoChar('*');

        // Preset selection auto-fills endpoint + model; custom keeps editable.
        providerCombo.addActionListener(e -> {
            int idx = providerCombo.getSelectedIndex();
            if (idx >= 0 && idx < presets.length - 1) {
                baseUrlField.setText(presets[idx][2]);
                modelField.setText(presets[idx][3]);
            } else {
                baseUrlField.setText(cfg.baseUrl);
                modelField.setText(cfg.model);
            }
        });

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JLabel("AI provider:"));
        panel.add(providerCombo);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("API base URL:"));
        panel.add(baseUrlField);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Model name:"));
        panel.add(modelField);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("API key (saved locally to ai_config.txt):"));
        panel.add(keyField);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Configure AI Provider",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result == JOptionPane.OK_OPTION) {
            String enteredKey = new String(keyField.getPassword()).trim();
            if (enteredKey.isEmpty()) {
                showErrorAlert("Invalid API Key", "API key cannot be empty.");
                return;
            }
            int idx = providerCombo.getSelectedIndex();
            String provider = (idx >= 0 && idx < presets.length - 1
                    && presets[idx][1].equals(AIHelper.PROVIDER_GEMINI))
                    ? AIHelper.PROVIDER_GEMINI
                    : AIHelper.PROVIDER_OPENAI_COMPATIBLE;
            String baseUrl = baseUrlField.getText().trim();
            String model = modelField.getText().trim();
            if (AIHelper.PROVIDER_OPENAI_COMPATIBLE.equals(provider)
                    && (baseUrl.isEmpty() || model.isEmpty())) {
                showErrorAlert("Missing Details",
                        "Custom providers need both an API base URL and a model name.");
                return;
            }
            AIHelper.ProviderConfig toSave = new AIHelper.ProviderConfig(
                    provider, baseUrl, model, enteredKey);
            try {
                toSave.save();
                // Refresh the live service so the new provider is used immediately.
                aiService.refreshProvider();
                JOptionPane.showMessageDialog(
                        this,
                        "Provider saved:\n" + baseUrl
                                + "\nModel: " + toSave.model
                                + "\nAI features will use it automatically.",
                        "AI Provider Saved",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException ex) {
                showErrorAlert("Save Error", "Failed to save provider settings: " + ex.getMessage());
            }
        }
    }

    private SideNavButton createNavButton(String label, GlyphIcon.Kind kind) {
        SideNavButton btn = new SideNavButton(label, kind);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setPreferredSize(new Dimension(198, 64));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        btn.setMinimumSize(new Dimension(160, 64));
        return btn;
    }

    private void switchScreen(String screenName) {
        cardLayout.show(contentCards, screenName);
        boolean summarize = "SUMMARIZE".equals(screenName);
        boolean quiz = "QUIZ".equals(screenName);
        boolean flashcards = "FLASHCARDS".equals(screenName);
        navSummarizeBtn.setActive(summarize);
        navQuizBtn.setActive(quiz);
        navFlashcardsBtn.setActive(flashcards);
        navMindMapsBtn.setActive("MINDMAPS".equals(screenName));
        navFocusBtn.setActive("FOCUS".equals(screenName));
        if (quiz || flashcards) refreshQuizTextWrapping();
    }

    private void initScreens() {
        cardLayout = new CardLayout();
        contentCards = new JPanel(cardLayout);
        tagPanel(contentCards, "page");
        contentCards.setBackground(theme.bgPage);
        contentCards.add(buildSummarizeScreen(), "SUMMARIZE");
        contentCards.add(buildQuizScreen(), "QUIZ");
        contentCards.add(buildFlashcardsScreen(), "FLASHCARDS");
        contentCards.add(buildMindMapsScreen(), "MINDMAPS");
        contentCards.add(buildFocusScreen(), "FOCUS");
        add(contentCards, BorderLayout.CENTER);
    }

    private JPanel buildSummarizeScreen() {
        JPanel screen = new PagePanel(new BorderLayout(0, 22));
        screen.setBorder(BorderFactory.createEmptyBorder(30, 34, 30, 34));
        screen.add(buildScreenHeader(
                "Summarize & Extract",
                "Turn lecture notes into clear summaries, key terms and explanations you can study from."),
                BorderLayout.NORTH);

        featureExpander = new FeatureExpander(this);

        // ---------- Left: study material input ----------
        RoundedPanel inputCard = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        inputCard.setLayout(new BorderLayout(0, 18));

        JPanel inputHeader = new JPanel(new BorderLayout(0, 6));
        inputHeader.setOpaque(false);
        JPanel inputTitleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        inputTitleRow.setOpaque(false);
        // Blue rounded doc badge like the reference.
        RoundedPanel docBadge = new RoundedPanel(new BorderLayout(), 10, false);
        docBadge.setBackground(theme.accent);
        docBadge.setPreferredSize(new Dimension(34, 34));
        docBadge.setMaximumSize(new Dimension(34, 34));
        JLabel docGlyph = new JLabel(new GlyphIcon(GlyphIcon.Kind.DOC, 17, Color.WHITE));
        docGlyph.setHorizontalAlignment(SwingConstants.CENTER);
        docBadge.add(docGlyph, BorderLayout.CENTER);
        inputTitleRow.add(docBadge);
        inputTitleRow.add(sectionTitle("Study Material"));
        inputHeader.add(inputTitleRow, BorderLayout.NORTH);
        inputHeader.add(themedLabel("Paste your notes or drag a file into the box below.", Font.BOLD, 13, "muted"), BorderLayout.CENTER);

        noteTitleField = new JTextField("Lecture Note 1");
        noteTitleField.setFont(uiFont(Font.PLAIN, 15));
        noteTitleField.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        noteTitleField.setToolTipText("Give this set of notes a short title");
        JPanel titleFieldWrapper = new JPanel(new BorderLayout());
        titleFieldWrapper.setOpaque(false);
        titleFieldWrapper.setBorder(new ThemeLineBorder(1, CONTROL_ARC));
        titleFieldWrapper.add(noteTitleField, BorderLayout.CENTER);

        JPanel titleBlock = new JPanel(new BorderLayout(0, 7));
        titleBlock.setOpaque(false);
        titleBlock.add(fieldCaption("TOPIC / NOTE TITLE"), BorderLayout.NORTH);
        titleBlock.add(titleFieldWrapper, BorderLayout.CENTER);

        rawNotesArea = new JTextArea();
        rawNotesArea.setFont(uiFont(Font.PLAIN, 15));
        rawNotesArea.setLineWrap(true);
        rawNotesArea.setWrapStyleWord(true);
        rawNotesArea.setBorder(BorderFactory.createEmptyBorder(14, 15, 14, 15));
        rawNotesArea.setToolTipText("Paste notes here, or drag and drop a .txt, .md, .docx, .pptx or .pdf file");
        JScrollPane notesScrollPane = new JScrollPane(rawNotesArea);
        notesScrollPane.setBorder(new ThemeLineBorder(1, 16));
        notesScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        notesScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(notesScrollPane);
        setupFileDragAndDrop(rawNotesArea, notesScrollPane);

        JPanel notesHeader = new JPanel(new BorderLayout());
        notesHeader.setOpaque(false);
        notesHeader.add(fieldCaption("YOUR NOTES"), BorderLayout.WEST);
        notesHeader.add(themedLabel("Drop .txt   .md   .docx   .pptx   .pdf", Font.PLAIN, 12, "muted"), BorderLayout.EAST);

        JPanel notesBlock = new JPanel(new BorderLayout(0, 8));
        notesBlock.setOpaque(false);
        notesBlock.add(notesHeader, BorderLayout.NORTH);
        notesBlock.add(notesScrollPane, BorderLayout.CENTER);

        JPanel fieldStack = new JPanel(new BorderLayout(0, 18));
        fieldStack.setOpaque(false);
        fieldStack.add(titleBlock, BorderLayout.NORTH);
        fieldStack.add(notesBlock, BorderLayout.CENTER);

        JButton importFileBtn = new RoundedButton("Import File", BtnStyle.NEUTRAL);
        importFileBtn.setIcon(new GlyphIcon(GlyphIcon.Kind.UPLOAD, 15, theme.textPrimary));
        importFileBtn.addActionListener(e -> handleImportNotesFile());
        generateSummaryBtn = new RoundedButton("Generate Notes", BtnStyle.PRIMARY);
        generateSummaryBtn.setIcon(new GlyphIcon(GlyphIcon.Kind.WAND, 15, Color.WHITE));
        generateSummaryBtn.addActionListener(e -> handleGenerateSummary());
        JPanel actions = new JPanel(new GridLayout(1, 2, 14, 0));
        actions.setOpaque(false);
        actions.add(importFileBtn);
        actions.add(generateSummaryBtn);

        inputCard.add(inputHeader, BorderLayout.NORTH);
        inputCard.add(fieldStack, BorderLayout.CENTER);
        inputCard.add(actions, BorderLayout.SOUTH);

        // ---------- Right: three feature boxes, each expandable ----------
        summaryOutputArea = createReadOnlyOutputArea("Summary");
        keyPointsOutputArea = createReadOnlyOutputArea("Important Concepts");
        keywordExplanationArea = createReadOnlyOutputArea("Keyword Tutor");
        askAiAnswerArea = createReadOnlyOutputArea("Ask AI");

        keywordQuestionField = themedTextField(
                "Ask a follow-up question about the selected keyword and press Enter");
        askAiQuestionField = themedTextField(
                "Ask anything about your notes - a page, a paragraph, or one line");

        askAiBtn = new RoundedButton("Ask AI", BtnStyle.PRIMARY);
        askAiBtn.addActionListener(e -> handleAskAiAboutNotes());
        askAiQuestionField.addActionListener(e -> handleAskAiAboutNotes());

        askKeywordBtn = new RoundedButton("Ask", BtnStyle.PRIMARY);
        askKeywordBtn.addActionListener(e -> handleAskKeywordFollowUp());
        keywordQuestionField.addActionListener(e -> handleAskKeywordFollowUp());

        JPanel outputColumn = new JPanel(new GridLayout(3, 1, 0, 18));
        outputColumn.setOpaque(false);
        outputColumn.add(buildStudyOverviewCard());
        outputColumn.add(buildKeywordTutorCard());
        outputColumn.add(buildAskAiCard());

        JScrollPane outputScroll = new JScrollPane(outputColumn);
        outputScroll.setBorder(null);
        outputScroll.setOpaque(false);
        outputScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        outputScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(outputScroll);

        JSplitPane workspace = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, inputCard, outputScroll);
        workspace.setResizeWeight(0.44);
        workspace.setDividerSize(24);
        workspace.setBorder(null);
        workspace.setBackground(theme.bgPage);
        workspace.setOpaque(false);
        workspace.setContinuousLayout(true);
        // Keep both sides wide enough that headers (and their Full screen
        // buttons) can never be squeezed away by dragging the divider.
        inputCard.setMinimumSize(new Dimension(360, 480));
        outputScroll.setMinimumSize(new Dimension(420, 480));
        // Clean accent divider line instead of the default dotted grip.
        SlimSplitLineUI.install(workspace);
        // Hard clamp: no matter how the divider is dragged, the right column
        // must always fit the card header (title + Full screen button), and
        // the left column must fit the action buttons. Minimum sizes alone
        // can be violated on small windows, so the position is re-clamped.
        workspace.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, evt -> {
            int total = workspace.getWidth() - workspace.getDividerSize();
            if (total <= 0) {
                return;
            }
            int maxLeft = total - outputScroll.getMinimumSize().width;
            int minLeft = inputCard.getMinimumSize().width;
            if (maxLeft < minLeft) {
                // Window too small for both minimums: keep the input visible
                // but guarantee at least the header width on the right.
                maxLeft = Math.max(0, total - 320);
                minLeft = Math.min(minLeft, maxLeft);
            }
            int location = workspace.getDividerLocation();
            if (location < minLeft) {
                workspace.setDividerLocation(minLeft);
            } else if (location > maxLeft) {
                workspace.setDividerLocation(maxLeft);
            }
        });
        workspace.addComponentListener(new ComponentAdapter() {
            private boolean dividerPlaced = false;

            @Override
            public void componentResized(ComponentEvent e) {
                if (!dividerPlaced && workspace.getWidth() > 240) {
                    workspace.setDividerLocation(0.44);
                    dividerPlaced = true;
                }
                // Re-clamp after window resizes too, so the right column never
                // ends up too narrow for the Full screen button.
                int total = workspace.getWidth() - workspace.getDividerSize();
                if (total > 0) {
                    int maxLeft = total - outputScroll.getMinimumSize().width;
                    if (workspace.getDividerLocation() > maxLeft) {
                        workspace.setDividerLocation(Math.max(0, maxLeft));
                    }
                }
            }
        });

        screen.add(workspace, BorderLayout.CENTER);
        return screen;
    }

    private JTextField themedTextField(String tooltip) {
        JTextField field = new JTextField();
        field.setFont(uiFont(Font.PLAIN, 14));
        field.setToolTipText(tooltip);
        return field;
    }

    // Header/subtitle labels wrap instead of forcing their preferred width on
    // the header panel, so the Full screen button beside them is never pushed
    // or clipped when the card narrows.
    private JLabel wrappingLabel(String text, int style, int size, String fgRole) {
        JLabel label = new JLabel("<html><body style='width:100%'>" + escapeHtml(text) + "</body></html>") {
            @Override
            public Dimension getPreferredSize() {
                // Let the label be as narrow as the layout wants it to be.
                Dimension d = super.getPreferredSize();
                return new Dimension(Math.min(d.width, 10000), d.height);
            }
        };
        label.putClientProperty("fgRole", fgRole);
        label.setFont(uiFont(style, size));
        if ("primary".equals(fgRole)) {
            label.setForeground(theme.textPrimary);
        } else {
            label.setForeground(theme.textMuted);
        }
        return label;
    }

    private JLabel themedLabel(String text, int style, int size, String fgRole) {
        JLabel label = new JLabel(text);
        label.setFont(uiFont(style, size));
        label.putClientProperty("fgRole", fgRole);
        if ("primary".equals(fgRole)) {
            label.setForeground(theme.textPrimary);
        } else if ("muted".equals(fgRole)) {
            label.setForeground(theme.textMuted);
        } else {
            label.setForeground(theme.textBody);
        }
        return label;
    }

    // Big box 3: free-form "Ask AI" about any part of the notes.
    private RoundedPanel buildAskAiCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        card.setLayout(new BorderLayout(0, 14));

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        // Title row: the expand button sits immediately right of the title.
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        RoundedPanel chatBadge = new RoundedPanel(new BorderLayout(), 10, false);
        chatBadge.setBackground(theme.accentTintDeep);
        chatBadge.setPreferredSize(new Dimension(30, 30));
        chatBadge.setMaximumSize(new Dimension(30, 30));
        JLabel chatGlyph = new JLabel(new GlyphIcon(GlyphIcon.Kind.CHAT, 15, darkMode ? theme.textPrimary : theme.accentDark));
        chatGlyph.setHorizontalAlignment(SwingConstants.CENTER);
        chatBadge.add(chatGlyph, BorderLayout.CENTER);
        titleRow.add(chatBadge);
        titleRow.add(sectionTitle("Ask AI"));
        JButton expandBtn = new ExpandButton();
        expandBtn.addActionListener(e -> featureExpander.toggle(card, "Ask AI"));
        titleRow.add(expandBtn);
        header.add(titleRow, BorderLayout.NORTH);
        header.add(wrappingLabel(
                "Ask about any page, paragraph or line you don't understand.",
                Font.PLAIN, 13, "muted"), BorderLayout.CENTER);

        JScrollPane answerScroll = new JScrollPane(askAiAnswerArea);
        answerScroll.setBorder(new ThemeLineBorder(1, 14));
        answerScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        answerScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(answerScroll);

        JPanel questionRow = new JPanel(new BorderLayout(10, 0));
        questionRow.setOpaque(false);
        JPanel fieldWrapper = new JPanel(new BorderLayout());
        fieldWrapper.setOpaque(false);
        fieldWrapper.setBorder(new ThemeLineBorder(1, CONTROL_ARC));
        askAiQuestionField.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        fieldWrapper.add(askAiQuestionField, BorderLayout.CENTER);
        questionRow.add(fieldWrapper, BorderLayout.CENTER);
        questionRow.add(askAiBtn, BorderLayout.EAST);

        card.add(header, BorderLayout.NORTH);
        card.add(answerScroll, BorderLayout.CENTER);
        card.add(questionRow, BorderLayout.SOUTH);
        return card;
    }

    // Big box 2: tappable keyword chips + tutor explanation with follow-ups.
    private RoundedPanel buildKeywordTutorCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        card.setLayout(new BorderLayout(0, 14));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        // Title row: the expand button sits immediately right of the title.
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        RoundedPanel capBadge = new RoundedPanel(new BorderLayout(), 10, false);
        capBadge.setBackground(theme.accentTintDeep);
        capBadge.setPreferredSize(new Dimension(30, 30));
        capBadge.setMaximumSize(new Dimension(30, 30));
        JLabel capGlyph = new JLabel(new GlyphIcon(GlyphIcon.Kind.CAP, 16, darkMode ? theme.textPrimary : theme.accentDark));
        capGlyph.setHorizontalAlignment(SwingConstants.CENTER);
        capBadge.add(capGlyph, BorderLayout.CENTER);
        titleRow.add(capBadge);
        titleRow.add(sectionTitle("Keyword Tutor"));
        JButton expandBtn = new ExpandButton();
        expandBtn.addActionListener(e -> featureExpander.toggle(card, "Keyword Tutor"));
        titleRow.add(expandBtn);
        header.add(titleRow, BorderLayout.NORTH);
        header.add(wrappingLabel(
                "Tap a keyword below, then ask me anything about it.",
                Font.PLAIN, 13, "muted"), BorderLayout.CENTER);

        keywordChipsPanel = new WrapLayoutPanel(FlowLayout.LEFT, 10, 10);
        keywordEmptyHint = themedLabel(
                "Keywords will appear here after you generate notes.",
                Font.ITALIC, 13, "muted");
        keywordEmptyHint.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 2));
        keywordChipsPanel.add(keywordEmptyHint);

        JPanel chipsBlock = new JPanel(new BorderLayout(0, 8));
        chipsBlock.setOpaque(false);
        chipsBlock.add(fieldCaption("KEY KEYWORDS - TAP ONE TO LEARN IT"), BorderLayout.NORTH);
        JScrollPane chipsScroll = new JScrollPane(keywordChipsPanel);
        chipsScroll.putClientProperty("viewportKind", "card");
        chipsScroll.setBorder(new ThemeLineBorder(1, 14));
        chipsScroll.setPreferredSize(new Dimension(400, 84));
        // Keyword chips stay a small strip: cap the height so BoxLayout sends
        // all leftover space to the explanation area instead.
        chipsScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        chipsBlock.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        chipsScroll.getHorizontalScrollBar().setPreferredSize(new Dimension(6, 6));
        chipsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        chipsScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        installSlimScrollBar(chipsScroll);
        chipsBlock.add(chipsScroll, BorderLayout.CENTER);

        JScrollPane explanationScroll = new JScrollPane(keywordExplanationArea);
        explanationScroll.setBorder(new ThemeLineBorder(1, 14));
        explanationScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        explanationScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(explanationScroll);
        // The explanation is the main content of this card; chips stay small.
        explanationScroll.setPreferredSize(new Dimension(400, 160));

        JPanel questionRow = new JPanel(new BorderLayout(10, 0));
        questionRow.setOpaque(false);
        JPanel fieldWrapper = new JPanel(new BorderLayout());
        fieldWrapper.setOpaque(false);
        fieldWrapper.setBorder(new ThemeLineBorder(1, CONTROL_ARC));
        keywordQuestionField.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        fieldWrapper.add(keywordQuestionField, BorderLayout.CENTER);
        questionRow.add(fieldWrapper, BorderLayout.CENTER);
        questionRow.add(askKeywordBtn, BorderLayout.EAST);

        // "Quick Tip!" callout band like the reference design.
        RoundedPanel quickTip = new RoundedPanel(new BorderLayout(10, 0), 14, false);
        quickTip.setBackground(theme.accentTint);
        quickTip.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        quickTip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        JPanel tipTextPanel = new JPanel(new BorderLayout(0, 3));
        tipTextPanel.setOpaque(false);
        JPanel tipTitleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        tipTitleRow.setOpaque(false);
        tipTitleRow.add(new JLabel(new GlyphIcon(GlyphIcon.Kind.SPARKLE, 14, darkMode ? theme.textPrimary : theme.accentDark)));
        JLabel tipTitle = themedLabel("Quick Tip!", Font.BOLD, 14, "primary");
        tipTitleRow.add(tipTitle);
        tipTextPanel.add(tipTitleRow, BorderLayout.NORTH);
        tipTextPanel.add(themedLabel(
                "Try asking: \"Explain the First Law simply\" or \"What is entropy?\"",
                Font.PLAIN, 13, "body"), BorderLayout.CENTER);
        quickTip.add(tipTextPanel, BorderLayout.CENTER);

        JPanel centerStack = new JPanel();
        centerStack.setOpaque(false);
        centerStack.setLayout(new BoxLayout(centerStack, BoxLayout.Y_AXIS));
        // Keyword chips take a small fixed strip; the explanation takes the rest.
        chipsBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerStack.add(chipsBlock);
        centerStack.add(Box.createVerticalStrut(10));
        quickTip.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerStack.add(quickTip);
        centerStack.add(Box.createVerticalStrut(10));
        explanationScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        // No glue, no fixed height: the explanation grows to fill the majority
        // of the card in both normal and fullscreen layouts.
        explanationScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        centerStack.add(explanationScroll);

        card.add(header, BorderLayout.NORTH);
        card.add(centerStack, BorderLayout.CENTER);
        card.add(questionRow, BorderLayout.SOUTH);
        return card;
    }

    // Big box 1: summary + important concepts.
    private RoundedPanel buildStudyOverviewCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        card.setLayout(new BorderLayout(0, 16));

        JPanel header = new JPanel(new BorderLayout(8, 4));
        header.setOpaque(false);
        // Title row: expand button right beside the title, star pill far right.
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        RoundedPanel overviewBadge = new RoundedPanel(new BorderLayout(), 10, false);
        overviewBadge.setBackground(theme.accentTintDeep);
        overviewBadge.setPreferredSize(new Dimension(30, 30));
        overviewBadge.setMaximumSize(new Dimension(30, 30));
        JLabel overviewGlyph = new JLabel(new GlyphIcon(GlyphIcon.Kind.CHART, 15,
                darkMode ? theme.textPrimary : theme.accentDark));
        overviewGlyph.setHorizontalAlignment(SwingConstants.CENTER);
        overviewBadge.add(overviewGlyph, BorderLayout.CENTER);
        titleRow.add(overviewBadge);
        titleRow.add(sectionTitle("Study Overview"));
        JButton expandBtn = new ExpandButton();
        expandBtn.addActionListener(e -> featureExpander.toggle(card, "Study Overview"));
        titleRow.add(expandBtn);
        // Yellow "Key Points" pill with a star, like the reference.
        RoundedPanel keyPointsPill = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 6, 3), 14, false);
        keyPointsPill.setBackground(theme.highlight);
        keyPointsPill.setPreferredSize(new Dimension(112, 26));
        JLabel pillGlyph = new JLabel(new GlyphIcon(GlyphIcon.Kind.STAR, 12, Color.WHITE));
        JLabel pillText = new JLabel("Key Points");
        pillText.setFont(uiFont(Font.BOLD, 12));
        pillText.setForeground(darkMode ? theme.textPrimary : Color.decode("#8A5B00"));
        keyPointsPill.add(pillGlyph);
        keyPointsPill.add(pillText);
        titleRow.add(keyPointsPill);
        header.add(titleRow, BorderLayout.NORTH);
        header.add(wrappingLabel("A clear overview of your notes.", Font.PLAIN, 13, "muted"), BorderLayout.CENTER);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        // Caption rows: capped height so BoxLayout cannot stretch them away
        // from their boxes when the card grows.
        JPanel summaryCaptionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        summaryCaptionRow.setOpaque(false);
        summaryCaptionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        summaryCaptionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        summaryCaptionRow.add(fieldCaption("SUMMARY"));
        body.add(summaryCaptionRow);
        body.add(Box.createVerticalStrut(8));
        body.add(createBareScrollPane(summaryOutputArea, 90));

        body.add(Box.createVerticalStrut(14));
        JPanel conceptsCaptionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        conceptsCaptionRow.setOpaque(false);
        conceptsCaptionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        conceptsCaptionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        conceptsCaptionRow.add(new JLabel(new GlyphIcon(GlyphIcon.Kind.BULB, 14, theme.highlight)));
        conceptsCaptionRow.add(fieldCaption("IMPORTANT CONCEPTS"));
        body.add(conceptsCaptionRow);
        body.add(Box.createVerticalStrut(8));
        body.add(createBareScrollPane(keyPointsOutputArea, 74));

        body.add(Box.createVerticalGlue());

        card.add(header, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JScrollPane createBareScrollPane(JTextArea area, int preferredHeight) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(new ThemeLineBorder(1, 14));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(scroll);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(400, preferredHeight));
        return scroll;
    }

    private void refreshKeywordChips(String[] keywords, int count) {
        if (keywordChipsPanel == null) {
            return;
        }
        keywordChipsPanel.removeAll();
        int safeCount = (keywords == null) ? 0 : Math.max(0, count);
        keywordChips = new KeywordChip[safeCount];
        if (safeCount == 0) {
            keywordChipsPanel.add(keywordEmptyHint);
        } else {
            for (int i = 0; i < safeCount; i++) {
                final String chipKeyword = keywords[i];
                KeywordChip chip = new KeywordChip(chipKeyword);
                chip.addActionListener(e -> selectKeyword(chipKeyword));
                keywordChips[i] = chip;
                keywordChipsPanel.add(chip);
            }
        }
        keywordChipsPanel.revalidate();
        keywordChipsPanel.repaint();
    }

    private void selectKeyword(String keyword) {
        selectedKeyword = keyword;
        if (keywordChips != null) {
            for (int i = 0; i < keywordChips.length; i++) {
                if (keywordChips[i] != null) {
                    keywordChips[i].setActive(keywordChips[i].getKeyword().equals(keyword));
                }
            }
        }
        setOutputText(keywordExplanationArea, "Loading explanation for '" + keyword + "'...");
        keywordQuestionField.setText("");
        handleExplainKeyword();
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
        final Border activeDropBorder = new ThemeLineBorder(2, 16, true);
        new DropTarget(targetArea, DnDConstants.ACTION_COPY, new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetDragEvent dtde) {
                if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    dtde.acceptDrag(DnDConstants.ACTION_COPY);
                    scrollPane.setBorder(activeDropBorder);
                    targetArea.setBackground(theme.accentTint);
                } else {
                    dtde.rejectDrag();
                }
            }
            @Override
            public void dragExit(DropTargetEvent dte) {
                scrollPane.setBorder(defaultBorder);
                targetArea.setBackground(theme.fieldFill);
            }
            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent dtde) {
                scrollPane.setBorder(defaultBorder);
                targetArea.setBackground(theme.fieldFill);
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


    // =====================================================================
    // SCREEN 4: MIND MAPS - generate, visualise, edit, save, export.
    // =====================================================================
    private JPanel buildMindMapsScreen() {
        JPanel screen = new PagePanel(new BorderLayout(0, 18));
        screen.setBorder(BorderFactory.createEmptyBorder(30, 34, 26, 34));
        screen.add(buildScreenHeader(
                "Mind Maps",
                "Turn your notes into a visual map of topics, branches and connections."),
                BorderLayout.NORTH);

        // ---------- Top bar: title + generate + saved maps ----------
        RoundedPanel topBar = new RoundedPanel(new BorderLayout(14, 0), CARD_ARC, true);
        topBar.setLayout(new BorderLayout(14, 0));
        topBar.setPreferredSize(new Dimension(400, 110));
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        JPanel leftControls = new JPanel();
        leftControls.setOpaque(false);
        leftControls.setLayout(new BoxLayout(leftControls, BoxLayout.Y_AXIS));
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        titleRow.add(themedLabel("Map title", Font.BOLD, 13, "muted"));
        mapTitleField = new JTextField("My Mind Map", 18);
        mapTitleField.setFont(uiFont(Font.PLAIN, 14));
        mapTitleField.setBorder(new ThemeLineBorder(1, CONTROL_ARC));
        mapTitleField.setPreferredSize(new Dimension(220, 36));
        titleRow.add(mapTitleField);
        JPanel sourceRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        sourceRow.setOpaque(false);
        sourceRow.add(themedLabel("Source: your notes on the Summarize screen (paste, import or drop them there)", Font.PLAIN, 12, "muted"));
        leftControls.add(titleRow);
        leftControls.add(sourceRow);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightControls.setOpaque(false);
        generateMapBtn = new RoundedButton("Generate Mind Map", BtnStyle.PRIMARY);
        generateMapBtn.setIcon(new GlyphIcon(GlyphIcon.Kind.WAND, 15, Color.WHITE));
        generateMapBtn.addActionListener(e -> handleGenerateMindMap());
        generateMapBtn.setPreferredSize(new Dimension(190, 60));
        rightControls.add(generateMapBtn);
        topBar.add(leftControls, BorderLayout.CENTER);
        topBar.add(rightControls, BorderLayout.EAST);

        // ---------- Toolbar: edit + save + export ----------
        RoundedPanel toolbar = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 10, 6), CARD_ARC, true);
        toolbar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 6));
        toolbar.setPreferredSize(new Dimension(400, 58));
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        addNodeBtn = new RoundedButton("Add Node", BtnStyle.NEUTRAL);
        addNodeBtn.addActionListener(e -> handleAddMindMapNode());
        deleteNodeBtn = new RoundedButton("Delete Node", BtnStyle.NEUTRAL);
        deleteNodeBtn.addActionListener(e -> handleDeleteMindMapNode());
        editNodeBtn = new RoundedButton("Edit Node", BtnStyle.NEUTRAL);
        editNodeBtn.addActionListener(e -> handleEditMindMapNode());
        exportPngBtn = new RoundedButton("Export PNG", BtnStyle.NEUTRAL);
        exportPngBtn.addActionListener(e -> handleExportMindMapPng());
        exportPdfBtn = new RoundedButton("Export PDF", BtnStyle.NEUTRAL);
        exportPdfBtn.addActionListener(e -> handleExportMindMapPdf());
        toolbar.add(addNodeBtn);
        toolbar.add(deleteNodeBtn);
        toolbar.add(editNodeBtn);
        toolbar.add(exportPngBtn);
        toolbar.add(exportPdfBtn);

        // ---------- Canvas ----------
        mindMapCanvas = new MindMapCanvas();
        mindMapCanvas.setBackground(theme.bgPage);

        JPanel canvasHolder = new JPanel(new BorderLayout());
        canvasHolder.setOpaque(false);
        canvasHolder.setBorder(new ThemeLineBorder(1, 18));
        canvasHolder.add(mindMapCanvas, BorderLayout.CENTER);

        VerticalStackPanel stack = new VerticalStackPanel();
        stack.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        addToStack(stack, topBar, 14);
        addToStack(stack, toolbar, 14);
        addToStack(stack, canvasHolder, 0);

        JScrollPane workScroll = new JScrollPane(stack);
        workScroll.setBorder(null);
        workScroll.setOpaque(false);
        workScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        workScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(workScroll);
        workScroll.getVerticalScrollBar().setUnitIncrement(28);

        screen.add(workScroll, BorderLayout.CENTER);
        return screen;
    }

    private void handleGenerateMindMap() {
        if (aiBusy) {
            return;
        }
        final String studyMaterial = rawNotesArea.getText();
        if (studyMaterial.trim().isEmpty()) {
            showErrorAlert("No Notes",
                    "Paste, import or drop your notes on the Summarize & Extract screen first.");
            return;
        }
        final String title = mapTitleField.getText().trim();
        setAiBusyState(true, "Building mind map...");
        generateMapBtn.setEnabled(false);
        new Thread(() -> {
            try {
                MindMap map = aiService.generateMindMap(
                        title.isEmpty() ? "My Mind Map" : title, studyMaterial);
                map.title = title.isEmpty() ? map.title : title;
                SwingUtilities.invokeLater(() -> {
                    currentMindMap = map;
                    mindMapCanvas.setMap(map);
                    setAiBusyState(false, null);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setAiBusyState(false, null);
                    showErrorAlert("Mind Map Error", ex.getMessage());
                });
            }
        }, "MindMapWorker").start();
    }

    private void handleAddMindMapNode() {
        if (currentMindMap == null || currentMindMap.root == null) {
            showErrorAlert("No Mind Map", "Generate a mind map first.");
            return;
        }
        MindMapNode target = mindMapCanvas.getSelectedNode();
        if (target == null) {
            showErrorAlert("No Node Selected", "Click a node on the canvas first, then Add Node.");
            return;
        }
        MindMapNode fresh = new MindMapNode("New idea");
        fresh.description = "";
        target.addChild(fresh);
        mindMapCanvas.relayout();
        mindMapCanvas.repaint();
    }

    private void handleDeleteMindMapNode() {
        if (currentMindMap == null || currentMindMap.root == null) {
            return;
        }
        MindMapNode target = mindMapCanvas.getSelectedNode();
        if (target == null) {
            showErrorAlert("No Node Selected", "Click a node on the canvas first, then Delete Node.");
            return;
        }
        if (target == currentMindMap.root) {
            showErrorAlert("Cannot Delete Root", "The central topic cannot be deleted.");
            return;
        }
        currentMindMap.root.removeChild(target);
        mindMapCanvas.setSelectedNode(null);
        mindMapCanvas.relayout();
        mindMapCanvas.repaint();
    }

    private void handleEditMindMapNode() {
        if (currentMindMap == null || currentMindMap.root == null) {
            return;
        }
        MindMapNode target = mindMapCanvas.getSelectedNode();
        if (target == null) {
            showErrorAlert("No Node Selected", "Click a node on the canvas first, then Edit Node.");
            return;
        }
        JTextField labelField = new JTextField(target.label, 24);
        JTextField descField = new JTextField(target.description == null ? "" : target.description, 24);
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(new JLabel("Node title:"));
        panel.add(labelField);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Description:"));
        panel.add(descField);
        int result = JOptionPane.showConfirmDialog(this, panel, "Edit Node",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            String newLabel = labelField.getText().trim();
            if (!newLabel.isEmpty()) {
                target.label = newLabel;
            }
            target.description = descField.getText().trim();
            mindMapCanvas.relayout();
            mindMapCanvas.repaint();
        }
    }

    private void handleExportMindMapPng() {
        if (currentMindMap == null) {
            showErrorAlert("Nothing to Export", "Generate a mind map first.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Mind Map as PNG");
        chooser.setSelectedFile(new File(mapTitleField.getText().trim() + ".png"));
        int choice = chooser.showSaveDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            mindMapCanvas.exportPng(chooser.getSelectedFile());
            JOptionPane.showMessageDialog(this,
                    "Mind map exported to:\n" + chooser.getSelectedFile().getAbsolutePath(),
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            showErrorAlert("Export Error", ex.getMessage());
        }
    }

    private void handleExportMindMapPdf() {
        if (currentMindMap == null) {
            showErrorAlert("Nothing to Export", "Generate a mind map first.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Mind Map as PDF");
        chooser.setSelectedFile(new File(mapTitleField.getText().trim() + ".pdf"));
        int choice = chooser.showSaveDialog(this);
        if (choice != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            mindMapCanvas.exportPdf(chooser.getSelectedFile(), currentMindMap);
            JOptionPane.showMessageDialog(this,
                    "Mind map exported to:\n" + chooser.getSelectedFile().getAbsolutePath(),
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            showErrorAlert("Export Error", ex.getMessage());
        }
    }

    // =====================================================================
    // SCREEN 5: FOCUS MODE - Pomodoro timer with stats and notifications.
    // Timer is wall-clock based (System.currentTimeMillis) so it stays
    // accurate regardless of event-queue lag; a javax.swing.Timer merely
    // polls the remaining time ~4x per second and repaints the dial.
    // =====================================================================
    private static final long FOCUS_STUDY_DEFAULT = 25 * 60_000L;
    private static final long FOCUS_SHORT_BREAK_DEFAULT = 5 * 60_000L;
    private static final long FOCUS_LONG_BREAK_DEFAULT = 15 * 60_000L;
    // Long break after every 4 completed study sessions (classic Pomodoro).
    private static final int FOCUS_SESSIONS_PER_LONG_BREAK = 4;

    private JPanel buildFocusScreen() {
        JPanel screen = new PagePanel(new BorderLayout(0, 18));
        screen.setBorder(BorderFactory.createEmptyBorder(30, 34, 26, 34));
        screen.add(buildScreenHeader(
                "Focus Mode",
                "Study in focused sprints with well-timed breaks - stay fresh, stay sharp."),
                BorderLayout.NORTH);

        // ---------- Left: the timer dial ----------
        RoundedPanel timerCard = new RoundedPanel(new BorderLayout(0, 14), CARD_ARC, true);
        timerCard.setLayout(new BorderLayout(0, 14));
        timerCard.setPreferredSize(new Dimension(430, 560));
        timerCard.setMaximumSize(new Dimension(430, 560));

        focusPhaseLabel = new JLabel("READY TO FOCUS", SwingConstants.CENTER);
        focusPhaseLabel.setFont(uiFont(Font.BOLD, 15));
        focusPhaseLabel.setForeground(darkMode ? theme.textPrimary : theme.accentDark);

        focusDialPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int dial = Math.min(w, h) - 44;
                int x = (w - dial) / 2;
                int y = (h - dial) / 2;
                // Track ring.
                g2.setColor(theme.accentTint);
                g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x, y, dial, dial);
                // Progress arc.
                double fraction = focusPhaseTotalMillis <= 0 ? 0.0
                        : 1.0 - (double) focusRemainingMillis() / focusPhaseTotalMillis;
                fraction = Math.max(0.0, Math.min(1.0, fraction));
                Color ringColor = focusPhase == 0 ? theme.accent
                        : (focusPhase == 1 ? Color.decode("#3FBF7F") : Color.decode("#5B8DEF"));
                g2.setColor(ringColor);
                g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawArc(x, y, dial, dial, 90, (int) Math.round(-360.0 * fraction));
                // Center content.
                g2.setColor(theme.textPrimary);
                g2.setFont(uiFont(Font.BOLD, 52));
                String timeText = formatFocusClock(focusRemainingMillis());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(timeText, (w - fm.stringWidth(timeText)) / 2, h / 2 + 4);
                g2.setFont(uiFont(Font.BOLD, 13));
                fm = g2.getFontMetrics();
                String phaseText = focusPhaseName();
                g2.setColor(theme.textMuted);
                g2.drawString(phaseText, (w - fm.stringWidth(phaseText)) / 2, h / 2 + 40);
                g2.dispose();
            }
        };
        focusDialPanel.setOpaque(false);
        focusDialPanel.setPreferredSize(new Dimension(320, 320));

        focusSessionLabel = themedLabel("Session 1", Font.BOLD, 14, "primary");
        focusSessionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        focusTaskLabel = themedLabel(" ", Font.ITALIC, 12, "muted");
        focusTaskLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel timerButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        timerButtons.setOpaque(false);
        focusStartBtn = new RoundedButton("Start", BtnStyle.PRIMARY);
        focusStartBtn.setIcon(new GlyphIcon(GlyphIcon.Kind.SPARKLE, 14, Color.WHITE));
        focusPauseBtn = new RoundedButton("Pause", BtnStyle.NEUTRAL);
        focusResetBtn = new RoundedButton("Reset", BtnStyle.NEUTRAL);
        focusSkipBtn = new RoundedButton("Skip Break", BtnStyle.NEUTRAL);
        focusSkipBtn.setToolTipText("Jump straight to the next phase");
        focusStartBtn.addActionListener(e -> handleFocusStart());
        focusPauseBtn.addActionListener(e -> handleFocusPause());
        focusResetBtn.addActionListener(e -> handleFocusReset());
        focusSkipBtn.addActionListener(e -> handleFocusSkip());
        timerButtons.add(focusStartBtn);
        timerButtons.add(focusPauseBtn);
        timerButtons.add(focusResetBtn);
        timerButtons.add(focusSkipBtn);

        JPanel southStack = new JPanel();
        southStack.setOpaque(false);
        southStack.setLayout(new BoxLayout(southStack, BoxLayout.Y_AXIS));
        timerButtons.setAlignmentX(Component.CENTER_ALIGNMENT);
        focusTaskLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        focusSessionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        southStack.add(timerButtons);
        southStack.add(Box.createVerticalStrut(8));
        southStack.add(focusSessionLabel);
        southStack.add(Box.createVerticalStrut(4));
        southStack.add(focusTaskLabel);

        JPanel northStack = new JPanel(new BorderLayout(0, 8));
        northStack.setOpaque(false);
        northStack.add(focusPhaseLabel, BorderLayout.NORTH);
        northStack.add(focusDialPanel, BorderLayout.CENTER);

        timerCard.add(northStack, BorderLayout.CENTER);
        timerCard.add(southStack, BorderLayout.SOUTH);

        // ---------- Right: settings + stats ----------
        RoundedPanel sideCard = new RoundedPanel(new BorderLayout(0, 14), CARD_ARC, true);
        sideCard.setLayout(new BorderLayout(0, 14));

        // Settings block.
        RoundedPanel settingsBlock = new RoundedPanel(new BorderLayout(0, 10), 16, false);
        settingsBlock.setBackground(theme.cardAlt);
        settingsBlock.setShadow(false);
        settingsBlock.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel settingsHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        settingsHeader.setOpaque(false);
        settingsHeader.add(new JLabel(new GlyphIcon(GlyphIcon.Kind.GEAR, 15, theme.textPrimary)));
        settingsHeader.add(themedLabel("Timer Settings", Font.BOLD, 14, "primary"));
        settingsBlock.add(settingsHeader, BorderLayout.NORTH);

        JPanel durationsGrid = new JPanel(new GridLayout(2, 2, 8, 8));
        durationsGrid.setOpaque(false);
        durationsGrid.add(fieldCaption("STUDY (MIN)"));
        durationsGrid.add(fieldCaption("BREAK (MIN)"));
        durationsGrid.add(buildFocusStepper(true));
        durationsGrid.add(buildFocusStepper(false));
        JPanel durationsWrap = new JPanel(new BorderLayout());
        durationsWrap.setOpaque(false);
        durationsWrap.add(durationsGrid, BorderLayout.CENTER);
        settingsBlock.add(durationsWrap, BorderLayout.CENTER);

        JPanel sideSettingsStack = new JPanel();
        sideSettingsStack.setOpaque(false);
        sideSettingsStack.setLayout(new BoxLayout(sideSettingsStack, BoxLayout.Y_AXIS));
        settingsBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
        sideSettingsStack.add(settingsBlock);
        sideCard.add(sideSettingsStack, BorderLayout.NORTH);

        // Stats block.
        RoundedPanel statsBlock = new RoundedPanel(new BorderLayout(0, 12), 16, true);
        statsBlock.setBackground(theme.creamCard);
        statsBlock.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JPanel statsHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statsHeader.setOpaque(false);
        statsHeader.add(new JLabel(new GlyphIcon(GlyphIcon.Kind.CHART, 15, theme.highlight)));
        statsHeader.add(themedLabel("Today's Progress", Font.BOLD, 14, "primary"));
        statsBlock.add(statsHeader, BorderLayout.NORTH);

        JPanel statsGrid = new JPanel(new GridLayout(3, 1, 6, 6));
        statsGrid.setOpaque(false);
        focusStatsSessionsLabel = themedLabel("\u2022 Study sessions completed: 0", Font.PLAIN, 14, "body");
        focusStatsTimeLabel = themedLabel("\u2022 Total focused time: 0m", Font.PLAIN, 14, "body");
        focusStatsBreaksLabel = themedLabel("\u2022 Breaks taken: 0", Font.PLAIN, 14, "body");
        statsGrid.add(focusStatsSessionsLabel);
        statsGrid.add(focusStatsTimeLabel);
        statsGrid.add(focusStatsBreaksLabel);
        statsBlock.add(statsGrid, BorderLayout.CENTER);

        sideCard.add(statsBlock, BorderLayout.CENTER);

        // ---------- Layout ----------
        JPanel columns = new JPanel(new GridLayout(1, 2, 18, 0));
        columns.setOpaque(false);
        columns.add(timerCard);
        columns.add(sideCard);

        screen.add(columns, BorderLayout.CENTER);
        resetFocusPhase(0);
        return screen;
    }

    private String formatFocusClock(long millis) {
        long totalSeconds = Math.max(0, millis + 999) / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private String focusPhaseName() {
        switch (focusPhase) {
            case 0: return "STUDY SESSION";
            case 1: return "SHORT BREAK";
            default: return "LONG BREAK";
        }
    }

    // Remaining milliseconds derived from the wall clock: immune to drift.
    private long focusRemainingMillis() {
        if (!focusRunning || focusPaused) {
            long remaining = focusPhaseTotalMillis - focusPauseAccum;
            return Math.max(0, remaining);
        }
        long remaining = focusPhaseEndMillis - System.currentTimeMillis();
        return Math.max(0, remaining);
    }

    private long currentPhaseDurationMillis() {
        long studyMinutes = parseFocusMinutes(focusStudyField, focusStudyMinutes);
        long breakMinutes = parseFocusMinutes(focusBreakField, focusBreakMinutes);
        if (focusPhase == 0) {
            return studyMinutes * 60_000L;
        }
        if (focusPhase == 1) {
            return breakMinutes * 60_000L;
        }
        // Long break: 3x the short break, at least 15 minutes.
        return Math.max(15, breakMinutes * 3) * 60_000L;
    }

    private long parseFocusMinutes(javax.swing.JTextField field, int fallback) {
        try {
            return Math.max(1, Math.min(180, Integer.parseInt(field.getText().trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // Builds a - / editable number / + stepper row like the quiz count control.
    private JPanel buildFocusStepper(boolean study) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        JTextField field = study ? new JTextField(String.valueOf(focusStudyMinutes), 3)
                : new JTextField(String.valueOf(focusBreakMinutes), 3);
        field.setFont(uiFont(Font.BOLD, 15));
        field.setHorizontalAlignment(SwingConstants.CENTER);
        field.setBorder(new ThemeLineBorder(1, 10));
        field.setPreferredSize(new Dimension(56, 38));
        field.setToolTipText(study
                ? "Study minutes - type any number from 1 to 180"
                : "Break minutes - type any number from 1 to 180");
        if (study) {
            focusStudyField = field;
        } else {
            focusBreakField = field;
        }
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { clampFocusStepper(study); }
            @Override public void removeUpdate(DocumentEvent e) { }
            @Override public void changedUpdate(DocumentEvent e) { clampFocusStepper(study); }
        });
        field.addActionListener(e -> clampFocusStepper(study));
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                clampFocusStepper(study);
                field.setText(String.valueOf(study ? focusStudyMinutes : focusBreakMinutes));
                if (!focusRunning) {
                    resetFocusPhase(focusPhase);
                }
            }
        });
        JButton minus = new RoundedButton("\u2212", BtnStyle.NEUTRAL);
        minus.setPreferredSize(new Dimension(38, 38));
        minus.setFont(uiFont(Font.BOLD, 18));
        minus.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JButton plus = new RoundedButton("+", BtnStyle.NEUTRAL);
        plus.setPreferredSize(new Dimension(38, 38));
        plus.setFont(uiFont(Font.BOLD, 16));
        plus.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        minus.addActionListener(e -> adjustFocusMinutes(study, -1));
        plus.addActionListener(e -> adjustFocusMinutes(study, 1));
        row.add(minus, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        row.add(plus, BorderLayout.EAST);
        return row;
    }

    // Type any number: >180 snaps to 180, <1 snaps to 1.
    private void clampFocusStepper(boolean study) {
        javax.swing.JTextField field = study ? focusStudyField : focusBreakField;
        if (field == null) {
            return;
        }
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            int parsed = Integer.parseInt(text);
            if (parsed > 180) {
                if (study) {
                    focusStudyMinutes = 180;
                } else {
                    focusBreakMinutes = 180;
                }
                SwingUtilities.invokeLater(() -> field.setText("180"));
            } else if (parsed < 1) {
                if (study) {
                    focusStudyMinutes = 1;
                } else {
                    focusBreakMinutes = 1;
                }
                SwingUtilities.invokeLater(() -> field.setText("1"));
            } else {
                if (study) {
                    focusStudyMinutes = parsed;
                } else {
                    focusBreakMinutes = parsed;
                }
            }
        } catch (NumberFormatException ignored) {
            // Fixed up when focus leaves the field.
        }
    }

    private void adjustFocusMinutes(boolean study, int delta) {
        int current = study ? focusStudyMinutes : focusBreakMinutes;
        int next = Math.max(1, Math.min(180, current + delta));
        if (next != current) {
            if (study) {
                focusStudyMinutes = next;
                focusStudyField.setText(String.valueOf(next));
            } else {
                focusBreakMinutes = next;
                focusBreakField.setText(String.valueOf(next));
            }
            if (!focusRunning) {
                resetFocusPhase(focusPhase);
            }
        }
    }

    private void resetFocusPhase(int phase) {
        focusPhase = phase;
        focusPhaseTotalMillis = currentPhaseDurationMillis();
        focusPauseAccum = 0;
        focusPausedAt = 0;
        focusRunning = false;
        focusPaused = false;
        stopFocusTick();
        updateFocusButtons();
        updateMiniTimer();
        if (focusPhaseLabel != null) {
            focusPhaseLabel.setText(focusPhase == 0 ? "READY TO FOCUS" : "BREAK TIME");
            focusPhaseLabel.repaint();
            if (focusDialPanel != null) {
                focusDialPanel.repaint();
            }
        }
    }

    private void updateFocusButtons() {
        if (focusStartBtn == null) {
            return;
        }
        boolean studying = focusRunning && !focusPaused && focusPhase == 0;
        focusStartBtn.setEnabled(!focusRunning || focusPaused);
        focusStartBtn.setText(focusPaused ? "Resume" : "Start");
        focusPauseBtn.setEnabled(focusRunning && !focusPaused);
        focusSkipBtn.setEnabled(focusRunning || focusPaused);
    }

    private void handleFocusStart() {
        if (focusRunning && !focusPaused) {
            return; // prevent double timers
        }
        if (focusPaused) {
            // Resume: shift the end time by the paused duration.
            long pausedFor = System.currentTimeMillis() - focusPausedAt;
            focusPhaseEndMillis += pausedFor;
            focusPaused = false;
        } else {
            focusPhaseTotalMillis = currentPhaseDurationMillis();
            focusPauseAccum = 0;
            focusPhaseEndMillis = System.currentTimeMillis() + focusPhaseTotalMillis;
        }
        focusRunning = true;
        focusPaused = false;
        startFocusTick();
        updateFocusButtons();
        updateMiniTimer();
        if (focusPhaseLabel != null) {
            focusPhaseLabel.setText(focusPhase == 0 ? "STAY FOCUSED" : "RELAX & RECHARGE");
        }
    }

    private void handleFocusPause() {
        if (!focusRunning || focusPaused) {
            return;
        }
        focusPausedAt = System.currentTimeMillis();
        focusPaused = true;
        updateFocusButtons();
        updateMiniTimer();
        if (focusPhaseLabel != null) {
            focusPhaseLabel.setText("PAUSED");
        }
    }

    private void handleFocusReset() {
        resetFocusPhase(focusPhase);
    }

    private void handleFocusSkip() {
        if (!focusRunning && !focusPaused) {
            return;
        }
        // Record partial focus time for the abandoned study phase.
        if (focusPhase == 0) {
            focusTotalFocusMillis += focusPhaseTotalMillis - focusRemainingMillis();
        }
        advanceFocusPhase(true);
    }

    private void startFocusTick() {
        if (focusTick != null) {
            return; // exactly one tick timer
        }
        focusTick = new javax.swing.Timer(250, e -> pollFocusTick());
        focusTick.start();
    }

    private void stopFocusTick() {
        if (focusTick != null) {
            focusTick.stop();
            focusTick = null;
        }
    }

    private void pollFocusTick() {
        if (!focusRunning || focusPaused) {
            return;
        }
        if (focusDialPanel != null) {
            focusDialPanel.repaint();
        }
        updateMiniTimer();
        if (focusRemainingMillis() <= 0) {
            onFocusPhaseComplete();
        }
    }

    private void onFocusPhaseComplete() {
        playFocusChime();
        advanceFocusPhase(false);
        // Sidebar mini timer flickers after a break ends until clicked.
        if (focusPhase == 0) {
            startMiniFlicker();
        }
        // Auto-start the next phase: the timer only stops when the user
        // presses Pause / Reset / Skip.
        focusPhaseTotalMillis = currentPhaseDurationMillis();
        focusPauseAccum = 0;
        focusPaused = false;
        focusPhaseEndMillis = System.currentTimeMillis() + focusPhaseTotalMillis;
        focusRunning = true;
        startFocusTick();
        updateFocusButtons();
        if (focusPhaseLabel != null) {
            focusPhaseLabel.setText(focusPhase == 0 ? "STAY FOCUSED" : "RELAX & RECHARGE");
        }
        String message;
        if (focusPhase == 0) {
            message = "Break over - back to studying! The next session has started.";
        } else {
            message = "Study session complete! Your "
                    + (focusPhase == 2 ? "long" : "short") + " break has started.";
        }
        JOptionPane.showMessageDialog(this, message,
                focusPhase == 0 ? "Focus Mode" : "Session Complete",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void advanceFocusPhase(boolean skipped) {
        if (focusPhase == 0) {
            long focused = focusPhaseTotalMillis - focusRemainingMillis();
            focusTotalFocusMillis += Math.max(0, focused);
            if (!skipped || focused >= focusPhaseTotalMillis / 2) {
                focusCompletedSessions++;
            }
            // Long break after every 4 sessions, otherwise short break.
            focusPhase = (focusCompletedSessions % FOCUS_SESSIONS_PER_LONG_BREAK == 0) ? 2 : 1;
            focusSessionNumber = focusCompletedSessions + 1;
            if (focusPhase == 1) {
                focusBreaksTaken++;
            }
        } else {
            // Coming out of a break: count it and return to study.
            if (focusPhase == 1) {
                focusBreaksTaken++;
            }
            focusPhase = 0;
            focusSessionNumber = focusCompletedSessions + 1;
        }
        focusPhaseTotalMillis = currentPhaseDurationMillis();
        focusPauseAccum = 0;
        focusPaused = false;
        updateFocusButtons();
        updateFocusStats();
        updateMiniTimer();
        if (focusPhaseLabel != null) {
            focusPhaseLabel.setText(focusPhase == 0 ? "READY TO FOCUS" : "BREAK TIME");
        }
        if (focusSessionLabel != null) {
            focusSessionLabel.repaint();
        }
        if (focusDialPanel != null) {
            focusDialPanel.repaint();
        }
    }

    private void updateFocusStats() {
        if (focusStatsSessionsLabel == null) {
            return;
        }
        focusStatsSessionsLabel.setText("\u2022 Study sessions completed: " + focusCompletedSessions);
        long minutes = focusTotalFocusMillis / 60_000L;
        focusStatsTimeLabel.setText("\u2022 Total focused time: "
                + (minutes >= 60 ? (minutes / 60) + "h " + (minutes % 60) + "m" : minutes + "m"));
        focusStatsBreaksLabel.setText("\u2022 Breaks taken: " + focusBreaksTaken);
        focusSessionLabel.setText("Session " + focusSessionNumber);
    }

    // Soft two-tone chime via MIDI: works on every JVM without asset files.
    private void playFocusChime() {
        try {
            javax.sound.midi.Synthesizer synth = javax.sound.midi.MidiSystem.getSynthesizer();
            synth.open();
            javax.sound.midi.MidiChannel channel = synth.getChannels()[0];
            channel.programChange(10); // music box voice
            channel.noteOn(79, 90);    // G5
            Thread.sleep(350);
            channel.noteOff(79);
            Thread.sleep(120);
            channel.noteOn(84, 90);    // C6
            Thread.sleep(450);
            channel.noteOff(84);
            synth.close();
        } catch (Exception ignored) {
            // Audio unavailable - the visual notification still shows.
        }
    }

    // =====================================================================
    // SCREEN 3: FLASHCARDS - AI-generated deck with flip + navigation.
    // =====================================================================
    private JPanel buildFlashcardsScreen() {
        JPanel screen = new PagePanel(new BorderLayout(0, 20));
        screen.setBorder(BorderFactory.createEmptyBorder(30, 34, 26, 34));
        screen.add(buildScreenHeader(
                "Flashcards",
                "Let AI turn your notes into a deck - flip each card to test yourself."),
                BorderLayout.NORTH);

        // ---------- Top bar: card count + generate ----------
        RoundedPanel topBar = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        topBar.setLayout(new BorderLayout(18, 0));
        topBar.setPreferredSize(new Dimension(400, 104));
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        topBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel progressInfo = new JPanel(new BorderLayout(0, 10));
        progressInfo.setOpaque(false);
        flashcardProgressLabel = themedLabel("No deck loaded yet.", Font.BOLD, 16, "primary");
        JLabel progressHint = themedLabel(
                "Type how many cards (1-40), then generate flashcards from your notes.",
                Font.PLAIN, 12, "muted");
        JPanel progressText = new JPanel(new BorderLayout(0, 2));
        progressText.setOpaque(false);
        progressText.add(flashcardProgressLabel, BorderLayout.NORTH);
        progressText.add(progressHint, BorderLayout.CENTER);
        flashcardProgressBar = new JProgressBar(0, 100);
        flashcardProgressBar.setValue(0);
        flashcardProgressBar.setStringPainted(false);
        flashcardProgressBar.setBorderPainted(false);
        flashcardProgressBar.setPreferredSize(new Dimension(100, 10));
        progressInfo.add(progressText, BorderLayout.NORTH);
        JPanel barRow = new JPanel(new BorderLayout());
        barRow.setOpaque(false);
        barRow.add(flashcardProgressBar, BorderLayout.NORTH);
        progressInfo.add(barRow, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        controls.setOpaque(false);
        flashcardCountField = new JTextField(String.valueOf(flashcardCountValue), 3);
        flashcardCountField.setFont(uiFont(Font.BOLD, 15));
        flashcardCountField.setHorizontalAlignment(SwingConstants.CENTER);
        flashcardCountField.setBorder(new ThemeLineBorder(1, 10));
        flashcardCountField.setPreferredSize(new Dimension(72, 38));
        flashcardCountField.setToolTipText("Type a number from 1 to 40 - anything above 40 becomes 40");
        flashcardCountField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { parseAndClampFlashcardCount(); }
            @Override public void removeUpdate(DocumentEvent e) { }
            @Override public void changedUpdate(DocumentEvent e) { parseAndClampFlashcardCount(); }
        });
        flashcardCountField.addActionListener(e -> handleGenerateFlashcards());
        flashcardCountField.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                parseAndClampFlashcardCount();
                flashcardCountField.setText(String.valueOf(flashcardCountValue));
            }
        });

        JButton cardMinusBtn = new RoundedButton("\u2212", BtnStyle.NEUTRAL);
        cardMinusBtn.setPreferredSize(new Dimension(38, 38));
        cardMinusBtn.setFont(uiFont(Font.BOLD, 18));
        cardMinusBtn.setToolTipText("Fewer cards");
        cardMinusBtn.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JButton cardPlusBtn = new RoundedButton("+", BtnStyle.NEUTRAL);
        cardPlusBtn.setPreferredSize(new Dimension(38, 38));
        cardPlusBtn.setFont(uiFont(Font.BOLD, 16));
        cardPlusBtn.setToolTipText("More cards (up to 40)");
        cardPlusBtn.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        cardMinusBtn.addActionListener(e -> adjustFlashcardCount(-1));
        cardPlusBtn.addActionListener(e -> adjustFlashcardCount(1));

        generateFlashcardsBtn = new RoundedButton("Generate Flashcards", BtnStyle.PRIMARY);
        generateFlashcardsBtn.addActionListener(e -> handleGenerateFlashcards());
        controls.add(themedLabel("Cards", Font.BOLD, 13, "muted"));
        controls.add(cardMinusBtn);
        controls.add(flashcardCountField);
        controls.add(cardPlusBtn);
        controls.add(Box.createHorizontalStrut(2));
        controls.add(generateFlashcardsBtn);
        topBar.add(progressInfo, BorderLayout.CENTER);
        topBar.add(controls, BorderLayout.EAST);

        // ---------- The flashcard: big rounded card that flips on click ----------
        flashcardFacePanel = new RoundedPanel(new BorderLayout(), 26, true);
        flashcardFacePanel.setPreferredSize(new Dimension(400, 380));
        flashcardFacePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 400));
        flashcardFacePanel.setBackground(theme.card);
        flashcardFacePanel.setLayout(new BorderLayout(0, 10));
        flashcardFacePanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        flashcardFacePanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Face marker: FRONT / BACK pill that tracks which side is shown.
        JLabel facePill = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                String text = flashcardShowingBack ? "BACK" : "FRONT";
                g2.setFont(uiFont(Font.BOLD, 11));
                int textW = g2.getFontMetrics().stringWidth(text);
                g2.setColor(theme.accentTint);
                g2.fillRoundRect(0, 0, textW + 22, 24, 12, 12);
                g2.setColor(theme.accentDark);
                g2.drawString(text, 11, 16);
                g2.dispose();
            }
        };
        facePill.setPreferredSize(new Dimension(80, 24));
        facePill.setAlignmentX(Component.LEFT_ALIGNMENT);

        flashcardFaceLabel = new JLabel("", SwingConstants.CENTER);
        flashcardFaceLabel.setFont(uiFont(Font.BOLD, 24));
        flashcardFaceLabel.setForeground(theme.textPrimary);
        flashcardFaceLabel.setVerticalAlignment(SwingConstants.CENTER);
        flashcardFaceLabel.setText("<html><body style='width:100%; text-align:center; padding:0 20;'>"
                + "Click 'Generate Flashcards' to create your deck from the notes on the Summarize screen.</body></html>");

        JLabel flipHint = themedLabel("Click the card to flip it", Font.ITALIC, 12, "muted");
        flipHint.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel faceTop = new JPanel();
        faceTop.setOpaque(false);
        faceTop.setLayout(new BoxLayout(faceTop, BoxLayout.Y_AXIS));
        faceTop.add(facePill);
        faceTop.add(Box.createVerticalGlue());

        flashcardFacePanel.add(faceTop, BorderLayout.NORTH);
        flashcardFacePanel.add(flashcardFaceLabel, BorderLayout.CENTER);
        flashcardFacePanel.add(flipHint, BorderLayout.SOUTH);

        // Click anywhere on the card to flip.
        flashcardFacePanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                flipCurrentFlashcard();
            }
        });

        // ---------- Deck controls ----------
        deckSummaryLabel = themedLabel(" ", Font.PLAIN, 13, "muted");
        deckSummaryLabel.setHorizontalAlignment(SwingConstants.CENTER);

        RoundedPanel deckBar = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        deckBar.setLayout(new BorderLayout(16, 0));
        deckBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.border, 1),
                BorderFactory.createEmptyBorder(13, 18, 13, 18)));

        JPanel deckActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        deckActions.setOpaque(false);
        prevCardBtn = new RoundedButton("\u2190  Previous", BtnStyle.NEUTRAL);
        flipCardBtn = new RoundedButton("Flip Card", BtnStyle.TINT);
        nextCardBtn = new RoundedButton("Next Card  \u2192", BtnStyle.NEUTRAL);
        prevCardBtn.addActionListener(e -> navigateFlashcard(-1));
        flipCardBtn.addActionListener(e -> flipCurrentFlashcard());
        nextCardBtn.addActionListener(e -> navigateFlashcard(1));
        deckActions.add(prevCardBtn);
        deckActions.add(flipCardBtn);
        deckActions.add(nextCardBtn);

        deckBar.add(deckActions, BorderLayout.CENTER);
        deckBar.add(deckSummaryLabel, BorderLayout.EAST);

        // ---------- Stack everything ----------
        VerticalStackPanel stack = new VerticalStackPanel();
        stack.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        addToStack(stack, topBar, 18);
        addToStack(stack, flashcardFacePanel, 18);
        addToStack(stack, deckBar, 0);

        JScrollPane workScroll = new JScrollPane(stack);
        workScroll.setBorder(null);
        workScroll.setOpaque(false);
        workScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        workScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(workScroll);

        screen.add(workScroll, BorderLayout.CENTER);
        return screen;
    }

    private void parseAndClampFlashcardCount() {
        String text = flashcardCountField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            int parsed = Integer.parseInt(text);
            if (parsed > 40) {
                flashcardCountValue = 40;
                SwingUtilities.invokeLater(() -> flashcardCountField.setText("40"));
            } else if (parsed < 1) {
                flashcardCountValue = 1;
                SwingUtilities.invokeLater(() -> flashcardCountField.setText("1"));
            } else {
                flashcardCountValue = parsed;
            }
        } catch (NumberFormatException ignored) {
            // Fixed up when focus leaves the field.
        }
    }

    private void adjustFlashcardCount(int delta) {
        int next = Math.max(1, Math.min(40, flashcardCountValue + delta));
        if (next != flashcardCountValue) {
            flashcardCountValue = next;
            flashcardCountField.setText(String.valueOf(flashcardCountValue));
        }
    }

    private void handleGenerateFlashcards() {
        if (aiBusy) {
            return;
        }
        parseAndClampFlashcardCount();
        final String studyMaterial = rawNotesArea.getText();
        if (studyMaterial.trim().isEmpty()) {
            showErrorAlert("No Notes",
                    "Paste your notes on the Summarize & Extract screen first, then generate flashcards.");
            return;
        }
        final int count = flashcardCountValue;
        setAiBusyState(true, "Generating flashcards...");

        new Thread(() -> {
            try {
                AIService.Flashcard[] deck = aiService.generateFlashcards(studyMaterial, count);
                SwingUtilities.invokeLater(() -> {
                    flashcardDeck = deck;
                    currentFlashcardIndex = 0;
                    flashcardShowingBack = false;
                    renderCurrentFlashcard();
                    setAiBusyState(false, null);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setAiBusyState(false, null);
                    showErrorAlert("Flashcard Generation Error", ex.getMessage());
                });
            }
        }, "FlashcardWorker").start();
    }

    private void renderCurrentFlashcard() {
        if (flashcardDeck.length == 0) {
            flashcardProgressLabel.setText("No deck loaded yet.");
            flashcardProgressBar.setValue(0);
            deckSummaryLabel.setText(" ");
            flashcardFaceLabel.setText("<html><body style='width:100%; text-align:center; padding:0 20;'>"
                    + "Click 'Generate Flashcards' to create your deck.</body></html>");
            return;
        }
        AIService.Flashcard card = flashcardDeck[currentFlashcardIndex];
        flashcardProgressLabel.setText("Card " + (currentFlashcardIndex + 1) + " of " + flashcardDeck.length);
        flashcardProgressBar.setValue(
                (int) Math.round((currentFlashcardIndex + 1) * 100.0 / flashcardDeck.length));
        String text = flashcardShowingBack ? card.back : card.front;
        flashcardFaceLabel.setText("<html><body style='width:100%; text-align:center; padding:0 20;'>"
                + escapeHtml(text) + "</body></html>");
        flashcardFacePanel.repaint();
        deckSummaryLabel.setText(flashcardShowingBack
                ? "Showing answer"
                : "Question - click to reveal");
    }

    private void flipCurrentFlashcard() {
        if (flashcardDeck.length == 0) {
            return;
        }
        flashcardShowingBack = !flashcardShowingBack;
        renderCurrentFlashcard();
    }

    private void navigateFlashcard(int delta) {
        if (flashcardDeck.length == 0) {
            return;
        }
        int next = currentFlashcardIndex + delta;
        if (next >= 0 && next < flashcardDeck.length) {
            currentFlashcardIndex = next;
            flashcardShowingBack = false;
            renderCurrentFlashcard();
        }
    }

    private JPanel buildQuizScreen() {
        JPanel screen = new PagePanel(new BorderLayout(0, 20));
        screen.setBorder(BorderFactory.createEmptyBorder(30, 34, 26, 34));
        screen.add(buildScreenHeader(
                "Quizzes",
                "Test your understanding, then let AI walk you through every answer."),
                BorderLayout.NORTH);

        // ---------- Quiz controls + progress ----------
        RoundedPanel topBar = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        topBar.setLayout(new BorderLayout(18, 0));
        topBar.setPreferredSize(new Dimension(400, 104));
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        topBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel progressInfo = new JPanel(new BorderLayout(0, 10));
        progressInfo.setOpaque(false);
        quizProgressLabel = themedLabel("No quiz loaded yet.", Font.BOLD, 16, "primary");
        JLabel progressHint = themedLabel(
                "Type how many questions (1-40), then generate a quiz from your notes.",
                Font.PLAIN, 12, "muted");
        JPanel progressText = new JPanel(new BorderLayout(0, 2));
        progressText.setOpaque(false);
        progressText.add(quizProgressLabel, BorderLayout.NORTH);
        progressText.add(progressHint, BorderLayout.CENTER);
        quizProgressBar = new JProgressBar(0, 100);
        quizProgressBar.setValue(0);
        quizProgressBar.setStringPainted(false);
        quizProgressBar.setBorderPainted(false);
        // Keep the bar a thin line: the wrapper absorbs BorderLayout.CENTER's
        // vertical stretch while the bar itself stays 10px tall at the top.
        JPanel barRow = new JPanel(new BorderLayout());
        barRow.setOpaque(false);
        barRow.add(quizProgressBar, BorderLayout.NORTH);
        progressInfo.add(progressText, BorderLayout.NORTH);
        progressInfo.add(barRow, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        controls.setOpaque(false);

        // Editable count: type any number; values above 40 auto-snap to 40.
        questionCountField = new JTextField(String.valueOf(questionCountValue), 3);
        questionCountField.setFont(uiFont(Font.BOLD, 15));
        questionCountField.setHorizontalAlignment(SwingConstants.CENTER);
        questionCountField.setBorder(new ThemeLineBorder(1, 10));
        questionCountField.setPreferredSize(new Dimension(72, 38));
        questionCountField.setToolTipText("Type a number from 1 to 40 - anything above 40 becomes 40");
        questionCountField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                parseAndClampQuestionCount();
            }
            @Override
            public void removeUpdate(DocumentEvent e) {
                // Re-parsed on the next keystroke or focus loss.
            }
            @Override
            public void changedUpdate(DocumentEvent e) {
                parseAndClampQuestionCount();
            }
        });
        questionCountField.addActionListener(e -> handleGenerateQuiz());
        questionCountField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                parseAndClampQuestionCount();
                questionCountField.setText(String.valueOf(questionCountValue));
            }
        });

        // One-tap stepper still available alongside typing.
        JButton countMinusBtn = new RoundedButton("\u2212", BtnStyle.NEUTRAL);
        countMinusBtn.setPreferredSize(new Dimension(38, 38));
        countMinusBtn.setFont(uiFont(Font.BOLD, 18));
        countMinusBtn.setToolTipText("Fewer questions");
        countMinusBtn.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JButton countPlusBtn = new RoundedButton("+", BtnStyle.NEUTRAL);
        countPlusBtn.setPreferredSize(new Dimension(38, 38));
        countPlusBtn.setFont(uiFont(Font.BOLD, 16));
        countPlusBtn.setToolTipText("More questions (up to 40)");
        countPlusBtn.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        countMinusBtn.addActionListener(e -> adjustQuestionCount(-1));
        countPlusBtn.addActionListener(e -> adjustQuestionCount(1));

        generateQuizBtn = new RoundedButton("Generate Quiz", BtnStyle.PRIMARY);
        generateQuizBtn.addActionListener(e -> handleGenerateQuiz());
        controls.add(themedLabel("Questions", Font.BOLD, 13, "muted"));
        controls.add(countMinusBtn);
        controls.add(questionCountField);
        controls.add(countPlusBtn);
        controls.add(Box.createHorizontalStrut(2));
        controls.add(generateQuizBtn);
        topBar.add(progressInfo, BorderLayout.CENTER);
        topBar.add(controls, BorderLayout.EAST);

        // ---------- Question card ----------
        questionCard = new WideCardPanel();
        questionCard.setLayout(new BorderLayout(0, 22));
        questionCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel questionHeader = new JPanel();
        questionHeader.setOpaque(false);
        questionHeader.setLayout(new BoxLayout(questionHeader, BoxLayout.Y_AXIS));
        JPanel questionPill = createPill("PRACTICE QUESTION");
        questionPill.setAlignmentX(Component.LEFT_ALIGNMENT);
        quizQuestionLabel = new JLabel();
        quizQuestionLabel.setFont(uiFont(Font.BOLD, 21));
        quizQuestionLabel.setForeground(theme.textPrimary);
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
            optionButton.setBackground(theme.fieldFill);
            optionButton.setForeground(theme.textBody);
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

        // ---------- AI explanation card with follow-ups + expand ----------
        explanationOutputArea = createReadOnlyOutputArea("AI Explanation");
        explanationOutputArea.setRows(4);

        RoundedPanel explanationCard = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        explanationCard.setLayout(new BorderLayout(0, 12));
        explanationCard.setPreferredSize(new Dimension(400, 320));
        explanationCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));
        explanationCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel explanationHeader = new JPanel(new BorderLayout(0, 4));
        explanationHeader.setOpaque(false);
        // Title row: the expand button sits immediately right of the title.
        JPanel explanationTitleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        explanationTitleRow.setOpaque(false);
        explanationTitleRow.add(sectionTitle("AI Explanation"));
        JButton explanationExpandBtn = new ExpandButton();
        explanationExpandBtn.addActionListener(e -> featureExpander.toggle(explanationCard, "AI Explanation"));
        explanationTitleRow.add(explanationExpandBtn);
        explanationHeader.add(explanationTitleRow, BorderLayout.NORTH);
        explanationHeader.add(wrappingLabel(
                "Pick an answer, ask AI to explain, then ask follow-ups below.",
                Font.PLAIN, 13, "muted"), BorderLayout.CENTER);

        explanationQuestionField = themedTextField(
                "Ask a follow-up question about this explanation and press Enter");
        askExplanationFollowUpBtn = new RoundedButton("Ask", BtnStyle.PRIMARY);
        askExplanationFollowUpBtn.addActionListener(e -> handleAskExplanationFollowUp());
        explanationQuestionField.addActionListener(e -> handleAskExplanationFollowUp());

        JPanel explanationQuestionRow = new JPanel(new BorderLayout(10, 0));
        explanationQuestionRow.setOpaque(false);
        JPanel explanationFieldWrapper = new JPanel(new BorderLayout());
        explanationFieldWrapper.setOpaque(false);
        explanationFieldWrapper.setBorder(new ThemeLineBorder(1, CONTROL_ARC));
        explanationQuestionField.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        explanationFieldWrapper.add(explanationQuestionField, BorderLayout.CENTER);
        explanationQuestionRow.add(explanationFieldWrapper, BorderLayout.CENTER);
        explanationQuestionRow.add(askExplanationFollowUpBtn, BorderLayout.EAST);

        JScrollPane explanationScroll = new JScrollPane(explanationOutputArea);
        explanationScroll.setBorder(new ThemeLineBorder(1, 14));
        explanationScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        explanationScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(explanationScroll);
        explanationCard.add(explanationHeader, BorderLayout.NORTH);
        explanationCard.add(explanationScroll, BorderLayout.CENTER);
        explanationCard.add(explanationQuestionRow, BorderLayout.SOUTH);

        // ---------- Scrollable quiz workspace ----------
        VerticalStackPanel quizStack = new VerticalStackPanel();
        quizStack.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        addToStack(quizStack, topBar, 18);
        addToStack(quizStack, questionCard, 18);
        addToStack(quizStack, explanationCard, 0);

        JScrollPane workScroll = new JScrollPane(quizStack);
        workScroll.setBorder(null);
        workScroll.setOpaque(false);
        workScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        workScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        installSlimScrollBar(workScroll);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(workScroll, BorderLayout.CENTER);

        // ---------- Footer actions ----------
        RoundedPanel footer = new RoundedPanel(new BorderLayout(), CARD_ARC, true);
        footer.setLayout(new BorderLayout(16, 0));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.border, 1),
                BorderFactory.createEmptyBorder(13, 18, 13, 18)));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftActions.setOpaque(false);
        JButton prevBtn = new RoundedButton("\u2190  Previous", BtnStyle.NEUTRAL);
        explainAnswerBtn = new RoundedButton("Explain My Answer", BtnStyle.TINT);
        JButton nextBtn = new RoundedButton("Next Question  \u2192", BtnStyle.NEUTRAL);
        prevBtn.addActionListener(e -> navigateQuestion(-1));
        explainAnswerBtn.addActionListener(e -> handleExplainCurrentAnswer());
        nextBtn.addActionListener(e -> navigateQuestion(1));
        leftActions.add(prevBtn);
        leftActions.add(explainAnswerBtn);
        leftActions.add(nextBtn);

        JButton submitBtn = new RoundedButton("Submit & Save Quiz", BtnStyle.PRIMARY);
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

    // Parses the typed count; anything above 40 snaps back to 40 automatically.
    private void parseAndClampQuestionCount() {
        String text = questionCountField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            int parsed = Integer.parseInt(text);
            if (parsed > 40) {
                questionCountValue = 40;
                SwingUtilities.invokeLater(() -> questionCountField.setText("40"));
            } else if (parsed < 1) {
                questionCountValue = 1;
                SwingUtilities.invokeLater(() -> questionCountField.setText("1"));
            } else {
                questionCountValue = parsed;
            }
        } catch (NumberFormatException ignored) {
            // Non-numeric input is fixed up when focus leaves the field.
        }
    }

    private void adjustQuestionCount(int delta) {
        int next = Math.max(1, Math.min(40, questionCountValue + delta));
        if (next != questionCountValue) {
            questionCountValue = next;
            questionCountField.setText(String.valueOf(questionCountValue));
        }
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
                        refreshKeywordChips(builtNote.getKeywords(), builtNote.getKeywordCount());
                        setOutputText(keyPointsOutputArea,
                                formatArrayLines(builtNote.getKeyPoints(), builtNote.getPointCount()));
                        setOutputText(keywordExplanationArea,
                                "Tap a keyword above and I'll explain it here. You can then ask follow-up questions below.");
                        setOutputText(askAiAnswerArea,
                                "Ask me anything about your notes below - I'll find and explain the part you ask about.");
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
            SwingUtilities.invokeLater(() -> setAiBusyState(true, null));
            try {
                String explanation = aiService.explainKeyword(keyword, studyMaterial);
                SwingUtilities.invokeLater(() -> {
                    setOutputText(keywordExplanationArea, explanation);
                    setAiBusyState(false, null);
                });
            } catch (AIServiceException ex) {
                SwingUtilities.invokeLater(() -> {
                    setAiBusyState(false, null);
                    showErrorAlert("Keyword Explanation Error", ex.getMessage());
                });
            }
        }).start();
    }

    private void handleAskKeywordFollowUp() {
        if (aiBusy) {
            return;
        }
        if (selectedKeyword == null || selectedKeyword.trim().isEmpty()) {
            showErrorAlert("No Keyword Selected", "Please tap a keyword first.");
            return;
        }

        String question = keywordQuestionField.getText().trim();
        if (question.isEmpty()) {
            showErrorAlert("Empty Question", "Please enter a question first.");
            return;
        }

        String keyword = selectedKeyword;
        String studyMaterial = rawNotesArea.getText();

        new Thread(() -> {
            SwingUtilities.invokeLater(() -> setAiBusyState(true, null));
            try {
                String answer = aiService.askKeywordFollowUp(keyword, question, studyMaterial);
                SwingUtilities.invokeLater(() -> {
                    keywordExplanationArea.append("\n\nYou: " + question + "\n\nAI: " + answer);
                    keywordExplanationArea.setCaretPosition(
                            keywordExplanationArea.getDocument().getLength());
                    keywordQuestionField.setText("");
                    setAiBusyState(false, null);
                });
            } catch (AIServiceException ex) {
                SwingUtilities.invokeLater(() -> {
                    setAiBusyState(false, null);
                    showErrorAlert("Follow-up Error", ex.getMessage());
                });
            }
        }).start();
    }

    // New feature: free-form questions about any part of the notes.
    private void handleAskAiAboutNotes() {
        if (aiBusy) {
            return;
        }
        String question = askAiQuestionField.getText().trim();
        if (question.isEmpty()) {
            showErrorAlert("Empty Question",
                    "Type what you don't understand - e.g. 'explain the second paragraph' or 'what does the Clausius part mean?'");
            return;
        }
        String studyMaterial = rawNotesArea.getText();
        if (studyMaterial.trim().isEmpty()) {
            showErrorAlert("No Notes", "Paste your notes on the left first, then ask about them.");
            return;
        }

        new Thread(() -> {
            SwingUtilities.invokeLater(() -> setAiBusyState(true, null));
            try {
                String answer = aiService.askAboutNotes(question, studyMaterial);
                SwingUtilities.invokeLater(() -> {
                    askAiAnswerArea.append("You: " + question + "\n\nAI: " + answer + "\n\n");
                    askAiAnswerArea.setCaretPosition(askAiAnswerArea.getDocument().getLength());
                    askAiQuestionField.setText("");
                    setAiBusyState(false, null);
                });
            } catch (AIServiceException ex) {
                SwingUtilities.invokeLater(() -> {
                    setAiBusyState(false, null);
                    showErrorAlert("Ask AI Error", ex.getMessage());
                });
            }
        }, "AskAiWorker").start();
    }

    private void handleGenerateQuiz() {
        if (aiBusy) {
            return;
        }
        parseAndClampQuestionCount();

        final String studyMaterial = rawNotesArea.getText();
        final int count = questionCountValue;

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

    private void handleAskExplanationFollowUp() {
        if (aiBusy) {
            return;
        }
        if (storage.getQuestionCount() == 0) {
            showErrorAlert("No Quiz Loaded", "Generate a quiz first before asking a follow-up.");
            return;
        }
        String question = explanationQuestionField.getText().trim();
        if (question.isEmpty()) {
            showErrorAlert("Empty Question", "Please type a follow-up question first.");
            return;
        }
        final Question q = storage.getQuestions()[currentQuestionIndex];
        final String userAns = currentUserAnswers[currentQuestionIndex];
        final String followUp = question;

        setAiBusyState(true, null);

        new Thread(() -> {
            try {
                String answer = aiService.askExplanationFollowUp(q, userAns, followUp);
                SwingUtilities.invokeLater(() -> {
                    explanationOutputArea.append("\n\nYou: " + followUp + "\n\nAI: " + answer);
                    explanationOutputArea.setCaretPosition(
                            explanationOutputArea.getDocument().getLength());
                    explanationQuestionField.setText("");
                    setAiBusyState(false, null);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setAiBusyState(false, null);
                    showErrorAlert("Follow-up Error", ex.getMessage());
                });
            }
        }, "ExplainFollowUpWorker").start();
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
        if (quizProgressBar != null) {
            quizProgressBar.setValue((int) Math.round((currentQuestionIndex + 1) * 100.0 / total));
        }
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
            optionButtons[i].setBackground(theme.fieldFill);
            optionButtons[i].setForeground(theme.textBody);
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
                optionButtons[i].setBackground(theme.correctBg);
                optionButtons[i].setForeground(theme.correctText);
            } else if (isThisOptionPicked && !answeredCorrectly) {
                optionButtons[i].setBackground(theme.wrongBg);
                optionButtons[i].setForeground(theme.wrongText);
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
        JPanel heading = new JPanel(new BorderLayout(14, 7));
        heading.setOpaque(false);
        // Sunburst-style accent glyph before the screen title (reference design).
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        titleRow.setOpaque(false);
        JLabel glyph = new JLabel(new GlyphIcon(GlyphIcon.Kind.SUN, 26, theme.highlight));
        titleRow.add(glyph);
        titleRow.add(themedLabel(titleText, Font.BOLD, 29, "primary"));
        heading.add(titleRow, BorderLayout.NORTH);
        heading.add(themedLabel(subtitleText, Font.PLAIN, 14, "muted"), BorderLayout.CENTER);
        return heading;
    }

    private JLabel sectionTitle(String text) {
        return themedLabel(text, Font.BOLD, 18, "primary");
    }

    // Feature-card titles: HTML-wrapped so they never force a minimum width
    // on the header row (keeps the Full screen button's slot intact).
    private JLabel wrappingTitle(String text) {
        return wrappingLabel(text, Font.BOLD, 18, "primary");
    }

    private JLabel fieldCaption(String text) {
        return themedLabel(text, Font.BOLD, 11, "muted");
    }

    private JPanel createPill(String text) {
        RoundedPanel pill = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 11, 5), 16, false);
        tagPanel(pill, "accentTint");
        pill.setBackground(theme.accentTint);
        JLabel label = themedLabel(text, Font.BOLD, 11, darkMode ? "primary" : "body");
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
        bar.setUnitIncrement(28);
        // Blit scrolling reuses the already-drawn pixels on scroll instead of
        // repainting everything: dramatically smoother for shadowed cards.
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.BLIT_SCROLL_MODE);
        bar.setPreferredSize(new Dimension(14, 0));
        bar.setOpaque(false);
        // Empty corners + matching pane background keep the rounded box edges
        // uniform (no gray blocks where scrollbar tracks meet the border).
        scrollPane.setCorner(JScrollPane.LOWER_RIGHT_CORNER, null);
        scrollPane.setCorner(JScrollPane.LOWER_LEFT_CORNER, null);
        scrollPane.setCorner(JScrollPane.UPPER_RIGHT_CORNER, null);
        scrollPane.setCorner(JScrollPane.UPPER_LEFT_CORNER, null);
        scrollPane.setBackground(theme.fieldFill);
        bar.setBackground(theme.fieldFill);
        bar.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = theme.scrollThumb;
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
                // Track lane behind the thumb: light pill so the scrollbar
                // reads as a control on any background.
                g2.setColor(blend(theme.bgPage, Color.WHITE, 0.55f));
                g2.fillRoundRect(thumbBounds.x, thumbBounds.y,
                        thumbBounds.width, thumbBounds.height,
                        thumbBounds.width, thumbBounds.width);
                // Thumb: solid white with accent border - maximum contrast on
                // every surface (cards, cream, page, dark mode), always.
                boolean dragging = scrollbar.getValueIsAdjusting();
                g2.setColor(dragging ? theme.accent : Color.WHITE);
                g2.fillRoundRect(thumbBounds.x + 1, thumbBounds.y + 1,
                        Math.max(4, thumbBounds.width - 2),
                        Math.max(4, thumbBounds.height - 2), 10, 10);
                g2.setColor(theme.accent);
                g2.setStroke(new BasicStroke(dragging ? 2f : 1.6f));
                g2.drawRoundRect(thumbBounds.x + 1, thumbBounds.y + 1,
                        Math.max(4, thumbBounds.width - 2),
                        Math.max(4, thumbBounds.height - 2), 10, 10);
                g2.dispose();
            }
        });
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
        area.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        area.setToolTipText(title);
        area.setTabSize(4);
        return area;
    }

    // =====================================================================
    // CUSTOM PAINTED COMPONENTS (all resolve colours from `theme` at paint
    // time so a theme switch restyles them on the next repaint).
    // =====================================================================

    // Screen background like the reference: soft top-to-bottom gradient plus
    // faint rounded "cloud" blobs along the bottom edge.
    private static class PagePanel extends JPanel {
        PagePanel(LayoutManager layout) {
            super(layout);
            tagPanel(this, "page");
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Color top = blend(theme.bgPage, theme.accent, 0.10f);
            Color bottom = theme.bgPage;
            java.awt.GradientPaint gradient = new java.awt.GradientPaint(
                    0f, 0f, top, 0f, Math.max(1f, (float) getHeight()), bottom);
            g2.setPaint(gradient);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Faint cloud blobs hugging the bottom of the page.
            int w = getWidth();
            int h = getHeight();
            if (w > 200 && h > 300) {
                g2.setColor(blend(theme.bgPage, Color.WHITE, darkMode ? 0.05f : 0.55f));
                g2.fillOval(-70, h - 90, 260, 110);
                g2.fillOval(140, h - 60, 340, 130);
                g2.fillOval(w - 300, h - 100, 320, 120);
                g2.fillOval(w - 520, h - 55, 260, 110);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedPanel extends JPanel {
        private final int arc;
        private boolean shadow;

        RoundedPanel(LayoutManager layout, int arc, boolean shadow) {
            super(layout);
            this.arc = arc;
            this.shadow = shadow;
            setOpaque(false);
            if (getClientProperty("panelKind") == null) {
                putClientProperty("panelKind", "card");
            }
            setBackground(theme.card);
        }

        void setShadow(boolean enabled) {
            this.shadow = enabled;
            repaint();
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
                g2.setColor(theme.shadow);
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

    // Rounded line border that follows the active theme.
    private static class ThemeLineBorder extends AbstractBorder {
        private final int thickness;
        private final int arc;
        private final boolean accent;

        ThemeLineBorder(int thickness, int arc) {
            this(thickness, arc, false);
        }

        ThemeLineBorder(int thickness, int arc, boolean accent) {
            this.thickness = thickness;
            this.arc = arc;
            this.accent = accent;
        }

        private Color color() {
            return accent ? theme.accent : theme.border;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color());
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

    // Button styles resolved from the theme at paint time.
    private enum BtnStyle { PRIMARY, NEUTRAL, TINT, SIDEBAR }

    private static class RoundedButton extends JButton {
        private final BtnStyle style;
        private final int arc;

        RoundedButton(String text, BtnStyle style) {
            super(text);
            this.style = style;
            this.arc = CONTROL_ARC;
            setFont(uiFont(Font.BOLD, 14));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        }

        private Color baseFill() {
            switch (style) {
                case PRIMARY: return theme.buttonFill;
                case TINT:    return theme.accentTintDeep;
                case SIDEBAR: return theme.accent;
                default:      return theme.cardAlt;
            }
        }

        private Color hoverFill() {
            switch (style) {
                case PRIMARY: return theme.buttonHover;
                case TINT:    return theme.accent;
                case SIDEBAR: return theme.buttonHover;
                default:      return theme.accentTint;
            }
        }

        private Color edgeColor() {
            switch (style) {
                case PRIMARY: return theme.buttonEdge;
                case TINT:    return theme.accent;
                case SIDEBAR: return theme.buttonEdge;
                default:      return theme.border;
            }
        }

        private Color textColor() {
            switch (style) {
                case PRIMARY: return Color.WHITE;
                case SIDEBAR: return Color.WHITE;
                default:      return theme.textPrimary;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            Color fill = baseFill();
            if (!isEnabled()) {
                fill = blend(baseFill(), theme.card, 0.55f);
            } else if (getModel().isPressed()) {
                fill = blend(hoverFill(), Color.BLACK, 0.08f);
            } else if (getModel().isRollover()) {
                fill = hoverFill();
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width, height, arc, arc);
            g2.setColor(isEnabled() ? edgeColor() : blend(edgeColor(), theme.card, 0.55f));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1), arc, arc);
            g2.dispose();
            setForeground(textColor());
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
            setForeground(theme.textBody);
            setBackground(theme.fieldFill);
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
            boolean reviewColor = fill.equals(theme.correctBg) || fill.equals(theme.wrongBg);
            Color edge = theme.border;
            if (reviewColor) {
                edge = getForeground();
            } else if (isSelected()) {
                fill = theme.accentTint;
                edge = theme.accent;
            } else if (getModel().isRollover()) {
                fill = blend(theme.fieldFill, theme.accentTint, 0.5f);
                edge = theme.accent;
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1),
                    OPTION_ARC, OPTION_ARC);
            g2.setColor(edge);
            g2.setStroke(new BasicStroke(isSelected() || reviewColor ? 1.6f : 1f));
            g2.drawRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1),
                    OPTION_ARC, OPTION_ARC);
            g2.dispose();
            if (!reviewColor) {
                setForeground(theme.textBody);
            }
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
            g2.setColor(selected ? theme.accent : theme.scrollThumb);
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawOval(x + 1, y + 1, size - 3, size - 3);
            if (selected) {
                g2.setColor(theme.accent);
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

    // Small tappable keyword pill.
    private static class KeywordChip extends JButton {
        private final String keyword;
        private boolean active;

        KeywordChip(String keyword) {
            super(keyword);
            this.keyword = (keyword == null) ? "" : keyword.trim();
            setFont(uiFont(Font.BOLD, 13));
            setForeground(!darkMode ? theme.accentDark : theme.textPrimary);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        String getKeyword() {
            return keyword;
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? Color.WHITE : (!darkMode ? theme.accentDark : theme.textPrimary));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            Color fill = theme.accentTint;
            Color edge = theme.accentTintDeep;
            if (active) {
                fill = theme.accent;
                edge = theme.accentDark;
            } else if (getModel().isRollover()) {
                fill = theme.accentTintDeep;
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1), 16, 16);
            g2.setColor(edge);
            g2.setStroke(new BasicStroke(active ? 1.6f : 1f));
            g2.drawRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1), 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Expand button: always visible in the card header, static top-right slot.
    // Painted as a small pill with an expand glyph + "Full screen" text so it
    // reads clearly even when the card is squeezed by the split divider.
    private static class ExpandButton extends JButton {
        ExpandButton() {
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
            setToolTipText("Expand to full screen");
            setFont(uiFont(Font.BOLD, 12));
            setForeground(theme.textPrimary);
            // Compact fixed square; the bracket glyph fills it.
            setPreferredSize(new Dimension(34, 30));
            setMinimumSize(new Dimension(34, 30));
            setMaximumSize(new Dimension(34, 30));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            Color fill = getModel().isRollover() ? theme.accentTintDeep : theme.accentTint;
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width - 1, height - 1, 8, 8);
            g2.setColor(theme.accent);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(0, 0, width - 1, height - 1, 8, 8);

            // Expand glyph: four corner brackets pointing outward.
            g2.setColor(theme.accentDark);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int m = 7;
            int s = 6;
            g2.drawLine(m, m + s, m, m);
            g2.drawLine(m, m, m + s, m);
            g2.drawLine(width - 1 - m - s, m, width - 1 - m, m);
            g2.drawLine(width - 1 - m, m, width - 1 - m, m + s);
            g2.drawLine(m, height - 1 - m - s, m, height - 1 - m);
            g2.drawLine(m, height - 1 - m, m + s, height - 1 - m);
            g2.drawLine(width - 1 - m - s, height - 1 - m, width - 1 - m, height - 1 - m);
            g2.drawLine(width - 1 - m, height - 1 - m - s, width - 1 - m, height - 1 - m);
            g2.dispose();
        }
    }

    // Light/Dark mode toggle.
    private static class ThemeToggleButton extends JButton {
        ThemeToggleButton(String text, GlyphIcon.Kind iconKind) {
            super(text);
            setFont(uiFont(Font.BOLD, 12));
            setIcon(new GlyphIcon(iconKind, 14, theme.textPrimary));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            Color fill = isSelected() ? theme.navActiveFill : theme.navFill;
            if (!isSelected() && getModel().isRollover()) {
                fill = blend(theme.navFill, theme.accent, 0.35f);
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, width - 1, height - 1, 10, 10);
            g2.setColor(isSelected() ? theme.accent : blend(theme.sidebar, Color.WHITE, 0.55f));
            g2.setStroke(new BasicStroke(isSelected() ? 1.6f : 1f));
            g2.drawRoundRect(0, 0, width - 1, height - 1, 10, 10);
            g2.dispose();
            setForeground(isSelected() ? theme.textPrimary : blend(theme.textPrimary, theme.sidebar, 0.10f));
            super.paintComponent(g);
        }
    }

    // Accent colour swatch (fixed colour, selected ring follows the theme).
    private static class AccentSwatchButton extends JButton {
        private final Color swatchColor;

        AccentSwatchButton(Color color, String name) {
            super();
            this.swatchColor = color;
            setToolTipText(name + " accent");
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
            setPreferredSize(new Dimension(30, 30));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            int size = Math.min(width, height) - 8;
            int cx = (width - size) / 2;
            int cy = (height - size) / 2;
            g2.setColor(swatchColor);
            g2.fillOval(cx, cy, size, size);
            if (isSelected()) {
                g2.setColor(theme.textPrimary);
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(cx - 2, cy - 2, size + 4, size + 4);
            } else if (getModel().isRollover()) {
                g2.setColor(theme.scrollThumb);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawOval(cx - 1, cy - 1, size + 2, size + 2);
            }
            g2.dispose();
        }
    }

    // Thin, clean split-pane divider: a single soft vertical line, no dotted grip.
    private static class SlimSplitLineUI extends javax.swing.plaf.basic.BasicSplitPaneUI {
        static void install(JSplitPane pane) {
            SlimSplitLineUI ui = new SlimSplitLineUI();
            pane.setUI(ui);
        }

        @Override
        public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
            return new SlimDivider(this);
        }

        private static class SlimDivider extends javax.swing.plaf.basic.BasicSplitPaneDivider {
            SlimDivider(javax.swing.plaf.basic.BasicSplitPaneUI ui) {
                super(ui);
                setBorder(BorderFactory.createEmptyBorder());
                setBackground(theme.bgPage);
            }

            @Override
            public void paint(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(theme.bgPage);
                g2.fillRect(0, 0, w, h);
                int x = w / 2;
                // High-contrast accent line: thicker + soft glow behind it.
                g2.setColor(blend(theme.accent, theme.bgPage, 0.55f));
                g2.fillRect(x - 3, 0, 6, h);
                g2.setColor(theme.accent);
                g2.fillRect(x - 1, 0, 3, h);
                // Prominent drag handle: pill with left-right chevrons so the
                // resizable affordance is unmistakable.
                if (h > 60) {
                    int cy = h / 2;
                    int pillH = 46;
                    g2.setColor(theme.card);
                    g2.fillRoundRect(x - 11, cy - pillH / 2, 22, pillH, 12, 12);
                    g2.setColor(theme.accent);
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g2.drawRoundRect(x - 11, cy - pillH / 2, 22, pillH, 12, 12);
                    // Left chevron.
                    g2.drawLine(x - 5, cy - 5, x - 8, cy);
                    g2.drawLine(x - 8, cy, x - 5, cy + 5);
                    // Right chevron.
                    g2.drawLine(x + 5, cy - 5, x + 8, cy);
                    g2.drawLine(x + 8, cy, x + 5, cy + 5);
                }
                g2.dispose();
            }
        }
    }

    // Big rectangle nav button for the workspace section.
    // White rounded pill nav button with a small accent icon, matching the
    // reference design's sidebar. Active: white fill + accent left notch.
    private static class SideNavButton extends JButton {
        private boolean active;
        private final GlyphIcon.Kind kind;

        SideNavButton(String text, GlyphIcon.Kind kind) {
            super(text);
            this.kind = kind;
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 10));
            setFont(uiFont(Font.BOLD, 13));
            setIconTextGap(10);
            setForeground(theme.textPrimary);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
            setIcon(new GlyphIcon(kind, 17, theme.accent));
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? theme.textPrimary
                    : blend(theme.textPrimary, theme.sidebar, 0.12f));
            repaint();
        }

        boolean isActive() {
            return active;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            g2.setColor(active ? theme.navActiveFill : theme.navFill);
            g2.fillRoundRect(0, 0, Math.max(0, width - 1), Math.max(0, height - 1), 14, 14);
            if (active) {
                g2.setColor(theme.accent);
                g2.fillRoundRect(3, height / 2 - 9, 4, 18, 4, 4);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Tiny geometric glyphs drawn with strokes, tinted per paint call.
    private static class GlyphIcon implements Icon {
        enum Kind {
            HOUSE, CHAT, CARDS, GEAR, SUN, MOON, BULB, CAP, SPARKLE, STAR,
            PAPERCLIP, UPLOAD, WAND, DOC, HEART, CHART, REFRESH, BOOKMARK,
            MEGAPHONE, FLOPPY
        }

        private final Kind kind;
        private final int size;
        private Color color;

        GlyphIcon(Kind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(Math.max(1.4f, size / 12f),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int w = size;
            int h = size;
            switch (kind) {
                case HOUSE:
                    g2.drawLine(x + w/2, y + 1, x + 1, y + h/2 - 1);
                    g2.drawLine(x + w/2, y + 1, x + w - 1, y + h/2 - 1);
                    g2.drawLine(x + 3, y + h/2 - 2, x + 3, y + h - 2);
                    g2.drawLine(x + w - 3, y + h/2 - 2, x + w - 3, y + h - 2);
                    g2.drawLine(x + 3, y + h - 2, x + w - 3, y + h - 2);
                    break;
                case CHAT:
                    g2.drawRoundRect(x + 1, y + 1, w - 2, h - 5, 4, 4);
                    g2.fillOval(x + w/2 - 5, y + h/2 - 4, 2, 2);
                    g2.fillOval(x + w/2 - 1, y + h/2 - 4, 2, 2);
                    g2.fillOval(x + w/2 + 3, y + h/2 - 4, 2, 2);
                    g2.drawLine(x + 5, y + h - 4, x + 4, y + h - 1);
                    g2.drawLine(x + 5, y + h - 4, x + 9, y + h - 4);
                    break;
                case CARDS:
                    g2.drawRoundRect(x + 1, y + 3, w - 6, h - 6, 3, 3);
                    g2.drawRoundRect(x + 5, y + 1, w - 6, h - 6, 3, 3);
                    break;
                case GEAR:
                case SUN:
                    g2.fillOval(x + w/2 - 3, y + h/2 - 3, 6, 6);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.toRadians(i * 45);
                        g2.drawLine(x + w/2 + (int) Math.round(Math.cos(a) * 5),
                                y + h/2 + (int) Math.round(Math.sin(a) * 5),
                                x + w/2 + (int) Math.round(Math.cos(a) * 8),
                                y + h/2 + (int) Math.round(Math.sin(a) * 8));
                    }
                    break;
                case MOON:
                    g2.fillArc(x + 3, y + 2, w - 4, h - 4, 90, -180);
                    g2.fillArc(x + 1, y + 2, w - 6, h - 4, 0, 180);
                    break;
                case BULB:
                    g2.fillOval(x + w/2 - 4, y + 2, 8, 8);
                    g2.drawRect(x + w/2 - 2, y + 10, 4, 3);
                    g2.drawLine(x + w/2 - 1, y + h - 1, x + w/2 + 1, y + h - 1);
                    break;
                case CAP:
                    g2.drawLine(x + w/2, y + 2, x + 1, y + 7);
                    g2.drawLine(x + w/2, y + 2, x + w - 1, y + 7);
                    g2.drawLine(x + 1, y + 7, x + w/2, y + 11);
                    g2.drawLine(x + w - 1, y + 7, x + w/2, y + 11);
                    g2.drawLine(x + w/2, y + 11, x + w/2, y + h - 2);
                    break;
                case SPARKLE:
                    g2.drawLine(x + w/2, y + 1, x + w/2, y + h - 1);
                    g2.drawLine(x + 1, y + h/2, x + w - 1, y + h/2);
                    g2.drawLine(x + 3, y + 3, x + w - 4, y + h - 4);
                    g2.drawLine(x + w - 4, y + 3, x + 3, y + h - 4);
                    break;
                case STAR:
                {
                    int cx = x + w/2;
                    int cy = y + h/2;
                    int r = w/2 - 1;
                    int[] px = new int[10];
                    int[] py = new int[10];
                    for (int i = 0; i < 10; i++) {
                        double a = Math.toRadians(i * 36 - 90);
                        double rad = (i % 2 == 0) ? r : r * 0.45;
                        px[i] = (int) Math.round(cx + Math.cos(a) * rad);
                        py[i] = (int) Math.round(cy + Math.sin(a) * rad);
                    }
                    g2.fillPolygon(px, py, 10);
                    break;
                }
                case PAPERCLIP:
                    g2.drawRoundRect(x + w/2 - 3, y + 1, 6, h - 2, 4, 4);
                    g2.drawLine(x + w/2 - 3, y + 4, x + w/2 - 3, y + h - 4);
                    break;
                case UPLOAD:
                    g2.drawRoundRect(x + 1, y + h/2, w - 2, h/2 - 1, 3, 3);
                    g2.drawLine(x + w/2, y + 1, x + w/2, y + h/2);
                    g2.drawLine(x + w/2 - 3, y + 4, x + w/2, y + 1);
                    g2.drawLine(x + w/2 + 3, y + 4, x + w/2, y + 1);
                    break;
                case WAND:
                    g2.drawLine(x + 3, y + h - 2, x + w - 4, y + 2);
                    g2.drawLine(x + w - 2, y + 2, x + w - 2, y + 5);
                    g2.drawLine(x + w - 2, y + 5, x + w - 5, y + 2);
                    g2.drawLine(x + w - 2, y + 2, x + w - 5, y + 5);
                    g2.drawLine(x + w - 5, y + 2, x + w - 2, y + 5);
                    g2.fillOval(x + 2, y + 2, 2, 2);
                    g2.fillOval(x + 7, y + 1, 2, 2);
                    break;
                case DOC:
                    g2.drawRoundRect(x + 3, y + 1, w - 6, h - 2, 3, 3);
                    g2.drawLine(x + 6, y + 4, x + w - 5, y + 4);
                    g2.drawLine(x + 6, y + 7, x + w - 5, y + 7);
                    g2.drawLine(x + 6, y + 10, x + w - 7, y + 10);
                    break;
                case HEART:
                {
                    g2.fillOval(x + 1, y + 2, w/2, h/2);
                    g2.fillOval(x + w/2 - 1, y + 2, w/2, h/2);
                    int[] px = {x + 2, x + w/2, x + w - 2};
                    int[] py = {y + h/2, y + h - 1, y + h/2};
                    g2.fillPolygon(px, py, 3);
                    break;
                }
                case CHART:
                    g2.drawLine(x + 2, y + h - 2, x + w - 2, y + h - 2);
                    g2.drawLine(x + 2, y + h - 2, x + 2, y + 2);
                    g2.fillRect(x + 4, y + h - 7, 3, 5);
                    g2.fillRect(x + w/2 - 1, y + h - 9, 3, 7);
                    g2.fillRect(x + w - 6, y + h - 12, 3, 10);
                    break;
                case REFRESH:
                    g2.drawArc(x + 2, y + 2, w - 5, h - 5, 30, 300);
                    g2.drawLine(x + w - 3, y + 2, x + w - 3, y + 6);
                    g2.drawLine(x + w - 3, y + 2, x + w - 7, y + 2);
                    break;
                case BOOKMARK:
                    g2.drawRoundRect(x + 3, y + 1, w - 6, h - 2, 3, 3);
                    g2.drawLine(x + 3, y + h - 5, x + w/2, y + h - 9);
                    g2.drawLine(x + w - 3, y + h - 5, x + w/2, y + h - 9);
                    break;
                case MEGAPHONE:
                    g2.drawLine(x + 2, y + h/2, x + w - 5, y + 2);
                    g2.drawLine(x + w - 5, y + 2, x + w - 5, y + h - 2);
                    g2.drawLine(x + w - 5, y + h - 2, x + 2, y + h/2);
                    g2.fillOval(x + 1, y + h/2 - 3, 5, 6);
                    break;
                case FLOPPY:
                    g2.drawRoundRect(x + 1, y + 1, w - 2, h - 2, 3, 3);
                    g2.drawRect(x + w/2 - 3, y + 1, 6, 5);
                    g2.drawRect(x + 4, y + h - 8, w - 8, 6);
                    break;
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    // =====================================================================
    // MIND MAP CANVAS: renders the tree radially, supports zoom, drag,
    // selection, expand/collapse, and PNG/PDF export.
    // =====================================================================
    private class MindMapCanvas extends JPanel {
        private static final int NODE_W = 150;
        private static final int NODE_H = 46;

        private MindMap map;
        private MindMapNode selected;
        private double zoom = 1.0;
        private double offsetX = 40;
        private double offsetY = 40;
        private MindMapNode dragNode;
        private double dragStartX;
        private double dragStartY;

        MindMapCanvas() {
            setBackground(theme.bgPage);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    MindMapNode hit = nodeAt(e.getX(), e.getY());
                    if (hit != null) {
                        setSelectedNode(hit);
                        // Double-check collapse hotspot (right edge circle).
                        if (hit.childCount > 0 && e.getX() >= nodeRight(hit) - 18
                                && e.getX() <= nodeRight(hit) - 2
                                && e.getY() >= nodeY(hit) + NODE_H / 2 - 8
                                && e.getY() <= nodeY(hit) + NODE_H / 2 + 8) {
                            hit.collapsed = !hit.collapsed;
                            relayout();
                        } else {
                            dragNode = hit;
                            dragStartX = e.getX() - hit.x;
                            dragStartY = e.getY() - hit.y;
                        }
                    } else {
                        setSelectedNode(null);
                        dragNode = null;
                    }
                    repaint();
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (dragNode != null) {
                        dragNode.x = (e.getX() - dragStartX);
                        dragNode.y = (e.getY() - dragStartY);
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    dragNode = null;
                }

                @Override
                public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                    double factor = e.getWheelRotation() < 0 ? 1.1 : 0.9;
                    zoom = Math.max(0.3, Math.min(2.5, zoom * factor));
                    relayout();
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
            addMouseWheelListener(mouse);
        }

        void setMap(MindMap newMap) {
            this.map = newMap;
            this.zoom = 1.0;
            this.offsetX = 40;
            this.offsetY = 40;
            relayout();
            repaint();
        }

        MindMapNode getSelectedNode() {
            return selected;
        }

        void setSelectedNode(MindMapNode node) {
            this.selected = node;
            repaint();
        }

        // Layout: root at centre, subtopics on a ring, details fan outward.
        void relayout() {
            if (map == null || map.root == null) {
                setPreferredSize(new Dimension(400, 360));
                revalidate();
                return;
            }
            int width = Math.max(600, (int) (getWidth() / zoom));
            int height = Math.max(460, (int) (760 * zoom));
            int cx = width / 2;
            int cy = height / 2;
            map.root.x = cx - NODE_W / 2.0;
            map.root.y = cy - NODE_H / 2.0;
            int subs = map.root.childCount;
            for (int i = 0; i < subs; i++) {
                MindMapNode sub = map.root.children[i];
                double angle = (Math.PI * 2 * i) / Math.max(1, subs) - Math.PI / 2;
                int radius = Math.min(width, height) / 3;
                double sx = cx + Math.cos(angle) * radius - NODE_W / 2.0;
                double sy = cy + Math.sin(angle) * radius - NODE_H / 2.0;
                if (!sub.userMoved) {
                    sub.x = sx;
                    sub.y = sy;
                }
                // Details fan below their subtopic.
                if (!sub.collapsed) {
                    int details = sub.childCount;
                    for (int d = 0; d < details; d++) {
                        MindMapNode detail = sub.children[d];
                        double dAngle = angle + (d - (details - 1) / 2.0) * 0.45;
                        int detailRadius = radius + 150;
                        if (!detail.userMoved) {
                            detail.x = cx + Math.cos(dAngle) * detailRadius - NODE_W / 2.0;
                            detail.y = cy + Math.sin(dAngle) * detailRadius - NODE_H / 2.0;
                        }
                    }
                }
            }
            setPreferredSize(new Dimension((int) (width * zoom) + 60, (int) (height * zoom) + 60));
            revalidate();
        }

        private double nodeX(MindMapNode n) {
            return n.x;
        }

        private double nodeY(MindMapNode n) {
            return n.y;
        }

        private double nodeRight(MindMapNode n) {
            return n.x + NODE_W;
        }

        private MindMapNode nodeAt(int px, int py) {
            if (map == null || map.root == null) {
                return null;
            }
            // Reverse order so topmost drawn nodes are hit first.
            MindMapNode found = findNode(map.root, px, py);
            return found;
        }

        private MindMapNode findNode(MindMapNode node, int px, int py) {
            if (!node.collapsed) {
                for (int i = node.childCount - 1; i >= 0; i--) {
                    MindMapNode hit = findNode(node.children[i], px, py);
                    if (hit != null) {
                        return hit;
                    }
                }
            }
            if (px >= node.x && px <= node.x + NODE_W
                    && py >= node.y && py <= node.y + NODE_H) {
                return node;
            }
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(theme.bgPage);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (map == null || map.root == null) {
                g2.setColor(theme.textMuted);
                g2.setFont(uiFont(Font.ITALIC, 14));
                String msg = "Generate a mind map to see it here.";
                int textW = g2.getFontMetrics().stringWidth(msg);
                g2.drawString(msg, (getWidth() - textW) / 2, getHeight() / 2);
                g2.dispose();
                return;
            }
            g2.translate(offsetX, offsetY);
            g2.scale(zoom, zoom);
            Color[] branchColors = {
                    Color.decode("#5B8DEF"), Color.decode("#3FBF7F"),
                    Color.decode("#FFB020"), Color.decode("#E84393"),
                    Color.decode("#9B59D0"), Color.decode("#E74C3C"),
                    Color.decode("#2BB3C0"), Color.decode("#8BC34A")
            };
            drawBranches(g2, map.root, branchColors);
            drawNode(g2, map.root, branchColors[0], true);
            for (int i = 0; i < map.root.childCount; i++) {
                drawSubTree(g2, map.root.children[i], branchColors[i % branchColors.length]);
            }
            g2.dispose();
        }

        private void drawBranches(Graphics2D g2, MindMapNode root, Color[] colors) {
            for (int i = 0; i < root.childCount; i++) {
                MindMapNode sub = root.children[i];
                g2.setColor(colors[i % colors.length]);
                g2.setStroke(new BasicStroke(2.4f));
                g2.drawLine((int) (root.x + NODE_W / 2.0), (int) (root.y + NODE_H / 2.0),
                        (int) (sub.x + NODE_W / 2.0), (int) (sub.y + NODE_H / 2.0));
                if (!sub.collapsed) {
                    g2.setStroke(new BasicStroke(1.4f));
                    for (int d = 0; d < sub.childCount; d++) {
                        MindMapNode detail = sub.children[d];
                        g2.drawLine((int) (sub.x + NODE_W / 2.0), (int) (sub.y + NODE_H / 2.0),
                                (int) (detail.x + NODE_W / 2.0), (int) (detail.y + NODE_H / 2.0));
                    }
                }
            }
        }

        private void drawSubTree(Graphics2D g2, MindMapNode sub, Color branchColor) {
            drawNode(g2, sub, branchColor, false);
            if (!sub.collapsed) {
                for (int d = 0; d < sub.childCount; d++) {
                    drawNode(g2, sub.children[d], branchColor, false);
                }
            }
        }

        private void drawNode(Graphics2D g2, MindMapNode node, Color branchColor, boolean isRoot) {
            int x = (int) node.x;
            int y = (int) node.y;
            int arc = isRoot ? 20 : 14;
            boolean isSelected = node == selected;
            Color fill = isRoot ? theme.accent : theme.card;
            g2.setColor(fill);
            g2.fillRoundRect(x, y, NODE_W, NODE_H, arc, arc);
            g2.setColor(isSelected ? theme.highlight : branchColor);
            g2.setStroke(new BasicStroke(isSelected ? 2.6f : 1.5f));
            g2.drawRoundRect(x, y, NODE_W, NODE_H, arc, arc);
            // Label (wrapped to two lines max).
            g2.setColor(isRoot ? Color.WHITE : theme.textBody);
            g2.setFont(uiFont(Font.BOLD, isRoot ? 14 : 12));
            String label = node.label;
            if (label.length() > 22) {
                label = label.substring(0, 21) + "\u2026";
            }
            FontMetrics fm = g2.getFontMetrics();
            int textX = x + 10;
            int textY = y + NODE_H / 2 - fm.getHeight() / 2 + fm.getAscent();
            g2.drawString(label, textX, textY);
            // Collapse indicator circle at the right edge.
            if (node.childCount > 0) {
                int cx = x + NODE_W - 10;
                int cy = y + NODE_H / 2;
                g2.setColor(branchColor);
                g2.fillOval(cx - 7, cy - 7, 14, 14);
                g2.setColor(Color.WHITE);
                g2.setFont(uiFont(Font.BOLD, 10));
                g2.drawString(node.collapsed ? "+" : "-", cx - 3, cy + 4);
            }
        }

        // Renders the map into an image at 2x for crisp export.
        java.awt.image.BufferedImage renderToImage() {
            relayout();
            int width = Math.max(1200, getPreferredSize().width);
            int height = Math.max(800, getPreferredSize().height);
            java.awt.image.BufferedImage image =
                    new java.awt.image.BufferedImage(width, height,
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            paintComponent(g2);
            g2.dispose();
            return image;
        }

        void exportPng(File target) throws IOException {
            javax.imageio.ImageIO.write(renderToImage(), "png", target);
        }

        void exportPdf(File target, MindMap mapData) throws IOException {
            MindMapPdfWriter.write(renderToImage(), mapData, target);
        }
    }

    // Minimal single-page PDF writer: embeds the map image and a title line.
    private static class MindMapPdfWriter {
        static void write(java.awt.image.BufferedImage image, MindMap map, File target)
                throws IOException {
            byte[] jpeg = toJpegBytes(image);
            int imgObj = 4;
            int contentObj = 5;
            int pagesObj = 3;
            int catalogObj = 1;

            StringBuilder objects = new StringBuilder();
            objects.append("1 0 obj\n<< /Type /Catalog /Pages 3 0 R >>\nendobj\n");
            objects.append("2 0 obj\n<< /Type /Page /Parent 3 0 R /MediaBox [0 0 1191 842] ")
                    .append("/Resources << /XObject << /Im1 4 0 R >> /Font << /F1 6 0 R >> >> ")
                    .append("/Contents 5 0 R >>\nendobj\n");
            objects.append("3 0 obj\n<< /Type /Pages /Kids [2 0 R] /Count 1 >>\nendobj\n");

            String safeTitle = (map == null ? "Mind Map" : map.title)
                    .replace("\\", "").replace("(", "[").replace(")", "]");
            String contentText =
                    "q\n1191 0 0 760 0 82 cm /Im1 Do\nQ\n"
                    + "BT /F1 16 Tf 30 40 Td (" + safeTitle + ") Tj ET\n";
            byte[] contentBytes = contentText.getBytes(StandardCharsets.US_ASCII);
            objects.append("4 0 obj\n<< /Type /XObject /Subtype /Image /Width ")
                    .append(image.getWidth()).append(" /Height ").append(image.getHeight())
                    .append(" /ColorSpace /DeviceRGB /BitsPerComponent 8 ")
                    .append("/Filter /DCTDecode /Length ").append(jpeg.length).append(" >>\nstream\n");
            objects.append("5 0 obj\n<< /Length ").append(contentBytes.length)
                    .append(" >>\nstream\n");
            objects.append("6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

            byte[] header = objects.toString().substring(
                    0, objects.indexOf("4 0 obj")).getBytes(StandardCharsets.US_ASCII);
            // Recompute offsets by building the file sequentially.
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            java.util.List<Integer> offsets = new java.util.ArrayList<>();
            out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));

            byte[] obj1 = "1 0 obj\n<< /Type /Catalog /Pages 3 0 R >>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
            byte[] obj2 = ("2 0 obj\n<< /Type /Page /Parent 3 0 R /MediaBox [0 0 1191 842] "
                    + "/Resources << /XObject << /Im1 4 0 R >> /Font << /F1 6 0 R >> >> "
                    + "/Contents 5 0 R >>\nendobj\n").getBytes(StandardCharsets.US_ASCII);
            byte[] obj3 = "3 0 obj\n<< /Type /Pages /Kids [2 0 R] /Count 1 >>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
            byte[] obj4Head = ("4 0 obj\n<< /Type /XObject /Subtype /Image /Width "
                    + image.getWidth() + " /Height " + image.getHeight()
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "
                    + jpeg.length + " >>\nstream\n").getBytes(StandardCharsets.US_ASCII);
            byte[] obj4Tail = "\nendstream\nendobj\n".getBytes(StandardCharsets.US_ASCII);
            byte[] obj5Head = ("5 0 obj\n<< /Length " + contentBytes.length
                    + " >>\nstream\n").getBytes(StandardCharsets.US_ASCII);
            byte[] obj5Tail = "\nendstream\nendobj\n".getBytes(StandardCharsets.US_ASCII);
            byte[] obj6 = "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n".getBytes(StandardCharsets.US_ASCII);

            offsets.add(out.size()); out.write(obj1);
            offsets.add(out.size()); out.write(obj2);
            offsets.add(out.size()); out.write(obj3);
            offsets.add(out.size()); out.write(obj4Head);
            out.write(jpeg);
            out.write(obj4Tail);
            offsets.add(out.size()); out.write(obj5Head);
            out.write(contentBytes);
            out.write(obj5Tail);
            offsets.add(out.size()); out.write(obj6);

            int xrefStart = out.size();
            StringBuilder xref = new StringBuilder();
            xref.append("xref\n0 7\n0000000000 65535 f \n");
            for (int i = 0; i < offsets.size(); i++) {
                xref.append(String.format("%010d 00000 n \n", offsets.get(i)));
            }
            xref.append("trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n")
                    .append(xrefStart).append("\n%%EOF\n");
            out.write(xref.toString().getBytes(StandardCharsets.US_ASCII));

            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(target)) {
                fos.write(out.toByteArray());
            }
        }

        private static byte[] toJpegBytes(java.awt.image.BufferedImage image) throws IOException {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(image, "jpg", bos);
            return bos.toByteArray();
        }
    }

    // FlowLayout that wraps to the available width inside a scroll pane.
    private static class WrapLayoutPanel extends JPanel implements Scrollable {
        WrapLayoutPanel(int align, int hgap, int vgap) {
            super(new FlowLayout(align, hgap, vgap));
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(40, visibleRect.height - 20);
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
            return Math.max(80, visibleRect.height - 40);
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

    // =====================================================================
    // FEATURE EXPANDER: pops a feature card out into a large overlay dialog
    // so one feature can be used comfortably without the others cluttering
    // the screen. Closing the dialog (or pressing its expand button again)
    // puts the card back exactly where it was.
    // =====================================================================
    private class FeatureExpander {
        private final JFrame owner;
        private JDialog dialog;
        private JComponent expandedCard;
        private Container originalParent;
        private int originalIndex;

        FeatureExpander(JFrame owner) {
            this.owner = owner;
        }

        // Recolours the open overlay dialog after a theme switch.
        void retheme() {
            if (dialog != null && dialog.isShowing()) {
                dialog.getContentPane().setBackground(theme.bgPage);
                applyThemeToTree(dialog.getContentPane());
                dialog.repaint();
            }
        }

        void toggle(JComponent card, String title) {
            if (expandedCard == card && dialog != null && dialog.isShowing()) {
                dialog.dispose();
                return;
            }
            if (expandedCard != null && dialog != null && dialog.isShowing()) {
                dialog.dispose();
            }
            originalParent = card.getParent();
            originalIndex = -1;
            for (int i = 0; i < originalParent.getComponentCount(); i++) {
                if (originalParent.getComponent(i) == card) {
                    originalIndex = i;
                    break;
                }
            }
            originalParent.remove(card);
            originalParent.revalidate();
            originalParent.repaint();

            dialog = new JDialog(owner, title + "  -  Full Screen");
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            JPanel wrap = new PagePanel(new BorderLayout());
            wrap.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));
            // Let the card breathe: drop the fixed preferred sizes inside the dialog.
            card.setPreferredSize(null);
            card.setMaximumSize(null);
            wrap.add(card, BorderLayout.CENTER);
            dialog.setContentPane(wrap);
            dialog.setSize(Math.max(720, owner.getWidth() - 140), Math.max(520, owner.getHeight() - 120));
            dialog.setLocationRelativeTo(owner);
            dialog.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    restore();
                }
            });
            expandedCard = card;
            dialog.setVisible(true);
        }

        private void restore() {
            if (expandedCard == null || originalParent == null) {
                return;
            }
            JComponent card = expandedCard;
            Container parent = dialog != null ? dialog.getContentPane() : null;
            if (parent != null) {
                // Detach from the dialog before it is torn down.
                for (int i = 0; i < parent.getComponentCount(); i++) {
                    if (parent.getComponent(i) instanceof JPanel && ((JPanel) parent.getComponent(i)).getComponentCount() > 0) {
                        // no-op; the wrap panel owns the card
                    }
                }
            }
            Container wrap = card.getParent();
            if (wrap != null) {
                wrap.remove(card);
            }
            if (originalIndex >= 0 && originalIndex <= originalParent.getComponentCount()) {
                originalParent.add(card, originalIndex);
            } else {
                originalParent.add(card);
            }
            card.setPreferredSize(null);
            card.setMaximumSize(null);
            originalParent.revalidate();
            originalParent.repaint();
            expandedCard = null;
            originalParent = null;
            dialog = null;
        }
    }

    // Test hooks for automated UI verification.
    void setTestMindMap(MindMap map) {
        this.currentMindMap = map;
        if (mindMapCanvas != null) {
            mindMapCanvas.setMap(map);
        }
    }

    void exportTestMindMapPng(File target) throws IOException {
        mindMapCanvas.exportPng(target);
    }

    void exportTestMindMapPdf(File target) throws IOException {
        mindMapCanvas.exportPdf(target, currentMindMap);
    }

    int getTestMindMapCount() {
        return storage.getMindMapCount();
    }

    void reloadTestStorage() throws IOException, StorageFullException, InvalidQuizConfigException {
        persistenceManager.loadAllFromFiles(storage);
    }

    // Focus Mode test hooks.
    boolean isTestFocusRunning() {
        return focusRunning && !focusPaused;
    }

    boolean isTestFocusNavActive() {
        return navFocusBtn != null && navFocusBtn.isActive();
    }

    String getTestMiniTimerText() {
        return focusMiniTimeLabel == null ? "?" : focusMiniTimeLabel.getText();
    }

    boolean isTestMiniFlickering() {
        return focusMiniFlicker;
    }

    void clickTestMiniTimer() {
        // Simulate the real click path (mouse listeners on the mini panel).
        if (focusMiniPanel != null) {
            for (java.awt.event.MouseListener l : focusMiniPanel.getMouseListeners()) {
                l.mouseClicked(new java.awt.event.MouseEvent(focusMiniPanel,
                        java.awt.event.MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
                        0, 10, 10, 1, false));
            }
        }
    }

    void adjustTestFocusStudy(int delta) {
        adjustFocusMinutes(true, delta);
    }

    void setTestFocusStudyText(String text) {
        focusStudyField.setText(text);
        clampFocusStepper(true);
    }

    int getTestFocusStudyMinutes() {
        return focusStudyMinutes;
    }

    void testCompleteBreakQuickly() {
        // Simulate an expired short break without waiting 5 minutes.
        resetFocusPhase(1);
        focusPhaseTotalMillis = 200; // 200ms
        focusPhaseEndMillis = System.currentTimeMillis() + 200;
        focusRunning = true;
        focusPaused = false;
        startFocusTick();
    }

    long getTestFocusRemainingMillis() {
        return focusRemainingMillis();
    }

    int getTestFocusPhase() {
        return focusPhase;
    }

    void forceTestPhaseBreak() {
        resetFocusPhase(1);
    }

    void testSkipPhase() {
        if (focusRunning || focusPaused) {
            // Silently advance without the completion dialog.
            stopFocusTick();
            focusRunning = false;
            focusPaused = false;
            advanceFocusPhase(true);
        }
    }

    void setTestFlashcardDeck(AIService.Flashcard[] deck) {
        this.flashcardDeck = deck;
        this.currentFlashcardIndex = 0;
        this.flashcardShowingBack = false;
        renderCurrentFlashcard();
    }

    void flipTestFlashcard() {
        flipCurrentFlashcard();
    }

    private void showErrorAlert(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StudyAssistantApp().setVisible(true));
    }
}
