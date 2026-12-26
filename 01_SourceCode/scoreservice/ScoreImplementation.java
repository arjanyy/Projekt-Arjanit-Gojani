package scoreservice;

import common.AnswerResult;
import common.AnswerSubmission;
import common.Config;
import common.ScoreInterface;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

// Objekti RMI qe e mban scoreboard-in. Task Service e therret nga nje kompjuter tjeter.
// Metodat jane synchronized sepse disa lojtare mund te perfundojne njekohesisht.
public class ScoreImplementation extends UnicastRemoteObject implements ScoreInterface {
    private static final long serialVersionUID = 1L;
    private final java.util.Set<String> deleted = new java.util.HashSet<>();
    private static final String FILE = "scores.txt";

    // loja -> (lojtari -> piket)
    private final LinkedHashMap<String, HashMap<String, Integer>> games = new LinkedHashMap<>();

    public ScoreImplementation() throws RemoteException {
        super(Config.RMI_OBJECT_PORT);
        loadScores();
    }

    @Override
    public AnswerResult gradeAnswer(String gameId, String playerName, AnswerSubmission answer)
            throws RemoteException {
        if (!isValid(gameId) || !isValid(playerName) || answer == null) {
            throw new RemoteException("Invalid answer data.");
        }
        AnswerResult result = answer.grade();
        System.out.println("Validated answer | " + gameId + " | " + playerName + " | Task "
                + answer.taskId() + " | " + result.message());
        return result;
    }

    @Override
    public int finishAttempt(String gameId, String playerName, AnswerSubmission[] answers)
            throws RemoteException {
        if (answers == null || answers.length == 0) {
            throw new RemoteException("Missing answers.");
        }
        HashSet<Integer> ids = new HashSet<>();
        int total = 0;
        for (AnswerSubmission answer : answers) {
            if (answer == null || !ids.add(answer.taskId())) {
                throw new RemoteException("Invalid or repeated task.");
            }
            total = Math.addExact(total, answer.grade().points());
        }
        saveScore(gameId, playerName, total);
        return total;
    }

    @Override
    public synchronized void saveScore(String gameId, String playerName, int points)
            throws RemoteException {
        if (deleted.contains(gameId))
            throw new RemoteException("GAME_REMOVED");
        if (!isValid(gameId) || !isValid(playerName) || points < 0) {
            throw new RemoteException("Invalid score data.");
        }

        HashMap<String, Integer> scores = games.get(gameId);
        if (scores == null) {
            scores = new HashMap<>();
            games.put(gameId, scores);
        }

        // Nese lojtari ekziston me shkronja te ndryshme (ana / Ana), perdorim emrin e vjeter.
        playerName = playerName.trim();
        for (String existing : scores.keySet()) {
            if (existing.equalsIgnoreCase(playerName)) {
                playerName = existing;
            }
        }

        // Ruajme vetem rezultatin me te mire te lojtarit ne kete loje.
        Integer oldScore = scores.get(playerName);
        if (oldScore == null || points > oldScore) {
            scores.put(playerName, points);
            try {
                saveScores();
            } catch (IOException ex) {
                if (oldScore == null)
                    scores.remove(playerName);
                else
                    scores.put(playerName, oldScore);
                if (scores.isEmpty())
                    games.remove(gameId);
                throw new RemoteException("Cannot write scores", ex);
            }
        }

        String status = oldScore == null || points > oldScore ? "Scoreboard updated" : "Best score retained";
        System.out.println(status + " | Game: " + gameId + " | Player: " + playerName
                + " | Attempt points: " + points);
    }

    @Override
    public synchronized String getLeaderboard(String gameId) throws RemoteException {
        if (deleted.contains(gameId))
            return "Game removed by administrator.";
        // Emri i lojes pa daten (gameId = "emri::data")
        String gameName = gameId.split("::")[0];

        String result = "\n====== LEADERBOARD ======\n";
        result += "Game: " + gameName + "\n\n";

        int position = 1;
        for (Map.Entry<String, Integer> player : getSortedScores(gameId)) {
            result += position + ". " + player.getKey() + " - " + player.getValue() + " points\n";
            position++;
        }

        result += "=========================";
        return result;
    }

    // Perdoret nga ScoreGUI (jo permes RMI).
    public synchronized ArrayList<String> getGames() {
        return new ArrayList<>(games.keySet());
    }

    // Lojtaret e nje loje, nga piket me te larta te me te ultat.
    public synchronized ArrayList<Map.Entry<String, Integer>> getSortedScores(String gameId) {
        ArrayList<Map.Entry<String, Integer>> players = new ArrayList<>();
        if (gameId == null || !games.containsKey(gameId)) {
            return players;
        }

        players.addAll(games.get(gameId).entrySet());
        players.sort((a, b) -> {
            if (!a.getValue().equals(b.getValue())) {
                return b.getValue() - a.getValue();
            }
            return a.getKey().compareToIgnoreCase(b.getKey());
        });
        return players;
    }

    private boolean isValid(String text) {
        return text != null && !text.isBlank() && !text.contains("|") && !text.contains("\n")
                && !text.contains("\r");
    }

    // Cdo rresht ne skedar: loja|lojtari|piket
    synchronized void deleteGames(java.util.List<String> ids) throws IOException {
        var old = new LinkedHashMap<>(games);
        var prior = new java.util.HashSet<>(deleted);
        for (String id : ids)
            if (games.remove(id) != null)
                deleted.add(id);
        try {
            saveScores();
        } catch (IOException ex) {
            games.clear();
            games.putAll(old);
            deleted.clear();
            deleted.addAll(prior);
            throw ex;
        }
    }

    private void saveScores() throws IOException {
        var file = java.nio.file.Path.of(FILE);
        var tmp = java.nio.file.Path.of("scores.tmp");
        try (var writer = java.nio.file.Files.newBufferedWriter(tmp)) {
            for (String id : deleted)
                writer.write(id + "||deleted\n");
            for (var game : games.entrySet())
                for (var player : game.getValue().entrySet())
                    writer.write(game.getKey() + "|" + player.getKey() + "|" + player.getValue() + "\n");
        }
        java.nio.file.Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private void loadScores() {
        try (BufferedReader reader = new BufferedReader(new FileReader(FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length != 3) {
                    continue; // rresht bosh ose i gabuar
                }

                try {
                    String gameId = parts[0];
                    if (parts[1].isEmpty() && parts[2].equals("deleted")) {
                        deleted.add(gameId);
                        continue;
                    }
                    String player = parts[1].trim();
                    int points = Integer.parseInt(parts[2].trim());

                    games.putIfAbsent(gameId, new HashMap<>());
                    games.get(gameId).put(player, points);
                } catch (NumberFormatException e) {
                    System.out.println("Skipping invalid line in " + FILE + ": " + line);
                }
            }
            System.out.println("Loaded scores of " + games.size() + " games from " + FILE);
        } catch (IOException e) {
            System.out.println("No " + FILE + " found. Starting with an empty scoreboard.");
        }
    }
}
