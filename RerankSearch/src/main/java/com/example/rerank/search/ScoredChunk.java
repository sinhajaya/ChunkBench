package com.example.rerank.search;

/**
 * One retrieved chunk. `score` is only meaningful within the stage that produced it:
 * cosine similarity (vector), BM25 (keyword), RRF sum (hybrid) or a cross-encoder logit (rerank).
 * `rank` is 1-based position in that stage's list.
 */
public record ScoredChunk(String chunkId, String text, String source, double score, int rank) {

    /** Same chunk, new position/score: used when a later stage reorders the list. */
    public ScoredChunk withScoreAndRank(double newScore, int newRank) {
        return new ScoredChunk(chunkId, text, source, newScore, newRank);
    }
}
