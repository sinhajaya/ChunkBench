package com.example.rerank.rerank;

import com.example.rerank.search.ScoredChunk;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.scoring.ScoringModel;
import dev.langchain4j.model.scoring.onnx.OnnxScoringModel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Re-ranks candidates with a cross-encoder (ms-marco-MiniLM-L-6-v2).
 *
 * Bi-encoder (what vector search uses): embed query and chunk SEPARATELY, compare vectors. Fast
 * enough for the whole corpus, but query and chunk never "see" each other.
 * Cross-encoder: feed "[query] [SEP] [chunk]" through the model TOGETHER and read out one relevance
 * score. Far more accurate, but one model run per (query, chunk) pair, so we only afford it on the
 * ~20 candidates retrieval already shortlisted. Retrieval gives recall; the re-ranker gives precision.
 */
public class CrossEncoderReranker implements Reranker {
    private final ScoringModel model;

    public CrossEncoderReranker(ScoringModel model) { this.model = model; }

    public static CrossEncoderReranker fromFiles(String modelPath, String tokenizerPath) {
        return new CrossEncoderReranker(new OnnxScoringModel(modelPath, tokenizerPath));
    }

    @Override
    public List<ScoredChunk> rerank(String query, List<ScoredChunk> candidates, int topK) {
        if (candidates.isEmpty()) return List.of();
        List<TextSegment> segments = candidates.stream().map(c -> TextSegment.from(c.text())).toList();
        List<Double> scores = model.scoreAll(segments, query).content();   // same order as `segments`

        // Pair each candidate with its score, sort by score descending (raw logits: higher = more relevant).
        List<Integer> order = new ArrayList<>(IntStream.range(0, candidates.size()).boxed().toList());
        order.sort(Comparator.comparing((Integer i) -> scores.get(i)).reversed());

        List<ScoredChunk> out = new ArrayList<>();
        int rank = 1;
        for (int i : order) {
            if (rank > topK) break;
            out.add(candidates.get(i).withScoreAndRank(scores.get(i), rank++));
        }
        return out;
    }

    @Override
    public String name() { return "cross-encoder"; }
}
