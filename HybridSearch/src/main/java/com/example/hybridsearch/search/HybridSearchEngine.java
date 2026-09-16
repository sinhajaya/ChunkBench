package com.example.hybridsearch.search;

import com.example.hybridsearch.model.ScoredChunk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Combines a dense (vector) engine and a keyword (BM25) engine using
 * Reciprocal Rank Fusion: score(chunk) = sum over engines of 1 / (k + rank).
 * RRF is used specifically because it fuses by RANK, not raw score, so it
 * works even though vector cosine similarity and BM25 scores are on
 * completely different, non-comparable scales.
 */
public class HybridSearchEngine implements SearchEngine {

    private static final int RRF_K = 60; // standard constant from the original RRF paper

    private final SearchEngine vectorEngine;
    private final SearchEngine keywordEngine;
    private final int candidatePoolSize; // how many results to pull from EACH engine before fusing

    public HybridSearchEngine(SearchEngine vectorEngine, SearchEngine keywordEngine, int candidatePoolSize) {
        this.vectorEngine = vectorEngine;
        this.keywordEngine = keywordEngine;
        this.candidatePoolSize = candidatePoolSize;
    }

    @Override
    public List<ScoredChunk> search(String query, int topK) throws Exception {
        List<ScoredChunk> vectorResults = vectorEngine.search(query, candidatePoolSize);
        List<ScoredChunk> keywordResults = keywordEngine.search(query, candidatePoolSize);

        Map<String, Double> fusedScores = new LinkedHashMap<>();
        Map<String, String> chunkTextById = new LinkedHashMap<>();

        accumulateRrf(vectorResults, fusedScores, chunkTextById);
        accumulateRrf(keywordResults, fusedScores, chunkTextById);

        return buildRankedList(fusedScores, chunkTextById, topK);
    }

    private List<ScoredChunk> buildRankedList(
            Map<String, Double> fusedScores, Map<String, String> chunkTextById, int topK) {
        List<Map.Entry<String, Double>> sorted = fusedScores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topK)
                .toList();

        List<ScoredChunk> result = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<String, Double> entry : sorted) {
            result.add(new ScoredChunk(
                    entry.getKey(),
                    chunkTextById.get(entry.getKey()),
                    entry.getValue(),
                    rank++));
        }
        return result;
    }

    private void accumulateRrf(
            List<ScoredChunk> engineResults,
            Map<String, Double> fusedScores,
            Map<String, String> chunkTextById) {

        for (ScoredChunk chunk : engineResults) {
            double rrfContribution = 1.0 / (RRF_K + chunk.getRank());
            fusedScores.merge(chunk.getChunkId(), rrfContribution, Double::sum);
            chunkTextById.putIfAbsent(chunk.getChunkId(), chunk.getText());
        }
    }

    @Override
    public String name() {
        return "hybrid-rrf";
    }
}