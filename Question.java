// Question.java
public abstract class Question {
    protected String prompt;
    protected String correctAnswer;
    protected String explanation;

    public Question(String prompt, String correctAnswer, String explanation) {
        this.prompt = (prompt == null) ? "" : prompt.trim();
        this.correctAnswer = (correctAnswer == null) ? "" : correctAnswer.trim();
        this.explanation = (explanation == null) ? "" : explanation.trim();
    }

    public String getPrompt() {
        return prompt;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public String getExplanation() {
        return explanation;
    }

    protected String sanitizeField(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    public abstract boolean evaluateResponse(String userAnswer);

    public abstract String formatForFile();
}