// QuizAttempt.java
public class QuizAttempt {
    private String attemptId;
    private String quizTitle;
    private int score;
    private int totalQuestions;
    private String[] userAnswers;
    private int answerCount;

    public QuizAttempt(String attemptId, String quizTitle, int totalQuestions) {
        this.attemptId = (attemptId == null) ? "" : attemptId.trim();
        this.quizTitle = (quizTitle == null) ? "" : quizTitle.trim();
        this.totalQuestions = Math.max(0, totalQuestions);
        this.userAnswers = new String[this.totalQuestions];
        this.answerCount = 0;
        this.score = 0;
    }

    public void recordAnswer(String answer) throws StorageFullException {
        if (answerCount >= totalQuestions) {
            throw new StorageFullException("All question slots (" + totalQuestions + ") are already filled.");
        }
        userAnswers[answerCount++] = (answer == null) ? "" : answer.trim();
    }

    public void setScore(int score) {
        if (score < 0) {
            this.score = 0;
        } else if (score > totalQuestions) {
            this.score = totalQuestions;
        } else {
            this.score = score;
        }
    }

    public String getAttemptId() {
        return attemptId;
    }

    public String getQuizTitle() {
        return quizTitle;
    }

    public int getScore() {
        return score;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public String[] getUserAnswers() {
        return userAnswers;
    }

    public int getAnswerCount() {
        return answerCount;
    }

    public double getPercentage() {
        if (totalQuestions == 0) {
            return 0.0;
        }
        return (score * 100.0) / totalQuestions;
    }

    private String sanitizeField(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    private String formatAnswers() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < answerCount; i++) {
            if (i > 0) {
                sb.append(";;");
            }
            sb.append(sanitizeField(userAnswers[i]));
        }
        return sb.toString();
    }

    public String formatForFile() {
        return sanitizeField(attemptId) + "|"
                + sanitizeField(quizTitle) + "|"
                + score + "|"
                + totalQuestions + "|"
                + String.format("%.2f", getPercentage()) + "|"
                + formatAnswers();
    }
}