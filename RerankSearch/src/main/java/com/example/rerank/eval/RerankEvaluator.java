package com.example.rerank.eval;

import com.example.rerank.pipeline.RagPipeline;
import com.example.rerank.search.ScoredChunk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs every ground-truth query through every pipeline and records the rank at which the chunk
 * containing the expected snippet appears (-1 = not in the top `depth`).
 */
public class RerankEvaluator {

    public record Outcome(GroundTruthQuery query, Map<String, Integer> rankByPipeline) {}

    public record Summary(String pipeline, int queries, int hitAt1, int hitAt3, int foundAtDepth, double mrr) {}

    private final int depth;

    public RerankEvaluator(int depth) { this.depth = depth; }

    public List<Outcome> evaluate(List<GroundTruthQuery> queries, List<RagPipeline> pipelines) throws Exception {
        List<Outcome> outcomes = new ArrayList<>();
        for (GroundTruthQuery q : queries) {
            Map<String, Integer> ranks = new LinkedHashMap<>();
            for (RagPipeline p : pipelines) {
                ranks.put(p.name(), rankOf(p.retrieve(q.query(), depth), q.expectedSnippet()));
            }
            outcomes.add(new Outcome(q, ranks));
        }
        return outcomes;
    }

    /** 1-based rank of the first chunk containing the snippet, or -1. */
    public static int rankOf(List<ScoredChunk> results, String expectedSnippet) {
        for (ScoredChunk c : results) {
            if (TextMatch.contains(c.text(), expectedSnippet)) return c.rank();
        }
        return -1;
    }

    public static Summary summarize(String pipeline, List<Outcome> outcomes) {
        int h1 = 0, h3 = 0, found = 0;
        double rr = 0;
        for (Outcome o : outcomes) {
            int r = o.rankByPipeline().get(pipeline);
            if (r == -1) continue;
            found++;
            if (r <= 1) h1++;
            if (r <= 3) h3++;
            rr += 1.0 / r;   // reciprocal rank: 1st = 1.0, 2nd = 0.5, 3rd = 0.33 ...
        }
        return new Summary(pipeline, outcomes.size(), h1, h3, found, rr / outcomes.size());
    }
}
