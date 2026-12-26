package common;

import java.io.Serializable;

public record AnswerSubmission(int taskId, String expected, String answer, int points, boolean expired)
        implements Serializable {
    public AnswerSubmission {
        if (taskId <= 0 || expected == null || answer == null || points <= 0) {
            throw new IllegalArgumentException("Invalid answer submission.");
        }
    }

    public AnswerResult grade() {
        if (expired) {
            return new AnswerResult("Time expired! 0 points.", 0);
        }
        if (expected.replace(" ", "").equalsIgnoreCase(answer.replace(" ", ""))) {
            return new AnswerResult("Correct! +" + points + " points.", points);
        }
        return new AnswerResult("Incorrect! 0 points.", 0);
    }
}
