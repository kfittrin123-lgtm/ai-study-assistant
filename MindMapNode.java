// MindMapNode.java
// A single node in a mind map: label, supporting description, layout position,
// and collapse state. Children are stored in a plain array (project style).
public class MindMapNode {
    public String label;
    public String description;
    public double x;          // relative layout position (0..1 of canvas width)
    public double y;
    public boolean collapsed;
    public boolean userMoved;   // true once the user drags the node manually
    public MindMapNode[] children;
    public int childCount;

    public MindMapNode(String label) {
        this.label = (label == null) ? "" : label.trim();
        this.description = "";
        this.x = 0.5;
        this.y = 0.5;
        this.collapsed = false;
        this.children = new MindMapNode[12];
        this.childCount = 0;
    }

    public boolean addChild(MindMapNode child) {
        if (child == null) {
            return false;
        }
        if (childCount >= children.length) {
            MindMapNode[] bigger = new MindMapNode[children.length * 2];
            for (int i = 0; i < children.length; i++) {
                bigger[i] = children[i];
            }
            children = bigger;
        }
        children[childCount++] = child;
        return true;
    }

    public boolean removeChild(MindMapNode child) {
        for (int i = 0; i < childCount; i++) {
            if (children[i] == child) {
                for (int j = i; j < childCount - 1; j++) {
                    children[j] = children[j + 1];
                }
                children[childCount - 1] = null;
                childCount--;
                return true;
            }
            boolean removed = removeChild(children[i], child);
            if (removed) {
                return true;
            }
        }
        return false;
    }

    private boolean removeChild(MindMapNode parent, MindMapNode child) {
        for (int i = 0; i < parent.childCount; i++) {
            if (parent.children[i] == child) {
                for (int j = i; j < parent.childCount - 1; j++) {
                    parent.children[j] = parent.children[j + 1];
                }
                parent.children[parent.childCount - 1] = null;
                parent.childCount--;
                return true;
            }
            boolean removed = removeChild(parent.children[i], child);
            if (removed) {
                return true;
            }
        }
        return false;
    }

    public int countAll() {
        int total = 1;
        for (int i = 0; i < childCount; i++) {
            total += children[i].countAll();
        }
        return total;
    }

    public int maxDepth() {
        int deepest = 0;
        for (int i = 0; i < childCount; i++) {
            int childDepth = 1 + children[i].maxDepth();
            if (childDepth > deepest) {
                deepest = childDepth;
            }
        }
        return deepest;
    }
}
