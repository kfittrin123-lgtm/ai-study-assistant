 
  // MultipleChoiceQuestion.java
public class MultipleChoiceQuestion extends Question {
    private String[] options;
    private int optionCount;

    public MultipleChoiceQuestion(String prompt, String[] options, int optionCount,
                                  String correctAnswer, String explanation) {
        super(prompt, correctAnswer, explanation);
        this.options = options;
        this.optionCount = optionCount;
    }

    public String[] getOptions() {
        return options;
    }

    public int getOptionCount() {
        return optionCount;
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
        // TODO: Include options cleanly when formatting for quizzes.txt
        return "MCQ|" + prompt + "|" + correctAnswer + "|" + explanation;
    }
}

