package common;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class GameConnection {
    private final BufferedReader input;
    private final BufferedWriter output;

    public GameConnection(Socket socket) throws IOException {
        input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        output = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    public void send(String type, Map<String, ?> fields) throws IOException {
        output.write(new JsonMessage(type, fields).encode());
        output.newLine();
        output.flush();
    }

    public JsonMessage read() throws IOException {
        String line = input.readLine();
        if (line == null) {
            throw new EOFException("Connection closed.");
        }
        return JsonMessage.decode(line);
    }

    public JsonMessage expect(String type) throws IOException {
        JsonMessage message = read();
        if (message.type().equals("error")) {
            throw new IOException(message.string("message"));
        }
        if (!message.type().equals(type)) {
            throw new IOException("Expected " + type + ", received " + message.type());
        }
        return message;
    }

    public void sendTask(Task task) throws IOException {
        send("task", Map.of("id", task.getId(), "category", task.getType(), "content", task.getContent(),
                "points", task.getPoints(), "timeLimit", task.getTimeLimit()));
    }

    public Task readTask() throws IOException {
        JsonMessage task = expect("task");
        return new Task(task.number("id"), task.string("category"), task.string("content"),
                task.number("points"), task.number("timeLimit"));
    }

    public void sendAnswer(int id, String answer) throws IOException {
        send(answer.equals("TIMEOUT") ? "timeout" : "answer", Map.of("id", id, "answer", answer));
        System.out.println("Sent answer for task " + id + (answer.equals("TIMEOUT") ? " (timeout)" : ""));
    }
}
