package taskservice;

import common.Config;
import common.CoordinatorClient;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

// Versioni ne konsole i Task Service (pa GUI).
public class TaskServer {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        TaskManager taskManager = new TaskManager();
        new TaskCreator(taskManager, scanner).showMenu();

        System.out.print("Coordinator IP (Enter = no coordinator): ");
        String coordinatorIp = scanner.nextLine().trim();

        // Nese kemi Coordinator, e pyesim ku eshte Score Service.
        String scoreServerAddress = null;
        if (!coordinatorIp.isEmpty()) {
            scoreServerAddress = CoordinatorClient.find(coordinatorIp, "SCORE");
        }
        if (scoreServerAddress == null) {
            System.out.print("Score Server IP (Enter = localhost): ");
            scoreServerAddress = scanner.nextLine().trim();
            if (scoreServerAddress.isEmpty()) {
                scoreServerAddress = "localhost";
            }
        }

        scanner.close(); // nuk lexojme me nga tastiera

        String gameId = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss.SSS"));

        try (ServerSocket server = new ServerSocket(Config.TASK_PORT)) {
            ScoreDelivery.start();
            System.out.println("\n===== TASK SERVER =====");
            System.out.println("Server started on port " + Config.TASK_PORT);
            System.out.println("Available tasks: " + taskManager.getTasks().size());
            System.out.println("Score Server: " + scoreServerAddress);

            if (!coordinatorIp.isEmpty() && CoordinatorClient.register(coordinatorIp, "TASK", "TaskService")) {
                CoordinatorClient.broadcast("New game started: " + gameId);
            }
            System.out.println("Waiting for players...");

            while (true) {
                Socket client = server.accept();
                // Cdo lojtar merr thread-in e vet, keshtu luajne disa njekohesisht.
                ClientHandler handler = new ClientHandler(client, taskManager, gameId,
                        scoreServerAddress);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}
