public class AITest {

    public static void main(String[] args) {

        try {

            AIService ai =
                    new AIService(false);

            SummaryNote note =
                    ai.generateSummaryAndKeywords(
                            "N100",
                            "Java Basics",
                            "Java is an object-oriented programming language. It supports inheritance, polymorphism, encapsulation, and abstraction.");

            System.out.println("Summary:");
            System.out.println(note.getSummaryText());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}