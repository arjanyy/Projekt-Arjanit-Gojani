package scoreservice;

import common.Config;
import common.CoordinatorClient;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

// Score Service. Mund te niset ne konsole (ky main) ose me dritare (ScoreGUI).
public class ScoreServer {
    // E mbajme referencen qe registry te mos fshihet nga garbage collector-i.
    private static Registry registry;

    // Nis RMI registry-n dhe regjistron objektin ScoreImplementation.
    // E perdorin edhe main-i ketu edhe ScoreGUI.
    public static ScoreImplementation start(String thisComputerIp, String coordinatorIp)
            throws Exception {
        // Pa kete, kompjuterat e tjere mund te marrin IP te gabuar per objektin RMI.
        System.setProperty("java.rmi.server.hostname", thisComputerIp);

        registry = LocateRegistry.createRegistry(Config.RMI_REGISTRY_PORT);
        ScoreImplementation scoreService = new ScoreImplementation();
        registry.rebind(Config.SCORE_SERVICE_NAME, scoreService);

        System.out.println("===== SCORE SERVER =====");
        System.out.println("RMI Registry started on " + thisComputerIp + ":" + Config.RMI_REGISTRY_PORT);
        System.out.println("Waiting for player scores...");

        if (!coordinatorIp.isEmpty()) {
            CoordinatorClient.register(coordinatorIp, "SCORE", "ScoreService");
        }
        return scoreService;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("This computer's IP (Enter = localhost): ");
        String ip = scanner.nextLine().trim();
        if (ip.isEmpty()) {
            ip = "localhost";
        }

        System.out.print("Coordinator IP (Enter = no coordinator): ");
        String coordinatorIp = scanner.nextLine().trim();
        scanner.close(); // nuk lexojme me nga tastiera

        try {
            start(ip, coordinatorIp);
            // Programi vazhdon te punoje sepse RMI ka thread-at e vet.
        } catch (Exception e) {
            System.out.println("Score Server error: " + e.getMessage());
        }
    }
}
