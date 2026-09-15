package com.example.chunkbench.chunking;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;

import java.util.ArrayList;
import java.util.List;

/**
 * Naive sliding-window chunker: fixed character length, fixed overlap.
 * No awareness of sentence/paragraph boundaries — this is the deliberate baseline.
 */
public class FixedSizeChunker implements ChunkingStrategy {

    private final int chunkSize;
    private final int overlap;

    public FixedSizeChunker(int chunkSize, int overlap) {
        if (overlap >= chunkSize) {
            throw new IllegalArgumentException("overlap must be smaller than chunkSize");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    public FixedSizeChunker() {
        this(500, 50);
    }

    @Override
    public List<TextSegment> chunk(Document document) {
        String text = document.text();
        List<TextSegment> segments = new ArrayList<>();

        int step = chunkSize - overlap;
        for (int start = 0; start < text.length(); start += step) {
            int end = Math.min(start + chunkSize, text.length());
            String chunkText = text.substring(start, end).trim();
            if (!chunkText.isEmpty()) {
                segments.add(TextSegment.from(chunkText, document.metadata().copy()));
            }
            if (end == text.length()) break;
        }
        return segments;
    }

    @Override
    public String name() {
        return "fixed-size";
    }
}