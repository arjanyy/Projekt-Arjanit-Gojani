package taskservice;

import common.Task;
import java.util.Scanner;

// Menuja ne konsole per krijimin e detyrave (perdoret nga TaskServer).
public class TaskCreator {
    private TaskManager taskManager;
    private Scanner scanner;

    public TaskCreator(TaskManager taskManager, Scanner scanner) {
        this.taskManager = taskManager;
        this.scanner = scanner;
    }

    // Kthehet vetem kur zgjidhet "Start the game".
    public void showMenu() {
        while (true) {
            System.out.println("\n===== TASK MANAGEMENT =====");
            System.out.println("1. Create a new task");
            System.out.println("2. Load default tasks");
            System.out.println("3. View all tasks");
            System.out.println("4. Start the game");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
            case "1":
                createTask();
                break;
            case "2":
                // loadDefaultTasks nuk shton detyra qe ekzistojne tashme
                taskManager.loadDefaultTasks();
                System.out.println("Default tasks loaded!");
                break;
            case "3":
                showTasks();
                break;
            case "4":
                if (taskManager.getTasks().isEmpty()) {
                    System.out.println("Please add at least one task.");
                } else {
                    return;
                }
                break;
            default:
                System.out.println("Invalid option. Try again.");
            }
        }
    }

    private void createTask() {
        System.out.println("\n===== CREATE NEW TASK =====");
        String type = readText("Category: ");
        String content = readText("Question: ");
        String answer = readText("Correct answer: ");
        int points = readNumber("Points: ");
        int timeLimit = readNumber("Time limit in seconds: ");

        try {
            taskManager.addTask(type, content, points, timeLimit, answer);
            System.out.println("Task created successfully!");
        } catch (IllegalArgumentException e) {
            System.out.println("Could not create task: " + e.getMessage());
        }
    }

    private String readText(String message) {
        while (true) {
            System.out.print(message);
            String text = scanner.nextLine().trim();
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("This field cannot be empty.");
        }
    }

    private int readNumber(String message) {
        while (true) {
            System.out.print(message);
            try {
                int number = Integer.parseInt(scanner.nextLine().trim());
                if (number > 0) {
                    return number;
                }
                System.out.println("Enter a positive number.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    private void showTasks() {
        System.out.println("\n===== AVAILABLE TASKS =====");
        if (taskManager.getTasks().isEmpty()) {
            System.out.println("No tasks available.");
            return;
        }

        for (Task task : taskManager.getTasks()) {
            System.out.println("\nID: " + task.getId());
            System.out.println("Category: " + task.getType());
            System.out.println("Question: " + task.getContent());
            System.out.println("Points: " + task.getPoints());
            System.out.println("Time: " + task.getTimeLimit() + " seconds");
        }
    }
}
