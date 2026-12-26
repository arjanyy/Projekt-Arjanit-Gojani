package solverservice;

import common.Task;

public class TaskTimer implements Runnable {
    private final Task task;
    private volatile boolean expired = false;

    public TaskTimer(Task task) {
        this.task = task;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(task.getTimeLimit() * 1000L);

            expired = true;

            System.out.println("\nTime is up for task " + task.getId());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public boolean isExpired() {
        return expired;
    }
}
