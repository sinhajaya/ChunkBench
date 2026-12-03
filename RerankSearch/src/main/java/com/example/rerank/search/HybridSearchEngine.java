package com.example.rerank.search;

import java.util.List;

/** Dense + keyword search merged with RRF (the M2 result). `pool` = candidates taken from EACH engine. */
public class HybridSearchEngine implements SearchEngine {
    private final SearchEngine vector;
    private final SearchEngine keyword;
    private final int pool;

    public HybridSearchEngine(SearchEngine vector, SearchEngine keyword, int pool) {
        this.vector = vector;
        this.keyword = keyword;
        this.pool = pool;
    }

    @Override
    public List<ScoredChunk> search(String query, int topK) throws Exception {
        return RankFusion.fuse(List.of(vector.search(query, pool), keyword.search(query, pool)), topK);
    }

    @Override
    public String name() { return "hybrid-rrf"; }
}
