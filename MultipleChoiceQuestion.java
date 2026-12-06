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
            int safeCount = optionCount;
            if (safeCount < 0) {
                safeCount = 0;
            } else if (safeCount > options.length) {
                safeCount = options.length;
            }
            this.options = new String[safeCount];
            this.optionCount = 0;
            for (int i = 0; i < safeCount; i++) {
                this.options[this.optionCount++] = (options[i] == null) ? "" : options[i].trim();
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
        String cleanUser = userAnswer.trim();
        String cleanCorrect = correctAnswer.trim();
        if (cleanUser.isEmpty() || cleanCorrect.isEmpty()) {
            return false;
        }
        // Exact match (e.g., "A. Encapsulation" or "A")
        if (cleanCorrect.equalsIgnoreCase(cleanUser)) {
            return true;
        }
        // Support matching single-letter prefix (e.g., user selects "A" against "A. Encapsulation" or vice versa)
        if (cleanUser.length() == 1 && cleanCorrect.length() >= 2 && cleanCorrect.charAt(1) == '.') {
            return Character.toUpperCase(cleanUser.charAt(0)) == Character.toUpperCase(cleanCorrect.charAt(0));
        }
        if (cleanCorrect.length() == 1 && cleanUser.length() >= 2 && cleanUser.charAt(1) == '.') {
            return Character.toUpperCase(cleanCorrect.charAt(0)) == Character.toUpperCase(cleanUser.charAt(0));
        }
        return false;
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