package taskservice;

import common.AnswerResult;
import common.AnswerSubmission;
import common.CoordinatorClient;
import common.GameConnection;
import common.JsonMessage;
import common.Task;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

// Nje ClientHandler per secilin lojtar. Punon ne thread-in e vet.
public class ClientHandler implements Runnable {
    private static final HashSet<String> activePlayers = new HashSet<>();
    private static final int TASKS_PER_ROUND = 2;
    private static final int EXTRA_TIME = 15000;

    private final Socket client;
    private final TaskManager taskManager;
    private final String gameId;
    private final String scoreServerAddress;
    private Long seed;

    private Consumer<String> onJoin = name -> {
    };

    public ClientHandler(Socket client, TaskManager taskManager, String gameId,
            String scoreServerAddress) {
        this.client = client;
        this.taskManager = taskManager;
        this.gameId = gameId;
        this.scoreServerAddress = scoreServerAddress;
    }

    public void shuffle(long seed) {
        this.seed = seed;
    }

    public void setOnJoin(Consumer<String> listener) {
        onJoin = listener;
    }

    @Override
    public void run() {
        String playerKey = null;
        String address = client.getInetAddress().getHostAddress();

        try (Socket socket = client) {
            GameConnection connection = new GameConnection(socket);
            try {
                socket.setSoTimeout(30000);
                JsonMessage request = connection.read();
                if (request.type().equals("board")) {
                    String board = gameId.equals(request.string("gameId"))
                            ? ScoreDelivery.board(scoreServerAddress, gameId)
                            : "Game ended. Showing last available ranking.";
                    connection.send("leaderboard", Map.of("message", board));
                    return;
                }
                if (!request.type().equals("join")) {
                    throw new IOException("Expected join or board request.");
                }

                String playerName = request.string("player").trim();
                playerKey = addPlayer(playerName);
                onJoin.accept(playerName);
                System.out.println(playerName + " connected from " + address);
                playGame(socket, connection, playerName);
            } catch (SocketTimeoutException e) {
                sendError(connection, "Connection timed out. Rejoin to play again.");
            } catch (IOException e) {
                if (e instanceof SocketException || e instanceof EOFException) {
                    throw e;
                }
                sendError(connection, e.getMessage());
            }
        } catch (IOException e) {
            System.out.println("Player disconnected from " + address + " | "
                    + (playerKey == null ? "" : playerKey + " | ") + e.getMessage());
        } finally {
            if (playerKey != null) {
                removePlayer(playerKey);
            }
        }
    }

    private void playGame(Socket socket, GameConnection connection, String playerName) throws IOException {
        ArrayList<Task> tasks = taskManager.getTasks();
        if (seed != null) {
            Collections.shuffle(tasks, new Random(seed));
        }
        connection.send("welcome", Map.of("taskCount", tasks.size()));
        ScoreDelivery delivery = new ScoreDelivery(scoreServerAddress, gameId, playerName);
        ArrayList<AnswerSubmission> answers = new ArrayList<>(tasks.size());
        int provisionalPoints = 0;

        for (int i = 0; i < tasks.size(); i += TASKS_PER_ROUND) {
            int count = Math.min(TASKS_PER_ROUND, tasks.size() - i);
            provisionalPoints += playRound(socket, connection, playerName, tasks, i, count, delivery, answers);
        }

        ScoreDelivery.Result result = delivery.finish(answers.toArray(AnswerSubmission[]::new), provisionalPoints);
        connection.send("gameResult", Map.of("points", result.points(), "leaderboard", result.leaderboard(),
                "gameId", gameId));
        String summary = playerName + " finished with " + result.points() + " points.";
        System.out.println(summary);
        CoordinatorClient.broadcast(summary);
    }

    private int playRound(Socket socket, GameConnection connection, String playerName, ArrayList<Task> tasks,
            int start, int count, ScoreDelivery delivery, ArrayList<AnswerSubmission> answers) throws IOException {
        HashMap<Integer, Task> activeTasks = new HashMap<>();
        int longestTime = 0;

        connection.send("round", Map.of("count", count));
        for (int j = 0; j < count; j++) {
            Task task = tasks.get(start + j);
            activeTasks.put(task.getId(), task);
            connection.sendTask(task);
            longestTime = Math.max(longestTime, task.getTimeLimit());
        }
        System.out.println("Sent " + count + " tasks to " + playerName);

        socket.setSoTimeout(EXTRA_TIME);
        connection.expect("roundReady");
        long startTime = System.nanoTime();
        long deadline = TimeUnit.SECONDS.toNanos(longestTime) + TimeUnit.MILLISECONDS.toNanos(EXTRA_TIME);
        int points = 0;

        while (!activeTasks.isEmpty()) {
            long timeLeft = deadline - (System.nanoTime() - startTime);
            if (timeLeft <= 0) {
                throw new SocketTimeoutException();
            }
            socket.setSoTimeout((int) Math.min(Integer.MAX_VALUE, TimeUnit.NANOSECONDS.toMillis(timeLeft) + 1));

            JsonMessage message = connection.read();
            boolean timeout = message.type().equals("timeout");
            if (!timeout && !message.type().equals("answer")) {
                throw new IOException("Expected an answer or timeout.");
            }
            int taskId = message.number("id");
            Task task = activeTasks.remove(taskId);
            if (task == null) {
                sendError(connection, "Task " + taskId + " is not active.");
                continue;
            }

            boolean expired = timeout || System.nanoTime() - startTime >= TimeUnit.SECONDS.toNanos(task.getTimeLimit());
            String text = timeout ? "" : message.string("answer");
            AnswerSubmission answer = new AnswerSubmission(taskId, taskManager.getCorrectAnswer(taskId),
                    text, task.getPoints(), expired);
            answers.add(answer);
            AnswerResult result = delivery.grade(answer);
            points += result.points();

            connection.send("answerResult", Map.of("id", taskId, "message", result.message(),
                    "points", result.points()));
            System.out.println(playerName + " | Task " + taskId + " | " + result.message());
        }

        return points;
    }

    private static void sendError(GameConnection connection, String message) throws IOException {
        System.out.println("Task Server error: " + message);
        connection.send("error", Map.of("message", message));
    }

    private static synchronized String addPlayer(String name) throws IOException {
        if (name.isBlank() || name.contains("|") || name.chars().anyMatch(Character::isISOControl)) {
            throw new IOException("Invalid name.");
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (!activePlayers.add(key)) {
            throw new IOException("Name already in use. Choose another name.");
        }
        return key;
    }

    private static synchronized void removePlayer(String key) {
        activePlayers.remove(key);
    }
}
