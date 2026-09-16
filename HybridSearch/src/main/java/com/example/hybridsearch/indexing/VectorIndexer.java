package com.example.hybridsearch.indexing;


import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a single vector index over all documents using recursive chunking
 * (the strategy that performed best in the chunking-comparison milestone).
 * Each chunk is assigned a stable chunkId so the keyword index can use the
 * exact same chunk boundaries.
 */
@Component
public class VectorIndexer {

    private static final int CHUNK_SIZE = 500;
    private static final int CHUNK_OVERLAP = 50;

    private final EmbeddingModel embeddingModel;
    private final DocumentSplitter splitter = DocumentSplitters.recursive(CHUNK_SIZE,CHUNK_OVERLAP);


    public VectorIndexer(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public static class IndexResult{
        public final EmbeddingStore<TextSegment> vectorStore;
        public final List<TextSegment> chunks;

        public IndexResult(EmbeddingStore<TextSegment> vectorStore, List<TextSegment> chunks) {
            this.vectorStore = vectorStore;
            this.chunks = chunks;
        }
    }

    public IndexResult buildIndex(List<Document> documents){
        EmbeddingStore<TextSegment> store = new InMemoryEmbeddingStore<>();
        List<TextSegment> allChunks = new ArrayList<>();

        int chunkCounter = 0;
        for(Document doc: documents){
            List<TextSegment> segments = splitter.split(doc);
            for (TextSegment segment : segments) {
                segment.metadata().put("chunkId", "chunk-" + chunkCounter++);
                allChunks.add(segment);
            }
        }

        int batchsize = 100;
        for(int i=0; i< allChunks.size(); i+=batchsize){
            List<TextSegment> batch = allChunks.subList(i, Math.min(i + batchsize, allChunks.size()));
            Response<List<Embedding>> response = embeddingModel.embedAll(batch);
            store.addAll(response.content(),batch);
        }

        return new IndexResult(store, allChunks);
    }
}
