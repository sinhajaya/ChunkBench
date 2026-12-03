package com.example.rerank.expand;

import com.example.rerank.llm.LlmClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Multi-query expansion: ask an LLM for N differently-worded versions of the question, search with
 * each, then fuse the result lists. Helps when the user's wording does not match the document's
 * wording (vocabulary mismatch), which hurts both BM25 and embeddings.
 */
public class MultiQueryExpander implements QueryExpander {
    private static final String PROMPT = """
            Rewrite the question below in %d different ways to help search a document collection.
            Use different vocabulary and synonyms, and keep the same meaning.
            Output ONLY the rewrites, one per line, no numbering and no extra text.

            Question: %s""";

    private final LlmClient llm;
    private final int variants;

    public MultiQueryExpander(LlmClient llm, int variants) {
        this.llm = llm;
        this.variants = variants;
    }

    @Override
    public List<String> expand(String question) {
        String reply = llm.complete(PROMPT.formatted(variants, question));
        return parse(question, reply, variants);
    }

    /** Public so the parsing can be tested without an LLM. */
    public static List<String> parse(String original, String llmReply, int max) {
        Set<String> queries = new LinkedHashSet<>();   // LinkedHashSet: keeps order, drops duplicates
        queries.add(original);                          // original first, always
        for (String line : llmReply.split("\\R")) {
            // LLMs often add "1." or "- " despite instructions; strip them defensively.
            String cleaned = line.replaceFirst("^\\s*(?:[-*•]|\\d+[.)])\\s*", "").trim();
            if (!cleaned.isEmpty() && queries.size() <= max) {
                queries.add(cleaned);
            }
        }
        return new ArrayList<>(queries);
    }

    @Override
    public String name() { return "multi-query"; }
}
