// QuizAttempt.java
public class QuizAttempt {
    private String attemptId;
    private String quizTitle;
    private int score;
    private int totalQuestions;
    private String[] userAnswers;
    private int answerCount;

    public QuizAttempt(String attemptId, String quizTitle, int totalQuestions) {
        this.attemptId = attemptId;
        this.quizTitle = quizTitle;
        this.totalQuestions = totalQuestions;
        this.userAnswers = new String[totalQuestions];
        this.answerCount = 0;
        this.score = 0;
    }

    public void recordAnswer(String answer) throws StorageFullException {
        if (answerCount >= totalQuestions) {
            throw new StorageFullException("All question slots are already filled.");
        }
        userAnswers[answerCount++] = answer;
    }

    public void setScore(int score) {
        this.score = score;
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

    public String formatForFile() {
        // TODO: Format attempt summary for history.txt
        return attemptId + "|" + quizTitle + "|" + score + "/" + totalQuestions;
    }
}

