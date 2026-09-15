package com.example.chunkbench.chunking;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits into large "parent" chunks first, then splits each parent into small
 * "child" chunks used for embedding/search. Each child carries its parent's
 * full text in metadata so retrieval can return the wider context instead of
 * the narrow child fragment.
 */
public class ParentDocumentChunker implements ChunkingStrategy {

    public static final String PARENT_ID_KEY = "parentId";
    public static final String PARENT_TEXT_KEY = "parentText";

    private final DocumentSplitter parentSplitter;
    private final DocumentSplitter childSplitter;

    public ParentDocumentChunker(int parentSize, int childSize, int childOverlap) {
        this.parentSplitter = DocumentSplitters.recursive(parentSize, 0);
        this.childSplitter = DocumentSplitters.recursive(childSize, childOverlap);
    }

    public ParentDocumentChunker() {
        this(2000, 300, 30);
    }

    @Override
    public List<TextSegment> chunk(Document document) {
        List<TextSegment> parents = parentSplitter.split(document);
        List<TextSegment> children = new ArrayList<>();

        for (int parentIndex = 0; parentIndex < parents.size(); parentIndex++) {
            TextSegment parent = parents.get(parentIndex);
            Document parentAsDoc = Document.from(parent.text());

            List<TextSegment> childSegments = childSplitter.split(parentAsDoc);

            for (TextSegment child : childSegments) {
                Metadata meta = child.metadata().copy();
                meta.put(PARENT_ID_KEY, String.valueOf(parentIndex));
                meta.put(PARENT_TEXT_KEY, parent.text());
                children.add(TextSegment.from(child.text(), meta));
            }
        }
        return children;
    }

    public String name() { return "parent-document"; }
}