package com.example.rerank.pipeline;

import com.example.rerank.search.ScoredChunk;

import java.util.List;

/**
 * OFFLINE STAND-IN, not a real RAG answer: returns the first sentence of the best chunk. It exists
 * only so the export format can be tested without an API key. RAGAS scores computed from it are
 * meaningless for judging generation quality.
 */
public class ExtractiveAnswerer implements Answerer {
    @Override
    public String answer(String question, List<ScoredChunk> contexts) {
        if (contexts.isEmpty()) return "I don't know based on the provided context.";
        String text = contexts.get(0).text().replaceAll("\\s+", " ").trim();
        int end = text.indexOf(". ");
        return end > 0 ? text.substring(0, end + 1) : text;
    }
}
