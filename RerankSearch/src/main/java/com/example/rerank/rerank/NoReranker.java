package com.example.rerank.rerank;

import com.example.rerank.search.ScoredChunk;

import java.util.List;

/** Baseline: keep the retrieval order and just truncate. */
public class NoReranker implements Reranker {
    @Override
    public List<ScoredChunk> rerank(String query, List<ScoredChunk> candidates, int topK) {
        return candidates.stream().limit(topK).toList();
    }

    @Override
    public String name() { return "no-rerank"; }
}
