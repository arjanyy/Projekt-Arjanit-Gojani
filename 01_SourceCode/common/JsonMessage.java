package common;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Mesazhet e lojës janë objekte JSON me fusha tekst ose numra të plotë.
public record JsonMessage(String type, Map<String, ?> fields) {
    private static final String STRING = "\"(?:[^\"\\\\\\x00-\\x1f]|\\\\(?:[\"\\\\/bfnrt]|u[0-9a-fA-F]{4}))*+\"";
    private static final String SPACE = "[ \\t\\r\\n]*";
    private static final Pattern FIELD = Pattern.compile(SPACE + "(" + STRING + ")" + SPACE + ":"
            + SPACE + "(" + STRING + "|-?(?:0|[1-9][0-9]*))" + SPACE + "([,}])");
    private static final Pattern ESCAPE = Pattern.compile("\\\\(u[0-9a-fA-F]{4}|.)");

    public String string(String name) throws IOException {
        if (fields.get(name) instanceof String value) {
            return value;
        }
        throw new IOException("Expected text field: " + name);
    }

    public int number(String name) throws IOException {
        if (fields.get(name) instanceof Integer value) {
            return value;
        }
        throw new IOException("Expected integer field: " + name);
    }

    public String encode() {
        StringJoiner json = new StringJoiner(",", "{", "}");
        json.add("\"type\":" + quote(type));
        fields.forEach((name, value) -> json.add(quote(name) + ":"
                + (value instanceof String text ? quote(text) : value)));
        return json.toString();
    }

    public static JsonMessage decode(String line) throws IOException {
        String json = line.strip();
        Map<String, Object> fields = new HashMap<>();
        if (json.startsWith("{")) {
            Matcher matcher = FIELD.matcher(json);
            int offset = 1;
            while (matcher.region(offset, json.length()).lookingAt()) {
                String name = unquote(matcher.group(1));
                String token = matcher.group(2);
                Object value;
                try {
                    value = token.startsWith("\"") ? unquote(token) : Integer.valueOf(token);
                } catch (NumberFormatException e) {
                    throw new IOException("Integer outside supported range: " + name, e);
                }
                if (fields.putIfAbsent(name, value) != null) {
                    throw new IOException("Repeated JSON field: " + name);
                }
                offset = matcher.end();
                if (matcher.group(3).equals("}")) {
                    if (offset == json.length() && fields.remove("type") instanceof String type) {
                        return new JsonMessage(type, fields);
                    }
                    break;
                }
            }
        }
        throw new IOException("Invalid JSON message.");
    }

    private static String quote(String value) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
            case '"', '\\' -> result.append('\\').append(c);
            case '\n' -> result.append("\\n");
            case '\r' -> result.append("\\r");
            case '\t' -> result.append("\\t");
            default -> {
                if (c < 32) {
                    result.append(String.format("\\u%04x", (int) c));
                } else {
                    result.append(c);
                }
            }
            }
        }
        return result.append('"').toString();
    }

    private static String unquote(String token) {
        Matcher matcher = ESCAPE.matcher(token.substring(1, token.length() - 1));
        return matcher.replaceAll(match -> {
            String escape = match.group(1);
            String value = switch (escape) {
            case "b" -> "\b";
            case "f" -> "\f";
            case "n" -> "\n";
            case "r" -> "\r";
            case "t" -> "\t";
            default -> escape.startsWith("u")
                    ? String.valueOf((char) Integer.parseInt(escape.substring(1), 16)) : escape;
            };
            return Matcher.quoteReplacement(value);
        });
    }
}
