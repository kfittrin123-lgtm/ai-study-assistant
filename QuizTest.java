// QuizTest.java
public class QuizTest {
    public static void main(String[] args) {
        try {
            AIService ai = new AIService(false);
            Question[] quiz = ai.generateQuiz(
                    "Java supports inheritance and polymorphism. Encapsulation hides internal state, and abstraction exposes essential behavior.",
                    3
            );
            System.out.println("Generated questions: " + quiz.length);
            for (int i = 0; i < quiz.length; i++) {
                Question q = quiz[i];
                System.out.println("\n[" + (i + 1) + "] (" + q.getClass().getSimpleName() + ") " + q.getPrompt());
                if (q instanceof MultipleChoiceQuestion) {
                    MultipleChoiceQuestion mcq = (MultipleChoiceQuestion) q;
                    for (int j = 0; j < mcq.getOptionCount(); j++) {
                        System.out.println("    " + mcq.getOptions()[j]);
                    }
                }
                System.out.println("    Answer: " + q.getCorrectAnswer());
                System.out.println("    Explanation: " + q.getExplanation());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}