// SummaryNote.java
public class SummaryNote extends StudyContent {
    public static final int MAX_KEYWORDS = 15;
    public static final int MAX_KEY_POINTS = 15;

    private String summaryText;
    private String[] keywords;
    private int keywordCount;
    private String[] keyPoints;
    private int pointCount;

    public SummaryNote(String id, String title, String rawText, String summaryText) {
        super(id, title, rawText);
        this.summaryText = (summaryText == null) ? "" : summaryText.trim();
        this.keywords = new String[MAX_KEYWORDS];
        this.keywordCount = 0;
        this.keyPoints = new String[MAX_KEY_POINTS];
        this.pointCount = 0;
    }

    public void addKeyword(String keyword) throws StorageFullException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return;
        }
        if (keywordCount >= MAX_KEYWORDS) {
            throw new StorageFullException("Maximum keywords limit reached (" + MAX_KEYWORDS + ").");
        }
        keywords[keywordCount++] = keyword.trim();
    }

    public void addKeyPoint(String point) throws StorageFullException {
        if (point == null || point.trim().isEmpty()) {
            return;
        }
        if (pointCount >= MAX_KEY_POINTS) {
            throw new StorageFullException("Maximum key points limit reached (" + MAX_KEY_POINTS + ").");
        }
        keyPoints[pointCount++] = point.trim();
    }

    public String getSummaryText() {
        return summaryText;
    }

    public String[] getKeywords() {
        return keywords;
    }

    public int getKeywordCount() {
        return keywordCount;
    }

    public String[] getKeyPoints() {
        return keyPoints;
    }

    public int getPointCount() {
        return pointCount;
    }

    @Override
    public String getContentType() {
        return "SUMMARY_NOTE";
    }

    private String sanitize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    private String joinArray(String[] items, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(";;");
            }
            sb.append(sanitize(items[i]));
        }
        return sb.toString();
    }

    @Override
    public String formatForFile() {
        return getContentType() + "|"
                + sanitize(id) + "|"
                + sanitize(title) + "|"
                + sanitize(rawText) + "|"
                + sanitize(summaryText) + "|"
                + joinArray(keywords, keywordCount) + "|"
                + joinArray(keyPoints, pointCount);
    }
}