package taskservice;

import common.Task;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

// Mban listen e detyrave dhe pergjigjet e sakta. Detyrat ruhen ne tasks.txt.
// Metodat jane synchronized sepse disa lojtare (thread-a) e perdorin njekohesisht.
public class TaskManager {
    private static final Path FILE = Path.of("tasks.txt");

    private record Example(String type, String question, int points, int seconds, String answer) {}

    // Pozicioni ne liste percakton ID-ne fillestare te seciles sfide.
    private static final List<Example> EXAMPLES = List.of(
            new Example("Mathematics", "How much is 15 + 7?", 20, 30, "22"),
            new Example("Java", "What is the output of 10 % 3?", 15, 40, "1"),
            new Example("Logic", "Find the next number: 2, 4, 8, 16, ...", 10, 30, "32"),
            new Example("Algorithms", "What is the worst-case time complexity of Binary Search?",
                    20, 45, "O(log n)"),
            new Example("Binary", "Convert binary 1010 to decimal.", 15, 40, "10"),
            new Example("Mathematics", "What is the square root of 144?", 10, 30, "12"),
            new Example("Java", "Which keyword is used to inherit a class in Java?", 15, 40, "extends"),
            new Example("Logic", "Find the next number: 1, 4, 9, 16, 25, ...", 20, 45, "36"),
            new Example("Database", "Which SQL command retrieves data?", 15, 20, "SELECT"),
            new Example("Reverse a String", "Reverse the string \"battle\".", 10, 30, "elttab"),
            new Example("Prime Number", "Is 29 a prime number?", 10, 30, "yes"),
            new Example("Sort a List", "Sort 7, -2, 5, 1 in ascending order.", 15, 40, "-2,1,5,7"),
            new Example("Count Words", "Count the words in \"Java sockets connect several distributed services\".",
                    10, 30, "6"),
            new Example("Palindrome", "Is \"level\" a palindrome?", 10, 30, "yes"),
            new Example("Arithmetic Expression", "Evaluate (8 + 4) / 3 + 2 * 5.", 15, 40, "14"));

    static final int EXAMPLE_COUNT = EXAMPLES.size();

    private ArrayList<Task> tasks = new ArrayList<>();
    private HashMap<Integer, String> answers = new HashMap<>(); // id -> pergjigja e sakte
    private int nextId = 1;

    public TaskManager() {
        loadTasks();
    }

    public synchronized ArrayList<Task> getTasks() {
        return new ArrayList<>(tasks); // kthejme kopje qe lista te mos ndryshoje gjate lojes
    }

    public synchronized String getCorrectAnswer(int id) {
        return answers.get(id);
    }

    public synchronized void addTask(String type, String content, int points, int timeLimit,
            String answer) {
        validateTask(type, content, points, timeLimit, answer);
        appendTask(new Task(nextId, type, content, points, timeLimit), answer);
        saveTasks();
    }

    private void appendTask(Task task, String answer) {
        tasks.add(task);
        answers.put(task.getId(), answer);
        nextId = Math.max(nextId, task.getId() + 1);
    }

    public synchronized void updateTask(int id, String type, String content, int points, int timeLimit,
            String answer) {
        validateTask(type, content, points, timeLimit, answer);

        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId() == id) {
                tasks.set(i, new Task(id, type, content, points, timeLimit));
                answers.put(id, answer);
                saveTasks();
                return;
            }
        }
    }

    public synchronized void deleteTask(int id) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId() == id) {
                tasks.remove(i);
                answers.remove(id);
                saveTasks();
                return;
            }
        }
    }

    private void validateTask(String type, String content, int points, int timeLimit, String answer) {
        if (type.isBlank() || content.isBlank() || answer.isBlank()) {
            throw new IllegalArgumentException("All fields are required.");
        }
        if (points <= 0 || timeLimit <= 0) {
            throw new IllegalArgumentException("Points and time must be positive.");
        }
        if (answer.equalsIgnoreCase("TIMEOUT")) {
            throw new IllegalArgumentException("TIMEOUT is reserved by the system.");
        }
        // "|" perdoret si ndares ne skedar, prandaj nuk lejohet.
        if ((type + content + answer).contains("|")) {
            throw new IllegalArgumentException("Do not use the | character.");
        }
    }

    // Cdo rresht ne skedar: id|kategoria|pyetja|piket|koha|pergjigja
    private void saveTasks() {
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(FILE))) {
            for (Task task : tasks) {
                writer.println(task.getId() + "|" + task.getType() + "|" + task.getContent() + "|"
                        + task.getPoints() + "|" + task.getTimeLimit() + "|"
                        + answers.get(task.getId()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save tasks.", e);
        }
    }

    private void loadTasks() {
        try (BufferedReader reader = Files.newBufferedReader(FILE)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split("\\|");
                if (parts.length != 6) {
                    System.out.println("Skipping invalid line in tasks.txt: " + line);
                    continue;
                }
                appendTask(new Task(Integer.parseInt(parts[0]), parts[1], parts[2],
                        Integer.parseInt(parts[3]), Integer.parseInt(parts[4])), parts[5]);
            }
            System.out.println("Loaded " + tasks.size() + " tasks from " + FILE);
        } catch (NoSuchFileException e) {
            loadDefaultTasks();
        } catch (IOException e) {
            System.out.println("Could not read " + FILE + ": " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("tasks.txt has a wrong number: " + e.getMessage());
        }
    }

    private boolean hasExample(Example example) {
        return tasks.stream().anyMatch(task -> task.getContent().equalsIgnoreCase(example.question()));
    }

    synchronized boolean hasAllExamples() {
        return EXAMPLES.stream().allMatch(this::hasExample);
    }

    public synchronized void loadDefaultTasks() {
        int previousSize = tasks.size();
        for (int i = 0; i < EXAMPLE_COUNT; i++) {
            Example example = EXAMPLES.get(i);
            if (hasExample(example)) {
                continue;
            }
            // Nese ID-ja i perket nje pyetjeje tjeter, ruajme ate pyetje dhe zgjedhim nje ID te lire.
            int id = answers.containsKey(i + 1) ? Math.max(nextId, EXAMPLE_COUNT + 1) : i + 1;
            appendTask(new Task(id, example.type(), example.question(), example.points(), example.seconds()),
                    example.answer());
        }
        if (tasks.size() != previousSize) {
            tasks.sort(Comparator.comparingInt(Task::getId));
            saveTasks();
        }
    }
}
