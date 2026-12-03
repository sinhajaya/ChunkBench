package com.example.rerank.rerank;

import com.example.rerank.search.ScoredChunk;

import java.util.List;

public interface Reranker {
    /** Reorders `candidates` by relevance to `query` and returns the best `topK`, re-ranked from 1. */
    List<ScoredChunk> rerank(String query, List<ScoredChunk> candidates, int topK);

    String name();
}
