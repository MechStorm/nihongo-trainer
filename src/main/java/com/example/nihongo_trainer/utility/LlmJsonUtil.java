package com.example.nihongo_trainer.utility;

public final class LlmJsonUtil {

    private LlmJsonUtil() {}

    public static String stripMarkdownFence(String text) {
        if (text == null) return "";
        String t = text.trim();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```[a-zA-Z]*\\r?\\n?", "");
            int end = t.lastIndexOf("```");
            if (end > 0) t = t.substring(0, end);
            t = t.trim();
        }
        return t;
    }
}
