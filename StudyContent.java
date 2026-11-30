  // StudyContent.java
public abstract class StudyContent {
    protected String id;
    protected String title;
    protected String rawText;

    public StudyContent(String id, String title, String rawText) {
        this.id = id;
        this.title = title;
        this.rawText = rawText;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getRawText() {
        return rawText;
    }

    public abstract String getContentType();

    public abstract String formatForFile();
}

