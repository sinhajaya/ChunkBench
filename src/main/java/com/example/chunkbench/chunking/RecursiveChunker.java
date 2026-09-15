package com.example.chunkbench.chunking;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;

import java.util.List;

/**
 * Recursive/structure-aware chunker: tries to split on paragraph, then sentence,
 * then word boundaries — only falling back to a hard cut when a unit still exceeds
 * maxSegmentSize. This is what most production RAG pipelines default to.
 */
public class RecursiveChunker implements ChunkingStrategy{

    private final DocumentSplitter splitter;

    public RecursiveChunker(int maxSegmentSizeInChars, int maxOverlapSizeInChars) {
        this.splitter = DocumentSplitters.recursive(maxSegmentSizeInChars, maxOverlapSizeInChars);
    }

    public RecursiveChunker() {
        this(500, 50);
    }

    @Override
    public List<TextSegment> chunk(Document document) {
        return splitter.split(document);
    }

    @Override
    public String name() {
        return "recursive-semantic";
    }
}
