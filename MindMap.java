// MindMap.java
// A generated mind map: root node, title, source material, and save timestamp.
public class MindMap {
    public static final int MAX_MAPS = 50;

    public String id;
    public String title;
    public String sourceExcerpt;   // first ~400 chars of the source notes
    public String createdStamp;    // e.g. 2026-12-09 14:05
    public MindMapNode root;

    public MindMap(String id, String title, MindMapNode root) {
        this.id = (id == null) ? "MAP-1" : id;
        this.title = (title == null || title.trim().isEmpty()) ? "Untitled Map" : title.trim();
        this.root = (root == null) ? new MindMapNode("Main Topic") : root;
        this.sourceExcerpt = "";
        this.createdStamp = "";
    }

    public int nodeCount() {
        return (root == null) ? 0 : root.countAll();
    }

    @Override
    public String toString() {
        return title + "  (" + nodeCount() + " nodes)";
    }
}
