package com.example.chunkbench.evaluation;

import java.util.Map;

/**
 * Recall@k results for a single chunking strategy, across multiple k values.
 */
public class RecallResult {

    private final String strategyName;
    private final Map<Integer, Double> recallAtK; // k -> recall score (0.0 - 1.0)

    public RecallResult(String strategyName, Map<Integer, Double> recallAtK) {
        this.strategyName = strategyName;
        this.recallAtK = recallAtK;
    }

    public String getStrategyName() {
        return strategyName;
    }

    public Map<Integer, Double> getRecallAtK() {
        return recallAtK;
    }
}
