package ma.upf.medicare.teleconsultation.chat.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ma.upf.medicare.teleconsultation.chat.model.ChatHistoryPageDto;
import ma.upf.medicare.teleconsultation.chat.model.ChatMessageDto;

/**
 * Dependency-free JSON serializer and parser for teleconsultation chat payloads.
 */
public final class ChatJsonMapper {

    private static final Pattern CONTENT_PATTERN =
            Pattern.compile("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");

    private ChatJsonMapper() {
    }

    public static String extractContent(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return null;
        }
        Matcher matcher = CONTENT_PATTERN.matcher(rawJson);
        if (!matcher.find()) {
            return null;
        }
        return unescapeJson(matcher.group(1));
    }

    public static String toMessageEventJson(ChatMessageDto dto) {
        return "{\"type\":\"message\",\"data\":" + toMessageJson(dto) + "}";
    }

    public static String toErrorEventJson(String code, String message) {
        return "{\"type\":\"error\",\"code\":\"" + escapeJson(code)
                + "\",\"message\":\"" + escapeJson(message) + "\"}";
    }

    public static String toHistoryJson(ChatHistoryPageDto page) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"consultationId\":\"").append(escapeJson(page.consultationId())).append('"')
                .append(",\"page\":").append(page.page())
                .append(",\"size\":").append(page.size())
                .append(",\"totalMessages\":").append(page.totalMessages())
                .append(",\"hasMore\":").append(page.hasMore())
                .append(",\"messages\":[");
        for (int i = 0; i < page.messages().size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(toMessageJson(page.messages().get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String toMessageJson(ChatMessageDto dto) {
        return "{"
                + "\"id\":" + (dto.id() == null ? "null" : dto.id()) + ","
                + "\"consultationId\":\"" + escapeJson(dto.consultationId()) + "\","
                + "\"senderId\":\"" + escapeJson(dto.senderId()) + "\","
                + "\"senderRole\":\"" + escapeJson(dto.senderRole()) + "\","
                + "\"content\":\"" + escapeJson(dto.content()) + "\","
                + "\"sentAt\":\"" + escapeJson(dto.sentAt() == null ? "" : dto.sentAt().toString()) + "\""
                + "}";
    }

    public static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    private static String unescapeJson(String escaped) {
        StringBuilder sb = new StringBuilder(escaped.length());
        for (int i = 0; i < escaped.length(); i++) {
            char c = escaped.charAt(i);
            if (c == '\\' && i + 1 < escaped.length()) {
                char next = escaped.charAt(++i);
                switch (next) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 4 < escaped.length()) {
                            String hex = escaped.substring(i + 1, i + 5);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                                i += 4;
                            } catch (NumberFormatException e) {
                                sb.append("\\u");
                            }
                        } else {
                            sb.append("\\u");
                        }
                    }
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
