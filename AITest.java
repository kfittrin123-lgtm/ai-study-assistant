// AITest.java
public class AITest {
    public static void main(String[] args) {
        try {
            AIService ai = new AIService(false);
            SummaryNote note = ai.generateSummaryAndKeywords(
                    "N100",
                    "Java Basics",
                    "Java is an object-oriented programming language. It supports inheritance, polymorphism, encapsulation, and abstraction."
            );
            System.out.println("Summary:\n" + note.getSummaryText());
            System.out.println("\nKeywords (" + note.getKeywordCount() + "):");
            for (int i = 0; i < note.getKeywordCount(); i++) {
                System.out.println(" - " + note.getKeywords()[i]);
            }
            System.out.println("\nKey Points (" + note.getPointCount() + "):");
            for (int i = 0; i < note.getPointCount(); i++) {
                System.out.println(" - " + note.getKeyPoints()[i]);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}