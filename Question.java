package server;

import java.util.List;
import java.util.Set;

public class Question {
    private final int roundNumber;
    private final String imageName;
    private final String questionText;
    private final List<String> options;
    private final Set<Integer> correctOptions;
    private final String correctAnswerText;

    public Question(int roundNumber, String imageName, String questionText,
                    List<String> options, Set<Integer> correctOptions, String correctAnswerText) {
        this.roundNumber = roundNumber;
        this.imageName = imageName;
        this.questionText = questionText;
        this.options = options;
        this.correctOptions = correctOptions;
        this.correctAnswerText = correctAnswerText;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public String getImageName() {
        return imageName;
    }

    public String getQuestionText() {
        return questionText;
    }

    public List<String> getOptions() {
        return options;
    }

    public boolean isCorrect(int selectedOption) {
        return correctOptions.contains(selectedOption);
    }

    public String getCorrectAnswerText() {
        return correctAnswerText;
    }

    public String getOptionsText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < options.size(); i++) {
            sb.append(i + 1).append(". ").append(options.get(i));
            if (i < options.size() - 1) {
                sb.append("~");
            }
        }
        return sb.toString();
    }
}
