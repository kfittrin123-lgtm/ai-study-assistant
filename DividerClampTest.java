import javax.swing.SwingUtilities;
import javax.swing.JSplitPane;
import javax.swing.JButton;
import javax.swing.JComponent;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.Dimension;

// Programmatic test: verify the Full screen buttons remain visible no matter
// where the workspace divider is dragged.
public class DividerClampTest {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> new StudyAssistantApp().setVisible(true));
        Thread.sleep(1500);

        Window[] windows = Window.getWindows();
        StudyAssistantApp app = null;
        for (Window w : windows) {
            if (w instanceof StudyAssistantApp && w.isVisible()) {
                app = (StudyAssistantApp) w;
            }
        }
        if (app == null) {
            System.out.println("FAIL: app window not found");
            return;
        }

        final StudyAssistantApp frame = app;
        // Find the split pane inside the summarize screen.
        JSplitPane[] result = new JSplitPane[1];
        findSplit(frame.getContentPane(), result);
        JSplitPane split = result[0];
        if (split == null) {
            System.out.println("FAIL: split pane not found");
            return;
        }

        int[] dragPositions = {0, 50, 200, 360, 1000, 100000};
        int failures = 0;
        for (int pos : dragPositions) {
            SwingUtilities.invokeAndWait(() -> split.setDividerLocation(pos));
            Thread.sleep(300);
            final int[] checked = {0};
            SwingUtilities.invokeAndWait(() -> {
                checked[0] = countVisibleExpandButtons(split);
            });
            // After clamping, expect the divider to be within safe bounds.
            int loc = split.getDividerLocation();
            int total = split.getWidth() - split.getDividerSize();
            boolean inRange = loc >= 0 && loc <= total;
            System.out.println("drag->" + pos + " | divider=" + loc
                    + " | expandButtonsVisible=" + checked[0]
                    + " | rightWidth=" + (total - loc)
                    + (inRange ? "" : " | OUT OF RANGE"));
            if (checked[0] < 3 || (total - loc) < 380) {
                failures++;
            }
        }
        System.out.println(failures == 0
                ? "=== DIVIDER CLAMP TEST PASSED ==="
                : "=== DIVIDER CLAMP TEST FAILED (" + failures + " cases) ===");
        System.exit(failures == 0 ? 0 : 1);
    }

    private static void findSplit(Component c, JSplitPane[] out) {
        if (c instanceof JSplitPane) {
            out[0] = (JSplitPane) c;
            return;
        }
        if (c instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) c).getComponents()) {
                findSplit(child, out);
                if (out[0] != null) {
                    return;
                }
            }
        }
    }

    private static int countVisibleExpandButtons(Component c) {
        int count = 0;
        if (c instanceof JButton && "Expand to full screen".equals(((JButton) c).getToolTipText())) {
            JButton b = (JButton) c;
            Rectangle vis = new Rectangle(b.getSize());
            if (b.isShowing() && b.getWidth() >= 30) {
                count++;
            }
        }
        if (c instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) c).getComponents()) {
                count += countVisibleExpandButtons(child);
            }
        }
        return count;
    }
}
