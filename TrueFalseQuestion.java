// TrueFalseQuestion.java
public class TrueFalseQuestion extends Question {
    public TrueFalseQuestion(String prompt, String correctAnswer, String explanation) {
        super(prompt, correctAnswer, explanation);
    }

    @Override
    public boolean evaluateResponse(String userAnswer) {
        if (userAnswer == null || correctAnswer == null) {
            return false;
        }
        String cleanUser = userAnswer.trim();
        String cleanCorrect = correctAnswer.trim();
        if (cleanUser.isEmpty() || cleanCorrect.isEmpty()) {
            return false;
        }
        return cleanCorrect.equalsIgnoreCase(cleanUser);
    }

    private String sanitize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    @Override
    public String formatForFile() {
        return "TF|"
                + sanitize(prompt) + "|"
                + sanitize(correctAnswer) + "|"
                + sanitize(explanation);
    }
}