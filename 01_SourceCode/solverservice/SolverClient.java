package solverservice;

import common.Config;
import common.CoordinatorClient;
import common.GameConnection;
import common.JsonMessage;
import common.Task;
import java.io.IOException;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class SolverClient {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("===== DISTRIBUTED TASK BATTLE =====");

        System.out.print("Coordinator IP (Enter = no coordinator): ");
        String coordinatorIp = scanner.nextLine().trim();

        // Nese kemi Coordinator, e pyesim ku eshte Task Service.
        String serverAddress = null;
        if (!coordinatorIp.isEmpty()) {
            serverAddress = CoordinatorClient.find(coordinatorIp, "TASK");
        }
        if (serverAddress == null) {
            System.out.print("Task Server IP (Enter = localhost): ");
            serverAddress = scanner.nextLine().trim();
            if (serverAddress.isEmpty()) {
                serverAddress = "localhost";
            }
        }

        System.out.print("Enter your name: ");
        String playerName = scanner.nextLine().trim();

        try (Socket socket = new Socket(serverAddress, Config.TASK_PORT)) {
            GameConnection connection = new GameConnection(socket);
            connection.send("join", Map.of("player", playerName));
            int numberOfTasks = connection.expect("welcome").number("taskCount");

            if (!coordinatorIp.isEmpty()) {
                CoordinatorClient.register(coordinatorIp, "SOLVER", playerName);
            }

            System.out.println("\nWelcome, " + playerName + "!");
            System.out.println("Total tasks: " + numberOfTasks);

            BlockingQueue<String> answers = new LinkedBlockingQueue<>();

            Thread keyboardThread = new Thread(() -> {
                while (scanner.hasNextLine()) {
                    answers.offer(scanner.nextLine());
                }
            });

            keyboardThread.setDaemon(true);
            keyboardThread.start();

            int completedTasks = 0;
            int round = 1;

            while (completedTasks < numberOfTasks) {
                int count = connection.expect("round").number("count");

                HashMap<Integer, TaskTimer> timers = new HashMap<>();

                HashMap<Integer, Thread> threads = new HashMap<>();

                System.out.println("\n========== ROUND " + round + " ==========");

                for (int i = 0; i < count; i++) {
                    Task task = connection.readTask();

                    System.out.println("\nReceived task ID: " + task.getId());
                    System.out.println("Category: " + task.getType());
                    System.out.println("Question: " + task.getContent());
                    System.out.println("Points: " + task.getPoints());
                    System.out.println("Time: " + task.getTimeLimit() + " seconds");

                    TaskTimer timer = new TaskTimer(task);

                    Thread thread = new Thread(timer, "Task-" + task.getId());

                    thread.setDaemon(true);

                    timers.put(task.getId(), timer);
                    threads.put(task.getId(), thread);

                    thread.start();
                }
                connection.send("roundReady", Map.of());

                System.out.println("\nEnter task ID and answer.");
                System.out.println("Example: 1 22");

                while (!timers.isEmpty()) {
                    for (int id : new ArrayList<>(timers.keySet())) {
                        if (timers.get(id).isExpired()) {
                            connection.sendAnswer(id, "TIMEOUT");
                            System.out.println(connection.expect("answerResult").string("message"));

                            timers.remove(id);
                            threads.remove(id);

                            completedTasks++;
                        }
                    }

                    if (timers.isEmpty()) {
                        break;
                    }

                    String message = answers.poll(200, TimeUnit.MILLISECONDS);

                    if (message == null) {
                        continue;
                    }

                    String[] parts = message.trim().split("\\s+", 2);

                    if (parts.length < 2) {
                        System.out.println("Use this format: 1 22");
                        continue;
                    }

                    try {
                        int id = Integer.parseInt(parts[0]);

                        if (!timers.containsKey(id)) {
                            System.out.println("Task is not active.");
                            continue;
                        }

                        if (timers.get(id).isExpired()) {
                            System.out.println("Time expired.");
                            continue;
                        }

                        threads.get(id).interrupt();

                        connection.sendAnswer(id, parts[1]);
                        String result = connection.expect("answerResult").string("message");

                        System.out.println("Task " + id + ": " + result);

                        timers.remove(id);
                        threads.remove(id);

                        completedTasks++;
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid task ID.");
                    }
                }

                round++;
            }

            JsonMessage summary = connection.expect("gameResult");

            System.out.println("\n===== GAME FINISHED =====");
            System.out.println("Player: " + playerName);
            System.out.println("Total points: " + summary.number("points"));

            System.out.println(summary.string("leaderboard"));
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            CoordinatorClient.unregister();
        }
    }
}
