// Question.java
public abstract class Question {
    protected String prompt;
    protected String correctAnswer;
    protected String explanation;

    public Question(String prompt, String correctAnswer, String explanation) {
        this.prompt = prompt;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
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

    public abstract boolean evaluateResponse(String userAnswer);

    public abstract String formatForFile();
}

