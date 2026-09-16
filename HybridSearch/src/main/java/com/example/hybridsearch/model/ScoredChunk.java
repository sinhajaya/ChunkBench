package com.example.hybridsearch.model;

/**
 * A single retrieved chunk with its id, text, and the score assigned by
 * whichever engine retrieved it (cosine similarity for vector, BM25 score
 * for keyword, RRF score for hybrid — the scales differ, callers should
 * not compare raw scores across engines).
 */
public class ScoredChunk {

    private final String chunkId;
    private final String text;
    private final double score;
    private final int rank;


    public ScoredChunk(String chunkId, String text, double score, int rank) {
        this.chunkId = chunkId;
        this.text = text;
        this.score = score;
        this.rank = rank;
    }

    public String getChunkId() {
        return chunkId;
    }

    public String getText() {
        return text;
    }

    public double getScore() {
        return score;
    }

    public int getRank() {
        return rank;
    }
}
