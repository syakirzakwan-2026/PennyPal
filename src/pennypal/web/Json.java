package pennypal.web;

/**
 * Minimal JSON string helpers for the web layer: escaping values and
 * extracting simple top-level string fields, using basic String methods
 * only (consistent with the project's no-library rule).
 */
public final class Json {

    private Json() {
    }

    /** Escapes a Java string for safe inclusion inside a JSON string value. */
    public static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", " ");
    }

    /**
     * Extracts the string value of a top-level field from a flat JSON
     * object like {"email":"a@b.c","password":"x"}. Uses indexOf/substring
     * only. Returns "" when the field is missing.
     */
    public static String getString(String json, String field) {
        if (json == null || field == null) {
            return "";
        }
        String needle = "\"" + field + "\"";
        int keyIdx = json.indexOf(needle);
        if (keyIdx < 0) {
            return "";
        }
        int colon = json.indexOf(':', keyIdx + needle.length());
        if (colon < 0) {
            return "";
        }
        // find opening quote of the value
        int open = json.indexOf('"', colon + 1);
        if (open < 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int i = open + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                if (next == 'n') {
                    sb.append('\n');
                } else if (next == 't') {
                    sb.append('\t');
                } else {
                    sb.append(next);
                }
                i += 2;
                continue;
            }
            if (c == '"') {
                break;
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }
}
