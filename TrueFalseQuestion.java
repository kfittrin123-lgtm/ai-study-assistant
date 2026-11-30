// TrueFalseQuestion.java
public class TrueFalseQuestion extends Question {
    public TrueFalseQuestion(String prompt, String correctAnswer, String explanation) {
        super(prompt, correctAnswer, explanation);
    }

    @Override
    public boolean evaluateResponse(String userAnswer) {
        if (userAnswer == null) {
            return false;
        }
        return correctAnswer.equalsIgnoreCase(userAnswer.trim());
    }

    @Override
    public String formatForFile() {
        // TODO: Format True/False fields for quizzes.txt
        return "TF|" + prompt + "|" + correctAnswer + "|" + explanation;
    }
}

