 
 // MultipleChoiceQuestion.java
public class MultipleChoiceQuestion extends Question {
    private String[] options;
    private int optionCount;

    public MultipleChoiceQuestion(String prompt, String[] options, int optionCount,
                                  String correctAnswer, String explanation) {
        super(prompt, correctAnswer, explanation);
        if (options == null) {
            this.options = new String[0];
            this.optionCount = 0;
        } else {
            this.options = options;
            if (optionCount < 0) {
                this.optionCount = 0;
            } else if (optionCount > options.length) {
                this.optionCount = options.length;
            } else {
                this.optionCount = optionCount;
            }
        }
    }

    public String[] getOptions() {
        return options;
    }

    public int getOptionCount() {
        return optionCount;
    }

    @Override
    public boolean evaluateResponse(String userAnswer) {
        if (userAnswer == null || correctAnswer == null) {
            return false;
        }
        return correctAnswer.trim().equalsIgnoreCase(userAnswer.trim());
    }

    private String formatOptions() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < optionCount; i++) {
            if (i > 0) {
                sb.append(";;");
            }
            sb.append(sanitizeField(options[i]));
        }
        return sb.toString();
    }

    @Override
    public String formatForFile() {
        return "MCQ|"
                + sanitizeField(prompt) + "|"
                + formatOptions() + "|"
                + sanitizeField(correctAnswer) + "|"
                + sanitizeField(explanation);
    }
}