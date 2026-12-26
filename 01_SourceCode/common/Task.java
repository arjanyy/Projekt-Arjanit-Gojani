//klase per dergimin dhe pranimin e detyrave ndermjet kompjutereve
package common;

import java.io.Serializable;

public class Task implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private String type;
    private String content;
    private int points;
    private int timeLimit;

    public Task(int id, String type, String content, int points, int timeLimit) {
        this.id = id;
        this.type = type;
        this.content = content;
        this.points = points;
        this.timeLimit = timeLimit;
    }

    public int getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getContent() {
        return content;
    }

    public int getPoints() {
        return points;
    }

    public int getTimeLimit() {
        return timeLimit;
    }
}
