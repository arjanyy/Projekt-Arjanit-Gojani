package solverservice;

import common.Task;
import common.Theme;
import java.awt.*;
import java.util.concurrent.BlockingQueue;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

// Karta e nje pyetjeje ne ekranin e lojtarit, me kohematesin e vet.
public class QuestionCard extends JPanel {
    private final Task task;
    private String answer;

    private final JTextField answerField;
    private final JButton submitButton;
    private final JLabel timerLabel;
    private final JLabel resultLabel;
    private final JProgressBar timeBar;

    private Thread timerThread;
    private boolean submitted = false;

    // Kur lojtari pergjigjet, karta futet ne kete radhe. SolverGUI e merr dhe e dergon te serveri.
    private final BlockingQueue<QuestionCard> answers;

    public QuestionCard(Task task, BlockingQueue<QuestionCard> answers) {
        this.task = task;
        this.answers = answers;

        setLayout(new BorderLayout(10, 7));
        setBackground(Theme.PANEL);
        setBorder(new EmptyBorder(13, 18, 13, 18));

        // Lart: kategoria, piket dhe koha
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBackground(Theme.PANEL);
        topPanel.add(Theme.createLabel(task.getType(), 21, Theme.LAVENDER), BorderLayout.WEST);
        topPanel.add(Theme.createLabel(task.getPoints() + " pts", 17, Theme.GOLD), BorderLayout.EAST);

        timerLabel = Theme.createLabel("Time left: " + task.getTimeLimit() + " s", 15, Theme.WHITE);
        timeBar = new JProgressBar(0, task.getTimeLimit());
        timeBar.setValue(task.getTimeLimit());
        timeBar.setForeground(Theme.LAVENDER);
        timeBar.setBackground(Theme.SECONDARY);
        timeBar.setBorderPainted(false);

        JPanel timerPanel = new JPanel(new BorderLayout(5, 8));
        timerPanel.setBackground(Theme.PANEL);
        timerPanel.add(timerLabel, BorderLayout.NORTH);
        timerPanel.add(timeBar, BorderLayout.SOUTH);
        topPanel.add(timerPanel, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        // Ne mes: pyetja
        add(new QuestionText(task.getContent()), BorderLayout.CENTER);

        // Poshte: fusha e pergjigjes dhe butoni
        answerField = Theme.createTextField();
        answerField.setAlignmentX(Component.LEFT_ALIGNMENT);

        submitButton = Theme.createButton("Submit Answer", Theme.PURPLE);
        submitButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));

        resultLabel = Theme.createLabel(" ", 15, Theme.GRAY);
        resultLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setBackground(Theme.PANEL);
        bottomPanel.add(Theme.createLabel("Your answer", 14, Theme.GRAY));
        bottomPanel.add(Box.createVerticalStrut(8));
        bottomPanel.add(answerField);
        bottomPanel.add(Box.createVerticalStrut(15));
        bottomPanel.add(submitButton);
        bottomPanel.add(Box.createVerticalStrut(12));
        bottomPanel.add(resultLabel);
        add(bottomPanel, BorderLayout.SOUTH);

        submitButton.addActionListener(e -> submit(false));
        answerField.addActionListener(e -> submit(false));

        startTimer();
    }

    public Task getTask() {
        return task;
    }

    public String getAnswer() {
        return answer;
    }

    // Cdo pyetje ka thread-in e vet qe numeron kohen.
    private void startTimer() {
        long startTime = System.currentTimeMillis();

        timerThread = new Thread(() -> {
            try {
                while (true) {
                    int secondsPassed = (int) ((System.currentTimeMillis() - startTime) / 1000);
                    int remaining = Math.max(0, task.getTimeLimit() - secondsPassed);

                    // Komponentet e Swing ndryshohen vetem ne thread-in e GUI-se.
                    SwingUtilities.invokeLater(() -> updateTimer(remaining));

                    if (remaining == 0) {
                        break;
                    }
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                // lojtari u pergjigj, thread-i ndalet
            }
        }, "Task-" + task.getId());

        timerThread.setDaemon(true);
        timerThread.start();
        System.out.println(timerThread.getName() + " started.");
    }

    private void updateTimer(int remaining) {
        if (submitted) {
            return;
        }

        timerLabel.setText("Time left: " + remaining + " s");
        timeBar.setValue(remaining);

        if (remaining <= 10) {
            timerLabel.setForeground(Theme.RED);
            timeBar.setForeground(Theme.RED);
        }
        if (remaining <= 5 && remaining > 0)
            timerLabel.setText("Hurry!   " + remaining + " s left");
        if (remaining == 0) {
            submit(true);
        }
    }

    private void submit(boolean expired) {
        if (submitted) {
            return;
        }

        String text = answerField.getText().trim();
        if (!expired && text.isEmpty()) {
            resultLabel.setText("Please enter an answer.");
            resultLabel.setForeground(Theme.GOLD);
            return;
        }

        submitted = true;
        timerThread.interrupt();

        answer = expired ? "TIMEOUT" : text;
        answerField.setEditable(false);
        submitButton.setEnabled(false);
        resultLabel.setText(expired ? "Time is up!" : "Checking answer...");

        answers.offer(this);
    }

    public void showResult(String result) {
        resultLabel.setText(result);

        if (result.startsWith("Correct!")) {
            resultLabel.setForeground(Theme.GREEN);
            submitButton.setText("Correct!");
        } else {
            resultLabel.setForeground(Theme.RED);
            submitButton.setText("Finished");
        }
    }
}
