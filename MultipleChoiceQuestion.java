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

    private String extractOptionLabel(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        if (trimmed.length() == 1 && Character.isLetter(trimmed.charAt(0))) {
            return String.valueOf(Character.toUpperCase(trimmed.charAt(0)));
        }
        if (trimmed.length() >= 2 && Character.isLetter(trimmed.charAt(0))) {
            char sep = trimmed.charAt(1);
            if (sep == '.' || sep == ')' || sep == ':') {
                return String.valueOf(Character.toUpperCase(trimmed.charAt(0)));
            }
        }
        return "";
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
        if (cleanCorrect.equalsIgnoreCase(cleanUser)) {
            return true;
        }
        String userLabel = extractOptionLabel(cleanUser);
        String correctLabel = extractOptionLabel(cleanCorrect);
        return !userLabel.isEmpty() && userLabel.equals(correctLabel);
    }

    private String formatOptions() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < optionCount; i++) {
            if (i > 0) {
                sb.append(";;");
            }
            sb.append(TextSanitizer.sanitizeListItem(options[i]));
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