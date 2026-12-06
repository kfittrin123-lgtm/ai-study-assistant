public class ExplanationTest {

    public static void main(String[] args) {

        try {

            AIService ai =
                    new AIService(false);

            String[] options = {
                    "A. Inheritance",
                    "B. Loop",
                    "C. Variable",
                    "D. Package"
            };

            Question q =
                    new MultipleChoiceQuestion(
                            "Which OOP concept promotes code reuse?",
                            options,
                            4,
                            "A. Inheritance",
                            "Inheritance allows code reuse."
                    );

            String result =
                    ai.explainAnswer(
                            q,
                            "B. Loop",
                            false);

            System.out.println(result);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}