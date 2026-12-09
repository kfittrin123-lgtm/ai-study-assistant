// LibraryItem.java
// An item in My Study Library: uploaded document or saved artefact
// (mind map, note). Stored as extracted text + metadata.
public class LibraryItem {
    public static final int MAX_ITEMS = 100;

    public String id;
    public String title;          // user-editable custom title
    public String fileName;       // original file name ("" for pasted text)
    public String fileType;       // PDF / DOCX / PPTX / TXT / MD / NOTE / MINDMAP
    public String subject;        // user-assigned folder/subject label
    public String uploadStamp;    // e.g. 2026-12-09 14:05
    public String content;        // extracted text or artefact payload

    public LibraryItem(String id, String title, String fileName,
            String fileType, String subject, String uploadStamp, String content) {
        this.id = (id == null) ? "LIB-1" : id;
        this.title = (title == null || title.trim().isEmpty()) ? "Untitled" : title.trim();
        this.fileName = (fileName == null) ? "" : fileName;
        this.fileType = (fileType == null || fileType.trim().isEmpty()) ? "TXT" : fileType.trim();
        this.subject = (subject == null || subject.trim().isEmpty()) ? "General" : subject.trim();
        this.uploadStamp = (uploadStamp == null) ? "" : uploadStamp;
        this.content = (content == null) ? "" : content;
    }

    public boolean isArtefact() {
        return "NOTE".equals(fileType) || "MINDMAP".equals(fileType);
    }
}
