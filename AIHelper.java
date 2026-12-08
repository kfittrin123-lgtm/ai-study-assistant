// AIHelper.java
import java.io.FileWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class AIHelper {
    public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private final String modelName;

    public AIHelper() {
        this(DEFAULT_MODEL);
    }

    public AIHelper(String modelName) {
        this.modelName = (modelName == null || modelName.trim().isEmpty())
                ? DEFAULT_MODEL
                : modelName.trim();
    }

    public static Path resolveConfigPath() {
        Path direct = Paths.get("config.txt");
        if (Files.exists(direct)) {
            return direct;
        }
        Path subFolderConfig = Paths.get("AIStudyAssistant", "config.txt");
        if (Files.exists(subFolderConfig)) {
            return subFolderConfig;
        }
        return direct;
    }

    public String ask(String prompt) throws AIServiceException {
        try {
            Path configPath = resolveConfigPath();
            if (!Files.exists(configPath)) {
                throw new AIServiceException("config.txt not found. Set your Gemini API key first.");
            }
            String apiKey = Files.readString(configPath).trim();
            if (apiKey.isEmpty()) {
                throw new AIServiceException("API key in config.txt is empty.");
            }
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + modelName + ":generateContent?key=" + apiKey;
            String escapedPrompt = escapeJsonString(prompt);
            String json = """
                    {
                      "contents": [
                        {
                          "parts": [
                            {
                              "text": "%s"
                            }
                          ]
                        }
                      ]
                    }
                    """.formatted(escapedPrompt);
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            try (FileWriter writer = new FileWriter("ai_log.txt", true)) {
                writer.write(body);
                writer.write("\n\n");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AIServiceException("Gemini API returned HTTP " + response.statusCode() + ": " + body);
            }
            return extractFirstTextField(body);
        } catch (AIServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new AIServiceException("Gemini API Error: " + e.getMessage());
        }
    }

    private String escapeJsonString(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '"':
                    sb.append("\\\"");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private String extractFirstTextField(String jsonBody) throws AIServiceException {
        if (jsonBody == null) {
            throw new AIServiceException("Empty response body from Gemini API.");
        }
        String marker = "\"text\"";
        int keyPos = jsonBody.indexOf(marker);
        while (keyPos != -1) {
            int colonPos = jsonBody.indexOf(':', keyPos + marker.length());
            if (colonPos == -1) {
                break;
            }
            int quoteStart = jsonBody.indexOf('"', colonPos + 1);
            if (quoteStart == -1) {
                break;
            }
            StringBuilder extracted = new StringBuilder();
            boolean escaping = false;
            for (int i = quoteStart + 1; i < jsonBody.length(); i++) {
                char ch = jsonBody.charAt(i);
                if (escaping) {
                    switch (ch) {
                        case '"':
                            extracted.append('"');
                            break;
                        case '\\':
                            extracted.append('\\');
                            break;
                        case 'n':
                            extracted.append('\n');
                            break;
                        case 'r':
                            extracted.append('\r');
                            break;
                        case 't':
                            extracted.append('\t');
                            break;
                        case 'u':
                            if (i + 4 < jsonBody.length()) {
                                String hex = jsonBody.substring(i + 1, i + 5);
                                try {
                                    extracted.append((char) Integer.parseInt(hex, 16));
                                    i += 4;
                                } catch (NumberFormatException ex) {
                                    extracted.append('u');
                                }
                            } else {
                                extracted.append('u');
                            }
                            break;
                        default:
                            extracted.append(ch);
                    }
                    escaping = false;
                } else if (ch == '\\') {
                    escaping = true;
                } else if (ch == '"') {
                    return extracted.toString().trim();
                } else {
                    extracted.append(ch);
                }
            }
            keyPos = jsonBody.indexOf(marker, quoteStart + 1);
        }
        throw new AIServiceException("Could not find model text field in Gemini response.");
    }
}