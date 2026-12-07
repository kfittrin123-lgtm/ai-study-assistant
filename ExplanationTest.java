// ExplanationTest.java
public class ExplanationTest {
    public static void main(String[] args) {
        try {
            AIService ai = new AIService(false);
            String[] options = {"A. Inheritance", "B. Loop", "C. Variable", "D. Package"};
            Question q = new MultipleChoiceQuestion(
                    "Which OOP concept promotes code reuse?",
                    options,
                    4,
                    "A. Inheritance",
                    "Inheritance allows code reuse."
            );
            String result = ai.explainAnswer(q, "B. Loop", false);
            System.out.println("Question: " + q.getPrompt());
            System.out.println("Student Answer: B. Loop | Expected: " + q.getCorrectAnswer());
            System.out.println("Explanation:\n" + result);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}