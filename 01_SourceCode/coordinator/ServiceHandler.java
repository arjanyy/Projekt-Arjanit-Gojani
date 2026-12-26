package coordinator;

import common.Config;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

// Nje ServiceHandler per secilen lidhje me Coordinator-in. Punon ne thread-in e vet.
//
// Mesazhet (tekst, nje rresht):
//   REGISTER <TIPI> <emri>  -> OK ... | ERROR ...   (lidhja mbetet e hapur)
//   FIND <TIPI>             -> FOUND <ip> | ERROR ... (pastaj lidhja mbyllet)
//   BROADCAST <teksti>      -> u dergohet te tjereve si "INFO <teksti>"
//   PONG                    -> pergjigje per PING
public class ServiceHandler implements Runnable {
    private final Socket socket;
    private PrintWriter output;
    private String key; // null derisa sherbimi te regjistrohet

    public ServiceHandler(Socket socket) {
        this.socket = socket;
    }

    public String getAddress() {
        return socket.getInetAddress().getHostAddress();
    }

    // Mund ta therrasin disa thread-a (p.sh. ping-thread dhe broadcast), prandaj synchronized.
    public synchronized void send(String message) {
        if (output != null) {
            output.println(message);
        }
    }

    public void close() {
        try {
            socket.close();
        } catch (IOException e) {
            // lidhja eshte mbyllur tashme
        }
    }

    @Override
    public void run() {
        String reason = "disconnected";

        try (Socket s = socket) {
            BufferedReader input = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            output = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);

            // Nese nuk vjen asnje mesazh (as PONG) per 15 sekonda, sherbimi ka rene.
            s.setSoTimeout(Config.PING_TIMEOUT);

            String line;
            while ((line = input.readLine()) != null) {
                String[] parts = line.trim().split(" ", 2);
                String command = parts[0].toUpperCase(Locale.ROOT);
                String argument = parts.length > 1 ? parts[1].trim() : "";

                switch (command) {
                case "REGISTER":
                    handleRegister(argument);
                    break;
                case "FIND":
                    handleFind(argument);
                    return; // FIND eshte kerkese e shkurter, mbyllim lidhjen
                case "BROADCAST":
                    handleBroadcast(argument);
                    break;
                case "PONG":
                    break; // sherbimi eshte gjalle, s'kemi cfare te bejme
                default:
                    send("ERROR Unknown command: " + command);
                    CoordinatorServer.log("Unknown command from " + getAddress() + ": " + line);
                }
            }
        } catch (SocketTimeoutException e) {
            reason = "is not responding (no PONG)";
        } catch (IOException e) {
            reason = "disconnected";
        } finally {
            if (key != null) {
                CoordinatorServer.unregister(key, this, reason);
            }
        }
    }

    private void handleRegister(String argument) {
        if (key != null) {
            send("ERROR Already registered as " + key);
            return;
        }

        String[] parts = argument.split(" ", 2);
        String type = parts[0].toUpperCase(Locale.ROOT);
        String name = parts.length > 1 ? parts[1].trim() : "";

        String newKey;
        if (type.equals("TASK") || type.equals("SCORE")) {
            newKey = type;
        } else if (type.equals("SOLVER") && !name.isEmpty()) {
            newKey = "SOLVER-" + name;
        } else {
            send("ERROR Use: REGISTER TASK | REGISTER SCORE | REGISTER SOLVER <name>");
            CoordinatorServer.log("Invalid registration from " + getAddress());
            return;
        }

        String error = CoordinatorServer.register(newKey, this);
        if (error == null) {
            key = newKey;
        } else {
            send("ERROR " + error);
            CoordinatorServer.log("Registration refused: " + error);
        }
    }

    private void handleFind(String type) {
        type = type.toUpperCase(Locale.ROOT);
        String address = CoordinatorServer.find(type);

        if (address == null) {
            send("ERROR " + type + " service is not available.");
            CoordinatorServer.log(getAddress() + " asked for " + type + " -> not available");
            return;
        }

        // Nese sherbimi punon ne te njejtin kompjuter me Coordinator-in, IP e tij duket si 127.0.0.1.
        // Ne ate rast i japim IP-ne e ketij kompjuteri, ashtu si e sheh klienti.
        if (address.startsWith("127.") || address.equals("0:0:0:0:0:0:0:1")) {
            address = socket.getLocalAddress().getHostAddress();
        }

        send("FOUND " + address);
        CoordinatorServer.log(getAddress() + " asked for " + type + " -> " + address);
    }

    private void handleBroadcast(String text) {
        if (key == null) {
            send("ERROR Register first.");
            CoordinatorServer.log("Unregistered broadcast from " + getAddress());
            return;
        }
        CoordinatorServer.log("Message from " + key + ": " + text);
        CoordinatorServer.broadcast(this, key + ": " + text);
    }
}
