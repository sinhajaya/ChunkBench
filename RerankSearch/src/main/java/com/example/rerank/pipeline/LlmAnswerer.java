package com.example.rerank.pipeline;

import com.example.rerank.llm.LlmClient;
import com.example.rerank.search.ScoredChunk;

import java.util.List;
import java.util.stream.Collectors;

/** Generation step of RAG: the LLM may only use the retrieved context, and must abstain otherwise. */
public class LlmAnswerer implements Answerer {
    private static final String PROMPT = """
            Answer the question using ONLY the context below.
            If the context does not contain the answer, reply exactly: I don't know based on the provided context.
            Be concise (1-3 sentences).

            Context:
            %s

            Question: %s
            Answer:""";

    private final LlmClient llm;

    public LlmAnswerer(LlmClient llm) { this.llm = llm; }

    @Override
    public String answer(String question, List<ScoredChunk> contexts) {
        String context = contexts.stream().map(ScoredChunk::text).collect(Collectors.joining("\n\n---\n\n"));
        return llm.complete(PROMPT.formatted(context, question)).trim();
    }
}
