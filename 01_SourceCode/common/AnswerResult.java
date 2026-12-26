package common;

import java.io.Serializable;

public record AnswerResult(String message, int points) implements Serializable {
}
