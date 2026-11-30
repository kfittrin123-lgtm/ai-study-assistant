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
        return correctAnswer.trim().equalsIgnoreCase(userAnswer.trim());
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