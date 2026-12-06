// StudyContent.java
public abstract class StudyContent {
    protected String id;
    protected String title;
    protected String rawText;

    public StudyContent(String id, String title, String rawText) {
        this.id = (id == null) ? "" : id.trim();
        this.title = (title == null) ? "" : title.trim();
        this.rawText = (rawText == null) ? "" : rawText;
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