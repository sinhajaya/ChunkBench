package com.example.rerank.search;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reciprocal Rank Fusion: score(chunk) = sum over rankings of 1 / (k + rank).
 *
 * Fusing by RANK (not raw score) is what lets us combine lists whose scores are not
 * comparable (cosine vs BM25). M2 used it to merge vector + keyword; M3 reuses the very same
 * function to merge the results of several expanded queries.
 */
public final class RankFusion {
    public static final int RRF_K = 60; // constant from the original RRF paper

    private RankFusion() {}

    public static List<ScoredChunk> fuse(List<List<ScoredChunk>> rankings, int topK) {
        Map<String, Double> scores = new LinkedHashMap<>();
        Map<String, ScoredChunk> byId = new LinkedHashMap<>();
        for (List<ScoredChunk> ranking : rankings) {
            for (ScoredChunk chunk : ranking) {
                scores.merge(chunk.chunkId(), 1.0 / (RRF_K + chunk.rank()), Double::sum);
                byId.putIfAbsent(chunk.chunkId(), chunk);
            }
        }
        List<Map.Entry<String, Double>> sorted = scores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topK)
                .toList();
        List<ScoredChunk> fused = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<String, Double> e : sorted) {
            fused.add(byId.get(e.getKey()).withScoreAndRank(e.getValue(), rank++));
        }
        return fused;
    }
}
