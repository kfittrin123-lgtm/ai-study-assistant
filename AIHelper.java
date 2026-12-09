// AIHelper.java
// Multi-provider AI client: works with Gemini or any OpenAI-compatible API
// (OpenAI, Groq, OpenRouter, Mistral, local servers, ...). Provider settings
// are stored in ai_config.txt and fall back to legacy config.txt (Gemini key).
import java.io.FileWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class AIHelper {
    public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    public static final String DEFAULT_BASE_URL
            = "https://generativelanguage.googleapis.com";

    // Provider identifiers stored in ai_config.txt.
    public static final String PROVIDER_GEMINI = "gemini";
    public static final String PROVIDER_OPENAI_COMPATIBLE = "openai";

    private final String modelName;
    private final ProviderConfig config;

    public AIHelper() {
        this(DEFAULT_MODEL);
    }

    public AIHelper(String modelName) {
        this.modelName = (modelName == null || modelName.trim().isEmpty())
                ? DEFAULT_MODEL
                : modelName.trim();
        this.config = ProviderConfig.load();
    }

    // ------------------------------------------------------------------
    // PROVIDER CONFIG (ai_config.txt: provider|baseUrl|model|apiKey)
    // ------------------------------------------------------------------
    public static final class ProviderConfig {
        public String provider;   // "gemini" or "openai"
        public String baseUrl;    // e.g. https://api.openai.com
        public String model;      // e.g. gpt-4o-mini
        public String apiKey;

        ProviderConfig(String provider, String baseUrl, String model, String apiKey) {
            this.provider = (provider == null || provider.trim().isEmpty())
                    ? PROVIDER_GEMINI : provider.trim().toLowerCase();
            this.baseUrl = (baseUrl == null || baseUrl.trim().isEmpty())
                    ? DEFAULT_BASE_URL : baseUrl.trim();
            this.model = (model == null || model.trim().isEmpty())
                    ? DEFAULT_MODEL : model.trim();
            this.apiKey = (apiKey == null) ? "" : apiKey.trim();
        }

        static ProviderConfig load() {
            Path path = resolveAiConfigPath();
            if (Files.exists(path)) {
                try {
                    String[] parts = new String(Files.readAllBytes(path), StandardCharsets.UTF_8)
                            .replace("\r\n", "\n").split("\n")[0].split("\\|");
                    if (parts.length >= 4) {
                        return new ProviderConfig(parts[0], parts[1], parts[2], parts[3]);
                    }
                } catch (Exception ignored) {
                    // Fall through to legacy config.
                }
            }
            // Legacy fallback: plain Gemini key in config.txt.
            Path legacy = AIHelper.resolveConfigPath();
            if (Files.exists(legacy)) {
                try {
                    String key = new String(Files.readAllBytes(legacy), StandardCharsets.UTF_8).trim();
                    if (!key.isEmpty()) {
                        return new ProviderConfig(PROVIDER_GEMINI, DEFAULT_BASE_URL, DEFAULT_MODEL, key);
                    }
                } catch (Exception ignored) {
                }
            }
            return new ProviderConfig(PROVIDER_GEMINI, DEFAULT_BASE_URL, DEFAULT_MODEL, "");
        }

        void save() throws java.io.IOException {
            Path path = resolveAiConfigPath();
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.write(path, (provider + "|" + baseUrl + "|" + model + "|" + apiKey)
                    .getBytes(StandardCharsets.UTF_8));
        }

        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isEmpty();
        }
    }

    public ProviderConfig getConfig() {
        return config;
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

    public static Path resolveAiConfigPath() {
        Path direct = Paths.get("ai_config.txt");
        if (Files.exists(direct)) {
            return direct;
        }
        Path subFolderConfig = Paths.get("AIStudyAssistant", "ai_config.txt");
        if (Files.exists(subFolderConfig)) {
            return subFolderConfig;
        }
        return direct;
    }

    public String ask(String prompt) throws AIServiceException {
        if (!config.hasApiKey()) {
            throw new AIServiceException(
                    "No API key set. Use 'Set API Key' to configure your AI provider.");
        }
        try {
            String body;
            String url;
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .header("Content-Type", "application/json");

            if (PROVIDER_OPENAI_COMPATIBLE.equals(config.provider)) {
                // OpenAI-compatible chat completions endpoint.
                url = config.baseUrl.replaceAll("/+$", "")
                        + "/v1/chat/completions";
                String escapedPrompt = escapeJsonString(prompt);
                String escapedModel = escapeJsonString(config.model);
                String json = """
                        {
                          "model": "%s",
                          "messages": [
                            {"role": "user", "content": "%s"}
                          ]
                        }
                        """.formatted(escapedModel, escapedPrompt);
                requestBuilder.uri(URI.create(url))
                        .header("Authorization", "Bearer " + config.apiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(json));
            } else {
                // Native Gemini generateContent endpoint.
                url = config.baseUrl.replaceAll("/+$", "")
                        + "/v1beta/models/" + modelName + ":generateContent?key=" + config.apiKey;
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
                requestBuilder.uri(URI.create(url))
                        .POST(HttpRequest.BodyPublishers.ofString(json));
            }

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = requestBuilder.build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String responseBody = response.body();
            try (FileWriter writer = new FileWriter("ai_log.txt", true)) {
                writer.write(responseBody);
                writer.write("\n\n");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AIServiceException(
                        "AI API returned HTTP " + response.statusCode() + ": " + responseBody);
            }
            return extractResponseText(responseBody);
        } catch (AIServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new AIServiceException("AI API Error: " + e.getMessage());
        }
    }

    // Test bridge: expose the extractor without making it public API.
    String extractForTest(String body, String provider) throws AIServiceException {
        if (PROVIDER_OPENAI_COMPATIBLE.equals(provider)) {
            String viaContent = extractQuotedField(body, "\"content\"");
            if (viaContent != null) {
                return viaContent;
            }
            return extractQuotedField(body, "\"text\"");
        }
        String viaText = extractQuotedField(body, "\"text\"");
        if (viaText != null) {
            return viaText;
        }
        return extractQuotedField(body, "\"content\"");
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

    // Routes to the right parser: Gemini nests the answer under
    // candidates[].content.parts[].text; OpenAI-style APIs (ILMU, OpenAI,
    // Groq, ...) put it in choices[].message.content. Try the caller's
    // format first, then the other, so any provider works.
    private String extractResponseText(String jsonBody) throws AIServiceException {
        if (PROVIDER_OPENAI_COMPATIBLE.equals(config.provider)) {
            String viaContent = extractQuotedField(jsonBody, "\"content\"");
            if (viaContent != null) {
                return viaContent;
            }
            return extractQuotedField(jsonBody, "\"text\"");
        }
        String viaText = extractQuotedField(jsonBody, "\"text\"");
        if (viaText != null) {
            return viaText;
        }
        return extractQuotedField(jsonBody, "\"content\"");
    }

    // Generic quoted-value extractor: scans every occurrence of the given
    // JSON key and returns the first non-empty decoded string value. Skips
    // keys whose value is an object/array (like Gemini's "content": {...}).
    private String extractQuotedField(String jsonBody, String marker)
            throws AIServiceException {
        if (jsonBody == null) {
            throw new AIServiceException("Empty response body from AI API.");
        }
        int keyPos = jsonBody.indexOf(marker);
        while (keyPos != -1) {
            int colonPos = jsonBody.indexOf(':', keyPos + marker.length());
            if (colonPos == -1) {
                break;
            }
            // First non-whitespace char after the colon.
            int valueStart = colonPos + 1;
            while (valueStart < jsonBody.length()
                    && Character.isWhitespace(jsonBody.charAt(valueStart))) {
                valueStart++;
            }
            if (valueStart >= jsonBody.length() || jsonBody.charAt(valueStart) != '"') {
                // Value is an object/array/number - skip this occurrence.
                keyPos = jsonBody.indexOf(marker, valueStart);
                continue;
            }
            StringBuilder extracted = new StringBuilder();
            boolean escaping = false;
            int i = valueStart + 1;
            while (i < jsonBody.length()) {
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
                    String value = extracted.toString().trim();
                    if (!value.isEmpty()) {
                        return value;
                    }
                    // Empty string value: keep scanning for a later occurrence.
                    break;
                } else {
                    extracted.append(ch);
                }
                i++;
            }
            keyPos = jsonBody.indexOf(marker, valueStart + 1);
        }
        return null;
    }
}
