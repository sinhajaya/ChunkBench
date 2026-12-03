package com.example.rerank.search;

import java.util.List;

public interface SearchEngine {
    List<ScoredChunk> search(String query, int topK) throws Exception;

    String name();
}
