    // SummaryNote.java
public class SummaryNote extends StudyContent {
    private static final int MAX_KEYWORDS = 15;
    private static final int MAX_KEY_POINTS = 15;

    private String summaryText;
    private String[] keywords;
    private int keywordCount;
    private String[] keyPoints;
    private int pointCount;

    public SummaryNote(String id, String title, String rawText, String summaryText) {
        super(id, title, rawText);
        this.summaryText = summaryText;
        this.keywords = new String[MAX_KEYWORDS];
        this.keywordCount = 0;
        this.keyPoints = new String[MAX_KEY_POINTS];
        this.pointCount = 0;
    }

    public void addKeyword(String keyword) throws StorageFullException {
        if (keywordCount >= MAX_KEYWORDS) {
            throw new StorageFullException("Maximum keywords limit reached.");
        }
        keywords[keywordCount++] = keyword;
    }

    public void addKeyPoint(String point) throws StorageFullException {
        if (pointCount >= MAX_KEY_POINTS) {
            throw new StorageFullException("Maximum key points limit reached.");
        }
        keyPoints[pointCount++] = point;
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

    @Override
    public String formatForFile() {
        // TODO: Format fields using a delimiter ("|") for notes.txt
        return id + "|" + title + "|" + summaryText;
    }
}

   
