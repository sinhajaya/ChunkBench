package com.example.rerank.pipeline;

import com.example.rerank.expand.QueryExpander;
import com.example.rerank.rerank.Reranker;
import com.example.rerank.search.RankFusion;
import com.example.rerank.search.ScoredChunk;
import com.example.rerank.search.SearchEngine;

import java.util.ArrayList;
import java.util.List;

/**
 * question -> [expand] -> search each query -> RRF-fuse into a candidate pool -> [re-rank] -> top-k
 *
 * Two different jobs:
 *   expansion  improves RECALL    (gets the right chunk into the candidate pool)
 *   re-ranking improves PRECISION (moves the right chunk to the top of the pool)
 * Re-ranking can only reorder what retrieval found, so the two techniques complement each other.
 */
public class RagPipeline {
    private final String name;
    private final SearchEngine retriever;
    private final QueryExpander expander;
    private final Reranker reranker;
    private final int candidatePool;

    public RagPipeline(String name, SearchEngine retriever, QueryExpander expander,
                       Reranker reranker, int candidatePool) {
        this.name = name;
        this.retriever = retriever;
        this.expander = expander;
        this.reranker = reranker;
        this.candidatePool = candidatePool;
    }

    public String name() { return name; }

    public List<ScoredChunk> retrieve(String question, int topK) throws Exception {
        List<String> queries = expander.expand(question);

        List<List<ScoredChunk>> rankings = new ArrayList<>();
        for (String q : queries) {
            rankings.add(retriever.search(q, candidatePool));
        }
        List<ScoredChunk> candidates = rankings.size() == 1
                ? rankings.get(0)
                : RankFusion.fuse(rankings, candidatePool);

        // Re-rank against the ORIGINAL question, never an expansion: a HyDE passage is a guess
        // and would bias the judge toward our own hallucination.
        return reranker.rerank(question, candidates, topK);
    }
}
