package com.example.chunkbench.chunking;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;

import java.util.List;

public interface ChunkingStrategy {

    /**
     * Splits a single document into segments according to this strategy.
     */
    List<TextSegment> chunk(Document document);

    /**
     * Unique, human-readable name used as the key throughout indexing/evaluation/reporting.
     */
    String name();
}
