import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.io.FileWriter;

public class AIHelper {

    public String ask(String prompt)
            throws AIServiceException {

        try {

            String apiKey =
                    Files.readString(
                            Paths.get("config.txt"))
                            .trim();

            String url =
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key="
                            + apiKey;

            String json =
                    """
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
                    """.formatted(prompt);

            HttpClient client = HttpClient.newHttpClient();

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(json))
                            .build();

            HttpResponse<String> response =
                    client.send(
                            request,
                            HttpResponse.BodyHandlers.ofString());

            String body = response.body();

            FileWriter writer =
            new FileWriter(
                "ai_log.txt",
                true);

            writer.write(body);
            writer.write("\n\n");
            writer.close();

            int start = body.indexOf("\"text\": \"");

            if (start == -1) {
                return body;
            }

            start += 9;

            int end = body.indexOf("\",", start);

            if (end == -1) {
                return body;
            }

            return body.substring(start, end)
                    .replace("\\n", "\n");

        } catch (Exception e) {

            throw new AIServiceException(
                    "Gemini API Error: "
                            + e.getMessage());
        }
    }
}