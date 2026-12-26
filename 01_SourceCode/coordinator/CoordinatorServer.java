package coordinator;

import common.Config;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;

// Coordinator / Gateway Service.
// 1. Regjistron sherbimet qe lidhen (TASK, SCORE, SOLVER).
// 2. Ruton mesazhet: FIND (ku eshte nje sherbim) dhe BROADCAST (njoftim per te gjithe).
// 3. Zbulon sherbimet e shkeputura me PING / PONG.
// 4. Dergon mesazhe ERROR kur kerkesa nuk mund te kryhet.
public class CoordinatorServer {
    // Sherbimet e regjistruara: celesi -> handler-i i lidhjes.
    // Celesi eshte "TASK", "SCORE" ose "SOLVER-emri".
    private static final LinkedHashMap<String, ServiceHandler> services = new LinkedHashMap<>();

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(Config.COORDINATOR_PORT)) {
            System.out.println("===== COORDINATOR / GATEWAY =====");
            System.out.println("Listening on port " + Config.COORDINATOR_PORT);
            System.out.println("Waiting for services...");

            // Thread i vecante qe dergon PING te te gjithe sherbimet.
            Thread pingThread = new Thread(CoordinatorServer::pingServices, "Ping-Thread");
            pingThread.setDaemon(true);
            pingThread.start();

            while (true) {
                Socket socket = server.accept();
                log("Connection from " + socket.getRemoteSocketAddress());
                // Cdo lidhje merr thread-in e vet.
                new Thread(new ServiceHandler(socket)).start();
            }
        } catch (IOException e) {
            log("Coordinator error: " + e.getMessage());
        }
    }

    // Kthen null nese regjistrimi u krye, perndryshe mesazhin e gabimit.
    public static synchronized String register(String key, ServiceHandler handler) {
        ServiceHandler old = services.get(key);

        if (old != null) {
            // I njejti kompjuter po rilidhet (p.sh. e ristartuam sherbimin): zevendesojme lidhjen e vjeter.
            if (old.getAddress().equals(handler.getAddress())) {
                log(key + " reconnected. Closing the old connection.");
                old.close();
            } else {
                return key + " is already registered from " + old.getAddress();
            }
        }

        handler.send("OK Registered as " + key);
        services.put(key, handler);
        log("REGISTERED " + key + " from " + handler.getAddress());
        printServices();
        broadcast(handler, key + " joined the system.");
        return null;
    }

    public static synchronized void unregister(String key, ServiceHandler handler, String reason) {
        // E heqim vetem nese ne liste eshte ende kjo lidhje (jo nje me e re).
        if (services.remove(key, handler)) {
            log(key + " " + reason);
            printServices();
            broadcast(handler, key + " left the system (" + reason + ").");
        }
    }

    // Kthen IP-ne e sherbimit, ose null nese nuk eshte i lidhur.
    public static synchronized String find(String key) {
        ServiceHandler handler = services.get(key);
        return handler == null ? null : handler.getAddress();
    }

    // Ia dergon mesazhin te gjithe sherbimeve pervec derguesit.
    public static synchronized void broadcast(ServiceHandler sender, String text) {
        for (ServiceHandler handler : services.values()) {
            if (handler != sender) {
                handler.send("INFO " + text);
            }
        }
    }

    private static void pingServices() {
        while (true) {
            try {
                Thread.sleep(Config.PING_INTERVAL);
            } catch (InterruptedException e) {
                return;
            }

            ArrayList<ServiceHandler> list;
            synchronized (CoordinatorServer.class) {
                list = new ArrayList<>(services.values());
            }
            for (ServiceHandler handler : list) {
                handler.send("PING");
            }
        }
    }

    private static synchronized void printServices() {
        System.out.println("---- Connected services (" + services.size() + ") ----");
        for (String key : services.keySet()) {
            System.out.println("  " + key + "  ->  " + services.get(key).getAddress());
        }
        System.out.println("--------------------------------");
    }

    public static void log(String message) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        System.out.println("[" + time + "] " + message);
    }
}
