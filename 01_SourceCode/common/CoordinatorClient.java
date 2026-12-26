package common;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

// Klasa qe e perdorin sherbimet per te folur me Coordinator-in.
// Coordinator-i eshte opsional: nese nuk punon, sherbimet vazhdojne te punojne si me pare.
public class CoordinatorClient {
    private static final int REQUEST_TIMEOUT = 3000;
    // Lidhja e hapur e ketij programi me Coordinator-in (nje per program).
    private static Socket socket;
    private static PrintWriter output;

    // Regjistron sherbimin dhe e mban lidhjen hapur qe te pergjigjemi ne PING.
    public static synchronized boolean register(String coordinatorIp, String type, String name) {
        unregister(); // nese ishim te regjistruar me pare, e mbyllim lidhjen e vjeter

        try {
            socket = connect(coordinatorIp);
            BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            output = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);

            output.println("REGISTER " + type + " " + name);
            String reply = input.readLine();

            if (reply == null || !reply.startsWith("OK")) {
                System.out.println("[Coordinator] Registration failed: " + reply);
                unregister();
                return false;
            }
            System.out.println("[Coordinator] " + reply);
            socket.setSoTimeout(Config.PING_TIMEOUT);

            // Thread qe degjon mesazhet nga Coordinator-i (PING dhe INFO).
            Socket mySocket = socket;
            Thread listener = new Thread(() -> listen(mySocket, input), "Coordinator-Listener");
            listener.setDaemon(true);
            listener.start();
            return true;
        } catch (IOException e) {
            System.out
                    .println("[Coordinator] Not reachable at " + coordinatorIp + ": " + e.getMessage());
            unregister();
            return false;
        }
    }

    // Lidhje me Coordinator-in. Presim max 3 sekonda qe programi te mos bllokohet nese IP eshte gabim.
    private static Socket connect(String coordinatorIp) throws IOException {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(coordinatorIp, Config.COORDINATOR_PORT), REQUEST_TIMEOUT);
            s.setSoTimeout(REQUEST_TIMEOUT);
            return s;
        } catch (IOException e) {
            s.close();
            throw e;
        }
    }

    private static void listen(Socket mySocket, BufferedReader input) {
        try {
            String line;
            while ((line = input.readLine()) != null) {
                if (line.equals("PING")) {
                    synchronized (CoordinatorClient.class) {
                        if (mySocket == socket) {
                            send("PONG");
                        }
                    }
                } else if (line.startsWith("INFO ")) {
                    System.out.println("[Coordinator] " + line.substring(5));
                } else {
                    System.out.println("[Coordinator] " + line);
                }
            }
        } catch (IOException e) {
            // lidhja u mbyll
        }

        // Shfaqim mesazh vetem nese lidhja ra vete (jo kur e mbyllem ne).
        synchronized (CoordinatorClient.class) {
            if (mySocket == socket) {
                System.out.println("[Coordinator] Lost connection to the Coordinator.");
                unregister();
            }
        }
    }

    // Dergon njoftim qe Coordinator-i ua kalon te gjithe sherbimeve te tjera.
    public static void broadcast(String text) {
        send("BROADCAST " + text);
    }

    private static synchronized void send(String message) {
        if (output != null) {
            output.println(message);
        }
    }

    public static synchronized void unregister() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
                // nuk ka rendesi
            }
        }
        socket = null;
        output = null;
    }

    // Pyet Coordinator-in per IP-ne e nje sherbimi. Kthen null nese nuk gjendet.
    public static String find(String coordinatorIp, String type) {
        try (Socket s = connect(coordinatorIp)) {
            BufferedReader input = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);

            out.println("FIND " + type);
            String reply = input.readLine();

            if (reply != null && reply.startsWith("FOUND ")) {
                String address = reply.substring(6).trim();
                System.out.println("[Coordinator] " + type + " service is at " + address);
                return address;
            }
            System.out.println("[Coordinator] " + reply);
            return null;
        } catch (IOException e) {
            System.out
                    .println("[Coordinator] Not reachable at " + coordinatorIp + ": " + e.getMessage());
            return null;
        }
    }
}
