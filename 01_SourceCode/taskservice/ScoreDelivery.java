package taskservice;

import common.AnswerResult;
import common.AnswerSubmission;
import common.Config;
import common.JsonMessage;
import common.ScoreInterface;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ScoreDelivery {
    private static final Path FOLDER = Path.of("pending-scores");

    private static final ScheduledExecutorService timer = Executors
            .newSingleThreadScheduledExecutor(job -> {
                Thread thread = new Thread(job, "Score retry");
                thread.setDaemon(true);
                return thread;
            });

    static {
        timer.scheduleWithFixedDelay(ScoreDelivery::retry, 0, 10, TimeUnit.SECONDS);
    }

    private final String host;
    private final String game;
    private final String player;
    private ScoreInterface service;

    record Result(int points, String leaderboard) {
    }

    public ScoreDelivery(String host, String game, String player) {
        this.host = host;
        this.game = game;
        this.player = player;
        try {
            service = connect(host);
        } catch (Exception e) {
            System.err.println("Score Service unavailable for " + player + ": " + e.getMessage());
        }
    }

    public static void start() {
        // Ngarkimi i klasës aktivizon riprovimin edhe për lojërat e mëparshme.
    }

    private static ScoreInterface connect(String host) throws Exception {
        return (ScoreInterface) LocateRegistry.getRegistry(host, Config.RMI_REGISTRY_PORT)
                .lookup(Config.SCORE_SERVICE_NAME);
    }

    static String board(String host, String game) {
        try {
            return connect(host).getLeaderboard(game);
        } catch (Exception e) {
            System.err.println("Leaderboard unavailable: " + e.getMessage());
            return "Score Service offline. Retrying...";
        }
    }

    AnswerResult grade(AnswerSubmission answer) {
        if (service != null) {
            try {
                return service.gradeAnswer(game, player, answer);
            } catch (RemoteException e) {
                System.err.println("Score Service unavailable for " + player + ": " + e.getMessage());
                service = null;
            }
        }
        return answer.grade();
    }

    Result finish(AnswerSubmission[] answers, int provisionalPoints) {
        int points;
        try {
            if (service == null) {
                service = connect(host);
            }
            points = service.finishAttempt(game, player, answers);
        } catch (Exception e) {
            if (gameRemoved(e)) {
                return new Result(provisionalPoints, "Game removed by administrator.");
            }
            System.err.println("Score submission failed for " + player + ": " + e.getMessage());
            return new Result(provisionalPoints, queue(answers));
        }

        try {
            return new Result(points, service.getLeaderboard(game));
        } catch (RemoteException e) {
            System.err.println("Leaderboard unavailable: " + e.getMessage());
            return new Result(points, "Score saved. Leaderboard unavailable.");
        }
    }

    private String queue(AnswerSubmission[] answers) {
        try {
            Files.createDirectories(FOLDER);
            Path temp = Files.createTempFile(FOLDER, "attempt", ".tmp");
            try {
                try (var writer = Files.newBufferedWriter(temp)) {
                    writer.write(new JsonMessage("attempt",
                            Map.of("host", host, "game", game, "player", player)).encode());
                    writer.newLine();
                    for (AnswerSubmission answer : answers) {
                        writer.write(new JsonMessage("answer", Map.of("id", answer.taskId(),
                                "expected", answer.expected(), "answer", answer.answer(),
                                "points", answer.points(), "expired", answer.expired() ? 1 : 0)).encode());
                        writer.newLine();
                    }
                }
                Files.move(temp, temp.resolveSibling(temp.getFileName() + ".answers"));
            } finally {
                Files.deleteIfExists(temp);
            }
            return "Score queued. Keep Task Service open for automatic retry.";
        } catch (IOException e) {
            System.err.println("Could not queue score: " + e.getMessage());
            return "Score delivery unconfirmed. Local backup failed.";
        }
    }

    private static void retry() {
        retryFiles("*.answers");
        retryFiles("*.pending");
    }

    private static void retryFiles(String pattern) {
        if (!Files.isDirectory(FOLDER)) {
            return;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(FOLDER, pattern)) {
            for (Path file : files) {
                try {
                    deliver(file);
                    Files.delete(file);
                } catch (Exception e) {
                    if (gameRemoved(e)) {
                        Files.deleteIfExists(file);
                    } else {
                        System.err.println("Retry pending: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Could not scan pending scores: " + e.getMessage());
        }
    }

    private static void deliver(Path file) throws Exception {
        if (file.getFileName().toString().endsWith(".pending")) {
            try (DataInputStream input = new DataInputStream(Files.newInputStream(file))) {
                connect(input.readUTF()).saveScore(input.readUTF(), input.readUTF(), input.readInt());
            }
            return;
        }

        var lines = Files.readAllLines(file);
        if (lines.size() < 2) {
            throw new IOException("Incomplete attempt file: " + file.getFileName());
        }
        JsonMessage attempt = JsonMessage.decode(lines.get(0));
        AnswerSubmission[] answers = new AnswerSubmission[lines.size() - 1];
        for (int i = 1; i < lines.size(); i++) {
            JsonMessage answer = JsonMessage.decode(lines.get(i));
            answers[i - 1] = new AnswerSubmission(answer.number("id"), answer.string("expected"),
                    answer.string("answer"), answer.number("points"), answer.number("expired") == 1);
        }
        connect(attempt.string("host")).finishAttempt(attempt.string("game"), attempt.string("player"), answers);
        System.out.println("Pending score delivered for " + attempt.string("player"));
    }

    private static boolean gameRemoved(Exception error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if ("GAME_REMOVED".equals(cause.getMessage())) {
                return true;
            }
        }
        return false;
    }
}
