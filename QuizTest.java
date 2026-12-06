public class QuizTest {

    public static void main(String[] args) {

        try {

            AIService ai =
                    new AIService(false);

            Question[] quiz =
                    ai.generateQuiz(
                            "Java supports inheritance and polymorphism.",
                            3);

            System.out.println(
                    quiz[0].getPrompt());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}