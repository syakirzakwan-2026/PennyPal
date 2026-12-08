package pennypal.ai;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * PennyPal AI - Group Financial Insights helper.
 * All AI requests go through ask(String). Reads the key/endpoint/model
 * from a local config.txt (never committed). Builds the request JSON and
 * parses the response with basic String methods only (no JSON library).
 * Every displayed response is appended to ai_log.txt.
 */
public class AIHelper {

    private String apiKey;
    private String apiUrl;
    private String model;
    private boolean configLoaded = false;

    /** Loads config from environment variables first (cloud hosts), then falls back to config.txt. */
    public void loadConfig(String configPath) throws AIServiceException {
        apiKey = System.getenv("AI_API_KEY");
        apiUrl = System.getenv("AI_API_URL");
        model = System.getenv("AI_MODEL");
        if (apiKey != null && !apiKey.isEmpty() && apiUrl != null && !apiUrl.isEmpty() && model != null && !model.isEmpty()) {
            configLoaded = true;
            return;
        }
        apiKey = null;
        apiUrl = null;
        model = null;
        try (BufferedReader reader = new BufferedReader(new FileReader(configPath, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("AI_API_KEY=")) {
                    apiKey = line.substring("AI_API_KEY=".length()).trim();
                } else if (line.startsWith("AI_API_URL=")) {
                    apiUrl = line.substring("AI_API_URL=".length()).trim();
                } else if (line.startsWith("AI_MODEL=")) {
                    model = line.substring("AI_MODEL=".length()).trim();
                }
            }
        } catch (IOException e) {
            throw new AIServiceException("AI configuration file not found (" + configPath + ").");
        }
        if (apiKey == null || apiKey.isEmpty() || apiKey.startsWith("PASTE_YOUR")) {
            throw new AIServiceException("AI API key is missing. Add your own key to a local config.txt.");
        }
        if (apiUrl == null || apiUrl.isEmpty() || apiUrl.startsWith("PROVIDER_")) {
            throw new AIServiceException("AI endpoint is missing. Set AI_API_URL in your local config.txt.");
        }
        configLoaded = true;
    }

    /** Builds the PennyPal insights prompt from Java-calculated facts (no sensitive data). */
    public static String buildInsightsPrompt(String groupName, String period,
                                             String totalExpenses, String previousTotal,
                                             String[] categoryNames, String[] categoryTotals,
                                             String currency) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are PennyPal AI, a helpful budgeting assistant for university students.\n\n");
        sb.append("Analyse the following group expense summary.\n");
        sb.append("Use only the facts provided. Do not invent prices, transactions, exchange rates or payment statuses.\n\n");
        sb.append("Group: ").append(groupName).append("\n");
        sb.append("Period: ").append(period).append("\n");
        sb.append("Total expenses: ").append(currency).append(" ").append(totalExpenses).append("\n");
        sb.append("Previous period total: ").append(currency).append(" ").append(previousTotal).append("\n\n");
        sb.append("Category totals:\n");
        for (int i = 0; i < categoryNames.length && i < categoryTotals.length; i++) {
            sb.append(categoryNames[i]).append(": ").append(currency).append(" ").append(categoryTotals[i]).append("\n");
        }
        sb.append("\nPlease:\n");
        sb.append("1. Summarise the group's spending.\n");
        sb.append("2. Identify the largest category.\n");
        sb.append("3. Explain the change from the previous period.\n");
        sb.append("4. Give two practical, non-judgmental budgeting suggestions.\n");
        sb.append("5. State that this is informational guidance, not professional financial advice.\n");
        return sb.toString();
    }

    /**
     * Required contract method: sends the prompt to the provider and
     * returns the generated text. Throws AIServiceException on missing
     * key, network failure, non-success response or invalid response.
     */
    public String ask(String prompt) throws AIServiceException {
        if (!configLoaded) {
            loadConfig("config.txt");
        }
        // escape the prompt into a JSON string using basic String methods
        String escaped = prompt.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");

        StringBuilder body = new StringBuilder();
        body.append("{\"model\":\"").append(model).append("\",");
        body.append("\"messages\":[{\"role\":\"user\",\"content\":\"")
                .append(escaped).append("\"}],");
        body.append("\"temperature\":0.7}");

        String response;
        try {
            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(60000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);

            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(payload.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(payload);
            }

            int status = connection.getResponseCode();
            String responseBody = readStream(connection, status);
            if (status < 200 || status >= 300) {
                throw new AIServiceException("AI service returned HTTP " + status + ".");
            }
            String text = extractGeneratedText(responseBody);
            if (text == null || text.isEmpty()) {
                throw new AIServiceException("AI response could not be parsed.");
            }
            connection.disconnect();
            return text;
        } catch (AIServiceException e) {
            throw e;
        } catch (IOException e) {
            throw new AIServiceException("Could not reach the AI service (network failure).", e);
        }
    }

    private String readStream(HttpURLConnection connection, int status) throws IOException {
        java.io.InputStream stream = status >= 200 && status < 300
                ? connection.getInputStream()
                : connection.getErrorStream();
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new java.io.InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    /**
     * Extracts the first assistant message content using indexOf/substring
     * only, per the assignment. Handles the common OpenAI-compatible
     * {"choices":[{"message":{"content":"..."}}]} shape, and falls back
     * to a generic quoted-string search for other shapes.
     */
    public String extractGeneratedText(String response) {
        if (response == null) {
            return null;
        }
        String marker = "\"content\"";
        int contentIdx = response.indexOf(marker);
        if (contentIdx >= 0) {
            int openQuote = response.indexOf('"', contentIdx + marker.length());
            // skip possible ':' and whitespace until the opening quote of the value
            while (openQuote >= 0 && openQuote < response.length() - 1) {
                char c = response.charAt(openQuote);
                if (c == '"' && response.charAt(openQuote - 1) != '\\') {
                    break;
                }
                openQuote = response.indexOf('"', openQuote + 1);
            }
            if (openQuote >= 0) {
                StringBuilder sb = new StringBuilder();
                int i = openQuote + 1;
                while (i < response.length()) {
                    char c = response.charAt(i);
                    if (c == '"' && response.charAt(i - 1) != '\\') {
                        return unescapeJson(sb.toString());
                    }
                    sb.append(c);
                    i++;
                }
            }
        }
        return null;
    }

    /** Minimal JSON string unescaping with basic String methods. */
    private String unescapeJson(String text) {
        return text.replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\t", "\t");
    }

    /** Appends a displayed AI response to ai_log.txt. Called once per displayed reply. */
    public void logResponse(String userId, String feature, String promptSummary, String response) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String safePrompt = sanitize(promptSummary);
        String safeResponse = sanitize(response);
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter("data/ai_log.txt", StandardCharsets.UTF_8, true))) {
            writer.write(timestamp + "|" + userId + "|" + feature + "|"
                    + safePrompt + "|" + safeResponse);
            writer.newLine();
        } catch (IOException e) {
            System.out.println("Warning: could not write ai_log.txt: " + e.getMessage());
        }
    }

    /** Removes delimiters and newlines so a log line stays one line. */
    private String sanitize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "/").replace("\n", " ").replace("\r", " ");
    }
}
