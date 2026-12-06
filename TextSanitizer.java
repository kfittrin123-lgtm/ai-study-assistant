// TextSanitizer.java
class TextSanitizer {
    static String sanitizeField(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "/")
                   .replace("\r", " ")
                   .replace("\n", " ");
    }

    static String sanitizeListItem(String text) {
        if (text == null) {
            return "";
        }
        return sanitizeField(text).replace(";;", ", ");
    }
}