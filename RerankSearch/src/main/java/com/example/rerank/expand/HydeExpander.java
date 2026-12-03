package com.example.rerank.expand;

import com.example.rerank.llm.LlmClient;

import java.util.List;

/**
 * HyDE (Hypothetical Document Embeddings): have an LLM write a short passage that WOULD answer the
 * question, then search with that passage. A passage looks much more like a document chunk than a
 * short question does, so it sits closer to the right chunk in embedding space.
 * The passage may contain factual errors; that is fine, because we only use it to find real text.
 *
 * Classic HyDE searches with the passage alone. Here we keep the original question as well and fuse
 * both, because BM25 and the original wording are still valuable signals.
 */
public class HydeExpander implements QueryExpander {
    private static final String PROMPT = """
            Write a short passage (2-3 sentences) in the style of an encyclopedia article that answers
            the question below. Output only the passage.

            Question: %s""";

    private final LlmClient llm;

    public HydeExpander(LlmClient llm) { this.llm = llm; }

    @Override
    public List<String> expand(String question) {
        String passage = llm.complete(PROMPT.formatted(question)).trim();
        return passage.isEmpty() ? List.of(question) : List.of(question, passage);
    }

    @Override
    public String name() { return "hyde"; }
}
