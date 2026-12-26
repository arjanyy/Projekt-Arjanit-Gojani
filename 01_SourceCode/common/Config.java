package common;

// Portet qe perdorin sherbimet. I mbajme ne nje vend te vetem.
public class Config {
    public static final int TASK_PORT = 5000; // Task Service (socket)
    public static final int COORDINATOR_PORT = 6000; // Coordinator / Gateway (socket)
    public static final int RMI_REGISTRY_PORT = 1099; // RMI registry i Score Service
    public static final int RMI_OBJECT_PORT = 1100; // porti i objektit RMI (per firewall)

    public static final String SCORE_SERVICE_NAME = "ScoreService";

    // Coordinator-i dergon PING cdo 5 sekonda.
    // Nese nje sherbim nuk pergjigjet per 15 sekonda, konsiderohet i shkeputur.
    public static final int PING_INTERVAL = 5000;
    public static final int PING_TIMEOUT = 15000;
}
