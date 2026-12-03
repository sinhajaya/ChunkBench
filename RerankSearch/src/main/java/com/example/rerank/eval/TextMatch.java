package com.example.rerank.eval;

/** Decides whether a retrieved chunk "contains" the expected snippet. */
public final class TextMatch {
    private TextMatch() {}

    /**
     * PDF extraction leaves line breaks at every visual wrap, splits hyphenated words across lines
     * and keeps citation markers like "[12]". Normalise both sides so matching reflects content,
     * not PDF layout (same rule as the M2 evaluator).
     */
    public static String normalize(String text) {
        return text.replaceAll("\\[[A-Za-z0-9]+]", "")
                .replaceAll("\\s+", " ")
                .replaceAll("-\\s", "-")
                .trim();
    }

    public static boolean contains(String chunkText, String expectedSnippet) {
        return normalize(chunkText).contains(normalize(expectedSnippet));
    }
}
